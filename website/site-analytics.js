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
      const pageViewParams = {
        page_title: document.title,
        page_path: window.location.pathname,
        language: document.documentElement.lang || "en"
      };
      if (document.referrer) {
        try {
          pageViewParams.referrer_host = new URL(document.referrer).hostname;
        } catch (_) {}
      }
      logEvent(analytics, "page_view", pageViewParams);

      const params = new URLSearchParams(window.location.search);
      const shareMedium = params.get("utm_medium") || "";
      if (shareMedium === "organic_share") {
        const safeTag = value => /^[a-z0-9_-]{1,40}$/i.test(value || "") ? value : undefined;
        logEvent(analytics, "share_referral_landing", {
          source: safeTag(params.get("utm_source")),
          medium: "organic_share",
          campaign: safeTag(params.get("utm_campaign")),
          page_path: window.location.pathname,
          language: document.documentElement.lang || "en"
        });
      }

      document.addEventListener("click", event => {
        const cardCopy = event.target?.closest?.("[data-card-copy-text]");
        if (cardCopy) {
          logEvent(analytics, "copy_card_text", {
            item_id: document.body?.dataset.cardSlug || "cards",
            language: document.documentElement.lang || "en"
          });
          return;
        }

        const cardDownload = event.target?.closest?.("[data-card-download]");
        if (cardDownload) {
          logEvent(analytics, "card_image_download", {
            item_id: document.body?.dataset.cardSlug || "cards",
            language: document.documentElement.lang || "en"
          });
          return;
        }

        const control = event.target?.closest?.("[data-share-native], [data-share-whatsapp], [data-share-telegram], [data-share-copy]");
        if (!control) return;
        let method = "system";
        if (control.hasAttribute("data-share-whatsapp")) method = "whatsapp";
        else if (control.hasAttribute("data-share-telegram")) method = "telegram";
        else if (control.hasAttribute("data-share-copy")) method = "copy_link";
        logEvent(analytics, "share", {
          method,
          content_type: "site_page",
          item_id: window.location.pathname,
          language: document.documentElement.lang || "en"
        });
      });
    }
  } catch (error) {
    console.warn("Noor website analytics unavailable.", error);
  }
}
