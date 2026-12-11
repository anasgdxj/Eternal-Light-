# Noor PLUS — API Deployment Notes

## Read-only membership endpoints

### Current entitlement

`GET /api/membership/entitlement`

- Requires a Firebase ID token in `Authorization: Bearer <token>`.
- The server verifies the token signature, Firebase project audience/issuer, subject, and time claims.
- The authenticated UID is derived from the verified token only.
- The handler reads only the matching `membership_entitlements.user_uid` row from D1.
- The client cannot submit a UID, plan, status, price, expiry, or entitlement state.

The free response contains `plan: "free"`, `status: "inactive"`, an empty `features` array, and null `startsAt`/`expiresAt`. A valid active response contains `plan`, `status`, `features`, `startsAt`, and `expiresAt`. The Android parser consumes `plan`, `status`, and `expiresAt`; the server remains responsible for start/expiry validation.

### Account order history

`GET /api/membership/orders` returns a paginated list of the authenticated user's own orders. It selects display-safe fields only and does not return provider checkout IDs or payment credentials. Pagination uses the `before` and `beforeId` cursor pair, which must be supplied together. The query is scoped to the verified token UID.

## Cloudflare environment and database separation

- Production Pages project: `noor-alabad` (Direct Upload; unchanged).
- Preview Pages project: `noor-alabad-preview`, connected only to `feature/noor-membership-foundation`.
- Preview D1: `noor-alabad-membership-preview` (EU jurisdiction), isolated from production.
- Production D1: `noor-alabad-public-site`; membership migration `0002_memberships.sql` has not been applied.
- Preview has `SITE_DB` bound to the preview D1 and `FIREBASE_PROJECT_ID=noor-forever` configured.
- Production membership Functions/configuration are not approved or deployed. No production D1 migration has been run.
- The separate `noor-alabad-admin` Pages project remains separate.

The last live-verified immutable preview deployment was:

`https://fe29420c.noor-alabad-preview.pages.dev`

At that deployment, `/`, `/membership/`, and `/membership/account/` returned HTTP 200. Both private APIs returned HTTP 401 without a bearer token, as expected. The user confirmed Google sign-in in the browser after authorizing that immutable preview hostname. This did not verify an authenticated API call or a valid-token entitlement response. The former branch alias returned 404; use only a newly verified immutable URL for any future preview test. Do not assume the earlier URL represents later commits.

## Android client status

The Android app now has optional Firebase email/password sign-in and calls the read-only entitlement endpoint using an internally acquired Firebase ID token over HTTPS. It does not store or log the token and it falls back to the free state on API failures. It does not yet include Google sign-in, entitlement caching, or PLUS feature gates.

The Android client targets the official production hostname intentionally. Because production membership Functions/configuration and D1 migration are not deployed, this is not yet a live membership integration. Do not place a preview hostname in a distributed APK.

## Required production configuration

Before a separately approved production rollout:

| Name | Type | Value |
| --- | --- | --- |
| `SITE_DB` | D1 binding | `noor-alabad-public-site` |
| `FIREBASE_PROJECT_ID` | Environment variable | `noor-forever` |

`FIREBASE_PROJECT_ID` is configuration, not a private secret. Do not put Firebase service-account credentials in public website assets or APKs. Do not configure provider API keys during this read-only phase.

## Verification still required

- Valid signed-in user receives the expected free entitlement.
- Active-Plus test entitlement is returned only for the matching verified UID.
- User A cannot read User B's entitlement or orders.
- Expired, malformed, wrong-project, and revoked/disabled account behavior is understood and tested. Immediate Firebase account-disable/revocation checks are not currently claimed by the custom token verifier.
- Android and website authenticate as the exact same Firebase UID for each supported sign-in method.
- Android sign-out/account switching cannot retain another user's entitlement.
- The client stays usable for free core functions during network/auth/API failures.
- Production D1 backup, migration review, configuration, deployment, and live smoke tests occur only after explicit release approval.

## Payment boundary

These endpoints are read-only. There is no checkout, order creation, provider payment verification, webhook, refund, cancellation, or entitlement-write endpoint. Do not enable paid checkout until the seller/provider eligibility, digital membership approval, refund and dispute handling, consumer terms, and server-verifiable payment events are all confirmed.
