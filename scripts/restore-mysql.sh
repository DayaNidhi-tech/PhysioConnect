#!/usr/bin/env bash
set -euo pipefail

: "${DB_PASSWORD:?Set DB_PASSWORD before restoring}"
if [[ $# -ne 1 || ! -f "$1" ]]; then
  echo "Usage: $0 <backup-file.sql.gz>" >&2
  exit 1
fi

echo "WARNING: this imports data into the configured Physiology database."
read -r -p "Continue? [y/N] " CONFIRM
[[ "$CONFIRM" == "y" || "$CONFIRM" == "Y" ]] || exit 1

gzip -dc "$1" | docker compose exec -T -e MYSQL_PWD="$DB_PASSWORD" mysql mysql -uroot Physiology
echo "Database restore completed."
