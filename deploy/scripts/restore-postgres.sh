#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: deploy/scripts/restore-postgres.sh backups/postgres-YYYYmmdd-HHMMSS.sql.gz" >&2
  exit 1
fi

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

BACKUP_FILE="$1"
if [[ ! -f "$BACKUP_FILE" ]]; then
  echo "Backup file not found: $BACKUP_FILE" >&2
  exit 1
fi

if [[ ! -f .env ]]; then
  echo "Missing .env. Run this script in a deployed server directory." >&2
  exit 1
fi

set -a
# shellcheck disable=SC1091
source .env
set +a

if docker ps >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
else
  DOCKER_COMPOSE=(sudo docker compose)
fi

gunzip -c "$BACKUP_FILE" | "${DOCKER_COMPOSE[@]}" -f docker-compose.cloud.yml --env-file .env exec -T postgres \
  sh -c "PGPASSWORD=\"$POSTGRES_PASSWORD\" psql -U \"$POSTGRES_USER\" -d \"$POSTGRES_DB\""

echo "Restore completed from: $BACKUP_FILE"
