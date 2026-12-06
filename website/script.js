(() => {
  "use strict";

  const REPOSITORY = "anasgdxj/Eternal-Light-";
  const RELEASES_URL = `https://github.com/${REPOSITORY}/releases`;
  const WORKFLOW_URL = `https://github.com/${REPOSITORY}/actions/workflows/android-release.yml`;
  const RELEASE_APK_URL = "https://github.com/anasgdxj/Eternal-Light-/releases/download/v1.0-1/app-release.apk";
  const FALLBACK_RUN_URL = RELEASE_APK_URL;
  const API_ROOT = `https://api.github.com/repos/${REPOSITORY}`;

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const year = $("#current-year");
  if (year) year.textContent = String(new Date().getFullYear());

  const header = $(".site-header");
  const progressBar = $("#scroll-progress");
  const updateScrollState = () => {
    const scrollable = document.documentElement.scrollHeight - window.innerHeight;
    const progress = scrollable > 0 ? (window.scrollY / scrollable) * 100 : 0;
    if (progressBar) progressBar.style.width = `${Math.min(100, Math.max(0, progress))}%`;
    if (header) header.classList.toggle("is-scrolled", window.scrollY > 14);
  };
  window.addEventListener("scroll", updateScrollState, { passive: true });
  updateScrollState();

  const menuButton = $("#menu-toggle");
  const mobileNav = $("#mobile-nav");
  if (menuButton && mobileNav) {
    menuButton.addEventListener("click", () => {
      const isOpen = menuButton.getAttribute("aria-expanded") === "true";
      menuButton.setAttribute("aria-expanded", String(!isOpen));
      mobileNav.hidden = isOpen;
    });
    $$("a", mobileNav).forEach(link => link.addEventListener("click", () => {
      mobileNav.hidden = true;
      menuButton.setAttribute("aria-expanded", "false");
    }));
  }

  const themeButton = $("#theme-toggle");
  const root = document.documentElement;
  let savedTheme = null;
  try { savedTheme = localStorage.getItem("noor-site-theme"); } catch (_) {}
  if (savedTheme === "light" || savedTheme === "dark") {
    root.dataset.theme = savedTheme === "light" ? "light" : "dark";
  }
  if (themeButton) {
    themeButton.addEventListener("click", () => {
      const next = root.dataset.theme === "light" ? "dark" : "light";
      root.dataset.theme = next;
      try { localStorage.setItem("noor-site-theme", next); } catch (_) {}
      const metaTheme = $('meta[name="theme-color"]');
      if (metaTheme) metaTheme.setAttribute("content", next === "light" ? "#faf6ee" : "#070b14");
    });
  }

  const revealElements = $$("[data-reveal]");
  if ("IntersectionObserver" in window && !window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          entry.target.classList.add("is-visible");
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12, rootMargin: "0px 0px -35px 0px" });
    revealElements.forEach(element => observer.observe(element));
  } else {
    revealElements.forEach(element => element.classList.add("is-visible"));
  }

  function setDownloadLinks(url, label, detail, status) {
    $$("[data-download-link]").forEach(link => {
      link.href = url;
      link.target = "_blank";
      link.rel = "noopener noreferrer";
    });
    $$("[data-download-label]").forEach(node => { node.textContent = label; });
    const headerLabel = $(".header-download span:first-child");
    if (headerLabel) headerLabel.textContent = "تنزيل التطبيق";
    const detailNode = $("#download-detail");
    if (detailNode) detailNode.textContent = detail;
    const statusNode = $("#build-status");
    if (statusNode) statusNode.textContent = status;
  }

  const arabicDate = value => {
    try {
      return new Intl.DateTimeFormat("ar", { dateStyle: "medium" }).format(new Date(value));
    } catch (_) {
      return "";
    }
  };

  async function loadOfficialDownload() {
    const timeout = AbortSignal.timeout ? AbortSignal.timeout(6500) : undefined;
    const options = { headers: { Accept: "application/vnd.github+json" }, signal: timeout };

    try {
      const releaseResponse = await fetch(`${API_ROOT}/releases/latest`, options);
      if (releaseResponse.ok) {
        const release = await releaseResponse.json();
        const apk = (release.assets || []).find(asset => asset.name.toLowerCase().endsWith(".apk"));
        if (apk && apk.browser_download_url) {
          setDownloadLinks(
            apk.browser_download_url,
            "تنزيل APK مباشرة",
            `الإصدار ${release.tag_name || release.name || "الأحدث"} · ملف APK من صفحة الإصدارات الرسمية.`,
            "إصدار منشور"
          );
          return;
        }
      }
    } catch (_) {
      // Continue to the latest verified Actions build.
    }

    try {
      const runsResponse = await fetch(
        `${API_ROOT}/actions/workflows/android-release.yml/runs?status=success&per_page=1`,
        options
      );
      if (runsResponse.ok) {
        const payload = await runsResponse.json();
        const run = (payload.workflow_runs || [])[0];
        if (run && run.id) {
          const artifactsResponse = await fetch(`${API_ROOT}/actions/runs/${run.id}/artifacts?per_page=100`, options);
          if (artifactsResponse.ok) {
            const artifactPayload = await artifactsResponse.json();
            const artifact = (artifactPayload.artifacts || []).find(item =>
              item.name === "noor-al-abad-release-apk" && !item.expired
            );
            if (artifact) {
              setDownloadLinks(
                run.html_url || FALLBACK_RUN_URL,
                "افتح تنزيل APK",
                `بناء موقّع ناجح بتاريخ ${arabicDate(run.updated_at || run.created_at)}. افتح صفحة البناء ثم اختر noor-al-abad-release-apk من قسم Artifacts.`,
                "بناء موقّع متاح"
              );
              return;
            }
          }
        }
      }
    } catch (_) {
      // Use the known successful build page when the GitHub API is unavailable.
    }

    setDownloadLinks(
      WORKFLOW_URL,
      "فتح صفحة الإصدارات",
      "تُعرض أحدث النسخ ونتائج البناء في GitHub. قد يتطلب تنزيل ملف البناء تسجيل الدخول إلى GitHub.",
      "تحقق من أحدث نسخة"
    );
  }

  setDownloadLinks(
    RELEASE_APK_URL,
    "تنزيل APK مباشرة",
    "الإصدار الرسمي v1.0-1 · تنزيل مباشر وآمن من GitHub Releases.",
    "إصدار منشور"
  );
  loadOfficialDownload();
})();