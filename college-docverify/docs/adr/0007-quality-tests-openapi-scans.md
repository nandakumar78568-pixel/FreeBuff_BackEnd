# 0007 - Quality: real-database tests, OpenAPI contract, security scans

Status: accepted (2026-12-25)

## Context

Unit tests use mocks. The API needed tests against a real database and real S3 behaviour, a
versioned API contract, and repeated security scans with free tools only.

## Decision

* **Integration tests** use Testcontainers 2.0.5 (MIT) with `postgres:18`, free and local:
  * `CoreApiIntegrationTest`: full HTTP flow - consent, application, upload, submit, AI analysis
    results with tamper/photo/duplicate markers, findings, signed download link, approval,
    certificate, public check (masked name, no date of birth), dashboard (staff 200, applicant 403).
    `@SpringBootTest(RANDOM_PORT)` + `java.net.http.HttpClient`; tokens minted with
    `JwtTokenService` and staff login through `POST /api/v1/auth/session` in the `dev` profile.
  * `S3StorageIntegrationTest`: `S3DocumentStorage` against SeaweedFS (Apache-2.0) in a container:
    put, get, delete, presigned URL fetched by a second HTTP client (200) and 404 after delete.
  * The surefire configuration sets `-Duser.timezone=UTC`, because PostgreSQL 18 rejects the
    Windows `Asia/Calcutta` zone name on some machines.
* **OpenAPI contract**: `docs/openapi.yaml` is generated from the running API by
  `OpenApiContractTest` (`GET /v3/api-docs.yaml`). The test compares the live document with the
  file (server URL normalised to `http://localhost:8080`). Regenerate with:
  `mvn -B test -Dtest=OpenApiContractTest -Dopenapi.update=true`.
  `/v3/api-docs.yaml` is public (no login) like the other API docs endpoints.
* **Security scans** (all free): `pip-audit` for Python dependencies, Trivy (Apache-2.0) for
  dependency/secret/misconfig and image scans, CodeQL in GitHub Actions (free for public repos),
  and OWASP ZAP baseline (Apache-2.0, Docker) for a running local stack. Commands and the latest
  results are in `docs/security-scans.md`; CI workflow is `.github/workflows/security.yml`.

## Consequences

* Integration tests need a Docker daemon. They start containers and take about 25-40 seconds each;
  the unit and architecture tests still run without Docker.
* Between scans, `pillow` 13.0.0 has one advisory with no fix yet (CVE-2026-137940) and the AI
  image OS packages have unfixed Debian advisories. Both are recorded with the date and the
  rebuild rule in `docs/security-scans.md`.
* The contract test fails when a controller changes, until `docs/openapi.yaml` is regenerated and
  committed with the change.
