# Noor Plus — API Deployment Notes

## Added read-only endpoint

`GET /api/membership/entitlement`

Implementation:
- `functions/_lib/firebase-auth.js`
- `functions/api/membership/entitlement.js`
- `functions/api/membership/orders.js`

The endpoint verifies the Firebase ID token signature using Google's published Secure Token JWK set and validates the Firebase project audience, issuer, token expiry, issue time, and subject. The authenticated UID is taken from the verified token only.

The endpoint reads only the matching `membership_entitlements.user_uid` row from D1. It returns the free entitlement when no currently valid Plus entitlement exists. It does not accept a UID, plan, status, or price from the client.

## Read account purchase history

`GET /api/membership/orders` returns a paginated list of the authenticated user's own orders. It selects only display-safe fields (order ID, plan, provider label, amount, currency, status, created time, and paid time); it does not return provider checkout IDs or payment credentials. Pagination uses the `before` and `beforeId` cursor pair. Both must be supplied together.

The query is scoped to the UID from the verified Firebase token. A caller cannot request another account's history by changing a query parameter.

## Required Cloudflare Pages configuration

Configure these in the public Pages project's server-side settings:

| Name | Type | Value |
| --- | --- | --- |
| `SITE_DB` | D1 binding | The public site's D1 database |
| `FIREBASE_PROJECT_ID` | Environment variable | `noor-forever` |

`FIREBASE_PROJECT_ID` is configuration, not a private secret. Do not expose service-account credentials in the website or APK. The entitlement read endpoint does not need a Firebase service-account private key.

Do not configure provider API keys yet. No checkout or webhook handler exists in this phase.

## Cloudflare configuration inspection (2026-12-11)

The connected Cloudflare account was inspected read-only:
- Pages project `noor-alabad` uses `website/` as its static output and has Pages Functions enabled.
- Production `SITE_DB` remains bound to `noor-alabad-public-site`. Preview `SITE_DB` has been separated and now points to `noor-alabad-membership-preview` (EU jurisdiction).
- `FIREBASE_PROJECT_ID=noor-forever` is now configured as a non-secret variable in the Pages preview environment. Production remains unchanged and does not yet have this variable.
- The preview D1 database has both public-site migrations applied and was verified to contain all seven expected tables (`site_metrics`, `site_reviews`, and the five membership/referral tables). The production D1 database still contains only `site_metrics` and `site_reviews`; migration 0002 has not been applied there.
- The separate `noor-alabad-admin` Pages project remains separate.

The preview database and `FIREBASE_PROJECT_ID=noor-forever` are configured. Before deploying the API to production, add the same variable to the production Pages environment and redeploy. Add `noor-alabad.pages.dev` to Firebase Authentication's authorized domains for the public account page. For preview sign-in testing, also add the stable branch alias `feature-noor-membership-foun.noor-alabad-preview.pages.dev`. Do not add the per-deployment hash hostname because it changes on each deployment. Do not add service-account credentials.

## Preview deployment limitation

The current Pages project deployment history shows ad-hoc Direct Upload deployments, not Git-triggered deployments. A PR branch therefore does not automatically produce a preview URL for the current project. The isolated preview D1 binding is ready, but it must not be treated as proof that the new Pages code has been deployed.

Cloudflare's current Pages documentation explicitly states that a project created with Direct Upload cannot later be switched to Git integration. The existing `noor-alabad` project is a Direct Upload project, so do not attempt to convert it or alter its production deployment path. A safe Git-based preview requires a **separate Pages project** connected to `anasgdxj/Eternal-Light-`, with production deployments disabled (or an isolated preview-only project), `website/` as the output directory, repository root `/`, `SITE_DB` bound to `noor-alabad-membership-preview`, and `FIREBASE_PROJECT_ID=noor-forever` configured in preview. Connecting GitHub requires the Cloudflare Workers & Pages GitHub App to be installed for this repository and authorized by the account owner; the API cannot complete that interactive GitHub authorization. The existing production project and its `SITE_DB` binding must remain untouched. An alternative is to keep the current Direct Upload model and create a separate Direct Upload preview project, but it needs a complete prebuilt Pages bundle including the root `functions/` output and a secure deployment credential; neither is currently available through this session.

