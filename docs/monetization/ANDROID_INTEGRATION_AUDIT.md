# Noor PLUS — Android Integration Audit

Date: 2026-12-11
Branch: `feature/noor-membership-foundation`

## Verified application structure

- Android application module: `:app`.
- Kotlin with Jetpack Compose UI.
- Firebase BoM and Firebase Authentication SDK are already declared in `app/build.gradle.kts`.
- The app already has an internet permission and network-state permission in `app/src/main/AndroidManifest.xml`.
- User preferences are stored with Preferences DataStore in `com.example.data.local.PreferencesManager`.
- Settings are rendered by `com.example.ui.screens.AppSettingsScreen`, invoked from `com.example.MainActivity`.
- Existing app settings include font/theme, reminders, backup/restore, telemetry and app updates.
- The Android package ID is `com.aistudio.nooralabad.qmrkzt`.

## Important integration gap

The inspected Android `MainActivity`, `NoorViewModel`, and `TvLauncherActivity` contain no Firebase Authentication sign-in or auth-state integration. A repository search for `signInAnonymously` also returned no matching source. The Firebase Auth dependency being present does not prove that an authenticated Firebase user exists at runtime.

The website's membership API requires a valid Firebase ID token in the Authorization Bearer header. Therefore, an Android client cannot safely call that API until the app has an explicit account/authentication lifecycle and a supported way for users to link or sign in to the same account used by the Noor PLUS website. Do not silently create an anonymous account and later treat it as the user's paid account; that risks splitting entitlements across UIDs.

## Safe implementation sequence

1. Define a shared account contract for website and Android: Firebase project `noor-forever`, same Firebase UID per user, and explicit sign-in/link/sign-out behavior.
2. Add Android auth UI and lifecycle using the existing Firebase Auth SDK. Preserve existing app access without requiring login.
3. Add a small membership data layer that obtains the current user's ID token internally, calls only `GET /api/membership/entitlement` over HTTPS, and never logs or persists tokens.
4. Cache only the server-verified entitlement with a short bounded TTL and bind it to the Firebase UID. Clear it immediately on account change/sign-out. On network, auth, parsing, or server errors, fall back to the free state.
5. Expose membership status in Settings. The client must never create or elevate an entitlement; the server response is authoritative.
6. Add unit tests for response parsing, expiry, account isolation, cache expiry, and free fallback; then run Android CI.
7. Keep all changes on this feature branch and PR #44. Do not merge, publish an APK, change production Pages/D1, or enable payments as part of this work.

## Product invariants

- The Quran, core adhkar, prayer times, qibla, and existing core worship functionality remain free and usable without an account or network.
- Noor PLUS is optional and must not gate existing free functionality.
- No ads are introduced.
- Proposed PLUS features must be matched to actual shipped Android capabilities before any entitlement is granted. The API's current feature list is provisional.
- No checkout or payment activation is included in this integration phase.

## Current status

This is an inspection record, not a claim that Android membership integration has been implemented. The app-side Firebase account lifecycle is the prerequisite that must be designed before writing the API client.


## Implementation progress (2026-12-11)

The first Android account/status UI slice has now been added:

- `app/src/main/java/com/example/ui/screens/NoorPlusAccountSection.kt` adds optional Firebase email/password registration and sign-in, sign-out, and a server-read-only membership status display.
- `AppSettingsScreen.kt` exposes the section in Settings. No account is required to use the app.
- The client obtains the Firebase ID token internally and sends it only as an HTTPS Bearer header. It does not log or persist the token.
- Any HTTP, auth, network, or parsing failure resolves to the free UI state. No client action can create or upgrade an entitlement.
- The endpoint is currently pointed at the official production hostname. The production membership Functions and D1 migration have deliberately not been deployed, so the current app will remain in the free display state until a separately approved production rollout. This avoids binding a distributed APK to a temporary preview hostname.
- No membership cache or paid-feature gating has been added. This is intentional for the first integration slice; caching and feature gates require verified authenticated API behavior and a feature-by-feature audit.
- Google sign-in is available on the website but has not been added to Android in this slice; email/password is the shared Firebase account method currently implemented on both.
- No payment, checkout, entitlement mutation, production deployment, D1 production migration, APK release, or PR merge was performed.

## Validation boundary

The commits for this Android slice have been pushed to the PR branch. GitHub Actions and Android compilation results have not yet been returned for the latest commit; do not treat source upload or Cloudflare preview deployment as a successful Android build. Before release, run the Android CI workflow and test account creation/sign-in, sign-out, same-UID access from website and Android, API 401/503 handling, and free offline app behavior.
