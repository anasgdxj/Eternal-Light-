import { initializeApp, getApps } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import {
  createUserWithEmailAndPassword,
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signInWithPopup,
  signOut
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import { firebaseConfig, firebaseConfigured } from "../../firebase-config.js";

const appName = "noor-membership-account";
const app = getApps().find((item) => item.name === appName) || initializeApp(firebaseConfig, appName);
const auth = getAuth(app);
const $ = (selector) => document.querySelector(selector);

const authPanel = $("#auth-panel");
const accountPanel = $("#account-panel");
const authError = $("#auth-error");
const authSuccess = $("#auth-success");
const accountError = $("#account-error");
const ordersList = $("#orders-list");
const moreButton = $("#orders-more");

let nextCursor = null;
let loadingOrders = false;

const PLAN_LABELS = {
  free: "مجانية",
  plus_monthly: "PLUS شهري",
  plus_yearly: "PLUS سنوي",
  plus_lifetime: "PLUS مدى الحياة"
};

const STATUS_LABELS = {
  inactive: "لا توجد عضوية مدفوعة",
  pending: "قيد التحقق",
  active: "مفعّلة",
  grace_period: "فترة سماح",
  canceled: "ملغاة",
  expired: "منتهية",
  refunded: "مستردة",
  disputed: "قيد الاعتراض",
  failed: "فشلت",
  created: "تم إنشاء الطلب",
  paid: "مدفوع"
};

function setMessage(element, message) {
  element.textContent = message || "";
}

function getCredentials() {
  const email = $("#email").value.trim();
  const password = $("#password").value;
  if (!email || !password) throw new Error("أدخل البريد الإلكتروني وكلمة المرور.");
  if (password.length < 6) throw new Error("كلمة المرور يجب ألا تقل عن 6 أحرف.");
  return { email, password };
}

function formatDate(value) {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "—";
  return new Intl.DateTimeFormat("ar", { dateStyle: "medium" }).format(date);
}

function formatMoney(amountMinor, currency) {
  const amount = Number(amountMinor);
  if (!Number.isFinite(amount) || typeof currency !== "string") return "—";
  try {
    return new Intl.NumberFormat("ar", {
      style: "currency",
      currency,
      maximumFractionDigits: 2
    }).format(amount / 100);
  } catch {
    return `${(amount / 100).toFixed(2)} ${currency}`;
  }
}

function renderEntitlement(data) {
  $("#plan-value").textContent = PLAN_LABELS[data.plan] || "غير معروف";
  $("#status-value").textContent = STATUS_LABELS[data.status] || data.status || "—";
  $("#start-value").textContent = formatDate(data.startsAt);
  $("#expiry-value").textContent = data.plan === "plus_lifetime" ? "مدى الحياة" : formatDate(data.expiresAt);
  $("#membership-note").textContent = data.status === "active"
    ? "تم جلب حالة العضوية من الخادم."
    : "لا توجد عضوية مدفوعة مفعلة على هذا الحساب حالياً. تبقى الخدمات الأساسية مجانية.";
}

function appendOrder(order) {
  const article = document.createElement("article");
  article.className = "order";

  const top = document.createElement("div");
  top.className = "order-top";

  const title = document.createElement("strong");
  title.textContent = PLAN_LABELS[order.plan] || "طلب عضوية";

  const status = document.createElement("span");
  status.className = "pill";
  status.textContent = STATUS_LABELS[order.status] || order.status || "—";

  top.append(title, status);

  const meta = document.createElement("div");
  meta.className = "order-meta";
  meta.textContent = [
    formatMoney(order.amountMinor, order.currency),
    formatDate(order.createdAt),
    order.id ? `رقم الطلب: ${order.id}` : ""
  ].filter(Boolean).join(" · ");

  article.append(top, meta);
  ordersList.append(article);
}

async function apiGet(path) {
  const user = auth.currentUser;
  if (!user) throw new Error("انتهت جلسة الدخول. سجّل الدخول مجدداً.");
  const token = await user.getIdToken();
  const response = await fetch(path, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: "application/json"
    },
    cache: "no-store"
  });

  if (response.status === 401) throw new Error("انتهت جلسة الدخول. سجّل الخروج ثم ادخل مجدداً.");
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.error || "تعذر الاتصال بخدمة الحساب.");
  return data;
}

