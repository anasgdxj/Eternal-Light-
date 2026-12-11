# Noor PLUS — Android Integration Audit

**Working branch:** `feature/noor-plus-mainline-v2-2026-12-11`  
**Legacy draft:** PR #44 remains open and is not the integration branch for this work.

## Product boundary

Google is the only sign-in method in the Noor PLUS account section on Android. Sign-in is optional. The Qur'an, core reading, essential adhkar, prayer times, qibla, and all other core functions remain available without an account or paid membership.

The website account portal continues to support Google and email/password. Google sign-in on both clients is intended to resolve to the same Firebase UID; this has not yet been demonstrated in a real cross-client test.

## Android implementation

`NoorPlusAccountSection.kt` uses Android Credential Manager with `GetGoogleIdOption`, obtains a Google ID token, and exchanges it with Firebase Authentication through `GoogleAuthProvider`. Sign-out clears the Firebase session and asks Credential Manager to clear its credential state.

The client obtains a Firebase ID token from the current Firebase user and sends it only in the HTTPS Authorization header to `GET /api/membership/entitlement`. It does not store or log the token, accept client-supplied UID/plan/status, or grant an entitlement locally. An API or network failure is displayed as unavailable; it does not disable free app features.

The endpoint is supplied through `BuildConfig.NOOR_MEMBERSHIP_API_URL`. The default is the official production URL `https://noor-alabad.pages.dev/api/membership/entitlement`; a build-time override is possible for controlled testing. The Android client rejects non-HTTPS URLs and does not follow redirects for requests carrying the bearer token. Never ship a temporary Pages preview hostname in a public APK.

## OAuth configuration

- The user enabled Google as a Firebase Authentication provider.
- The repository Actions variable `GOOGLE_WEB_CLIENT_ID` was added for the Gradle build. It is a public OAuth client identifier, not a private client secret.
- Credential Manager uses the **Web application** OAuth client ID, not the Android OAuth client ID.
- The currently tracked `google-services.json` and signing-certificate fingerprints still require a fresh verification against the actual release signing certificate. A previously shared SHA-256 value is not sufficient evidence that it matches the production APK signer.
- Add both SHA-1 and SHA-256 fingerprints for the actual signing certificate in Firebase; add debug fingerprints separately only when testing debug builds. Do not expose a Web Client Secret or service-account credentials.

## Required verification before release

1. Run the latest Android unit tests and debug/release smoke builds on this rebased branch.
2. Install and test the latest Android APK on a physical Android device using the intended signing configuration.
3. Test Google sign-in, cancellation, no Google account, offline behavior, sign-out, and switching accounts.
4. Compare the Firebase UID for the same Google account on the website and Android through trusted diagnostics. Never expose ID tokens.
5. Test authenticated entitlement responses, account switching, expired sessions, API outage, and free-feature availability.
6. Confirm the OAuth SHA fingerprints and refreshed `google-services.json`.

No official APK has been released from this work. Production Functions/configuration and the production D1 membership migration remain untouched. There is no checkout, payment activation, entitlement-write API, or paid-feature gate.
