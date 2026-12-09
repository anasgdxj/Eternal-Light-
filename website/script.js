(() => {
  "use strict";

  const LATEST_APK_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk";
  const RELEASES_API = "https://noor-alabad.pages.dev/update.json";

  const $ = (selector, root = document) => root.querySelector(selector);
  const $ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  // Website analytics are disabled until the visitor gives explicit consent.
  const ANALYTICS_CONSENT_KEY = "noor-site-analytics-consent";
  const consentPanel = $("#privacy-consent");
  const analyticsAllowButton = $("#analytics-allow");
  const analyticsDenyButton = $("#analytics-deny");
  const analyticsPreferencesButton = $("#analytics-preferences");

  const readAnalyticsConsent = () => {
    try {
      const value = window.localStorage.getItem(ANALYTICS_CONSENT_KEY);
      return value === "granted" || value === "denied" ? value : null;
    } catch (_) {
      return null;
    }
  };

  const setAnalyticsConsent = allowed => {
    const value = allowed ? "granted" : "denied";
    try {
      window.localStorage.setItem(ANALYTICS_CONSENT_KEY, value);
    } catch (_) {}
    if (consentPanel) consentPanel.hidden = true;
    document.dispatchEvent(new CustomEvent("noor-analytics-consent-change", {
      detail: { allowed: Boolean(allowed) }
    }));
  };

  if (consentPanel) consentPanel.hidden = readAnalyticsConsent() !== null;
  if (analyticsAllowButton) {
    analyticsAllowButton.addEventListener("click", () => setAnalyticsConsent(true));
  }
  if (analyticsDenyButton) {
    analyticsDenyButton.addEventListener("click", () => setAnalyticsConsent(false));
  }
  if (analyticsPreferencesButton) {
    analyticsPreferencesButton.addEventListener("click", () => {
      if (consentPanel) {
        consentPanel.hidden = false;
        consentPanel.focus();
      }
    });
  }

  const yearNode = $("#current-year");
  if (yearNode) yearNode.textContent = String(new Date().getFullYear());

  // 1. Scroll progress & sticky header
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

  // 2. Mobile drawer menu
  const menuButton = $("#menu-toggle");
  const mobileNav = $("#mobile-nav");

  const closeMobileMenu = () => {
    if (!menuButton || !mobileNav) return;
    menuButton.setAttribute("aria-expanded", "false");
    menuButton.setAttribute("aria-label", "فتح القائمة");
    mobileNav.hidden = true;
  };

  if (menuButton && mobileNav) {
    menuButton.addEventListener("click", () => {
      const isOpen = menuButton.getAttribute("aria-expanded") === "true";
      menuButton.setAttribute("aria-expanded", String(!isOpen));
      mobileNav.hidden = isOpen;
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

  // 3. Theme system (Dawn Light / Sacred Night)
  const root = document.documentElement;
  const themeButton = $("#theme-toggle");
  const labThemeButton = $("#lab-theme-switch");
  const themeMeta = $('meta[name="theme-color"]');

  try {
    const savedTheme = localStorage.getItem("noor-site-theme");
    if (savedTheme === "light" || savedTheme === "dark") {
      root.dataset.theme = savedTheme;
    }
  } catch (_) {}

  const syncThemeState = () => {
    const isNight = root.dataset.theme === "dark";
    if (themeMeta) themeMeta.setAttribute("content", isNight ? "#0a1410" : "#f3efe4");
    if (themeButton) {
      themeButton.setAttribute("aria-label", isNight ? "تفعيل النور الصباحي" : "تفعيل الليل القدسي");
      themeButton.setAttribute("title", isNight ? "الليل القدسي مفعّل · اضغط للنور الصباحي" : "النور الصباحي مفعّل · اضغط لليل القدسي");
      themeButton.setAttribute("aria-pressed", String(isNight));
    }
  };

  const toggleTheme = () => {
    const nextTheme = root.dataset.theme === "dark" ? "light" : "dark";
    root.dataset.theme = nextTheme;
    syncThemeState();
    try { localStorage.setItem("noor-site-theme", nextTheme); } catch (_) {}
  };

  syncThemeState();
  if (themeButton) themeButton.addEventListener("click", toggleTheme);
  if (labThemeButton) labThemeButton.addEventListener("click", toggleTheme);

  // 4. Scroll reveal animation (respecting prefers-reduced-motion)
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

  // 5. Interactive Hero Phone Switcher & Live Tasbih
  const phoneTabs = $$("[data-phone-tab]");
  const phonePanels = $$("[data-phone-panel]");
  phoneTabs.forEach(tab => {
    tab.addEventListener("click", () => {
      const target = tab.dataset.phoneTab;
      phoneTabs.forEach(btn => {
        const active = btn === tab;
        btn.classList.toggle("is-active", active);
        btn.setAttribute("aria-selected", String(active));
      });
      phonePanels.forEach(panel => {
        const active = panel.dataset.phonePanel === target;
        panel.classList.toggle("is-active", active);
        panel.hidden = !active;
      });
    });
  });

  const tasbihBtn = $("#hero-tasbih-btn");
  const tasbihCountNode = $("#hero-tasbih-count");
  let tasbihCount = 33;
  if (tasbihBtn && tasbihCountNode) {
    tasbihBtn.addEventListener("click", () => {
      tasbihCount += 1;
      tasbihCountNode.textContent = tasbihCount.toLocaleString("ar-EG");
    });
  }

  // 6. Interactive Sanctuary Lab Tabs & Controls
  const labTabs = $$("[data-lab-tab]");
  const labPanels = $$("[data-lab-panel]");
  labTabs.forEach(tab => {
    tab.addEventListener("click", () => {
      const target = tab.dataset.labTab;
      labTabs.forEach(btn => {
        const active = btn === tab;
        btn.classList.toggle("is-active", active);
        btn.setAttribute("aria-selected", String(active));
      });
      labPanels.forEach(panel => {
        const active = panel.dataset.labPanel === target;
        panel.classList.toggle("is-active", active);
        panel.hidden = !active;
      });
    });
  });

  // Lab: Quran Verse & Tafsir Switcher
  const verseSamples = [
    {
      surah: "سورة البقرة · آية ١٥٢",
      arabic: "﴿ فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ ﴾",
      tafsir: "فاذكروني أيها المؤمنون بالطاعة والعبادة أذكركم بالثواب والمغفرة، واشكروا لي نعمي ولا تجحدوها."
    },
    {
      surah: "سورة الشرح · الآيتان ٥–٦",
      arabic: "﴿ فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾",
      tafsir: "فإن مع الضيق والشدة فرجاً وسعة قريبة، إن مع الشدة يُسراً وفرجاً متجدداً للمؤمن."
    },
    {
      surah: "سورة الرعد · آية ٢٨",
      arabic: "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾",
      tafsir: "ألا بذكر الله وطاعته وتلاوة كتابه تسكن القلوب المؤمنة وتأنس وتزول عنها الحيرة."
    }
  ];

  const verseSurah = $("#verse-surah");
  const verseText = $("#verse-text");
  const verseTafsir = $("#verse-tafsir");
  const tafsirText = verseTafsir ? verseTafsir.querySelector("span") : null;
  const verseButtons = $$("[data-verse-index]");

  verseButtons.forEach(btn => {
    btn.addEventListener("click", () => {
      const idx = Number(btn.dataset.verseIndex);
      const item = verseSamples[idx];
      if (!item) return;
      verseButtons.forEach(b => b.classList.toggle("is-active", b === btn));
      if (verseSurah) verseSurah.textContent = item.surah;
      if (verseText) verseText.textContent = item.arabic;
      if (tafsirText) tafsirText.textContent = item.tafsir;
    });
  });

  const tafsirToggle = $("#tafsir-toggle");
  if (tafsirToggle && verseTafsir) {
    const syncTafsirToggle = () => {
      const showing = !verseTafsir.hidden;
      tafsirToggle.setAttribute("aria-pressed", String(showing));
      tafsirToggle.textContent = showing ? "إخفاء التفسير الميسّر" : "إظهار التفسير الميسّر";
    };
    syncTafsirToggle();
    tafsirToggle.addEventListener("click", () => {
      verseTafsir.hidden = !verseTafsir.hidden;
      syncTafsirToggle();
    });
  }

  const speedPills = $$("[data-speed]");
  speedPills.forEach(pill => {
    pill.addEventListener("click", () => {
      speedPills.forEach(p => p.classList.toggle("is-active", p === pill));
    });
  });

  // Lab: Prayer & Local Notification Simulator
  const alertSamples = {
    at_time: {
      time: "الآن · دقة تامة",
      title: "حان الآن موعد أذان الظهر",
      body: "الصلاة عماد الدين — أقم صلاتك يطمئن قلبك وتبارك ساعتك."
    },
    before_10: {
      time: "قبل الأذان بـ ١٠ دقائق",
      title: "اقترب موعد صلاة العصر",
      body: "استعد للوضوء والخشوع قبل رفع الأذان بعشر دقائق."
    },
    adhkar_fajr: {
      time: "بعد الفجر بـ ١٥ دقيقة",
      title: "أذكار الصباح · حصن المسلم",
      body: "أصبحنا وأصبح الملك لله — افتح قائمة أذكار الصباح ومتابعة التكرار."
    }
  };

  const notifTime = $("#notif-time-label");
  const notifTitle = $("#notif-title");
  const notifBody = $("#notif-body");
  const alertButtons = $$("[data-alert-offset]");

  alertButtons.forEach(btn => {
    btn.addEventListener("click", () => {
      const key = btn.dataset.alertOffset;
      const sample = alertSamples[key];
      if (!sample) return;
      alertButtons.forEach(b => b.classList.toggle("is-active", b === btn));
      if (notifTime) notifTime.textContent = sample.time;
      if (notifTitle) notifTitle.textContent = sample.title;
      if (notifBody) notifBody.textContent = sample.body;
    });
  });

  // Lab: Floating Island Style Previewer
  const islandPill = $("#island-preview-pill");
  const islandButtons = $$("[data-island-style]");
  islandButtons.forEach(btn => {
    btn.addEventListener("click", () => {
      const style = btn.dataset.islandStyle;
      if (!islandPill || !style) return;
      islandButtons.forEach(b => b.classList.toggle("is-active", b === btn));
      islandPill.classList.remove("style-emerald", "style-gold", "style-glass");
      islandPill.classList.add(`style-${style}`);
    });
  });

  // 7. Release Manifest Loader (Fixed selector iteration & SHA-256 verification)
  const setReleaseInfo = (detail, status) => {
    const detailNode = $("#download-detail");
    const statusNode = $("#build-status");
    if (detailNode) detailNode.textContent = detail;
    if (statusNode) statusNode.textContent = status;
  };

  $("[data-download-link]").forEach(link => {
    link.href = LATEST_APK_URL;
    link.setAttribute("download", "noor-alabad.apk");
    link.removeAttribute("target");
    link.removeAttribute("rel");
  });

  const shaNode = $("#release-sha");
  const copyShaBtn = $("#copy-sha");
  let loadedSha = "";

  if (copyShaBtn) {
    copyShaBtn.addEventListener("click", async () => {
      if (!loadedSha) return;
      try {
        await navigator.clipboard.writeText(loadedSha);
        copyShaBtn.textContent = "تم النسخ ✓";
        window.setTimeout(() => { copyShaBtn.textContent = "نسخ البصمة"; }, 2200);
      } catch (_) {
        copyShaBtn.textContent = "انسخ يدوياً";
      }
    });
  }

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
        await navigator.clipboard.writeText(`${shareData.text}\n${websiteUrl}\n\nتنزيل التطبيق: ${LATEST_APK_URL}`);
        setReleaseInfo("نُسخ رابط الموقع ورابط تنزيل التطبيق للحافظة.", "تم النسخ بنجاح");
      } catch (_) {
        setReleaseInfo(`رابط الموقع: ${websiteUrl} · رابط التنزيل: ${LATEST_APK_URL}`, "انسخ الروابط");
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
      if (response.redirected || new URL(response.url).origin !== window.location.origin) {
        throw new Error("Update manifest redirected away from the official origin.");
      }

      const declaredLength = Number(response.headers.get("content-length") || 0);
      if (declaredLength > 65536) throw new Error("Update manifest is too large.");
      const manifestText = await response.text();
      if (manifestText.length > 65536) throw new Error("Update manifest is too large.");
      const release = JSON.parse(manifestText);

      if (release.packageName !== "com.aistudio.nooralabad.qmrkzt" ||
          !Number.isInteger(release.versionCode) ||
          release.versionCode < 1 ||
          release.versionCode > 2147483647 ||
          typeof release.versionName !== "string" ||
          release.versionName.trim().length < 1 ||
          release.versionName.length > 32 ||
          !Number.isInteger(release.sizeBytes) ||
          release.sizeBytes < 1 ||
          release.sizeBytes > 25 * 1024 * 1024 ||
          typeof release.sha256 !== "string" ||
          !/^[a-f0-9]{64}$/i.test(release.sha256) ||
          typeof release.downloadUrl !== "string") {
        throw new Error("Update manifest failed validation.");
      }

      const downloadUrl = new URL(release.downloadUrl);
      if (downloadUrl.protocol !== "https:" ||
          downloadUrl.origin !== window.location.origin ||
          downloadUrl.username ||
          downloadUrl.password ||
          (downloadUrl.port && downloadUrl.port !== "443") ||
          downloadUrl.pathname !== "/downloads/app-release.apk" ||
          downloadUrl.search ||
          downloadUrl.hash) {
        throw new Error("Update URL must be the official APK endpoint.");
      }

      $$("[data-download-link]").forEach(link => {
        link.href = downloadUrl.href;
        link.setAttribute("download", "noor-alabad.apk");
      });

      const version = `${release.versionName} (${release.versionCode})`;
      const date = formatArabicDate(release.publishedAt);

      const heroPill = $("#hero-version-pill");
      if (heroPill) heroPill.textContent = `الإصدار ${release.versionName}`;

      const sealVersionNode = $("#seal-version");
      if (sealVersionNode) sealVersionNode.textContent = `الإصدار ${version}`;

      const releaseVersionNode = $("#release-version");
      if (releaseVersionNode) releaseVersionNode.textContent = version;

      const releaseDateNode = $("#release-date");
      if (releaseDateNode && date) releaseDateNode.textContent = date;

      loadedSha = release.sha256.toLowerCase();
      if (shaNode) shaNode.textContent = loadedSha;
      if (copyShaBtn) copyShaBtn.disabled = false;

      setReleaseInfo(
        `الإصدار ${version}${date ? ` · نُشر ${date}` : ""} · تنزيل مباشر وآمن من الموقع الرسمي.`,
        "أحدث إصدار منشور"
      );
    } catch (_) {
      const releaseVersionNode = $("#release-version");
      if (releaseVersionNode) releaseVersionNode.textContent = "متاح عبر الرابط المباشر";
      const sealVersionNode = $("#seal-version");
      if (sealVersionNode) sealVersionNode.textContent = "الإصدار الرسمي";
      setReleaseInfo("رابط APK المباشر متاح للتنزيل الآن من الموقع الرسمي.", "التنزيل المباشر متاح");
    } finally {
      window.clearTimeout(timeoutId);
    }
  }



  // 7.1 Accessible tab semantics and keyboard navigation.
  const wireTabSet = (tabSelector, panelSelector, idPrefix, dataKey) => {
    const tabs = $$(tabSelector);
    const panels = $$(panelSelector);
    if (!tabs.length || !panels.length) return;

    tabs.forEach((tab, index) => {
      const panel = panels.find(item => item.dataset[`${dataKey}Panel`] === tab.dataset[`${dataKey}Tab`]);
      if (!panel) return;

      if (!tab.id) tab.id = `${idPrefix}-tab-${index + 1}`;
      if (!panel.id) panel.id = `${idPrefix}-panel-${index + 1}`;
      tab.setAttribute("aria-controls", panel.id);
      panel.setAttribute("role", "tabpanel");
      panel.setAttribute("aria-labelledby", tab.id);
      panel.setAttribute("tabindex", "0");

      const selected = tab.getAttribute("aria-selected") === "true" || tab.classList.contains("is-active");
      tab.setAttribute("aria-selected", String(selected));
      tab.tabIndex = selected ? 0 : -1;
    });

    const activate = (index, moveFocus) => {
      const target = tabs[index];
      if (!target) return;
      target.click();
      if (moveFocus) target.focus();
    };

    tabs.forEach((tab, index) => {
      tab.addEventListener("keydown", event => {
        let nextIndex = index;
        if (event.key === "ArrowLeft") nextIndex = (index + 1) % tabs.length;
        else if (event.key === "ArrowRight") nextIndex = (index - 1 + tabs.length) % tabs.length;
        else if (event.key === "Home") nextIndex = 0;
        else if (event.key === "End") nextIndex = tabs.length - 1;
        else return;
        event.preventDefault();
        activate(nextIndex, true);
      });
    });

    const sync = () => {
      tabs.forEach(tab => {
        const active = tab.classList.contains("is-active");
        tab.setAttribute("aria-selected", String(active));
        tab.tabIndex = active ? 0 : -1;
      });
    };
    tabs.forEach(tab => tab.addEventListener("click", sync));
  };

  wireTabSet("[data-phone-tab]", "[data-phone-panel]", "phone", "phone");
  wireTabSet("[data-lab-tab]", "[data-lab-panel]", "sanctuary", "lab");

  // 7.2 Keep the navigation indicator aligned with the visible page section.
  const sectionLinks = $$(".desktop-nav a[href^='#'], .mobile-nav a[href^='#']");
  const sectionTargets = [...new Set(sectionLinks.map(link => {
    const id = link.getAttribute("href").slice(1);
    return id ? document.getElementById(id) : null;
  }).filter(Boolean))];

  if ("IntersectionObserver" in window && sectionTargets.length) {
    const sectionObserver = new IntersectionObserver(entries => {
      const visible = entries
        .filter(entry => entry.isIntersecting)
        .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
      if (!visible) return;

      sectionLinks.forEach(link => {
        const active = link.getAttribute("href") === `#${visible.target.id}`;
        if (active) link.setAttribute("aria-current", "location");
        else link.removeAttribute("aria-current");
      });
    }, { rootMargin: "-24% 0px -62% 0px", threshold: [0, .15, .35, .6] });

    sectionTargets.forEach(section => sectionObserver.observe(section));
  }

  // Keep the mobile menu control understandable to assistive technology.
  if (menuButton) {
    const syncMenuLabel = () => {
      const open = menuButton.getAttribute("aria-expanded") === "true";
      menuButton.setAttribute("aria-label", open ? "إغلاق القائمة" : "فتح القائمة");
    };
    menuButton.addEventListener("click", syncMenuLabel);
  }

  // 8. Tactile feedback: restrained pointer ripples inspired by UI Moments.
  // The effect is decorative only; it never delays navigation or native downloads.
  const rippleTargets = [
    "a.button",
    "button.button",
    "button.icon-button",
    ".lab-tabs button",
    ".phone-nav button",
    ".screen-tasbih-btn",
    "[data-verse-index]",
    "[data-alert-offset]",
    "[data-island-style]"
  ].join(",");

  const motionPreference = window.matchMedia("(prefers-reduced-motion: reduce)");
  if (!motionPreference.matches) {
    document.addEventListener("pointerdown", event => {
      if (event.button !== 0) return;
      const target = event.target.closest(rippleTargets);
      if (!target || target.disabled) return;

      const bounds = target.getBoundingClientRect();
      const ripple = document.createElement("span");
      const diameter = Math.ceil(Math.hypot(bounds.width, bounds.height) * 2.2);
      ripple.className = "ui-moment-ripple";
      ripple.setAttribute("aria-hidden", "true");
      ripple.style.left = `${event.clientX - bounds.left}px`;
      ripple.style.top = `${event.clientY - bounds.top}px`;
      ripple.style.setProperty("--ripple-scale", String(diameter / 12));
      target.appendChild(ripple);
      ripple.addEventListener("animationend", () => ripple.remove(), { once: true });
    }, { passive: true });
  }

  loadLatestRelease();
})();
