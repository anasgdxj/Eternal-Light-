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
      title: "سَكِينَة — ضوء المحراب للقرآن والذِّكر",
      description: "سكينة مساحة إيمانية تجمع القرآن والأذكار ومواقيت الصلاة والقبلة في تجربة هادئة تتبدل ألوانها مع إيقاع اليوم.",
      skip: "تجاوز إلى المحتوى", brand: "سَكِينَة", brandTagline: "ضوء المحراب",
      menuOpen: "فتح القائمة", menuClose: "إغلاق القائمة", navLabel: "التنقل الرئيسي",
      navMushaf: "القرآن", navPrayer: "المواقيت والقبلة", navWird: "الأذكار والورد", navFeedback: "آراء القرّاء", navTools: "أدوات الموقع", navDownload: "التطبيق قيد التجهيز",
      feedbackEyebrow: "من قرّائنا", feedbackTitleFirst: "تجربتك تُعيننا،", feedbackTitleSecond: "ورأيك يُحسّنها.",
      feedbackDescription: "نعرض الأرقام المعتمدة فقط، ونراجع التقييمات قبل نشرها.",
      feedbackMetricsLabel: "إحصاءات الموقع", feedbackDownloadsLabel: "تنزيلات الموقع", feedbackAverageLabel: "متوسط التقييم", feedbackCountLabel: "تقييم معتمد",
      feedbackFormTitle: "شاركنا انطباعك", feedbackNameLabel: "الاسم أو اللقب · اختياري", feedbackNamePlaceholder: "اسم أو لقب",
      feedbackRatingLabel: "تقييمك للتجربة", feedbackStarOne: "نجمة واحدة", feedbackStarTwo: "نجمتان", feedbackStarThree: "ثلاث نجوم", feedbackStarFour: "أربع نجوم", feedbackStarFive: "خمس نجوم",
      feedbackCommentLabel: "تعليقك · من 12 إلى 400 حرف", feedbackCommentPlaceholder: "اكتب انطباعك أو اقتراحك...",
      feedbackSubmit: "إرسال التقييم", feedbackNote: "لن يظهر تقييمك للعامة إلا بعد مراجعته واعتماده.",
      feedbackSuccess: "وصل تقييمك، وسيظهر بعد المراجعة.", feedbackError: "تعذر إرسال التقييم الآن. حاول مرة أخرى لاحقاً.",
      feedbackLoadError: "تعذر تحميل الإحصاءات حالياً.", feedbackNoReviews: "لا توجد تقييمات منشورة بعد.", feedbackGuest: "قارئ", feedbackSending: "جارٍ الإرسال...",
      heroEyebrow: "ضَوْءُ المِحْرَاب · مَساحةٌ للقلب", heroTitleFirst: "حين يهدأ كل شيء،", heroTitleSecond: "يبدأ القُرب.",
      heroDescription: "القرآن الكريم، والأذكار اليومية، ومواقيت الصلاة والقبلة؛ في تجربة متوازنة تترك لكل شيء مكانه، ولكل لحظة هدوءها.",
      heroDownload: "التطبيق قيد التجهيز", heroExplore: "اكتشف عوالم سكينة", heroNote: "القرآن · الأذكار · المواقيت",
      heroCaption: "تصوّر واجهة لعالم سكينة · نموذج أولي",
      mushafEyebrow: "عالم القرآن", mushafTitleFirst: "آياتٌ تتلوها،", mushafTitleSecond: "ومعنى يرافقك.",
      mushafDescription: "اقرأ القرآن بالرسم العثماني، وانتقل إلى التلاوة أو التفسير من موضع القراءة، من دون أن تتشتت بين صفحات متفرقة.",
      detailOneLabel: "النص", detailOneTitle: "الرسم العثماني", detailOneText: "نص المصحف مع ترتيب السور والآيات.",
      detailTwoLabel: "الصوت", detailTwoTitle: "التلاوات", detailTwoText: "استمع إلى التلاوة وتابع الآيات أثناء القراءة.",
      detailThreeLabel: "المعنى", detailThreeTitle: "التفسير", detailThreeText: "ارجع إلى التفسير الميسّر عند الحاجة.",
      sourceIntro: "مصادر المحتوى:",
      prayerEyebrow: "عالم الوقت والاتجاه", prayerTitleFirst: "وقتٌ تعرفه،", prayerTitleSecond: "وقِبلةٌ تهتدي إليها.",
      prayerDescription: "تابع مواقيت الصلاة، واعرف اتجاه القبلة بحسب موقعك عند منح الإذن. المعلومة في مكانها، من دون أن تطغى على مساحة القراءة.",
      prayerCaption: "من داخل التطبيق · المواقيت والقبلة",
      wirdEyebrow: "عالم الأذكار", wirdTitle: "ذِكرٌ يرافق تفاصيل يومك.", wirdDescription: "أذكارك اليومية ومتابعة وردك في مساحة خفيفة تترك للذكر حضوره.",
      wirdOneLabel: "الذكر", wirdOneTitle: "أذكار الصباح والمساء", wirdOneText: "ارجع إلى أذكار يومك في موضع واحد.",
      wirdTwoLabel: "التأمل", wirdTwoTitle: "أسماء الله الحسنى", wirdTwoText: "تصفّح الأسماء ومعانيها.",
      wirdThreeLabel: "المتابعة", wirdThreeTitle: "الختمة والورد", wirdThreeText: "تابع تقدّم قراءتك وخطتك اليومية.",
      toolsEyebrow: "من المتصفح مباشرة", toolsTitle: "أدواتٌ تصل إليها بلا تثبيت.", toolsCta: "استعراض أدوات الموقع",
      downloadEyebrow: "ضوء المحراب · سكينة", downloadTitleFirst: "اجعل للسكينة", downloadTitleSecond: "موعداً في يومك.",
      downloadDescription: "تجربة متوازنة للقرآن والذكر والمواقيت، تُهيّأ لتكون رفيق يومك دون تشتيت.",
      downloadButton: "التطبيق قيد التجهيز", downloadNote: "سنعلن عن التنزيل بعد اكتمال الاختبار واعتماد الإصدار.",
      footerTagline: "ضوء المحراب · مساحة للقرآن والذكر.", footerPrivacy: "الخصوصية", footerTV: "نسخة الشاشات",
      footerTelegram: "قناة تيليغرام", footerTop: "العودة إلى الأعلى ↑", footerCredit: "تطوير anasgdxj",
      heroImageAlt: "واجهة الختمة ومتابعة الورد داخل التطبيق",
      prayerImageAlt: "شاشة المواقيت والقبلة من داخل التطبيق",
      languageLabel: "Switch to English"
    },
    en: {
      title: "SAKINA — Sanctuary Light for Quran and remembrance",
      description: "A calm, Arabic-first space for Quran, daily adhkar, prayer times and Qibla, shaped by the rhythm of the day.",
      skip: "Skip to content", brand: "SAKINA", brandTagline: "SANCTUARY LIGHT",
      menuOpen: "Open menu", menuClose: "Close menu", navLabel: "Main navigation",
      navMushaf: "Quran", navPrayer: "Prayer times", navWird: "Adhkar & daily wird", navFeedback: "Reader reviews", navTools: "Web tools", navDownload: "In preparation",
      feedbackEyebrow: "From our readers", feedbackTitleFirst: "Your experience helps,",
      feedbackTitleSecond: "your feedback improves it.",
      feedbackDescription: "Only verified figures are shown. Reviews are moderated before publication.",
      feedbackMetricsLabel: "Website statistics", feedbackDownloadsLabel: "Website downloads", feedbackAverageLabel: "Average rating", feedbackCountLabel: "Approved ratings",
      feedbackFormTitle: "Share your experience", feedbackNameLabel: "Name or nickname · optional", feedbackNamePlaceholder: "Name or nickname",
      feedbackRatingLabel: "Rate your experience", feedbackStarOne: "One star", feedbackStarTwo: "Two stars", feedbackStarThree: "Three stars", feedbackStarFour: "Four stars", feedbackStarFive: "Five stars",
      feedbackCommentLabel: "Your comment · 12 to 400 characters", feedbackCommentPlaceholder: "Share a brief comment or suggestion...",
      feedbackSubmit: "Submit review", feedbackNote: "Your review will appear publicly only after moderation.",
      feedbackSuccess: "Your review was received and will appear after moderation.", feedbackError: "Your review could not be sent. Please try again later.",
      feedbackLoadError: "Statistics are temporarily unavailable.", feedbackNoReviews: "No published reviews yet.", feedbackGuest: "Reader", feedbackSending: "Sending...",
      heroEyebrow: "SANCTUARY LIGHT · A SPACE FOR THE HEART", heroTitleFirst: "When the world grows quiet,", heroTitleSecond: "the heart draws near.",
      heroDescription: "Quran, daily remembrance, prayer times and Qibla in a considered experience that gives every moment room to breathe.",
      heroDownload: "In preparation", heroExplore: "Explore Sakina", heroNote: "Quran · Adhkar · Prayer times",
      heroCaption: "A first visual concept for the Sakina experience",
      mushafEyebrow: "THE QURAN", mushafTitleFirst: "Verses to return to,", mushafTitleSecond: "meaning to carry with you.",
      mushafDescription: "Read the Quran in Uthmani script, then reach recitation or tafsir from your reading flow without moving between unrelated pages.",
      detailOneLabel: "TEXT", detailOneTitle: "Uthmani script", detailOneText: "Quran text arranged by surah and ayah.",
      detailTwoLabel: "AUDIO", detailTwoTitle: "Recitations", detailTwoText: "Listen and follow the ayat as you read.",
      detailThreeLabel: "MEANING", detailThreeTitle: "Tafsir", detailThreeText: "Open the concise tafsir when you need it.",
      sourceIntro: "Content sources:",
      prayerEyebrow: "TIME AND DIRECTION", prayerTitleFirst: "Know the time,", prayerTitleSecond: "find your direction.",
      prayerDescription: "Check prayer times and find the Qibla direction using your location when permission is granted. Useful information, without taking over the reading space.",
      prayerCaption: "Inside the app · Prayer times and Qibla",
      wirdEyebrow: "DAILY REMEMBRANCE", wirdTitle: "A remembrance for every part of your day.", wirdDescription: "Your daily adhkar and reading rhythm in a quiet, focused space.",
      wirdOneLabel: "REMEMBRANCE", wirdOneTitle: "Morning and evening adhkar", wirdOneText: "Return to your daily adhkar in one place.",
      wirdTwoLabel: "REFLECTION", wirdTwoTitle: "The Beautiful Names", wirdTwoText: "Explore the names and their meanings.",
      wirdThreeLabel: "PROGRESS", wirdThreeTitle: "Khatmah and wird", wirdThreeText: "Keep track of your reading plan and progress.",
      toolsEyebrow: "Available in your browser", toolsTitle: "Useful tools, without installing the app.", toolsCta: "Explore all tools",
      downloadEyebrow: "SANCTUARY LIGHT · SAKINA", downloadTitleFirst: "Make room for calm", downloadTitleSecond: "in your everyday.",
      downloadDescription: "A considered companion for Quran, remembrance and prayer times, built to be present without distraction.",
      downloadButton: "In preparation", downloadNote: "We will announce downloads after testing and release approval.",
      footerTagline: "Sanctuary Light · A calm space for Quran and remembrance.", footerPrivacy: "Privacy", footerTV: "TV edition",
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
    document.querySelectorAll("[data-i18n-placeholder]").forEach((node) => {
      const key = node.getAttribute("data-i18n-placeholder");
      if (Object.prototype.hasOwnProperty.call(strings, key)) node.setAttribute("placeholder", strings[key]);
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
    try {
      localStorage.setItem("noor-site-lang", language);
      localStorage.setItem("ansit-site-language", language);
    } catch (_) {}
  }

  let initialLanguage = "ar";
  try {
    const requested = new URLSearchParams(window.location.search).get("lang");
    const saved = localStorage.getItem("noor-site-lang") || localStorage.getItem("ansit-site-language");
    const preferred = requested === "ar" || requested === "en" ? requested : saved;
    if (preferred === "ar" || preferred === "en") initialLanguage = preferred;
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

  const feedbackForm = document.getElementById("feedback-form");
  const feedbackStatus = document.getElementById("feedback-status");
  const feedbackSubmit = document.getElementById("feedback-submit");
  const feedbackCopy = () => copy[root.lang === "en" ? "en" : "ar"];
  const numberFormat = value => new Intl.NumberFormat(root.lang === "en" ? "en" : "ar").format(value);

  function renderApprovedReviews(items) {
    const list = document.getElementById("feedback-reviews");
    if (!list) return;
    list.replaceChildren();
    const reviews = Array.isArray(items) ? items.slice(0, 2) : [];
    if (!reviews.length) {
      const empty = document.createElement("p");
      empty.className = "feedback-empty";
      empty.textContent = feedbackCopy().feedbackNoReviews;
      list.append(empty);
      return;
    }
    reviews.forEach(review => {
      const article = document.createElement("article");
      article.className = "feedback-quote";
      const heading = document.createElement("div");
      heading.className = "feedback-quote-heading";
      const author = document.createElement("strong");
      const reviewerName = String(review.name || "").trim();
      const legacyBrandName = /(?:أَنْسَقُور|أنسقور|ANASQOR|نُور الأَبَد|نور الأبد)/i.test(reviewerName);
      author.textContent = !reviewerName || legacyBrandName ? feedbackCopy().feedbackGuest : reviewerName;
      const score = document.createElement("span");
      const rating = Math.max(1, Math.min(5, Number(review.rating) || 0));
      score.textContent = "★".repeat(rating);
      score.setAttribute("aria-label", numberFormat(rating) + " / 5");
      heading.append(author, score);
      const comment = document.createElement("p");
      comment.textContent = String(review.comment || "");
      article.append(heading, comment);
      list.append(article);
    });
  }

  async function loadFeedback() {
    try {
      const response = await fetch("/api/site-stats", { headers: { Accept: "application/json" }, credentials: "same-origin" });
      if (!response.ok) throw new Error("stats unavailable");
      const data = await response.json();
      const downloads = document.getElementById("feedback-downloads");
      const average = document.getElementById("feedback-average");
      const count = document.getElementById("feedback-count");
      if (downloads) downloads.textContent = data.downloads == null ? "—" : numberFormat(data.downloads);
      if (average) average.textContent = data.ratingAverage == null ? "—" : Number(data.ratingAverage).toFixed(1);
      if (count) count.textContent = numberFormat(Number(data.ratingCount) || 0);
      renderApprovedReviews(data.reviews);
    } catch (_) {
      if (feedbackStatus) feedbackStatus.textContent = feedbackCopy().feedbackLoadError;
    }
  }
  loadFeedback();

  feedbackForm?.addEventListener("submit", async event => {
    event.preventDefault();
    const values = new FormData(feedbackForm);
    const rating = Number(values.get("rating"));
    const comment = String(values.get("comment") || "").trim();
    if (!Number.isInteger(rating) || rating < 1 || rating > 5 || comment.length < 12 || comment.length > 400) {
      if (feedbackStatus) feedbackStatus.textContent = feedbackCopy().feedbackError;
      return;
    }
    if (feedbackSubmit) {
      feedbackSubmit.disabled = true;
      feedbackSubmit.textContent = feedbackCopy().feedbackSending;
    }
    if (feedbackStatus) feedbackStatus.textContent = "";
    try {
      const response = await fetch("/api/reviews", {
        method: "POST",
        credentials: "same-origin",
        headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify({
          name: String(values.get("name") || "").trim(),
          rating,
          comment,
          company: String(values.get("company") || "")
        })
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok || result.ok !== true) throw new Error("review submission failed");
      feedbackForm.reset();
      if (feedbackStatus) feedbackStatus.textContent = feedbackCopy().feedbackSuccess;
    } catch (_) {
      if (feedbackStatus) feedbackStatus.textContent = feedbackCopy().feedbackError;
    } finally {
      if (feedbackSubmit) {
        feedbackSubmit.disabled = false;
        feedbackSubmit.textContent = feedbackCopy().feedbackSubmit;
      }
    }
  });
})();