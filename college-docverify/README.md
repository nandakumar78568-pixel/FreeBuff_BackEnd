# College Document Verification System

Built from `College_Document_Verification_Architecture.pdf`. This repository currently contains
**slice 1 of the Core API** (Phase 1, "Foundation"). The web app and the AI service are empty folders for now.

```
apps/web/              React + TypeScript (not started)
services/core-api/     Spring Boot modular monolith  <-- this slice
services/ai-service/   FastAPI + Celery (not started)
infra/                 docker-compose (PostgreSQL)
docs/adr/              architecture decision records
```

## What slice 1 contains

| Module | What works |
|---|---|
| `identity` | Applicant login by email or mobile OTP, staff login by email + password, `GET /me`, roles in the JWT |
| `admission` | Admission categories, start an application, edit the form (PATCH with ETag / If-Match), submit, list with filters, paging and sorting, the status state machine |
| `audit` | Insert-only audit trail (DB trigger enforces it), `GET /audit-events` for AUDITOR and ADMIN |
| `notification` | `Notifier` port; a console adapter for development that prints the OTP in the log |
| `common` | problem+json errors with `traceId`, JWT security, paging, ETag helper |

Endpoints: `POST /api/v1/auth/otp-requests`, `POST /api/v1/auth/session`, `GET /api/v1/me`,
`GET /api/v1/admission-categories`, `POST|GET /api/v1/applications`, `GET|PATCH /api/v1/applications/{id}`,
`POST /api/v1/applications/{id}/submissions`, `GET /api/v1/audit-events`.
Swagger UI (dev only): http://localhost:8080/swagger-ui.html

## Run it

You need JDK 21, Maven 3.9+ and Docker.

```bash
cd infra && bash gen-secrets.sh                       # once: creates infra/.env with strong random secrets
cd infra && docker compose up -d postgres            # Freebuff stack, host port 5433 (always keep it running)
cd ../services/core-api
mvn spring-boot:run                                   # dev profile is the default; reads ../../infra/.env itself
# Port 8080 is used by the compose core-api. If the full stack runs, stop it first:
#   cd ../../infra && docker compose --profile full stop && docker compose up -d postgres
# (stop also stops postgres, so start postgres again)
# Or use another port: mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8089
# The Freebuff stack uses project name college-docverify-freebuff and port 5433.
# It runs beside the Claude stack (project college-docverify, port 5432).
# The API default DB_URL already points to localhost:5433.
mvn verify                                            # unit tests, architecture tests and integration tests
```

Secrets are not in git. `infra/.env` is gitignored; `infra/.env.example` lists the names.
Rotation steps: `docs/secrets-rotation.md`.

Dev staff accounts (created at startup, dev profile only), password `SEED_PASSWORD` from `infra/.env`
(the `gen-secrets.sh` output shows it):
`admin@`, `verifier@`, `officer@`, `auditor@` + `college.test`.

Try the applicant flow:

```bash
# 1. ask for a code; it is printed in the API log as "[DEV NOTIFIER] ..."
curl -X POST localhost:8080/api/v1/auth/otp-requests -H 'Content-Type: application/json' \
     -d '{"identifier":"asha@example.com"}'
# 2. log in with it
curl -X POST localhost:8080/api/v1/auth/session -H 'Content-Type: application/json' \
     -d '{"identifier":"asha@example.com","otp":"123456"}'
TOKEN=...   # accessToken from the answer
# 3. pick a category, start an application
curl localhost:8080/api/v1/admission-categories -H "Authorization: Bearer $TOKEN"
curl -X POST localhost:8080/api/v1/applications -H "Authorization: Bearer $TOKEN" \
     -H 'Content-Type: application/json' -d '{"categoryId":"<id>","year":2026}'
# 4. fill the form: send the ETag you got back in If-Match
curl -i -X PATCH localhost:8080/api/v1/applications/<id> -H "Authorization: Bearer $TOKEN" \
     -H 'If-Match: "0"' -H 'Content-Type: application/json' \
     -d '{"applicantName":"Asha K","dateOfBirth":"2007-03-14","parentName":"Kumar K"}'
# 5. submit
curl -i -X POST localhost:8080/api/v1/applications/<id>/submissions -H "Authorization: Bearer $TOKEN"
```

