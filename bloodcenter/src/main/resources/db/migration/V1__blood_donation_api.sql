CREATE EXTENSION IF NOT EXISTS pgcrypto;

DO $$ BEGIN CREATE TYPE user_role AS ENUM ('donor','doctor'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE gender AS ENUM ('male','female','other'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE admission_status AS ENUM ('pending','accepted','rejected','cancelled'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE request_status AS ENUM ('created','confirmed','completed','cancelled'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE donation_type AS ENUM ('whole_blood','plasma','platelets'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE batch_status AS ENUM ('available','reserved','used','expired','disposed'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE donation_result AS ENUM ('successful','unsuccessful'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;

CREATE TABLE IF NOT EXISTS blood_group (
  blood_group_id SERIAL PRIMARY KEY,
  blood_type VARCHAR(2) NOT NULL,
  rh_factor CHAR(1) NOT NULL,
  CONSTRAINT chk_blood_type CHECK (blood_type IN ('A','B','AB','0')),
  CONSTRAINT chk_rh_factor CHECK (rh_factor IN ('+','-')),
  CONSTRAINT uq_blood_group UNIQUE (blood_type,rh_factor)
);

CREATE TABLE IF NOT EXISTS donor (
  donor_id SERIAL PRIMARY KEY,
  full_name VARCHAR(150) NOT NULL,
  age INT NOT NULL,
  role user_role NOT NULL,
  gender gender NOT NULL,
  weight INT NOT NULL,
  email VARCHAR(100) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  blood_group_id INT NOT NULL,
  CONSTRAINT fk_donor_blood_group FOREIGN KEY (blood_group_id) REFERENCES blood_group(blood_group_id),
  CONSTRAINT chk_donor_weight CHECK (weight >= 50),
  CONSTRAINT chk_donor_age CHECK (age >= 18)
);

CREATE TABLE IF NOT EXISTS donation_request (
  request_id SERIAL PRIMARY KEY,
  donor_id INT NOT NULL,
  donation_date DATE NOT NULL,
  request_status request_status NOT NULL,
  CONSTRAINT fk_request_donor FOREIGN KEY (donor_id) REFERENCES donor(donor_id)
);

CREATE TABLE IF NOT EXISTS medical_examination (
  examination_id SERIAL PRIMARY KEY,
  request_id INT NOT NULL UNIQUE,
  examination_date DATE NOT NULL,
  hemoglobin DECIMAL(5,2),
  blood_pressure VARCHAR(20),
  conclusion VARCHAR(200),
  admission_status admission_status NOT NULL,
  CONSTRAINT fk_examination_request FOREIGN KEY (request_id) REFERENCES donation_request(request_id),
  CONSTRAINT chk_hemoglobin CHECK (hemoglobin IS NULL OR hemoglobin > 0)
);

CREATE TABLE IF NOT EXISTS blood_batch (
  batch_id SERIAL PRIMARY KEY,
  blood_group_id INT NOT NULL,
  batch_number VARCHAR(50) NOT NULL UNIQUE,
  preparation_date DATE NOT NULL,
  expiration_date DATE NOT NULL,
  total_volume INT NOT NULL,
  status batch_status NOT NULL,
  CONSTRAINT fk_batch_blood_group FOREIGN KEY (blood_group_id) REFERENCES blood_group(blood_group_id),
  CONSTRAINT chk_batch_volume CHECK (total_volume > 0),
  CONSTRAINT chk_batch_dates CHECK (expiration_date > preparation_date)
);

CREATE TABLE IF NOT EXISTS donation (
  donation_id SERIAL PRIMARY KEY,
  examination_id INT NOT NULL UNIQUE,
  batch_id INT NOT NULL,
  donation_date DATE NOT NULL,
  blood_volume INT NOT NULL,
  donation_type donation_type NOT NULL,
  result donation_result NOT NULL,
  CONSTRAINT fk_donation_examination FOREIGN KEY (examination_id) REFERENCES medical_examination(examination_id),
  CONSTRAINT fk_donation_batch FOREIGN KEY (batch_id) REFERENCES blood_batch(batch_id),
  CONSTRAINT chk_donation_volume CHECK (blood_volume > 0 AND blood_volume <= 450)
);

INSERT INTO blood_group(blood_type,rh_factor) VALUES
 ('0','+'),('0','-'),('A','+'),('A','-'),('B','+'),('B','-'),('AB','+'),('AB','-')
ON CONFLICT (blood_type,rh_factor) DO NOTHING;
