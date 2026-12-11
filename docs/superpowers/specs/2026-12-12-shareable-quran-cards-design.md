# Noor Al-Abad Shareable Quran and Dhikr Cards — Design

## Intent
Create a small, verified library of visually shareable Quranic supplications and one authenticated dhikr entry on the public Noor Al-Abad website. Every card must have a permanent standalone page, its exact Arabic text, a direct primary-source citation, a branded downloadable image, and user-initiated share/copy actions. The purpose is organic discovery and return visits, not monetization.

## Goals
- Add a public cards directory at `/cards/` and six permanent detail pages.
- Publish five Quranic supplication excerpts and one dhikr phrase sourced from Sahih al-Bukhari.
- Preserve exact Arabic text and precise references; clearly identify verse excerpts as excerpts where appropriate.
- Link every card to Quran.com or Sunnah.com as the source.
- Provide a unique 1200×630 social-preview/download PNG per card, with Noor Al-Abad branding and the short source reference embedded in the image.
- Include the brand name and `noor-alabad.pages.dev` inside the visible card design.
- Provide WhatsApp, Telegram, native share, copy-link, copy-text, and image-download actions.
- Reuse the existing seven-language preference, share.js, and Firebase site analytics.
- Localize page UI, card titles, metadata, and descriptions for Arabic, Turkish, English, German, French, Indonesian, and Urdu. The primary Quran/hadith text remains in its original Arabic; do not invent translations.
- Add all card pages to sitemap.xml and link the library from the homepage and tools directory.
- Validate content references, locale completeness, static page paths, PNG assets, and workflow syntax in CI.

## Non-goals
- No user accounts, paid features, checkout, subscriptions, advertisements, or membership.
- No unsolicited posting or automated sharing.
- No changes to Android source, APK, Firebase app telemetry, admin dashboard, or dashboard access controls.
- No user-generated religious text, AI-generated scripture, automatic tafsir, or unverified translations.

## Exact Initial Card Set
1. `dua-rabbana-201` — Quran 2:201, the supplication for good in this life and the Hereafter. Source: https://quran.com/ar/al-baqarah/201
2. `dua-steadfast-hearts-3-8` — Quran 3:8, the supplication for steadfast hearts after guidance. Source: https://quran.com/3:8
3. `dua-prayer-and-family-14-40-41` — Quran 14:40–41, Ibrahim's supplication for establishing prayer and forgiveness for parents and believers. Source: https://quran.com/ibrahim/40-41
4. `dua-for-believers-59-10` — Quran 59:10, the supplication for forgiveness for preceding believers and a sound heart. Source: https://quran.com/al-hashr/10
5. `dua-rabbana-286` — the supplication excerpt at the end of Quran 2:286. The UI must identify it as a supplication excerpt from the verse, not as the complete verse. Source: https://quran.com/ar/al-baqarah/286
6. `dhikr-la-hawla-bukhari-6384` — `لا حول ولا قوة إلا بالله`, cited from Sahih al-Bukhari 6384. The page must not imply that the phrase itself is the entire hadith. Source: https://sunnah.com/bukhari:6384

## Approaches Considered
1. One directory page with a `?card=` query parameter. Rejected because individual cards would share one static canonical/Open Graph payload and provide weaker stable indexing and social previews.
2. Six static detail pages with one shared data/localization/action script. Chosen because every card gets its own canonical URL, OG title/description/image, source link and indexable static text while keeping behavior maintainable.
3. A server-generated image endpoint for every card. Rejected for the initial release because it would add runtime code and infrastructure where pre-rendered PNG assets satisfy the current fixed catalog.

## Architecture
- `website/cards/cards-data.js`: canonical card records and seven-language UI/title/description strings; exports `window.NoorShareCards`.
- `website/cards/cards.js`: language-aware metadata/UI, copy-text behavior, and per-card runtime safeguards. Reuses `NoorI18n`, `share.js`, and `site-analytics.js`.
- `website/cards/cards.css`: card-specific responsive editorial styling layered over existing `tools.css`.
- `website/cards/index.html`: static directory with crawlable links to all six cards.
- `website/cards/<slug>/index.html`: static detail page per card, including exact original Arabic text and the primary-source link.
- `website/assets/cards/<slug>.png`: 1200×630 social previews and downloadable share-card images, generated from the approved catalog copy.
- `website/tests/cards-catalog.test.mjs`: checks card data integrity, source references, expected Arabic passages, language completeness, page metadata and image paths.

## Analytics and Privacy
- Existing delegated `share` analytics will count native/WhatsApp/Telegram/copy-link actions with method, page path, and language.
- Add a `copy_card_text` event with only the card slug and language. Do not send the copied Arabic text.
- Use existing organic-share UTM tags; do not introduce personal identifiers or store copied content.
- Card image downloads may emit a `card_image_download` event with card slug and language only.
- The existing privacy policy already discloses share clicks/referral tags; update its language copy only if a new tracked event requires clarification.

## Constraints
- No external runtime dependencies.
- All shares remain user-initiated.
- The static source text must match the verified Quran.com/Sunnah.com excerpt exactly, including correct verse/hadith references.
- The brand and site URL must be part of each PNG and visible in the HTML card.
- Respect RTL for Arabic and Urdu; LTR for Turkish, English, German, French, and Indonesian.
- Every local asset/script/navigation URL must resolve from both `/cards/` and `/cards/<slug>/`.

## Acceptance Criteria
- All six card pages are individually addressable, indexable, and linked from the cards directory.
- Each detail page has unique canonical, title, description, Open Graph/Twitter metadata, and matching PNG preview.
- Each exact source citation opens the corresponding primary Quran.com or Sunnah.com page.
- Card text copying includes the Arabic phrase, source reference, and Noor Al-Abad URL.
- Users can share through system share, WhatsApp, Telegram, and copy-link; links include existing organic-share campaign tags.
- Users can download the matching PNG; the image itself includes Noor Al-Abad identity and URL.
- The directory and card UI support all seven site languages without translating Quran/hadith text inaccurately.
- Website Pages CI passes JavaScript, content, link, sitemap, image and YAML validation.
- Changes remain limited to public website files, tests, docs, and website CI.
