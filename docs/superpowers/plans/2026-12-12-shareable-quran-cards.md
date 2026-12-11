# Noor Shareable Quran and Dhikr Cards Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add six verified, branded Quranic-supplication/dhikr cards with standalone public URLs and user-initiated sharing to the Noor Al-Abad website.

**Architecture:** Use six static HTML detail pages with a shared card catalog/localization/action script. Each page has a unique canonical/social metadata set and a browser-generated 1200×630 PNG download. Reuse the current NoorI18n, share.js, and Firebase site analytics.

**Tech Stack:** Static HTML, CSS, vanilla JavaScript, Node.js built-in tests, browser Canvas API, GitHub Actions, Cloudflare Pages.

**Spec:** `docs/superpowers/specs/2026-12-12-shareable-quran-cards-design.md`

## Global Constraints
- Only the six card entries defined in the spec are included in this release.
- Do not alter Quran/hadith wording or claim that a selected excerpt is a whole verse/hadith.
- Keep Quran/hadith text in Arabic; translate only interface copy, titles and descriptions.
- Each card must cite its primary source and carry Noor Al-Abad branding/site URL in its downloadable PNG.
- No external runtime dependencies, ads, payments, subscriptions, accounts, or unsolicited sharing.
- No changes to Android source, APK, app telemetry or admin dashboard.

## Review Focus
- Duplicate or malformed slugs must be rejected by the content test.
- Each card must contain a source URL matching its exact reference.
- Quran 2:286 is a supplication excerpt, not a full-verse quotation; the label must say so.
- Bukhari 6384 is a cited dhikr phrase, not a full-hadith transcription.
- Invalid saved/query language values must safely fall back to the existing NoorI18n locale.
- Canvas export must remain readable with long text and right-to-left Arabic shaping.

---

### Task 1: Verified catalog contract (TDD)

**Files:**
- Create: `website/tests/cards-catalog.test.mjs`
- Create: `website/cards/cards-data.js`

**Interfaces:**
- Browser global: `window.NoorShareCards`.
- Catalog: `{ languages, ui, cards }`; every card has `slug`, `kind`, `excerpt`, `arabicText`, `referenceCode`, `sourceUrl`, `title`, `description`, and `reference`.

- [x] Write tests for six unique slugs, source/reference correspondence, seven-language title/description/UI coverage, and exact Arabic passages.
- [x] Run `node --test website/tests/cards-catalog.test.mjs` in Website Pages CI and observe the expected failure while the catalog is absent.
- [x] Implement `cards-data.js` with the exact six passages and seven-language UI/title/description copy.
- [x] Run `node --test website/tests/cards-catalog.test.mjs`; CI result: success on commit `5bc12f5`.

### Task 2: Localized card runtime

**Files:**
- Create: `website/cards/cards.js`
- Create: `website/cards/cards.css`

**Interfaces:**
- Uses `window.NoorShareCards` and existing `window.NoorI18n`.
- Reads `document.body.dataset.cardSlug` for detail pages and `data-cards-directory` for directory page.
- Applies localized title/description/source labels and UI text on initial load and `noor:langchange`.
- Copies `arabicText + reference + canonical URL + Noor Al-Abad brand` from a user-initiated control.
- Downloads a browser-generated 1200×630 PNG; Canvas text direction is RTL and the site Amiri font is loaded before rendering.

- [ ] Add failing tests for cards runtime script and required selectors/actions.
- [ ] Run targeted Node tests and confirm the runtime contract fails before implementation.
- [ ] Implement safe DOM translation and copy behavior using `textContent`, never HTML injection.
- [ ] Implement Canvas image wrapping/export for long Arabic passages with RTL direction and visible source/brand/url.
- [ ] Add responsive RTL/LTR styles.
- [ ] Run catalog tests and JavaScript syntax validation; commit `feat: add localized card interactions and image export`.

### Task 3: Static directory and detail pages

**Files:**
- Create: `website/cards/index.html`
- Create:
  - `website/cards/dua-rabbana-201/index.html`
  - `website/cards/dua-steadfast-hearts-3-8/index.html`
  - `website/cards/dua-prayer-and-family-14-40-41/index.html`
  - `website/cards/dua-for-believers-59-10/index.html`
  - `website/cards/dua-rabbana-286/index.html`
  - `website/cards/dhikr-la-hawla-bukhari-6384/index.html`

- [ ] Add each detail page's Arabic passage, accurate excerpt labeling, source anchor, unique canonical/meta title/description, hreflang alternates, and card action controls.
- [ ] Add the directory page with static crawlable links to every detail page.
- [ ] Load existing site localization runtime, share.js, site-analytics.js, and new card catalog/runtime with correct nested relative paths.
- [ ] Run local-link, duplicate-id, title/canonical/source, and seven-language selector tests; commit `feat: add standalone Quran and dhikr card pages`.

### Task 4: Branded image export

**Files:**
- Modify: `website/cards/cards.js`
- Modify: `website/cards/cards.css`
- Modify: six detail HTML pages and directory page.

- [ ] Render 1200×630 PNG on demand using browser Canvas API.
- [ ] Validate Canvas export contract, source/reference inclusion, filename, and visible website-branding text.
- [ ] Use the existing branded website image as the static social preview and keep unique card title/description/reference in metadata.
- [ ] Run tests and commit `feat: render branded shareable card PNGs`.

### Task 5: Website discovery, analytics and CI

**Files:**
- Modify: `website/index.html`
- Modify: `website/tools/index.html`
- Modify: `website/sitemap.xml`
- Modify: `website/site-analytics.js`
- Modify: `.github/workflows/website-pages.yml`
- Test: `website/tests/cards-catalog.test.mjs`

- [ ] Add concise cards-library links to the homepage and tools directory.
- [ ] Add directory + six detail URLs and hreflang alternates to sitemap.xml with current `lastmod`.
- [ ] Track `copy_card_text` and `card_image_download` with card slug and locale only.
- [ ] Add CI checks for syntax, card catalog tests, all detail pages, source links, canonical URLs, sitemap entries, and image export controls.
- [ ] Run the complete Website Pages workflow; commit `feat: connect card library to site discovery and analytics`.

### Task 6: Review and release

- [ ] Review the entire diff against the spec and all six source citations.
- [ ] Confirm no Android, APK, dashboard, billing, subscription or account changes.
- [ ] Convert the PR from draft, wait for Website Pages checks, and merge only after a clean review.
- [ ] Verify Cloudflare Pages production deployment and the public URL for all seven pages.
