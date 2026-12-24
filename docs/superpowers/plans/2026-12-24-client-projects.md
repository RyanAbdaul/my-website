# Client projects Implementation Plan

**Goal:** One place for payment settings, and client pages that show real progress.
**Spec:** docs/superpowers/specs/2026-12-24-client-projects-design.md
**Execution:** in the session that wrote it, test first on the server. Not committed until Ryan asks.

## Global constraints
- Every public text in English and Egyptian Arabic (`frontend/src/lib/ar.ts`); no shadda or tanween in headings, buttons and labels.
- Pixel kit for public pages, `admin.css` for the admin, checked at 375px.

## Review focus
- A server that already saved InstaPay must keep its Vodafone Cash number from the environment until the new tab is saved.
- More updates than parts must not overflow the bar or fill it before delivery.
- The link of a project can be passed on, so nothing personal and no lateness in the client's view.
- A template that is too long for a box must not be pasted half.
- An old admin tab that doesn't send the new fields must not reset them.

## Tasks
- [x] 1. `V71__payments_updates_templates.sql`; `GET/PUT /admin/payment-settings` replaces `/instapay`. Tests: `ApiIntegrationTest`, `SiteStatusAndLogIntegrationTest`.
- [x] 2. `onHold`, `holdReason`, `plannedUpdates`, `late`, `ProjectUpdates` (`/admin/service-requests/{id}/updates`), `PaymentDoor` in `ProjectView`. Tests: `ServicesIntegrationTest`.
- [x] 3. `ClientTemplates` (`/admin/client-templates`). Tests: `ServicesIntegrationTest`.
- [x] 4. Admin: `PaymentSettings.vue` tab; `ClientUpdates.vue`, `TemplatePicker.vue`, on hold and late in `RequestsPage.vue`.
- [x] 5. Client page: `ProjectSteps.vue` bubble, `ProjectProgress.vue` bar and list, locked payment, on hold.
- [x] 6. Services page: hosting question, `BrandBand.vue`, the line on ready-made systems.
- [x] 7. All tests, type check, both sides in the browser.
- [x] 8. Admin menu: `V72__admin_menu_pins.sql`, `GET/PUT /admin/menu`, `AdminMenu.vue`. Test: `AdminToolsIntegrationTest`.
