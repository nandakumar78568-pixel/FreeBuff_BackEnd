-- Phase 2 slice: source verification requests (DigiLocker, QR, manual queue).

CREATE TABLE verification_requests (
    id            UUID PRIMARY KEY,
    application_id UUID        NOT NULL REFERENCES applications (id),
    document_id   UUID         NOT NULL REFERENCES documents (id),
    provider      VARCHAR(32)  NOT NULL,      -- DIGILOCKER | QR | MANUAL
    status        VARCHAR(32)  NOT NULL,      -- PENDING | VERIFIED | MISMATCH_DETECTED | EXPIRED | SOURCE_UNAVAILABLE | MANUAL_REVIEW_REQUIRED
    source_ref    VARCHAR(200),
    detail        TEXT,
    attempts      INTEGER      NOT NULL DEFAULT 0,
    requested_by  UUID         REFERENCES users (id),
    requested_at  TIMESTAMPTZ  NOT NULL,
    responded_at  TIMESTAMPTZ,
    resolved_by   UUID         REFERENCES users (id),
    resolved_at   TIMESTAMPTZ
);
CREATE INDEX idx_verification_requests_document ON verification_requests (document_id, requested_at DESC);
CREATE INDEX idx_verification_requests_status ON verification_requests (status, requested_at);
