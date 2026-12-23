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
Until then the "Forgot your password?" link stays hidden and event reminders are not sent.

## Backups
```bash
~/bashmobarmeg/deploy/backup.sh          # manual
crontab -e                               # daily at 03:30:
30 3 * * * /root/bashmobarmeg/deploy/backup.sh >> /root/bashmobarmeg-backup.log 2>&1
```
Every run restores the new backup into a temporary database to prove that it works. The admin's Today page shows the
result and warns when no backup was tested for 36 hours. Backups stay on this server, so copy one somewhere else from time to time.

Restore: `docker exec -i bashmobarmeg-postgres pg_restore -U bm -d bashmobarmeg --clean --if-exists --no-owner < backups/<ts>/db.dump`

## Is the site up?
`.github/workflows/uptime.yml` checks the site twice an hour once it is on `main`. GitHub emails you when a check fails
(GitHub → Settings → Notifications → Actions).

## Phone alerts
On your phone, open `/admin` on the site and turn them on under Today. On an iPhone, first add the page to the Home Screen.
Nothing to configure on the server.

## Useful
```bash
docker compose logs -f backend
docker exec -it bashmobarmeg-postgres psql -U bm -d bashmobarmeg
```
