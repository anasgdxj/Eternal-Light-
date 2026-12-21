import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  getRedirectResult,
  signInWithPopup,
  signInWithRedirect,
  signOut
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import { firebaseConfig, firebaseConfigured } from "../firebase-config.js";

const $ = id => document.getElementById(id);

const SUPPORTED_LANGS = { ar: "rtl", en: "ltr" };
const COPY = {
  ar: {
    brand: "أَنْسَقُور",
    pageTitle: "ANASQOR PLUS — أَنْسَقُور بلس",
    backHome: "العودة للموقع",
    langBtn: "EN / العربية",
    themeDark: "المظهر الدافئ",
    themeWarm: "الوضع الداكن",
    eyebrow: "القرآن والأذكار مجاناً للجميع · حساب واحد للموقع والتطبيق",
    title: "ANASQOR PLUS — أَنْسَقُور بلس",
    subtitle: "تبقى عباداتك اليومية من مصحف عثماني وتفسير وتلاوات وأذكار ومواقيت صلاة مجانية 100% بلا إعلانات. تمنحك عضوية PLUS مزايا التخصيص المتقدم والمزامنة السحابية عبر أجهزتك ودعم استمرارية التطوير.",
    plansHeading: "باقات العضوية المباشرة",
    plansSub: "تُجلب الأسعار والمزايا مباشرة من قاعدة بيانات المنظومة.",
    accountHeading: "حسابك الموحد (الموقع والتطبيق)",
    accountSub: "سجّل الدخول بحساب Google نفسه المرتبط بتطبيق Android لعرض عضويتك ومزامنتها.",
    compareHeading: "مقارنة المجاني مع ANASQOR PLUS",
    compareSub: "التزام واضح بأن العبادات الأساسية متاحة مجاناً دائماً.",
    paymentDisabled: "بوابة الدفع الإلكتروني قيد التجهيز والمراجعة حالياً، ولا توجد أي عملية تحصيل بطاقات أو اشتراك تلقائي عبر الموقع في هذه المرحلة.",
    paymentEnabled: "بوابة الدفع جاهزة لإتمام الترقية بأمان عبر المزود المعتمد.",
    freeAlwaysNote: "متاح مجاناً دائماً",
    gatewayPendingBtn: "قيد التجهيز قريباً",
    checkoutBtn: "متابعة الترقية",
    lifetime: "مدى الحياة",
    daysUnit: "يوماً",
    noExpiry: "دائم بلا انتهاء",
    freeTierNote: "مجاني دائم",
    statusLabels: {
      active: "نشط",
      free: "مجاني",
      expired: "منتهي الصلاحية",
      revoked: "ملغى",
      disabled: "حساب موقوف"
    },
    syncFreeNote: "المزامنة السحابية متاحة لأعضاء ANASQOR PLUS لحفظ التقدم والختمة عبر الأجهزة.",
    syncEmptyNote: "عضويتك PLUS مفعّلة. استخدم تطبيق الأندرويد لمزامنة تقدمك السحابي وسيظهر آخر ملخص هنا.",
    googleSignIn: "المتابعة باستخدام Google",
    authConfigWarning: "تسجيل Google غير مهيأ. تحقق من Firebase Authentication والنطاقات المصرح بها.",
    reloadPlans: "تحديث الخطط ↻", loadingPlans: "جارٍ تحميل الباقات…", googleIntro: "استخدم حساب Google نفسه المرتبط بتطبيق ANASQOR حتى تظهر عضويتك وحالة المزامنة الموحدة.",
    googleNote: "لا يتم إنشاء كلمة مرور منفصلة للموقع. تتم المصادقة عبر Google وFirebase.",
    refreshStatus: "مزامنة الحالة ↻", signOut: "خروج", expiryLabel: "تاريخ الانتهاء", remainingSource: "المتبقي / المصدر",
    syncTitle: "اللقطة السحابية لآخر قراءة وختمة", refreshSync: "تحديث ↻",
    featureHeader: "الميزة", freeHeader: "المجاني (Free)", plusHeader: "ANASQOR PLUS",
    compareRows: [
      ["القرآن العثماني، التفسير الميسر، والتلاوات الصوتية", "مجاني 100%", "مجاني 100%"],
      ["الأذكار، مواقيت الصلاة، القبلة، المسبحة، القمر الهجري", "مجاني 100%", "مجاني 100%"],
      ["المزامنة والنسخ السحابي الآمن بين أجهزتك", "—", "مفعّلة"],
      ["الخطوط الإضافية (الخط الأميري/الكوفي) وأيقونات التطبيق", "الأساسي", "كاملة"],
      ["أنماط النافذة العائمة للأذكار", "8 أنماط", "30 نمطاً كاملاً"],
      ["التذكيرات الدورية المخصصة", "حتى 2", "غير محدودة (حتى 100)"],
      ["تحليلات الختمة الممتدة وشارة الداعم", "—", "مفعّلة"]
    ],
    footerHome: "الرئيسية", footerPrivacy: "سياسة الخصوصية", footerTv: "نسخة التلفاز"
  },
  en: {
    brand: "ANASQOR",
    pageTitle: "ANASQOR PLUS — Membership & Cloud Sync",
    backHome: "Back to Home",
    langBtn: "العربية / EN",
    themeDark: "Warm Mode",
    themeWarm: "Dark Mode",
    eyebrow: "Quran & Adhkar 100% Free Forever · One Account Across Web & Android",
    title: "ANASQOR PLUS",
    subtitle: "Your daily Quran, Tafsir, recitations, Adhkar, and prayer times stay 100% free with zero ads. ANASQOR PLUS unlocks cloud sync across devices, extra typography/icons, all floating overlay themes, and unlimited custom reminders.",
    plansHeading: "Live Membership Plans",
    plansSub: "Pricing, durations, and entitlements are loaded live from the server.",
    accountHeading: "Unified Account (Web & Android)",
    accountSub: "Sign in with the same Google account linked to the Android app to view and sync your membership.",
    compareHeading: "Free vs. ANASQOR PLUS",
    compareSub: "Core Islamic worship features always remain free for everyone.",
    paymentDisabled: "Online payment checkout is currently paused while gateway verification is finalized. No card details are collected here.",
    paymentEnabled: "Payment checkout is ready via the verified payment provider.",
    freeAlwaysNote: "Always Free",
    gatewayPendingBtn: "Coming Soon",
    checkoutBtn: "Upgrade Plan",
    lifetime: "Lifetime",
    daysUnit: "days",
    noExpiry: "Never expires",
    freeTierNote: "Permanent Free Tier",
    statusLabels: {
      active: "Active PLUS",
      free: "Free",
      expired: "Expired",
      revoked: "Revoked",
      disabled: "Account Disabled"
    },
    syncFreeNote: "Cloud backup sync is reserved for ANASQOR PLUS members across devices.",
    syncEmptyNote: "Your ANASQOR PLUS membership is active. Sync from the Android app to see your snapshot here.",
    googleSignIn: "Continue with Google",
    authConfigWarning: "Google sign-in is not configured. Check Firebase Authentication and authorized domains.",
    reloadPlans: "Reload plans ↻", loadingPlans: "Loading plans…", googleIntro: "Use the same Google account linked to the ANASQOR Android app to view your membership and unified sync status.",
    googleNote: "No separate website password is created. Authentication is handled by Google and Firebase.",
    refreshStatus: "Refresh status ↻", signOut: "Sign out", expiryLabel: "Expiration date", remainingSource: "Remaining / source",
    syncTitle: "Cloud snapshot of your latest reading and Khatmah", refreshSync: "Refresh ↻",
    featureHeader: "Feature", freeHeader: "Free", plusHeader: "ANASQOR PLUS",
    compareRows: [
      ["Uthmani Quran, accessible tafsir and audio recitations", "100% free", "100% free"],
      ["Adhkar, prayer times, Qibla, Tasbih and Hijri calendar", "100% free", "100% free"],
      ["Secure cloud sync and backup across your devices", "—", "Included"],
      ["Additional fonts (Amiri/Kufi) and app icons", "Basic", "Full"],
      ["Floating Adhkar overlay styles", "8 styles", "All 30 styles"],
      ["Custom recurring reminders", "Up to 2", "Unlimited (up to 100)"],
      ["Extended Khatmah analytics and supporter badge", "—", "Included"]
    ],
    footerHome: "Home", footerPrivacy: "Privacy policy", footerTv: "TV edition"
  }
};

