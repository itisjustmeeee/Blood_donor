CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- API identity fields linked to legacy serial keys
ALTER TABLE blood_group ADD COLUMN IF NOT EXISTS api_id UUID;
UPDATE blood_group SET api_id=gen_random_uuid() WHERE api_id IS NULL;
ALTER TABLE blood_group ALTER COLUMN api_id SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_blood_group_api_id ON blood_group(api_id);
ALTER TABLE blood_group ADD COLUMN IF NOT EXISTS code VARCHAR(20);
ALTER TABLE blood_group ADD COLUMN IF NOT EXISTS name VARCHAR(100);
ALTER TABLE blood_group ADD COLUMN IF NOT EXISTS enabled BOOLEAN NOT NULL DEFAULT TRUE;
UPDATE blood_group SET code=blood_type||rh_factor,
 name=CASE blood_type||rh_factor
  WHEN '0+' THEN 'I положительная' WHEN '0-' THEN 'I отрицательная'
  WHEN 'A+' THEN 'II положительная' WHEN 'A-' THEN 'II отрицательная'
  WHEN 'B+' THEN 'III положительная' WHEN 'B-' THEN 'III отрицательная'
  WHEN 'AB+' THEN 'IV положительная' WHEN 'AB-' THEN 'IV отрицательная' END
WHERE code IS NULL OR name IS NULL;
ALTER TABLE blood_group ALTER COLUMN code SET NOT NULL;
ALTER TABLE blood_group ALTER COLUMN name SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_blood_group_code ON blood_group(code);

ALTER TABLE donor ADD COLUMN IF NOT EXISTS api_id UUID;
UPDATE donor SET api_id=gen_random_uuid() WHERE api_id IS NULL;
ALTER TABLE donor ALTER COLUMN api_id SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_donor_api_id ON donor(api_id);
ALTER TABLE donor ADD COLUMN IF NOT EXISTS blood_group_uuid UUID;
UPDATE donor d SET blood_group_uuid=g.api_id FROM blood_group g WHERE g.blood_group_id=d.blood_group_id;
ALTER TABLE donor ADD COLUMN IF NOT EXISTS gender_text VARCHAR(20);
UPDATE donor SET gender_text=gender::TEXT WHERE gender_text IS NULL;
ALTER TABLE donor ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE donor ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE donor ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE donor ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
CREATE INDEX IF NOT EXISTS ix_donor_search ON donor(full_name,email,blood_group_uuid);

ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS api_id UUID;
UPDATE donation_request SET api_id=gen_random_uuid() WHERE api_id IS NULL;
ALTER TABLE donation_request ALTER COLUMN api_id SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_request_api_id ON donation_request(api_id);
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS donor_uuid UUID;
UPDATE donation_request r SET donor_uuid=d.api_id FROM donor d WHERE d.donor_id=r.donor_id;
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS external_code VARCHAR(50);
UPDATE donation_request SET external_code='REQ-'||LPAD(request_id::TEXT,6,'0') WHERE external_code IS NULL;
ALTER TABLE donation_request ALTER COLUMN external_code SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_request_external_code ON donation_request(external_code);
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS status VARCHAR(30);
UPDATE donation_request SET status=request_status::TEXT WHERE status IS NULL;
ALTER TABLE donation_request ALTER COLUMN status SET NOT NULL;
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS urgent BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS priority_score INT NOT NULL DEFAULT 0;
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS blood_volume_goal INT NOT NULL DEFAULT 450;
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS description VARCHAR(500);
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS archived BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE donation_request ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE donation_request ADD CONSTRAINT chk_request_status CHECK (status IN ('created','confirmed','completed','cancelled'));
ALTER TABLE donation_request ADD CONSTRAINT chk_request_volume CHECK (blood_volume_goal BETWEEN 1 AND 450);
CREATE INDEX IF NOT EXISTS ix_requests_search ON donation_request(external_code,status,urgent,archived);
CREATE INDEX IF NOT EXISTS ix_requests_donor ON donation_request(donor_uuid);
CREATE INDEX IF NOT EXISTS ix_requests_date ON donation_request(donation_date);

CREATE TABLE IF NOT EXISTS doctors (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), full_name VARCHAR(150) NOT NULL,
 specialization VARCHAR(100), email VARCHAR(150) NOT NULL UNIQUE, active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at TIMESTAMP NOT NULL DEFAULT now(), updated_at TIMESTAMP NOT NULL DEFAULT now(), version BIGINT NOT NULL DEFAULT 0
);

