# Noor PLUS — Android Integration Audit

Date: 2026-12-11  
Branch: `feature/noor-membership-foundation`  
Pull request: #44 (Draft; unmerged)

## Product decision

Google is the only sign-in method for the Noor PLUS account area on Android. Email/password fields and Firebase email/password actions have been removed from this UI. Sign-in remains optional; the Quran, adhkar, prayer times, qibla, and other core functions remain available without an account.

The website account portal still supports Google and email/password. The shared Google provider authenticates through the same Firebase project, so a Google account used on both clients is expected to resolve to the same Firebase UID. This must still be confirmed in a real cross-client test.

## Android implementation

`app/src/main/java/com/example/ui/screens/NoorPlusAccountSection.kt` uses Android Credential Manager with `GetGoogleIdOption`, extracts the Google ID token, and exchanges it with Firebase Authentication using `GoogleAuthProvider`. It also clears Credential Manager state on sign-out.

The app reads the Firebase ID token only in memory and sends it to the read-only entitlement API over HTTPS. It never stores or logs the token. A valid free response is distinct from an unavailable/invalid API response. The client cannot create or elevate entitlements.

The OAuth Web Client ID is supplied as Gradle property or environment variable `GOOGLE_WEB_CLIENT_ID`. If it is not configured, the Google button remains disabled and the app explains that setup is incomplete; no client ID is guessed or hardcoded.

Dependencies use the version catalog entries for AndroidX Credential Manager and Google ID. The configured versions are Credential Manager 1.5.0 and Google ID 1.1.1.

## Required owner setup — Google OAuth

1. In Firebase Console, open project `noor-forever`.
2. Open Project settings → General → Your apps → Android app `com.aistudio.nooralabad.qmrkzt`.
3. Add SHA-1 and SHA-256 fingerprints for the actual Android signing certificate used by the installed/released app. Add debug fingerprints separately if testing a debug build.
4. In Authentication → Sign-in method/providers, enable Google and save.
5. In Google Cloud Console → APIs & Services → Credentials, confirm that the project has an OAuth 2.0 Client ID of application type **Web application**. This is the Web Client ID required by Credential Manager; do not use the Android OAuth client ID here.
6. Copy the Web Client ID and configure it as `GOOGLE_WEB_CLIENT_ID` for the Android build. It is a public OAuth client identifier, not a private client secret. Never add a Web Client Secret to the app.
7. Download the refreshed `google-services.json` after Firebase generates/updates OAuth client information and replace `app/google-services.json` in the private repository. Do not paste service-account credentials or private secrets into chat.

For local builds, put `GOOGLE_WEB_CLIENT_ID=<Web client ID>` in the user's local `~/.gradle/gradle.properties`. For GitHub Actions, add a repository Actions variable named `GOOGLE_WEB_CLIENT_ID` with the same value, then expose it to the Gradle build environment. A GitHub Actions variable is appropriate because this is a public client ID, not a secret.

## Validation still required

- Latest Android CI must pass after the Credential Manager implementation.
- Test Google sign-in on a physical Android device using the production signing certificate configuration.
- Sign in to the website and Android with the same Google account and compare Firebase UID values through trusted diagnostics; never expose ID tokens.
- Verify the authenticated entitlement API returns only the signed-in UID's record.
- Test cancellation, no Google accounts, revoked access, offline mode, sign-out, and switching Google accounts.
- Keep free core app features independent of account/network state.

## Release and production boundary

The Android client targets the official production hostname. Production membership Functions/configuration and D1 membership migration are not deployed. No checkout, payment activation, entitlement write, production deployment/migration, APK release, or PR merge has occurred. The CI-only signing key is temporary and is not the production upload key.