let currentLang = detectInitialLang();
let cachedPlansPayload = null;
let auth = null;
let currentUser = null;

function detectInitialLang() {
  try {
    const requested = new URLSearchParams(window.location.search).get("lang");
    if (requested && SUPPORTED_LANGS[requested]) return requested;
  } catch (_) {}
  try {
    const saved = localStorage.getItem("noor-site-lang");
    if (saved && SUPPORTED_LANGS[saved]) return saved;
  } catch (_) {}
  const nav = (navigator.language || "ar").slice(0, 2).toLowerCase();
  return nav === "en" ? "en" : "ar";
}

function t() {
  return currentLang === "en" ? COPY.en : COPY.ar;
}

function applyTheme(theme) {
  const value = theme === "warm" ? "warm" : "dark";
  document.documentElement.setAttribute("data-theme", value);
  try { localStorage.setItem("noor_theme", value); } catch (_) {}
  const btn = $("plus-theme-toggle");
  if (btn) btn.textContent = value === "dark" ? t().themeDark : t().themeWarm;
}

function applyLanguage(lang) {
  currentLang = lang === "en" ? "en" : "ar";
  document.documentElement.lang = currentLang;
  document.documentElement.dir = currentLang === "en" ? "ltr" : "rtl";
  try { localStorage.setItem("noor-site-lang", currentLang); } catch (_) {}
  const c = t();
  document.title = c.pageTitle;
  $("nav-brand-name").textContent = c.brand;
  $("nav-back-home").textContent = c.backHome;
  $("plus-lang-toggle").textContent = c.langBtn;
  $("hero-eyebrow").textContent = c.eyebrow;
  $("hero-title").textContent = c.title;
  $("hero-subtitle").textContent = c.subtitle;
  $("plans-heading").textContent = c.plansHeading;
  $("plans-subheading").textContent = c.plansSub;
  $("account-heading").textContent = c.accountHeading;
  $("account-subheading").textContent = c.accountSub;
  const googleButton = $("google-signin-btn");
  if (googleButton) googleButton.querySelector("[data-google-label]").textContent = c.googleSignIn;
  const configWarning = $("auth-config-warning");
  if (configWarning) configWarning.textContent = c.authConfigWarning;
  $("compare-heading").textContent = c.compareHeading;
  $("compare-subheading").textContent = c.compareSub;
  const setText = (id, value) => { const el = $(id); if (el) el.textContent = value; };
  setText("reload-plans-btn", c.reloadPlans);
  setText("google-auth-intro", c.googleIntro);
  setText("google-auth-note", c.googleNote);
  setText("refresh-me-btn", c.refreshStatus);
  setText("signout-btn", c.signOut);
  setText("meta-expiry-label", c.expiryLabel);
  setText("meta-days-label", c.remainingSource);
  setText("sync-title", c.syncTitle);
  setText("refresh-sync-btn", c.refreshSync);
  setText("th-feature", c.featureHeader);
  setText("th-free", c.freeHeader);
  setText("th-plus", c.plusHeader);
  setText("footer-home", c.footerHome);
  setText("footer-privacy", c.footerPrivacy);
  setText("footer-tv", c.footerTv);
  const comparisonBody = $("compare-tbody");
  if (comparisonBody) {
    comparisonBody.replaceChildren();
    c.compareRows.forEach(row => {
      const tr = document.createElement("tr");
      row.forEach(value => {
        const td = document.createElement("td");
        td.textContent = value;
        tr.append(td);
      });
      comparisonBody.append(tr);
    });
  }
  applyTheme(document.documentElement.getAttribute("data-theme") || "dark");
  if (cachedPaymentGateway) renderPaymentBanner(cachedPaymentGateway);
  if (cachedPlansPayload) renderPlans(cachedPlansPayload);
}

