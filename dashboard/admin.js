import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import { getAuth, onAuthStateChanged, signInWithEmailAndPassword, signOut } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import { getFirestore, doc, getDoc, collection, getCountFromServer, getDocs, query, where, orderBy, limit, Timestamp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js";
import { firebaseConfig, firebaseConfigured } from "./firebase-config.js";

const $ = id => document.getElementById(id);
const loginPanel = $("login-panel");
const dashboard = $("dashboard");
const loginError = $("login-error");
const configWarning = $("config-warning");
const dashboardError = $("dashboard-error");
let auth;
let db;
let refreshInProgress = false;
let cachedInstallations = [];
let currentView = "overview";

const IS_SAKINA_PREVIEW = window.location.hostname.endsWith(".noor-alabad-preview.pages.dev") || window.location.hostname === "noor-alabad-preview.pages.dev";
const API_BASE = IS_SAKINA_PREVIEW ? window.location.origin : "https://noor-alabad.pages.dev";
const deploymentEnvironmentLabel = $("deployment-environment-label");
if (deploymentEnvironmentLabel) deploymentEnvironmentLabel.textContent = IS_SAKINA_PREVIEW ? "بيئة المعاينة" : "بيئة الإنتاج";
let cachedMemberships = [];
let cachedPlans = [];
let cachedContactMessages = [];

const viewMeta = {
  overview: { title: "نظرة عامة", heading: "أهلاً بك، هذه حالة سَكِينَة (SAKINA).", description: "نظرة دقيقة على نشاط التطبيق والأجهزة المتصلة خلال آخر 30 يوماً.", eyebrow: "OVERVIEW" },
  installations: { title: "الأجهزة والتثبيتات", heading: "الأجهزة والتثبيتات", description: "تابع آخر الأجهزة التي اتصلت بالخدمة وابحث في بياناتها التقنية.", eyebrow: "DEVICES" },
  reviews: { title: "مراجعة الآراء", heading: "مراجعة آراء المستخدمين", description: "راجع التقييمات الواردة واتخذ قرار النشر للموقع العام.", eyebrow: "MODERATION" },
  messages: { title: "رسائل التواصل", heading: "صندوق رسائل سكينة", description: "راجع رسائل المستخدمين وعلّم الرسائل المقروءة أو التي تمت معالجتها.", eyebrow: "CONTACT INBOX" },
  memberships: { title: "SAKINA PLUS", heading: "إدارة عضويات SAKINA PLUS", description: "إدارة شاملة للمشتركين ومنح أو تمديد أو إلغاء العضويات وسجل التدقيق.", eyebrow: "MEMBERSHIPS" },
  plans: { title: "الخطط والدفع", heading: "الخطط وجاهزية الدفع", description: "تعديل أسعار ومدد الباقات من الخادم ومراجعة جاهزية الدفع.", eyebrow: "PLANS & PAYMENTS" }
};

function activateView(view) {
  if (!viewMeta[view]) return;
  currentView = view;
  document.querySelectorAll("[data-view]").forEach(button => {
    const active = button.dataset.view === view;
    button.classList.toggle("active", active);
    button.setAttribute("aria-current", active ? "page" : "false");
  });
  document.querySelectorAll("[data-panel]").forEach(panel => {
    const active = panel.dataset.panel === view;
    panel.hidden = !active;
    panel.classList.toggle("active", active);
  });
  const meta = viewMeta[view];
  $("breadcrumb-current").textContent = meta.title;
  $("page-title").textContent = meta.heading;
  $("page-description").textContent = meta.description;
  $("page-eyebrow").textContent = meta.eyebrow;
  $("sidebar").classList.remove("open");
}

document.querySelectorAll("[data-view]").forEach(button => {
  button.addEventListener("click", () => activateView(button.dataset.view));
});

$("mobile-menu")?.addEventListener("click", () => $("sidebar").classList.toggle("open"));
$("current-date").textContent = new Intl.DateTimeFormat("ar", { dateStyle: "medium" }).format(new Date());

if (!firebaseConfigured) {
  configWarning.hidden = false;
  $("login-form").querySelector("button").disabled = true;
  $("login-form").querySelector("button").textContent = "بانتظار إعداد Firebase";
} else {
  const app = initializeApp(firebaseConfig);
  auth = getAuth(app);
  db = getFirestore(app);
  onAuthStateChanged(auth, async user => {
    if (!user) {
      dashboard.hidden = true;
      loginPanel.hidden = false;
      return;
    }
    try {
      const adminSnapshot = await getDoc(doc(db, "admins", user.uid));
      if (!adminSnapshot.exists() || adminSnapshot.data().enabled !== true) {
        await signOut(auth);
        loginError.textContent = "هذا الحساب غير مخوّل للوصول إلى لوحة الإدارة.";
        return;
      }
      const email = user.email || "مدير معتمد";
      $("admin-email")?.replaceChildren(document.createTextNode(email));
      $("sidebar-admin-email").textContent = email;
      loginPanel.hidden = true;
      dashboard.hidden = false;
      activateView(currentView);
      await refreshDashboard();
    } catch (error) {
      dashboard.hidden = true;
      loginPanel.hidden = false;
      loginError.textContent = friendlyError(error);
    }
  });
}

$("login-form").addEventListener("submit", async event => {
  event.preventDefault();
  if (!auth) return;
  loginError.textContent = "";
  const button = event.currentTarget.querySelector("button");
  button.disabled = true;
  button.textContent = "جارٍ التحقق…";
  try {
    await signInWithEmailAndPassword(auth, $("email").value.trim(), $("password").value);
  } catch (error) {
    loginError.textContent = friendlyError(error);
  } finally {
    button.disabled = false;
    button.innerHTML = 'دخول إلى مساحة الإدارة <span>←</span>';
  }
});

$("logout-button").addEventListener("click", async () => {
  if (!auth) return;
  try { await signOut(auth); } catch (error) { loginError.textContent = friendlyError(error); }
});
$("refresh-button").addEventListener("click", refreshDashboard);

$("installation-search")?.addEventListener("input", event => {
  renderInstallations(cachedInstallations, event.target.value);
});

document.addEventListener("keydown", event => {
  if (event.key === "/" && !dashboard.hidden && !["INPUT", "TEXTAREA"].includes(document.activeElement?.tagName)) {
    event.preventDefault();
    activateView("installations");
    $("installation-search")?.focus();
  }
  if (event.key === "Escape") $("sidebar")?.classList.remove("open");
});

const adminReviewsList = $("admin-reviews-list");
if (adminReviewsList) {
  adminReviewsList.addEventListener("click", async event => {
    const button = event.target.closest("[data-review-status]");
    if (!button || !auth?.currentUser) return;
    const id = button.dataset.reviewId;
    const status = button.dataset.reviewStatus;
    if (!id || !["approved", "rejected"].includes(status)) return;
    button.disabled = true;
    $("admin-reviews-status").textContent = "جارٍ حفظ القرار…";
    try {
      const token = await auth.currentUser.getIdToken();
      const response = await fetch(API_BASE + "/api/admin/reviews/" + encodeURIComponent(id), {
        method: "PATCH",
        headers: { "Authorization": "Bearer " + token, "Content-Type": "application/json", "Accept": "application/json" },
        body: JSON.stringify({ status })
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.error || "تعذر تحديث التقييم.");
      $("admin-reviews-status").textContent = status === "approved" ? "تم اعتماد التقييم ونشره." : "تم رفض التقييم وإخفاؤه.";
      await refreshPendingReviews();
    } catch (error) {
      $("admin-reviews-status").textContent = error.message || "تعذر حفظ القرار.";
      button.disabled = false;
    }
  });
}

function friendlyError(error) {
  const code = error?.code || "";
  if (code.includes("auth/invalid-credential") || code.includes("auth/wrong-password") || code.includes("auth/user-not-found")) return "بيانات الدخول غير صحيحة.";
  if (code.includes("auth/too-many-requests")) return "محاولات كثيرة. حاول لاحقاً.";
  if (code.includes("permission-denied")) return "رفضت قواعد Firestore الوصول. تحقق من صلاحية المدير.";
  if (code.includes("unavailable")) return "الخدمة غير متاحة مؤقتاً. تحقق من الاتصال.";
  return "تعذر إكمال العملية. تحقق من الاتصال وإعدادات Firebase.";
}

function formatNumber(value) {
  return new Intl.NumberFormat("ar").format(value || 0);
}

function formatDate(value) {
  if (!value) return "غير متاح";
  const date = value.toDate ? value.toDate() : new Date(value);
  if (Number.isNaN(date.getTime())) return "غير متاح";
  return new Intl.DateTimeFormat("ar", { dateStyle: "medium", timeStyle: "short" }).format(date);
}

async function countSince(field, days) {
  const cutoff = Timestamp.fromDate(new Date(Date.now() - days * 86400000));
  const result = await getCountFromServer(query(collection(db, "installations"), where(field, ">=", cutoff)));
  return result.data().count;
}

async function refreshDashboard() {
  if (!db || refreshInProgress || dashboard.hidden) return;
  refreshInProgress = true;
  const refreshButton = $("refresh-button");
  refreshButton.disabled = true;
  refreshButton.innerHTML = '<span class="refresh-icon">↻</span> جارٍ التحديث…';
  dashboardError.hidden = true;
  try {
    const installs = collection(db, "installations");
    const events = collection(db, "usage_events");
    const eventsCutoff = Timestamp.fromDate(new Date(Date.now() - 30 * 86400000));
    const [total, active7, active30, usageCount, recentEvents, recentInstalls] = await Promise.all([
      getCountFromServer(installs),
      countSince("lastSeenAt", 7),
      countSince("lastSeenAt", 30),
      getCountFromServer(query(events, where("createdAt", ">=", eventsCutoff))),
      getDocs(query(events, where("createdAt", ">=", eventsCutoff), orderBy("createdAt", "desc"), limit(500))),
      getDocs(query(installs, orderBy("lastSeenAt", "desc"), limit(100)))
    ]);

    $("total-installs").textContent = formatNumber(total.data().count);
    $("active-seven").textContent = formatNumber(active7);
    $("active-thirty").textContent = formatNumber(active30);
    $("usage-total").textContent = formatNumber(usageCount.data().count);
    $("updated-at").textContent = formatDate(new Date());
    const eventData = recentEvents.docs.map(item => item.data());
    renderFeatures(eventData);
    renderVersions(recentInstalls.docs.map(item => item.data()));
    cachedInstallations = recentInstalls.docs.map(item => item.data());
    renderInstallations(cachedInstallations, $("installation-search")?.value || "");
    $("device-count").textContent = formatNumber(recentInstalls.size) + " جهاز";
    await Promise.all([
      refreshPendingReviews(),
      refreshContactMessages(),
      refreshMembershipsAndAudit(),
      refreshAdminPlans()
    ]);
  } catch (error) {
    dashboardError.hidden = false;
    const isIndexError = String(error?.code || "").includes("failed-precondition");
    dashboardError.textContent = friendlyError(error) + (
      isIndexError ? " قد تحتاج إلى إنشاء الفهارس التي يطلبها Firestore من رابط الخطأ في وحدة التحكم." : ""
    );
  } finally {
    refreshInProgress = false;
    refreshButton.disabled = false;
    refreshButton.innerHTML = '<span class="refresh-icon">↻</span> تحديث البيانات';
  }
}

const featureNames = {
  home: "الرئيسية",
  quran: "القرآن الكريم",
  prayer_qibla: "الصلاة والقبلة",
  adhkar: "الأذكار",
  islamic_library: "المكتبة الإسلامية",
  journal: "الأثر واليوميات",
  settings: "الإعدادات",
  smart_tv: "التلفاز الذكي",
  other: "أخرى"
};

function renderFeatures(events) {
  const counts = new Map();
  events.forEach(event => {
    if (event.eventName !== "feature_opened") return;
    const feature = event.feature || "other";
    counts.set(feature, (counts.get(feature) || 0) + 1);
  });
  const sorted = [...counts.entries()].sort((a, b) => b[1] - a[1]);
  const max = Math.max(1, ...sorted.map(item => item[1]));
  $("feature-chart").innerHTML = sorted.length ? sorted.map(([feature, count]) => `
    <div class="bar-row"><span>${escapeHtml(featureNames[feature] || feature)}</span><div class="bar-track"><div class="bar-fill" style="width:${Math.round(count / max * 100)}%"></div></div><strong class="bar-value">${formatNumber(count)}</strong></div>
  `).join("") : '<div class="empty-state">لا توجد أحداث فتح أقسام خلال هذه الفترة بعد.</div>';
}

function renderVersions(installs) {
  const counts = new Map();
  installs.forEach(item => {
    const version = item.appVersionName || "غير معروف";
    counts.set(version, (counts.get(version) || 0) + 1);
  });
  const rows = [...counts.entries()].sort((a, b) => b[1] - a[1]);
  $("version-list").innerHTML = rows.length ? rows.map(([version, count]) => `
    <div class="version-row"><span>الإصدار ${escapeHtml(version)}</span><strong>${formatNumber(count)} جهاز</strong></div>
  `).join("") : '<div class="empty-state">لا توجد بيانات إصدارات بعد.</div>';
}

function renderInstallations(installs, search = "") {
  const term = String(search).trim().toLocaleLowerCase("ar");
  const filtered = installs.filter(item => {
    const searchable = [item.installId, item.manufacturer, item.deviceModel, item.androidSdk, item.appVersionName, item.appVersionCode].join(" ").toLocaleLowerCase("ar");
    return searchable.includes(term);
  });
  const rows = filtered.map(item => {
    const lastSeen = item.lastSeenAt;
    const date = lastSeen?.toDate ? lastSeen.toDate() : null;
    const active = date && Date.now() - date.getTime() < 7 * 86400000;
    const model = [item.manufacturer, item.deviceModel].filter(Boolean).join(" ");
    return `<tr>
      <td><code>${escapeHtml((item.installId || "").slice(0, 9))}…</code></td>
      <td>${escapeHtml(model || "Android")}</td>
      <td>${escapeHtml(String(item.androidSdk || "—"))}</td>
      <td>${escapeHtml(item.appVersionName || "—")} (${escapeHtml(String(item.appVersionCode || "—"))})</td>
      <td>${escapeHtml(formatDate(lastSeen))}</td>
      <td><span class="status-pill ${active ? "" : "inactive"}">${active ? "نشط" : "غير نشط"}</span></td>
    </tr>`;
  });
  $("installations-body").innerHTML = rows.length ? rows.join("") : '<tr><td colspan="6" class="empty-cell">لا توجد اتصالات تطابق البحث.</td></tr>';
  $("installation-empty").hidden = true;
}

async function refreshContactMessages() {
  const list = $("admin-contact-messages-list");
  if (!list || !auth?.currentUser) return;
  try {
    const result = await adminApiFetch("/api/admin/contact-messages?status=NEW&limit=100");
    cachedContactMessages = Array.isArray(result.messages) ? result.messages : [];
    const count = Number(result.summary?.newCount || 0);
    $("messages-nav-count").textContent = formatNumber(count);
    $("messages-nav-count").hidden = count === 0;
    $("contact-messages-count").textContent = formatNumber(count) + " رسالة جديدة";
    $("contact-messages-status").textContent = "إجمالي الرسائل: " + formatNumber(result.summary?.totalCount || 0);
    list.replaceChildren();
    if (!cachedContactMessages.length) {
      const empty = document.createElement("p");
      empty.className = "empty-state";
      empty.textContent = "لا توجد رسائل جديدة حالياً.";
      list.append(empty);
      return;
    }
    cachedContactMessages.forEach(message => {
      const card = document.createElement("article");
      card.className = "admin-contact-card";
      const head = document.createElement("div");
      head.className = "admin-contact-head";
      const identity = document.createElement("strong");
      identity.textContent = message.name || "مستخدم سكينة";
      const date = document.createElement("small");
      date.textContent = formatDate(message.created_at);
      head.append(identity, date);
      const email = document.createElement("a");
      email.className = "admin-contact-email";
      email.href = "mailto:" + encodeURIComponent(message.email || "");
      email.textContent = message.email || "بريد غير متاح";
      const subject = document.createElement("h3");
      subject.textContent = message.subject || "بدون موضوع";
      const body = document.createElement("p");
      body.className = "admin-contact-body";
      body.textContent = message.message || "";
      const actions = document.createElement("div");
      actions.className = "admin-contact-actions";
      const read = document.createElement("button");
      read.type = "button";
      read.className = "review-action";
      read.textContent = "تحديد كمقروءة";
      read.dataset.messageId = message.id;
      read.dataset.messageStatus = "READ";
      const resolved = document.createElement("button");
      resolved.type = "button";
      resolved.className = "review-action approve";
      resolved.textContent = "تمت المعالجة";
      resolved.dataset.messageId = message.id;
      resolved.dataset.messageStatus = "RESOLVED";
      actions.append(read, resolved);
      card.append(head, email, subject, body, actions);
      list.append(card);
    });
  } catch (error) {
    $("contact-messages-status").textContent = error.message || "تعذر تحميل الرسائل.";
    $("messages-nav-count").hidden = true;
  }
}

async function refreshPendingReviews() {
  const list = $("admin-reviews-list");
  if (!list || !auth?.currentUser) return;
  try {
    const token = await auth.currentUser.getIdToken();
    const response = await fetch(API_BASE + "/api/admin/reviews?status=pending", {
      headers: { "Authorization": "Bearer " + token, "Accept": "application/json" },
      cache: "no-store"
    });
    const result = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(result.error || "تعذر تحميل التقييمات.");
    const reviews = Array.isArray(result.reviews) ? result.reviews : [];
    $("pending-review-count").textContent = formatNumber(reviews.length) + " بانتظار المراجعة";
    $("reviews-nav-count").textContent = formatNumber(reviews.length);
    $("reviews-nav-count").hidden = reviews.length === 0;
    $("reviews-api-state").textContent = "يعمل";
    $("reviews-api-state").classList.remove("neutral");
    list.replaceChildren();
    if (!reviews.length) {
      const empty = document.createElement("p");
      empty.className = "empty-state";
      empty.textContent = "لا توجد آراء بانتظار المراجعة حالياً.";
      list.append(empty);
      $("admin-reviews-status").textContent = "تم تحديث قائمة المراجعة.";
      return;
    }
    reviews.forEach(review => {
      const card = document.createElement("article");
      card.className = "admin-review-card";
      const header = document.createElement("div");
      header.className = "admin-review-head";
      const identity = document.createElement("strong");
      identity.textContent = review.display_name || "زائر نُور الأَبَد";
      const date = document.createElement("small");
      date.textContent = formatDate(review.created_at);
      header.append(identity, date);
      const stars = document.createElement("div");
      stars.className = "admin-review-stars";
      const rating = Math.max(0, Math.min(5, Number(review.rating) || 0));
      stars.textContent = "★".repeat(rating) + "☆".repeat(5 - rating);
      const comment = document.createElement("p");
      comment.textContent = review.comment || "";
      const actions = document.createElement("div");
      actions.className = "admin-review-actions";
      const approve = document.createElement("button");
      approve.type = "button";
      approve.className = "review-action approve";
      approve.textContent = "اعتماد ونشر";
      approve.dataset.reviewStatus = "approved";
      approve.dataset.reviewId = review.id;
      const reject = document.createElement("button");
      reject.type = "button";
      reject.className = "review-action reject";
      reject.textContent = "رفض";
      reject.dataset.reviewStatus = "rejected";
      reject.dataset.reviewId = review.id;
      actions.append(approve, reject);
      card.append(header, stars, comment, actions);
      list.append(card);
    });
    $("admin-reviews-status").textContent = "تُعرض الآراء التي تنتظر قرار المراجعة.";
  } catch (error) {
    $("pending-review-count").textContent = "غير متاح";
    $("reviews-nav-count").hidden = true;
    $("reviews-api-state").textContent = "غير متاح";
    $("reviews-api-state").classList.add("neutral");
    $("admin-reviews-status").textContent = error.message || "تعذر تحميل قائمة المراجعة.";
  }
}

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, char => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  })[char]);
}

