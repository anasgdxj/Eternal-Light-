import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import {
  getAuth,
  onAuthStateChanged,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signOut
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import { firebaseConfig, firebaseConfigured } from "../firebase-config.js";

const $ = id => document.getElementById(id);

const SUPPORTED_LANGS = { ar: "rtl", en: "ltr" };
const COPY = {
  ar: {
    brand: "نُور الأَبَد",
    backHome: "العودة للموقع",
    langBtn: "EN / العربية",
    themeDark: "المظهر الدافئ",
    themeWarm: "الوضع الداكن",
    eyebrow: "القرآن والأذكار مجاناً للجميع · حساب واحد للموقع والتطبيق",
    title: "نُور الأَبَد بلس",
    subtitle: "تبقى عباداتك اليومية من مصحف عثماني وتفسير وتلاوات وأذكار ومواقيت صلاة مجانية 100% بلا إعلانات. تمنحك عضوية PLUS مزايا التخصيص المتقدم والمزامنة السحابية عبر أجهزتك ودعم استمرارية التطوير.",
    plansHeading: "باقات العضوية المباشرة",
    plansSub: "تُجلب الأسعار والمزايا مباشرة من قاعدة بيانات المنظومة.",
    accountHeading: "حسابك الموحد (الموقع والتطبيق)",
    accountSub: "استخدم حساب Google نفسه في الموقع وتطبيق Android لمزامنة عضويتك.",
    compareHeading: "مقارنة المجاني مع نُور الأَبَد بلس",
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
    syncFreeNote: "المزامنة السحابية متاحة لأعضاء نُور الأَبَد بلس لحفظ التقدم والختمة عبر الأجهزة.",
    syncEmptyNote: "عضويتك PLUS مفعّلة. استخدم تطبيق الأندرويد لمزامنة تقدمك السحابي وسيظهر آخر ملخص هنا.",
    navPlans: "العضويات", navBenefits: "المزايا", navAccount: "حسابي",
    heroPlans: "اكتشف العضويات", heroBenefits: "استكشف المزايا",
    assuranceFree: "العبادات الأساسية مجانية دائماً", assuranceAccount: "حساب Google موحّد",
    assuranceSync: "مزامنة بين أجهزتك",
    trustCore: "لا نحجب القرآن أو الأذكار خلف اشتراك", trustSecure: "دخول آمن عبر حساب Google",
    trustDevices: "حساب واحد للموقع وتطبيق Android", paymentLabel: "حالة بوابة الدفع",
    reloadPlans: "تحديث الخطط", benefitsKicker: "تجربة أكثر خصوصية",
    benefitsHeading: "مزايا صُمّمت لترافق يومك",
    benefitsSubheading: "تفاصيل عملية تجعل استخدامك أكثر اتصالاً ومرونة.",
    accountKicker: "مساحتك الخاصة", googleTitle: "دخولك يبدأ من Google",
    googleCopy: "حساب واحد موحّد بين الموقع والتطبيق، دون كلمات مرور إضافية.",
    googleSignIn: "المتابعة باستخدام Google", googleSigningIn: "جارٍ الاتصال بـ Google…",
    googlePrivacy: "لن نطلب كلمة مرور Google. يمكنك تسجيل الخروج في أي وقت.",
    memberPlanCaption: "عضويتك الحالية", compareKicker: "وضوح من البداية",
    compareNote: "نور بلس اختيار لدعم التطوير والاستفادة من أدوات إضافية؛ لا يتوقف المحتوى التعبدي الأساسي على الاشتراك.",
    plansFootnote: "لا يتم تحصيل أي مبلغ ما لم تكن بوابة الدفع مفعّلة ويُعرض تأكيد واضح قبل المتابعة.",
    footerNote: "مزايا إضافية، مع بقاء النور متاحاً للجميع.",
    footerHome: "الرئيسية", footerPrivacy: "سياسة الخصوصية", footerTv: "نسخة التلفاز"
  },
  en: {
    brand: "Noor Al-Abad",
    backHome: "Back to Home",
    langBtn: "العربية / EN",
    themeDark: "Warm Mode",
    themeWarm: "Dark Mode",
    eyebrow: "Quran & Adhkar 100% Free Forever · One Account Across Web & Android",
    title: "Noor Al-Abad Plus",
    subtitle: "Your daily Quran, Tafsir, recitations, Adhkar, and prayer times stay 100% free with zero ads. Noor Al-Abad Plus unlocks cloud sync across devices, extra typography/icons, all floating overlay themes, and unlimited custom reminders.",
    plansHeading: "Live Membership Plans",
    plansSub: "Pricing, durations, and entitlements are loaded live from the server.",
    accountHeading: "Unified Account (Web & Android)",
    accountSub: "Use the same Google account on the website and Android app to sync your verified membership.",
    compareHeading: "Free vs. Noor Al-Abad Plus",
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
    syncFreeNote: "Cloud backup sync is reserved for Noor Al-Abad Plus members across devices.",
    syncEmptyNote: "Your Noor Al-Abad Plus membership is active. Sync from the Android app to see your snapshot here.",
    navPlans: "Membership", navBenefits: "Benefits", navAccount: "My account",
    heroPlans: "Explore memberships", heroBenefits: "Explore benefits",
    assuranceFree: "Core worship tools always stay free", assuranceAccount: "One Google account",
    assuranceSync: "Sync across your devices",
    trustCore: "Quran and Adhkar are never paywalled", trustSecure: "Secure Google account sign-in",
    trustDevices: "One account for web and Android", paymentLabel: "Payment gateway status",
    reloadPlans: "Refresh plans", benefitsKicker: "A MORE PERSONAL EXPERIENCE",
    benefitsHeading: "Thoughtful features for your day",
    benefitsSubheading: "Practical upgrades that make your experience more connected and flexible.",
    accountKicker: "YOUR PRIVATE SPACE", googleTitle: "Your account begins with Google",
    googleCopy: "One account across the website and app, with no extra password to remember.",
    googleSignIn: "Continue with Google", googleSigningIn: "Connecting to Google…",
    googlePrivacy: "We never ask for your Google password. You can sign out at any time.",
    memberPlanCaption: "YOUR MEMBERSHIP", compareKicker: "CLEAR BY DESIGN",
    compareNote: "Noor Plus is an optional way to support development and unlock extra tools. Core worship content never depends on a subscription.",
    plansFootnote: "No payment is collected unless checkout is enabled and a clear confirmation is shown before proceeding.",
    footerNote: "More possibilities, while the essentials remain open to everyone.",
    footerHome: "Home", footerPrivacy: "Privacy", footerTv: "TV Edition"
  }
};

let currentLang = detectInitialLang();
let cachedPlansPayload = null;
let auth = null;
let googleProvider = null;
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
  return "ar";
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
  const themeColor = document.querySelector('meta[name="theme-color"]');
  if (themeColor) themeColor.content = value === "dark" ? "#08142B" : "#F3EEE3";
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
  $("compare-heading").textContent = c.compareHeading;
  $("compare-subheading").textContent = c.compareSub;
  const localized = {
    "nav-plans": c.navPlans, "nav-benefits": c.navBenefits, "nav-account": c.navAccount,
    "hero-plans-link": c.heroPlans, "hero-benefits-link": c.heroBenefits,
    "assurance-free": c.assuranceFree, "assurance-account": c.assuranceAccount,
    "assurance-sync": c.assuranceSync, "trust-core": c.trustCore, "trust-secure": c.trustSecure,
    "trust-devices": c.trustDevices, "payment-label": c.paymentLabel,
    "reload-plans-label": c.reloadPlans, "benefits-kicker": c.benefitsKicker,
    "benefits-heading": c.benefitsHeading, "benefits-subheading": c.benefitsSubheading,
    "account-kicker": c.accountKicker, "google-title": c.googleTitle, "google-copy": c.googleCopy,
    "google-signin-label": c.googleSignIn, "google-privacy": c.googlePrivacy,
    "member-plan-caption": c.memberPlanCaption, "compare-kicker": c.compareKicker,
    "compare-note": c.compareNote, "plans-footnote": c.plansFootnote,
    "footer-note": c.footerNote, "footer-home": c.footerHome,
    "footer-privacy": c.footerPrivacy, "footer-tv": c.footerTv
  };
  for (const [id, value] of Object.entries(localized)) {
    const node = $(id);
    if (node) node.textContent = value;
  }
  if (googleProvider) googleProvider.setCustomParameters({ prompt: "select_account" });
  if (auth) auth.languageCode = currentLang;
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
  box.className = "inline-notice" + (tone === "error" ? " error-notice" : tone === "ok" ? " success-notice" : "");
  box.textContent = message;
}

