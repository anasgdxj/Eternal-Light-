# Noor Al-Abad Daily Publisher Implementation Plan

> **For agentic workers:** Use the GitHub feature branch `feature/noor-alabad-publisher` and verify each step before integration.

**Goal:** Build a standalone daily content publisher for the official Noor Al-Abad WhatsApp Channel.

**Architecture:** A Cloudflare Worker serves the owner dashboard and API. D1 stores the content pool, scheduled posts, sessions, and delivery log. Cron prepares three posts per day and Telegram sends an owner notification; WhatsApp publication stays manual.

**Tech Stack:** Cloudflare Workers, Cron Triggers, D1, Telegram Bot API, Node.js built-in test runner.

**Spec:** `docs/superpowers/specs/2026-12-09-noor-alabad-publisher-design.md`

## Global Constraints
- Public app site is `https://noor-alabad.pages.dev`; do not embed the dashboard there.
- WhatsApp publication requires owner confirmation and must not automate WhatsApp Web.
- Keep all credentials in Cloudflare Worker Secrets, never in Git.
- Timezone is `Europe/Istanbul`; Cron expression is `0 5,11,17 * * *`.

## Review Focus
- Invalid timestamps must not select a wrong slot.
- Duplicate Cron deliveries must not create duplicate same-day posts.
- Missing Telegram secrets must not block content preparation.
- Expired or malformed sessions must not authorize requests.
- General supplications must not be presented as hadith.

---

### Task 1: Time-zone and content primitives

**Files:**
- Create: `whatsapp-publisher/core.js`
- Test: `whatsapp-publisher/tests/core.test.js`
- Create: `whatsapp-publisher/package.json`

- [x] Verify Istanbul slot conversion for UTC times 05:00, 11:00, and 17:00.
- [x] Verify invalid timestamps and non-scheduled hours.
- [x] Verify least-used content rotation and source footer.
- [x] Run `npm test` (9 tests pass in local verification).

### Task 2: D1 schema and seed content

**Files:**
- Create: `whatsapp-publisher/migrations/0001_init.sql`

- [x] Create content library, scheduled posts, rate limits, sessions, and delivery log tables.
- [x] Seed three initial source-attributed entries for each schedule slot.
- [x] Apply the schema and initial content to the EU D1 database.

### Task 3: Owner dashboard and scheduled Worker

**Files:**
- Create: `whatsapp-publisher/worker.js`
- Create: `whatsapp-publisher/README.md`

- [x] Implement password-protected owner dashboard, D1 sessions, and login rate limiting.
- [x] Implement idempotent daily scheduling and Telegram notification handling.
- [x] Deploy the Worker with its D1 binding.
- [x] Configure Cron and enable the Worker subdomain.
- [ ] Add `ADMIN_PASSWORD`, `TELEGRAM_BOT_TOKEN`, and `TELEGRAM_CHAT_ID` as Worker Secrets.
- [ ] Verify a Telegram test notification and owner login after secrets are configured.

### Task 4: Integration and release

- [x] Keep work isolated on `feature/noor-alabad-publisher`.
- [ ] Run the final integration check after owner secrets are configured.
- [ ] Open a pull request for review; do not merge into `main` without owner approval.
