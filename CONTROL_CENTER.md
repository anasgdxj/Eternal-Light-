# Noor Forever Control Center

Standalone owner-only dashboard at `/admin/`, linked from the public website.

- Android anonymous installation identity + last-seen heartbeat.
- Device/app version metadata and feature usage events.
- Firebase Analytics and Crashlytics SDK integration.
- Firebase Authentication email/password for administrators.
- Firestore rules restrict installation/event reads to enabled admin UIDs.
- Website APK click analytics through Firebase Analytics.
- Setup guide: `docs/CONTROL_CENTER_SETUP.md`.

Live metrics are intentionally unavailable until the Firebase project is configured. The Web API config is public client configuration; never publish service-account keys or administrator credentials.
