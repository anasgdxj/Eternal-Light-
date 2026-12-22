import { firebaseConfig, firebaseConfigured } from "../firebase-config.js";

const $ = id => document.getElementById(id);

const SUPPORTED_LANGS = { ar: "rtl", en: "ltr" };
const COPY = {
  ar: {
    brand: "أَنْسَقُور",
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
    accountSub: "سجّل بحساب Google نفسه المستخدم في تطبيق Android لعرض حالة عضويتك ومزامنة بياناتك.",
    googleSignIn: "المتابعة باستخدام Google",
    googleSignInLoading: "جارٍ فتح حساب Google...",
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
    syncEmptyNote: "عضويتك PLUS مفعّلة. استخدم تطبيق الأندرويد لمزامنة تقدمك السحابي وسيظهر آخر ملخص هنا."
  },
  en: {
    brand: "ANASQOR",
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
    accountSub: "Sign in with the same Google account used in the Android app to view membership and sync your data.",
    googleSignIn: "Continue with Google",
    googleSignInLoading: "Opening Google sign-in...",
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
    syncEmptyNote: "Your ANASQOR PLUS membership is active. Sync from the Android app to see your snapshot here."
  }
};

let currentLang = detectInitialLang();
let cachedPlansPayload = null;
let auth = null;
let firebaseSdk = null;
let firebaseInitPromise = null;
let currentUser = null;

