// Firebase Web configuration is public client configuration, not an admin secret.
// Replace every REPLACE_* value with the Web app config from Firebase Console.
// Never place service-account JSON, private keys, or admin credentials in this file.
export const firebaseConfig = {
  apiKey: "REPLACE_WITH_FIREBASE_WEB_API_KEY",
  authDomain: "REPLACE_WITH_PROJECT_ID.firebaseapp.com",
  projectId: "REPLACE_WITH_PROJECT_ID",
  storageBucket: "REPLACE_WITH_PROJECT_ID.firebasestorage.app",
  messagingSenderId: "REPLACE_WITH_MESSAGING_SENDER_ID",
  appId: "REPLACE_WITH_WEB_APP_ID",
  measurementId: "REPLACE_WITH_G_MEASUREMENT_ID"
};

export const firebaseConfigured = Object.values(firebaseConfig).every(
  value => typeof value === "string" && value.length > 0 && !value.startsWith("REPLACE_")
);
