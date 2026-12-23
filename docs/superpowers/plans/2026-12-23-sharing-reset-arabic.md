# Shorts to courses, link previews, forgot password, Arabic (approved 2026-12-23)

1. **Shorts → course.** A short without a linked course shows the best match between its tags and active course titles. The admin list keeps showing only hand-picked links.
2. **Link previews.** The Cloudflare worker puts title, description and picture tags into pages requested by link-preview bots. Pictures are static pixel cards made by `frontend/scripts/share-cards.mjs`; uploaded covers and YouTube thumbnails are used as they are. If the API is slow or down, the page keeps the general tags.
3. **Forgot password.** `POST /auth/password-reset` (always the same answer) emails a link valid for 30 minutes and usable once; only a hash is stored. A reset signs the account out everywhere. Hidden until `MAIL_HOST` and `MAIL_FROM` are set.
4. **Arabic.** `t('English text')` looks up `src/lib/ar.ts`; English is the fallback. Right-to-left layout. The admin stays English. Course and article text stays as written.

Not included: Arabic page addresses, translating course content, choosing an email provider.