const themeToggle = $("theme-toggle");
function applyTheme(theme) {
  const selected = theme === "light" ? "light" : "dark";
  document.body.dataset.theme = selected;
  if (themeToggle) {
    themeToggle.textContent = selected === "dark" ? "☼" : "☾";
    themeToggle.setAttribute("aria-label", selected === "dark" ? "التبديل إلى الوضع النهاري" : "التبديل إلى الوضع الداكن");
    themeToggle.title = selected === "dark" ? "الوضع النهاري" : "الوضع الداكن";
  }
}
let savedTheme = "dark";
try { savedTheme = localStorage.getItem("noor-admin-theme") || "dark"; } catch {}
applyTheme(savedTheme);
themeToggle?.addEventListener("click", () => {
  const next = document.body.dataset.theme === "light" ? "dark" : "light";
  applyTheme(next);
  try { localStorage.setItem("noor-admin-theme", next); } catch {}
});

async function adminApiFetch(path, options = {}) {
  if (!auth?.currentUser) throw new Error("المصادقة مطلوبة.");
  const token = await auth.currentUser.getIdToken();
  const headers = {
    "Authorization": "Bearer " + token,
    "Accept": "application/json",
    ...(options.headers || {})
  };
  const response = await fetch(API_BASE + path, { ...options, headers, cache: "no-store" });
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(payload.error || payload.message || "فشل الطلب.");
  return payload;
}

