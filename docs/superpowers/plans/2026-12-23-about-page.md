# About Page Implementation Plan

**Goal:** A recruiter-facing About page with photo, CV and project links, all editable in the admin.
**Architecture:** Extend the existing profile and project endpoints with a V49 migration; rebuild `AboutView.vue` with the pixel kit. No new dependencies.
**Tech Stack:** Spring Boot, Flyway, PostgreSQL; Vue 3, TypeScript.
**Spec:** `docs/superpowers/specs/2026-12-23-about-page-design.md`

## Global Constraints
- Pixel kit only: `site.css`, `components/pixel/`, `lib/sprites.ts`. No blur or rounded corners.
- Nothing is committed or deployed without Ryan asking.

## Review Focus
- `javascript:` or scheme-less links → rejected with 400 (Task 1 test).
- A project with neither link → rejected with 400 (Task 1 test).
- A non-PDF renamed to `.pdf` → rejected with 400 (Task 1 test).
- Saving the profile must not wipe the CV (Task 1 test); replacing or removing it deletes the old public file (Task 1 test).
- Photo fails to load or has no transparency → page still looks right (Task 3 browser check).

### Task 1: Backend
**Files:** create `V49__add_cv_and_project_links.sql`; modify `User`, `AuthDtos`, `OwnerProfileController`, `FileStorage`, `Project`, project DTOs, `ProjectService`, `docs/API_CONTRACT.md`; test `ApiIntegrationTest`.
**Produces:** `OwnerProfile` + `cvUrl, linkedinUrl, githubUrl`; `POST|DELETE /admin/profile/cv` (multipart `cv`) → `OwnerProfile`; `Project` + `repoUrl: string|null, technologies: string[]`, `projectUrl` nullable.
- [x] Write failing tests `ownerProfileHasCvAndLinks`, `projectsHaveLiveAndCodeLinks`; run and see them fail
- [x] Implement; existing GitHub/GitLab project links move to `repo_url`
- [x] Full test suite passes

### Task 2: Admin forms
**Files:** `admin/types.ts`, `lib/types.ts`, `ProfilePage.vue`, `PortfolioPage.vue`.
- [x] CV upload/replace/remove, LinkedIn, GitHub; two project links and comma-separated tech
- [x] `npm run type-check` passes

### Task 3: About page
**Files:** create `components/pixel/PixelPortrait.vue`, `components/site/ProjectCard.vue`, `lib/contact.ts`, `assets/about/ryan.webp`; modify `AboutView.vue`, `SiteFooter.vue`, `lib/sprites.ts` (mail icon).
- [x] Build in the spec's order
- [x] Check with the real backend: desktop, phone, empty data, reduced motion, admin round trip
