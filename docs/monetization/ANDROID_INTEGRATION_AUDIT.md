# Noor PLUS — Android Integration Audit

Date: 2026-12-11  
Branch: `feature/noor-membership-foundation`  
Pull request: #44 (Draft; unmerged)

## Verified application structure

- Android module: `:app`, Kotlin and Jetpack Compose.
- Application ID: `com.aistudio.nooralabad.qmrkzt`.
- Firebase project: `noor-forever`; the Android client configuration matches the application ID.
- Firebase Authentication SDK and internet permission are present.
- Settings are rendered by `com.example.ui.screens.AppSettingsScreen`.
- The app's core Quran, adhkar, prayer times, qibla, and reading flows remain independent of the membership account UI.

## Implemented Android membership slice

`app/src/main/java/com/example/ui/screens/NoorPlusAccountSection.kt` now provides:

- Optional Firebase email/password registration and sign-in, plus sign-out.
- A read-only membership status display in Settings.
- Retrieval of the current Firebase ID token in memory and transmission only through an HTTPS Bearer header.
- An entitlement request to `GET https://noor-alabad.pages.dev/api/membership/entitlement`.
- Network I/O on `Dispatchers.IO`, bounded connect/read timeouts, and free-state fallback for HTTP, auth, network, or malformed-response failures.
- A response parser aligned with the API's `plan`, `status`, and `expiresAt` fields.

The client cannot create, edit, or elevate an entitlement. It does not persist or log Firebase tokens. Login is optional and no paid feature gates have been enabled. There is no local entitlement cache yet.

## Automated tests and build evidence

- Added `NoorEntitlementResponseParserTest.kt` with cases for free, active monthly, lifetime, unsupported/inactive plans, and malformed JSON.
- Android CI run #480 passed on parent commit `198dea3e08e47b2dc5c0ccaf09af65d1e0c7e6fa`: Firebase configuration validation, unit tests, debug APK build, temporary CI-only release-signing smoke build, signature verification, and artifact upload all succeeded.
- The parser tests were added in commit `11bb24df5d6e0e661386d8206876dca8c1c7f82d`. Android CI run #481 is validating that newer commit; its result must be checked before calling the latest source fully verified.
- The temporary CI signing key is deliberately ephemeral and is not the app's production upload key. CI output is not a production APK release.

## Account parity and Google sign-in blocker

The website account portal supports email/password and Google popup sign-in. Android currently supports email/password only.

Inspection of `app/google-services.json` found the correct Firebase project and Android package client, but no OAuth client entries. A Google Credential Manager flow cannot be safely completed without the correct Android OAuth configuration and Web Client ID. Do not invent or hardcode an OAuth ID. Configure the Android OAuth client for the exact application ID and signing certificate fingerprints in Firebase/Google Cloud, regenerate the Android Firebase configuration, and then add the native Google credential flow.

Same-project Firebase configuration is necessary but is not proof that the website and Android are using the same UID. Cross-client UID parity and authenticated API ownership must be tested before account integration is considered complete. Do not ask a user to paste an ID token into chat.

## Environment and release boundary

- The Android client deliberately targets the official production hostname, not a temporary preview hostname.
- Production Pages does not yet have the membership API configuration, and the production D1 database has not received migration `0002_memberships.sql`. Therefore authenticated membership reads from the distributed app are not production-ready and the UI safely falls back to the free state.
- The isolated preview project uses its own D1 database. The last verified immutable preview hostname was `https://fe29420c.noor-alabad-preview.pages.dev`; the old branch alias returned 404 and must not be relied upon.
- No payment provider integration, checkout, webhook, entitlement mutation, production Pages deployment, production D1 migration, APK release, or PR merge has been performed.

## Required next steps

1. Wait for Android CI #481 and review the latest test/build result.
2. Complete Android OAuth setup, then implement Google sign-in through Credential Manager without weakening email/password handling.
3. Test website/Android sign-in with one account and confirm the exact same Firebase UID without exposing tokens.
4. Test authenticated free and active entitlement responses, wrong-account isolation, sign-out/account switching, and API 401/503 behavior.
5. Decide and implement a UID-bound short-lived cache only after authenticated API behavior is verified; clear it on account change/sign-out.
6. Map PLUS entitlements only to features that are actually shipped in the app.
7. Keep the feature branch and Draft PR until reviewed and explicitly approved. Do not deploy or migrate production, publish an APK, or enable payments as part of this validation phase.

## Product invariants

- The Quran, core adhkar, prayer times, qibla, and existing core worship functionality remain free and usable without an account or network.
- Noor PLUS is optional and must not gate existing free functionality.
- No ads are introduced.
- Server state is authoritative; the mobile client never grants membership.
- No checkout or payment activation is included in this integration phase.
