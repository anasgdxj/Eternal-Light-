# Noor Plus — Implementation Readiness

## Current status

This work is on `feature/noor-membership-foundation` and is proposed through draft PR #44. It is not merged or deployed.

- [x] Define the free-core / optional-Plus product boundary.
- [x] Add a D1 migration draft for entitlements, orders, webhook idempotency, and referrals.
- [x] Add a public membership information page with explicit "not available for purchase" status.
- [x] Document server-authoritative entitlement and secret-handling rules.
- [ ] Review and validate the migration against the actual D1 schema and backup.
- [x] Inspect Cloudflare Pages: `SITE_DB` is bound in preview and production; Functions are enabled.
- [x] Configure `FIREBASE_PROJECT_ID=noor-forever` in the Pages preview environment.
- [x] Create an isolated EU D1 preview database, bind preview `SITE_DB` to it, and apply migrations 0001 and 0002.
- [x] Verify the preview database contains the expected seven tables; production D1 remains untouched.
- [x] Establish an isolated feature-branch Pages preview deployment. The separate `noor-alabad-preview` project tracks only this branch and uses the isolated preview D1; the production Direct Upload project is unchanged.
- [ ] Add `FIREBASE_PROJECT_ID=noor-forever` to production Pages settings only when the release is approved.
- [ ] Review, back up, and apply the membership migration to production only after explicit release approval.
- [x] Implement server-side Firebase ID-token verification and read-only entitlement API; unauthenticated preview requests return 401 as expected.
- [x] Implement authenticated, paginated order-history API scoped to the verified UID.
- [x] Add a Firebase sign-in account portal for membership status and order history; checkout remains disabled.
- [x] Add automated SQLite migration constraint smoke tests and CI syntax checks.
- [ ] Implement provider adapter only after written provider capability confirmation.
- [ ] Complete privacy, cancellation, refund, and digital-service terms.
- [x] Run migration constraint tests, Website Pages checks, and Android CI on validated commits. [ ] Complete authenticated entitlement ownership tests, Android account parity tests, and payment sandbox tests.
- [ ] Deploy and publish only after review and explicit release approval.

## Payment-provider constraint: individual iyzico application

The public iyzico Help Center says an individual without a company may apply for the Link payment product, while Virtual POS and Marketplace Payment Solution require a company. The Link product is created and managed through the iyzico control panel and does not itself require a technical integration.

Therefore:

1. Do not assume an individual Link account includes API credentials, recurring subscription billing, signed webhooks, or automated refunds.
2. Do not represent a one-time payment link as an automatically renewing subscription.
3. If Link is approved, the first supported launch may be a clearly disclosed one-time/manual payment flow, subject to iyzico's written approval for this digital membership model.
4. Do not grant membership from a browser return URL, screenshot, customer claim, or unverified email.
5. If a payment cannot be verified server-to-server, keep the order pending until an authorized, auditable reconciliation confirms it.
6. Keep monthly/yearly recurring plans disabled unless the provider confirms recurring billing for this exact seller account and provides a supported server-verifiable event or API.
7. Keep lifetime purchase disabled until refund, service duration, and consumer-law terms are confirmed.

## Backend contract (provider-neutral)

All private endpoints must verify a Firebase ID token on the server. The UID is taken only from the verified token, never from a request body.

### Read current entitlement

`GET /api/membership/entitlement`

Authenticated response:

```json
{
  "plan": "free",
  "status": "inactive",
  "features": [],
  "expiresAt": null
}
```

The server derives the response from D1. The client cannot submit or override plan/status.

### Read account orders

`GET /api/membership/orders`

Authenticated response contains only the caller's own orders. Never accept a UID query parameter as authorization.

### Checkout

No checkout endpoint is enabled in this foundation. When a provider is approved, checkout creation must:
- accept only an allowlisted plan code;
- derive the price and currency from server-side configuration;
- create a pending order before redirecting;
- bind the order to the verified Firebase UID;
- never accept amount, currency, provider status, or entitlement from the browser;
- apply rate limits and request idempotency.

### Provider event processing

A provider adapter must verify the provider's signature using the raw request body and a server-only secret, reject stale/replayed events where supported, and persist provider event IDs under a unique constraint before changing entitlement state. Duplicate deliveries must be harmless.

## Entitlement state rules

