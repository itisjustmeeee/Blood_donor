CREATE EXTENSION IF NOT EXISTS pgcrypto;

ALTER TABLE donor ADD COLUMN IF NOT EXISTS api_id UUID;
UPDATE donor SET api_id = gen_random_uuid() WHERE api_id IS NULL;
ALTER TABLE donor ALTER COLUMN api_id SET NOT NULL;
ALTER TABLE donor ALTER COLUMN api_id SET DEFAULT gen_random_uuid();
CREATE UNIQUE INDEX IF NOT EXISTS ux_donor_api_id ON donor(api_id);

ALTER TABLE donor ADD COLUMN IF NOT EXISTS role_text VARCHAR(20);
UPDATE donor SET role_text = CASE role::TEXT
    WHEN 'doctor' THEN 'doctor'
    ELSE 'donor'
END WHERE role_text IS NULL;

ALTER TABLE donor ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE donor ADD COLUMN IF NOT EXISTS temporary_password BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE donor ADD COLUMN IF NOT EXISTS failed_attempts INT NOT NULL DEFAULT 0;
ALTER TABLE donor ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP;
ALTER TABLE donor ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE donor ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE donor ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

DROP TABLE IF EXISTS doctors CASCADE;
DROP TABLE IF EXISTS refresh_sessions CASCADE;
DROP TABLE IF EXISTS item_notes CASCADE;
DROP TABLE IF EXISTS audit_records CASCADE;
DROP TABLE IF EXISTS user_roles CASCADE;
DROP TABLE IF EXISTS users CASCADE;
DROP TABLE IF EXISTS roles CASCADE;

CREATE TABLE refresh_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES donor(api_id) ON DELETE CASCADE,
    token_hash VARCHAR(64) UNIQUE NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE item_notes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID NOT NULL REFERENCES donation_request(api_id) ON DELETE CASCADE,
    author_id UUID REFERENCES donor(api_id) ON DELETE SET NULL,
    text VARCHAR(1000) NOT NULL,
    pinned BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE audit_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    correlation_id VARCHAR(64),
    user_id UUID REFERENCES donor(api_id) ON DELETE SET NULL,
    event_type VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_uuid UUID,
    description VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX ix_audit_created ON audit_records(created_at DESC);
CREATE INDEX ix_audit_event ON audit_records(event_type, entity_type);
CREATE INDEX IF NOT EXISTS ix_donor_role ON donor(role_text, active);

ALTER TABLE donation_request ALTER COLUMN external_code SET DEFAULT ('REQ-' || gen_random_uuid()::text);
ALTER TABLE donation_request ALTER COLUMN status SET DEFAULT 'created';
ALTER TABLE donation_request ALTER COLUMN urgent SET DEFAULT FALSE;
ALTER TABLE donation_request ALTER COLUMN priority_score SET DEFAULT 0;
ALTER TABLE donation_request ALTER COLUMN blood_volume_goal SET DEFAULT 450;
ALTER TABLE donation_request ALTER COLUMN archived SET DEFAULT FALSE;
ALTER TABLE medical_examination ALTER COLUMN admission_status_text SET DEFAULT 'pending';
ALTER TABLE blood_batch ALTER COLUMN status_text SET DEFAULT 'available';
ALTER TABLE donation ALTER COLUMN donation_type_text SET DEFAULT 'whole_blood';
ALTER TABLE donation ALTER COLUMN result_text SET DEFAULT 'successful';

ALTER TABLE donation_request ALTER COLUMN api_id SET DEFAULT gen_random_uuid();
ALTER TABLE medical_examination ALTER COLUMN api_id SET DEFAULT gen_random_uuid();
ALTER TABLE blood_batch ALTER COLUMN api_id SET DEFAULT gen_random_uuid();
ALTER TABLE donation ALTER COLUMN api_id SET DEFAULT gen_random_uuid();


INSERT INTO donor(full_name, age, role, gender, weight, email, password_hash, blood_group_id)
SELECT 'Иванов Иван Иванович', 36, 'donor'::user_role, 'male'::gender, 82,
       'test.multi@example.com', crypt('password', gen_salt('bf')),
       bg.blood_group_id
FROM blood_group bg WHERE bg.blood_type = 'A' AND bg.rh_factor = '+'
ON CONFLICT(email) DO UPDATE SET role = 'donor'::user_role, role_text = 'donor', active = TRUE;

INSERT INTO donor(full_name, age, role, gender, weight, email, password_hash, blood_group_id)
SELECT 'Петрова Анна Сергеевна', 31, 'donor'::user_role, 'female'::gender, 64,
       'test.examination@example.com', crypt('password', gen_salt('bf')),
       bg.blood_group_id
FROM blood_group bg WHERE bg.blood_type = '0' AND bg.rh_factor = '+'
ON CONFLICT(email) DO UPDATE SET role = 'donor'::user_role, role_text = 'donor', active = TRUE;

INSERT INTO donor(full_name, age, role, gender, weight, email, password_hash, blood_group_id)
SELECT 'Сидоров Алексей Павлович', 33, 'donor'::user_role, 'male'::gender, 90,
       'test.accepted@example.com', crypt('password', gen_salt('bf')),
       bg.blood_group_id
