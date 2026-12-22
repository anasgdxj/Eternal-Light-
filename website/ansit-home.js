(() => {
  "use strict";

  const root = document.documentElement;
  const header = document.getElementById("site-header");
  const nav = document.getElementById("site-nav");
  const menuToggle = document.getElementById("menu-toggle");
  const languageToggle = document.getElementById("language-toggle");
  const year = document.getElementById("current-year");
  const reducedMotion = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches ?? false;

  const copy = {
    ar: {
      title: "أَنْصِتْ — اقرأ على مهل، وأصغِ لما يُتلى",
      description: "أنصتْ: تطبيق للقرآن يجمع المصحف بالرسم العثماني والتلاوات الصوتية والتفسير والأذكار ومواقيت الصلاة والقبلة.",
      skip: "تجاوز إلى المحتوى", brand: "أَنْصِتْ",
      menuOpen: "فتح القائمة", menuClose: "إغلاق القائمة", navLabel: "التنقل الرئيسي",
      navMushaf: "المصحف", navPrayer: "المواقيت والقبلة", navWird: "الورد اليومي", navTools: "أدوات الموقع", navDownload: "تنزيل التطبيق",
      heroEyebrow: "مَساحةٌ للقرآنِ والذِّكر", heroTitleFirst: "اقرأ على مهلٍ،", heroTitleSecond: "وأصغِ لما يُتلى.",
      heroDescription: "المصحف بالرسم العثماني، والتلاوات الصوتية، والتفسير، والأذكار اليومية؛ في تطبيق يجمع ما تحتاجه ويترك للقراءة مساحتها.",
      heroDownload: "تنزيل تطبيق Android", heroExplore: "تعرّف على المصحف", heroNote: "قراءة · تلاوة · تفسير · ذِكر",
      heroCaption: "من داخل التطبيق · متابعة الختمة والورد",
      mushafEyebrow: "المصحف", mushafTitleFirst: "النصّ أمامك،", mushafTitleSecond: "والصوت قريب.",
      mushafDescription: "اقرأ القرآن بالرسم العثماني، وانتقل إلى التلاوة أو التفسير من موضع القراءة، من دون أن تتشتت بين صفحات متفرقة.",
      detailOneLabel: "النص", detailOneTitle: "الرسم العثماني", detailOneText: "نص المصحف مع ترتيب السور والآيات.",
      detailTwoLabel: "الصوت", detailTwoTitle: "التلاوات", detailTwoText: "استمع إلى التلاوة وتابع الآيات أثناء القراءة.",
      detailThreeLabel: "المعنى", detailThreeTitle: "التفسير", detailThreeText: "ارجع إلى التفسير الميسّر عند الحاجة.",
      sourceIntro: "مصادر المحتوى:",
      prayerEyebrow: "حين تحتاج إلى معرفة الوقت والاتجاه", prayerTitleFirst: "مواقيتُ الصلاة،", prayerTitleSecond: "واتجاهُ القبلة.",
      prayerDescription: "تابع مواقيت الصلاة، واعرف اتجاه القبلة بحسب موقعك عند منح الإذن. المعلومة في مكانها، من دون أن تطغى على مساحة القراءة.",
      prayerCaption: "من داخل التطبيق · المواقيت والقبلة",
      wirdEyebrow: "ما يرافق قراءتك", wirdTitle: "للورد امتدادٌ في يومك.", wirdDescription: "مساحات إضافية للذكر والمتابعة، تبقى قريبة حين تحتاج إليها.",
      wirdOneLabel: "الذكر", wirdOneTitle: "أذكار الصباح والمساء", wirdOneText: "ارجع إلى أذكار يومك في موضع واحد.",
      wirdTwoLabel: "التأمل", wirdTwoTitle: "أسماء الله الحسنى", wirdTwoText: "تصفّح الأسماء ومعانيها.",
      wirdThreeLabel: "المتابعة", wirdThreeTitle: "الختمة والورد", wirdThreeText: "تابع تقدّم قراءتك وخطتك اليومية.",
      toolsEyebrow: "من المتصفح مباشرة", toolsTitle: "أدواتٌ تصل إليها بلا تثبيت.",
      toolPrayer: "مواقيت الصلاة", toolQibla: "اتجاه القبلة", toolTasbih: "المسبحة الإلكترونية", toolVerses: "آيات للمشاركة",
      downloadEyebrow: "أنصتْ · للقرآن والذكر", downloadTitleFirst: "ابدأ من آية،", downloadTitleSecond: "واترك لها وقتًا.",
      downloadDescription: "افتح المصحف، اختر ما تقرأ، ودع التلاوة ترافقك حين تريد.",
      downloadButton: "تنزيل تطبيق Android", downloadNote: "ملف تثبيت Android · APK",
      footerTagline: "مساحة للقراءة والذكر، بهدوء.", footerPrivacy: "الخصوصية", footerTV: "نسخة الشاشات",
      footerTelegram: "قناة تيليغرام", footerTop: "العودة إلى الأعلى ↑", footerCredit: "تطوير anasgdxj",
      heroImageAlt: "واجهة الختمة ومتابعة الورد داخل التطبيق",
      prayerImageAlt: "شاشة المواقيت والقبلة من داخل التطبيق",
      languageLabel: "Switch to English"
    },
    en: {
      title: "ANSIT — Read at your pace, listen with care",
      description: "ANSIT brings the Uthmani Quran text, recitations, tafsir, daily adhkar, prayer times and Qibla together in one focused app.",
      skip: "Skip to content", brand: "ANSIT",
      menuOpen: "Open menu", menuClose: "Close menu", navLabel: "Main navigation",
      navMushaf: "Quran", navPrayer: "Prayer & Qibla", navWird: "Daily wird", navTools: "Web tools", navDownload: "Get the app",
      heroEyebrow: "A quieter space for Quran and remembrance", heroTitleFirst: "Read at your pace,", heroTitleSecond: "listen with care.",
      heroDescription: "Uthmani Quran text, audio recitations, tafsir and daily adhkar—brought together while leaving room for the reading itself.",
      heroDownload: "Get the Android app", heroExplore: "Explore the Quran", heroNote: "Reading · Recitation · Tafsir · Remembrance",
      heroCaption: "Inside the app · Khatmah and reading progress",
      mushafEyebrow: "The Quran", mushafTitleFirst: "The text before you,", mushafTitleSecond: "the recitation close by.",
      mushafDescription: "Read the Quran in Uthmani script, then reach recitation or tafsir from your reading flow without moving between unrelated pages.",
      detailOneLabel: "TEXT", detailOneTitle: "Uthmani script", detailOneText: "Quran text arranged by surah and ayah.",
      detailTwoLabel: "AUDIO", detailTwoTitle: "Recitations", detailTwoText: "Listen and follow the ayat as you read.",
      detailThreeLabel: "MEANING", detailThreeTitle: "Tafsir", detailThreeText: "Open the concise tafsir when you need it.",
      sourceIntro: "Content sources:",
      prayerEyebrow: "When you need the time and direction", prayerTitleFirst: "Prayer times,", prayerTitleSecond: "and the Qibla.",
      prayerDescription: "Check prayer times and find the Qibla direction using your location when permission is granted. Useful information, without taking over the reading space.",
      prayerCaption: "Inside the app · Prayer times and Qibla",
      wirdEyebrow: "What accompanies your reading", wirdTitle: "Keep your daily wird close.", wirdDescription: "Spaces for remembrance and progress, ready when you need them.",
      wirdOneLabel: "REMEMBRANCE", wirdOneTitle: "Morning and evening adhkar", wirdOneText: "Return to your daily adhkar in one place.",
      wirdTwoLabel: "REFLECTION", wirdTwoTitle: "The Beautiful Names", wirdTwoText: "Explore the names and their meanings.",
      wirdThreeLabel: "PROGRESS", wirdThreeTitle: "Khatmah and wird", wirdThreeText: "Keep track of your reading plan and progress.",
      toolsEyebrow: "Available in your browser", toolsTitle: "Useful tools, without installing the app.",
      toolPrayer: "Prayer times", toolQibla: "Qibla direction", toolTasbih: "Digital tasbih", toolVerses: "Shareable ayat",
      downloadEyebrow: "ANSIT · Quran and remembrance", downloadTitleFirst: "Begin with an ayah,", downloadTitleSecond: "and give it time.",
      downloadDescription: "Open the Quran, choose what to read, and let recitation accompany you when you wish.",
      downloadButton: "Get the Android app", downloadNote: "Android installer · APK",
      footerTagline: "A calm space for reading and remembrance.", footerPrivacy: "Privacy", footerTV: "TV edition",
      footerTelegram: "Telegram channel", footerTop: "Back to top ↑", footerCredit: "Made by anasgdxj",
      heroImageAlt: "The app's khatmah and reading progress screen",
      prayerImageAlt: "The app's prayer times and Qibla screen",
      languageLabel: "التبديل إلى العربية"
    }
  };

  function applyLanguage(lang) {
    const language = lang === "en" ? "en" : "ar";
    const strings = copy[language];
    root.lang = language;
    root.dir = language === "ar" ? "rtl" : "ltr";
    root.dataset.lang = language;
    const menuIsOpen = menuToggle?.getAttribute("aria-expanded") === "true";
    menuToggle?.setAttribute("aria-label", strings[menuIsOpen ? "menuClose" : "menuOpen"]);

    document.querySelectorAll("[data-i18n]").forEach((node) => {
      const key = node.getAttribute("data-i18n");
      if (Object.prototype.hasOwnProperty.call(strings, key)) node.textContent = strings[key];
    });
    document.querySelectorAll("[data-i18n-aria]").forEach((node) => {
      const key = node.getAttribute("data-i18n-aria");
      if (Object.prototype.hasOwnProperty.call(strings, key)) node.setAttribute("aria-label", strings[key]);
    });
    const heroImage = document.querySelector(".hero-visual img");
    const prayerImage = document.querySelector(".prayer-visual img");
    if (heroImage) heroImage.alt = strings.heroImageAlt;
    if (prayerImage) prayerImage.alt = strings.prayerImageAlt;

    document.title = strings.title;
    const description = document.querySelector('meta[name="description"]');
    const ogTitle = document.querySelector('meta[property="og:title"]');
    const ogDescription = document.querySelector('meta[property="og:description"]');
    const ogLocale = document.querySelector('meta[property="og:locale"]');
    if (description) description.setAttribute("content", strings.description);
    if (ogTitle) ogTitle.setAttribute("content", strings.title);
    if (ogDescription) ogDescription.setAttribute("content", strings.description);
    if (ogLocale) ogLocale.setAttribute("content", language === "ar" ? "ar_AR" : "en_US");

    if (languageToggle) {
      languageToggle.textContent = language === "ar" ? "EN" : "ع";
      languageToggle.setAttribute("aria-label", strings.languageLabel);
      languageToggle.setAttribute("aria-pressed", String(language === "en"));
    }
    try { localStorage.setItem("ansit-site-language", language); } catch (_) {}
  }

  let initialLanguage = "ar";
  try {
    const saved = localStorage.getItem("ansit-site-language");
    if (saved === "ar" || saved === "en") initialLanguage = saved;
  } catch (_) {}
  applyLanguage(initialLanguage);

  languageToggle?.addEventListener("click", () => {
    applyLanguage(root.lang === "ar" ? "en" : "ar");
  });

  menuToggle?.addEventListener("click", () => {
    const expanded = menuToggle.getAttribute("aria-expanded") !== "true";
    menuToggle.setAttribute("aria-expanded", String(expanded));
    menuToggle.setAttribute("aria-label", expanded ? copy[root.lang].menuClose : copy[root.lang].menuOpen);
    nav?.classList.toggle("is-open", expanded);
    header?.classList.toggle("menu-open", expanded);
  });
  nav?.querySelectorAll("a").forEach((link) => {
    link.addEventListener("click", () => {
      menuToggle?.setAttribute("aria-expanded", "false");
      menuToggle?.setAttribute("aria-label", copy[root.lang].menuOpen);
      nav?.classList.remove("is-open");
      header?.classList.remove("menu-open");
    });
  });

  if (year) year.textContent = String(new Date().getFullYear());

  const progress = document.createElement("div");
  progress.className = "scroll-progress";
  progress.setAttribute("role", "progressbar");
  progress.setAttribute("aria-label", "Page scroll progress");
  progress.setAttribute("aria-valuemin", "0");
  progress.setAttribute("aria-valuemax", "100");
  const fill = document.createElement("span");
  progress.append(fill);
  document.body.append(progress);

  const navLinks = [...(nav?.querySelectorAll('a[href^="#"]') || [])];
  const navTargets = navLinks.map(link => document.querySelector(link.getAttribute("href"))).filter(Boolean);

  if (!reducedMotion && "IntersectionObserver" in window) {
    const revealItems = [...document.querySelectorAll(".reveal")];
    revealItems.forEach((item, index) => item.style.setProperty("--reveal-delay", `${(index % 4) * 80}ms`));
    const revealObserver = new IntersectionObserver((entries, observer) => {
      entries.forEach(entry => {
        if (!entry.isIntersecting) return;
        entry.target.setAttribute("data-revealed", "true");
        observer.unobserve(entry.target);
      });
    }, { threshold: 0.12, rootMargin: "0px 0px -7% 0px" });
    revealItems.forEach(item => revealObserver.observe(item));
    root.classList.add("motion-ready");
  } else {
    document.querySelectorAll(".reveal").forEach(item => item.setAttribute("data-revealed", "true"));
  }

  if ("IntersectionObserver" in window && navTargets.length) {
    const activeObserver = new IntersectionObserver((entries) => {
      const active = entries
        .filter(entry => entry.isIntersecting)
        .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
      if (!active) return;
      navLinks.forEach(link => {
        if (link.getAttribute("href") === "#" + active.target.id) link.setAttribute("aria-current", "location");
        else link.removeAttribute("aria-current");
      });
    }, { rootMargin: "-28% 0px -62% 0px", threshold: [0, 0.15, 0.35, 0.6] });
    navTargets.forEach(target => activeObserver.observe(target));
  }

  let lastScrollY = window.scrollY;
  let scrollFrame = 0;
  function updateScrollState() {
    scrollFrame = 0;
    const maxScroll = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    const percent = Math.min(1, Math.max(0, window.scrollY / maxScroll));
    fill.style.transformOrigin = root.dir === "rtl" ? "right center" : "left center";
    fill.style.transform = "scaleX(" + percent + ")";
    progress.setAttribute("aria-valuenow", String(Math.round(percent * 100)));

    const currentY = window.scrollY;
    if (header && !header.classList.contains("menu-open")) {
      if (currentY < 96 || currentY < lastScrollY - 4) header.classList.remove("is-hidden");
      else if (currentY > lastScrollY + 8 && currentY > 128) header.classList.add("is-hidden");
    }
    lastScrollY = currentY;
  }
  window.addEventListener("scroll", () => {
    if (scrollFrame) return;
    scrollFrame = requestAnimationFrame(updateScrollState);
  }, { passive: true });
  window.addEventListener("resize", updateScrollState, { passive: true });
  updateScrollState();
})();