## Status of this slice (please read)

* **Verified here:** the pure-Java core (status state machine, form rules, contact-identifier parsing): 18 unit tests pass.
  All 78 Java files also pass a syntax check.
* **Not verified here:** the Spring wiring, Flyway migrations, security and ArchUnit tests have **not been compiled or run**,
  because the build sandbox cannot reach Maven Central. Run `mvn verify` first; expect to fix a few small compile or
  version issues (dependency versions were taken from the Spring Boot 4.2 and springdoc 3.1 documentation).
* **Not built yet (from the document):** staff TOTP, refresh-token rotation and `PUT/DELETE /auth/session`,
  Idempotency-Key, outbox for notifications, documents/upload/S3, checklists and rules, validation, findings, review and
  decisions, DigiLocker, dashboard. See `docs/adr/0001-core-api-structure.md`.

## Phase 2 slice: rules, validation, findings and the AI link (see ADR 0002)

| Module | What works |
|---|---|
| `validation` | Versioned rules in the database, `RuleEngine` (REQUIRED_DOCUMENT, MISSING_FIELD, DOCUMENT_EXPIRY, CROSS_DOCUMENT_MATCH), validation runs and results, `GET /applications/{id}/validation-report`, `POST /applications/{id}/validation-runs`, `GET /validation-runs/{id}`, admin rules API (`/api/v1/rules`), AI service client and internal result endpoints |
| `findings` | Advisory findings with evidence, `GET /applications/{id}/findings`, `PATCH /findings/{id}` (verifier confirms or dismisses, comment required) |
| `documents` | Extracted fields (value, confidence, page, box) and status change |
| `ai-service` | FastAPI service: `POST /internal/v1/analysis-jobs` (202), fetches the file, reads PDF text, posts `POST /internal/v1/analysis-results` |

Migration `V5__rules_validation_findings.sql` adds the tables and starter rules. AI link:
`docverify.ai.base-url`, `docverify.ai.service-token`, `docverify.ai.core-base-url`
(env `AI_SERVICE_URL`, `AI_SERVICE_TOKEN`, `CORE_API_URL`).

### Run the AI service and the service token

1. Admin issues a service token (shown once, not stored):
   ```bash
   curl -X POST localhost:8080/api/v1/service-tokens -H "Authorization: Bearer <admin access token>"
   ```
   The answer is `{"token":"...","expiresInSeconds":...}`. The token has role `SERVICE`.
2. Start the AI service with the same token:
   ```bash
   cd services/ai-service
   docker build -t docverify-ai .
   docker run -d --name docverify-ai -p 8000:8000 \
     -e AI_SERVICE_TOKEN=<token> -e CORE_API_URL=http://host.docker.internal:8080 docverify-ai
   ```
3. Start the Core API with `AI_SERVICE_URL=http://localhost:8000`, `AI_SERVICE_TOKEN=<token>`,
   `CORE_API_URL=http://host.docker.internal:8080` (so the AI container can download files).

Or run everything in containers: `cd infra && docker compose --profile full up -d --build`
(reads `infra/.env` for all secrets; the default AI token is generated by `infra/gen-secrets.sh`).

## Phase 2 slice: review and notifications (see ADR 0003)

| Module | What works |
|---|---|
| `review` | Review queue (`GET /review-queue`, priority first), assignment (`POST /applications/{id}/assignments`), human decisions (`POST /applications/{id}/decisions`: APPROVE, REQUEST_CORRECTION with deadline, REJECT; reason always required), decision history (`GET /applications/{id}/decisions`) |
| `notification` | Outbox (`outbox_events`) written in the same transaction as the change, scheduled dispatcher with retry, `notifications` table, SMTP email adapter and HTTP SMS adapter (console adapters in dev/test), `GET /notifications` for admin and auditor |
| `admission` | Status moves after submission: SUBMITTED -> PROCESSING -> UNDER_REVIEW, assignment and correction deadline on the application |

