-- Phase 2 slice: reporting, public certificate check and short-lived document links.

CREATE TABLE public_certificates (
    id             UUID PRIMARY KEY,
    code           VARCHAR(32) NOT NULL,
    application_id UUID        NOT NULL REFERENCES applications (id),
    decision_id    UUID        REFERENCES decisions (id),
    issued_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_public_certificates_code UNIQUE (code),
    CONSTRAINT uq_public_certificates_application UNIQUE (application_id)
);
CREATE INDEX idx_public_certificates_issued ON public_certificates (issued_at DESC);
