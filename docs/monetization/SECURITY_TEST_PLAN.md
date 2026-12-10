# Noor Plus — Security and Acceptance Test Plan

This plan is a release gate, not evidence that tests have already run.

## Identity and authorization

- Missing Firebase ID token returns 401.
- Invalid, expired, revoked, or wrong-project ID token returns 401.
- A valid token can read only the entitlement and orders for its verified UID.
- Supplying another UID in query/body/header never changes the authenticated UID.
- A client-supplied `plan`, `status`, `isPlus`, price, currency, or expiry is ignored or rejected.
- Firebase Admin/service-account credentials exist only in server-side secret storage.

## Checkout and order integrity

- Unknown plan code is rejected.
- Price and currency are loaded from server-side allowlisted configuration.
- Client-supplied amount/currency/provider status cannot alter the order.
- Duplicate checkout requests with the same idempotency key do not create duplicate payable orders.
- An order is bound to the verified UID before any provider handoff.
- Browser success/cancel query parameters never activate membership.
- Pending, abandoned, or failed orders grant no Plus access.

## Webhook integrity (only when supported by the approved provider)

- Missing or invalid signature is rejected.
- Signature verification uses the exact raw request bytes and server-only secret.
- Unknown event types are safely ignored and logged without granting access.
- Replayed event IDs are processed once.
- Duplicate deliveries do not duplicate orders or extend expiry twice.
- Events for unknown orders or mismatched amount/currency are quarantined.
- A refund, chargeback, cancellation, or dispute updates entitlement according to the documented policy.
- Provider secrets and raw payment credentials never appear in logs.

## D1 schema checks

- Migration runs against a disposable test database before production.
- Existing production tables and data remain unchanged.
- Duplicate referral codes are rejected.
- A user cannot refer themselves.
- A referred UID can be associated with at most one referral.
- Duplicate provider event IDs are rejected by the primary key.
- Duplicate provider checkout/payment IDs are rejected when non-null.
- Invalid plan and status values are rejected by CHECK constraints.
- Foreign keys and indexes are inspected against the final schema design.

## Product behavior and resilience

- Free Quran, core reading, essential adhkar, prayer times, and qibla work without sign-in.
- API outage never blocks free core functionality.
- Offline cache contains only the last server-verified entitlement and has a bounded expiry/grace policy.
- Account switching clears the previous account's cached entitlement before loading the new account.
- Expired/refunded/revoked membership removes Plus-only access without deleting user-created free content.
- Accessibility and responsive layout are checked on narrow mobile screens and desktop.

## Manual verification if only iyzico Link is approved

- The exact Link product and the digital-membership description are approved by iyzico.
- The customer sees the correct one-time/recurring nature before paying.
- No recurring renewal is implied for a one-time link.
- An operator verifies the transaction in the official merchant panel and records an auditable order reference.
- The membership is granted only after independent verification; a customer screenshot or redirect is not proof.
- Refunds and disputes are reconciled and entitlement is adjusted.
- The manual process has least-privilege access and an audit trail.

## Evidence required before release

Attach test output, migration result, provider approval/capability confirmation, sample redacted webhook verification logs (if available), refund test evidence, and a release checklist to the pull request. Never attach card data, identity documents, API secrets, or full customer personal data.
