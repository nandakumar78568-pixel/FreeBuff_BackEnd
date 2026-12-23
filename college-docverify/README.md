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
cd infra && docker compose up -d postgres
cd ../services/core-api && mvn spring-boot:run        # dev profile is the default
mvn verify                                            # unit tests + architecture tests
```

Dev staff accounts (created at startup, dev profile only), password `Dev@12345`:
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

## Next slices

1. `documents` (upload, versions, S3 storage interface, SHA-256, ClamAV hook) and `checklist` (versioned, data-driven).
2. `validation` rule engine and the contract with the AI service (`/internal/v1/analysis-jobs`).
3. `findings`, `review` queue and `decisions` (human only), correction notices.
