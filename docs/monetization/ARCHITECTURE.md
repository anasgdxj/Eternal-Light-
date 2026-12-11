# Noor Al-Abad — Direct Sales & Membership Architecture

## Product decisions

- Distribution is direct from the official website; do not depend on Google Play or Apple App Store.
- No advertising SDKs, ad placements, pop-ups, or ad-funded features.
- Keep the Qur'an, core adhkar, prayer times, qibla, and core reading/listening experience free.
- Offer optional Noor Plus benefits. Never block core worship content behind payment.
- The public site and its Cloudflare Pages Functions own checkout initiation and payment webhooks.
- Android is a client of the entitlement API. It must never decide paid status from local preferences or trust a client-supplied receipt.
- The admin dashboard remains a separate Cloudflare Pages project and is not copied into the public website.

## Proposed plans (draft, not for charging yet)

| Code | Type | Indicative price | Billing |
| --- | --- | ---: | --- |
| plus_monthly | Noor Plus | USD 1.49 | Monthly |
| plus_yearly | Noor Plus | USD 9.99 | Yearly |
| plus_lifetime | Noor Plus | USD 19.99 | One-time |

Prices are planning values only. Final currency, tax display, availability, refunds, and prices must be confirmed against the selected payment provider and the seller's registered country before publication or charging.

## Initial Plus benefits

- Expanded recitation library where distribution rights permit.
- Offline recitation downloads where licensing permits.
- Additional themes, fonts, and reading customization.
- Reading streaks and advanced personal progress insights.
- Secure progress synchronization across devices.
- Gift memberships and referral rewards after anti-abuse controls are in place.

Core Qur'an text, essential adhkar, prayer times, and qibla remain free.

## System boundaries

1. Website (website/): product explanation, pricing, sign-in, account and purchase history.
2. Cloudflare Pages Functions (functions/api/): server-side checkout creation, webhook verification, entitlement reads, and referral qualification.
3. D1 (SITE_DB): orders, current entitlements, webhook idempotency records, and referral records.
4. Firebase Authentication: account identity. The browser sends an ID token; the server verifies it before creating a checkout or returning private account data.
5. Payment provider: selected only after seller-country eligibility, recurring billing, one-time payments, refunds, webhook signing, and payout support are verified.
6. Android: signs in to the same account and reads entitlements from the server. No payment secrets or provider private keys are embedded in the APK.

## Security invariants

- Never trust a client-side isPremium flag or a locally stored purchase result.
- Never accept a payment success redirect as proof of payment.
- Verify webhook signatures against the raw request body and a server-only secret.
- Persist provider event IDs and process webhooks idempotently.
- Grant or revoke entitlements only from verified provider events or an audited admin action.
- Never expose secret keys in website/, Android resources, public environment variables, GitHub artifacts, or logs.
- Use server-side rate limits and abuse checks on checkout and referral endpoints.
- Keep payment data out of app analytics; store only provider references and the minimum order metadata required.
- Add a documented refund/cancellation path and account deletion behavior before public launch.

## Implementation phases

### Phase 1 — Foundation
- Add the D1 schema for entitlements, orders, webhook idempotency, and referrals.
- Keep the schema migration separate from the existing reviews/download metrics migration.
- Add automated migration and API tests.

### Phase 2 — Provider selection and checkout
- Confirm the seller's registered country and legal/business status.
- Verify the provider supports that seller, customer countries, recurring and one-time billing, payouts, refunds, and signed webhooks.
- Implement a provider adapter on Cloudflare Functions; keep provider-specific code isolated.
- Do not enable live charges until sandbox tests pass.

### Phase 3 — Website account and purchase flow
- Add a separate membership page and authenticated account page.
- Create checkout sessions server-side only.
- Show pending/paid/refunded states from the server, not from query parameters.

### Phase 4 — Android entitlements
- Add sign-in and server entitlement refresh.
- Cache only the last verified entitlement with a bounded offline grace policy.
- Do not remove access to free core features if account or network services are unavailable.

### Phase 5 — Referrals and release
- Qualify a referral only after a legitimate new account and a server-verified qualifying event.
- Add anti-self-referral and duplicate-install protections.
- Test renewal, cancellation, failed renewal, refund, chargeback, expired, lifetime, and account-switch scenarios.
- Publish only after security, legal, provider, and end-to-end checks pass.

## Deployment notes

- The current public site deploys from website/ to the Cloudflare Pages project noor-alabad.
- Cloudflare Pages Functions are in the repository-root functions/ directory.
- D1 is bound to the public Pages project as SITE_DB.
- Apply migration 0002_memberships.sql to the production D1 database only after review and backup.
- This foundation does not initiate payments and does not grant Plus access.
