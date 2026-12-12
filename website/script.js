(() => {
  "use strict";

  const APK_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk";
  const RELEASES_API = "https://noor-alabad.pages.dev/update.json";
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const tr = (key, fallback, params) => {
    const api = window.NoorI18n;
    const value = api && typeof api.t === "function" ? api.t(key, params) : undefined;
    return typeof value === "string" && value ? value : fallback;
  };

  const formatLocalizedDate = value => {
    if (!value) return "";
    if (window.NoorI18n && typeof window.NoorI18n.formatDate === "function") {
      return window.NoorI18n.formatDate(value);
    }
    try {
      const lang = (document.documentElement.lang || "ar").split("-")[0];
      return new Intl.DateTimeFormat(lang, { dateStyle: "medium" }).format(new Date(value));
    } catch (_) {
      return "";
    }
  };

  // Universal interaction layer: every actionable element gets the same tactile language.
  const interactiveSelector = "button, a[href], [role='button']";
  $$(interactiveSelector).forEach(control => {
    control.classList.add("ui-motion-target");
  });

  const triggerControlRipple = (control, clientX, clientY) => {
    if (!control || control.matches(":disabled, [aria-disabled='true']")) return;
    const rect = control.getBoundingClientRect();
    if (!rect.width || !rect.height) return;

    const oldRipple = control.querySelector(":scope > .ui-tap-ripple");
    if (oldRipple) oldRipple.remove();

    if (getComputedStyle(control).position === "static") {
      control.style.position = "relative";
    }

    const ripple = document.createElement("span");
    ripple.className = "ui-tap-ripple";
    ripple.setAttribute("aria-hidden", "true");
    const particle = document.createElement("i");
    const x = Math.max(0, Math.min(rect.width, clientX - rect.left));
    const y = Math.max(0, Math.min(rect.height, clientY - rect.top));
    particle.style.setProperty("--ripple-x", x + "px");
    particle.style.setProperty("--ripple-y", y + "px");
    particle.style.setProperty("--ripple-size", Math.ceil(Math.max(rect.width, rect.height) * 1.9) + "px");
    ripple.appendChild(particle);
    control.appendChild(ripple);
    particle.addEventListener("animationend", () => ripple.remove(), { once: true });
  };

  document.addEventListener("pointerdown", event => {
    if (event.button !== 0) return;
    const control = event.target.closest(interactiveSelector);
    if (!control) return;
    control.classList.add("is-pressed");
    triggerControlRipple(control, event.clientX, event.clientY);
  }, { passive: true });

  const releasePressedControl = event => {
    const control = event.target.closest?.(interactiveSelector);
    if (control) control.classList.remove("is-pressed");
  };
  document.addEventListener("pointerup", releasePressedControl, { passive: true });
  document.addEventListener("pointercancel", releasePressedControl, { passive: true });

  document.addEventListener("keydown", event => {
    if (event.repeat || (event.key !== "Enter" && event.key !== " ")) return;
    const control = event.target.closest(interactiveSelector);
    if (!control || (control.matches("a[href]") && event.key === " ")) return;
    const rect = control.getBoundingClientRect();
    control.classList.add("is-pressed");
    triggerControlRipple(control, rect.left + rect.width / 2, rect.top + rect.height / 2);
  });

  document.addEventListener("keyup", event => {
    if (event.key !== "Enter" && event.key !== " ") return;
    const control = event.target.closest(interactiveSelector);
    if (control) control.classList.remove("is-pressed");
  });

  window.addEventListener("blur", () => {
    $$(".ui-motion-target.is-pressed").forEach(control => control.classList.remove("is-pressed"));
  });

  const syncYear = () => {
    const yearEl = $("#current-year");
    if (yearEl) yearEl.textContent = String(new Date().getFullYear());
  };
  syncYear();

  // Theme preference synchronization (defaults to dark keynote atmosphere)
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
    if (themeMeta) themeMeta.setAttribute("content", dark ? "#020D0A" : "#F6F2E7");
    if (themeButton) {
      themeButton.setAttribute("aria-pressed", String(dark));
      themeButton.setAttribute(
        "aria-label",
        dark
          ? tr("common.theme.toLightLabel", "تفعيل أصيل دافئ")
          : tr("common.theme.toDarkLabel", "تفعيل الليل القدسي")
      );
      themeButton.title = dark
        ? tr("common.theme.toLightTitle", "الليل القدسي · اضغط للتبديل")
        : tr("common.theme.toDarkTitle", "أصيل دافئ · اضغط للتبديل");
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

  // One hero-only cursor spotlight: coalesce pointer updates to one paint frame.
  const heroSpotlight = $(".keynote-hero");
  const finePointer = window.matchMedia("(hover: hover) and (pointer: fine)").matches;
  const motionPreference = window.matchMedia("(prefers-reduced-motion: reduce)");
  if (heroSpotlight && finePointer) {
    let spotlightFrame = 0;
    let latestPointer = null;

    const clearSpotlight = () => {
      if (spotlightFrame) {
        window.cancelAnimationFrame(spotlightFrame);
        spotlightFrame = 0;
      }
      latestPointer = null;
      heroSpotlight.classList.remove("has-pointer-focus");
    };

    const updateSpotlight = event => {
      if (motionPreference.matches) {
        clearSpotlight();
        return;
      }

      // Keep the newest sample so a burst of pointer events never renders stale input.
      latestPointer = { clientX: event.clientX, clientY: event.clientY };
      if (spotlightFrame) return;

      spotlightFrame = window.requestAnimationFrame(() => {
        spotlightFrame = 0;
        if (motionPreference.matches || !latestPointer) {
          if (motionPreference.matches) clearSpotlight();
          return;
        }

        const pointer = latestPointer;
        latestPointer = null;
        const rect = heroSpotlight.getBoundingClientRect();
        if (!rect.width || !rect.height) return;

        const x = ((pointer.clientX - rect.left) / rect.width) * 100;
        const y = ((pointer.clientY - rect.top) / rect.height) * 100;
        heroSpotlight.style.setProperty("--pointer-x", x + "%");
        heroSpotlight.style.setProperty("--pointer-y", y + "%");
        heroSpotlight.classList.add("has-pointer-focus");
      });
    };

    heroSpotlight.addEventListener("pointermove", updateSpotlight, { passive: true });
    heroSpotlight.addEventListener("pointerleave", clearSpotlight, { passive: true });
    motionPreference.addEventListener("change", event => {
      if (event.matches) clearSpotlight();
    });
  }

  // Header depth follows the hero boundary without a scroll listener.
  const header = $(".site-header");
  const heroSection = $(".keynote-hero");
  if (header && heroSection && "IntersectionObserver" in window) {
    const headerObserver = new IntersectionObserver(([entry]) => {
      header.classList.toggle("is-scrolled", !entry.isIntersecting);
    }, { threshold: 0, rootMargin: "-66px 0px 0px 0px" });
    headerObserver.observe(heroSection);
  }

  // Accessible mobile drawer menu
  const menuButton = $("#menu-toggle");
  const mobileNav = $("#mobile-nav");
  const syncMenuButtonLabel = () => {
    if (!menuButton) return;
    const isOpen = menuButton.getAttribute("aria-expanded") === "true";
    menuButton.setAttribute(
      "aria-label",
      isOpen
        ? tr("common.menu.closeLabel", "إغلاق القائمة")
        : tr("common.menu.openLabel", "فتح القائمة")
    );
  };
  const closeMenu = () => {
    if (!menuButton || !mobileNav) return;
    menuButton.setAttribute("aria-expanded", "false");
    syncMenuButtonLabel();
    mobileNav.hidden = true;
  };

  if (menuButton && mobileNav) {
    menuButton.addEventListener("click", () => {
      const opening = menuButton.getAttribute("aria-expanded") !== "true";
      menuButton.setAttribute("aria-expanded", String(opening));
      syncMenuButtonLabel();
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
    syncMenuButtonLabel();
  }

  // Hero keynote device appearance switcher (الليل القدسي <-> أصيل دافئ)
  const heroModeButtons = $$("[data-hero-mode]");
  const heroScreens = $$("[data-hero-screen]");
  const heroAura = $("#hero-device-aura");

  heroModeButtons.forEach(btn => {
    btn.addEventListener("click", () => {
      const mode = btn.dataset.heroMode || "dark";
      heroModeButtons.forEach(item => {
        const active = item === btn;
        item.classList.toggle("is-active", active);
        item.setAttribute("aria-pressed", String(active));
      });
      heroScreens.forEach(img => {
        img.classList.toggle("is-active", img.dataset.heroScreen === mode);
      });
      if (heroAura) {
        heroAura.classList.toggle("is-light-mode", mode === "light");
      }
    });
  });

  // Compact interactive cinema gallery: one viewport, five selectable scenes.
  const cinemaRoot = $("#cinema");
  const titles = $$("[data-scene-title]");
  const stageImages = $$(".cinema-screen-img[data-scene-img]");
  const dots = $$("[data-scene-jump]");

  if (cinemaRoot && titles.length && dots.length) {
    const activateScene = idx => {
      const activeScene = String(idx);
      const tone = activeScene === "1" || activeScene === "3" ? "ivory" : "dark";

      cinemaRoot.dataset.cinemaScene = activeScene;
      cinemaRoot.dataset.cinemaTone = tone;

      titles.forEach(el => {
        const active = el.dataset.sceneTitle === activeScene;
        el.classList.toggle("is-active", active);
        el.setAttribute("aria-hidden", String(!active));
      });
      stageImages.forEach(img => {
        img.classList.toggle("is-active", img.dataset.sceneImg === activeScene);
      });
      dots.forEach(dot => {
        const active = dot.dataset.sceneJump === activeScene;
        dot.classList.toggle("is-active", active);
        dot.setAttribute("aria-current", active ? "step" : "false");
      });
    };

    dots.forEach(dot => {
      dot.addEventListener("click", () => activateScene(dot.dataset.sceneJump || "0"));
    });

    activateScene("0");
  }

  // Taste Skill motion layer: one calm hero loop with an explicit pause control.
  const motionToggle = $("[data-motion-toggle]");
  const heroMotion = $(".hero-phone");
  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const syncMotionToggle = () => {
    if (!motionToggle) return;
    const paused = document.documentElement.dataset.motionPaused === "true";
    motionToggle.setAttribute("aria-pressed", String(paused));
    motionToggle.textContent = paused
      ? tr("common.theme.motionPlay", "تشغيل الحركة")
      : tr("common.theme.motionPause", "إيقاف الحركة");
    motionToggle.setAttribute(
      "aria-label",
      paused
        ? tr("common.theme.motionPlayLabel", "تشغيل حركة الجهاز")
        : tr("common.theme.motionPauseLabel", "إيقاف حركة الجهاز")
    );
  };

  const desktopMotion = !window.matchMedia("(max-width: 900px)").matches;
  if (motionToggle && heroMotion && !reduceMotion && desktopMotion) {
    motionToggle.hidden = false;
    syncMotionToggle();
    motionToggle.addEventListener("click", () => {
      const paused = document.documentElement.dataset.motionPaused !== "true";
      document.documentElement.dataset.motionPaused = String(paused);
      syncMotionToggle();
    });
  }

  // Live update.json release metadata and SHA-256 verification
  let cachedRelease = null;
  let releaseFailed = false;

  const setReleaseStatus = message => {
    const status = $("#release-status");
    if (status) status.textContent = message;
  };

  const renderReleaseMetadata = () => {
    if (cachedRelease) {
      const heroVersion = $("#hero-version");
      if (heroVersion) {
        heroVersion.textContent = tr("home.footerDownload.versionPrefix", "الإصدار ") + cachedRelease.versionName;
      }
      const date = formatLocalizedDate(cachedRelease.publishedAt);
      setReleaseStatus(
        date
          ? tr("home.footerDownload.statusUpdatedPrefix", "آخر تحديث · ") + date
          : tr("home.footerDownload.statusLatest", "أحدث إصدار رسمي")
      );
    } else if (releaseFailed) {
      setReleaseStatus(tr("home.footerDownload.statusDefault", "رابط التنزيل الرسمي"));
    }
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
      cachedRelease = release;
      releaseFailed = false;
      renderReleaseMetadata();
    } catch (_) {
      setDownloadUrl(APK_URL);
      cachedRelease = null;
      releaseFailed = true;
      renderReleaseMetadata();
    } finally {
      window.clearTimeout(timeout);
    }
  }

  window.addEventListener("noor:langchange", () => {
    syncYear();
    syncTheme();
    syncMenuButtonLabel();
    syncMotionToggle();
    renderReleaseMetadata();
  });

  loadLatestRelease();
})();