import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithRedirect,
  getRedirectResult,
  signOut
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import { firebaseConfig } from "../firebase-config.js";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const provider = new GoogleAuthProvider();
provider.setCustomParameters({ prompt: "select_account" });

const signInButton = document.getElementById("google-signin-button");
const signOutButton = document.getElementById("google-signout-button");
const statusNode = document.getElementById("account-status");
const sessionPanel = document.getElementById("account-session");
const emailNode = document.getElementById("account-email");
const continueLink = document.getElementById("continue-link");

function safeNextPath(value) {
  if (!value) return "/pricing/";
  try {
    const target = new URL(value, window.location.origin);
    if (target.origin !== window.location.origin) return "/pricing/";
    if (!target.pathname.startsWith("/pricing/")) return "/pricing/";
    return target.pathname + target.search + target.hash;
  } catch {
    return "/pricing/";
  }
}

const params = new URLSearchParams(window.location.search);
const nextPath = safeNextPath(params.get("next"));
continueLink.href = nextPath;

function friendlyAuthError(error) {
  const code = String(error?.code || "");
  if (code.includes("auth/unauthorized-domain")) {
    return "نطاق الموقع غير مضاف إلى نطاقات Firebase المصرّح بها. أضف noor-alabad.pages.dev في إعدادات Authentication.";
  }
  if (code.includes("auth/network-request-failed")) return "تعذر الاتصال بخدمة تسجيل الدخول. تحقق من اتصال الإنترنت.";
  if (code.includes("auth/operation-not-allowed")) return "تسجيل الدخول باستخدام Google غير مفعّل في Firebase.";
  return "تعذر تسجيل الدخول حالياً. حاول مرة أخرى.";
}

signInButton?.addEventListener("click", async () => {
  signInButton.disabled = true;
  statusNode.textContent = "جارٍ فتح تسجيل الدخول الآمن من Google…";
  try {
    await signInWithRedirect(auth, provider);
  } catch (error) {
    statusNode.textContent = friendlyAuthError(error);
    signInButton.disabled = false;
  }
});

signOutButton?.addEventListener("click", async () => {
  signOutButton.disabled = true;
  try {
    await signOut(auth);
    statusNode.textContent = "تم تسجيل الخروج.";
  } catch {
    statusNode.textContent = "تعذر تسجيل الخروج. حاول مرة أخرى.";
  } finally {
    signOutButton.disabled = false;
  }
});

getRedirectResult(auth).catch(error => {
  statusNode.textContent = friendlyAuthError(error);
});

onAuthStateChanged(auth, user => {
  if (!user) {
    sessionPanel.hidden = true;
    signInButton.hidden = false;
    return;
  }
  emailNode.textContent = user.email || "حساب Google";
  sessionPanel.hidden = false;
  signInButton.hidden = true;
  statusNode.textContent = "تم التحقق من حسابك بنجاح.";
  if (params.has("next")) {
    window.location.replace(nextPath);
  }
});
