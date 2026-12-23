#!/usr/bin/env bash
# Dump the database and uploaded files to deploy/backups/<timestamp>/, prove that the dump can be restored, and keep
# the last 14. The result shows up on the admin's Today page. Exits with an error when anything went wrong.
set -euo pipefail
cd "$(dirname "$0")"
set -a; . ./.env; set +a

db_container="${DB_CONTAINER:-bashmobarmeg-postgres}"
app_container="${APP_CONTAINER:-bashmobarmeg-backend}"
dir="backups/$(date +%F_%H%M)"
check_db="backup_check"
step="starting"

sql() { docker exec -i "$db_container" psql -v ON_ERROR_STOP=1 -qtA -U "$POSTGRES_USER" -d "$1"; }
drop_check_db() { docker exec "$db_container" dropdb --if-exists --force -U "$POSTGRES_USER" "$check_db"; }

finish() {
  local code=$?
  drop_check_db >/dev/null 2>&1 || true
  if [ "$code" -ne 0 ]; then
    echo "Backup FAILED while $step"
    echo "INSERT INTO backup_runs (ok, detail) VALUES (false, 'It stopped while $step.');" | sql "$POSTGRES_DB" || true
  fi
}
trap finish EXIT

mkdir -p "$dir"
step="saving the database"
docker exec "$db_container" pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB" > "$dir/db.dump"
step="saving the uploaded files"
docker exec "$app_container" tar -C /app -cz uploads private-uploads > "$dir/files.tar.gz"

step="restoring the backup as a test"
drop_check_db
docker exec "$db_container" createdb -U "$POSTGRES_USER" "$check_db"
docker exec -i "$db_container" pg_restore -U "$POSTGRES_USER" -d "$check_db" --no-owner --exit-on-error < "$dir/db.dump"
gzip -t "$dir/files.tar.gz"

step="checking the restored data"
accounts="$(echo "SELECT COUNT(*) FROM users" | sql "$check_db")"
payments="$(echo "SELECT COUNT(*) FROM payment_requests" | sql "$check_db")"
[ "$accounts" -gt 0 ]

step="writing down the result"
echo "INSERT INTO backup_runs (ok, detail) VALUES (true, 'Restored with $accounts accounts and $payments payments.');" | sql "$POSTGRES_DB"

# Only a good backup may push out an old one.
ls -1dt backups/*/ | tail -n +15 | xargs -r rm -rf
echo "Backup written to $dir and restored as a test: $accounts accounts, $payments payments"
