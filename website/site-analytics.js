import { firebaseConfig, firebaseConfigured } from "./firebase-config.js";

const CONSENT_KEY = "noor-site-analytics-consent";
const APP_NAME = "noor-public-site";
let analytics = null;
let analyticsSdk = null;
let initializing = false;

function hasConsent() {
  try {
    return window.localStorage.getItem(CONSENT_KEY) === "granted";
  } catch (_) {
    return false;
  }
}

async function enableAnalytics() {
  if (!firebaseConfigured || !hasConsent() || initializing) return;

  // A visitor may change their choice from denied back to granted without
  // reloading the page. Re-apply consent to the already initialized SDK.
  if (analytics && analyticsSdk) {
    try {
      analyticsSdk.setConsent({ analytics_storage: "granted" });
    } catch (error) {
      console.warn("Noor website analytics consent update failed.", error);
    }
    return;
  }

  initializing = true;

  try {
    const [appSdk, analyticsModule] = await Promise.all([
      import("https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js"),
      import("https://www.gstatic.com/firebasejs/11.10.0/firebase-analytics.js")
    ]);

    if (!hasConsent()) return;
    if (!(await analyticsModule.isSupported())) return;

    const app = appSdk.initializeApp(firebaseConfig, APP_NAME);
    analytics = analyticsModule.getAnalytics(app);
    analyticsSdk = analyticsModule;
    analyticsModule.setConsent({ analytics_storage: "granted" });

    document.querySelectorAll('[data-download-link], a[href*="/downloads/app-release.apk"]').forEach(link => {
      link.addEventListener("click", () => {
        if (!hasConsent() || !analytics || !analyticsSdk) return;
        analyticsSdk.logEvent(analytics, "apk_download_click", {
          source: "noor_public_website",
          destination: "latest_apk"
        });
      });
    });

    analyticsModule.logEvent(analytics, "page_view", {
      page_title: "Noor Forever Website"
    });
  } catch (error) {
    console.warn("Noor website analytics unavailable.", error);
  } finally {
    initializing = false;
  }
}

function disableAnalytics() {
  if (analytics && analyticsSdk) {
    try {
      analyticsSdk.setConsent({ analytics_storage: "denied" });
    } catch (error) {
      console.warn("Noor website analytics consent update failed.", error);
    }
  }
}

document.addEventListener("noor-analytics-consent-change", event => {
  if (event.detail?.allowed === true) enableAnalytics();
  else disableAnalytics();
});

if (hasConsent()) enableAnalytics();
