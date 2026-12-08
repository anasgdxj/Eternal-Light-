# Noor Forever Control Center — Firebase setup

This repository now contains the dashboard, Android telemetry integration, website entry point, and restrictive Firestore rules. Live metrics remain disabled until the owner connects a Firebase project.

## 1. Create or select the Firebase project

1. Open https://console.firebase.google.com/ and create a project named `noor-forever` (or select the existing project dedicated to Noor Forever).
2. Add an Android app with package ID `com.aistudio.nooralabad.qmrkzt`.
3. Download `google-services.json` and place it at `app/google-services.json`.
4. Add a Web app in the same Firebase project.
5. Copy its Web configuration into `website/firebase-config.js`. The Firebase Web config is public; never put service-account keys or private credentials there.

## 2. Enable Firebase services

- Authentication → Sign-in method: enable **Anonymous** for Android installations.
- Authentication → Sign-in method: enable **Email/Password** for administrators.
- Firestore Database: create a production database.
- Analytics: enable Google Analytics for the project.
- Crashlytics: enable Crashlytics in the Firebase console.

Deploy the rules from the repository root:

```bash
npm install --global firebase-tools
firebase login
firebase use --add
firebase deploy --only firestore:rules
```

## 3. Create the first administrator

1. In Firebase Authentication, add an administrator account using Email/Password.
2. Copy that account's UID.
3. In Firestore, create a document in collection `admins` whose document ID is exactly that UID.
4. Add fields: `enabled` (boolean) = `true`, and `role` (string) = `owner`.
5. Sign in at `https://noor-alabad.pages.dev/admin/`.

The dashboard denies access unless the signed-in UID has an enabled `admins/{uid}` document. Admin documents cannot be created or modified by the web client.

## 4. Publish

- Commit `app/google-services.json` only if repository policy allows public Firebase client configuration; otherwise inject it as a protected CI secret and materialize it during the Android workflow.
- Commit the completed `website/firebase-config.js` (Web config is not a secret) so the static Cloudflare Pages deployment can initialize Firebase.
- Merge the feature branch into `main`. The existing Cloudflare Pages workflow deploys changes under `website/`.

## 5. What the dashboard reports

- First installation / first app launch: one anonymous Firebase Auth UID per app installation.
- Last activity: updated when the app opens.
- App version, Android SDK, manufacturer, and device model.
- Active installations in the last 7 and 30 days.
- Feature usage events (home, Quran, prayer/Qibla, adhkar, library, journal, settings).
- Crashlytics opens in the Firebase console for stack traces and ANR/crash investigation.

Uninstall cannot be confirmed immediately from a sideloaded APK. A missing heartbeat is reported as inactive, never as a confirmed uninstall. Google Analytics may report app removals for supported distribution channels, but this is not a per-person deletion signal.

## Privacy

The app sends a random anonymous installation identifier, coarse device/app version metadata, timestamps, and feature names. Analytics and Crashlytics are disabled by default. They are enabled only after the user explicitly turns on the optional diagnostics switch in app settings, and can be disabled there at any time. When enabled, the app sends a random anonymous installation identifier, coarse device/app version metadata, timestamps, feature names, and crash diagnostics. It does not send names, emails, phone numbers, precise location, contacts, Quran text, searches, or personal journal content. Keep this processing accurately described in the public privacy policy.
