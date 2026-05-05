#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://127.0.0.1}"

if docker ps >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
else
  DOCKER_COMPOSE=(sudo docker compose)
fi

"${DOCKER_COMPOSE[@]}" -f docker-compose.cloud.yml --env-file .env ps

echo
echo "Health check: $BASE_URL/health"
curl -fsS "$BASE_URL/health"
echo
