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
