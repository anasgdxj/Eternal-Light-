import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");
const page = read("../plus/index.html");
const css = read("../plus/plus.css");
const webAuth = read("../plus/plus.js");
const androidScreen = read("../../app/src/main/java/com/example/ui/screens/AnasqorPlusScreen.kt");
const androidAuth = read("../../app/src/main/java/com/example/membership/AnasqorAccountAuthClient.kt");
const androidRepository = read("../../app/src/main/java/com/example/membership/MembershipRepository.kt");
const androidViewModel = read("../../app/src/main/java/com/example/ui/viewmodel/NoorViewModel.kt");
const androidGradle = read("../../app/build.gradle.kts");
const googleServices = JSON.parse(read("../../app/google-services.json"));

test("Noor Plus uses the same lightweight HTML, CSS and JavaScript-module architecture as the admin dashboard", () => {
  assert.match(page, /href="\.\/plus\.css"/);
  assert.match(page, /<script type="module" src="\.\/plus\.js"><\/script>/);
  assert.doesNotMatch(page, /<style[\s>]/i);
  assert.match(page, /id="membership-plans"/);
  assert.match(page, /id="benefits"/);
  assert.match(page, /id="account-panel"/);
  assert.match(page, /data-reveal/);
  assert.match(page, /<details>/);
});

test("the public Plus page offers Google sign-in only and contains no password or email credential form", () => {
  assert.match(page, /id="google-signin-btn"/);
  assert.match(page, /Continue with Google|المتابعة باستخدام Google/);
  assert.doesNotMatch(page, /type=["']password["']/i);
  assert.doesNotMatch(page, /type=["']email["']/i);
  assert.doesNotMatch(page, /data-auth-tab|plus-auth-form|auth-email|auth-password/);
  assert.match(webAuth, /GoogleAuthProvider/);
  assert.match(webAuth, /signInWithPopup\(auth, googleProvider\)/);
  assert.match(webAuth, /signInWithRedirect\(auth, googleProvider\)/);
  assert.match(webAuth, /getRedirectResult\(auth\)/);
  for (const legacy of [
    "signInWithEmailAndPassword",
    "createUserWithEmailAndPassword",
    "sendPasswordResetEmail",
    "updateProfile"
  ]) {
    assert.doesNotMatch(webAuth, new RegExp(legacy));
  }
});

test("Google sign-in retains live plans, server-verified membership, checkout and cloud sync endpoints", () => {
  for (const endpoint of [
    "/api/plans",
    "/api/payments/checkout",
    "/api/membership/me",
    "/api/membership/sync"
  ]) {
    assert.ok(webAuth.includes(endpoint), `Missing membership integration: ${endpoint}`);
  }
  for (const id of [
    "plans-grid", "payment-readiness-text", "membership-plan-label",
    "membership-status-pill", "entitlements-chips", "refresh-me-btn",
    "cloud-sync-box", "refresh-sync-btn", "signout-btn"
  ]) {
    assert.match(page, new RegExp(`id=["']${id}["']`), `Missing preserved Plus UI hook: ${id}`);
  }
  assert.match(webAuth, /getIdToken\(\)/);
  assert.match(webAuth, /onAuthStateChanged\(auth/);
});

test("Android uses Credential Manager and the same Firebase Google identity instead of email/password sign-in", () => {
  assert.match(androidScreen, /CredentialManager\.create/);
  assert.match(androidScreen, /GetGoogleIdOption\.Builder/);
  assert.match(androidScreen, /GoogleIdTokenCredential\.createFrom/);
  assert.match(androidScreen, /default_web_client_id/);
  assert.match(androidAuth, /GoogleAuthProvider\.getCredential\(idToken, null\)/);
  assert.match(androidAuth, /signInWithCredential\(credential\)/);
  assert.match(androidRepository, /signInWithGoogleIdToken/);
  assert.match(androidViewModel, /signInMemberWithGoogle/);
  for (const legacy of [
    "signInWithEmailAndPassword",
    "createUserWithEmailAndPassword",
    "sendPasswordResetEmail"
  ]) {
    assert.doesNotMatch(androidAuth, new RegExp(legacy));
    assert.doesNotMatch(androidScreen, new RegExp(legacy));
  }
  assert.match(androidGradle, /implementation\(libs\.androidx\.credentials\)/);
  assert.match(androidGradle, /implementation\(libs\.androidx\.credentials\.play\.services\)/);
  assert.match(androidGradle, /implementation\(libs\.googleid\)/);
  const clients = (googleServices.client || []).flatMap(client => client.oauth_client || []);
  assert.ok(clients.some(client => client.client_type === 3), "Android Firebase config must include the Web OAuth client ID");
});

test("the Plus page follows the premium navy, ivory and antique-gold design system with mobile and motion safeguards", () => {
  assert.match(css, /--bg:#08142B/i);
  assert.match(css, /--bg:#F3EEE3/i);
  assert.match(css, /--gold:#D8B879/i);
  assert.doesNotMatch(css, /--green|emerald|#10b981/i);
  assert.match(css, /@media\(max-width:760px\)/);
  assert.match(css, /@media\(prefers-reduced-motion:reduce\)/);
  assert.match(css, /\.plan-card:hover/);
  assert.match(css, /\.benefit-details details\[open\]/);
});

test("dynamic membership feature objects are rendered in the selected language, not as JavaScript object strings", () => {
  assert.match(webAuth, /typeof item === "string"/);
  assert.match(webAuth, /item\?\.titleEn/);
  assert.match(webAuth, /item\?\.titleAr/);
  assert.match(webAuth, /li\.textContent = String\(featureLabel\)/);
  assert.doesNotMatch(webAuth, /li\.textContent = String\(item\)/);
});
 
test("Noor Plus defaults to Arabic and respects an explicit supported language override", () => {
  assert.match(webAuth, /const requested = new URLSearchParams\(window\.location\.search\)\.get\("lang"\)/);
  assert.match(webAuth, /if \(requested && SUPPORTED_LANGS\[requested\]\) return requested/);
  assert.match(webAuth, /if \(saved && SUPPORTED_LANGS\[saved\]\) return saved/);
  assert.match(webAuth, /return "ar";/);
  assert.match(webAuth, /accountSub: "استخدم حساب Google نفسه/);
  assert.match(webAuth, /accountSub: "Use the same Google account/);
});

test("unauthorized Google sign-in errors identify the exact website hostname and Firebase settings path", () => {
  assert.ok(webAuth.includes('code === "auth/unauthorized-domain"'));
  assert.ok(webAuth.includes("window.location.hostname"));
  assert.ok(webAuth.includes("Authentication → Settings → Authorized domains"));
  assert.ok(webAuth.includes("Authentication ← Settings ← Authorized domains"));
});
