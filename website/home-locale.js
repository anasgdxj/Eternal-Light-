(() => {
  "use strict";

  const copy = {
    ar: {
      language: { label: "اختيار اللغة", menu: "اختر لغة الموقع" },
      nav: {
        dark: "الليل القدسي", warm: "أصيل دافئ", account: "حسابي", download: "تنزيل APK",
        tools: "الأدوات الحية", tv: "نسخة التلفاز", reviews: "آراء القرّاء"
      },
      hero: {
        eyebrow: "مجاني بالكامل · بلا إعلانات · Android & TV",
        description: "سكينة المصحف العثماني، والأذكار اليومية، ومواقيت الصلاة؛ في مساحة رقمية صُمّمت لتمنح المعنى متّسعاً، وتترك الضجيج خارجاً.",
        download: "تحميل مباشر (APK)", explore: "اكتشف الأدوات الحية",
        offline: "يعمل دون إنترنت", tv: "تجربة مخصصة للتلفاز", uthmani: "المصحف بالرسم العثماني",
        preview: "معاينة تفاعلية", mushaf: "المصحف", khatma: "الختمة", adhkar: "الأذكار",
        appDark: "الليل القدسي", appWarm: "أصيل دافئ"
      },
      sections: {
        toolsEyebrow: "مرصد العبادات · أدوات تعمل مباشرة",
        toolsTitle: "كل ما تحتاجه، في موضعٍ هادئ.",
        toolsIntro: "سبّح، وتابع مواقيت الصلاة، وتأمّل آية اليوم؛ دون حساب أو خطوات زائدة.",
        tasbihEyebrow: "وِردك بين يديك", tasbihTitle: "مسبحة النور",
        goal: "الهدف: ٣٣", goalLabel: "الهدف:", tap: "انقر للتسبيح", session: "إجمالي الجلسة:", saved: "يحفظ تلقائياً",
        reviewPlaceholder: "اكتب انطباعك أو اقتراحك باختصار…",
        tafsirText: "التفسير الميسر: فإن مع الضيق والشدة سعةً وفرجاً، إن مع الضيق والشدة سعةً وفرجاً.",
        ratingOne: "نجمة واحدة", ratingTwo: "نجمتان", ratingThree: "ثلاث نجوم", ratingFour: "أربع نجوم", ratingFive: "خمس نجوم",
        prayerEyebrow: "مرصد الوقت", prayerTitle: "قوس الشمس ومواقيت الصلاة",
        dayArc: "مسار النهار", nextPrayer: "الصلاة القادمة",
        nextAyah: "آية أخرى", copy: "نسخ", tafsir: "التفسير الميسّر", citySelect: "اختر المدينة",
        reviewPlaceholder: "اكتب انطباعك أو اقتراحك باختصار...",
        tafsirText: "التفسير الميسر: فإن مع الضيق والشدة سعةً وفرجاً، إن مع الضيق والشدة سعةً وفرجاً.",
        tvEyebrow: "نسخة الشاشات الكبيرة · Android TV",
        tvTitle: "نورٌ يمتدّ إلى مجلسك.",
        tvDescription: "واجهة أفقية صُمّمت للشاشات الكبيرة، مع تنقّل كامل بالريموت وقراءة مريحة من بعيد.",
        tvDownload: "تنزيل نسخة التلفاز (TV APK)", tvRemote: "ريموت التحكم",
        tvHint: "جرّب الأسهم أو زر OK", tvUse: "استخدم أزرار الريموت أو الأسهم للتنقّل",
        reviewsEyebrow: "من أهل التجربة", reviewsTitle: "كلمتك تترك أثراً.",
        reviewsDescription: "مشروع مستقل ومجاني بلا إعلانات. رأيك يساعد على تحسين التجربة للهاتف والتلفاز.",
        yourRating: "تقييمك للتطبيق:", publish: "نشر الرأي",
        average: "متوسط التقييم / 5", approved: "تقييم معتمد", downloads: "تنزيل APK من الموقع",
        approvedReviews: "آراء القرّاء المعتمدة", loading: "جارٍ تحميل الآراء…",
        noReviews: "لا توجد تقييمات معتمدة للعرض حالياً."
      },
      modal: {
        downloadEyebrow: "حزم تثبيت مباشرة · بلا إعلانات",
        downloadTitle: "تنزيل تطبيق نور الأبد", close: "إغلاق",
        phone: "نسخة الهواتف والأجهزة اللوحية", phoneInfo: "Android 7.0+ · حزمة APK مباشرة",
        tv: "نسخة الشاشات والتلفاز (TV)", tvInfo: "Android TV / Google TV · تحكم D-Pad",
        downloadApk: "تنزيل APK", downloadTv: "تنزيل TV",
        steps: "خطوات التثبيت السريعة:",
        step1: "١. افتح ملف APK بعد اكتمال التنزيل.",
        step2: "٢. فعّل خيار السماح بتثبيت التطبيقات من هذا المصدر عند الطلب.",
        privacy: "سياسة الخصوصية",
        privacyText: "تطبيق نور الأبد يحترم خصوصيتك: لا إعلانات، ولا جمع لبياناتك الشخصية أو موقعك لإرسالها إلى خوادم خارجية. تُحفظ تفضيلات القراءة والختمة والتسبيح محلياً على جهازك."
      },
      footer: {
        sources: "المصادر المعتمدة:", plus: "نور الأبد بلس", privacy: "سياسة الخصوصية",
        share: "مشاركة الموقع", developer: "تطوير"
      },
      cities: {
        damascus: "دمشق، سوريا", aleppo: "حلب، سوريا", makkah: "مكة المكرمة",
        madinah: "المدينة المنورة", cairo: "القاهرة، مصر", amman: "عمّان، الأردن",
        istanbul: "إسطنبول، تركيا"
      },
      prayers: {
        fajr: "الفجر", sunrise: "الشروق", dhuhr: "الظهر", asr: "العصر",
        maghrib: "المغرب", isha: "العشاء"
      },
      ayahs: {
        surah1: "سورة الشرح · الآيتان ٥–٦",
        tafsir1: "التفسير الميسّر: مع العسر يسر، ويؤكد الله تعالى أن الفرج يصاحب الشدة.",
        surah2: "سورة الرعد · الآية ٢٨",
        tafsir2: "التفسير الميسّر: ألا بذكر الله وطاعته تسكن القلوب وتطمئن.",
        surah3: "سورة الطلاق · الآية ٣",
        tafsir3: "التفسير الميسّر: من يتوكل على الله فهو كافيه، والله نافذ أمره.",
      },
      tvCards: {
        quran: "المصحف المتصل", quranDesc: "عرض صفحتين متقابلتين بالرسم العثماني بخط واضح للقراءة الجماعية.", quranBadge: "جاهز للقراءة",
        juz: "الأجزاء الثلاثون", juzDesc: "فهرس بصري سريع للانتقال بين الأجزاء والسور باستخدام الريموت.", juzBadge: "تنقّل سريع",
        recitations: "استوديو التلاوات", recitationsDesc: "تشغيل التلاوات مع عرض الآية المتلوّة على الشاشة.", recitationsBadge: "صوت نقي",
        adhkar: "أذكار الصباح", adhkarDesc: "شرائح أذكار متتابعة بتصميم مريح للعين في أرجاء المنزل.", adhkarBadge: "حصن المسلم"
      },
      status: {
        source: "المصدر: AlAdhan", cityUpdated: "تُحدّث حسب التاريخ والمدينة",
        loadingPrayer: "جارٍ جلب مواقيت الصلاة…", prayerFallback: "تعذّر الاتصال بمصدر المواقيت؛ الأوقات المعروضة تقديرية.",
        live: "بيانات مباشرة من الموقع", unavailable: "تعذّر تحديث البيانات حالياً",
        reviewLoadError: "تعذّر تحميل الآراء والإحصاءات. حاول تحديث الصفحة.",
        reviewTooShort: "اكتب رأياً لا يقل عن 12 حرفاً", submitting: "جارٍ إرسال التقييم…",
        reviewReceived: "وصل تقييمك، وسيظهر بعد مراجعته واعتماده.",
        copiedAyah: "تم نسخ الآية الكريمة مع مرجعها.",
        tasbihComplete: "أتممت {count} تسبيحة — تقبّل الله طاعتك.",
        visitor: "زائر نور الأبد",
        reviewFailed: "تعذّر إرسال التقييم حالياً.", copied: "تم نسخ رابط موقع نور الأبد",
        copyFailed: "تعذّر النسخ", downloadStarted: "بدأ التنزيل؛ تحقق من إشعارات التنزيل.",
        tvOpened: "تم فتح القسم", noReviews: "لا توجد تقييمات معتمدة للعرض حالياً."
      },
      phone: {
        surah: "سُورَةُ الفَاتِحَةِ", partPage: "الجزء ١ · صفحة ١",
        uthmani: "رسم عثماني · Tanzil", tafsir: "تفسير ميسّر ↗",
        khatmaPlan: "خطة الختمة (٣٠ يوماً)", currentWird: "وِرد اليوم الرابع عشر",
        adhkarTitle: "أذكار الصباح والمساء"
      }
    },
    en: {
      language: { label: "Language", menu: "Choose website language" },
      nav: {
        dark: "Sacred Night", warm: "Warm Ivory", account: "Account", download: "Download APK",
        tools: "Live tools", tv: "TV edition", reviews: "Reader reviews"
      },
      hero: {
        eyebrow: "Completely free · No ads · Android & TV",
        description: "The Uthmani Mushaf, daily remembrance, and prayer times—brought together in a quiet digital space where meaning has room to breathe and distraction stays outside.",
        download: "Download APK", explore: "Explore live tools",
        offline: "Works offline", tv: "Made for the big screen", uthmani: "Uthmani Quran script",
        preview: "Interactive preview", mushaf: "Mushaf", khatma: "Reading plan", adhkar: "Adhkar",
        appDark: "Sacred Night", appWarm: "Warm Ivory"
      },
      sections: {
        toolsEyebrow: "A quiet observatory for daily worship",
        toolsTitle: "What you need, gathered in one calm place.",
        toolsIntro: "Use the tasbih, follow your prayer times, and reflect on a daily verse—without an account or extra steps.",
        tasbihEyebrow: "Your remembrance, close at hand", tasbihTitle: "Light Tasbih",
        goal: "Goal: 33", goalLabel: "Goal:", tap: "Tap to count", session: "Session total:", saved: "Saved automatically",
        reviewPlaceholder: "Share a brief impression or suggestion…",
        tafsirText: "With hardship comes ease. The verse reassures the heart that relief accompanies difficulty.",
        ratingOne: "One star", ratingTwo: "Two stars", ratingThree: "Three stars", ratingFour: "Four stars", ratingFive: "Five stars",
        prayerEyebrow: "Time observatory", prayerTitle: "The solar arc & prayer times",
        dayArc: "Daylight path", nextPrayer: "Next prayer",
        nextAyah: "Another verse", copy: "Copy", tafsir: "Brief explanation", citySelect: "Choose city",
        reviewPlaceholder: "Share a brief impression or suggestion…",
        tafsirText: "With hardship comes ease. The verse reassures the heart that relief accompanies difficulty.",
        tvEyebrow: "Big-screen edition · Android TV",
        tvTitle: "A light that reaches your living room.",
        tvDescription: "A widescreen interface designed for large displays, full remote navigation, and comfortable reading from a distance.",
        tvDownload: "Download TV edition (APK)", tvRemote: "Remote control",
        tvHint: "Try the arrows or OK", tvUse: "Use the remote buttons or arrow keys to navigate",
        reviewsEyebrow: "From people who use it", reviewsTitle: "Your words make a difference.",
        reviewsDescription: "An independent, free project with no ads. Your feedback helps improve the phone and TV experience.",
        yourRating: "Rate the app:", publish: "Post review",
        average: "Average rating / 5", approved: "Approved reviews", downloads: "Website APK downloads",
        approvedReviews: "Approved reader reviews", loading: "Loading reviews…",
        noReviews: "There are no approved reviews to show yet."
      },
      modal: {
        downloadEyebrow: "Direct installation packages · No ads",
        downloadTitle: "Download نُور الأَبَد", close: "Close",
        phone: "Phones and tablets", phoneInfo: "Android 7.0+ · Direct APK package",
        tv: "TV and large screens", tvInfo: "Android TV / Google TV · D-pad control",
        downloadApk: "Download APK", downloadTv: "Download TV",
        steps: "Quick installation steps:",
        step1: "1. Open the APK file after the download completes.",
        step2: "2. Allow installation from this source if Android asks.",
        privacy: "Privacy policy",
        privacyText: "نُور الأَبَد respects your privacy: no ads and no collection of personal data or location for external servers. Reading, Khatmah, and Tasbih preferences stay stored locally on your device."
      },
      footer: {
        sources: "Trusted sources:", plus: "نُور الأَبَد Plus", privacy: "Privacy policy",
        share: "Share website", developer: "Built by"
      },
      cities: {
        damascus: "Damascus, Syria", aleppo: "Aleppo, Syria", makkah: "Makkah",
        madinah: "Madinah", cairo: "Cairo, Egypt", amman: "Amman, Jordan",
        istanbul: "Istanbul, Türkiye"
      },
      prayers: {
        fajr: "Fajr", sunrise: "Sunrise", dhuhr: "Dhuhr", asr: "Asr",
        maghrib: "Maghrib", isha: "Isha"
      },
      ayahs: {
        surah1: "Surah Ash-Sharh · verses 5–6",
        tafsir1: "With hardship comes ease. The passage reassures the heart that relief accompanies difficulty.",
        surah2: "Surah Ar-Ra'd · verse 28",
        tafsir2: "Surely in the remembrance of Allah do hearts find comfort and peace.",
        surah3: "Surah At-Talaq · verse 3",
        tafsir3: "Whoever puts their trust in Allah, He will be enough for them. Allah will accomplish His purpose.",
      },
      tvCards: {
        quran: "Connected Mushaf", quranDesc: "Two facing pages in clear Uthmani script for shared reading.", quranBadge: "Ready to read",
        juz: "30 Juz", juzDesc: "A visual index for moving between sections and surahs with the remote.", juzBadge: "Quick navigation",
        recitations: "Recitations studio", recitationsDesc: "Play recitations while the current verse appears on screen.", recitationsBadge: "Clear audio",
        adhkar: "Morning Adhkar", adhkarDesc: "A sequence of remembrance cards, designed to feel easy on the eyes at home.", adhkarBadge: "Daily protection"
      },
      status: {
        source: "Source: AlAdhan", cityUpdated: "Updated for the selected date and city",
        loadingPrayer: "Loading prayer times…", prayerFallback: "Could not reach the prayer-time source; the displayed times are estimates.",
        live: "Live website data", unavailable: "Live data is temporarily unavailable",
        reviewLoadError: "Could not load reviews and statistics. Please refresh the page.",
        reviewTooShort: "Please write at least 12 characters.", submitting: "Sending your review…",
        reviewReceived: "Your review has been received and will appear after moderation.",
        copiedAyah: "The verse and its reference have been copied.",
        tasbihComplete: "You completed {count} tasbih counts. May your worship be accepted.",
        visitor: "نُور الأَبَد visitor",
        reviewFailed: "Your review could not be submitted right now.", copied: "Website link copied",
        copyFailed: "Could not copy the link", downloadStarted: "Download started. Check your notifications.",
        tvOpened: "Opened section", noReviews: "There are no approved reviews to show yet."
      },
      phone: {
        surah: "SŪRAT AL-FĀTIḤAH", partPage: "Juz 1 · Page 1",
        uthmani: "Uthmani script · Tanzil", tafsir: "Brief tafsir ↗",
        khatmaPlan: "30-day reading plan", currentWird: "Day 14 reading",
        adhkarTitle: "Morning & evening Adhkar"
      }
    }
  };

  const get = (path, fallback = "") => {
    const lang = window.NoorI18n?.getLang?.() || "ar";
    let value = copy[lang];
    for (const part of String(path).split(".")) value = value?.[part];
    return typeof value === "string" ? value : fallback;
  };

  const apply = () => {
    const lang = window.NoorI18n?.getLang?.() || "ar";
    document.documentElement.dataset.homeLang = lang;

    document.querySelectorAll("[data-home-i18n]").forEach((node) => {
      const value = get(node.getAttribute("data-home-i18n"));
      if (value) node.textContent = value;
    });

    document.querySelectorAll("[data-home-i18n-attr]").forEach((node) => {
      const spec = node.getAttribute("data-home-i18n-attr") || "";
      for (const item of spec.split(";")) {
        const splitAt = item.indexOf(":");
        if (splitAt <= 0) continue;
        const attr = item.slice(0, splitAt).trim();
        const key = item.slice(splitAt + 1).trim();
        const value = get(key);
        if (attr && value) node.setAttribute(attr, value);
      }
    });
  };

  window.NoorHomeLocale = { get, apply };
  window.addEventListener("noor:langchange", apply);

  const boot = () => {
    window.NoorI18n?.boot?.();
    apply();
  };

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", boot, { once: true });
  } else {
    boot();
  }
})();
