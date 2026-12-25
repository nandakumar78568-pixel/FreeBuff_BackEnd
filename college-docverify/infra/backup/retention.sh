#!/usr/bin/env bash
# Document retention rule: list (default) or delete (--apply) document objects in the SeaweedFS
# bucket that are older than RETENTION_DAYS (default 365 days).
# Dry run first, then run with --apply from cron or Task Scheduler after the college approves the
# retention period. This removes stored files only; database rows stay (audit history).
# Run from anywhere:  bash infra/backup/retention.sh [--apply]
set -euo pipefail

cd "$(dirname "$0")/.."
RETENTION_DAYS="${RETENTION_DAYS:-365}"
BUCKET="${S3_BUCKET:-docverify}"
ENDPOINT="http://seaweedfs:8333"
APPLY=0
[ "${1:-}" = "--apply" ] && APPLY=1

CUTOFF="$(date -u -d "-${RETENTION_DAYS} days" +%Y-%m-%dT%H:%M:%SZ)"
KEYS="$(docker compose --profile backup run --rm --no-deps --entrypoint aws s3-backup \
  --endpoint-url "$ENDPOINT" s3api list-objects-v2 --bucket "$BUCKET" \
  --query "Contents[?LastModified<'${CUTOFF}'].Key" --output text | tr '\t' '\n' | sed '/^$/d')"

if [ -z "$KEYS" ]; then
  echo "No objects older than ${RETENTION_DAYS} days (before ${CUTOFF}) in ${BUCKET}."
  exit 0
fi

if [ "$APPLY" -eq 0 ]; then
  echo "DRY RUN: objects older than ${RETENTION_DAYS} days (before ${CUTOFF}) in ${BUCKET}:"
  echo "$KEYS"
  echo "Run again with --apply to delete these objects."
  exit 0
fi

echo "Deleting objects older than ${RETENTION_DAYS} days from ${BUCKET} ..."
while IFS= read -r key; do
  [ -z "$key" ] && continue
  echo "Deleting ${key}"
  docker compose --profile backup run --rm --no-deps --entrypoint aws s3-backup \
    --endpoint-url "$ENDPOINT" s3api delete-object --bucket "$BUCKET" --key "$key" >/dev/null
done <<< "$KEYS"
echo "Retention run finished."
