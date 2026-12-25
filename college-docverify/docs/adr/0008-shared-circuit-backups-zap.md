# ADR 0008: Shared circuit breaker state, backups/retention and ZAP baseline (items 9-11)

Status: accepted. Free tools only: Redis, pg_dump/psql, aws-cli, OWASP ZAP.

## Shared circuit breaker state (item 9)

- `CircuitStateStore` (verification.domain) is the port; `InMemoryCircuitStateStore` is the
  default; `RedisCircuitStateStore` (Lettuce client, free) is used when
  `docverify.verification.circuit.redis-url` (env `CIRCUIT_REDIS_URL`) is set.
- Redis keys per provider: `docverify:circuit:<PROVIDER>:failures` (INCR) and
  `docverify:circuit:<PROVIDER>:open` (SETEX `open-seconds`). All API instances share them:
  failures on one instance open the circuit on every instance.
- When Redis is not reachable (connect timeout 2 s) the store logs a warning and falls back to
  the local in-memory state, so a Redis outage never blocks verification.
- Compose sets `CIRCUIT_REDIS_URL=redis://redis:6379/1` on `core-api` (the AI queue uses
  database 0). Empty value = local state, fine for one instance.
- Tests: `ProviderCallGuardTest` (in-memory), `RedisCircuitStateStoreTest` (real
  `redis:7-alpine` Testcontainer: open on one instance blocks the other; unreachable Redis
  falls back).

## Backups, bucket policy and retention (item 10)

- Compose services under profile `backup`: `db-backup` (pg_dump | gzip),
  `s3-backup` (aws s3 sync from SeaweedFS), `s3-restore` (sync back).
- `infra/backup/backup.sh`: runs both backups into `infra/backups/` (gitignored), prunes files
  older than `BACKUP_RETENTION_DAYS` (default 14).
- `infra/backup/restore.sh [dump] [--storage]`: restores PostgreSQL from the dump (newest by
  default) and optionally the bucket copy. Stop `core-api` first.
- `infra/backup/retention.sh [--apply]`: document retention rule; lists objects with
  `LastModified` older than `RETENTION_DAYS` (default 365) and deletes them with `--apply`.
  Stored files only; database rows and audit history stay.
- Bucket policy: SeaweedFS uses the single identity in compose (same keys as the API, no public
  access, presigned links, 403 on unsigned/changed links; port 8333 stays private/TLS in
  production). `infra/s3/bucket-policy.json` is the policy for a move to Amazon S3 (deny
  non-TLS, deny every principal except the API role).
- Docs: `docs/backup-restore.md` (schedule, restore, policy, retention).

## OWASP ZAP baseline (item 11)

Run against the live compose stack with `zaproxy/zap-stable` (free, open source):

```
# Core API
docker run --rm -v "<reports>:/zap/wrk:rw" zaproxy/zap-stable zap-baseline.py \
  -t http://host.docker.internal:8080/actuator/health -r zap-core.html -J zap-core.json -w zap-core.md
# AI service (docs page, HTML)
docker run --rm -v "<reports>:/zap/wrk:rw" zaproxy/zap-stable zap-baseline.py \
  -t http://host.docker.internal:8000/docs -r zap-ai.html -J zap-ai.json -w zap-ai.md
# Core API from the OpenAPI contract (all endpoints)
docker run --rm -v "<reports>:/zap/wrk:rw" -v "<repo>/docs:/zap/spec:ro" zaproxy/zap-stable \
  zap-api-scan.py -t /zap/spec/openapi.yaml -f openapi -O http://host.docker.internal:8080 \
  -r zap-api.html -J zap-api.json -w zap-api.md
```

(`MSYS_NO_PATHCONV=1` on Git Bash for the `/zap/...` paths.)

Headers added after the first run: `Content-Security-Policy`, `Referrer-Policy`,
`Permissions-Policy`, `Cross-Origin-Resource-Policy` and `Cross-Origin-Opener-Policy` on the
Core API (`SecurityConfig`); the same headers, `Cache-Control: no-store` and
`--no-server-header` (no `Server: uvicorn` version leak) on the AI service (`app/main.py`,
`Dockerfile`). The CSP allows the Swagger UI assets from cdn.jsdelivr.net; springdoc and
OpenAPI docs are disabled in the `prod` profile. Results are recorded in
`docs/security-scans.md`.

## Limits

- Backups are local files; copy them off the machine. No automated off-site copy or encryption
  is added (secrets and off-site storage are a college decision).
- Retention removes stored files only; DB rows stay for audit and certificate checks.
- ZAP baseline scans the unauthenticated surface and headers. Staff/applicant flows need an
  authenticated scan (context file with a test account) later.
- Redis circuit state is best-effort (INCR + SETEX, not a Lua transaction); two simultaneous
  failures can at worst delay opening by one call.
