-- Real DigiLocker / API Setu consent links: one-time OAuth state, PKCE verifier and encrypted tokens.

CREATE TABLE digilocker_links (
    id                 UUID PRIMARY KEY,
    user_id            UUID         NOT NULL REFERENCES users (id),
    state              VARCHAR(64)  NOT NULL UNIQUE,
    code_verifier      VARCHAR(128) NOT NULL,
    status             VARCHAR(16)  NOT NULL,      -- PENDING | LINKED | FAILED
    access_token       VARCHAR(4000),              -- AES-GCM encrypted
    refresh_token      VARCHAR(4000),              -- AES-GCM encrypted
    expires_at         TIMESTAMPTZ,                -- access token expiry
    consent_valid_till TIMESTAMPTZ,                -- DigiLocker consent expiry
    created_at         TIMESTAMPTZ  NOT NULL,
    linked_at          TIMESTAMPTZ
);
CREATE INDEX idx_digilocker_links_user ON digilocker_links (user_id, linked_at DESC);