function detectInitialLang() {
  try {
    const saved = localStorage.getItem("noor-site-lang");
    if (saved && SUPPORTED_LANGS[saved]) return saved;
  } catch (_) {}
  const nav = (navigator.language || "ar").slice(0, 2).toLowerCase();
  return nav === "ar" || nav === "ur" ? "ar" : (nav === "en" ? "en" : "ar");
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
  const googleLabel = $("google-signin-label");
  if (googleLabel) googleLabel.textContent = c.googleSignIn;
  $("compare-heading").textContent = c.compareHeading;
  $("compare-subheading").textContent = c.compareSub;
  applyTheme(document.documentElement.getAttribute("data-theme") || "dark");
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

function renderPaymentBanner(gateway) {
  const banner = $("payment-readiness-text");
  if (!banner) return;
  const enabled = Boolean(gateway?.enabled);
  const label = currentLang === "en" ? "Payment Status:" : "حالة بوابة الدفع:";
  const msg = enabled ? t().paymentEnabled : (gateway?.notice || t().paymentDisabled);
  banner.replaceChildren();
  const strong = document.createElement("strong");
  strong.textContent = label + " ";
  banner.append(strong, document.createTextNode(msg));
}

function brandPlanLabel(value) {
  return String(value ?? "")
    .replaceAll("نُور الأَبَد بلس", "أَنْسَقُور بلس")
    .replaceAll("نُور الأَبَد", "أَنْسَقُور")
    .replaceAll("نور الأبد", "أَنْسَقُور")
    .replaceAll("Noor Al-Abad Plus", "ANASQOR PLUS")
    .replaceAll("Noor Al-Abad", "ANASQOR");
}

function renderPlans(payload) {
  cachedPlansPayload = payload;
  renderPaymentBanner(payload?.paymentGateway);
  const grid = $("plans-grid");
  if (!grid) return;
  const plans = Array.isArray(payload?.plans) ? payload.plans : [];
  const gatewayEnabled = Boolean(payload?.paymentGateway?.enabled);

  if (!plans.length) {
    const card = document.createElement("article");
    card.className = "plan-card";
    const message = document.createElement("p");
    message.textContent = currentLang === "en" ? "No plans found." : "لم يتم العثور على باقات حالياً.";
    card.append(message);
    grid.replaceChildren(card);
    return;
  }

  grid.replaceChildren();
  plans.forEach(plan => {
    const planCode = String(plan?.code || plan?.id || "");
    const card = document.createElement("article");
    card.className = "plan-card" + (planCode === "yearly" ? " highlighted" : "");

    const badgeText = currentLang === "en"
      ? (plan.badgeEn || plan.badgeText || plan.badgeAr)
      : (plan.badgeAr || plan.badgeText || plan.badgeEn);
    if (badgeText) {
      const badge = document.createElement("span");
      badge.className = "plan-badge";
      badge.textContent = brandPlanLabel(badgeText);
      card.append(badge);
    }

    const title = document.createElement("h3");
    title.style.margin = "0";
    title.style.fontSize = "1.15rem";
    title.textContent = brandPlanLabel(
      currentLang === "en" ? (plan.nameEn || plan.nameAr) : (plan.nameAr || plan.nameEn)
    );
    card.append(title);

    const price = document.createElement("div");
    price.className = "plan-price";
    const cents = Number(plan.priceCents || 0);
    price.textContent = cents <= 0
      ? (currentLang === "en" ? "Free" : "مجاني")
      : `$${(cents / 100).toFixed(2)} ${plan.currency || "USD"}`;
    card.append(price);

    const duration = document.createElement("div");
    duration.className = "plan-duration";
    duration.textContent = planCode === "free"
      ? t().freeAlwaysNote
      : planCode === "lifetime" || plan.durationDays == null
        ? t().lifetime
        : `${plan.durationDays} ${t().daysUnit}`;
    card.append(duration);

    const list = document.createElement("ul");
    list.className = "plan-features";
    const features = Array.isArray(plan.features) ? plan.features : [];
    features.forEach(item => {
      const li = document.createElement("li");
      const featureLabel = item && typeof item === "object"
        ? currentLang === "en"
          ? (item.titleEn || item.titleAr || item.labelEn || item.labelAr || item.key)
          : (item.titleAr || item.titleEn || item.labelAr || item.labelEn || item.key)
        : item;
      li.textContent = brandPlanLabel(featureLabel);
      list.append(li);
    });
    card.append(list);

    if (planCode !== "free") {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "btn " + (gatewayEnabled ? "btn-accent" : "");
      button.textContent = gatewayEnabled ? t().checkoutBtn : t().gatewayPendingBtn;
      button.disabled = !gatewayEnabled;
      button.setAttribute("aria-disabled", String(!gatewayEnabled));
      button.addEventListener("click", () => handlePlanAction(planCode));
      card.append(button);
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
  } catch (err) {
    renderPaymentBanner({ enabled: false, notice: t().paymentDisabled });
    const grid = $("plans-grid");
    if (grid) {
      const card = document.createElement("article");
      card.className = "plan-card";
      const message = document.createElement("p");
      message.textContent = String(err?.message || "تعذر تحميل الباقات حالياً.").slice(0, 240);
      card.append(message);
      grid.replaceChildren(card);
    }
  }
}

async function handlePlanAction(planCode) {
  if (!cachedPlansPayload?.paymentGateway?.enabled) {
    showFeedback(t().paymentDisabled, "info");
    return;
  }
  if (!currentUser) {
    showFeedback(currentLang === "en" ? "Please sign in first." : "سجّل الدخول أولاً للمتابعة.", "info");
    $("google-signin-btn")?.focus();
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
      body: JSON.stringify({ planCode })
    });
    const payload = await res.json().catch(() => ({}));
    showFeedback(payload.message || payload.error || t().paymentDisabled, res.ok ? "ok" : "info");
  } catch (error) {
    showFeedback(error.message || t().paymentDisabled, "error");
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
  $("membership-plan-label").textContent = currentLang === "en" ? (m.planNameEn || "Free") : (m.planNameAr || "المجانية");
  const pill = $("membership-status-pill");
  const status = m.effectiveStatus || "free";
  pill.className = "status-pill" + (m.isPlus ? " ok" : (status === "revoked" || status === "expired" || status === "disabled" ? " danger" : ""));
  pill.textContent = labels[status] || status;

  $("membership-expiry-display").textContent = m.expiresAt
    ? new Intl.DateTimeFormat(currentLang === "en" ? "en" : "ar", { dateStyle: "medium" }).format(new Date(m.expiresAt))
    : (m.planId === "lifetime" ? t().noExpiry : t().freeTierNote);

  $("membership-source-display").textContent = m.isPlus && m.daysRemaining != null
    ? `${m.daysRemaining} ${t().daysUnit} · ${m.source || "server"}`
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
      $("sync-status-note").textContent = data.message || t().syncFreeNote;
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

function friendlyGoogleAuthError(err) {
  const code = String(err?.code || "");
  if (code.includes("auth/unauthorized-domain")) {
    return currentLang === "en"
      ? "This website domain is not authorized in Firebase Authentication."
      : "نطاق الموقع غير مضاف إلى النطاقات المصرّح بها في Firebase Authentication.";
  }
  if (code.includes("auth/operation-not-allowed")) {
    return currentLang === "en"
      ? "Google sign-in is not enabled for this Firebase project."
      : "تسجيل الدخول عبر Google غير مفعّل في مشروع Firebase.";
  }
  if (code.includes("auth/popup-closed-by-user")) {
    return currentLang === "en" ? "Google sign-in was cancelled." : "تم إلغاء تسجيل الدخول عبر Google.";
  }
  if (code.includes("auth/network-request-failed")) {
    return currentLang === "en" ? "Network error. Check your connection and try again." : "تعذّر الاتصال بالشبكة. تحقق من الاتصال وحاول مجدداً.";
  }
  return err?.message || (currentLang === "en" ? "Google sign-in failed." : "تعذّر تسجيل الدخول عبر Google.");
}

async function initFirebase() {
  if (!firebaseConfigured) {
    const warning = $("auth-config-warning");
    if (warning) warning.hidden = false;
    return null;
  }
  if (auth) return auth;
  if (firebaseInitPromise) return firebaseInitPromise;

  firebaseInitPromise = (async () => {
    // Keep the sizeable Firebase SDK off the initial PLUS render. It is fetched
    // only when the account panel approaches the viewport or the user submits auth.
    const [appModule, authModule] = await Promise.all([
      import("https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js"),
      import("https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js")
    ]);
    firebaseSdk = authModule;
    const app = appModule.initializeApp(firebaseConfig);
    auth = authModule.getAuth(app);
    authModule.onAuthStateChanged(auth, async user => {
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
    try {
      await authModule.getRedirectResult(auth);
    } catch (error) {
      showFeedback(friendlyGoogleAuthError(error), "error");
    }
    return auth;
  })().catch(error => {
    firebaseInitPromise = null;
    console.error("Firebase account initialization failed.", error);
    showFeedback(currentLang === "en"
      ? "Account services could not be loaded. Please try again."
      : "تعذر تحميل خدمة الحساب. حاول مرة أخرى.", "error");
    return null;
  });

  return firebaseInitPromise;
}

function scheduleFirebaseInit() {
  const target = $("account-heading")?.closest("section")
    || $("auth-guest-panel")?.closest("section")
    || $("auth-guest-panel");
  if (!target || !("IntersectionObserver" in window)) {
    void initFirebase();
    return;
  }
  const observer = new IntersectionObserver(entries => {
    if (entries.some(entry => entry.isIntersecting)) {
      observer.disconnect();
      void initFirebase();
    }
  }, { rootMargin: "180px 0px" });
  observer.observe(target);
}

$("google-signin-btn")?.addEventListener("click", async () => {
  const button = $("google-signin-btn");
  const label = $("google-signin-label");
  await initFirebase();
  if (!auth || !firebaseSdk) return;

  button.disabled = true;
  if (label) label.textContent = t().googleSignInLoading;
  showFeedback("");
  try {
    const provider = new firebaseSdk.GoogleAuthProvider();
    provider.setCustomParameters({ prompt: "select_account" });
    try {
      await firebaseSdk.signInWithPopup(auth, provider);
    } catch (error) {
      const code = String(error?.code || "");
      if (code.includes("auth/popup-blocked") || code.includes("auth/operation-not-supported-in-this-environment")) {
        await firebaseSdk.signInWithRedirect(auth, provider);
        return;
      }
      throw error;
    }
  } catch (error) {
    showFeedback(friendlyGoogleAuthError(error), "error");
  } finally {
    button.disabled = false;
    if (label) label.textContent = t().googleSignIn;
  }
});

$("signout-btn")?.addEventListener("click", async () => {
  await initFirebase();
  if (auth && firebaseSdk) await firebaseSdk.signOut(auth);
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
scheduleFirebaseInit();
loadPlans();
