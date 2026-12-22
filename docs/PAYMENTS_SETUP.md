# Sakeenah Plus — payment channels setup

Every channel is **off until its secrets exist**. `GET /api/plans` (`paymentMethods`) reports honestly which channels are live, and the app only shows live ones.

| Channel | Where it is used | Needed to switch on |
|---|---|---|
| Google Play Billing (`play_billing`) | Builds installed from Google Play | Play Console products + `PLAY_BILLING_ENABLED=true`, `GOOGLE_PLAY_PACKAGE_NAME`, `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` (secret, role: view financial data / manage orders). Optional `PLAY_PRODUCT_MAP_JSON`. |
| Hosted card checkout (`hosted_card`, Stripe) | Sideloaded APK, website, other stores | `PAYMENT_GATEWAY_ENABLED=true`, `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET`; webhook URL `/api/payments/webhook` with events `checkout.session.completed` and `invoice.paid`. |
| Manual transfer (`manual_transfer`) | Sideloaded APK, website | `MANUAL_PAYMENT_OPTIONS_JSON` = `[{"id","labelAr","labelEn","instructionsAr","instructionsEn"}]`. Requests appear in `GET /api/admin/payments`; approve with `POST` `{requestId, decision}` after the money arrives. |
| Activation codes (`redeem_code`) | Everywhere | Apply migration `0006_payment_channels.sql`; create codes with `POST /api/admin/redeem-codes`. Disable with `REDEEM_CODES_ENABLED=false`. |

Default Play product ids: `sakeenah_plus_monthly` (subscription, base plan `monthly`), `sakeenah_plus_yearly` (subscription, base plan `yearly`), `sakeenah_plus_lifetime` (one-time product).

Security rules implemented: server-side price/amount check, signed webhooks with replay window and idempotent event ids, card data rejected, Play purchase tokens bound to one account, codes stored as SHA-256 hashes with attempt limiting, lifetime memberships never downgraded, time stacked on active memberships.

Apply the migration before deploying: `wrangler d1 execute <DB> --file=migrations/noor-alabad-public-site/0006_payment_channels.sql`.

Run tests: `node --test scripts/test_membership_api.mjs scripts/test_payment_channels.mjs`.
