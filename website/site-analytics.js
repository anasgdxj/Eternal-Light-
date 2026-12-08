import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import { getAuth, signInAnonymously } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import { getFirestore, collection, addDoc, serverTimestamp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js";
import { getAnalytics, logEvent, isSupported } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-analytics.js";
import { firebaseConfig, firebaseConfigured } from "./firebase-config.js";

if (firebaseConfigured) {
  try {
    const app = initializeApp(firebaseConfig, "noor-public-site");
    const auth = getAuth(app);
    const db = getFirestore(app);
    let analytics = null;

    if (await isSupported()) {
      analytics = getAnalytics(app);
      logEvent(analytics, "page_view", { page_title: "Noor Forever Website" });
    }

    let anonymousSignIn = null;
    document.querySelectorAll('[data-download-link], a[href*="/downloads/app-release.apk"]').forEach(link => {
      link.addEventListener("click", async event => {
        event.preventDefault();
        const destination = link.href;

        try {
          if (!anonymousSignIn) {
            anonymousSignIn = signInAnonymously(auth).catch(error => {
              anonymousSignIn = null;
              throw error;
            });
          }
          const credential = await anonymousSignIn;
          await addDoc(collection(db, "download_events"), {
            actorUid: credential.user.uid,
            source: "website",
            createdAt: serverTimestamp()
          });
          if (analytics) {
            logEvent(analytics, "apk_download_click", {
              source: "noor_public_website",
              destination: "latest_apk"
            });
          }
        } catch (error) {
          console.warn("Noor download click could not be recorded.", error);
        } finally {
          window.location.assign(destination);
        }
      });
    });
  } catch (error) {
    console.warn("Noor website analytics unavailable.", error);
  }
}