async function loadEntitlement() {
  const data = await apiGet("/api/membership/entitlement");
  renderEntitlement(data);
}

async function loadOrders(reset = false) {
  if (loadingOrders) return;
  loadingOrders = true;
  moreButton.disabled = true;
  setMessage(accountError, "");

  if (reset) {
    nextCursor = null;
    ordersList.replaceChildren();
    ordersList.innerHTML = '<div class="empty">جارٍ تحميل سجل الطلبات…</div>';
  }

  try {
    const query = nextCursor
      ? `?before=${encodeURIComponent(nextCursor.before)}&beforeId=${encodeURIComponent(nextCursor.beforeId)}`
      : "";
    const data = await apiGet(`/api/membership/orders${query}`);

    if (reset) ordersList.replaceChildren();
    if (!Array.isArray(data.orders) || data.orders.length === 0) {
      if (reset) {
        const empty = document.createElement("div");
        empty.className = "empty";
        empty.textContent = "لا توجد طلبات عضوية على هذا الحساب.";
        ordersList.append(empty);
      }
    } else {
      data.orders.forEach(appendOrder);
    }

    nextCursor = data.nextCursor || null;
    moreButton.classList.toggle("hidden", !nextCursor);
  } catch (error) {
    setMessage(accountError, error.message || "تعذر تحميل الطلبات.");
    if (reset) {
      ordersList.replaceChildren();
      const empty = document.createElement("div");
      empty.className = "empty";
      empty.textContent = "تعذر تحميل سجل الطلبات حالياً.";
      ordersList.append(empty);
    }
    moreButton.classList.add("hidden");
  } finally {
    loadingOrders = false;
    moreButton.disabled = false;
  }
}

async function loadAccount() {
  accountPanel.classList.remove("hidden");
  authPanel.classList.add("hidden");
  $("#account-email").textContent = auth.currentUser?.email || "حساب Google";
  setMessage(accountError, "");

  try {
    await loadEntitlement();
  } catch (error) {
    setMessage(accountError, error.message || "تعذر تحميل حالة العضوية.");
  }

  await loadOrders(true);
}

$("#email-signin").addEventListener("click", async () => {
  setMessage(authError, "");
  setMessage(authSuccess, "");
  try {
    const { email, password } = getCredentials();
    await signInWithEmailAndPassword(auth, email, password);
  } catch (error) {
    setMessage(authError, error.message || "تعذر تسجيل الدخول.");
  }
});

$("#email-signup").addEventListener("click", async () => {
  setMessage(authError, "");
  setMessage(authSuccess, "");
  try {
    const { email, password } = getCredentials();
    await createUserWithEmailAndPassword(auth, email, password);
  } catch (error) {
    setMessage(authError, error.message || "تعذر إنشاء الحساب.");
  }
});

$("#google-signin").addEventListener("click", async () => {
  setMessage(authError, "");
  setMessage(authSuccess, "");
  try {
    await signInWithPopup(auth, new GoogleAuthProvider());
  } catch (error) {
    setMessage(authError, error.message || "تعذر تسجيل الدخول باستخدام Google.");
  }
});

$("#reset-password").addEventListener("click", async () => {
  setMessage(authError, "");
  try {
    const email = $("#email").value.trim();
    if (!email) throw new Error("أدخل بريدك الإلكتروني أولاً.");
    await sendPasswordResetEmail(auth, email);
    setMessage(authSuccess, "إذا كان البريد مسجلاً، ستصلك رسالة لإعادة تعيين كلمة المرور.");
  } catch (error) {
    setMessage(authError, error.message || "تعذر إرسال رسالة إعادة التعيين.");
  }
});

$("#signout").addEventListener("click", async () => {
  await signOut(auth);
});

moreButton.addEventListener("click", () => loadOrders(false));

onAuthStateChanged(auth, (user) => {
  if (user) {
    loadAccount();
  } else {
    accountPanel.classList.add("hidden");
    authPanel.classList.remove("hidden");
    ordersList.replaceChildren();
    setMessage(authError, "");
    setMessage(authSuccess, "");
  }
});

if (!firebaseConfigured) {
  $("#email-signin").disabled = true;
  $("#email-signup").disabled = true;
  $("#google-signin").disabled = true;
  $("#reset-password").disabled = true;
  setMessage(authError, "إعداد Firebase غير مكتمل.");
}
