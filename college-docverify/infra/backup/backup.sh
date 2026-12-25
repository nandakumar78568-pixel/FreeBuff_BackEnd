#!/usr/bin/env bash
# Backup PostgreSQL and the SeaweedFS document bucket into infra/backups,
# then remove backup files older than BACKUP_RETENTION_DAYS (default 14).
# Free tools only: pg_dump (postgres image) and aws-cli (amazon/aws-cli image).
# Run from anywhere:  bash infra/backup/backup.sh
set -euo pipefail

cd "$(dirname "$0")/.."
RETENTION_DAYS="${BACKUP_RETENTION_DAYS:-14}"
mkdir -p backups/s3

echo "Backing up PostgreSQL ..."
docker compose --profile backup run --rm db-backup

echo "Backing up the document bucket ..."
docker compose --profile backup run --rm s3-backup

echo "Removing backup files older than ${RETENTION_DAYS} days ..."
find backups -type f -mtime +"${RETENTION_DAYS}" -print -delete

echo "Done. Backups in $(pwd)/backups:"
ls -lh backups
