(() => {
  "use strict";

  // رابط APK الفعلي: حدّث هذا المسار عند تغيير اسم/مكان الملف، أو دع update.json يزوّد الرابط الرسمي.
  const LATEST_APK_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk";
  const RELEASES_API = "https://noor-alabad.pages.dev/update.json";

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
      if (!mobileNav.hidden && !mobileNav.contains(event.target) && !menuButton.contains(event.target)) closeMobileMenu();
    });
  }

  const themeButton = $("#theme-toggle");
  const root = document.documentElement;
  const themeMeta = $('meta[name="theme-color"]');

  try {
    const savedTheme = localStorage.getItem("noor-site-theme");
    if (savedTheme === "light" || savedTheme === "dark") root.dataset.theme = savedTheme;
  } catch (_) {}

  const updateThemeMeta = () => {
    const isNight = root.dataset.theme === "dark";
    if (themeMeta) themeMeta.setAttribute("content", isNight ? "#0d1511" : "#f7f5ef");
    if (themeButton) {
      themeButton.setAttribute("aria-label", isNight ? "تفعيل النور الصباحي" : "تفعيل الليل القدسي");
      themeButton.setAttribute("title", isNight ? "الليل القدسي مفعّل · اضغط للنور الصباحي" : "النور الصباحي مفعّل · اضغط لليل القدسي");
      themeButton.setAttribute("aria-pressed", String(isNight));
    }
  };
  updateThemeMeta();

  if (themeButton) {
    themeButton.addEventListener("click", () => {
      const nextTheme = root.dataset.theme === "dark" ? "light" : "dark";
      root.dataset.theme = nextTheme;
      themeButton.setAttribute("aria-label", nextTheme === "dark" ? "تفعيل المظهر الفاتح" : "تفعيل المظهر الداكن");
      themeButton.setAttribute("aria-pressed", String(nextTheme === "dark"));
      updateThemeMeta();
      try { localStorage.setItem("noor-site-theme", nextTheme); } catch (_) {}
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

  const setReleaseInfo = (detail, status) => {
    const detailNode = $("#download-detail");
    const statusNode = $("#build-status");
    if (detailNode) detailNode.textContent = detail;
    if (statusNode) statusNode.textContent = status;
  };

  // Stable GitHub endpoint: always resolves to the APK attached to the latest
  // published release. It remains functional even if the releases API is down.
  $$("[data-download-link]").forEach(link => {
    link.href = LATEST_APK_URL;
    link.removeAttribute("target");
    link.removeAttribute("rel");
  });
  setReleaseInfo("تنزيل مباشر لأحدث إصدار Android من الموقع الرسمي.", "أحدث إصدار منشور");

  const shareSiteButton = $("#share-site");
  if (shareSiteButton) {
    shareSiteButton.addEventListener("click", async () => {
      const websiteUrl = window.location.origin + window.location.pathname;
      const shareData = {
        title: "نُور الأَبَد",
        text: "تعرّف على نُور الأَبَد، رفيق القرآن الكريم والأذكار ومواقيت الصلاة.",
        url: websiteUrl
      };

      if (navigator.share) {
        try {
          await navigator.share(shareData);
          setReleaseInfo("تم فتح نافذة مشاركة الموقع الرسمي.", "مشاركة نُور الأَبَد");
          return;
        } catch (error) {
          if (error && error.name === "AbortError") return;
        }
      }

      try {
        await navigator.clipboard.writeText(
          `${shareData.text}\n${websiteUrl}\n\nتنزيل التطبيق: ${LATEST_APK_URL}`
        );
        setReleaseInfo("نُسخ رابط الموقع ورابط تنزيل التطبيق. أرسلهما لمن تريد.", "تم نسخ روابط المشاركة");
      } catch (_) {
        setReleaseInfo(
          `رابط الموقع: ${websiteUrl} · رابط التنزيل: ${LATEST_APK_URL}`,
          "انسخ روابط المشاركة"
        );
      }
    });
  }

  const formatArabicDate = value => {
    if (!value) return "";
    try { return new Intl.DateTimeFormat("ar", { dateStyle: "medium" }).format(new Date(value)); }
    catch (_) { return ""; }
  };

  async function loadLatestRelease() {
    const controller = new AbortController();
    const timeoutId = window.setTimeout(() => controller.abort(), 7000);
    try {
      const response = await fetch(RELEASES_API, {
        headers: { Accept: "application/json" },
        cache: "no-store",
        signal: controller.signal
      });
      if (!response.ok) throw new Error(`Update manifest returned ${response.status}`);

      const release = await response.json();
      if (!Number.isInteger(release.versionCode) || typeof release.versionName !== "string" ||
          typeof release.sha256 !== "string" || !/^[a-f0-9]{64}$/i.test(release.sha256) ||
          typeof release.downloadUrl !== "string") {
        throw new Error("Update manifest failed validation.");
      }

      const downloadUrl = new URL(release.downloadUrl, window.location.origin);
      if (downloadUrl.origin !== window.location.origin) {
        throw new Error("Update URL must use the official website origin.");
      }
      $("[data-download-link]").forEach(link => {
        link.href = downloadUrl.href;
        link.setAttribute("download", "noor-alabad.apk");
      });

      const version = `${release.versionName} (${release.versionCode})`;
      const versionNode = $("#seal-version");
      if (versionNode) versionNode.textContent = `الإصدار ${version}`;
      const releaseVersionNode = $("#release-version");
      if (releaseVersionNode) releaseVersionNode.textContent = version;
      const releaseVersionNode = $("#release-version");
      if (releaseVersionNode) releaseVersionNode.textContent = version;
      const date = formatArabicDate(release.publishedAt);
      setReleaseInfo(
        `الإصدار ${version}${date ? ` · نُشر ${date}` : ""} · تنزيل مباشر وآمن من الموقع الرسمي.`,
        "أحدث إصدار منشور"
      );
    } catch (_) {
      // Do not replace the working latest/download endpoint when metadata fails.
      const versionNode = $("#seal-version");
      if (versionNode) versionNode.textContent = "الإصدار 1.1.9 (13)";
      const releaseVersionNode = $("#release-version");
      if (releaseVersionNode) releaseVersionNode.textContent = "1.1.9 · 13";
      setReleaseInfo("رابط التنزيل المباشر من الموقع الرسمي.", "رابط التنزيل المباشر");
    } finally {
      window.clearTimeout(timeoutId);
    }
  }

  loadLatestRelease();
})();