function showFeedback(message, tone = "info") {
  const box = $("auth-feedback");
  if (!box) return;
  if (!message) {
    box.hidden = true;
    box.textContent = "";
    return;
  }
  box.hidden = false;
  box.className = "notice-banner" + (tone === "error" ? " notice-error" : tone === "ok" ? " notice-ok" : "");
  box.textContent = message;
}

let cachedPaymentGateway = null;
function renderPaymentBanner(gateway) {
  cachedPaymentGateway = gateway || null;
  const banner = $("payment-readiness-text");
  if (!banner) return;
  const enabled = Boolean(gateway?.enabled);
  const label = currentLang === "en" ? "Payment Status:" : "حالة بوابة الدفع:";
  const msg = enabled ? t().paymentEnabled : t().paymentDisabled;
  banner.replaceChildren();
  const strong = document.createElement("strong");
  strong.textContent = label + " ";
  banner.append(strong, document.createTextNode(msg));
}

function localizedFeatureLabel(item) {
  if (typeof item === "string" || typeof item === "number") return String(item).trim();
  if (Array.isArray(item)) return item.map(localizedFeatureLabel).filter(Boolean).join(" · ");
  if (!item || typeof item !== "object") return "";

  const keys = currentLang === "en"
    ? ["titleEn", "labelEn", "nameEn", "descriptionEn", "textEn", "featureEn", "en", "english",
       "title", "label", "name", "description", "text", "value", "displayName"]
    : ["titleAr", "labelAr", "nameAr", "descriptionAr", "textAr", "featureAr", "ar", "arabic",
       "title", "label", "name", "description", "text", "value", "displayName"];

  for (const key of keys) {
    const value = item[key];
    if (typeof value === "string" && value.trim()) return value.trim();
    if (value && typeof value === "object") {
      const nested = value[currentLang] || value.ar || value.en || value.title || value.label;
      if (typeof nested === "string" && nested.trim()) return nested.trim();
    }
  }

  for (const value of Object.values(item)) {
    if (typeof value === "string" && value.trim()) return value.trim();
    if (value && typeof value === "object") {
      const nested = value[currentLang] || value.ar || value.en || value.title || value.label;
      if (typeof nested === "string" && nested.trim()) return nested.trim();
    }
  }
  return "";
}