function renderPaymentBanner(gateway) {
  const banner = $("payment-readiness-text");
  if (!banner) return;
  const enabled = Boolean(gateway?.enabled);
  const label = $("payment-label");
  if (label) label.textContent = currentLang === "en" ? "Payment gateway status" : "حالة بوابة الدفع";
  banner.textContent = enabled ? t().paymentEnabled : (gateway?.notice || t().paymentDisabled);
}

function renderPlans(payload) {
  cachedPlansPayload = payload;
  renderPaymentBanner(payload?.paymentGateway);
  const grid = $("plans-grid");
  if (!grid) return;
  const plans = Array.isArray(payload?.plans) ? payload.plans : [];
  const gatewayEnabled = Boolean(payload?.paymentGateway?.enabled);

  if (!plans.length) {
    const empty = document.createElement("article");
    empty.className = "plan-card";
    const message = document.createElement("p");
    message.textContent = currentLang === "en" ? "No plans found." : "لم يتم العثور على باقات حالياً.";
    empty.append(message);
    grid.replaceChildren(empty);
    return;
  }

  grid.replaceChildren();
  plans.forEach(plan => {
    const card = document.createElement("article");
    card.className = "plan-card" + (plan.id === "yearly" ? " highlighted" : "");

    if (plan.badgeText) {
      const badge = document.createElement("span");
      badge.className = "plan-badge";
      badge.textContent = plan.badgeText;
      card.append(badge);
    }

    const title = document.createElement("h3");
    title.style.margin = "0";
    title.style.fontSize = "1.15rem";
    title.textContent = currentLang === "en" ? (plan.nameEn || plan.nameAr) : (plan.nameAr || plan.nameEn);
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
    dur.textContent = plan.id === "free"
      ? t().freeAlwaysNote
      : plan.durationDays == null
        ? t().lifetime
        : `${plan.durationDays} ${t().daysUnit}`;
    card.append(dur);

    const list = document.createElement("ul");
    list.className = "plan-features";
    const features = Array.isArray(plan.features) ? plan.features : [];
    features.forEach(item => {
      const li = document.createElement("li");
      const featureLabel = typeof item === "string"
        ? item
        : currentLang === "en"
          ? (item?.titleEn || item?.titleAr || item?.key || "")
          : (item?.titleAr || item?.titleEn || item?.key || "");
      li.textContent = String(featureLabel);
      list.append(li);
    });
    card.append(list);

    if (plan.id !== "free") {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "button plan-cta " + (gatewayEnabled ? "button-gold" : "button-outline");
      btn.textContent = gatewayEnabled ? t().checkoutBtn : t().gatewayPendingBtn;
      btn.setAttribute("aria-label", title.textContent + " — " + btn.textContent);
      btn.addEventListener("click", () => handlePlanAction(plan.id));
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
  } catch (err) {
    renderPaymentBanner({ enabled: false, notice: t().paymentDisabled });
    const grid = $("plans-grid");
    if (grid) {
      const card = document.createElement("article");
      card.className = "plan-card";
      const message = document.createElement("p");
      message.textContent = err.message || (currentLang === "en" ? "Plans are temporarily unavailable." : "تعذر تحميل الباقات حالياً.");
      card.append(message);
      grid.replaceChildren(card);
    }
  }
}

async function handlePlanAction(planId) {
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
  $("membership-plan-label").textContent = "Noor Al-Abad";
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

function friendlyAuthError(err) {
  const code = String(err?.code || "");
  const messages = {
    "auth/operation-not-allowed": ["Google sign-in is not enabled for this Firebase project yet.", "تسجيل الدخول عبر Google غير مفعّل بعد في إعدادات Firebase."],
    "auth/account-exists-with-different-credential": ["This email is linked to another sign-in method. Contact support to safely link the existing account.", "هذا البريد مرتبط بطريقة دخول قديمة. تواصل مع الدعم لربط الحساب الحالي بأمان."],
    "auth/popup-blocked": ["The sign-in window was blocked. Trying secure redirect sign-in.", "تم حظر نافذة الدخول. سنحوّلك إلى تسجيل الدخول الآمن."],
    "auth/popup-closed-by-user": ["Google sign-in was cancelled.", "تم إغلاق نافذة Google قبل اكتمال الدخول."],
    "auth/cancelled-popup-request": ["Another sign-in window is already open.", "توجد نافذة تسجيل دخول أخرى مفتوحة بالفعل."],
    "auth/network-request-failed": ["Connection failed. Check your internet and retry.", "تعذر الاتصال. تحقق من الإنترنت وحاول مجدداً."],
    "auth/too-many-requests": ["Too many attempts. Try again later.", "محاولات كثيرة. حاول مرة أخرى لاحقاً."]
  };
  if (code === "auth/unauthorized-domain") {
    const host = typeof window !== "undefined" ? window.location.hostname : "";
    return currentLang === "en"
      ? `This domain is not authorized in Firebase Authentication: ${host || "current website"}. Open Firebase Console → project noor-forever → Authentication → Settings → Authorized domains, then add this exact hostname.`
      : `هذا النطاق غير مصرّح به في Firebase Authentication: ${host || "الموقع الحالي"}. افتح مشروع noor-forever في Firebase Console ← Authentication ← Settings ← Authorized domains، ثم أضف اسم النطاق هذا كما هو.`;
  }
  const match = messages[code];
  return match ? match[currentLang === "en" ? 0 : 1] :
    (currentLang === "en" ? "Could not complete Google sign-in. Please retry." : "تعذر إكمال تسجيل الدخول عبر Google. حاول مجدداً.");
}

async function handleGoogleSignIn() {
  const button = $("google-signin-btn");
  const label = $("google-signin-label");
  if (!auth || !googleProvider || !button || button.disabled) return;
  button.disabled = true;
  if (label) label.textContent = t().googleSigningIn;
  showFeedback("");
  try {
    await signInWithPopup(auth, googleProvider);
  } catch (err) {
    const code = String(err?.code || "");
    if (code === "auth/popup-blocked" || code === "auth/operation-not-supported-in-this-environment") {
      try {
        await signInWithRedirect(auth, googleProvider);
        return;
      } catch (redirectError) {
        showFeedback(friendlyAuthError(redirectError), "error");
      }
    } else if (code !== "auth/popup-closed-by-user" && code !== "auth/cancelled-popup-request") {
      showFeedback(friendlyAuthError(err), "error");
    }
  } finally {
    button.disabled = false;
    if (label) label.textContent = t().googleSignIn;
  }
}

function initFirebase() {
  if (!firebaseConfigured) {
    $("auth-config-warning").hidden = false;
    $("google-signin-btn").disabled = true;
    return;
  }
  const app = initializeApp(firebaseConfig);
  auth = getAuth(app);
  auth.languageCode = currentLang;
  googleProvider = new GoogleAuthProvider();
  googleProvider.setCustomParameters({ prompt: "select_account" });
  getRedirectResult(auth).catch(error => {
    if (error?.code !== "auth/popup-closed-by-user") showFeedback(friendlyAuthError(error), "error");
  });
  onAuthStateChanged(auth, async user => {
    currentUser = user;
    $("auth-guest-panel").hidden = Boolean(user);
    $("auth-member-panel").hidden = !user;
    if (user) {
      $("member-email-display").textContent = user.email || user.displayName || "Noor Al-Abad";
      $("member-uid-display").textContent = "UID: " + user.uid;
      $("member-avatar").textContent = (user.displayName || user.email || "N").trim().charAt(0).toUpperCase();
      showFeedback("");
      await refreshMembershipStatus();
    }
  });
}

$("google-signin-btn")?.addEventListener("click", handleGoogleSignIn);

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
$("footer-year").textContent = String(new Date().getFullYear());

if ("IntersectionObserver" in window) {
  const revealObserver = new IntersectionObserver(entries => {
    for (const entry of entries) {
      if (entry.isIntersecting) {
        entry.target.classList.add("is-visible");
        revealObserver.unobserve(entry.target);
      }
    }
  }, { threshold: 0.12 });
  document.querySelectorAll("[data-reveal]").forEach(node => revealObserver.observe(node));
} else {
  document.querySelectorAll("[data-reveal]").forEach(node => node.classList.add("is-visible"));
}
