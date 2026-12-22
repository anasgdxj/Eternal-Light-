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
3. Bind each purchase to the signed-in app account. Set `obfuscatedAccountId` in the Billing flow to a deterministic, non-reversible digest of the Firebase UID (never email or other personal data); the backend must independently compute the expected digest and compare it with Google's verified purchase response before granting access.
4. Cloudflare Worker backend verifies the purchase token with Google Play Developer API:
   - Subscriptions: `purchases.subscriptionsv2.get`.
   - Lifetime one-time product: prefer `purchases.productsv2.getproductpurchasev2`; validate the returned line item product ID and `purchaseStateContext.purchaseState`. The legacy `purchases.products.get` endpoint remains documented by Google, but new integration should be based on the V2 response model.
5. Backend validates the expected package name, product ID, account binding, and purchase state; stores purchase tokens idempotently; acknowledges eligible purchases only after verification; and writes the authoritative membership record.
6. Configure Real-time Developer Notifications (RTDN) through Cloud Pub/Sub so renewals, cancellations, expirations, refunds, and revocations update the same membership record.
7. Website and Android continue reading the same server-authoritative membership snapshot. A Play purchase must not be represented as a website gateway transaction.
8. On app start/resume, query owned purchases and ask the backend to reconcile them. Never unlock access for PENDING, invalid, expired, refunded, or revoked purchases.

## Membership-state mapping

The current `memberships.status` database constraint allows only `free`, `active`, `expired`, and `revoked`. Do not write Google-specific lifecycle values such as `grace_period`, `on_hold`, or `paused` into that column. Keep the detailed Google lifecycle state in `google_play_purchases.purchase_state`, and map it to the existing membership contract only after applying Google's entitlement rules:

- Verified active subscription, including an eligible grace period: `active` while Google says entitlement remains valid.
- User cancellation with remaining paid time: keep `active` until the verified expiry time; cancellation alone does not immediately revoke access.
- Account hold, pause without entitlement, expiry, refund, or revocation: do not grant PLUS; update the authoritative membership to the appropriate non-entitled state.
- Pending purchase: record as pending if useful for reconciliation, but never grant PLUS or acknowledge it as a completed purchase.

## Database foundation added in migration 0005

The `0005_google_play_billing.sql` migration adds a purchase ledger with unique purchase-token hashes, encrypted-token storage, product/package binding, plan mapping, lifecycle state, expiry and acknowledgement fields, plus a deduplicated RTDN inbox. The migration intentionally does not grant membership or change the existing `memberships.source` constraint. The server integration must use the existing `payment_webhook` membership source and preserve the provider identity in the membership note/audit metadata until a reviewed schema migration formally expands source types.

## Backend work still required

- Add a dedicated authenticated Play purchase verification endpoint.
- Add server-only Google Play Developer API credentials through protected deployment secrets; never commit service-account JSON or private keys.
- Implement authenticated RTDN ingestion, notification parsing, deduplication, and reconciliation jobs.
- Add purchase-token encryption/decryption with a dedicated server-side key; never store plaintext tokens in logs or audit metadata.
- Extend membership source metadata to distinguish `google_play` from manual/admin and future website providers.
- Add tests for duplicate tokens, wrong package/product, account-binding mismatch, pending purchases, renewal, grace period, account hold, cancellation, expiration, refund, and revocation.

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
