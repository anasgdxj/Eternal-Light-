# Noor Shareable Quran and Dhikr Cards Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add six verified, branded Quranic-supplication/dhikr cards with standalone public URLs and user-initiated sharing to the Noor Al-Abad website.

**Architecture:** Use six static HTML detail pages with a shared card catalog/localization/action script. Each page has a unique canonical/social metadata set and a pre-rendered 1200×630 PNG. Reuse the current NoorI18n, share.js, and Firebase site analytics.

**Tech Stack:** Static HTML, CSS, vanilla JavaScript, Node.js built-in tests, Python/Pillow for pre-rendered PNG assets, GitHub Actions, Cloudflare Pages.

**Spec:** `docs/superpowers/specs/2026-12-12-shareable-quran-cards-design.md`

## Global Constraints
- Only the six card entries defined in the spec are included in this release.
- Do not alter Quran/hadith wording or claim that a selected excerpt is a whole verse/hadith.
- Keep Quran/hadith text in Arabic; translate only interface copy, titles and descriptions.
- Each card must cite its primary source and carry Noor Al-Abad branding/site URL in its image.
- No external runtime dependencies, ads, payments, subscriptions, accounts, or unsolicited sharing.
- No changes to Android source, APK, app telemetry or admin dashboard.

## Review Focus
- Duplicate or malformed slugs must be rejected by the content test.
- Each card must contain a source URL matching its exact reference.
- Quran 2:286 is a supplication excerpt, not a full-verse quotation; the label must say so.
- Bukhari 6384 is a cited dhikr phrase, not a full-hadith transcription.
- Invalid saved/query language values must safely fall back to the existing NoorI18n locale.

---

### Task 1: Verified catalog contract (TDD)

**Files:**
- Create: `website/tests/cards-catalog.test.mjs`
- Create: `website/cards/cards-data.js`

**Interfaces:**
- Browser global: `window.NoorShareCards`.
- Catalog: `{ languages, ui, cards }`; every card has `slug`, `kind`, `arabicText`, `reference`, `sourceUrl`, `imagePath`, and localized `title`/`description` maps.

- [ ] **Step 1:** Write tests for six unique slugs, unique permanent paths, source host/reference correspondence, seven-language title/description/UI coverage, and exact Arabic passages.
- [ ] **Step 2:** Run `node --test website/tests/cards-catalog.test.mjs`; expected: fail because the catalog does not exist.
- [ ] **Step 3:** Implement `cards-data.js` with the exact six passages and seven-language UI/title/description copy.
- [ ] **Step 4:** Run `node --test website/tests/cards-catalog.test.mjs`; expected: all catalog contract tests pass.
- [ ] **Step 5:** Commit `feat: add verified shareable card catalog`.

### Task 2: Localized card runtime

**Files:**
- Create: `website/cards/cards.js`
- Create: `website/cards/cards.css`
- Test: `website/tests/cards-catalog.test.mjs`

**Interfaces:**
- Uses `window.NoorShareCards` and existing `window.NoorI18n`.
- Reads `document.body.dataset.cardSlug` for detail pages and `data-cards-directory` for directory page.
- Applies localized title/description/source labels and UI text on initial load and `noor:langchange`.
- Copies `arabicText + reference + canonical URL + Noor Al-Abad brand` from a user-initiated control.

- [ ] **Step 1:** Add failing tests for directory/detail page shell contracts, canonical/source/image placeholders, and required controls.
- [ ] **Step 2:** Run the targeted Node tests and confirm the new page contracts fail before implementation.
- [ ] **Step 3:** Implement safe DOM translation and copy behavior using `textContent`, never HTML injection.
- [ ] **Step 4:** Add responsive RTL/LTR styles with visible brand, source, and website URL.
- [ ] **Step 5:** Run catalog tests and JavaScript syntax validation; commit `feat: add localized card interactions`.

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

- [ ] **Step 1:** Add each detail page's Arabic passage, accurate excerpt labeling, source anchor, unique canonical/meta title/description, hreflang alternates, and card action controls.
- [ ] **Step 2:** Add the directory page with static crawlable links to every detail page and previews.
- [ ] **Step 3:** Load existing site localization runtime, share.js, site-analytics.js, and the new card catalog/runtime with correct nested relative paths.
- [ ] **Step 4:** Run local-link, duplicate-id, title/canonical/source, and seven-language selector tests; commit `feat: add standalone Quran and dhikr card pages`.

### Task 4: Branded share images

**Files:**
- Create: `website/assets/cards/<slug>.png` for all six slugs.
- Modify: six detail HTML pages and directory page.

- [ ] **Step 1:** Generate six 1200×630 PNG images using the same exact Arabic text, localized title, reference, emerald/gold Noor styling, and visible `noor-alabad.pages.dev` branding.
- [ ] **Step 2:** Validate all image headers, dimensions, non-empty content, text/reference presence in the source card composition, and file existence.
- [ ] **Step 3:** Set matching `og:image`, `twitter:image`, directory thumbnail, and download URLs.
- [ ] **Step 4:** Commit `feat: add branded social card images`.

### Task 5: Website discovery, analytics and CI

**Files:**
- Modify: `website/index.html`
- Modify: `website/tools/index.html`
- Modify: `website/sitemap.xml`
- Modify: `website/site-analytics.js`
- Modify: `.github/workflows/website-pages.yml`
- Test: `website/tests/cards-catalog.test.mjs`

- [ ] **Step 1:** Add concise cards-library links to the homepage and tools directory.
- [ ] **Step 2:** Add all seven public URLs (directory + six details) and hreflang alternates to the XML sitemap with current `lastmod`.
- [ ] **Step 3:** Track `copy_card_text` and `card_image_download` without recording copied content.
- [ ] **Step 4:** Add CI checks for syntax, card catalog tests, all detail pages, source links, image assets, dimensions, canonical URLs, and sitemap entries.
- [ ] **Step 5:** Run the complete Website Pages workflow; commit `feat: connect card library to site discovery and analytics`.

### Task 6: Review and release

- [ ] Review the entire diff against the spec and all six source citations.
- [ ] Confirm no Android, APK, dashboard, billing, subscription or account changes.
- [ ] Create a PR, wait for Website Pages checks, and merge only after a clean review.
- [ ] Verify Cloudflare Pages production deployment and the public URL for all seven pages.
