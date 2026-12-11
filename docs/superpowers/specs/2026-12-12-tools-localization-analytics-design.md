# Noor Tools Localization and Referral Analytics — Design

## Intent
Make the public tools section usable in the same seven languages already supported by the Noor website, preserve the visitor's language while navigating between pages, and measure user-initiated sharing and visits arriving from shared links. This improves reach beyond Arabic without adding commercial friction.

## Goals
- Support Arabic, Turkish, English, German, French, Indonesian, and Urdu across the tools directory and the three tool pages.
- Keep page direction correct (RTL for Arabic and Urdu; LTR for the other languages).
- Keep language selection consistent with the existing `NoorI18n` preference and `?lang=` URL behavior.
- Update each tools page's title, description, Open Graph/Twitter preview, canonical URL, and structured-data language for the active locale.
- Localize dynamic prayer, Qibla, tasbih, and sharing status messages.
- Record share button clicks and visits arriving with `utm_medium=organic_share`, without collecting precise location or message contents.
- Disclose website analytics and referral parameters in the public privacy policy.
- Keep all site functionality free, with no account wall, payment, subscription, or advertisements.

## Non-goals
- Do not modify Android source code, APKs, Firebase app telemetry, admin dashboard, or its access/security.
- Do not add marketing automation, unsolicited sharing, popups, mailing-list capture, payments, memberships, or subscription UI.
- Do not claim traffic growth or search rankings without actual measurement.

## Approaches Considered
1. Duplicate the website's complete translation runtime for tools pages. Rejected because it creates two language preference stores and risks inconsistent navigation.
2. Extend the current locale files with every tool string. Viable, but it couples tool-specific copy to very large shared dictionaries and creates a large edit surface.
3. Keep the existing `NoorI18n` runtime for language choice, URL, direction, and canonical handling, while using a small tool-specific translation module for the new page content and dynamic tool messages. Chosen because it preserves the current site architecture and keeps tool copy isolated and testable.

## Architecture
- Add a pure locale-data module with all seven languages and a small DOM adapter that listens to `noor:langchange`.
- Add a language selector to each tools page and mark internal links with `data-i18n-keep-lang`.
- Extend the existing canonical-page map for the tools directory and tool-detail pages.
- Instrument share clicks and UTM-tagged referral landings in the existing Firebase Analytics module.
- Update the privacy page in all supported languages to explain anonymous website analytics and share campaign parameters.

## Constraints
- Use native browser APIs and existing Firebase Analytics; add no runtime dependencies.
- Preserve privacy: do not send location coordinates, tasbih counts, selected dhikr, or share-message content to analytics.
- Keep query strings limited to locale and campaign tags; canonical URLs must match the active locale URL.
- Add automated tests for locale completeness, direction metadata, and language fallback.
- Validate every tool page's relative assets and local links in Website Pages CI.

## Acceptance Criteria
- Each supported language renders complete tool content with the correct document direction and translated dynamic states.
- Changing language updates the page content and SEO metadata without reloading and updates `?lang=`.
- Internal links preserve the active language.
- Share actions remain user-initiated and continue to work through WhatsApp, Telegram, system share, and copy.
- Share clicks and UTM referral landings emit analytics events only when Firebase Analytics is supported/configured.
- The privacy policy discloses this website analytics behavior in the seven supported languages.
- The Website Pages workflow and automated locale tests pass.