function renderPlans(payload) {
  cachedPlansPayload = payload;
  renderPaymentBanner(payload?.paymentGateway);
  const grid = $("plans-grid");
  if (!grid) return;
  const plans = Array.isArray(payload?.plans) ? payload.plans : [];
  const gatewayEnabled = Boolean(payload?.paymentGateway?.enabled);

  if (!plans.length) {
    grid.innerHTML = `<div class="plan-card"><p>${currentLang === "en" ? "No plans found." : "لم يتم العثور على باقات حالياً."}</p></div>`;
    return;
  }

  grid.replaceChildren();
  plans.forEach(plan => {
    const card = document.createElement("article");
    card.className = "plan-card" + (plan.code === "yearly" ? " highlighted" : "");

    const badgeText = currentLang === "en" ? (plan.badgeEn || plan.badgeAr) : (plan.badgeAr || plan.badgeEn);
    if (badgeText) {
      const badge = document.createElement("span");
      badge.className = "plan-badge";
      badge.textContent = String(badgeText);
      card.append(badge);
    }

    const title = document.createElement("h3");
    title.style.margin = "0";
    title.style.fontSize = "1.15rem";
    const rawPlanName = currentLang === "en" ? (plan.nameEn || plan.nameAr) : (plan.nameAr || plan.nameEn);
    title.textContent = String(rawPlanName || "")
      .replaceAll("نُور الأَبَد بلس", "أَنْسَقُور بلس")
      .replaceAll("Noor Al-Abad Plus", "ANASQOR PLUS");
    card.append(title);

    const price = document.createElement("div");
    price.className = "plan-price";
    const cents = Number(plan.priceCents || 0);
    price.textContent = cents <= 0
      ? (currentLang === "en" ? "Free" : "مجاني")
      : `$${(cents / 100).toFixed(2)} ${plan.currency || "USD"}`;
    card.append(price);

    const dur = document.createElement("div");
    dur.className = "plan-duration";
    dur.textContent = plan.code === "free"
      ? t().freeAlwaysNote
      : plan.durationDays == null
        ? t().lifetime
        : `${plan.durationDays} ${t().daysUnit}`;
    card.append(dur);

    const list = document.createElement("ul");
    list.className = "plan-features";
    const features = Array.isArray(plan.features) ? plan.features : [];
    features.forEach(item => {
      const label = localizedFeatureLabel(item)
        .replaceAll("نُور الأَبَد بلس", "أَنْسَقُور بلس")
        .replaceAll("Noor Al-Abad Plus", "ANASQOR PLUS")
        .replaceAll("نُور الأَبَد", "أَنْسَقُور")
        .replaceAll("Noor Al-Abad", "ANASQOR");
      if (!label) return;
      const li = document.createElement("li");
      li.textContent = label;
      list.append(li);
    });
    card.append(list);

    if (plan.code !== "free") {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "btn " + (gatewayEnabled ? "btn-accent" : "");
      btn.textContent = gatewayEnabled ? t().checkoutBtn : t().gatewayPendingBtn;
      btn.addEventListener("click", () => handlePlanAction(plan.code));
      card.append(btn);
    }

    grid.append(card);
  });
}

