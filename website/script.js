(() => {
  "use strict";

  const REPOSITORY = "anasgdxj/Eternal-Light-";
  const RELEASE_APK_URL = "https://github.com/anasgdxj/Eternal-Light-/releases/download/v1.0-1/app-release.apk";
  const RELEASES_API = `https://api.github.com/repos/${REPOSITORY}/releases/latest`;

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const year = $("#current-year");
  if (year) year.textContent = String(new Date().getFullYear());

  const header = $(".site-header");
  const progressBar = $("#scroll-progress");
  let scrollQueued = false;

  const updateScrollState = () => {
    const scrollable = document.documentElement.scrollHeight - window.innerHeight;
    const progress = scrollable > 0 ? (window.scrollY / scrollable) * 100 : 0;
    if (progressBar) progressBar.style.width = `${Math.min(100, Math.max(0, progress))}%`;
    if (header) header.classList.toggle("is-scrolled", window.scrollY > 14);
    scrollQueued = false;
  };

  window.addEventListener("scroll", () => {
    if (!scrollQueued) {
      window.requestAnimationFrame(updateScrollState);
      scrollQueued = true;
    }
  }, { passive: true });
  updateScrollState();

  const menuButton = $("#menu-toggle");
  const mobileNav = $("#mobile-nav");

  const closeMobileMenu = () => {
    if (!menuButton || !mobileNav) return;
    menuButton.setAttribute("aria-expanded", "false");
    mobileNav.hidden = true;
  };

  if (menuButton && mobileNav) {
    menuButton.addEventListener("click", () => {
      const open = menuButton.getAttribute("aria-expanded") === "true";
      menuButton.setAttribute("aria-expanded", String(!open));
      mobileNav.hidden = open;
    });

    $$("a", mobileNav).forEach(link => link.addEventListener("click", closeMobileMenu));

    document.addEventListener("keydown", event => {
      if (event.key === "Escape") closeMobileMenu();
    });

    document.addEventListener("click", event => {
      if (!mobileNav.hidden && !mobileNav.contains(event.target) && !menuButton.contains(event.target)) {
        closeMobileMenu();
      }
    });
  }

  const themeButton = $("#theme-toggle");
  const root = document.documentElement;
  const themeMeta = $('meta[name="theme-color"]');

  try {
    const savedTheme = localStorage.getItem("noor-site-theme");
    if (savedTheme === "light" || savedTheme === "dark") root.dataset.theme = savedTheme;
  } catch (_) {
    // The page remains usable when browser storage is unavailable.
  }

  const updateThemeMeta = () => {
    if (!themeMeta) return;
    themeMeta.setAttribute("content", root.dataset.theme === "dark" ? "#101713" : "#f7f5ef");
  };

  updateThemeMeta();

  if (themeButton) {
    themeButton.addEventListener("click", () => {
      const nextTheme = root.dataset.theme === "dark" ? "light" : "dark";
      root.dataset.theme = nextTheme;
      themeButton.setAttribute("aria-label", nextTheme === "dark" ? "تفعيل المظهر الفاتح" : "تفعيل المظهر الداكن");
      themeButton.setAttribute("aria-pressed", String(nextTheme === "dark"));
      updateThemeMeta();
      try {
        localStorage.setItem("noor-site-theme", nextTheme);
      } catch (_) {
        // Theme switching still works for the current page session.
      }
    });
  }

  const revealElements = $$("[data-reveal]");
  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  if ("IntersectionObserver" in window && !reduceMotion) {
    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add("is-visible");
        observer.unobserve(entry.target);
      });
    }, { threshold: 0.12, rootMargin: "0px 0px -32px 0px" });

    revealElements.forEach(element => observer.observe(element));
  } else {
    revealElements.forEach(element => element.classList.add("is-visible"));
  }

  const setDownloadLinks = (url, label, detail, status) => {
    $$("[data-download-link]").forEach(link => {
      link.href = url;
      link.target = "_blank";
      link.rel = "noopener noreferrer";
    });

    $$("[data-download-label]").forEach(node => {
      node.textContent = label;
    });

    const headerLabel = $(".header-download span:first-child");
    if (headerLabel) headerLabel.textContent = "تنزيل التطبيق";

    const detailNode = $("#download-detail");
    if (detailNode) detailNode.textContent = detail;

    const statusNode = $("#build-status");
    if (statusNode) statusNode.textContent = status;
  };

  const formatArabicDate = value => {
    if (!value) return "";
    try {
      return new Intl.DateTimeFormat("ar", { dateStyle: "medium" }).format(new Date(value));
    } catch (_) {
      return "";
    }
  };

  // Keep a known working APK link immediately available; update it only after
  // GitHub confirms a newer published release containing an APK asset.
  setDownloadLinks(
    RELEASE_APK_URL,
    "تنزيل APK مباشرة",
    "الإصدار المنشور v1.0-1 · تنزيل مباشر من GitHub Releases.",
    "إصدار منشور"
  );

  async function loadLatestRelease() {
    try {
      const controller = new AbortController();
      const timeoutId = window.setTimeout(() => controller.abort(), 5000);
      let response;

      try {
        response = await fetch(RELEASES_API, {
          headers: { Accept: "application/vnd.github+json" },
          signal: controller.signal
        });
      } finally {
        window.clearTimeout(timeoutId);
      }

      if (!response.ok) return;

      const release = await response.json();
      const assets = Array.isArray(release.assets) ? release.assets : [];
      const apk = assets.find(asset =>
        typeof asset.name === "string" &&
        asset.name.toLowerCase().endsWith(".apk") &&
        typeof asset.browser_download_url === "string"
      );

      if (!apk) return;

      const version = release.tag_name || release.name || "الأحدث";
      const date = formatArabicDate(release.published_at);
      setDownloadLinks(
        apk.browser_download_url,
        "تنزيل APK مباشرة",
        `الإصدار ${version}${date ? ` · نُشر ${date}` : ""} · ملف APK من الإصدار الرسمي.`,
        "أحدث إصدار منشور"
      );
    } catch (_) {
      // Keep the verified release URL above if the API is unavailable.
    }
  }

  loadLatestRelease();
})();
