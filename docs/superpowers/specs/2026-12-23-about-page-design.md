# About page for recruiters: design (approved 2026-12-23)

**Why:** HR people open this page to check Ryan's CV and portfolio. It should win a backend engineering job, catch the eye, and show the real Ryan.

**Page order:** hero (photo, name, headline, Download CV, See projects, LinkedIn/GitHub/Email) → projects → experience → certificates → "Let's talk".

- **Eye-catcher:** the photo opens as chunky pixels and sharpens into the real photo, once. Everything else stays calm. Skipped when the visitor prefers reduced motion.
- **Photo:** the cut-out already in the project is the default; an upload in Admin → Profile replaces it. Uploads without transparency are shown in a frame.
- **Projects:** live link, code link, or both (at least one), plus tech tags. First project is large.
- **Experience:** two results shown, the rest behind a click.
- **Empty fields:** their button or section is hidden.
- **Admin:** Portfolio gets both links and tech tags; Profile gets a CV PDF upload, LinkedIn and GitHub.

**Non-goals:** deploying, a contact form, changing the site's pixel-art style.

**Approaches:** (1) backend-first page, picked, because the headline and certificates point there; (2) recruiting-first, rejected by Ryan; (3) hard-coded links in the page, dropped because Ryan wants to add links himself.
