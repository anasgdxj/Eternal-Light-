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
      window.dispatchEvent(new CustomEvent("noor:themechange", { detail: { theme: root.dataset.theme } }));
    });
  }
  syncTheme();

  const reduceMotionQuery = window.matchMedia("(prefers-reduced-motion: reduce)");
  const finePointer = window.matchMedia("(hover: hover) and (pointer: fine)").matches;
  const isMotionReducedOrPaused = () => (
    reduceMotionQuery.matches || root.dataset.motionPaused === "true"
  );

  // Restore manual motion preference if saved
  try {
    const savedMotion = localStorage.getItem("noor-site-motion");
    if (savedMotion === "paused") {
      root.dataset.motionPaused = "true";
    }
  } catch (_) {}

  // Hero spotlight: keep only the newest pointer sample and cancel stale work.
  const heroSpotlight = $(".keynote-hero");
  let heroSpotlightFrame = 0;
  let latestHeroPointer = null;
  const clearHeroSpotlight = () => {
    if (heroSpotlightFrame) window.cancelAnimationFrame(heroSpotlightFrame);
    heroSpotlightFrame = 0;
    latestHeroPointer = null;
    heroSpotlight?.classList.remove("has-pointer-focus");
  };

  if (finePointer) {
    if (heroSpotlight) {
      const updateHeroSpotlight = event => {
        if (isMotionReducedOrPaused()) {
          clearHeroSpotlight();
          return;
        }

        latestHeroPointer = { clientX: event.clientX, clientY: event.clientY };
        if (heroSpotlightFrame) return;

        heroSpotlightFrame = window.requestAnimationFrame(() => {
          heroSpotlightFrame = 0;
          if (isMotionReducedOrPaused() || !latestHeroPointer) {
            if (isMotionReducedOrPaused()) clearHeroSpotlight();
            return;
          }

          const pointer = latestHeroPointer;
          latestHeroPointer = null;
          const rect = heroSpotlight.getBoundingClientRect();
          if (!rect.width || !rect.height) {
            clearHeroSpotlight();
            return;
          }

          const x = ((pointer.clientX - rect.left) / rect.width) * 100;
          const y = ((pointer.clientY - rect.top) / rect.height) * 100;
          heroSpotlight.style.setProperty("--pointer-x", x.toFixed(2) + "%");
          heroSpotlight.style.setProperty("--pointer-y", y.toFixed(2) + "%");
          heroSpotlight.classList.add("has-pointer-focus");
        });
      };

      heroSpotlight.addEventListener("pointermove", updateHeroSpotlight, { passive: true });
      heroSpotlight.addEventListener("pointerleave", clearHeroSpotlight, { passive: true });
      if (typeof reduceMotionQuery.addEventListener === "function") {
        reduceMotionQuery.addEventListener("change", event => {
          if (event.matches) clearHeroSpotlight();
        });
      } else if (typeof reduceMotionQuery.addListener === "function") {
        reduceMotionQuery.addListener(event => {
          if (event.matches) clearHeroSpotlight();
        });
      }
    }

    let activeSpotSurface = null;
    let spotFrame = 0;
    let lastSpotEvent = null;

    document.addEventListener("pointermove", event => {
      if (isMotionReducedOrPaused()) return;
      const surface = event.target.closest?.(".spotlight-surface");
      if (!surface) {
        if (activeSpotSurface) {
          activeSpotSurface.removeAttribute("data-spot-active");
          activeSpotSurface = null;
        }
        return;
      }
      if (activeSpotSurface && activeSpotSurface !== surface) {
        activeSpotSurface.removeAttribute("data-spot-active");
      }
      activeSpotSurface = surface;
      lastSpotEvent = event;
      if (spotFrame) return;
      spotFrame = window.requestAnimationFrame(() => {
        if (isMotionReducedOrPaused()) {
          activeSpotSurface?.removeAttribute("data-spot-active");
          activeSpotSurface = null;
          spotFrame = 0;
          return;
        }
        if (activeSpotSurface && lastSpotEvent) {
          const rect = activeSpotSurface.getBoundingClientRect();
          if (rect.width > 0 && rect.height > 0) {
            const sx = ((lastSpotEvent.clientX - rect.left) / rect.width) * 100;
            const sy = ((lastSpotEvent.clientY - rect.top) / rect.height) * 100;
            activeSpotSurface.style.setProperty("--spot-x", sx.toFixed(2) + "%");
            activeSpotSurface.style.setProperty("--spot-y", sy.toFixed(2) + "%");
            activeSpotSurface.setAttribute("data-spot-active", "true");
          }
        }
        spotFrame = 0;
      });
    }, { passive: true });
  }

  // Top Reading Scroll Progress Bar
  const progressBar = $("#scroll-progress-bar");
  if (progressBar) {
    let scrollFrame = 0;
    const updateScrollProgress = () => {
      const docHeight = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
      const ratio = Math.max(0, Math.min(1, window.scrollY / docHeight));
      progressBar.style.transform = `scaleX(${ratio.toFixed(4)})`;
      scrollFrame = 0;
    };
    window.addEventListener("scroll", () => {
      if (!scrollFrame) scrollFrame = window.requestAnimationFrame(updateScrollProgress);
    }, { passive: true });
    window.addEventListener("resize", () => {
      if (!scrollFrame) scrollFrame = window.requestAnimationFrame(updateScrollProgress);
    }, { passive: true });
    updateScrollProgress();
  }

  // Staggered Scroll Reveal ([data-reveal])
  const revealNodes = $$("[data-reveal]");
  if (revealNodes.length) {
    revealNodes.forEach(node => {
      const delay = Number(node.dataset.revealDelay || 0);
      if (delay > 0) node.style.setProperty("--reveal-delay", delay + "ms");
    });

    if ("IntersectionObserver" in window && !reduceMotionQuery.matches) {
      const revealObserver = new IntersectionObserver((entries, observer) => {
        entries.forEach(entry => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-revealed");
            observer.unobserve(entry.target);
          }
        });
      }, { threshold: 0.1, rootMargin: "0px 0px -28px 0px" });

      revealNodes.forEach(node => revealObserver.observe(node));
    } else {
      revealNodes.forEach(node => node.classList.add("is-revealed"));
    }
  }

  // 3D Tilt Preview Stage (Hero Phone & Cinema Stage Phone)
  const tiltStages = $$("[data-tilt-stage]");
  if (tiltStages.length && finePointer) {
    tiltStages.forEach(stage => {
      const container = stage.closest(".keynote-hero-device, .cinema-center-device") || stage;
      let tiltFrame = 0;
      let pointerX = 0.5;
      let pointerY = 0.5;

      const resetTilt = () => {
        stage.classList.remove("is-tilting");
        stage.style.setProperty("--tilt-rx", "0deg");
        stage.style.setProperty("--tilt-ry", "0deg");
        stage.style.setProperty("--glare-x", "50%");
        stage.style.setProperty("--glare-y", "25%");
      };

      container.addEventListener("pointermove", event => {
        if (isMotionReducedOrPaused()) {
          resetTilt();
          return;
        }
        const rect = stage.getBoundingClientRect();
        if (!rect.width || !rect.height) return;
        pointerX = Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width));
        pointerY = Math.max(0, Math.min(1, (event.clientY - rect.top) / rect.height));
        if (tiltFrame) return;

        tiltFrame = window.requestAnimationFrame(() => {
          if (isMotionReducedOrPaused()) {
            resetTilt();
            tiltFrame = 0;
            return;
          }
          const rx = ((0.5 - pointerY) * 14).toFixed(2);
          const ry = ((pointerX - 0.5) * 16).toFixed(2);
          stage.classList.add("is-tilting");
          stage.style.setProperty("--tilt-rx", rx + "deg");
          stage.style.setProperty("--tilt-ry", ry + "deg");
          stage.style.setProperty("--glare-x", (pointerX * 100).toFixed(1) + "%");
          stage.style.setProperty("--glare-y", (pointerY * 100).toFixed(1) + "%");
          tiltFrame = 0;
        });
      }, { passive: true });

      container.addEventListener("pointerleave", resetTilt, { passive: true });
    });
  }

  // Ambient HTML5 Canvas: Gentle Luminous Particles & Calm Stars
  const ambientCanvas = $("#noor-ambient-canvas");
  let ambientController = null;

  if (ambientCanvas && typeof ambientCanvas.getContext === "function") {
    const ctx = ambientCanvas.getContext("2d");
    if (ctx) {
      let width = 0;
      let height = 0;
      let dpr = 1;
      let particles = [];
      let rafId = 0;
      let cursor = { x: -9999, y: -9999, active: false };

      const seedParticles = () => {
        const isSmall = window.innerWidth <= 640;
        const count = isSmall ? 26 : 50;
        particles = [];
        for (let i = 0; i < count; i += 1) {
          const isStar = i % 3 === 0;
          particles.push({
            x: Math.random() * width,
            y: Math.random() * height,
            vx: (Math.random() - 0.5) * (isStar ? 0.14 : 0.24),
            vy: (Math.random() - 0.5) * (isStar ? 0.14 : 0.24) - 0.05,
            r: isStar ? 1.0 + Math.random() * 1.4 : 1.6 + Math.random() * 2.2,
            alpha: 0.22 + Math.random() * 0.52,
            phase: Math.random() * Math.PI * 2,
            twinkle: 0.012 + Math.random() * 0.018,
            tint: i % 5 === 0 ? "emerald" : "gold",
            isStar
          });
        }
      };

      const resizeCanvas = () => {
        dpr = Math.min(window.devicePixelRatio || 1, 1.75);
        width = window.innerWidth;
        height = window.innerHeight;
        ambientCanvas.width = Math.floor(width * dpr);
        ambientCanvas.height = Math.floor(height * dpr);
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        if (!particles.length) seedParticles();
      };

      const renderAmbient = (animate) => {
        ctx.clearRect(0, 0, width, height);
        const dark = root.dataset.theme !== "light";

        for (let i = 0; i < particles.length; i += 1) {
          const p = particles[i];
          if (animate) {
            p.phase += p.twinkle;
            p.x += p.vx;
            p.y += p.vy;

            if (cursor.active && finePointer) {
              const dx = cursor.x - p.x;
              const dy = cursor.y - p.y;
              const distSq = dx * dx + dy * dy;
              if (distSq > 64 && distSq < 28900) {
                const factor = 0.00028;
                p.x += dx * factor;
                p.y += dy * factor;
              }
            }

            if (p.x < -12) p.x = width + 12;
            else if (p.x > width + 12) p.x = -12;
            if (p.y < -12) p.y = height + 12;
            else if (p.y > height + 12) p.y = -12;
          }

          const twinkleAlpha = p.alpha * (0.65 + 0.35 * Math.sin(p.phase));
          const colorRgb = dark
            ? (p.tint === "emerald" ? "118, 207, 169" : "242, 218, 153")
            : (p.tint === "emerald" ? "11, 70, 54" : "154, 114, 37");
          const finalAlpha = dark ? twinkleAlpha : twinkleAlpha * 0.62;

          ctx.fillStyle = `rgba(${colorRgb}, ${finalAlpha.toFixed(3)})`;
          ctx.beginPath();
          if (p.isStar) {
            // Subtle 4-point star sparkle
            const r = p.r * 1.45;
            ctx.moveTo(p.x, p.y - r);
            ctx.quadraticCurveTo(p.x, p.y, p.x + r, p.y);
            ctx.quadraticCurveTo(p.x, p.y, p.x, p.y + r);
            ctx.quadraticCurveTo(p.x, p.y, p.x - r, p.y);
            ctx.quadraticCurveTo(p.x, p.y, p.x, p.y - r);
          } else {
            ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
          }
          ctx.fill();
        }
      };

      const stepLoop = () => {
        if (document.hidden || isMotionReducedOrPaused()) {
          rafId = 0;
          return;
        }
        renderAmbient(true);
        rafId = window.requestAnimationFrame(stepLoop);
      };

      const syncAmbientLoop = () => {
        if (rafId) {
          window.cancelAnimationFrame(rafId);
          rafId = 0;
        }
        if (isMotionReducedOrPaused() || document.hidden) {
          renderAmbient(false);
        } else {
          rafId = window.requestAnimationFrame(stepLoop);
        }
      };

      if (finePointer) {
        window.addEventListener("pointermove", event => {
          cursor.x = event.clientX;
          cursor.y = event.clientY;
          cursor.active = true;
        }, { passive: true });
        document.addEventListener("pointerleave", () => {
          cursor.active = false;
        }, { passive: true });
      }

      window.addEventListener("resize", () => {
        resizeCanvas();
        if (isMotionReducedOrPaused()) renderAmbient(false);
      }, { passive: true });

      document.addEventListener("visibilitychange", syncAmbientLoop);
      window.addEventListener("noor:themechange", () => {
        if (isMotionReducedOrPaused()) renderAmbient(false);
      });

      resizeCanvas();
      syncAmbientLoop();
      ambientController = { sync: syncAmbientLoop, drawStatic: () => renderAmbient(false) };
    }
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

  // Motion Pause/Play controller (governs ambient canvas, 3D tilt, and floating device)
  const motionToggle = $("[data-motion-toggle]");
  const syncMotionToggle = () => {
    if (!motionToggle) return;
    const reduced = reduceMotionQuery.matches;
    const paused = root.dataset.motionPaused === "true" || reduced;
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

  const syncMotionPreference = () => {
    const reduced = reduceMotionQuery.matches;
    if (motionToggle) {
      motionToggle.hidden = reduced;
      syncMotionToggle();
    }

    if (reduced) {
      clearHeroSpotlight();

      $$(".spotlight-surface[data-spot-active]").forEach(surface => {
        surface.removeAttribute("data-spot-active");
      });

      tiltStages.forEach(stage => {
        stage.classList.remove("is-tilting");
        stage.style.setProperty("--tilt-rx", "0deg");
        stage.style.setProperty("--tilt-ry", "0deg");
        stage.style.setProperty("--glare-x", "50%");
        stage.style.setProperty("--glare-y", "25%");
      });
    }

    if (ambientController) ambientController.sync();
  };

  if (motionToggle) {
    motionToggle.hidden = reduceMotionQuery.matches;
    syncMotionToggle();
    motionToggle.addEventListener("click", () => {
      if (reduceMotionQuery.matches) return;
      const paused = root.dataset.motionPaused !== "true";
      root.dataset.motionPaused = String(paused);
      if (paused) clearHeroSpotlight();
      try {
        localStorage.setItem("noor-site-motion", paused ? "paused" : "play");
      } catch (_) {}
      syncMotionToggle();
      if (ambientController) ambientController.sync();
    });
  }

  if (typeof reduceMotionQuery.addEventListener === "function") {
    reduceMotionQuery.addEventListener("change", syncMotionPreference);
  } else if (typeof reduceMotionQuery.addListener === "function") {
    reduceMotionQuery.addListener(syncMotionPreference);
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