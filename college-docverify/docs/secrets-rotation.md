# Secrets and rotation plan

No secret is stored in git. The repository holds no keys, passwords or tokens.
`infra/.env.example` lists the names with placeholders; `infra/.env` (gitignored) is the local file.

## Where secrets live

| Environment | Where the values live |
|---|---|
| Local (compose or `mvn spring-boot:run`) | `infra/.env`, made by `bash infra/gen-secrets.sh` (openssl, 64 hex chars = 256 bits) |
| Production | A secret store (for example your cloud's secret manager, HashiCorp Vault or an encrypted file outside git). Inject them as environment variables. Never put them in `docker-compose.yml`, images or docs. |

`gen-secrets.sh` creates strong random values for: `DB_PASSWORD`, `JWT_SECRET`, `TOTP_KEY`,
`QR_SECRET`, `SEED_PASSWORD`, `S3_ACCESS_KEY`, `S3_SECRET_KEY` and `AI_SERVICE_TOKEN` (an HS256
JWT signed with `JWT_SECRET`, role `SERVICE`, valid 30 days). `SEED_PASSWORD` is only for the dev
staff accounts and is never used by the `prod` profile.

To make one value by hand: `openssl rand -hex 32` (64 hex chars). Use at least 32 characters for
`JWT_SECRET`, `TOTP_KEY` and `QR_SECRET`; the API refuses to start when they are missing or too short.

Old `dev-only-*` values from earlier commits are still in git history. They are not valid any more
(they are replaced by random `.env` values) and must never be used anywhere. If the repository
was ever public, treat them as leaked and rotate as below.

## What breaks when a secret changes

| Secret | Used for | Effect of a new value | Steps |
|---|---|---|---|
| `JWT_SECRET` | Signs access tokens and service tokens | All logged-in users must log in again. Old `AI_SERVICE_TOKEN` stops working. | 1. Make a new value. 2. Make a new `AI_SERVICE_TOKEN` signed with it (rerun `gen-secrets.sh --force` locally, or in production issue `POST /api/v1/service-tokens` as ADMIN after restart and update the AI service). 3. Restart `core-api`, `ai-service`, `ai-worker`. 4. Check login and one AI analysis. |
| `TOTP_KEY` | AES-GCM key for staff TOTP secrets and DigiLocker tokens | Old TOTP secrets and DigiLocker tokens cannot be decrypted. Staff must set up the authenticator again; applicants must link DigiLocker again. | 1. Make a new value. 2. Restart `core-api`. 3. Tell staff to run TOTP setup again (`POST /api/v1/auth/totp-setups`), or ADMIN uses `POST /api/v1/users/{id}/totp-reset`. 4. Accept that old DigiLocker links are invalid. |
| `QR_SECRET` | HMAC key for `DVQR` codes on state certificates | QR codes signed with the old key fail as `MISMATCH_DETECTED` until the issuer signs with the new key. | 1. Make a new value. 2. Restart `core-api`. 3. Tell certificate issuers to publish new QR codes. |
| `DB_PASSWORD` | PostgreSQL login | The API and backup jobs cannot log in until both sides match. | 1. `ALTER USER docverify PASSWORD '<new>'` in PostgreSQL. 2. Put the same value in `.env` / secret store. 3. Restart `core-api` and run one backup. |
| `S3_ACCESS_KEY` / `S3_SECRET_KEY` | SeaweedFS or S3 login; presigned links | Old presigned links stop working (they live 5 minutes by default). | 1. Create the new key in SeaweedFS/S3. 2. Update the secret store and restart `core-api`. 3. Remove the old key. 4. Check one upload and one download link. |
| `AI_SERVICE_TOKEN` | Core API <-> AI service auth | Old token gets 401; analysis jobs fail. | 1. Create a new token. 2. Restart `core-api`, `ai-service`, `ai-worker`. |
| `SMTP_PASSWORD`, `SMS_API_KEY` | Email and SMS gateways | Old key is refused by the provider. | 1. Rotate in the provider console. 2. Update the secret store and restart `core-api`. 3. Send one test OTP. |
| `DIGILOCKER_CLIENT_SECRET` | API Setu token exchange and file fetch | DigiLocker calls fail. | 1. Ask API Setu/MeitY or the DigiLocker partner portal for a new secret. 2. Update the secret store and restart `core-api`. 3. Run one DigiLocker link flow. |
| TLS certificate | HTTPS via Caddy | - | Caddy renews Let's Encrypt certificates automatically. Local CA: `docker compose cp caddy:/data/caddy/pki/authorities/local/root.crt root.crt` and trust it on your machine. |

## Cadence and rules

* Rotate all API secrets (`JWT_SECRET`, `TOTP_KEY`, `QR_SECRET`, `DB_PASSWORD`, `S3_*`) every
  90 days, and immediately if a value leaks, a laptop is lost or a staff member with access leaves.
* Rotate provider keys (`SMTP_PASSWORD`, `SMS_API_KEY`, `DIGILOCKER_CLIENT_SECRET`) when the
  provider recommends it, or every 180 days; rotate at once on any leak.
* `AI_SERVICE_TOKEN` lives 30 days: issue a new one at least monthly (or shorten
  `service-token-ttl`).
* Do the rotation in this order: create the new value, put it in the secret store, restart the
  services, check the flow in the table, then delete the old value at the provider.
* Record each rotation (date, secret name, who did it) in your operations log. Do not write the
  value there.
* Never send secret values in chat, email, tickets or screenshots.
* Keep `infra/.env` out of backups of the project folder; back it up only in an encrypted store.
