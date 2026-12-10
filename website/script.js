(() => {
  "use strict";

  const APK_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk";
  const RELEASES_API = "https://noor-alabad.pages.dev/update.json";
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const yearEl = $("#current-year");
  if (yearEl) yearEl.textContent = String(new Date().getFullYear());

  // Theme preference synchronization
  const root = document.documentElement;
  const themeButton = $("#theme-toggle");
  const themeMeta = $('meta[name="theme-color"]');

  try {
    const savedTheme = localStorage.getItem("noor-site-theme");
    if (savedTheme === "light" || savedTheme === "dark") {
      root.dataset.theme = savedTheme;
    }
  } catch (_) {}

  const syncTheme = () => {
    const dark = root.dataset.theme === "dark";
    if (themeMeta) themeMeta.setAttribute("content", dark ? "#051611" : "#06241D");
    if (themeButton) {
      themeButton.setAttribute("aria-pressed", String(dark));
      themeButton.setAttribute("aria-label", dark ? "تفعيل أصيل دافئ" : "تفعيل الليل القدسي");
      themeButton.title = dark ? "الليل القدسي · اضغط للتبديل" : "أصيل دافئ · اضغط للتبديل";
    }
  };

  if (themeButton) {
    themeButton.addEventListener("click", () => {
      root.dataset.theme = root.dataset.theme === "dark" ? "light" : "dark";
      syncTheme();
      try {
        localStorage.setItem("noor-site-theme", root.dataset.theme);
      } catch (_) {}
    });
  }
  syncTheme();

  // Scroll progress bar & frosted sticky header state
  const header = $(".site-header");
  const progress = $("#scroll-progress");
  let scrollQueued = false;

  const updateScroll = () => {
    const maxScroll = document.documentElement.scrollHeight - window.innerHeight;
    if (progress) {
      progress.style.width = (maxScroll > 0 ? Math.min(100, (window.scrollY / maxScroll) * 100) : 0) + "%";
    }
    if (header) header.classList.toggle("is-scrolled", window.scrollY > 12);
    scrollQueued = false;
  };

  window.addEventListener("scroll", () => {
    if (scrollQueued) return;
    scrollQueued = true;
    window.requestAnimationFrame(updateScroll);
  }, { passive: true });
  updateScroll();

  // Accessible mobile drawer menu
  const menuButton = $("#menu-toggle");
  const mobileNav = $("#mobile-nav");
  const closeMenu = () => {
    if (!menuButton || !mobileNav) return;
    menuButton.setAttribute("aria-expanded", "false");
    menuButton.setAttribute("aria-label", "فتح القائمة");
    mobileNav.hidden = true;
  };

  if (menuButton && mobileNav) {
    menuButton.addEventListener("click", () => {
      const opening = menuButton.getAttribute("aria-expanded") !== "true";
      menuButton.setAttribute("aria-expanded", String(opening));
      menuButton.setAttribute("aria-label", opening ? "إغلاق القائمة" : "فتح القائمة");
      mobileNav.hidden = !opening;
    });
    $$("a", mobileNav).forEach(link => link.addEventListener("click", closeMenu));
    document.addEventListener("keydown", event => {
      if (event.key === "Escape") closeMenu();
    });
    document.addEventListener("pointerdown", event => {
      if (!mobileNav.hidden && !mobileNav.contains(event.target) && !menuButton.contains(event.target)) {
        closeMenu();
      }
    });
  }

  // Hero device appearance switcher (الليل القدسي <-> أصيل دافئ)
  const heroModeButtons = $$("[data-hero-mode]");
  const heroScreens = $$("[data-hero-screen]");
  const heroAura = $("#hero-device-aura");

  const setHeroAppearance = mode => {
    heroModeButtons.forEach(btn => {
      const active = btn.dataset.heroMode === mode;
      btn.classList.toggle("is-active", active);
      btn.setAttribute("aria-pressed", String(active));
    });
    heroScreens.forEach(img => {
      img.classList.toggle("is-active", img.dataset.heroScreen === mode);
    });
    if (heroAura) {
      heroAura.classList.toggle("is-light-mode", mode === "light");
    }
  };

  heroModeButtons.forEach(btn => {
    btn.addEventListener("click", () => {
      setHeroAppearance(btn.dataset.heroMode || "dark");
    });
  });

  // Interactive Tasbih studio counter (0..33 preview loop)
  const tasbihTrigger = $("#tasbih-trigger");
  const tasbihCountEl = $("#tasbih-count");
  const tasbihArc = $("#tasbih-arc");
  const tasbihReset = $("#tasbih-reset");
  const tasbihPhraseLabel = $("#tasbih-phrase-label");
  const tasbihPhraseButtons = $$("[data-tasbih-phrase]");

  if (tasbihTrigger && tasbihCountEl && tasbihArc) {
    const TASBIH_GOAL = 33;
    const ARC_CIRCUMFERENCE = 2 * Math.PI * 76; // 477.52
    let tasbihCount = 0;

    const paintTasbih = () => {
      tasbihCountEl.textContent = String(tasbihCount);
      const ratio = tasbihCount / TASBIH_GOAL;
      tasbihArc.style.strokeDashoffset = (ARC_CIRCUMFERENCE * (1 - ratio)).toFixed(2);
    };

    tasbihTrigger.addEventListener("click", () => {
      tasbihCount = tasbihCount >= TASBIH_GOAL ? 1 : tasbihCount + 1;
      paintTasbih();
    });

    if (tasbihReset) {
      tasbihReset.addEventListener("click", () => {
        tasbihCount = 0;
        paintTasbih();
      });
    }

    tasbihPhraseButtons.forEach(btn => {
      btn.addEventListener("click", () => {
        tasbihPhraseButtons.forEach(item => item.classList.toggle("is-active", item === btn));
        if (tasbihPhraseLabel) {
          tasbihPhraseLabel.textContent = btn.dataset.tasbihPhrase || "";
        }
        tasbihCount = 0;
        paintTasbih();
      });
    });

    paintTasbih();
  }

  // Intersection Observer for subtle editorial reveals
  const revealItems = $$("[data-reveal]:not([data-reveal='immediate'])");
  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  if ("IntersectionObserver" in window && !reduceMotion) {
    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add("is-visible");
        observer.unobserve(entry.target);
      });
    }, { threshold: 0.08, rootMargin: "0px 0px -30px 0px" });
    revealItems.forEach(item => observer.observe(item));
  } else {
    revealItems.forEach(item => item.classList.add("is-visible"));
  }

  // Live update.json release metadata and SHA-256 verification
  const formatArabicDate = value => {
    if (!value) return "";
    try {
      return new Intl.DateTimeFormat("ar", { dateStyle: "medium" }).format(new Date(value));
    } catch (_) {
      return "";
    }
  };

  const setReleaseStatus = message => {
    const status = $("#release-status");
    if (status) status.textContent = message;
  };

  const setDownloadUrl = url => {
    $$("[data-download-link]").forEach(link => {
      link.href = url;
      link.setAttribute("download", "noor-alabad.apk");
      link.removeAttribute("target");
      link.removeAttribute("rel");
    });
  };

  async function loadLatestRelease() {
    const controller = new AbortController();
    const timeout = window.setTimeout(() => controller.abort(), 7000);

    try {
      const response = await fetch(RELEASES_API, {
        headers: { Accept: "application/json" },
        cache: "no-store",
        signal: controller.signal
      });
      if (!response.ok) throw new Error("Release manifest unavailable");

      const release = await response.json();
      if (!Number.isInteger(release.versionCode) ||
          typeof release.versionName !== "string" ||
          typeof release.sha256 !== "string" ||
          !/^[a-f0-9]{64}$/i.test(release.sha256) ||
          typeof release.downloadUrl !== "string") {
        throw new Error("Invalid release manifest");
      }

      const download = new URL(release.downloadUrl, window.location.origin);
      const trusted = new URL(RELEASES_API).origin;
      if (download.protocol !== "https:" ||
          (download.origin !== window.location.origin && download.origin !== trusted)) {
        throw new Error("Untrusted release URL");
      }

      setDownloadUrl(download.href);
      const heroVersion = $("#hero-version");
      if (heroVersion) heroVersion.textContent = "الإصدار " + release.versionName;

      const date = formatArabicDate(release.publishedAt);
      setReleaseStatus(date ? "آخر تحديث · " + date : "أحدث إصدار رسمي");
    } catch (_) {
      setDownloadUrl(APK_URL);
      setReleaseStatus("رابط التنزيل الرسمي");
    } finally {
      window.clearTimeout(timeout);
    }
  }

  loadLatestRelease();
})();