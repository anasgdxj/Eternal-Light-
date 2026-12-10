(() => {
  "use strict";

  const APK_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk";
  const RELEASES_API = "https://noor-alabad.pages.dev/update.json";
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));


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
    if (!control || control.matches("a[href]") && event.key === " ") return;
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
    $(".ui-motion-target.is-pressed").forEach(control => control.classList.remove("is-pressed"));
  });

  const yearEl = $("#current-year");
  if (yearEl) yearEl.textContent = String(new Date().getFullYear());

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

  // One hero-only cursor spotlight: a soft light follows fine pointers.
  const heroSpotlight = $(".keynote-hero");
  const finePointer = window.matchMedia("(hover: hover) and (pointer: fine)").matches;
  if (heroSpotlight && finePointer && !window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
    let spotlightFrame = 0;
    heroSpotlight.addEventListener("pointermove", event => {
      if (spotlightFrame) return;
      spotlightFrame = window.requestAnimationFrame(() => {
        const rect = heroSpotlight.getBoundingClientRect();
        const x = ((event.clientX - rect.left) / rect.width) * 100;
        const y = ((event.clientY - rect.top) / rect.height) * 100;
        heroSpotlight.style.setProperty("--pointer-x", x + "%");
        heroSpotlight.style.setProperty("--pointer-y", y + "%");
        heroSpotlight.classList.add("has-pointer-focus");
        spotlightFrame = 0;
      });
    }, { passive: true });
    heroSpotlight.addEventListener("pointerleave", () => {
      heroSpotlight.classList.remove("has-pointer-focus");
    }, { passive: true });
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

  const desktopMotion = !window.matchMedia("(max-width: 900px)").matches;
  if (motionToggle && heroMotion && !reduceMotion && desktopMotion) {
    motionToggle.hidden = false;
    motionToggle.addEventListener("click", () => {
      const paused = document.documentElement.dataset.motionPaused !== "true";
      document.documentElement.dataset.motionPaused = String(paused);
      motionToggle.setAttribute("aria-pressed", String(paused));
      motionToggle.textContent = paused ? "تشغيل الحركة" : "إيقاف الحركة";
      motionToggle.setAttribute("aria-label", paused ? "تشغيل حركة الجهاز" : "إيقاف حركة الجهاز");
    });
  }

  // Download interaction: particles scatter, gather, and reform before navigation.
  // The percentage is link-preparation feedback, not file-transfer progress.
  const downloadParticles = 24;
  let activeDownload = false;

  const prepareDownload = link => {
    if (activeDownload) return;
    const destination = link.href;
    if (!destination || !/^https:\/\//i.test(destination)) return;

    activeDownload = true;
    const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const duration = reducedMotion ? 180 : 920;

    const field = document.createElement("span");
    field.className = "download-particle-field";
    field.setAttribute("aria-hidden", "true");

    if (!reducedMotion) {
      for (let index = 0; index < downloadParticles; index += 1) {
        const particle = document.createElement("i");
        const angle = (Math.PI * 2 * index) / downloadParticles + (Math.random() - .5) * .22;
        const radius = 24 + Math.random() * 24;
        particle.className = "download-particle";
        particle.style.setProperty("--particle-x", Math.cos(angle) * radius + "px");
        particle.style.setProperty("--particle-y", Math.sin(angle) * radius + "px");
        particle.style.setProperty("--particle-size", (2 + Math.random() * 3.2) + "px");
        particle.style.setProperty("--particle-delay", Math.round(Math.random() * 85) + "ms");
        field.appendChild(particle);
      }
    }

    const feedback = document.createElement("span");
    feedback.className = "download-feedback";
    feedback.setAttribute("aria-hidden", "true");
    const percentage = document.createElement("strong");
    percentage.textContent = "0%";
    const status = document.createElement("small");
    status.textContent = "تهيئة رابط التنزيل";
    feedback.append(percentage, status);

    link.append(field, feedback);
    link.classList.add("is-download-preparing");
    link.setAttribute("aria-busy", "true");

    const startedAt = performance.now();
    const updateCounter = now => {
      const progress = Math.min(1, (now - startedAt) / duration);
      const eased = 1 - Math.pow(1 - progress, 3);
      percentage.textContent = Math.round(eased * 100) + "%";
      if (progress < 1) {
        window.requestAnimationFrame(updateCounter);
        return;
      }
      status.textContent = "اكتمل التجهيز";
      window.setTimeout(() => window.location.assign(destination), reducedMotion ? 40 : 100);
    };
    window.requestAnimationFrame(updateCounter);
  };

  document.addEventListener("click", event => {
    const link = event.target.closest("a[data-download-link]");
    if (!link) return;
    event.preventDefault();
    prepareDownload(link);
  });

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