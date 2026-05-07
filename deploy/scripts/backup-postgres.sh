#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f .env ]]; then
  echo "Missing .env. Run this script in a deployed server directory." >&2
  exit 1
fi

set -a
# shellcheck disable=SC1091
source .env
set +a

mkdir -p backups
BACKUP_BASE="backups/postgres-$(date +%Y%m%d-%H%M%S).sql.gz"
BACKUP_FILE="$BACKUP_BASE"
if [[ -n "${BACKUP_ENCRYPTION_PASSWORD:-}" ]]; then
  BACKUP_FILE="$BACKUP_BASE.enc"
fi

if docker ps >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
else
  DOCKER_COMPOSE=(sudo docker compose)
fi

if [[ -n "${BACKUP_ENCRYPTION_PASSWORD:-}" ]]; then
  "${DOCKER_COMPOSE[@]}" -f docker-compose.cloud.yml --env-file .env exec -T postgres \
    sh -c "PGPASSWORD=\"$POSTGRES_PASSWORD\" pg_dump -U \"$POSTGRES_USER\" -d \"$POSTGRES_DB\" --clean --if-exists" \
    | gzip \
    | openssl enc -aes-256-cbc -salt -pbkdf2 -pass env:BACKUP_ENCRYPTION_PASSWORD > "$BACKUP_FILE"
else
  "${DOCKER_COMPOSE[@]}" -f docker-compose.cloud.yml --env-file .env exec -T postgres \
    sh -c "PGPASSWORD=\"$POSTGRES_PASSWORD\" pg_dump -U \"$POSTGRES_USER\" -d \"$POSTGRES_DB\" --clean --if-exists" \
    | gzip > "$BACKUP_FILE"
  echo "Warning: BACKUP_ENCRYPTION_PASSWORD is not set; backup is gzip-only." >&2
fi

echo "Backup created: $BACKUP_FILE"
