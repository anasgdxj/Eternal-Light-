import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import { getAuth, onAuthStateChanged } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import { firebaseConfig } from "./firebase-config.js";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const grid = document.querySelector("[data-plans-grid]");
const statusNode = document.querySelector("[data-plans-status]");
const validPlans = new Set(["monthly", "yearly", "lifetime"]);
let activeCheckout = false;
let autoCheckoutStarted = false;

function accountUrl(planCode) {
  const next = "/pricing/?checkout=" + encodeURIComponent(planCode);
  return "/account/?next=" + encodeURIComponent(next);
}

function setStatus(message) {
  if (statusNode) statusNode.textContent = message;
}

async function startCheckout(planCode, button) {
  if (!validPlans.has(planCode) || activeCheckout) return;
  if (!auth.currentUser) {
    window.location.assign(accountUrl(planCode));
    return;
  }

  activeCheckout = true;
  const previousText = button?.textContent || "اشترك الآن";
  if (button) {
    button.disabled = true;
    button.textContent = "جارٍ تجهيز الدفع…";
  }
  setStatus("جارٍ التحقق من حسابك وإنشاء جلسة دفع آمنة…");

  try {
    const token = await auth.currentUser.getIdToken();
    const response = await fetch("/api/payments/checkout", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Accept": "application/json",
        "Authorization": "Bearer " + token
      },
      body: JSON.stringify({ planCode }),
      cache: "no-store"
    });
    const data = await response.json().catch(() => ({}));
    if (response.status === 401) {
      window.location.assign(accountUrl(planCode));
      return;
    }
    if (!response.ok) {
      throw new Error(data.error || "تعذر بدء عملية الدفع حالياً.");
    }
    const checkoutUrl = String(data.checkoutUrl || "");
    const parsedUrl = new URL(checkoutUrl);
    if (parsedUrl.protocol !== "https:" || !parsedUrl.hostname.endsWith(".dodopayments.com")) {
      throw new Error("رابط الدفع المستلم غير صالح.");
    }
    window.location.assign(parsedUrl.href);
  } catch (error) {
    setStatus(error.message || "تعذر بدء عملية الدفع. حاول مرة أخرى.");
    if (button) {
      button.disabled = false;
      button.textContent = previousText;
    }
  } finally {
    activeCheckout = false;
  }
}

grid?.addEventListener("click", event => {
  const button = event.target.closest("button[data-plan-code]");
  if (!button || !grid.contains(button) || button.disabled) return;
  void startCheckout(button.dataset.planCode, button);
});

onAuthStateChanged(auth, user => {
  if (!user || autoCheckoutStarted) return;
  const planCode = new URLSearchParams(window.location.search).get("checkout");
  if (!validPlans.has(planCode)) return;

  const launch = () => {
    const button = grid?.querySelector('button[data-plan-code="' + planCode + '"]');
    if (!button) return false;
    autoCheckoutStarted = true;
    window.history.replaceState({}, "", "/pricing/");
    if (!button.disabled) void startCheckout(planCode, button);
    return true;
  };

  if (launch() || !grid) return;
  const observer = new MutationObserver(() => {
    if (launch()) observer.disconnect();
  });
  observer.observe(grid, { childList: true });
  window.setTimeout(() => observer.disconnect(), 10000);
});
