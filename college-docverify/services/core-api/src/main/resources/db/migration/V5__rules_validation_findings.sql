-- Phase 2: versioned rules, validation runs and results, extracted fields, advisory findings.

CREATE TABLE rules (
    id         UUID PRIMARY KEY,
    code       VARCHAR(64)  NOT NULL,
    name       VARCHAR(200) NOT NULL,
    type       VARCHAR(40)  NOT NULL,      -- REQUIRED_DOCUMENT | MISSING_FIELD | DOCUMENT_EXPIRY | CROSS_DOCUMENT_MATCH
    params     TEXT         NOT NULL,      -- JSON object with the rule parameters
    severity   VARCHAR(16)  NOT NULL,      -- LOW | MEDIUM | HIGH
    version    INTEGER      NOT NULL,
    active     BOOLEAN      NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_rules_code_version UNIQUE (code, version)
);
-- at most one active version per rule code
CREATE UNIQUE INDEX uq_rules_active_code ON rules (code) WHERE active;

CREATE TABLE validation_runs (
    id               UUID PRIMARY KEY,
    application_id   UUID         NOT NULL REFERENCES applications (id),
    rule_set_version VARCHAR(120) NOT NULL,
    status           VARCHAR(16)  NOT NULL,   -- RUNNING | COMPLETED | FAILED
    started_at       TIMESTAMPTZ  NOT NULL,
    finished_at      TIMESTAMPTZ,
    rules_evaluated  INTEGER      NOT NULL DEFAULT 0,
    failed_rules     INTEGER      NOT NULL DEFAULT 0,
    finding_count    INTEGER      NOT NULL DEFAULT 0,
    error_message    TEXT
);
CREATE INDEX idx_validation_runs_app ON validation_runs (application_id, started_at DESC);

CREATE TABLE validation_results (
    id           UUID PRIMARY KEY,
    run_id       UUID         NOT NULL REFERENCES validation_runs (id) ON DELETE CASCADE,
    rule_code    VARCHAR(64)  NOT NULL,
    rule_version INTEGER      NOT NULL,
    rule_name    VARCHAR(200) NOT NULL,
    outcome      VARCHAR(20)  NOT NULL,       -- PASS | FAIL | NOT_APPLICABLE
    message      TEXT         NOT NULL,
    document_id  UUID,
    created_at   TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_validation_results_run ON validation_results (run_id);

CREATE TABLE extracted_fields (
    id           UUID PRIMARY KEY,
    document_id  UUID         NOT NULL REFERENCES documents (id) ON DELETE CASCADE,
    version_id   UUID         NOT NULL REFERENCES document_versions (id) ON DELETE CASCADE,
    field_name   VARCHAR(80)  NOT NULL,
    value        TEXT,
    confidence   DOUBLE PRECISION,
    page         INTEGER,
    box_x        INTEGER,
    box_y        INTEGER,
    box_w        INTEGER,
    box_h        INTEGER,
    created_at   TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_extracted_fields_document ON extracted_fields (document_id);

CREATE TABLE findings (
    id             UUID PRIMARY KEY,
    application_id UUID        NOT NULL REFERENCES applications (id),
    run_id         UUID        REFERENCES validation_runs (id) ON DELETE SET NULL,
    document_id    UUID        REFERENCES documents (id) ON DELETE SET NULL,
    category       VARCHAR(40) NOT NULL,
    severity       VARCHAR(16) NOT NULL,
    status         VARCHAR(16) NOT NULL,       -- OPEN | CONFIRMED | DISMISSED
    advisory       BOOLEAN     NOT NULL DEFAULT TRUE,
    reason         TEXT        NOT NULL,
    evidence       TEXT        NOT NULL DEFAULT '[]',   -- JSON array of evidence items
    reviewed_by    UUID,
    reviewed_at    TIMESTAMPTZ,
    review_comment TEXT,
    created_at     TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_findings_app ON findings (application_id);
CREATE INDEX idx_findings_run ON findings (run_id);

-- Starter rules, version 1. PLACEHOLDERS: the college must confirm the real rules (PDF section 14).
INSERT INTO rules (id, code, name, type, params, severity, version, active, created_at) VALUES
    (gen_random_uuid(), 'REQ_TWELFTH_MARKSHEET', 'Twelfth marksheet is present', 'REQUIRED_DOCUMENT',
     '{"documentType":"TWELFTH_MARKSHEET"}', 'HIGH', 1, TRUE, now()),
    (gen_random_uuid(), 'REQ_TRANSFER_CERTIFICATE', 'Transfer certificate is present', 'REQUIRED_DOCUMENT',
     '{"documentType":"TRANSFER_CERTIFICATE"}', 'HIGH', 1, TRUE, now()),
    (gen_random_uuid(), 'REQ_ID_PROOF', 'Photo ID is present', 'REQUIRED_DOCUMENT',
     '{"documentType":"ID_PROOF"}', 'HIGH', 1, TRUE, now()),
    (gen_random_uuid(), 'NAME_ON_TWELFTH_MARKSHEET', 'Student name is read from the twelfth marksheet',
     'MISSING_FIELD', '{"documentType":"TWELFTH_MARKSHEET","field":"studentName"}', 'MEDIUM', 1, TRUE, now()),
    (gen_random_uuid(), 'DOB_ON_TWELFTH_MARKSHEET', 'Date of birth is read from the twelfth marksheet',
     'MISSING_FIELD', '{"documentType":"TWELFTH_MARKSHEET","field":"dateOfBirth"}', 'MEDIUM', 1, TRUE, now()),
    (gen_random_uuid(), 'EXPIRY_INCOME_CERTIFICATE', 'Income certificate must not be expired',
     'DOCUMENT_EXPIRY', '{"documentType":"INCOME_CERTIFICATE","field":"validUntil"}', 'HIGH', 1, TRUE, now()),
    (gen_random_uuid(), 'NAME_CROSS_DOCUMENT', 'Name matches across documents and the application form',
     'CROSS_DOCUMENT_MATCH',
     '{"field":"studentName","applicationField":"applicantName","documentTypes":["TWELFTH_MARKSHEET","TRANSFER_CERTIFICATE"]}',
     'HIGH', 1, TRUE, now()),
    (gen_random_uuid(), 'DOB_CROSS_DOCUMENT', 'Date of birth matches across documents and the application form',
     'CROSS_DOCUMENT_MATCH',
     '{"field":"dateOfBirth","applicationField":"dateOfBirth","documentTypes":["TWELFTH_MARKSHEET","TRANSFER_CERTIFICATE"]}',
     'HIGH', 1, TRUE, now());
