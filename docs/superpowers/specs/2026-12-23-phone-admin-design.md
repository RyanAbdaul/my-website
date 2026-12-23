# Phone admin, pinning, video reflections, events and dependability

Approved in chat on 2026-12-23 ("Go ahead with all of them").

## Why
Ryan runs the academy alone and mostly from a phone. Payments promise approval in 24–48 hours and code feedback in
3 days, so new work has to reach the phone, and handling it has to work with one thumb.

## What gets built
1. **Today** (`/admin`): payments to check, refunds to send and code to review in one list, oldest first; drafts to
   finish below; whether the last backup was tested. Bottom bar on phones: Today, Payments, Review, Add, More.
2. **Code review**: full-screen on a phone, wrapped code, saved replies, actions always in reach, then the next student.
3. **Payments**: receipt, amount and sender together. One tap approves, a reject needs a reason, then the next payment.
4. **Quick add** (`/admin/add`): paste a YouTube link, get its title, save it as a lesson, short, article or
   reflection. Always a **draft**, invisible to students until published.
5. **Phone alerts**: Web Push for new payments and submissions. Works on an iPhone once the admin is on the Home Screen.
6. **Pinning**: course, article/reflection, short, event or a written announcement. Tops its own page, optionally the
   home page, with an optional end date.
7. **Video reflections** (`/videos`): an article with a YouTube video and an optional matching course.
8. **Events** (`/events`): Cairo time, sign-ups with an optional limit, join link only for people who signed up, email
   reminder an hour before, recording on the same page afterwards.
9. **Dependability**: 30-day undo, admin activity log, backups that are restored to prove they work, downtime email.

## Decisions
- One admin, made to fit the phone; no second panel or native app. A Home Screen web app gets alerts without an app store.
- A reflection *is* an article with a video, so it reuses the editor, tags, sharing and LinkedIn.
- LinkedIn sharing happens on **publishing**, never on saving a draft.
- Undo covers courses, sections, units, lessons, articles, shorts and events. Student accounts, access codes,
  assignments and comments are still deleted for good.
- Deleting a section or unit takes its content along; restoring brings back exactly what left with it, in
  its old place.
- Dates for events are entered and shown in `Africa/Cairo`, whatever the device's time zone.
- Push keys are made on first use and kept in the database, so there is nothing to configure.

## Approaches considered
- **Rework the current admin (chosen)**: one codebase, desktop improves too.
- Separate phone app: twice the screens to maintain.
- Telegram bot for alerts: quick, but student data would pass through another service.

## Limits
- Backups stay on the same server as the site; an off-site copy is a separate decision.
- The downtime check runs every 30 minutes from GitHub once the workflow is on `main`.
- Reminders need the mail settings in `deploy/.env`; without them the event page still offers "add to calendar".
