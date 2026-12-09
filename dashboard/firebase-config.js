// Firebase Web configuration is public client configuration, not an admin secret.
// Never place service-account JSON, private keys, or admin credentials in this file.
export const firebaseConfig = {
  apiKey: "AIzaSyC_2IIcMFndYyKhYUWi9ZAuGECR-L5bDxA",
  authDomain: "noor-forever.firebaseapp.com",
  projectId: "noor-forever",
  storageBucket: "noor-forever.firebasestorage.app",
  messagingSenderId: "1053986270945",
  appId: "1:1053986270945:web:22ba64f1abad703ff711a0",
  measurementId: "G-9CCE05L6D6"
};

export const firebaseConfigured = Object.values(firebaseConfig).every(
  value => typeof value === "string" && value.length > 0 && !value.startsWith("REPLACE_")
);
