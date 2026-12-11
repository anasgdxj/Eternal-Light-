# Noor PLUS — Implementation Readiness

## Current status — 2026-12-11

The membership foundation is being reconstructed on `feature/noor-plus-mainline-v2-2026-12-11`, based on the current `main` branch. Legacy draft PR #44 remains open and unmerged but is not safe to merge because its source branch diverged from current `main`. The original PR and branch are being preserved.

### Implemented in the source branch

- [x] Define a free-core / optional-PLUS product boundary.
- [x] Add the Noor PLUS information page with purchase disabled and clear draft-price wording.
- [x] Add the Firebase-backed website account portal for Google and email/password sign-in, entitlement display, and order history.
- [x] Add server-side Firebase ID-token verification.
- [x] Add authenticated, UID-scoped, read-only entitlement and paginated order-history endpoints.
- [x] Add D1 migration 0002 for entitlements, orders, webhook-event idempotency, and referrals.
- [x] Add automated SQLite migration-constraint tests.
- [x] Add optional Android account UI with Google-only sign-in and a read-only entitlement client.
- [x] Add Android response-parser tests.
- [x] Set the Android membership API default to the official production hostname and reject non-HTTPS endpoints.

### Not yet verified on the reconstructed branch

- [ ] Run GitHub Actions for the latest rebased commit and resolve any failures.
- [ ] Build and install the latest Android APK on a physical device.
- [ ] Verify the actual release signing certificate SHA-1/SHA-256 and refresh `google-services.json` if required.
- [ ] Verify that the same Google account maps to the same Firebase UID on website and Android.
- [ ] Test a valid Firebase ID token against the current isolated preview deployment.
- [ ] Test active entitlement, expiry, ownership isolation, account switching, and disabled/revoked account behavior.
- [ ] Review the latest migration against a backup and the actual D1 schema before any production migration.
- [ ] Complete legal terms, privacy disclosures, cancellation/refund rules, tax handling, and customer-support process.

## Preview environment update — 2026-12-11

- Cloudflare Pages project `noor-alabad-preview` now includes `feature/noor-plus-mainline-v2-2026-12-11` in its custom preview-branch allowlist.
- Preview remains bound to isolated D1 `noor-alabad-membership-preview` and `FIREBASE_PROJECT_ID=noor-forever`.
- Preview deployments remain enabled; production deployments are explicitly disabled for this project.
- A new push on this branch will trigger the dedicated preview deployment. Until it reaches a successful terminal state, do not treat the earlier v1 preview URL as the current test build.
- This new branch is based on latest main commit `b22062d3a8888d80c9f546aa8a4a22886c44523e`, preserving the free growth tools and share controls already merged there.

## Infrastructure boundary

- Production Pages project `noor-alabad` is Direct Upload and remains unchanged.
- Production D1 `noor-alabad-public-site` has not received membership migration 0002.
- Preview D1 `noor-alabad-membership-preview` is isolated; migrations 0001 and 0002 were applied there previously.
- The existing `noor-alabad-preview` project and its last verified immutable URL belong to the older branch, not this reconstructed branch. A new preview deployment and runtime test are still required.
- No production deployment, database migration, APK release, or PR merge has occurred.

## Payment-provider constraint — individual seller in Türkiye

Do not assume an individual iyzico Link account provides API credentials, recurring subscription billing, signed webhooks, or automated refunds. Written provider approval is required for this exact seller account and digital membership model. A one-time payment link must never be described as an automatically renewing subscription.

Monthly/yearly automatic renewal stays disabled until the provider confirms recurring billing and server-verifiable events for this account. Lifetime purchase stays disabled until service-duration, refund, and consumer-law terms are confirmed. Do not bypass provider restrictions or geographic eligibility.

## Product and pricing boundary

- Qur'an, core reading, essential adhkar, prayer times, qibla, and essential app functions remain free.
- Noor PLUS is optional and adds customization, expanded audio where distribution rights permit, reading insights, and cross-device sync.
- Planning prices (not final offers): $1.49 monthly, $9.99 yearly, and $19.99 lifetime.
- No advertising, checkout, card collection, payment activation, entitlement-write endpoint, or paid feature gate is enabled.

## Release gates

A production rollout requires a separate explicit approval after code review, successful CI, device tests, UID ownership tests, D1 backup/migration review, provider approval, legal review, and payment sandbox verification. Do not merge the legacy PR #44 or deploy production as part of this reconstruction.
