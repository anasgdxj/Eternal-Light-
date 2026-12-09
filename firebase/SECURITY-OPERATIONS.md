# Firebase deployment and security operations

Project: `noor-forever`

## Deploy

The GitHub Actions workflow `.github/workflows/firebase-rules-deploy.yml` deploys only Firestore Security Rules, then configures retention for anonymous usage telemetry.

Add the repository secret `FIREBASE_SERVICE_ACCOUNT_NOOR_FOREVER` containing a service-account JSON key. Grant that service account only the permissions required for these tasks:

- Firebase Security Rules deployment (Firebase Rules Admin).
- `datastore.indexes.update` for Firestore TTL configuration.
- `resourcemanager.projects.get` and `serviceusage.services.use` if required by the deployment tools.

Do not grant project Owner or Editor merely to make the workflow pass.

## Data retention

The deploy workflow configures these Firestore TTL policies:

| Collection group | TTL field | Retention |
|---|---|---:|
| `usage_events` | `createdAt` | 90 days |
| `usage_rate_limits` | `lastEventAt` | 90 days after last activity |

TTL deletion is asynchronous. Expired records may remain visible for a period while Firestore processes deletion; Google documents that deletion typically happens within 24 hours after expiration. This retention window preserves the dashboard's 30-day usage views while limiting long-term telemetry retention.

The app's journal entries and other personal data are not stored in these telemetry collections.

## App Check (manual Firebase Console step)

App Check is not yet initialized/enforced by this source tree. Before enforcement:

1. Register the Android app using Play Integrity and verify the production signing certificate fingerprints.
2. Register the web app using reCAPTCHA Enterprise.
3. Monitor valid requests first, then enable Firestore enforcement.
4. Keep a documented break-glass procedure before enforcing App Check.

Do not enable enforcement until both the currently published Android build and website build have valid App Check integration. Otherwise valid users may lose Firestore access.

## Repository protection and religious source review

The repository includes `.github/CODEOWNERS` to request owner review for the canonical Qur'an assets, curated Islamic content, Firestore rules, administration code, and release workflows. To make this enforceable, protect `main` in GitHub Settings → Rules → Rulesets (or Branch protection rules):

- Require pull requests before merging.
- Require at least one approval and require Code Owner review.
- Require successful Android CI, Website Pages, and Firestore Security Rules checks.
- Dismiss stale approvals after new commits; restrict force pushes and branch deletion.
- Do not grant broad write access to release automation or collaborators who do not need it.

CODEOWNERS by itself requests reviews; it does not block a merge until the branch rule above is enabled.

## Admin account hardening

- Enable two-factor authentication for the Cloudflare account owner.
- After the owner has enrolled 2FA, enable the account's "Enforce two-factor authentication" policy.
- Enable MFA for the Firebase administration account and protect recovery factors.
- Keep admin grants in `admins/{uid}` server-managed; never grant admin by writing from a browser or Android client.

## API key restrictions

Firebase client configuration in `app/google-services.json` and `website/firebase-config.js` is public configuration, not a service-account secret. Restrict the Android API key by package name and production signing certificate SHA fingerprints. Restrict the web key by HTTP referrers, including `https://noor-alabad.pages.dev/*`. API-key restrictions do not replace Firestore Security Rules or App Check.