## Deployment sequence

1. Keep the changes on the feature branch until reviewed.
2. Confirm the Pages project builds Functions from the repository root and deploys static assets from `website/`.
3. Back up the production D1 database.
4. Back up the production D1 database and apply `migrations/noor-alabad-public-site/0002_memberships.sql` only after confirming the exact target database. The production database currently has only the existing site metrics/reviews tables.
5. Configure `FIREBASE_PROJECT_ID` in Pages environment settings and confirm the `SITE_DB` binding.
6. Deploy a preview and test:
   - no token -> 401;
   - malformed/expired/wrong-project token -> 401;
   - valid user with no entitlement -> free response;
   - valid user with active entitlement -> Plus response;
   - user A cannot read user B's entitlement or order history;
   - order history returns at most 25 rows and paginates without duplicates;
   - missing D1/config -> controlled 503, not a stack trace.
7. Promote only after the pull request checks pass and an explicit production release decision.

## Current limitations

- These membership endpoints are read-only. There is no checkout, order creation, payment verification, webhook, refund, cancellation, or entitlement-write endpoint.
- No production migration or deployment has been performed by this change.
- The Android app is not yet calling this endpoint.
- A valid Firebase ID token is checked cryptographically; immediate account-disable/revocation checks require an additional trusted revocation strategy and are not claimed by this endpoint.
- Plus feature names are provisional and must be reconciled with features actually shipped in the Android app before enabling entitlements.

## Isolated Git-connected preview project (2026-12-11)

A separate Cloudflare Pages project, `noor-alabad-preview`, is connected to this repository. It watches only `feature/noor-membership-foundation` for preview deployments. Automatic production-branch deployments are disabled. Its preview environment uses the isolated EU D1 database `noor-alabad-membership-preview` and `FIREBASE_PROJECT_ID=noor-forever`. Its current stable branch alias is `https://feature-noor-membership-foun.noor-alabad-preview.pages.dev`. Add the hostname (without `https://`) to Firebase Authentication > Settings > Authorized domains before testing Google sign-in in preview. The original Direct Upload project `noor-alabad` remains unchanged and continues to serve production. Do not promote this preview project or add a production custom domain; it exists only for branch validation.


## Live preview verification update (2026-12-11)

The separate Git-connected Pages preview project `noor-alabad-preview` is now deploying the feature branch. Current immutable deployment:
`https://fe29420c.noor-alabad-preview.pages.dev`

Observed live responses:
- `/`: HTTP 200.
- `/membership/`: HTTP 200.
- `/membership/account/`: HTTP 200.
- `/api/membership/entitlement` without a bearer token: HTTP 401, expected.
- `/api/membership/orders` without a bearer token: HTTP 401, expected.

The user manually confirmed that Google sign-in succeeded after adding the immutable deployment hostname to Firebase Authentication Authorized Domains. This confirms the interactive Firebase Google sign-in flow reached success in the user's browser. It does **not** by itself verify authenticated API calls, because no signed ID token was supplied to the external smoke-test client. Do not ask the user to paste an ID token or other credentials into chat.

The stable branch alias `feature-noor-alabad-membership-foun.noor-alabad-preview.pages.dev` returned HTTP 404 during the latest check. Use the immutable deployment URL for this test build and do not assume the branch alias is healthy. The immutable deployment hostname changes on each deployment; a stable custom preview hostname or verified alias is still needed for repeatable Firebase Authorized Domains configuration.

The previous section above describing the Git-connected preview as not yet established is historical and superseded by this update. The original production project `noor-alabad` and its production D1 database remain unchanged.
