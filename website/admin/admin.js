import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import { getAuth, onAuthStateChanged, signInWithEmailAndPassword, signOut } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import { getFirestore, doc, getDoc, collection, getCountFromServer, getDocs, query, where, orderBy, limit, Timestamp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js";
import { firebaseConfig, firebaseConfigured } from "../firebase-config.js";

const $ = id => document.getElementById(id);
const loginPanel = $("login-panel");
const dashboard = $("dashboard");
const loginError = $("login-error");
const configWarning = $("config-warning");
const dashboardError = $("dashboard-error");
let auth;
let db;
let refreshInProgress = false;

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
      $("admin-email").textContent = user.email || "مدير معتمد";
      loginPanel.hidden = true;
      dashboard.hidden = false;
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
    button.textContent = "تسجيل الدخول الآمن";
  }
});

$("logout-button").addEventListener("click", () => auth && signOut(auth));
$("refresh-button").addEventListener("click", refreshDashboard);

function friendlyError(error) {
  const code = error?.code || "";
  if (code.includes("auth/invalid-credential")) return "بيانات الدخول غير صحيحة.";
  if (code.includes("auth/too-many-requests")) return "محاولات كثيرة. حاول لاحقاً.";
  if (code.includes("permission-denied")) return "رفضت قواعد Firestore الوصول. تحقق من صلاحية المدير.";
  return "تعذر إكمال العملية. تحقق من الاتصال وإعدادات Firebase.";
}

function formatNumber(value) {
  return new Intl.NumberFormat("ar").format(value || 0);
}

function formatDate(value) {
  if (!value) return "غير متاح";
  const date = value.toDate ? value.toDate() : new Date(value);
  return new Intl.DateTimeFormat("ar", { dateStyle: "medium", timeStyle: "short" }).format(date);
}

async function countSince(field, days) {
  const cutoff = Timestamp.fromDate(new Date(Date.now() - days * 86400000));
  const result = await getCountFromServer(query(collection(db, "installations"), where(field, ">=", cutoff)));
  return result.data().count;
}

async function countDownloadsSince(days) {
  const cutoff = Timestamp.fromDate(new Date(Date.now() - days * 86400000));
  const result = await getCountFromServer(query(collection(db, "download_events"), where("createdAt", ">=", cutoff)));
  return result.data().count;
}

async function refreshDashboard() {
  if (!db || refreshInProgress || dashboard.hidden) return;
  refreshInProgress = true;
  $("refresh-button").disabled = true;
  dashboardError.hidden = true;
  try {
    const installs = collection(db, "installations");
    const events = collection(db, "usage_events");
    const downloads = collection(db, "download_events");
    const [total, active7, active30, downloadTotal, download30, recentEvents, recentInstalls] = await Promise.all([
      getCountFromServer(installs),
      countSince("lastSeenAt", 7),
      countSince("lastSeenAt", 30),
      getCountFromServer(downloads),
      countDownloadsSince(30),
      getDocs(query(events, where("createdAt", ">=", Timestamp.fromDate(new Date(Date.now() - 30 * 86400000))), orderBy("createdAt", "desc"), limit(500))),
      getDocs(query(installs, orderBy("lastSeenAt", "desc"), limit(100)))
    ]);

    $("total-installs").textContent = formatNumber(total.data().count);
    $("download-total").textContent = formatNumber(downloadTotal.data().count);
    $("download-thirty").textContent = formatNumber(download30);
    $("active-seven").textContent = formatNumber(active7);
    $("active-thirty").textContent = formatNumber(active30);
    $("usage-total").textContent = formatNumber(recentEvents.size);
    $("updated-at").textContent = "آخر تحديث: " + formatDate(new Date());
    renderFeatures(recentEvents.docs.map(item => item.data()));
    renderVersions(recentInstalls.docs.map(item => item.data()));
    renderInstallations(recentInstalls.docs.map(item => item.data()));
    $("device-count").textContent = formatNumber(recentInstalls.size) + " جهاز";
  } catch (error) {
    dashboardError.hidden = false;
    const isIndexError = String(error?.code || "").includes("failed-precondition");
    dashboardError.textContent = friendlyError(error) + (
      isIndexError ? " قد تحتاج إلى إنشاء الفهارس التي يطلبها Firestore من رابط الخطأ في وحدة التحكم." : ""
    );
  } finally {
    refreshInProgress = false;
    $("refresh-button").disabled = false;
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
  `).join("") : '<p class="muted">لا توجد أحداث استخدام خلال هذه الفترة بعد.</p>';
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
  `).join("") : '<p class="muted">لا توجد بيانات إصدارات بعد.</p>';
}

function renderInstallations(installs) {
  const rows = installs.map(item => {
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
  $("installations-body").innerHTML = rows.length ? rows.join("") : '<tr><td colspan="6" class="empty-cell">لا توجد اتصالات مسجلة حتى الآن.</td></tr>';
}

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, char => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  })[char]);
}