async function refreshMembershipsAndAudit() {
  if (!auth?.currentUser) return;
  try {
    const [membershipsData, auditData] = await Promise.all([
      adminApiFetch("/api/admin/memberships"),
      adminApiFetch("/api/admin/audit-logs")
    ]);
    cachedMemberships = Array.isArray(membershipsData.memberships) ? membershipsData.memberships : [];
    const kpi = membershipsData.kpis || {};
    $("kpi-plus-active").textContent = formatNumber(kpi.paidActiveCount || 0);
    $("kpi-free-users").textContent = formatNumber(kpi.freeCount || 0);
    $("kpi-yearly-lifetime").textContent = formatNumber((kpi.yearlyCount || 0) + (kpi.lifetimeCount || 0));
    $("kpi-expired-revoked").textContent = formatNumber((kpi.expiredCount || 0) + (kpi.revokedCount || 0) + (kpi.disabledCount || 0));
    const plusBadge = $("plus-nav-count");
    if (plusBadge) {
      plusBadge.textContent = formatNumber(kpi.paidActiveCount || 0);
      plusBadge.hidden = (kpi.paidActiveCount || 0) === 0;
    }
    $("memberships-status-line").textContent = `إجمالي الحسابات: ${formatNumber(kpi.totalUsers || 0)}`;
    renderMembershipsTable();
    renderAuditLogs(auditData.auditLogs || []);
    renderPaymentTransactions(auditData.paymentTransactions || [], auditData.paymentGateway);
  } catch (error) {
    $("memberships-status-line").textContent = error.message || "تعذر تحميل العضويات.";
  }
}