async function loadPlans() {
  try {
    const res = await fetch("/api/plans", { headers: { Accept: "application/json" }, cache: "no-store" });
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || "Failed to load plans");
    renderPlans(data);
    if (currentUser) await refreshMembershipStatus();
  } catch (err) {
    renderPaymentBanner({ enabled: false, notice: t().paymentDisabled });
    $("plans-grid").innerHTML = `<div class="plan-card"><p>${err.message || "تعذر تحميل الباقات حالياً."}</p></div>`;
  }
}

async function handlePlanAction(planId) {
  if (!currentUser) {
    showFeedback(currentLang === "en" ? "Please sign in first." : "سجّل الدخول أولاً للمتابعة.", "info");
    $("auth-email")?.focus();
    return;
  }
  try {
    const token = await currentUser.getIdToken();
    const res = await fetch("/api/payments/checkout", {
      method: "POST",
      headers: {
        Authorization: "Bearer " + token,
        "Content-Type": "application/json",
        Accept: "application/json"
      },
      body: JSON.stringify({ planId })
    });
    const payload = await res.json().catch(() => ({}));
    showFeedback(payload.message || payload.error || t().paymentDisabled, res.ok ? "ok" : "info");
  } catch (err) {
    showFeedback(err.message || t().paymentDisabled, "error");
  }
}

async function refreshMembershipStatus() {
  if (!currentUser) return;
  try {
    const token = await currentUser.getIdToken();
    const res = await fetch("/api/membership/me", {
      headers: { Authorization: "Bearer " + token, Accept: "application/json" },
      cache: "no-store"
    });
    const payload = await res.json().catch(() => ({}));
    if (!res.ok) {
      renderDisabledOrErrorMembership(payload);
      return;
    }
    renderMemberSnapshot(payload);
    if (payload.membership?.isPlus) {
      await loadCloudSyncSnapshot(token);
    } else {
      $("sync-status-note").textContent = t().syncFreeNote;
    }
  } catch (err) {
    showFeedback(err.message || "تعذر جلب حالة العضوية من الخادم.", "error");
  }
}

function renderDisabledOrErrorMembership(payload) {
  $("membership-plan-label").textContent = "ANASQOR";
  const pill = $("membership-status-pill");
  pill.className = "status-pill danger";
  pill.textContent = payload?.code === "ACCOUNT_DISABLED" ? t().statusLabels.disabled : (payload?.error || "Error");
  $("membership-expiry-display").textContent = "—";
  $("membership-source-display").textContent = payload?.message || "—";
  $("entitlements-chips").replaceChildren();
  $("sync-status-note").textContent = payload?.message || "—";
}