Roles: a verifier can request a correction; only an admission officer can approve or reject.
Migration `V6__review_notification_outbox.sql` adds the tables and columns.
Email and SMS settings: `EMAIL_ENABLED`, `SMTP_*`, `EMAIL_FROM`, `SMS_GATEWAY_URL`, `SMS_API_KEY`.
In dev these messages are printed in the log as `[DEV NOTIFIER] ...`. Setup and free provider
choices (Brevo SMTP, DLT for SMS): `docs/registration-email-sms.md`.

## Phase 2 slice: source verification (see ADR 0004)

| Module | What works |
|---|---|
| `verification` | `VerificationProvider` port with DigiLocker, QR and Manual adapters; `POST /documents/{id}/verification-requests` (202 + `Location`), `GET /verification-requests/{id}`, manual queue `GET /verification-requests?status=MANUAL_REVIEW_REQUIRED`, manual resolution `PATCH /verification-requests/{id}` with `{status, note}` |

Provider choice by document type: DigiLocker for marksheets, degree/diploma/transfer certificates and
entrance score cards; QR for community/income certificates and ID proof
(`DVQR.<payload>.<HMAC-SHA256>` line read by the AI service); manual for photo and signature and
as fallback.
DigiLocker uses the real API Setu requester OAuth flow (consent redirect with PKCE, token
exchange, issued-document list, file download, sha256 compare against the uploaded file):
applicant `POST /api/v1/digilocker/links` returns the DigiLocker consent URL, DigiLocker returns
to the public `GET /api/v1/digilocker/callback`, and the provider runs on
`POST /api/v1/documents/{id}/verification-requests`. Different issued copy or no matching issued
document goes to the manual queue. Registration steps: `docs/registration-digilocker.md`.
External calls use retry (3 attempts, growing wait) and a per-provider circuit breaker (opens after
3 failed calls for 30 s, then one trial call). Failure gives document status `SOURCE_UNAVAILABLE`.
With `CIRCUIT_REDIS_URL` set, the circuit state is shared in Redis across API instances (compose
default `redis://redis:6379/1`); if Redis is down the API falls back to local state.
Settings: `DIGILOCKER_CLIENT_ID`, `DIGILOCKER_CLIENT_SECRET`, `DIGILOCKER_REDIRECT_URI`,
`DIGILOCKER_API_BASE_URL` (optional), `QR_SECRET` (at least 32 characters in production; generated by `infra/gen-secrets.sh`).
Migrations `V7__verification_requests.sql` and `V9__digilocker_links.sql` add the tables.

## Phase 2 slice: reporting, public certificate and document links (see ADR 0005)

| Module / part | What works |
|---|---|
| `reporting` | Staff dashboard `GET /api/v1/dashboard/summary` (counts by status, category, severity, verification queue; staff roles only), certificate code on approval (`DVC-<16 hex>`), private `GET /api/v1/applications/{id}/certificate`, public check `GET /api/v1/public/certificates/{code}` (masked name, no date of birth) |
| `documents` | Short-lived download links `POST /api/v1/documents/{id}/download-links` (201): S3 presigned URL, or signed public API URL with local storage; `GET /api/v1/public/documents/{id}/content?version=..&expires=..&signature=..`; expired or changed link returns 403 |
| storage | `STORAGE_TYPE=local` (default) or `s3`; S3 settings `S3_ENDPOINT`, `S3_REGION`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_PATH_STYLE`; link lifetime `STORAGE_LINK_TTL_SECONDS` (default 300) |

Production profile defaults to `s3`. `infra/docker-compose.yml` runs SeaweedFS (free S3-compatible
server, Apache-2.0) on port 8333 and creates the bucket `docverify`. The S3 gateway requires the
same key pair as the API (`S3_ACCESS_KEY`, `S3_SECRET_KEY`), so unsigned or changed links get 403.
Migration `V8__reporting_public_certificates.sql` adds the table.

## Phase 2 slice: AI checks and Celery worker (see ADR 0006)

AI service (all free and open source): Tesseract OCR + pypdfium2 for images and scanned PDFs;
tamper check (editor metadata + error-level analysis, OpenCV/Pillow); dHash perceptual hash;
QR decode with OpenCV; photo check (face count and minimum size, Haar cascade); signature ink check.
Markers go back to the Core API, which raises advisory findings: `TAMPER_SUSPECTED` (HIGH),
`DUPLICATE_DOCUMENT` (HIGH for the same sha256, MEDIUM for the same perceptual hash in another
application), `PHOTO_CHECK` (MEDIUM) and `DOCUMENT_TYPE_MISMATCH` (HIGH).

Celery + Redis run the jobs in the background (`ai-worker` in compose). Settings: `AI_BROKER_URL`
(default `redis://localhost:6379/0`; empty runs jobs in the API process), `AI_TASK_ALWAYS_EAGER`.

