# Noor Tools Localization and Referral Analytics — Design

## Intent
Make the public tools section usable in the same seven languages already supported by Noor, preserve the visitor's language between pages, and measure user-initiated sharing and referrals.

## Goals
- Support Arabic, Turkish, English, German, French, Indonesian, and Urdu on the tools directory and all three tool pages.
- Keep direction correct: Arabic and Urdu RTL; the other five languages LTR.
- Reuse the existing `NoorI18n` preference and `?lang=` behavior.
- Localize SEO titles, descriptions, Open Graph/Twitter previews, canonical URLs, JSON-LD language, navigation, dynamic states, and share text.
- Measure share clicks and visits with `utm_medium=organic_share`.
- Disclose site analytics and referral tags in the privacy policy.
- Keep the entire experience free, public, and usable without account creation.

## Non-goals
- No Android source, APK, app telemetry, admin dashboard, or dashboard access/security changes.
- No payments, checkout, subscriptions, memberships, advertising, popups, marketing automation, or unsolicited sharing.
- No claims of guaranteed traffic growth or search rankings.

## Approaches Considered
1. Duplicate the site's complete localization runtime for the tools. Rejected because it creates separate language preference stores.
2. Put all tool-specific copy into the existing large shared locale files. Viable, but increases coupling and the risk of unrelated website regressions.
3. Reuse `NoorI18n` for language, direction, URL and canonical handling, while providing tool-specific locale data and a small DOM adapter. Chosen because it preserves current behavior and limits the changed surface.

## Architecture
- `website/tools-locales.js` registers a plain browser dictionary at `window.NoorToolLocales`.
- `website/tools-i18n.js` exposes `window.NoorToolsI18n.t(key, fallback)`, translates DOM attributes/content, and reacts to `noor:langchange`.
- Existing `NoorI18n` owns locale preference, direction, query-string synchronization, internal links, and canonical URLs.
- Existing `website/site-analytics.js` measures share clicks and tagged referral landings.
- Privacy copy describes the analytics and share tags in all seven locales.

## Constraints
- No runtime dependencies are added.
- Analytics may include method, page path, language, referring hostname, and sanitized campaign tags.
- Analytics must not include location coordinates, tasbih counts, selected dhikr, share-message contents, or full referrer URLs.
- The tools remain accessible without a login or paid tier.
- Website changes only; no Android or dashboard files.

## Acceptance Criteria
- All seven language packs have complete strings for directory, prayer, Qibla, tasbih, sharing, metadata, and privacy disclosure.
- Arabic/Urdu render RTL; Turkish/English/German/French/Indonesian render LTR.
- Changing language updates page text, SEO metadata, navigation links, and share destinations without a reload.
- Share actions remain user-initiated.
- Referral analytics is emitted only for tagged organic-share traffic and only when Firebase Analytics is supported/configured.
- Website Pages tests, syntax checks, local links, sitemap, and page checks pass.
