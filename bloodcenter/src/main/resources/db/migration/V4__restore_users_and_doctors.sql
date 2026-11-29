
-- 1. Таблица ролей
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(30) NOT NULL UNIQUE
);

INSERT INTO roles (name)
VALUES
    ('ROLE_DONOR'),
    ('ROLE_EDITOR'),
    ('ROLE_ADMIN');

-- 2. Таблица пользователей
CREATE TABLE users (
    id UUID PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    temporary_password BOOLEAN NOT NULL DEFAULT FALSE,
    failed_attempts INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMP WITHOUT TIME ZONE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0
);

-- 3. Перенос существующих аккаунтов из donor в users
INSERT INTO users (
    id,
    username,
    full_name,
    password_hash,
    active,
    temporary_password,
    failed_attempts,
    locked_until,
    created_at,
    updated_at,
    version
)
SELECT
    api_id,
    lower(trim(email)),
    full_name,
    password_hash,
    active,
    temporary_password,
    failed_attempts,
    locked_until,
    created_at,
    updated_at,
    version
FROM donor;

-- 4. Связующая таблица пользователей и ролей
CREATE TABLE user_roles (
    user_id UUID NOT NULL,
    role_id UUID NOT NULL,

    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role_id),

    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id) REFERENCES users(id),

    CONSTRAINT fk_user_roles_role
        FOREIGN KEY (role_id) REFERENCES roles(id)
);

-- Врач получает ROLE_ADMIN, остальные аккаунты — ROLE_DONOR
INSERT INTO user_roles (user_id, role_id)
SELECT
    d.api_id,
    r.id
FROM donor d
JOIN roles r
    ON r.name = CASE
        WHEN lower(trim(d.role_text)) = 'doctor'
            THEN 'ROLE_ADMIN'
        ELSE 'ROLE_DONOR'
    END;

-- 5. Связь существующих доноров с пользователями
ALTER TABLE donor
    ADD COLUMN user_id UUID;

UPDATE donor
SET user_id = api_id;

ALTER TABLE donor
    ALTER COLUMN user_id SET NOT NULL;

ALTER TABLE donor
    ADD CONSTRAINT uq_donor_user_id UNIQUE (user_id);

ALTER TABLE donor
    ADD CONSTRAINT fk_donor_user
        FOREIGN KEY (user_id) REFERENCES users(id);

-- 6. Таблица профилей врачей
CREATE TABLE doctors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    specialization VARCHAR(100),
    email VARCHAR(150) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_doctors_user
        FOREIGN KEY (user_id) REFERENCES users(id)
);

-- Создаём профиль существующего врача.
-- UUID профиля совпадает с UUID его пользователя.
INSERT INTO doctors (
    id,
    user_id,
    full_name,
    specialization,
    email,
    active,
    created_at,
    updated_at,
    version
)
SELECT
    d.api_id,
    d.api_id,
    d.full_name,
    NULL,
    lower(trim(d.email)),
    d.active,
    d.created_at,
    d.updated_at,
    d.version
FROM donor d
WHERE lower(trim(d.role_text)) = 'doctor';

-- 7. Удаляем старые внешние ключи на donor.api_id
DO $$
DECLARE
    c RECORD;
BEGIN
    FOR c IN
        SELECT
            con.conname,
            tbl.relname AS table_name
        FROM pg_constraint con
        JOIN pg_class tbl ON tbl.oid = con.conrelid
        JOIN pg_namespace ns ON ns.oid = tbl.relnamespace
        JOIN pg_class ref ON ref.oid = con.confrelid
        WHERE con.contype = 'f'
          AND ns.nspname = 'public'
          AND ref.relname = 'donor'
          AND (
              (tbl.relname = 'refresh_sessions'
               AND con.conkey @> ARRAY[
                   (SELECT attnum FROM pg_attribute
                    WHERE attrelid = tbl.oid AND attname = 'user_id')
               ]::smallint[])
              OR
              (tbl.relname = 'item_notes'
               AND con.conkey @> ARRAY[
                   (SELECT attnum FROM pg_attribute
                    WHERE attrelid = tbl.oid AND attname = 'author_id')
               ]::smallint[])
              OR
              (tbl.relname = 'audit_records'
               AND con.conkey @> ARRAY[
                   (SELECT attnum FROM pg_attribute
                    WHERE attrelid = tbl.oid AND attname = 'user_id')
               ]::smallint[])
          )
    LOOP
        EXECUTE format(
            'ALTER TABLE public.%I DROP CONSTRAINT %I',
            c.table_name,
            c.conname
        );
    END LOOP;
END $$;

-- Создаём новые внешние ключи на users
ALTER TABLE refresh_sessions
    ADD CONSTRAINT fk_refresh_sessions_user
    FOREIGN KEY (user_id) REFERENCES users(id);

ALTER TABLE item_notes
    ADD CONSTRAINT fk_item_notes_author
    FOREIGN KEY (author_id) REFERENCES users(id);

ALTER TABLE audit_records
    ADD CONSTRAINT fk_audit_records_user
    FOREIGN KEY (user_id) REFERENCES users(id);

-- 8. Связь медицинского осмотра с профилем врача
ALTER TABLE medical_examination
    ADD CONSTRAINT fk_medical_examination_doctor
        FOREIGN KEY (doctor_uuid) REFERENCES doctors(id);

-- 9. Индексы для связей
CREATE INDEX idx_user_roles_role_id ON user_roles(role_id);
CREATE INDEX idx_doctors_user_id ON doctors(user_id);