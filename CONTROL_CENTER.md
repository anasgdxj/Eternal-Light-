# نُور الأَبَد — نُور الأَبَد | Private Admin Dashboard

The owner-only dashboard is a separate Cloudflare Pages application in the top-level `dashboard/` directory. It is not linked from, embedded in, or served by the public website.

- Separate Pages project: `noor-alabad-admin`.
- Dashboard source/root: `/dashboard`.
- Public website: `noor-alabad.pages.dev` (website output only).
- Legacy `/admin/` path on the public website is blocked and removed from navigation.
- Firebase Authentication email/password with enabled administrator UIDs.
- Firestore rules restrict installation/event reads to enabled admin UIDs.
- Android installation heartbeat, app/device metadata, feature usage events.
- Firebase Analytics and Crashlytics integrations.
- Setup guide: `docs/CONTROL_CENTER_SETUP.md`.

Live metrics depend on the Firebase project configuration and incoming telemetry. Firebase Web configuration is public client configuration; never publish service-account keys or administrator credentials.
