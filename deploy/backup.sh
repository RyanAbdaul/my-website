#!/usr/bin/env bash
# Dump the database and uploaded files to deploy/backups/<timestamp>/ and keep the last 14.
set -euo pipefail
cd "$(dirname "$0")"
set -a; . ./.env; set +a

dir="backups/$(date +%F_%H%M)"
mkdir -p "$dir"
docker exec bashmobarmeg-postgres pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB" > "$dir/db.dump"
docker exec bashmobarmeg-backend tar -C /app -cz uploads private-uploads > "$dir/files.tar.gz"
ls -1dt backups/*/ | tail -n +15 | xargs -r rm -rf
echo "Backup written to $dir"
