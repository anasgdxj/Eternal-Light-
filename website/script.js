(() => {
  "use strict";

  const LATEST_APK_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk";
  const RELEASES_API = "https://noor-alabad.pages.dev/update.json";
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const year = $("#current-year");
  if (year) year.textContent = String(new Date().getFullYear());

  const root = document.documentElement;
  const themeButton = $("#theme-toggle");
  const themeMeta = $('meta[name="theme-color"]');

  try {
    const savedTheme = localStorage.getItem("noor-site-theme");
    if (savedTheme === "light" || savedTheme === "dark") root.dataset.theme = savedTheme;
  } catch (_) {}

  const syncTheme = () => {
    const dark = root.dataset.theme === "dark";
    if (themeMeta) themeMeta.setAttribute("content", dark ? "#071914" : "#f3efe4");
    if (themeButton) {
      themeButton.setAttribute("aria-pressed", String(dark));
      themeButton.setAttribute("aria-label", dark ? "تفعيل الوضع الصباحي" : "تفعيل الوضع الليلي");
      themeButton.title = dark ? "الوضع الليلي · اضغط للتبديل" : "الوضع الصباحي · اضغط للتبديل";
    }
  };

  if (themeButton) {
    themeButton.addEventListener("click", () => {
      root.dataset.theme = root.dataset.theme === "dark" ? "light" : "dark";
      syncTheme();
      try { localStorage.setItem("noor-site-theme", root.dataset.theme); } catch (_) {}
    });
  }
  syncTheme();

  const header = $(".site-header");
  const progress = $("#scroll-progress");
  let scrollQueued = false;
  const updateScroll = () => {
    const maxScroll = document.documentElement.scrollHeight - window.innerHeight;
    if (progress) progress.style.width = (maxScroll > 0 ? Math.min(100, (window.scrollY / maxScroll) * 100) : 0) + "%";
    if (header) header.classList.toggle("is-scrolled", window.scrollY > 12);
    scrollQueued = false;
  };
  window.addEventListener("scroll", () => {
    if (scrollQueued) return;
    scrollQueued = true;
    window.requestAnimationFrame(updateScroll);
  }, { passive: true });
  updateScroll();

  const menuButton = $("#menu-toggle");
  const mobileNav = $("#mobile-nav");
  const closeMenu = ({ restoreFocus = false } = {}) => {
    if (!menuButton || !mobileNav) return;
    menuButton.setAttribute("aria-expanded", "false");
    menuButton.setAttribute("aria-label", "فتح القائمة");
    mobileNav.hidden = true;
    if (restoreFocus) menuButton.focus();
  };
  if (menuButton && mobileNav) {
    menuButton.addEventListener("click", () => {
      const opening = menuButton.getAttribute("aria-expanded") !== "true";
      menuButton.setAttribute("aria-expanded", String(opening));
      menuButton.setAttribute("aria-label", opening ? "إغلاق القائمة" : "فتح القائمة");
      mobileNav.hidden = !opening;
      if (opening) {
        const firstLink = $("a", mobileNav);
        if (firstLink) firstLink.focus();
      }
    });
    $$("a", mobileNav).forEach(link => link.addEventListener("click", () => closeMenu()));
    document.addEventListener("keydown", event => {
      if (event.key === "Escape" && !mobileNav.hidden) {
        event.preventDefault();
        closeMenu({ restoreFocus: true });
      }
    });
    document.addEventListener("pointerdown", event => {
      if (!mobileNav.hidden && !mobileNav.contains(event.target) && !menuButton.contains(event.target)) closeMenu();
    });
  }

  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const revealItems = $$("[data-reveal]");
  if ("IntersectionObserver" in window && !reduceMotion) {
    root.classList.add("has-motion");
    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add("is-visible");
        observer.unobserve(entry.target);
      });
    }, { threshold: 0.08, rootMargin: "0px 0px -18px 0px" });
    revealItems.forEach(item => observer.observe(item));
  } else {
    revealItems.forEach(item => item.classList.add("is-visible"));
  }

  const tabs = $$("[data-preview-tab]");
  const panels = $$("[data-preview-panel]");
  const activatePreview = tab => {
    const target = tab.dataset.previewTab;
    tabs.forEach(item => {
      const active = item === tab;
      item.classList.toggle("is-active", active);
      item.setAttribute("aria-selected", String(active));
      item.tabIndex = active ? 0 : -1;
    });
    panels.forEach(panel => {
      const active = panel.dataset.previewPanel === target;
      panel.hidden = !active;
      panel.classList.toggle("is-active", active);
    });
  };
  tabs.forEach((tab, index) => {
    tab.addEventListener("click", () => activatePreview(tab));
    tab.addEventListener("keydown", event => {
      let next = index;
      if (event.key === "ArrowLeft") next = (index + 1) % tabs.length;
      else if (event.key === "ArrowRight") next = (index - 1 + tabs.length) % tabs.length;
      else if (event.key === "Home") next = 0;
      else if (event.key === "End") next = tabs.length - 1;
      else return;
      event.preventDefault();
      activatePreview(tabs[next]);
      tabs[next].focus();
    });
  });

  const shareButton = $("#share-site");
  const shareStatus = $("#share-status");
  if (shareButton) {
    shareButton.addEventListener("click", async () => {
      const shareData = {
        title: document.title,
        text: "نُور الأَبَد — رفيقك الهادئ للقرآن والذكر",
        url: window.location.href
      };
      try {
        if (navigator.share) {
          await navigator.share(shareData);
          if (shareStatus) shareStatus.textContent = "تم فتح خيارات المشاركة.";
          return;
        }
        if (navigator.clipboard && window.isSecureContext) {
          await navigator.clipboard.writeText(shareData.url);
          if (shareStatus) shareStatus.textContent = "نُسخ رابط الموقع إلى الحافظة.";
          return;
        }
        const field = document.createElement("textarea");
        field.value = shareData.url;
        field.setAttribute("readonly", "");
        field.style.position = "fixed";
        field.style.opacity = "0";
        document.body.append(field);
        field.select();
        const copied = document.execCommand("copy");
        field.remove();
        if (shareStatus) shareStatus.textContent = copied ? "نُسخ رابط الموقع إلى الحافظة." : "انسخ رابط الموقع من شريط العنوان.";
      } catch (_) {
        if (shareStatus) shareStatus.textContent = "يمكنك نسخ رابط الموقع من شريط العنوان ومشاركته.";
      }
    });
  }

  const formatArabicDate = value => {
    if (!value) return "";
    try {
      const parsed = new Date(value);
      if (Number.isNaN(parsed.getTime())) return "";
      return new Intl.DateTimeFormat("ar", { dateStyle: "medium" }).format(parsed);
    } catch (_) { return ""; }
  };
  const setText = (selector, value) => {
    const element = $(selector);
    if (element) element.textContent = value;
  };
  const setReleaseStatus = (message, isError = false) => {
    const status = $("#release-status");
    if (status) {
      status.textContent = message;
      status.classList.toggle("is-error", isError);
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
  const resetReleaseUi = () => {
    setDownloadUrl(LATEST_APK_URL);
    setText("#hero-version", "الإصدار الرسمي");
    setText("#seal-version", "بيانات الإصدار غير متاحة");
    setText("#release-version", "تعذر التحقق من أحدث إصدار");
    setText("#download-detail", "رابط APK الرسمي الثابت متاح للتنزيل. لم نتمكن من تأكيد رقم إصدار أحدث.");
    setText("#build-status", "رابط التنزيل الرسمي متاح · الإصدار غير متحقق");
    setReleaseStatus("رابط التنزيل الرسمي · تعذر تحديث البيان", true);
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

      if (!release || !Number.isInteger(release.versionCode) ||
          typeof release.versionName !== "string" || !release.versionName.trim() ||
          typeof release.sha256 !== "string" || !/^[a-f0-9]{64}$/i.test(release.sha256) ||
          typeof release.downloadUrl !== "string") {
        throw new Error("Invalid release manifest");
      }

      const download = new URL(release.downloadUrl, window.location.origin);
      const trustedOrigin = new URL(RELEASES_API).origin;
      if (download.protocol !== "https:" ||
          (download.origin !== window.location.origin && download.origin !== trustedOrigin)) {
        throw new Error("Untrusted release URL");
      }

      setDownloadUrl(download.href);
      const versionName = release.versionName.trim();
      setText("#hero-version", "الإصدار " + versionName);
      setText("#seal-version", "الإصدار " + versionName);
      setText("#release-version", versionName + " · رمز البناء " + release.versionCode);
      setText("#download-detail", "ملف APK رسمي · بصمة SHA-256 متاحة للتحقق داخل بيان الإصدار.");
      setText("#build-status", "تم التحقق من بيان الإصدار الرسمي");
      const published = formatArabicDate(release.publishedAt);
      setReleaseStatus(published ? "آخر تحديث منشور · " + published : "بيان الإصدار الرسمي محدّث");
    } catch (_) {
      resetReleaseUi();
    } finally {
      window.clearTimeout(timeout);
    }
  }

  resetReleaseUi();
  loadLatestRelease();
})();