function renderMembershipsTable() {
  const tbody = $("memberships-body");
  if (!tbody) return;
  const searchTerm = ($("membership-search")?.value || "").trim().toLowerCase();
  const tierFilter = $("membership-tier-filter")?.value || "all";
  const statusFilter = $("membership-status-filter")?.value || "all";

  const rows = cachedMemberships.filter(item => {
    if (tierFilter !== "all" && item.planId !== tierFilter) return false;
    if (statusFilter !== "all" && item.effectiveStatus !== statusFilter) return false;
    if (searchTerm) {
      const hay = [item.uid, item.email, item.displayName, item.planNameAr].join(" ").toLowerCase();
      if (!hay.includes(searchTerm)) return false;
    }
    return true;
  });

  if (!rows.length) {
    tbody.innerHTML = '<tr><td colspan="6" class="empty-cell">لا توجد عضويات مطابقة للتصفية الحالية.</td></tr>';
    return;
  }

  const statusAr = { active: "نشط", free: "مجاني", expired: "منتهي", revoked: "ملغى", disabled: "حساب موقوف" };
  tbody.innerHTML = rows.map(item => {
    const pillClass = item.effectiveStatus === "active" ? "status-pill" : "status-pill inactive";
    const expiry = item.planId === "lifetime" ? "دائم" : (item.expiresAt ? formatDate(item.expiresAt) : "—");
    return `<tr>
      <td><strong>${escapeHtml(item.email || item.displayName || item.uid)}</strong><br><code>${escapeHtml(String(item.uid || "").slice(0, 12))}</code></td>
      <td>${escapeHtml(item.planNameAr || item.planId || "free")}</td>
      <td><span class="${pillClass}">${escapeHtml(statusAr[item.effectiveStatus] || item.effectiveStatus)}</span></td>
      <td>${escapeHtml(expiry)}</td>
      <td>${escapeHtml(item.source || "server")}</td>
      <td>
        <div class="table-action-row">
          <button type="button" class="review-action approve" data-member-uid="${escapeHtml(item.uid)}" data-member-action="grant">منح / إدارة</button>
          <button type="button" class="review-action reject" data-member-uid="${escapeHtml(item.uid)}" data-member-action="revoke">إلغاء</button>
        </div>
      </td>
    </tr>`;
  }).join("");
}