function renderMemberSnapshot(payload) {
  const m = payload.membership || {};
  const ent = payload.entitlements || {};
  const labels = t().statusLabels;
  const matchedPlan = cachedPlansPayload?.plans?.find(plan => plan.code === m.planCode);
  const planLabel = currentLang === "en"
    ? (matchedPlan?.nameEn || m.planCode || "Free")
    : (matchedPlan?.nameAr || m.planCode || "المجانية");
  $("membership-plan-label").textContent = String(planLabel)
    .replaceAll("نُور الأَبَد بلس", "أَنْسَقُور بلس")
    .replaceAll("Noor Al-Abad Plus", "ANASQOR PLUS");
  const pill = $("membership-status-pill");
  const status = m.effectiveStatus || "free";
  pill.className = "status-pill" + (m.isPlus ? " ok" : (status === "revoked" || status === "expired" || status === "disabled" ? " danger" : ""));
  pill.textContent = labels[status] || status;

  $("membership-expiry-display").textContent = m.expiresAt
    ? new Intl.DateTimeFormat(currentLang === "en" ? "en" : "ar", { dateStyle: "medium" }).format(new Date(m.expiresAt))
    : (m.planCode === "lifetime" ? t().noExpiry : t().freeTierNote);

  $("membership-source-display").textContent = m.isPlus && m.remainingDays != null
    ? `${m.remainingDays} ${t().daysUnit} · ${m.source || "server"}`
    : (m.source || "server");

  const chips = $("entitlements-chips");
  chips.replaceChildren();
  const entries = currentLang === "en"
    ? [
        ["Core Worship 100% Free", true],
        ["Cloud Sync", Boolean(ent.cloudBackupSync)],
        ["All 30 Floating Styles", Number(ent.maxFloatingOverlayStyles) >= 30],
        ["Fonts & Icons", Boolean(ent.premiumTypographyAndIcons)],
        ["Custom Reminders: " + (ent.maxCustomReminders || 2), true]
      ]
    : [
        ["العبادات مجانية 100%", true],
        ["المزامنة السحابية", Boolean(ent.cloudBackupSync)],
        ["جميع أنماط النافذة العائمة (30)", Number(ent.maxFloatingOverlayStyles) >= 30],
        ["الخطوط والأيقونات الحصرية", Boolean(ent.premiumTypographyAndIcons)],
        ["التذكيرات: حتى " + (ent.maxCustomReminders || 2), true]
      ];
  entries.forEach(([label, active]) => {
    const chip = document.createElement("span");
    chip.className = "entitlement-chip" + (active ? " active" : "");
    chip.textContent = (active ? "✓ " : "• ") + label;
    chips.append(chip);
  });
}

