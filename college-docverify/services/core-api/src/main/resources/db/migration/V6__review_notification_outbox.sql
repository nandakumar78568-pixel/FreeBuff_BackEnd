-- Phase 2 slice: review queue, decisions, outbox and notifications.

-- Assignment and correction deadline live on the application (one reviewer at a time).
ALTER TABLE applications ADD COLUMN assigned_reviewer_id UUID REFERENCES users (id);
ALTER TABLE applications ADD COLUMN assigned_at TIMESTAMPTZ;
ALTER TABLE applications ADD COLUMN correction_deadline TIMESTAMPTZ;
CREATE INDEX idx_applications_assigned ON applications (assigned_reviewer_id);

-- Human decisions only: approve, request correction or reject, always with a reason.
CREATE TABLE decisions (
    id                  UUID PRIMARY KEY,
    application_id      UUID        NOT NULL REFERENCES applications (id),
    reviewer_id         UUID        NOT NULL REFERENCES users (id),
    outcome             VARCHAR(32) NOT NULL,   -- APPROVE | REQUEST_CORRECTION | REJECT
    reason              TEXT        NOT NULL,
    correction_deadline TIMESTAMPTZ,
    decided_at          TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_decisions_application ON decisions (application_id, decided_at DESC);

-- Outbox: domain events are written here in the same transaction as the change.
CREATE TABLE outbox_events (
    id              UUID PRIMARY KEY,
    event_type      VARCHAR(64) NOT NULL,
    aggregate_type  VARCHAR(64) NOT NULL,
    aggregate_id    UUID,
    payload         TEXT        NOT NULL,   -- JSON object
    status          VARCHAR(16) NOT NULL,   -- PENDING | PROCESSED | FAILED
    attempts        INTEGER     NOT NULL DEFAULT 0,
    last_error      TEXT,
    created_at      TIMESTAMPTZ NOT NULL,
    next_attempt_at TIMESTAMPTZ NOT NULL,
    processed_at    TIMESTAMPTZ
);
CREATE INDEX idx_outbox_due ON outbox_events (status, next_attempt_at);

-- One row per message that was handed to an email or SMS adapter.
CREATE TABLE notifications (
    id              UUID PRIMARY KEY,
    outbox_event_id UUID REFERENCES outbox_events (id) ON DELETE SET NULL,
    channel         VARCHAR(16)  NOT NULL,   -- EMAIL | SMS
    template        VARCHAR(64)  NOT NULL,
    recipient       VARCHAR(254) NOT NULL,
    status          VARCHAR(16)  NOT NULL,   -- SENT | FAILED
    payload         TEXT         NOT NULL,   -- JSON object of template params (no secrets)
    error           TEXT,
    created_at      TIMESTAMPTZ  NOT NULL,
    processed_at    TIMESTAMPTZ
);
CREATE INDEX idx_notifications_recipient ON notifications (recipient, created_at DESC);