- `active`: grant only after server-verifiable successful payment or a separately audited administrative grant.
- `pending`: no Plus access.
- `grace_period`: only if the approved provider's renewal contract and grace policy are explicitly implemented.
- `canceled`: access remains only until a verified paid-through date, if the provider contract supports it.
- `expired`, `refunded`, `disputed`, `revoked`: no paid access, subject to a documented dispute policy.
- `plus_lifetime`: no expiry only after a verified one-time payment and approved terms.

Free Quran, essential adhkar, prayer times, qibla, and core reading must remain usable if authentication, network, payment, or entitlement services fail.

## Required legal and customer-facing pages

Before accepting money, verify that the public site has accurate, accessible pages for:
- Privacy Policy;
- About;
- Contact;
- Digital service delivery / access policy;
- Cancellation and refund policy;
- Distance Sales / Pre-Information terms where applicable;
- membership renewal and cancellation details for any recurring plan.

Do not publish fictitious company details, a false physical address, unapproved provider logos, or claims that a plan is available before it is.

## Release gates

A release is blocked until all of these are true:
- provider confirms seller eligibility and the exact digital-membership business model;
- supported payment method, currencies, settlement, fees, refunds, disputes, and customer countries are documented;
- recurring billing and webhook/API capabilities are confirmed if recurring plans are offered;
- D1 migration has been reviewed, backed up, and applied to the correct database;
- authentication, authorization, webhook signature, replay, idempotency, and ownership tests pass;
- cancellation, refund, privacy, and consumer-law wording is reviewed;
- a complete test purchase and refund have been completed in the provider's supported test process;
- no payment secret is present in public website assets, Android assets, or client-side configuration.


## Verification update — 2026-12-11 (supersedes stale preview checklist items above)

The isolated Git-connected preview project is now active and the current immutable deployment is:
- Project: `noor-alabad-preview`
- Branch: `feature/noor-membership-foundation`
- Commit: `befd16b611367699ef05d7cf1ce0bea1aa01ff2d`
- Deployment: `fe29420c-e7b3-4ec7-bcb3-28e3db1d7da3`
- URL: `https://fe29420c.noor-alabad-preview.pages.dev`

Verified after deployment:
- [x] Preview home, `/membership/`, and `/membership/account/` return HTTP 200.
- [x] Both private membership APIs return HTTP 401 without an Authorization bearer token.
- [x] User manually confirmed successful Google sign-in after adding the immutable deployment hostname to Firebase Authorized Domains.
- [x] Website Pages CI and Android CI completed successfully on the tested commit.
- [x] Preview uses isolated D1 `noor-alabad-membership-preview`; production Pages project `noor-alabad` and production D1 remain unchanged.

Still not verified:
- [ ] Authenticated API response using a real signed-in browser session. The user confirmed Google sign-in, but no ID token was collected or exposed to external tools (intentionally).
- [ ] A valid-token free-entitlement response and cross-account authorization test.
- [ ] Active-Plus entitlement test with controlled test data.
- [x] Add optional Android email/password account UI and read-only entitlement API client. [ ] Complete Google sign-in on Android, same-UID verification, authenticated API tests, and a bounded UID-bound cache.
- [ ] Provider approval, payment verification, refunds, legal terms, and end-to-end sandbox purchase.

Use the immutable deployment URL above for this test build. The branch alias previously configured in Firebase currently returned Cloudflare Pages 404 and must not be treated as the working preview address. No production release or payment activation is authorized by these tests.


## Android integration update — 2026-12-11

The Android email/password account and read-only entitlement client have been added to the feature branch. The response parser is covered by new unit tests. Android CI run #480 passed all unit tests, debug/release smoke builds, release APK signature verification, and artifact uploads on commit `198dea3e08e47b2dc5c0ccaf09af65d1e0c7e6fa`. The parser tests were added afterward in commit `11bb24df5d6e0e661386d8206876dca8c1c7f82d`; Android CI #481 is the validation run for that newer commit and must finish successfully before the latest commit is called build-verified.

Android does not yet have Google sign-in. The Android `google-services.json` contains the correct project/package client but no OAuth client configuration. Configure the Android OAuth client and Web Client ID before implementing native Google Credential Manager sign-in. Until then, only email/password accounts are supported on Android, and same-UID parity with the website has not been demonstrated.

The app deliberately targets the official production hostname, but production membership Functions/configuration and the D1 membership migration have not been deployed. No paid-feature gates or membership cache are active. Production deployment, production migration, checkout/payment activation, APK release, and PR merge remain separate approval gates.