async function loadCloudSyncSnapshot(token) {
  try {
    const res = await fetch("/api/membership/sync", {
      headers: { Authorization: "Bearer " + token, Accept: "application/json" },
      cache: "no-store"
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      $("sync-status-note").textContent = data.error || data.message || t().syncFreeNote;
      return;
    }
    if (!data.snapshot) {
      $("sync-status-note").textContent = t().syncEmptyNote;
      return;
    }
    const s = data.snapshot;
    const surah = s.lastReadSurahId ? `${s.lastReadSurahId}:${s.lastReadAyahNumber || 1}` : "—";
    const updated = data.updatedAt ? new Intl.DateTimeFormat(currentLang === "en" ? "en" : "ar", { dateStyle: "short", timeStyle: "short" }).format(new Date(data.updatedAt)) : "—";
    $("sync-status-note").textContent = currentLang === "en"
      ? `Last Surah/Ayah: ${surah} · Khatmah Days: ${s.khatmahTargetDays || 30} · Dhikr Count: ${s.dhikrLifetimeCount || 0} · Updated: ${updated}`
      : `آخر قراءة: سورة ${surah} · هدف الختمة: ${s.khatmahTargetDays || 30} يوماً · إجمالي الذكر: ${s.dhikrLifetimeCount || 0} · آخر حفظ: ${updated}`;
  } catch (err) {
    $("sync-status-note").textContent = err.message || "—";
  }
}

function friendlyGoogleError(err) {
  const code = String(err?.code || "");
  if (code.includes("auth/unauthorized-domain")) {
    return currentLang === "en"
      ? "This preview domain is not authorized in Firebase Authentication."
      : "نطاق المعاينة غير مضاف إلى النطاقات المصرح بها في Firebase Authentication.";
  }
  if (code.includes("auth/popup-closed-by-user")) {
    return currentLang === "en" ? "Google sign-in was closed before completion." : "أُغلقت نافذة تسجيل الدخول قبل اكتماله.";
  }
  if (code.includes("auth/account-exists-with-different-credential")) {
    return currentLang === "en" ? "This email is already linked to another sign-in method." : "هذا البريد مرتبط بطريقة تسجيل دخول أخرى.";
  }
  return err?.message || (currentLang === "en" ? "Google sign-in failed." : "تعذر تسجيل الدخول باستخدام Google.");
}

async function startGoogleSignIn() {
  const button = $("google-signin-btn");
  if (!auth || !firebaseConfigured) {
    showFeedback(t().authConfigWarning, "error");
    return;
  }
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });
  button.disabled = true;
  showFeedback("");
  try {
    const useRedirect = /Android|iPhone|iPad|iPod/i.test(navigator.userAgent)
      || window.matchMedia("(max-width: 760px)").matches;
    if (useRedirect) {
      await signInWithRedirect(auth, provider);
      return;
    }
    await signInWithPopup(auth, provider);
  } catch (err) {
    const code = String(err?.code || "");
    if (code.includes("auth/popup-blocked") || code.includes("auth/operation-not-supported-in-this-environment")) {
      try {
        await signInWithRedirect(auth, provider);
        return;
      } catch (redirectError) {
        showFeedback(friendlyGoogleError(redirectError), "error");
      }
    } else {
      showFeedback(friendlyGoogleError(err), "error");
    }
  } finally {
    button.disabled = false;
  }
}

async function initFirebase() {
  if (!firebaseConfigured) {
    $("auth-config-warning").hidden = false;
    $("google-signin-btn").disabled = true;
    return;
  }
  const app = initializeApp(firebaseConfig);
  auth = getAuth(app);
  try {
    await getRedirectResult(auth);
  } catch (err) {
    showFeedback(friendlyGoogleError(err), "error");
  }
  onAuthStateChanged(auth, async user => {
    currentUser = user;
    $("auth-guest-panel").hidden = Boolean(user);
    $("auth-member-panel").hidden = !user;
    if (user) {
      $("member-email-display").textContent = user.email || user.displayName || "ANASQOR";
      $("member-uid-display").textContent = "UID: " + user.uid;
      showFeedback("");
      await refreshMembershipStatus();
    }
  });
}

$("google-signin-btn")?.addEventListener("click", startGoogleSignIn);

$("signout-btn")?.addEventListener("click", async () => {
  if (auth) await signOut(auth);
});
$("refresh-me-btn")?.addEventListener("click", refreshMembershipStatus);
$("refresh-sync-btn")?.addEventListener("click", async () => {
  if (!currentUser) return;
  const token = await currentUser.getIdToken();
  await loadCloudSyncSnapshot(token);
});
$("reload-plans-btn")?.addEventListener("click", loadPlans);
$("plus-lang-toggle")?.addEventListener("click", () => applyLanguage(currentLang === "ar" ? "en" : "ar"));
$("plus-theme-toggle")?.addEventListener("click", () => {
  const cur = document.documentElement.getAttribute("data-theme") || "dark";
  applyTheme(cur === "dark" ? "warm" : "dark");
});

let savedTheme = "dark";
try { savedTheme = localStorage.getItem("noor_theme") || "dark"; } catch (_) {}
applyLanguage(currentLang);
applyTheme(savedTheme);
initFirebase();
loadPlans();
