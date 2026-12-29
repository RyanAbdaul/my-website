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

## Tests and releases
Every push runs all tests (`.github/workflows/test.yml`). Merging into `main` puts nothing live.

**To release:** GitHub → Actions → Release → Run workflow, on `main`. It runs the tests, backs up, updates the server, waits
for `UP`, then moves the branch `live`, from which Cloudflare builds the site. It stops at the first step that fails, and
GitHub emails you.

| It stopped at | What is live | What to do |
|---|---|---|
| Tests, or the backup | Nothing changed | Fix it and release again |
| Update to ... | Maybe a server that doesn't start | `docker compose logs backend`, fix it and release again |
| Cloudflare | New server, old site | Look at the build on dash.cloudflare.com and retry it there |

There is no automatic way back, because the database may already have changed: a fix goes forward as a new release.

Setup, once:
1. `release.sh` has to be on the server (`git pull` there).
2. On your Mac, run `deploy/allow-github.sh`. GitHub's key can only run `release.sh`, and that accepts only commits of `main`.
3. Cloudflare → Workers → my-website → Settings → Build → Branch control: production branch `live`.

To take GitHub's access away, delete the line that ends in `github-release` from `/root/.ssh/authorized_keys`.

By hand, without GitHub: `~/bashmobarmeg/deploy/release.sh <commit of main>`, and after `UP` push that commit to `live`.

## Email ("Forgot password")
Set `MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD` and `MAIL_FROM` in `.env` (any SMTP provider), then run `deploy.sh`.
Until then the "Forgot your password?" link stays hidden and event reminders are not sent.

## "I'm not a robot"
1. https://dash.cloudflare.com > Turnstile > Add widget. Hostname `my-website.ryanabdaul.workers.dev`, mode Managed.
2. Put the two keys in `.env` as `TURNSTILE_SITE_KEY` and `TURNSTILE_SECRET_KEY`, then run `deploy.sh`.

Until both are set there is no box. If the server can't ask Cloudflare, people still get in and the admin gets an alert.
Check from the server that Cloudflare answers (it should print `"success":true`):
```bash
curl -s https://challenges.cloudflare.com/turnstile/v0/siteverify -d 'secret=1x0000000000000000000000000000000AA&response=XXXX.DUMMY.TOKEN.XXXX'
```

## Checking submitted code
`deploy.sh` also starts `bashmobarmeg-code-runner`: a locked container without a network that runs submitted Python and SQL
next to the model solution. The result shows in Admin → Review code, never to students. It uses at most 640 MB and one processor.
```bash
docker logs --tail 20 bashmobarmeg-code-runner     # one line for each check
docker stop bashmobarmeg-code-runner               # turn it off; answers then say "Couldn't check"
```

## Backups
```bash
~/bashmobarmeg/deploy/backup.sh          # manual
crontab -e                               # every Friday at 03:30, the server's time:
30 3 * * 5 /root/bashmobarmeg/deploy/backup.sh >> /root/bashmobarmeg-backup.log 2>&1
```
Every run restores the new backup into a temporary database to prove that it works. The admin's Today page shows the
result and warns when no backup was tested for 8 days. Backups stay on this server, so copy one somewhere else from time to time.

Restore: `docker exec -i bashmobarmeg-postgres pg_restore -U bm -d bashmobarmeg --clean --if-exists --no-owner < backups/<ts>/db.dump`

## Is the site up?
`.github/workflows/uptime.yml` checks the site twice an hour once it is on `main`. GitHub emails you when a check fails
(GitHub → Settings → Notifications → Actions).

## Closing the site
Admin → Open or closed. While it is closed the server answers only the admin; `/api/actuator/health` keeps working, so the
uptime check stays quiet. During `deploy.sh` visitors see "Back in a minute" by themselves.
If you can't get into the admin panel, open it from the server:
```bash
docker exec bashmobarmeg-postgres psql -U bm -d bashmobarmeg -c "UPDATE site_status SET closed = false"
docker restart bashmobarmeg-backend
```

## Claude's connection
Admin → Claude makes the keys and shows how to add the connector. Nothing to configure on the server, but adding students
needs email (above). Only Anthropic's addresses may use it; if they change, set `CLAUDE_ALLOWED_FROM` in `.env`
(the list is at https://platform.claude.com/docs/en/api/ip-addresses) and run `deploy.sh`.

## Phone alerts
On your phone, open `/admin` on the site and turn them on under Today. On an iPhone, first add the page to the Home Screen.
Nothing to configure on the server.

## Useful
```bash
docker compose logs -f backend
docker exec -it bashmobarmeg-postgres psql -U bm -d bashmobarmeg
```
