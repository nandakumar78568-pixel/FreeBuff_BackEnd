# 0005 - Reporting, public certificate check and short-lived document links

Status: accepted (2026-12-25)

## Context

Staff need a dashboard with counts. Anyone who holds a certificate code must be able to check an
approved admission without a login, without seeing personal data. Files need S3 storage in
production, and every download link must expire.

## Decision

* New module `reporting` with `DashboardQueries` (`GET /api/v1/dashboard/summary`, staff roles only)
  and `CertificateQueries` (`GET /api/v1/public/certificates/{code}` without login,
  `GET /api/v1/applications/{id}/certificate` for the owner and staff).
* The dashboard reads only through other modules' `application` packages: `ApplicationQueries.stats()`,
  `FindingQueries.stats()` and `VerificationQueries.stats()`. Each module owns its own count queries.
* `CertificateIssuer` listens to `DecisionRecordedEvent` (`@EventListener`, inside the decision
  transaction). On `APPROVE` it writes one row to `public_certificates` (migration V8) with a random
  code `DVC-<16 hex>`. One certificate per application.
* The public view shows a masked name (`Asha Kumari` -> `Asha K.`), category code, year and status
  (`VALID` / `NOT_VALID`). It never shows date of birth, email, mobile or document data.
* `DocumentStorage` gets an optional `presignedGetUrl(key, ttl)`. `docverify.storage.type` is
  `local` (default, dev/test) or `s3` (production profile default). `S3DocumentStorage` uses the
  AWS SDK v2 (Apache-2.0) and works with free self-hosted S3 servers (SeaweedFS in
  `infra/docker-compose.yml`, MinIO also compatible) through `S3_ENDPOINT` and `S3_PATH_STYLE`.
  The bucket is private; files are never public.
* `POST /api/v1/documents/{id}/download-links` (201) returns `{documentId, versionNo, storage, url,
  expiresAt}`. With S3 the URL is a presigned URL. With local storage the URL is
  `/api/v1/public/documents/{id}/content?version=..&expires=..&signature=..`, signed with
  HMAC-SHA256 (`LinkSigner`, key from the JWT secret). Expired or changed links return 403.
* Link lifetime: `docverify.storage.link-ttl-seconds` (env `STORAGE_LINK_TTL_SECONDS`), default 300.
  Creating a link is written to the audit trail (`DOCUMENT_LINK_CREATED`).

## Consequences

* MinIO images are no longer on Docker Hub, so the compose stack and the S3 test use SeaweedFS
  (Apache-2.0). AWS SDK v2 code is the same for any S3-compatible server.
* The public link signature is per document, version and expiry. To revoke a link before it expires,
  change `JWT_SECRET` (all links stop) or wait for the TTL.
* The certificate code can be checked by anyone who knows it. The code is random (64 bits) and the
  public view is masked.
