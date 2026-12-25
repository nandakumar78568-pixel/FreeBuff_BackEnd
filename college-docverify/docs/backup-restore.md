# Backups, restore, bucket policy and document retention

Free tools only: `pg_dump` / `psql` (PostgreSQL image) and `aws-cli` (amazon/aws-cli image),
run with Docker Compose profiles. Scripts live in `infra/backup/`. Backup files go to
`infra/backups/` (gitignored).

## What is backed up

| Data | Where | Backup |
|---|---|---|
| All database tables (users, applications, documents metadata, findings, decisions, audit, outbox, consents, DigiLocker links) | PostgreSQL | `postgres-<UTC time>.sql.gz` |
| Document bytes | SeaweedFS bucket `docverify` | `backups/s3/` (copy of the bucket) |

Secrets are **not** in these backups: `JWT_SECRET`, `TOTP_KEY`, `DB_*`, `S3_*`, the DigiLocker
client secret and the SMTP/SMS keys must live in a secret store (or your password manager).
The database dump and the S3 copy contain personal data. Store them encrypted and limit access.

## Backup

```bash
bash infra/backup/backup.sh
```

The script runs `db-backup` (pg_dump, gzip) and `s3-backup` (aws s3 sync from SeaweedFS), then
deletes backup files older than `BACKUP_RETENTION_DAYS` (default 14). Backups are written to
`infra/backups/` and `infra/backups/s3/`.

Schedule it (free, built into the OS):

* Linux/macOS cron: `0 2 * * * cd /path/to/project/college-docverify && bash infra/backup/backup.sh >> infra/backups/backup.log 2>&1`
* Windows Task Scheduler: daily task running Git Bash: `"C:\Program Files\Git\bin\bash.exe" -lc "cd /c/path/to/project/college-docverify && bash infra/backup/backup.sh"`

Copy `infra/backups/` to another disk or machine regularly (a backup on the same disk does not
survive a disk failure). Do not commit backups (`.gitignore` has `backups/`).

## Restore

```bash
cd infra
docker compose --profile full stop core-api
cd ..
bash infra/backup/restore.sh backups/postgres-YYYYMMDDTHHMMSSZ.sql.gz --storage
cd infra && docker compose --profile full up -d
```

* With no file argument, `restore.sh` uses the newest `backups/postgres-*.sql.gz`.
* `--storage` also copies `backups/s3/` back into the SeaweedFS bucket (`s3-restore`).
* Restore into an empty database, or expect duplicate-key errors on an existing one.
* Check after restore: `GET /actuator/health`, then login and one public certificate check
  `GET /api/v1/public/certificates/{code}`.

## Bucket policy

* Today (SeaweedFS in `infra/docker-compose.yml`): the S3 gateway has one identity with the same
  access/secret key as the API (`S3_ACCESS_KEY`, `S3_SECRET_KEY`). Buckets are not public;
  files are read only through short-lived presigned links or the signed public content link.
  Unsigned or changed links get 403. Keep port 8333 off the public internet; put TLS in front of
  it in production.
* If the college moves to Amazon S3, apply `infra/s3/bucket-policy.json` after filling
  `ACCOUNT_ID` and the API role name: it denies non-TLS access and every principal except the
  API role. Keep "Block all public access" on and use presigned URLs only.
* Backups are a copy of the bucket; the bucket stays private.

## Document retention rule

Documents in the bucket are removed after `RETENTION_DAYS` (default 365 days):

```bash
bash infra/backup/retention.sh            # dry run: lists objects older than RETENTION_DAYS
bash infra/backup/retention.sh --apply    # deletes them from the bucket
```

* The script uses `LastModified` from the bucket listing; it removes stored files only.
  Database rows (document metadata, findings, audit, certificates) stay, so the audit trail and
  issued certificate checks keep working after the file is gone. Public certificate checks do not
  read stored files.
* Run the dry run first. Agree the retention period with the college (DPDP Act and college
  rules) and record it here when fixed. Set the period with `RETENTION_DAYS=730` if needed.
* Schedule it weekly or monthly with cron / Task Scheduler, like the backup job.
* Backups age out on their own after `BACKUP_RETENTION_DAYS` (default 14).

## Shared circuit breaker state

Core API keeps the circuit breaker state of external providers in Redis when
`CIRCUIT_REDIS_URL` is set (compose: `redis://redis:6379/1`; the AI queue uses database 0).
Keys: `docverify:circuit:<PROVIDER>:failures` and `docverify:circuit:<PROVIDER>:open` (expires in
`open-seconds`, default 30). With an open circuit, every API instance fails fast with
`SOURCE_UNAVAILABLE` and gives the provider no traffic. If Redis is down, the API falls back to
its local in-memory state, so verification still works. Leave `CIRCUIT_REDIS_URL` empty for a
single instance (in-memory state).
