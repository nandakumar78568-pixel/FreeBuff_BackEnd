# ADR 0001: Core API structure and the choices made in slice 1

Status: accepted (slice 1). Source: College_Document_Verification_Architecture.pdf, sections 3 to 7.

## Decisions that follow the architecture document
- Modular monolith: one Spring Boot app, one package per feature, each with `api / application / domain / infrastructure`.
- `api -> application -> domain`, and `infrastructure -> domain`. ArchUnit (`ArchitectureTest`) fails the build if this breaks.
- A module is used by another module only through its `application` package.
- Application status changes are enforced in one place: the `ApplicationStatus` enum.
- Errors are RFC 9457 problem+json with a `traceId` and per-field `errors`.
- ETag / If-Match on PATCH (the ETag is the entity version). Stale version gives 412.
- Audit rows are insert-only, enforced by a database trigger as well as by the code.

## Small choices the document did not spell out
- JPA annotations sit on the domain entities (pragmatic). The ports (`XRepository`) are plain interfaces in `domain`; Spring Data lives only in `infrastructure` behind adapters.
- The `application` package returns read-model records (`ApplicationView`, ...). The controllers return them directly; request DTOs live in `api`.
- Missing `If-Match` on PATCH returns 428 (not in the document's status list; it is the standard code for this).
- The form fields (`applicantName`, `dateOfBirth`, `parentName`) are plain columns on `applications` so the cross-document checks can compare them later.
- `admission_categories` has an extra `code` column (UG, PG, LATERAL_ENTRY, QUOTA, SCHOLARSHIP) as a stable key.
- Java 21 is the default build target (the document allows 21 or 25). Change `java.version` in `pom.xml` for 25.

## Known gaps, planned for the next slices
- Staff TOTP; refresh-token rotation and `PUT/DELETE /auth/session`.
- Idempotency-Key on submissions and uploads.
- Notifications are sent inside the transaction; the outbox pattern replaces that.
- Staff can read every application until the review module adds assignment.