function renderAuditLogs(logs) {
  const tbody = $("audit-logs-body");
  if (!tbody) return;
  if (!logs.length) {
    tbody.innerHTML = '<tr><td colspan="5" class="empty-cell">لا توجد عمليات مسجلة بعد.</td></tr>';
    return;
  }
  tbody.innerHTML = logs.map(log => `<tr>
    <td>${escapeHtml(formatDate(log.created_at))}</td>
    <td><code>${escapeHtml(log.action || "")}</code></td>
    <td><code>${escapeHtml(String(log.target_uid || "").slice(0, 12))}</code></td>
    <td>${escapeHtml((log.previous_plan_id || "—") + " → " + (log.new_plan_id || "—"))} (${escapeHtml(log.new_status || "—")})</td>
    <td>${escapeHtml(log.actor_email || log.actor_uid || "system")}<br><small>${escapeHtml(log.reason || "")}</small></td>
  </tr>`).join("");
}

function renderPaymentTransactions(txs, gateway) {
  const chip = $("gateway-mode-chip");
  const desc = $("gateway-status-description");
  if (chip) chip.textContent = gateway?.enabled ? "بوابة الدفع: مفعّلة" : "بوابة الدفع: معطّلة افتراضياً";
  if (desc) desc.textContent = gateway?.notice || "بوابة الدفع معطلة حالياً؛ المنح والإدارة متاحان للمشرفين فقط مع تدقيق كامل.";
  const tbody = $("payment-transactions-body");
  if (!tbody) return;
  if (!txs.length) {
    tbody.innerHTML = '<tr><td colspan="5" class="empty-cell">لا توجد محاولات أو معاملات دفع مسجلة.</td></tr>';
    return;
  }
  tbody.innerHTML = txs.map(tx => `<tr>
    <td>${escapeHtml(formatDate(tx.created_at))}</td>
    <td>${escapeHtml(tx.provider_id || "—")}</td>
    <td><code>${escapeHtml(String(tx.uid || "").slice(0, 12))}</code></td>
    <td>${escapeHtml(tx.plan_id || "—")} · ${formatNumber((Number(tx.amount_cents || 0) / 100).toFixed(2))} ${escapeHtml(tx.currency || "USD")}</td>
    <td><span class="status-pill inactive">${escapeHtml(tx.status || "—")}</span></td>
  </tr>`).join("");
}

