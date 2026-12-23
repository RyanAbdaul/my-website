# Phone admin Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans, natively, in one session.

**Goal:** Everything in the spec below, working on a 375px phone and covered by tests.
**Architecture:** Small interfaces in `shared` (`TodaySource`, `TrashBin`, `PinSource`) are implemented by each module;
`backoffice` and `site` collect them, so modules stay independent. Soft delete is a `deleted_at` column plus
`@SQLRestriction`, with explicit predicates wherever a query reaches a row through a relation.
**Tech Stack:** Spring Boot 4.1, Java 21, Flyway, PostgreSQL 17; Vue 3, Vite. No new dependencies.
**Spec:** `docs/superpowers/specs/2026-12-23-phone-admin-design.md`

## Global Constraints
- `ModularityTests` stays green; every public phrase has an Arabic translation (`npm test`).
- Pixel kit only; admin stays in English; no pyramids.
- Existing clients that send no `draft` field still publish straight away.

## Review Focus
- Draft lesson, short, article or event opened by direct link by a student: 404, and not counted in progress.
- Progress on a deleted lesson: never above 100%, and back after a restore.
- Two students taking the last event seat: one gets it, the other a clear message.
- Re-adding a short that sits in the trash, then restoring the old one: a clear conflict, not a server error.
- Push service says a phone is gone (404/410): the phone is forgotten and other phones still get the alert.

## Tasks
- [x] 1. `V52` columns, soft delete, drafts; `TrashBin` + `/admin/trash`. Test: `TrashAndDraftsIntegrationTest`
- [x] 2. `TodaySource` + `GET /admin/today`; saved replies; `GET /admin/youtube`. Test: `AdminTodayIntegrationTest`
- [x] 3. Web Push (RFC 8291 test vector, VAPID signature check). Test: `WebPushTest`, `PushIntegrationTest`
- [x] 4. Pins. Test: `PinsAndEventsIntegrationTest`
- [x] 5. Events + reminders. Test: `PinsAndEventsIntegrationTest`
- [x] 6. Activity log. Test: `AdminTodayIntegrationTest`
- [x] 7. Phone admin UI: bottom bar, Today, Review, Payments, Add, Pins, Events, Trash, Activity
- [x] 8. Public UI: pinned strip, Videos, Events, link previews, Arabic. Test: `npm test`
- [x] 9. Tested backups and the uptime workflow. Test: run the script on a throwaway container
- [x] 10. Click through on a 375px screen
