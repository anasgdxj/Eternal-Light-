# Payment provider decision — individual seller in Türkiye

The owner confirmed they are an individual in Türkiye and do not currently have a registered company.

## Stage A — Individual pilot
- Primary provider to apply to: iyzico Link (individual seller).
- iyzico's official help center says Link can be used without owning a company and may accept international payments in supported currencies. The product is created and managed in the merchant panel; this does not establish that this individual account has API checkout, recurring billing APIs, or webhooks.
- Proceed only after iyzico approves the account and confirms in writing that digital app memberships are permitted, the buyer countries and currencies are supported, payout is possible, and refunds/tax documents are clear.
- This is suitable only for a limited, manually reconciled one-time pilot. Confirm each payment in the provider panel before granting an entitlement. Never accept screenshots or a browser return URL as proof.
- Do not advertise active checkout until approved.

## Stage B — Automated production
- For embedded website checkout, recurring monthly/yearly billing, signed webhooks, automated refunds/revocations, and scale, obtain appropriate Turkish tax/business registration and advice from a Turkish accountant on activity classification, invoicing/e-Archive, consumer cancellation rules, VAT and cross-border digital services.
- Then apply to iyzico Virtual POS and PayTR Virtual POS for written approval of digital memberships and subscriptions.
- Keep payment provider code behind an adapter; entitlements remain provider-independent.

## International restrictions
- Route only to payment methods the provider explicitly supports for the buyer's country.
- Paddle is not a universal fallback: its current unsupported buyer-country list includes Syria, Iraq, Libya, Sudan and Yemen. Do not attempt to bypass those restrictions.
- For those markets, research compliant local acquiring or payment partners individually; never use VPNs, false addresses, proxy merchants, or country misrepresentation.

## Product/security rules
- No card fields on Noor Al-Abad servers; use hosted checkout only.
- Never activate PLUS from a client flag, receipt screenshot, or redirect query string.
- Keep Qur'an, essential adhkar, prayer times and qibla free.
- Do not apply D1 migration to production before backup and migration review.