async function refreshAdminPlans() {
  if (!auth?.currentUser) return;
  try {
    const data = await adminApiFetch("/api/admin/plans");
    cachedPlans = Array.isArray(data.plans) ? data.plans : [];
    renderPlansEditor(cachedPlans);
  } catch (error) {
    const grid = $("admin-plans-grid");
    if (grid) grid.innerHTML = `<article class="surface"><p class="empty-state">${escapeHtml(error.message)}</p></article>`;
  }
}

function renderPlansEditor(plans) {
  const grid = $("admin-plans-grid");
  if (!grid) return;
  grid.innerHTML = plans.map(plan => `
    <article class="surface plan-editor-card" data-plan-card="${escapeHtml(plan.id)}">
      <div class="plan-editor-head">
        <div>
          <span class="section-index">${escapeHtml(plan.id.toUpperCase())}</span>
          <h3 style="margin:4px 0 0;">${escapeHtml(plan.nameAr)} (${escapeHtml(plan.nameEn)})</h3>
        </div>
        <label style="display:flex;align-items:center;gap:6px;font-size:11px;">
          <input type="checkbox" class="plan-active-input" ${plan.active ? "checked" : ""}> نشطة
        </label>
      </div>
      <div class="plan-editor-fields">
        <div class="plan-editor-field">
          <label>السعر (بالسنت / 100 = 1.00)</label>
          <input type="number" class="plan-price-input" min="0" value="${Number(plan.priceCents || 0)}">
        </div>
        <div class="plan-editor-field">
          <label>العملة</label>
          <input type="text" class="plan-currency-input" maxlength="6" value="${escapeHtml(plan.currency || "USD")}">
        </div>
        <div class="plan-editor-field">
          <label>المدة بالأيام (فارغ للدائم)</label>
          <input type="number" class="plan-days-input" min="1" value="${plan.durationDays == null ? "" : Number(plan.durationDays)}">
        </div>
        <div class="plan-editor-field">
          <label>شارة العرض</label>
          <input type="text" class="plan-badge-input" maxlength="40" value="${escapeHtml(plan.badgeText || "")}">
        </div>
      </div>
      <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;">
        <small class="plan-save-msg" style="color:var(--muted);"></small>
        <button type="button" class="button button-primary save-plan-btn" data-save-plan="${escapeHtml(plan.id)}">حفظ تعديلات الباقة</button>
      </div>
    </article>
  `).join("");
}