## Phase 2 slice: quality (see ADR 0007 and docs/security-scans.md)

* Integration tests with Testcontainers and a real PostgreSQL (`CoreApiIntegrationTest`), the S3
  adapter with SeaweedFS (`S3StorageIntegrationTest`) and the OpenAPI contract
  (`OpenApiContractTest`, file `docs/openapi.yaml`).
* Regenerate the contract: `mvn -B test -Dtest=OpenApiContractTest -Dopenapi.update=true`.
* Free security scans: pip-audit, Trivy, CodeQL (`.github/workflows/security.yml`) and OWASP ZAP
  baseline (local). Commands and latest results: `docs/security-scans.md`.

## Operations: backups, retention and security scans

* Backups: `bash infra/backup/backup.sh` (PostgreSQL dump + SeaweedFS bucket copy into
  `infra/backups/`, old backups pruned after `BACKUP_RETENTION_DAYS`, default 14).
  Restore: `bash infra/backup/restore.sh [dump] [--storage]`.
* Document retention: `bash infra/backup/retention.sh` (dry run) and `--apply` deletes stored
  files older than `RETENTION_DAYS` (default 365); database rows stay.
* Bucket policy: SeaweedFS identity in compose; `infra/s3/bucket-policy.json` for Amazon S3.
  Details and schedules: `docs/backup-restore.md`.
* Security headers on Core API and AI service (CSP, Referrer-Policy, Permissions-Policy,
  Cross-Origin-Resource-Policy/Opener-Policy, no server version header).
* OWASP ZAP baseline and API scan run against the live stack; results and commands:
  `docs/security-scans.md`, ADR 0008.
* HTTPS: Caddy reverse proxy on ports 80/443 (`infra/Caddyfile`). Local `https://localhost` uses
  Caddy's local CA; production gets a Let's Encrypt certificate with `SITE_ADDRESS`. Refresh cookie
  is `Secure` by default in compose and in the `prod` profile. Details: `docs/https-proxy.md`.
* Secrets: none in git. `bash infra/gen-secrets.sh` writes `infra/.env` (gitignored) with strong
  random values; `prod` refuses weak or missing `JWT_SECRET`, `TOTP_KEY` and `QR_SECRET`.
  Rotation plan: `docs/secrets-rotation.md`.
* Virus scanning: ClamAV runs in the `full` profile (`CLAMAV_ENABLED=true`, host `clamav`); every
  upload is scanned and refused when an infection is found (`malware-detected`). If clamd is down,
  uploads are refused (fail closed, HTTP 503 `scanner-unavailable`). Signatures are kept in the
  `clamavdata` volume; the first start takes a few minutes. The `prod` profile requires ClamAV.
  With `mvn spring-boot:run`, start ClamAV yourself (`docker compose up -d clamav` and set
  `CLAMAV_ENABLED=true`, `CLAMAV_HOST=localhost`).

## Next slices

1. OCR language packs and a trained field model; stronger face and liveness checks.
2. A web front end for applicants, reviewers and the public check page.

Registration steps done by the college: `docs/registration-digilocker.md` (API Setu requester)
and `docs/registration-email-sms.md` (SMTP and SMS gateway).
