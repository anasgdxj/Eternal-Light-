import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import { getAnalytics, logEvent, isSupported } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-analytics.js";
import { firebaseConfig, firebaseConfigured } from "./firebase-config.js";

if (firebaseConfigured) {
  try {
    if (await isSupported()) {
      const app = initializeApp(firebaseConfig, "noor-public-site");
      const analytics = getAnalytics(app);
      document.querySelectorAll('[data-download-link], a[href*="/downloads/app-release.apk"]').forEach(link => {
        link.addEventListener("click", () => {
          logEvent(analytics, "apk_download_click", {
            source: "noor_public_website",
            destination: "latest_apk"
          });
        });
      });
      logEvent(analytics, "page_view", { page_title: "Noor Forever Website" });
    }
  } catch (error) {
    console.warn("Noor website analytics unavailable.", error);
  }
}
