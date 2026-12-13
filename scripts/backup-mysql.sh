#!/usr/bin/env bash
set -euo pipefail

: "${DB_PASSWORD:?Set DB_PASSWORD before running the backup}"
BACKUP_DIR="${BACKUP_DIR:-./backups}"
RETENTION_DAYS="${RETENTION_DAYS:-30}"
TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
mkdir -p "$BACKUP_DIR"
OUTPUT="$BACKUP_DIR/physioconnect-$TIMESTAMP.sql.gz"

docker compose exec -T -e MYSQL_PWD="$DB_PASSWORD" mysql \
  mysqldump -uroot --single-transaction --routines --triggers Physiology \
  | gzip > "$OUTPUT"

find "$BACKUP_DIR" -type f -name 'physioconnect-*.sql.gz' -mtime +"$RETENTION_DAYS" -delete
echo "Database backup created: $OUTPUT"