FROM blood_group bg WHERE bg.blood_type = 'B' AND bg.rh_factor = '+'
ON CONFLICT(email) DO UPDATE SET role = 'donor'::user_role, role_text = 'donor', active = TRUE;

INSERT INTO donor(full_name, age, role, gender, weight, email, password_hash, blood_group_id)
SELECT 'Кузнецова Мария Андреевна', 28, 'donor'::user_role, 'female'::gender, 58,
       'test.rejected@example.com', crypt('password', gen_salt('bf')),
       bg.blood_group_id
FROM blood_group bg WHERE bg.blood_type = 'AB' AND bg.rh_factor = '+'
ON CONFLICT(email) DO UPDATE SET role = 'donor'::user_role, role_text = 'donor', active = TRUE;

INSERT INTO donor(full_name, age, role, gender, weight, email, password_hash, blood_group_id)
SELECT 'Врачова Елена Игоревна', 39, 'doctor'::user_role, 'female'::gender, 61,
       'test.doctor@example.com', crypt('password', gen_salt('bf')),
       bg.blood_group_id
FROM blood_group bg WHERE bg.blood_type = '0' AND bg.rh_factor = '-'
ON CONFLICT(email) DO UPDATE SET role = 'doctor'::user_role, role_text = 'doctor', active = TRUE;

UPDATE donor SET password_hash = crypt('password', gen_salt('bf')),
                 active = TRUE,
                 temporary_password = FALSE,
                 failed_attempts = 0,
                 locked_until = NULL,
                 role_text = CASE role::TEXT WHEN 'doctor' THEN 'doctor' ELSE 'donor' END
WHERE email IN (
    'test.multi@example.com', 'test.examination@example.com',
    'test.accepted@example.com', 'test.rejected@example.com',
    'test.doctor@example.com', 'ivanov@example.com', 'petrova@example.com',
    'doctor@example.com'
);

INSERT INTO donation_request(donor_id, donation_date, request_status)
SELECT d.donor_id, CURRENT_DATE - i, CASE WHEN i <= 2 THEN 'completed' ELSE 'confirmed' END::request_status
FROM donor d
CROSS JOIN generate_series(0, 6) i
WHERE d.email = 'test.multi@example.com'
AND NOT EXISTS (
    SELECT 1 FROM donation_request r
    WHERE r.donor_id = d.donor_id
      AND r.donation_date = CURRENT_DATE - i
);

INSERT INTO donation_request(donor_id, donation_date, request_status)
SELECT d.donor_id, CURRENT_DATE - 3, 'confirmed'::request_status
FROM donor d WHERE d.email = 'test.examination@example.com'
AND NOT EXISTS (SELECT 1 FROM donation_request r WHERE r.donor_id = d.donor_id);

INSERT INTO donation_request(donor_id, donation_date, request_status)
SELECT d.donor_id, CURRENT_DATE - 2, 'completed'::request_status
FROM donor d WHERE d.email = 'test.accepted@example.com'
AND NOT EXISTS (SELECT 1 FROM donation_request r WHERE r.donor_id = d.donor_id);

INSERT INTO donation_request(donor_id, donation_date, request_status)
SELECT d.donor_id, CURRENT_DATE - 1, 'confirmed'::request_status
FROM donor d WHERE d.email = 'test.rejected@example.com'
AND NOT EXISTS (SELECT 1 FROM donation_request r WHERE r.donor_id = d.donor_id);

INSERT INTO medical_examination(request_id, examination_date, hemoglobin, blood_pressure, conclusion, admission_status)
SELECT r.request_id, r.donation_date,
       CASE WHEN d.email = 'test.rejected@example.com' THEN 110.00
            WHEN d.email = 'test.accepted@example.com' THEN 150.00
            ELSE 145.00 END,
       CASE WHEN d.email = 'test.rejected@example.com' THEN '118/75' ELSE '120/80' END,
       CASE WHEN d.email = 'test.rejected@example.com'
            THEN 'Требуется повторное обследование'
            ELSE 'Противопоказаний не выявлено' END,
       CASE WHEN d.email = 'test.rejected@example.com' THEN 'rejected'::admission_status
            WHEN d.email = 'test.examination@example.com' THEN 'pending'::admission_status
            ELSE 'accepted'::admission_status END
FROM donation_request r
JOIN donor d ON d.donor_id = r.donor_id
WHERE d.email LIKE 'test.%@example.com'
AND NOT EXISTS (SELECT 1 FROM medical_examination e WHERE e.request_id = r.request_id);

INSERT INTO donation(examination_id, batch_id, donation_date, blood_volume, donation_type, result)
SELECT e.examination_id, bb.batch_id, r.donation_date, 450,
       'whole_blood'::donation_type, 'successful'::donation_result
FROM medical_examination e
JOIN donation_request r ON r.request_id = e.request_id
JOIN donor d ON d.donor_id = r.donor_id
JOIN blood_batch bb ON bb.batch_number = CASE
    WHEN d.email = 'test.accepted@example.com' THEN 'AUTO-ABP'
    ELSE 'AUTO-AP'
END
WHERE d.email IN ('test.multi@example.com', 'test.accepted@example.com')
AND e.admission_status = 'accepted'
AND NOT EXISTS (SELECT 1 FROM donation x WHERE x.examination_id = e.examination_id)
LIMIT 3;

