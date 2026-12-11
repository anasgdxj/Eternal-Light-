# Noor PLUS — API Deployment Notes

## Read-only membership endpoints

### Current entitlement

`GET /api/membership/entitlement`

- Requires a Firebase ID token in `Authorization: Bearer <token>`.
- The Worker verifies the RS256 signature against Firebase public signing keys and validates the project audience, issuer, subject, and time claims.
- The authenticated UID comes only from the verified token.
- The handler reads only the matching `membership_entitlements.user_uid` row from D1.
- The browser and Android client cannot submit a UID, plan, status, price, expiry, or entitlement state.

The free response is `plan: "free"`, `status: "inactive"`, an empty `features` array, and null `startsAt`/`expiresAt`. A paid response is returned only for an allowlisted active plan whose start and expiry conditions pass server-side validation.

### Account order history

`GET /api/membership/orders` returns a paginated list belonging to the authenticated UID. It selects display-safe order fields only and does not return provider checkout IDs or payment credentials. Pagination requires the `before` and `beforeId` cursor pair together.

## Current repository and Cloudflare state

- The safe integration work is being reconstructed on `feature/noor-plus-mainline-v2-2026-12-11`, created from the current `main` branch.
- Legacy PR #44 is still open, draft, unmerged, and based on a branch that diverged from current `main`; do not merge it.
- Production Pages project `noor-alabad` remains Direct Upload and unchanged.
- Preview Pages project `noor-alabad-preview` and its prior immutable deployment were configured for the older feature branch. That older preview is not evidence that the new branch has been deployed or tested.
- Preview D1 `noor-alabad-membership-preview` is isolated from production; membership migration 0002 was previously applied there.
- Production D1 `noor-alabad-public-site` has not had membership migration 0002 applied.
- Do not change Cloudflare project bindings, deploy the new branch, or migrate production as part of this code-only reconstruction.

The former preview URL `https://fe29420c.noor-alabad-preview.pages.dev` was verified for an earlier build only. Do not use it as proof of the current branch or as a distributed app endpoint.

## Runtime configuration

For an explicitly approved deployment:

| Name | Type | Value |
| --- | --- | --- |
| `SITE_DB` | D1 binding | Environment-specific D1 database |
| `FIREBASE_PROJECT_ID` | Environment variable | `noor-forever` |

The preview environment previously had these bindings configured. Production has not been approved or configured for membership Functions. `FIREBASE_PROJECT_ID` is configuration, not a private secret. Never place Firebase service-account credentials or payment-provider secrets in public assets or the APK.

## Security limits and verification still required

The custom Firebase token verifier validates the token signature and core Firebase claims. It does not currently perform an immediate Firebase account-disabled or token-revocation lookup. Treat this as a known limitation before accepting payments or exposing sensitive account data.

- Test a valid signed-in user receives the correct free entitlement.
- Test an active entitlement is returned only to the matching verified UID.
- Prove User A cannot read User B's entitlement or orders.
- Test expired, malformed, wrong-project, and revoked/disabled-account behavior.
- Confirm website and Android authenticate as the same Firebase UID.
- Confirm sign-out and account switching cannot retain another user's state.
- Confirm free app functions continue during auth/API/network failures.
- Run the current branch CI and deploy a fresh isolated preview before any authenticated runtime test.

## Payment boundary

These endpoints are read-only. There is no checkout, order creation, payment-provider verification, webhook, refund, cancellation, or entitlement-write endpoint. Do not enable paid checkout until seller/provider eligibility, approval for digital memberships, refund/dispute handling, consumer terms, taxes, and server-verifiable payment events are confirmed.
