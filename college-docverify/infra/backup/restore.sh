#!/usr/bin/env bash
# Restore PostgreSQL from a db-backup file (postgres-<time>.sql.gz) and, with --storage,
# restore the document bucket from backups/s3 into SeaweedFS.
# Run from anywhere:  bash infra/backup/restore.sh [backups/postgres-...sql.gz] [--storage]
# Stop core-api first so nothing writes while you restore:
#   docker compose --profile full stop core-api
set -euo pipefail

cd "$(dirname "$0")/.."

DUMP=""
STORAGE=0
for arg in "$@"; do
  case "$arg" in
    --storage) STORAGE=1 ;;
    *) DUMP="$arg" ;;
  esac
done

if [ -z "$DUMP" ]; then
  DUMP="$(ls -1t backups/postgres-*.sql.gz 2>/dev/null | head -n 1 || true)"
fi
if [ -z "$DUMP" ] || [ ! -f "$DUMP" ]; then
  echo "No database backup file found. Run infra/backup/backup.sh first."
  exit 1
fi

echo "Restoring PostgreSQL from ${DUMP} ..."
gunzip -c "$DUMP" | docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U docverify -d docverify >/dev/null

if [ "$STORAGE" -eq 1 ]; then
  echo "Restoring the document bucket from backups/s3 ..."
  docker compose --profile backup run --rm s3-restore
fi

echo "Restore finished. Start the API again: docker compose --profile full up -d"