ALTER TABLE medical_examination ADD COLUMN IF NOT EXISTS api_id UUID;
UPDATE medical_examination SET api_id=gen_random_uuid() WHERE api_id IS NULL;
ALTER TABLE medical_examination ALTER COLUMN api_id SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_examination_api_id ON medical_examination(api_id);
ALTER TABLE medical_examination ADD COLUMN IF NOT EXISTS request_uuid UUID;
UPDATE medical_examination e SET request_uuid=r.api_id FROM donation_request r WHERE r.request_id=e.request_id;
ALTER TABLE medical_examination ADD COLUMN IF NOT EXISTS doctor_uuid UUID;
ALTER TABLE medical_examination ADD COLUMN IF NOT EXISTS admission_status_text VARCHAR(30);
UPDATE medical_examination SET admission_status_text=admission_status::TEXT WHERE admission_status_text IS NULL;
ALTER TABLE medical_examination ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE medical_examination ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE medical_examination ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE blood_batch ADD COLUMN IF NOT EXISTS api_id UUID;
UPDATE blood_batch SET api_id=gen_random_uuid() WHERE api_id IS NULL;
ALTER TABLE blood_batch ALTER COLUMN api_id SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_batch_api_id ON blood_batch(api_id);
ALTER TABLE blood_batch ADD COLUMN IF NOT EXISTS blood_group_uuid UUID;
UPDATE blood_batch b SET blood_group_uuid=g.api_id FROM blood_group g WHERE g.blood_group_id=b.blood_group_id;
ALTER TABLE blood_batch ADD COLUMN IF NOT EXISTS status_text VARCHAR(30);
UPDATE blood_batch SET status_text=status::TEXT WHERE status_text IS NULL;
ALTER TABLE blood_batch ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE blood_batch ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE blood_batch ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE blood_batch ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE donation ADD COLUMN IF NOT EXISTS api_id UUID;
UPDATE donation SET api_id=gen_random_uuid() WHERE api_id IS NULL;
ALTER TABLE donation ALTER COLUMN api_id SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_donation_api_id ON donation(api_id);
ALTER TABLE donation ADD COLUMN IF NOT EXISTS examination_uuid UUID;
UPDATE donation d SET examination_uuid=e.api_id FROM medical_examination e WHERE e.examination_id=d.examination_id;
ALTER TABLE donation ADD COLUMN IF NOT EXISTS batch_uuid UUID;
UPDATE donation d SET batch_uuid=b.api_id FROM blood_batch b WHERE b.batch_id=d.batch_id;
ALTER TABLE donation ADD COLUMN IF NOT EXISTS donation_type_text VARCHAR(30);
UPDATE donation SET donation_type_text=donation_type::TEXT WHERE donation_type_text IS NULL;
ALTER TABLE donation ADD COLUMN IF NOT EXISTS result_text VARCHAR(30);
UPDATE donation SET result_text=result::TEXT WHERE result_text IS NULL;
ALTER TABLE donation ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE donation ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE donation ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE donation ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS roles (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), name VARCHAR(30) UNIQUE NOT NULL CHECK(name IN ('ROLE_DONOR','ROLE_EDITOR','ROLE_ADMIN'))
);
CREATE TABLE IF NOT EXISTS users (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), username VARCHAR(100) UNIQUE NOT NULL,
 full_name VARCHAR(150) NOT NULL, password_hash VARCHAR(100) NOT NULL,
 active BOOLEAN NOT NULL DEFAULT TRUE, temporary_password BOOLEAN NOT NULL DEFAULT FALSE,
 failed_attempts INT NOT NULL DEFAULT 0, locked_until TIMESTAMP,
 created_at TIMESTAMP NOT NULL DEFAULT now(), updated_at TIMESTAMP NOT NULL DEFAULT now(), version BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS user_roles (
 user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
 PRIMARY KEY(user_id,role_id)
);
CREATE TABLE IF NOT EXISTS refresh_sessions (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 token_hash VARCHAR(64) UNIQUE NOT NULL, expires_at TIMESTAMP NOT NULL, revoked BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS tags (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), name VARCHAR(50) UNIQUE NOT NULL);
CREATE TABLE IF NOT EXISTS donation_request_tags (
 request_id UUID NOT NULL REFERENCES donation_request(api_id) ON DELETE CASCADE,
 tag_id UUID NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
 PRIMARY KEY(request_id,tag_id)
);
CREATE TABLE IF NOT EXISTS item_notes (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), request_id UUID NOT NULL REFERENCES donation_request(api_id) ON DELETE CASCADE,
 author_id UUID REFERENCES users(id), text VARCHAR(1000) NOT NULL, pinned BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP NOT NULL DEFAULT now(), updated_at TIMESTAMP NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS audit_records (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), correlation_id VARCHAR(64), user_id UUID REFERENCES users(id),
 event_type VARCHAR(100) NOT NULL, entity_type VARCHAR(100) NOT NULL, entity_uuid UUID,
 description VARCHAR(1000), created_at TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS ix_audit_created ON audit_records(created_at DESC);
CREATE INDEX IF NOT EXISTS ix_audit_event ON audit_records(event_type,entity_type);

INSERT INTO roles(name) VALUES ('ROLE_DONOR'),('ROLE_EDITOR'),('ROLE_ADMIN') ON CONFLICT(name) DO NOTHING;
INSERT INTO tags(name) VALUES ('срочно'),('повторная'),('контроль') ON CONFLICT(name) DO NOTHING;

ALTER TABLE blood_group ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE blood_group ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT now();

ALTER TABLE donation_request ALTER COLUMN donor_id DROP NOT NULL;
ALTER TABLE medical_examination ALTER COLUMN request_id DROP NOT NULL;
ALTER TABLE blood_batch ALTER COLUMN blood_group_id DROP NOT NULL;
ALTER TABLE donation ALTER COLUMN examination_id DROP NOT NULL;
ALTER TABLE donation ALTER COLUMN batch_id DROP NOT NULL;
ALTER TABLE donor ALTER COLUMN blood_group_id DROP NOT NULL;
ALTER TABLE donor ALTER COLUMN role DROP NOT NULL;
ALTER TABLE donor ALTER COLUMN gender DROP NOT NULL;
ALTER TABLE donor ALTER COLUMN password_hash DROP NOT NULL;
ALTER TABLE donation_request ALTER COLUMN request_status DROP NOT NULL;
ALTER TABLE medical_examination ALTER COLUMN admission_status DROP NOT NULL;
ALTER TABLE blood_batch ALTER COLUMN status DROP NOT NULL;
ALTER TABLE donation ALTER COLUMN donation_type DROP NOT NULL;
ALTER TABLE donation ALTER COLUMN result DROP NOT NULL;
