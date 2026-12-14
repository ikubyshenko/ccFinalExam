CREATE TABLE IF NOT EXISTS loan_applications (
    id UUID PRIMARY KEY,
    applicant_name VARCHAR(120) NOT NULL,
    applicant_email VARCHAR(254) NOT NULL,
    requested_amount NUMERIC(15, 2) NOT NULL CHECK (requested_amount > 0),
    annual_income NUMERIC(15, 2) NOT NULL CHECK (annual_income >= 0),
    purpose VARCHAR(500) NOT NULL,
    status VARCHAR(32) NOT NULL CHECK (status IN ('SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_loan_applications_created_at
    ON loan_applications (created_at DESC);
