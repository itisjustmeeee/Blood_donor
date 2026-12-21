CREATE TABLE medical_examination_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    donor_uuid UUID NOT NULL REFERENCES donor(api_id),
    requested_date DATE NOT NULL,
    note VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'pending'
        CHECK (status IN ('pending', 'approved', 'rejected', 'cancelled')),
    review_comment VARCHAR(500),
    reviewed_by UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX ix_exam_requests_donor
    ON medical_examination_requests(donor_uuid, created_at DESC);
CREATE INDEX ix_exam_requests_status
    ON medical_examination_requests(status, requested_date);

ALTER TABLE medical_examination
    ADD COLUMN appointment_request_uuid UUID
        REFERENCES medical_examination_requests(id);

CREATE UNIQUE INDEX ux_medical_examination_appointment_request
    ON medical_examination(appointment_request_uuid)
    WHERE appointment_request_uuid IS NOT NULL;

ALTER TABLE donation
    ADD COLUMN donation_request_uuid UUID REFERENCES donation_request(api_id);

CREATE UNIQUE INDEX ux_donation_request_donation
    ON donation(donation_request_uuid)
    WHERE donation_request_uuid IS NOT NULL;
