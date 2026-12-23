# Deploy (Contabo VPS)

Backend + Postgres run here; HTTPS comes from the Caddy in the Velox stack.

| What | Where |
|---|---|
| API | https://bashmobarmeg.77-216-215-217.sslip.io/api |
| Frontend | https://my-website.ryanabdaul.workers.dev (Worker proxies `/api/*` to the API) |
| Code on server | `~/bashmobarmeg` |

## First time
```bash
cd ~/bashmobarmeg/deploy
cp .env.example .env && nano .env && chmod 600 .env
chmod +x deploy.sh backup.sh
./deploy.sh
```
Add `Caddyfile.snippet` to `/opt/velox/deploy/Caddyfile` and reload Caddy (commands inside the file).

## Update
```bash
~/bashmobarmeg/deploy/deploy.sh
```

## Email ("Forgot password")
Set `MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD` and `MAIL_FROM` in `.env` (any SMTP provider), then run `deploy.sh`.
Until then the "Forgot your password?" link stays hidden.

## Backups
```bash
~/bashmobarmeg/deploy/backup.sh          # manual
crontab -e                               # daily at 03:30:
30 3 * * * /root/bashmobarmeg/deploy/backup.sh >> /root/bashmobarmeg-backup.log 2>&1
```
Restore: `docker exec -i bashmobarmeg-postgres pg_restore -U bm -d bashmobarmeg --clean --if-exists --no-owner < backups/<ts>/db.dump`

## Useful
```bash
docker compose logs -f backend
docker exec -it bashmobarmeg-postgres psql -U bm -d bashmobarmeg
```
