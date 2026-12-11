# Noor Tools Localization and Referral Analytics Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Localize the public tools experience into the seven languages already supported by Noor, and measure user-initiated sharing and referral traffic.

**Architecture:** Reuse the existing `NoorI18n` runtime for locale preference, direction, URL and canonical handling. Keep tool-specific copy in a classic browser script (`window.NoorToolLocales`) and a small DOM adapter (`window.NoorToolsI18n`). Extend the existing Firebase Analytics module for share and referral events.

**Tech Stack:** Static HTML/CSS, classic browser JavaScript, Node.js built-in test runner, Firebase Analytics 11.10.0, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-12-tools-localization-analytics-design.md`

## Global Constraints
- Supported language codes: `ar`, `tr`, `en`, `de`, `fr`, `id`, `ur`.
- `ar` and `ur` are RTL; all other supported languages are LTR.
- No new runtime dependencies.
- Never send location coordinates, tasbih counts, selected dhikr, or share-message contents to analytics.
- Share analytics may include only share method, site page path, language, and sanitized campaign tags.
- Keep the site free and public: no payments, subscriptions, account walls, ads, or paywalls.
- Website-only scope; Android source, APK, app telemetry, and dashboard remain unchanged.

## Review Focus
- Invalid or missing locale values must safely fall back to English.
- Locale changes must update internal navigation, canonical URLs, and share links without adding duplicate event listeners.
- Prayer and geolocation failure states must remain translated.
- Share events must never send message contents or location/tasbih data.
- Privacy copy must cover all seven supported languages.

---

### Task 1: Locale data contract

**Files:**
- Create: `website/tools-locales.js`
- Test: `website/tests/tools-locales.test.mjs`
- Modify: `.github/workflows/website-pages.yml`

**Interfaces:**
- Locale dictionary: `window.NoorToolLocales`.
- Seven-language list: `locale.meta.languages`.
- Each locale exposes `dir`, `common`, `share`, `home`, `directory`, `prayer`, `qibla`, `tasbih`, `meta`, and `privacy`.

- [x] Add Node tests for the seven languages, direction metadata, required non-empty translations, SEO labels, prayer calculation options, and analytics disclosure.
- [x] Add the locale dictionary in a standalone browser script.
- [x] Run locale tests and add them to Website Pages CI.

### Task 2: Language-aware page adapter and SEO

**Files:**
- Create: `website/tools-i18n.js`
- Modify: `website/i18n/runtime.js`
- Modify: `website/index.html`
- Modify: `website/tools/index.html`
- Modify: `website/tools/prayer-times/index.html`
- Modify: `website/tools/qibla/index.html`
- Modify: `website/tools/tasbih/index.html`
- Modify: `website/tools.css`
- Modify: `website/tools-home.css`

**Interfaces:**
- `window.NoorToolsI18n.t(key, fallback)` reads the selected translation.
- DOM translations use `data-tool-i18n` and `data-tool-i18n-attr`.
- Language changes use `NoorI18n.setLanguage(code, {persist:true, updateUrl:true})`.

- [x] Extend canonical-page mapping for all tools pages.
- [x] Add seven-language selectors to the tool directory and each tool page.
- [x] Preserve the current language on internal navigation.
- [x] Localize the home tool-discovery section and all tools page content.
- [x] Localize SEO titles/descriptions, Open Graph/Twitter metadata and JSON-LD language.
- [x] Add CI assertions for selectors, localization scripts, hreflang links and relative links.

### Task 3: Dynamic interactions and sharing

**Files:**
- Modify: `website/tools.js`
- Modify: `website/share.js`

- [x] Localize prayer-time loading, validation, source and error messages.
- [x] Localize Qibla permission, success and error messages.
- [x] Localize tasbih reset messages and number formatting.
- [x] Refresh WhatsApp, Telegram, system-share and copy URLs after language changes.
- [x] Preserve sanitized UTM parameters: `utm_source`, `utm_medium=organic_share`, and `utm_campaign=noor_growth`.

### Task 4: Referral analytics and privacy disclosure

**Files:**
- Modify: `website/site-analytics.js`
- Modify: `website/privacy/index.html`
- Modify: `website/tools/index.html`
- Modify: `website/tools/prayer-times/index.html`
- Modify: `website/tools/qibla/index.html`
- Modify: `website/tools/tasbih/index.html`
- Modify: `website/sitemap.xml`

- [x] Load the existing website analytics module on tools pages.
- [x] Emit `share` events with method, page path, and language.
- [x] Emit `share_referral_landing` only for tagged organic-share visits, with sanitized source and campaign.
- [x] Limit page referrer analytics to the referring hostname; do not send the full referrer URL.
- [x] Disclose analytics and share-source tags on the privacy page in seven languages.
- [x] Add hreflang alternates for each tool URL in sitemap.xml.

### Task 5: Verification and release

- [x] Run locale contract tests in Website Pages CI.
- [x] Run JavaScript syntax checks.
- [x] Run local-link, page, sitemap, sharing-control and RTL checks.
- [x] Confirm changed files are limited to website, shared website i18n, docs and website CI.
- [ ] Complete final read-only code review and verify no payment/subscription/Android/admin changes.
- [ ] Merge only after final review and required checks remain successful.
- [ ] Verify Cloudflare production deployment before claiming the changes are live.
