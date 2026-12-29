#!/usr/bin/env bash
# Pull the latest code, rebuild and restart, then wait for the health check.
# --no-pull: use the code that is here (release.sh already picked it).
set -euo pipefail
cd "$(dirname "$0")"

[ -f .env ] || { echo "Missing deploy/.env (copy .env.example)"; exit 1; }

[ "${1:-}" = --no-pull ] || git -C .. pull --ff-only
docker compose up -d --build --remove-orphans

echo -n "Waiting for backend"
for _ in $(seq 1 40); do
  if curl -fsS http://127.0.0.1:8081/api/actuator/health 2>/dev/null | grep -q '"status":"UP"'; then
    echo " - UP"; exit 0
  fi
  echo -n "."; sleep 3
done
echo " - not healthy, last logs:"; docker compose logs --tail 60 backend; exit 1
