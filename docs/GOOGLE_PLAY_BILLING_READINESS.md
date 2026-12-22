# ANASQOR Google Play Billing readiness

Status: foundation only — no live purchases are enabled.

## Intended purchase catalog

Create and verify these products in Play Console before enabling any purchase flow:

| ANASQOR plan | Google Play product type | Product ID |
| --- | --- | --- |
| Monthly | Auto-renewing subscription | To be assigned in Play Console |
| Yearly | Auto-renewing subscription | To be assigned in Play Console |
| Lifetime | One-time in-app product | To be assigned in Play Console |

Product IDs are immutable after creation. Do not invent IDs in the app or assume the website plan codes are valid Play product IDs. Configure the actual IDs only after the Play Console catalog exists.

## Required architecture

1. Android app uses Google Play Billing Library 9.2.1 to load localized ProductDetails and launch the Play purchase UI.
2. The app sends the signed-in Firebase UID, product ID, purchase token, and package name to an authenticated server endpoint. The client must never grant PLUS from a local callback or a locally supplied price/status.
3. Cloudflare Worker backend verifies the purchase token with Google Play Developer API:
   - Subscriptions: purchases.subscriptionsv2.get.
   - Lifetime one-time product: purchases.products.get.
4. Backend validates the expected package name, product ID, purchase state, and account binding; stores purchase tokens idempotently; acknowledges eligible purchases only after verification; and writes the authoritative membership record.
5. Configure Real-time Developer Notifications (RTDN) through Cloud Pub/Sub so renewals, cancellations, expirations, refunds, and revocations update the same membership record.
6. Website and Android continue reading the same server-authoritative membership snapshot. A Play purchase must not be represented as a website gateway transaction.
7. On app start/resume, query owned purchases and ask the backend to reconcile them. Never unlock access for PENDING, canceled-before-completion, invalid, expired, refunded, or revoked purchases.

## Database foundation added in migration 0003\n\nThe `0003_google_play_billing.sql` migration adds a purchase ledger with unique purchase-token hashes, encrypted-token storage, product/package binding, plan mapping, lifecycle state, expiry and acknowledgement fields, plus a deduplicated RTDN inbox. The migration intentionally does not grant membership or change the existing `memberships.source` constraint. The server integration must use the existing `payment_webhook` membership source and preserve the provider identity in the membership note/audit metadata until a reviewed schema migration formally expands source types.\n\n## Backend work still required

- Add a dedicated authenticated Play purchase verification endpoint.
- Add server-only Google Play Developer API credentials through protected deployment secrets; never commit service-account JSON or private keys.
- Add purchase-token storage with a unique constraint and audit history.
- Add RTDN authentication, notification parsing, deduplication, and reconciliation jobs.
- Extend membership source metadata to distinguish `google_play` from manual/admin and future website providers.
- Add tests for duplicate tokens, wrong package/product, pending purchases, renewal, grace period, account hold, cancellation, expiration, refund, and revocation.

## Release and policy gates

- Keep the purchase UI hidden/disabled until product IDs, backend verification, RTDN, and Play Console testing are complete.
- For digital subscriptions and app features distributed through Google Play, use Google Play Billing unless the developer has enrolled in an applicable Google alternative-billing programme.
- Display localized Play-provided prices and disclose renewal frequency, price, renewal terms, and cancellation management clearly.
- Provide a visible subscription-management route using the Google Play subscription center.
- Use internal/closed testing and Play test accounts before production. A locally installed APK outside Play cannot validate the complete production Play purchase flow.

## Current repository foundation

- Version catalog defines Play Billing Library 9.2.1.
- Android app declares the Play Billing dependency.
- No purchase flow, product IDs, Play Developer API credentials, RTDN subscription, or live entitlement grants are configured by this change.
- Existing application ID, signing configuration, Firebase setup, and current membership behavior are intentionally unchanged.
