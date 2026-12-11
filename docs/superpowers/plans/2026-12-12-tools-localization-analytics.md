# Noor Tools Localization and Referral Analytics Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Localize the complete public tools experience into the site's seven languages and measure organic sharing/referral traffic transparently.

**Architecture:** Reuse the existing `NoorI18n` runtime for the selected language, direction, URL, and canonical URL. Keep tool-specific translations in an independently testable module, and extend the current Firebase Analytics integration for share and referral events.

**Tech Stack:** Static HTML/CSS, browser JavaScript ES modules, Node.js built-in test runner, Firebase Analytics 11.10.0, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-12-tools-localization-analytics-design.md`

## Global Constraints
- Supported language codes: `ar`, `tr`, `en`, `de`, `fr`, `id`, `ur`.
- `ar` and `ur` are RTL; all other supported languages are LTR.
- No new runtime dependencies.
- Analytics must never include location coordinates, tasbih counts, selected dhikr, or share-message contents.
- Keep the site free and public; do not add payments, subscriptions, accounts, ads, or paywalls.
- Website-only scope; Android and dashboard files must remain unchanged.

## Review Focus
- Invalid, unsupported, or missing `lang` values must resolve to a valid fallback without breaking the page.
- Language changes must keep internal page links, tool navigation, canonical URLs, and social preview URLs aligned.
- Dynamic API and geolocation error messages must be translated, including failure and permission-denied paths.
- Analytics must emit one event per user action, never duplicate click handlers on page changes, and must omit sensitive values.
- Privacy page language coverage must match all seven available locales.

---

### Task 1: Locale data contract and tests

**Files:**
- Create: `website/tools-locales.mjs`
- Test: `website/tests/tools-locales.test.mjs`

**Interfaces:**
- Produces `TOOL_LOCALES`, `SUPPORTED_TOOL_LANGUAGES`, and `getToolText(lang, key, fallback)`.
- `getToolText` accepts a locale code, a dotted key, and an optional fallback; unknown locale/key falls back to English, then the supplied fallback.

- [ ] **Step 1: Write failing tests** for the seven locale codes, identical translation key sets, non-empty strings, Arabic/Urdu direction metadata, and unknown-locale fallback.
- [ ] **Step 2: Run** `node --test website/tests/tools-locales.test.mjs`. Expected: FAIL because `tools-locales.mjs` does not exist.
- [ ] **Step 3: Implement** the complete translation data and `getToolText` in `website/tools-locales.mjs`.
- [ ] **Step 4: Run** `node --test website/tests/tools-locales.test.mjs`. Expected: all locale contract tests pass.
- [ ] **Step 5: Commit** as `feat: add seven-language tool copy`.

### Task 2: Language-aware page adapter and SEO metadata

**Files:**
- Create: `website/tools-i18n.js`
- Modify: `website/i18n/runtime.js`
- Modify: `website/tools/index.html`
- Modify: `website/tools/prayer-times/index.html`
- Modify: `website/tools/qibla/index.html`
- Modify: `website/tools/tasbih/index.html`
- Modify: `website/index.html`
- Modify: `website/tools.css`
- Modify: `website/tools-home.css`

**Interfaces:**
- `window.NoorToolsI18n.t(key, fallback)` returns the active-locale string.
- Page adapters consume `data-tool-i18n` and `data-tool-i18n-attr` attributes.
- The language selector calls `NoorI18n.setLanguage(code, {persist:true, updateUrl:true})`.

- [ ] **Step 1: Add localization contract tests** for selector options, language query synchronization, and missing-key safety; run them and confirm expected failures.
- [ ] **Step 2: Add page keys** for `toolsHome`, `toolsPrayer`, `toolsQibla`, and `toolsTasbih` to the existing canonical base resolver.
- [ ] **Step 3: Add the adapter** to translate text, labels, document direction, title/description, Open Graph/Twitter, and JSON-LD language on initial load and `noor:langchange`.
- [ ] **Step 4: Add seven-language selectors** and mark internal tool/site links to preserve the selected language.
- [ ] **Step 5: Localize homepage tool discovery and share panel** while retaining current visual identity and responsive layout.
- [ ] **Step 6: Run** locale tests and Website Pages local-link validation. Expected: no missing translations, no missing assets, and every tool page declares a language selector.
- [ ] **Step 7: Commit** as `feat: localize public tools pages`.

### Task 3: Dynamic tool and share messages

**Files:**
- Modify: `website/tools.js`
- Modify: `website/share.js`
- Modify: `website/tools-locales.mjs`
- Test: `website/tests/tools-locales.test.mjs`

**Interfaces:**
- Dynamic UI text is retrieved through `window.NoorToolsI18n.t(key, fallback)`.
- Share URLs retain `utm_source`, `utm_medium=organic_share`, and `utm_campaign=noor_growth`.

- [ ] **Step 1: Add failing coverage** for all dynamic message keys consumed by prayer, Qibla, tasbih, and share flows.
- [ ] **Step 2: Run** the locale test and confirm missing dynamic keys fail.
- [ ] **Step 3: Replace hard-coded Arabic status, error, and share messages** with the translation adapter.
- [ ] **Step 4: Run** locale tests and JavaScript syntax checks. Expected: all required keys exist and scripts parse.
- [ ] **Step 5: Commit** as `feat: localize tool interactions and sharing`.

### Task 4: Referral analytics and privacy disclosure

**Files:**
- Modify: `website/site-analytics.js`
- Modify: `website/privacy/index.html`
- Modify: `website/i18n/locales-rtl-en.js`
- Modify: `website/i18n/locales-tr-de-fr-id.js`
- Modify: `.github/workflows/website-pages.yml`
- Test: `website/tests/tools-locales.test.mjs`

**Interfaces:**
- Emit `share` with `method`, `content_type=site_page`, and `item_id=pathname`.
- Emit `share_referral_landing` only when `utm_medium=organic_share`, using sanitized `utm_source` and `utm_campaign`.
- Keep the existing `page_view` and `apk_download_click` events.

- [ ] **Step 1: Add failing contract checks** for the privacy translation key in each locale and for the required analytics event names/allowed fields.
- [ ] **Step 2: Run** the tests and confirm the missing disclosure/event contract fails.
- [ ] **Step 3: Add analytics delegation** for share buttons and campaign-tagged visits, with a per-page guard against duplicate listeners.
- [ ] **Step 4: Add privacy copy** in Arabic, Turkish, English, German, French, Indonesian, and Urdu.
- [ ] **Step 5: Run** locale tests, JavaScript syntax checks, and Website Pages validation. Expected: all seven disclosure translations and share events are covered.
- [ ] **Step 6: Commit** as `feat: measure organic share referrals`.

### Task 5: Full validation and release review

**Files:**
- Modify: `.github/workflows/website-pages.yml` if required by tests.

- [ ] **Step 1: Run** `node --test website/tests/tools-locales.test.mjs`.
- [ ] **Step 2: Run** `node --check` on all changed JavaScript files.
- [ ] **Step 3: Verify** the PR diff changes only public website files, shared website i18n files, and the website validation workflow.
- [ ] **Step 4: Verify** no payment, subscription, membership, checkout, or paywall UI/logic was introduced.
- [ ] **Step 5: Run** Website Pages workflow and review all job steps.
- [ ] **Step 6: Perform a read-only code review against the design and review-focus list.
- [ ] **Step 7: Commit** any final verified fixes and create a PR; do not claim production release before Cloudflare confirms deployment.
