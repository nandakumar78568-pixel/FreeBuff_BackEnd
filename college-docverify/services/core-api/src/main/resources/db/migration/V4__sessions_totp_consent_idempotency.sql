-- Phase 1 / slice 3: staff TOTP and lockout, refresh tokens, consents, idempotency keys.

ALTER TABLE users
    ADD COLUMN totp_secret    VARCHAR(200),                       -- AES-GCM encrypted, never plain text
    ADD COLUMN totp_enabled   BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN last_totp_step BIGINT,                             -- a code can only be used once
    ADD COLUMN failed_logins  INTEGER     NOT NULL DEFAULT 0,
    ADD COLUMN locked_until   TIMESTAMPTZ;

CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id),
    family_id  UUID        NOT NULL,                              -- all tokens that came from one login
    token_hash VARCHAR(64) NOT NULL UNIQUE,                       -- SHA-256 of the token; the token itself is never stored
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    version    BIGINT      NOT NULL
);
CREATE INDEX idx_refresh_family ON refresh_tokens (family_id);
CREATE INDEX idx_refresh_user ON refresh_tokens (user_id);

CREATE TABLE consents (
    id             UUID PRIMARY KEY,
    user_id        UUID        NOT NULL REFERENCES users (id),
    purpose        VARCHAR(40) NOT NULL,
    notice_version VARCHAR(40) NOT NULL,
    granted_at     TIMESTAMPTZ NOT NULL,
    withdrawn_at   TIMESTAMPTZ
);
-- one active consent per user and purpose
CREATE UNIQUE INDEX uq_consents_active ON consents (user_id, purpose) WHERE withdrawn_at IS NULL;

CREATE TABLE idempotency_keys (
    id           UUID PRIMARY KEY,
    user_id      UUID         NOT NULL,
    idem_key     VARCHAR(100) NOT NULL,
    method       VARCHAR(10)  NOT NULL,
    path         VARCHAR(200) NOT NULL,
    status       INTEGER,                                         -- null while the first request is still running
    content_type VARCHAR(100),
    location     VARCHAR(300),
    etag         VARCHAR(100),
    body         TEXT,
    created_at   TIMESTAMPTZ  NOT NULL,
    completed_at TIMESTAMPTZ,
    CONSTRAINT uq_idempotency UNIQUE (user_id, idem_key)
);