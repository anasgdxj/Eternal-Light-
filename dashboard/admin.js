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

const viewMeta = {
  overview: { title: "نظرة عامة", heading: "صباح النور، هذه حالة نور للأبد.", description: "نظرة دقيقة على نشاط التطبيق والأجهزة المتصلة خلال آخر 30 يوماً.", eyebrow: "OVERVIEW" },
  installations: { title: "الأجهزة والتثبيتات", heading: "الأجهزة والتثبيتات", description: "تابع آخر الأجهزة التي اتصلت بالخدمة وابحث في بياناتها التقنية.", eyebrow: "DEVICES" },
  reviews: { title: "مراجعة الآراء", heading: "مراجعة آراء المستخدمين", description: "راجع التقييمات الواردة واتخذ قرار النشر للموقع العام.", eyebrow: "MODERATION" }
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
      const response = await fetch("https://noor-alabad.pages.dev/api/admin/reviews/" + encodeURIComponent(id), {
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

async function refreshWebsiteMetrics() {
  const downloads = $("site-downloads");
  const average = $("site-rating-average");
  const caption = $("site-rating-caption");
  const state = $("site-metrics-state");
  if (!downloads || !average || !caption) return;

  try {
    const response = await fetch("https://noor-alabad.pages.dev/api/site-stats", {
      headers: { Accept: "application/json" },
      cache: "no-store"
    });
    if (!response.ok) throw new Error("website_stats_unavailable");
    const data = await response.json();
    const ratingCount = Math.max(0, Number(data.ratingCount) || 0);
    downloads.textContent = formatNumber(data.downloads);
    average.textContent = ratingCount > 0 && data.ratingAverage != null
      ? Number(data.ratingAverage).toFixed(1) + " / 5"
      : "—";
    caption.textContent = ratingCount > 0
      ? formatNumber(ratingCount) + " تقييم معتمد"
      : "لا توجد تقييمات معتمدة";
    if (state) state.textContent = "محدّث";
  } catch (_) {
    downloads.textContent = "—";
    average.textContent = "—";
    caption.textContent = "تعذر تحميل إحصاءات الموقع";
    if (state) state.textContent = "غير متاح";
  }
}

async function refreshDashboard() {
  if (!db || refreshInProgress || dashboard.hidden) return;
  void refreshWebsiteMetrics();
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
    await refreshPendingReviews();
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

async function refreshPendingReviews() {
  const list = $("admin-reviews-list");
  if (!list || !auth?.currentUser) return;
  try {
    const token = await auth.currentUser.getIdToken();
    const response = await fetch("https://noor-alabad.pages.dev/api/admin/reviews?status=pending", {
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