function openMembershipModal(uid, defaultAction = "grant") {
  const user = cachedMemberships.find(item => item.uid === uid);
  if (!user) return;
  $("modal-target-uid").value = user.uid;
  $("modal-target-summary").textContent = `${user.email || user.displayName || user.uid} — الباقة الحالية: ${user.planNameAr || user.planId} (${user.effectiveStatus})`;
  $("modal-action-type").value = defaultAction;
  $("modal-plan-id").value = user.planId && user.planId !== "free" ? user.planId : "monthly";
  $("modal-duration-days").value = "";
  $("modal-action-reason").value = "";
  $("modal-action-error").textContent = "";
  updateModalFieldVisibility();
  $("membership-action-modal").hidden = false;
}

function updateModalFieldVisibility() {
  const action = $("modal-action-type").value;
  const planGroup = $("modal-plan-group");
  const daysGroup = $("modal-days-group");
  if (planGroup) planGroup.hidden = !["grant"].includes(action);
  if (daysGroup) daysGroup.hidden = !["grant", "extend"].includes(action);
}

$("refresh-memberships-btn")?.addEventListener("click", refreshMembershipsAndAudit);
$("refresh-contact-messages-btn")?.addEventListener("click", refreshContactMessages);
$("admin-contact-messages-list")?.addEventListener("click", async event => {
  const button = event.target.closest("[data-message-status]");
  if (!button || !button.dataset.messageId || !auth?.currentUser) return;
  button.disabled = true;
  $("contact-messages-status").textContent = "جارٍ تحديث حالة الرسالة…";
  try {
    await adminApiFetch("/api/admin/contact-messages/" + encodeURIComponent(button.dataset.messageId), {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ status: button.dataset.messageStatus })
    });
    await refreshContactMessages();
  } catch (error) {
    $("contact-messages-status").textContent = error.message || "تعذر تحديث الرسالة.";
    button.disabled = false;
  }
});
$("membership-search")?.addEventListener("input", renderMembershipsTable);
$("membership-tier-filter")?.addEventListener("change", renderMembershipsTable);
$("membership-status-filter")?.addEventListener("change", renderMembershipsTable);

