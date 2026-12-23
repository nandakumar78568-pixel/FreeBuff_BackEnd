-- Phase 1 / slice 1: identity, admission, audit.
-- Rule: every schema change is a new Flyway migration, written so the previous release still works.

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    name          VARCHAR(120),
    email         VARCHAR(254) UNIQUE,
    mobile        VARCHAR(20)  UNIQUE,
    role          VARCHAR(32)  NOT NULL,
    status        VARCHAR(16)  NOT NULL,
    password_hash VARCHAR(100),
    created_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT users_contact_chk CHECK (email IS NOT NULL OR mobile IS NOT NULL)
);

CREATE TABLE otp_challenges (
    id          UUID PRIMARY KEY,
    identifier  VARCHAR(254) NOT NULL,
    code_hash   VARCHAR(100) NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    attempts    INTEGER      NOT NULL DEFAULT 0,
    consumed_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_otp_identifier_created ON otp_challenges (identifier, created_at DESC);

CREATE TABLE admission_categories (
    id     UUID PRIMARY KEY,
    code   VARCHAR(32)  NOT NULL UNIQUE,
    name   VARCHAR(100) NOT NULL,
    active BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE applications (
    id             UUID PRIMARY KEY,
    applicant_id   UUID        NOT NULL REFERENCES users (id),
    category_id    UUID        NOT NULL REFERENCES admission_categories (id),
    admission_year INTEGER     NOT NULL,
    status         VARCHAR(32) NOT NULL,
    applicant_name VARCHAR(120),
    date_of_birth  DATE,
    parent_name    VARCHAR(120),
    submitted_at   TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL,
    version        BIGINT      NOT NULL          -- optimistic locking and the ETag
);
CREATE INDEX idx_applications_applicant ON applications (applicant_id);
CREATE INDEX idx_applications_status ON applications (status);
-- one live application per applicant, category and year (withdrawn ones do not count)
CREATE UNIQUE INDEX uq_applications_live
    ON applications (applicant_id, category_id, admission_year) WHERE status <> 'WITHDRAWN';

CREATE TABLE audit_events (
    id          UUID PRIMARY KEY,
    actor_id    UUID,
    actor_role  VARCHAR(32),
    action      VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id   UUID,
    details     TEXT,
    occurred_at TIMESTAMPTZ NOT NULL,
    ip          VARCHAR(64),
    trace_id    VARCHAR(32)
);
CREATE INDEX idx_audit_entity ON audit_events (entity_type, entity_id);
CREATE INDEX idx_audit_actor ON audit_events (actor_id);
CREATE INDEX idx_audit_time ON audit_events (occurred_at);

-- Append-only: even a privileged application user cannot change or delete audit rows.
-- (In production also give the application database user INSERT and SELECT only on this table.)
CREATE FUNCTION audit_events_append_only() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'audit_events is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_events_append_only
    BEFORE UPDATE OR DELETE ON audit_events
    FOR EACH ROW EXECUTE FUNCTION audit_events_append_only();
