(() => {
  "use strict";

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));
  const root = document.documentElement;

  const copy = {
    ar: {
      title: "ANASQOR — أَنْسَقُور | مساحة قرآنية لوردك اليومي",
      description: "أَنْسَقُور مساحة قرآنية تجمع المصحف العثماني والأذكار والتلاوات ومواقيت الصلاة وأدوات يومية للهواتف والشاشات الذكية.",
      skip: "تجاوز إلى المحتوى",
      menuOpen: "فتح القائمة",
      menuClose: "إغلاق القائمة",
      themeLight: "تفعيل الوضع الفاتح",
      themeDark: "تفعيل الوضع الداكن",
      emailSubject: "رسالة من موقع أَنْسَقُور",
      emailBody: "الاسم: ",
      email: "البريد: ",
      message: "الرسالة: ",
      sent: "سيتم فتح تطبيق البريد لإرسال رسالتك. لا تُحفظ الرسالة على الموقع.",
      reviewSuffix: "تقييمًا معتمدًا",
      reviewLabel: "متوسط تقييم القرّاء"
    },
    en: {
      title: "ANASQOR | A calmer space for your daily Quran routine",
      description: "ANASQOR brings the Uthmani Quran, daily adhkar, recitations, prayer times and useful tools to phones and smart screens.",
      skip: "Skip to content",
      menuOpen: "Open menu",
      menuClose: "Close menu",
      themeLight: "Switch to light mode",
      themeDark: "Switch to dark mode",
      emailSubject: "Message from the ANASQOR website",
      emailBody: "Name: ",
      email: "Email: ",
      message: "Message: ",
      sent: "Your email app will open with your message. This website does not store the message.",
      reviewSuffix: "approved reviews",
      reviewLabel: "Reader rating"
    }
  };

  function currentLanguage() {
    try {
      const queryLanguage = new URLSearchParams(window.location.search).get("lang");
      if (queryLanguage === "en" || queryLanguage === "ar") return queryLanguage;
    } catch (_) {}
    try {
      return localStorage.getItem("anasqor-language") === "en" ? "en" : "ar";
    } catch (_) {
      return "ar";
    }
  }

  function setLanguage(language) {
    const lang = language === "en" ? "en" : "ar";
    const isEnglish = lang === "en";
    root.lang = lang;
    root.dir = isEnglish ? "ltr" : "rtl";
    root.dataset.language = lang;

    $$("[data-ar][data-en]").forEach((node) => {
      node.textContent = isEnglish ? node.dataset.en : node.dataset.ar;
    });

    $("[data-ar-placeholder][data-en-placeholder]").forEach((node) => {
      node.setAttribute("placeholder", isEnglish ? node.dataset.enPlaceholder : node.dataset.arPlaceholder);
    });

    $("[data-ar-alt][data-en-alt]").forEach((node) => {
      node.setAttribute("alt", isEnglish ? node.dataset.enAlt : node.dataset.arAlt);
    });

    $$("[data-ar-label][data-en-label]").forEach((node) => {
      node.setAttribute("aria-label", isEnglish ? node.dataset.enLabel : node.dataset.arLabel);
    });

    document.title = copy[lang].title;
    const description = $('meta[name="description"]');
    if (description) description.content = copy[lang].description;
    const ogTitle = $('meta[property="og:title"]');
    const ogDescription = $('meta[property="og:description"]');
    const twitterTitle = $('meta[name="twitter:title"]');
    const twitterDescription = $('meta[name="twitter:description"]');
    if (ogTitle) ogTitle.content = copy[lang].title;
    if (ogDescription) ogDescription.content = copy[lang].description;
    if (twitterTitle) twitterTitle.content = copy[lang].title;
    if (twitterDescription) twitterDescription.content = copy[lang].description;

    const languageButton = $("#language-toggle");
    if (languageButton) {
      languageButton.querySelector(".language-mark").textContent = isEnglish ? "AR" : "EN";
      languageButton.setAttribute("aria-pressed", String(isEnglish));
      languageButton.setAttribute("aria-label", isEnglish ? "Switch to Arabic" : "التبديل إلى الإنجليزية");
    }

    const nav = $("#main-nav");
    if (nav) nav.setAttribute("aria-label", isEnglish ? "Main navigation" : "التنقل الرئيسي");

    const menuButton = $("#menu-toggle");
    if (menuButton) {
      const opened = menuButton.getAttribute("aria-expanded") === "true";
      menuButton.setAttribute("aria-label", opened ? copy[lang].menuClose : copy[lang].menuOpen);
    }

    const themeButton = $("#theme-toggle");
    if (themeButton) {
      const dark = root.dataset.theme === "dark";
      themeButton.setAttribute("aria-label", dark ? copy[lang].themeLight : copy[lang].themeDark);
    }

    const contactStatus = $("#contact-status");
    if (contactStatus && !contactStatus.dataset.submitted) {
      contactStatus.textContent = isEnglish
        ? "Your message is not stored on this website."
        : "لن تُحفظ الرسالة على الموقع.";
    }

    try { localStorage.setItem("anasqor-language", lang); } catch (_) {}
    try {
      const url = new URL(window.location.href);
      url.searchParams.set("lang", lang);
      window.history.replaceState(window.history.state, "", url.pathname + url.search + url.hash);
    } catch (_) {}
  }

  function setTheme(theme) {
    const next = theme === "dark" ? "dark" : "light";
    root.dataset.theme = next;
    const button = $("#theme-toggle");
    if (button) {
      const dark = next === "dark";
      button.setAttribute("aria-pressed", String(dark));
      button.setAttribute("aria-label", dark ? copy[currentLanguage()].themeLight : copy[currentLanguage()].themeDark);
    }
    const metaTheme = $('meta[name="theme-color"]');
    if (metaTheme) metaTheme.content = next === "dark" ? "#151311" : "#F3EEE5";
    try { localStorage.setItem("anasqor-theme", next); } catch (_) {}
  }

  const languageButton = $("#language-toggle");
  languageButton?.addEventListener("click", () => {
    setLanguage(currentLanguage() === "ar" ? "en" : "ar");
  });

  const themeButton = $("#theme-toggle");
  themeButton?.addEventListener("click", () => {
    setTheme(root.dataset.theme === "dark" ? "light" : "dark");
  });

  const menuButton = $("#menu-toggle");
  const nav = $("#main-nav");
  function closeMenu() {
    nav?.classList.remove("is-open");
    menuButton?.setAttribute("aria-expanded", "false");
    menuButton?.setAttribute("aria-label", copy[currentLanguage()].menuOpen);
  }
  menuButton?.addEventListener("click", () => {
    const open = menuButton.getAttribute("aria-expanded") !== "true";
    menuButton.setAttribute("aria-expanded", String(open));
    nav?.classList.toggle("is-open", open);
    menuButton.setAttribute("aria-label", open ? copy[currentLanguage()].menuClose : copy[currentLanguage()].menuOpen);
  });
  $$("#main-nav a").forEach((link) => link.addEventListener("click", closeMenu));
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") closeMenu();
  });

  const savedTheme = (() => {
    try { return localStorage.getItem("anasqor-theme") || "light"; } catch (_) { return "light"; }
  })();
  setTheme(savedTheme);
  setLanguage(currentLanguage());

  const year = $("#current-year");
  if (year) year.textContent = String(new Date().getFullYear());

  const revealItems = $$(".reveal");
  if ("IntersectionObserver" in window && !window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add("is-visible");
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.08, rootMargin: "0px 0px -35px 0px" });
    revealItems.forEach((node) => observer.observe(node));
  } else {
    revealItems.forEach((node) => node.classList.add("is-visible"));
  }

  const contactForm = $("#contact-form");
  contactForm?.addEventListener("submit", (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    if (String(fields.get("company") || "").trim()) return;

    const lang = currentLanguage();
    const name = String(fields.get("name") || "").trim();
    const email = String(fields.get("email") || "").trim();
    const message = String(fields.get("message") || "").trim();

    if (!name || !email || !message) {
      $("#contact-status").textContent = lang === "en" ? "Please complete all fields." : "أكمل الحقول المطلوبة أولًا.";
      return;
    }

    const subject = encodeURIComponent(copy[lang].emailSubject);
    const body = encodeURIComponent(
      copy[lang].emailBody + name + "\n" +
      copy[lang].email + email + "\n\n" +
      copy[lang].message + message
    );
    const status = $("#contact-status");
    status.dataset.submitted = "true";
    status.textContent = copy[lang].sent;
    window.location.href = "mailto:anasgdxj@gmail.com?subject=" + subject + "&body=" + body;
  });

  async function loadApprovedReviews() {
    const section = $("#reviews");
    const grid = $("#review-grid");
    if (!section || !grid) return;
    try {
      const response = await fetch("/api/site-stats", {
        headers: { Accept: "application/json" },
        cache: "no-store"
      });
      if (!response.ok) return;
      const payload = await response.json();
      const reviews = Array.isArray(payload.reviews) ? payload.reviews : [];
      const average = Number(payload.ratingAverage);
      const count = Math.max(0, Number(payload.ratingCount) || 0);
      if (!reviews.length) return;

      const heading = $("#review-average");
      if (heading && count > 0 && Number.isFinite(average)) {
        heading.textContent = copy[currentLanguage()].reviewLabel + ": " + average.toFixed(1) + " / 5 · " + count + " " + copy[currentLanguage()].reviewSuffix;
      }

      reviews.slice(0, 3).forEach((review) => {
        const card = document.createElement("article");
        card.className = "review-card";

        const stars = document.createElement("div");
        stars.className = "review-stars";
        const rating = Math.max(0, Math.min(5, Math.floor(Number(review.rating) || 0)));
        stars.textContent = "★".repeat(rating) + "☆".repeat(5 - rating);

        const comment = document.createElement("p");
        comment.textContent = String(review.comment || "").slice(0, 400);

        const author = document.createElement("strong");
        author.textContent = String(review.name || "زائر أَنْسَقُور").slice(0, 40);

        card.append(stars, comment, author);
        grid.append(card);
      });
      section.hidden = false;
    } catch (_) {
      section.hidden = true;
    }
  }

  loadApprovedReviews();
})();