$("memberships-body")?.addEventListener("click", event => {
  const btn = event.target.closest("[data-member-uid]");
  if (!btn) return;
  openMembershipModal(btn.dataset.memberUid, btn.dataset.memberAction || "grant");
});

$("modal-action-type")?.addEventListener("change", updateModalFieldVisibility);
$("modal-close-btn")?.addEventListener("click", () => { $("membership-action-modal").hidden = true; });
$("modal-cancel-btn")?.addEventListener("click", () => { $("membership-action-modal").hidden = true; });

$("membership-action-form")?.addEventListener("submit", async event => {
  event.preventDefault();
  const submit = $("modal-submit-btn");
  const errEl = $("modal-action-error");
  errEl.textContent = "";
  submit.disabled = true;
  try {
    const action = $("modal-action-type").value;
    const daysRaw = $("modal-duration-days").value.trim();
    const body = {
      uid: $("modal-target-uid").value,
      action,
      planId: $("modal-plan-id").value,
      days: daysRaw ? Number(daysRaw) : undefined,
      reason: $("modal-action-reason").value.trim()
    };
    await adminApiFetch("/api/admin/memberships/manage", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body)
    });
    $("membership-action-modal").hidden = true;
    await refreshMembershipsAndAudit();
  } catch (error) {
    errEl.textContent = error.message || "تعذر تنفيذ الإجراء.";
  } finally {
    submit.disabled = false;
  }
});

$("admin-plans-grid")?.addEventListener("click", async event => {
  const btn = event.target.closest("[data-save-plan]");
  if (!btn) return;
  const planId = btn.dataset.savePlan;
  const card = btn.closest("[data-plan-card]");
  const msg = card?.querySelector(".plan-save-msg");
  btn.disabled = true;
  if (msg) msg.textContent = "جارٍ الحفظ…";
  try {
    const daysVal = card.querySelector(".plan-days-input").value.trim();
    await adminApiFetch("/api/admin/plans", {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        id: planId,
        priceCents: Number(card.querySelector(".plan-price-input").value || 0),
        currency: card.querySelector(".plan-currency-input").value.trim() || "USD",
        durationDays: daysVal ? Number(daysVal) : null,
        badgeText: card.querySelector(".plan-badge-input").value.trim(),
        active: card.querySelector(".plan-active-input").checked
      })
    });
    if (msg) msg.textContent = "تم الحفظ ✓";
    await refreshAdminPlans();
  } catch (error) {
    if (msg) msg.textContent = error.message || "تعذر الحفظ.";
  } finally {
    btn.disabled = false;
  }
});

