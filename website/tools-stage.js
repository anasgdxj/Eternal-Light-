(() => {
  "use strict";

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const tr = (key, fallback, params) => {
    const api = window.NoorI18n;
    const value = api && typeof api.t === "function" ? api.t(key, params) : undefined;
    return typeof value === "string" && value ? value : fallback;
  };

  const trRaw = key => {
    const api = window.NoorI18n;
    return api && typeof api.t === "function" ? api.t(key) : undefined;
  };

  const formatNum = value => {
    if (window.NoorI18n && typeof window.NoorI18n.formatNumber === "function") {
      return window.NoorI18n.formatNumber(value);
    }
    try {
      return new Intl.NumberFormat(document.documentElement.lang || "ar").format(Number(value) || 0);
    } catch (_) {
      return String(value);
    }
  };

  const motionAllowed = () => {
    const reduced = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    return !reduced && document.documentElement.dataset.motionPaused !== "true";
  };

  // =========================================================
  // 1. ELECTRONIC NOOR TASBIH (SVG Ring + Pulse Ripples + LocalStorage)
  // =========================================================
  const TASBIH_KEY = "noor-site-tasbih-v1";
  const RING_CIRCUMFERENCE = 2 * Math.PI * 88; // r = 88 -> ~552.92
  const DEFAULT_DHIKR = [
    { text: "سُبْحَانَ اللَّهِ", meaning: "تنزيهاً للهِ عمّا لا يليق بجلاله" },
    { text: "الْحَمْدُ لِلَّهِ", meaning: "ثناءً على الله بنعمه وفضله" },
    { text: "اللَّهُ أَكْبَرُ", meaning: "الله أعظمُ وأجلُّ من كل شيء" },
    { text: "أَسْتَغْفِرُ اللَّهَ", meaning: "طلباً للمغفرة والرحمة" },
    { text: "لَا إِلَهَ إِلَّا اللَّهُ", meaning: "توحيداً خالصاً لله وحده" }
  ];

  const tasbihRing = $("#tasbih-ring-progress");
  const tasbihTapBtn = $("#tasbih-tap-btn");
  const tasbihCountEl = $("#tasbih-count");
  const tasbihTargetEl = $("#tasbih-target-label");
  const tasbihRoundsEl = $("#tasbih-rounds");
  const tasbihTotalEl = $("#tasbih-total");
  const tasbihPhraseText = $("#tasbih-phrase-text");
  const tasbihPhraseMeaning = $("#tasbih-phrase-meaning");
  const tasbihFeedback = $("#tasbih-feedback");
  const tasbihRipplesHost = $("#tasbih-ripples");
  const tasbihResetBtn = $("#tasbih-reset-btn");
  const tasbihSoundBtn = $("#tasbih-sound-toggle");
  const dhikrPills = $$("[data-dhikr-idx]");
  const goalChips = $$("[data-tasbih-goal]");

  if (tasbihTapBtn) {
    let tasbihState = {
      count: 0,
      rounds: 0,
      total: 0,
      target: 33,
      dhikrIndex: 0,
      soundOn: true
    };

    try {
      const saved = JSON.parse(localStorage.getItem(TASBIH_KEY) || "null");
      if (saved && typeof saved === "object") {
        tasbihState = {
          count: Math.max(0, Number(saved.count) || 0),
          rounds: Math.max(0, Number(saved.rounds) || 0),
          total: Math.max(0, Number(saved.total) || 0),
          target: [0, 33, 99, 100].includes(Number(saved.target)) ? Number(saved.target) : 33,
          dhikrIndex: Math.min(4, Math.max(0, Number(saved.dhikrIndex) || 0)),
          soundOn: saved.soundOn !== false
        };
      }
    } catch (_) {}

    const saveTasbih = () => {
      try {
        localStorage.setItem(TASBIH_KEY, JSON.stringify(tasbihState));
      } catch (_) {}
    };

    let audioCtx = null;
    const playSoftTick = (completeCycle) => {
      if (!tasbihState.soundOn) return;
      try {
        const Ctx = window.AudioContext || window.webkitAudioContext;
        if (!Ctx) return;
        if (!audioCtx) audioCtx = new Ctx();
        if (audioCtx.state === "suspended") audioCtx.resume();
        const now = audioCtx.currentTime;
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.type = "sine";
        osc.frequency.setValueAtTime(completeCycle ? 784 : 528, now);
        osc.frequency.exponentialRampToValueAtTime(completeCycle ? 1046 : 440, now + (completeCycle ? 0.16 : 0.06));
        gain.gain.setValueAtTime(0.06, now);
        gain.gain.exponentialRampToValueAtTime(0.001, now + (completeCycle ? 0.22 : 0.07));
        osc.connect(gain);
        gain.connect(audioCtx.destination);
        osc.start(now);
        osc.stop(now + (completeCycle ? 0.24 : 0.08));
      } catch (_) {}
    };

    const spawnTasbihRipple = (isComplete) => {
      if (!tasbihRipplesHost || !motionAllowed()) return;
      const ring = document.createElement("span");
      ring.className = isComplete ? "tasbih-pulse-ring is-gold-burst" : "tasbih-pulse-ring";
      tasbihRipplesHost.appendChild(ring);
      ring.addEventListener("animationend", () => ring.remove(), { once: true });
      window.setTimeout(() => { if (ring.parentNode) ring.remove(); }, 950);
    };

    const renderTasbih = () => {
      const list = Array.isArray(trRaw("home.tools.dhikrList")) ? trRaw("home.tools.dhikrList") : DEFAULT_DHIKR;
      const item = list[tasbihState.dhikrIndex] || DEFAULT_DHIKR[0];

      if (tasbihPhraseText) tasbihPhraseText.textContent = item.text;
      if (tasbihPhraseMeaning) tasbihPhraseMeaning.textContent = item.meaning;

      dhikrPills.forEach(pill => {
        const idx = Number(pill.dataset.dhikrIdx || 0);
        const match = list[idx] || DEFAULT_DHIKR[idx];
        if (match) pill.textContent = match.text;
        const active = idx === tasbihState.dhikrIndex;
        pill.classList.toggle("is-active", active);
        pill.setAttribute("aria-pressed", String(active));
      });

      goalChips.forEach(chip => {
        const goal = Number(chip.dataset.tasbihGoal || 0);
        const active = goal === tasbihState.target;
        chip.classList.toggle("is-active", active);
        chip.setAttribute("aria-pressed", String(active));
      });

      if (tasbihCountEl) tasbihCountEl.textContent = formatNum(tasbihState.count);
      if (tasbihRoundsEl) tasbihRoundsEl.textContent = formatNum(tasbihState.rounds);
      if (tasbihTotalEl) tasbihTotalEl.textContent = formatNum(tasbihState.total);

      if (tasbihTargetEl) {
        tasbihTargetEl.textContent = tasbihState.target > 0
          ? "/ " + formatNum(tasbihState.target)
          : tr("home.tools.tasbihGoalOpen", "مفتوح");
      }

      if (tasbihSoundBtn) {
        tasbihSoundBtn.setAttribute("aria-pressed", String(tasbihState.soundOn));
        tasbihSoundBtn.textContent = tasbihState.soundOn
          ? tr("home.tools.tasbihSoundOn", "الصوت مفعّل")
          : tr("home.tools.tasbihSoundOff", "الصوت صامت");
      }

      if (tasbihRing) {
        tasbihRing.style.strokeDasharray = RING_CIRCUMFERENCE.toFixed(2);
        const progress = tasbihState.target > 0
          ? (tasbihState.count % tasbihState.target) / tasbihState.target || (tasbihState.count > 0 && tasbihState.count === tasbihState.target ? 1 : 0)
          : Math.min(1, (tasbihState.count % 100) / 100);
        const offset = RING_CIRCUMFERENCE * (1 - progress);
        tasbihRing.style.strokeDashoffset = offset.toFixed(2);
      }
    };

    let feedbackTimer = 0;
    const handleTasbihTap = () => {
      tasbihState.total += 1;
      let cycleDone = false;

      if (tasbihState.target > 0) {
        tasbihState.count += 1;
        if (tasbihState.count >= tasbihState.target) {
          tasbihState.rounds += 1;
          tasbihState.count = 0;
          cycleDone = true;
        }
      } else {
        tasbihState.count += 1;
      }

      saveTasbih();
      renderTasbih();
      spawnTasbihRipple(cycleDone);
      playSoftTick(cycleDone);
      if (navigator.vibrate) {
        try { navigator.vibrate(cycleDone ? [16, 40, 22] : 10); } catch (_) {}
      }

      if (cycleDone && tasbihFeedback) {
        tasbihFeedback.textContent = tr("home.tools.tasbihCompleteMsg", "ما شاء الله! اكتملت الدورة");
        tasbihFeedback.classList.add("is-visible");
        window.clearTimeout(feedbackTimer);
        feedbackTimer = window.setTimeout(() => {
          tasbihFeedback.classList.remove("is-visible");
        }, 2800);
      }
    };

    tasbihTapBtn.addEventListener("click", handleTasbihTap);

    dhikrPills.forEach(pill => {
      pill.addEventListener("click", () => {
        tasbihState.dhikrIndex = Number(pill.dataset.dhikrIdx || 0);
        tasbihState.count = 0;
        saveTasbih();
        renderTasbih();
      });
    });

    goalChips.forEach(chip => {
      chip.addEventListener("click", () => {
        tasbihState.target = Number(chip.dataset.tasbihGoal || 33);
        tasbihState.count = 0;
        saveTasbih();
        renderTasbih();
      });
    });

    if (tasbihSoundBtn) {
      tasbihSoundBtn.addEventListener("click", () => {
        tasbihState.soundOn = !tasbihState.soundOn;
        saveTasbih();
        renderTasbih();
      });
    }

    if (tasbihResetBtn) {
      tasbihResetBtn.addEventListener("click", () => {
        tasbihState.count = 0;
        tasbihState.rounds = 0;
        tasbihState.total = 0;
        if (tasbihFeedback) {
          tasbihFeedback.textContent = "";
          tasbihFeedback.classList.remove("is-visible");
        }
        saveTasbih();
        renderTasbih();
      });
    }

    renderTasbih();
    window.addEventListener("noor:langchange", renderTasbih);
  }

  // =========================================================
  // 2. ASTRONOMICAL SOLAR ARC & ZERO-GPS PRAYER TIMES
  // =========================================================
  const CITIES = {
    makkah:      { lat: 21.4225, lng: 39.8262, tz: "Asia/Riyadh", fajrAngle: 18.5, ishaOffset: 90, label: "مكة المكرمة" },
    madinah:     { lat: 24.4672, lng: 39.6111, tz: "Asia/Riyadh", fajrAngle: 18.5, ishaOffset: 90, label: "المدينة المنورة" },
    quds:        { lat: 31.7767, lng: 35.2345, tz: "Asia/Jerusalem", fajrAngle: 18, ishaAngle: 18, label: "القدس الشريف" },
    riyadh:      { lat: 24.7136, lng: 46.6753, tz: "Asia/Riyadh", fajrAngle: 18.5, ishaOffset: 90, label: "الرياض" },
    cairo:       { lat: 30.0444, lng: 31.2357, tz: "Africa/Cairo", fajrAngle: 19.5, ishaAngle: 17.5, label: "القاهرة" },
    istanbul:    { lat: 41.0082, lng: 28.9784, tz: "Europe/Istanbul", fajrAngle: 18, ishaAngle: 17, label: "إسطنبول" },
    kualaLumpur: { lat: 3.1390, lng: 101.6869, tz: "Asia/Kuala_Lumpur", fajrAngle: 20, ishaAngle: 18, label: "كوالالمبور" },
    jakarta:     { lat: -6.2088, lng: 106.8456, tz: "Asia/Jakarta", fajrAngle: 20, ishaAngle: 18, label: "جاكرتا" },
    london:      { lat: 51.5074, lng: -0.1278, tz: "Europe/London", fajrAngle: 18, ishaAngle: 17, label: "لندن" },
    paris:       { lat: 48.8566, lng: 2.3522, tz: "Europe/Paris", fajrAngle: 18, ishaAngle: 17, label: "باريس" },
    berlin:      { lat: 52.5200, lng: 13.4050, tz: "Europe/Berlin", fajrAngle: 18, ishaAngle: 17, label: "برلين" }
  };

  const RAD = Math.PI / 180;
  const DEG = 180 / Math.PI;

  const getCityClockParts = (date, timeZone) => {
    try {
      const dtf = new Intl.DateTimeFormat("en-US", {
        timeZone,
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit",
        second: "2-digit",
        hourCycle: "h23"
      });
      const map = {};
      dtf.formatToParts(date).forEach(part => {
        if (part.type !== "literal") map[part.type] = Number(part.value);
      });
      const utcAsLocal = Date.UTC(map.year, map.month - 1, map.day, map.hour, map.minute, map.second);
      const offsetHours = (utcAsLocal - date.getTime()) / 3600000;
      return {
        year: map.year,
        month: map.month,
        day: map.day,
        hour: map.hour,
        minute: map.minute,
        second: map.second,
        decimalMinutes: map.hour * 60 + map.minute,
        offsetHours: Math.round(offsetHours * 4) / 4
      };
    } catch (_) {
      return {
        year: date.getUTCFullYear(),
        month: date.getUTCMonth() + 1,
        day: date.getUTCDate(),
        hour: date.getUTCHours(),
        minute: date.getUTCMinutes(),
        second: date.getUTCSeconds(),
        decimalMinutes: date.getUTCHours() * 60 + date.getUTCMinutes(),
        offsetHours: 0
      };
    }
  };

  const computeSolarCoords = jd => {
    const d = jd - 2451545.0;
    const g = (357.529 + 0.98560028 * d) * RAD;
    const q = (((280.459 + 0.98564736 * d) % 360) + 360) % 360;
    const L = (q + 1.915 * Math.sin(g) + 0.020 * Math.sin(2 * g)) * RAD;
    const e = (23.439 - 0.00000036 * d) * RAD;
    const ra = Math.atan2(Math.cos(e) * Math.sin(L), Math.cos(L)) * DEG / 15;
    const raNorm = ((ra % 24) + 24) % 24;
    const dec = Math.asin(Math.sin(e) * Math.sin(L));
    let eqT = q / 15 - raNorm;
    if (eqT > 12) eqT -= 24;
    if (eqT < -12) eqT += 24;
    return { dec, eqT };
  };

  const computePrayerHours = (city, clock) => {
    let Y = clock.year;
    let M = clock.month;
    if (M <= 2) {
      Y -= 1;
      M += 12;
    }
    const A = Math.floor(Y / 100);
    const B = 2 - A + Math.floor(A / 4);
    const baseJd = Math.floor(365.25 * (Y + 4716)) + Math.floor(30.6001 * (M + 1)) + clock.day + B - 1524.5;
    const jdNoon = baseJd + 0.5 - city.lng / 360;

    const hourForAlt = (approxHour, altDeg) => {
      const jd = baseJd + (approxHour - clock.offsetHours) / 24 - city.lng / 360;
      const { dec, eqT } = computeSolarCoords(jd);
      const dhuhr = 12 + clock.offsetHours - city.lng / 15 - eqT;
      const num = Math.sin(altDeg * RAD) - Math.sin(city.lat * RAD) * Math.sin(dec);
      const den = Math.cos(city.lat * RAD) * Math.cos(dec);
      const cosHA = Math.max(-0.999, Math.min(0.999, num / den));
      const ha = Math.acos(cosHA) * DEG / 15;
      return { dhuhr, ha, dec };
    };

    const mid = computeSolarCoords(jdNoon);
    const dhuhrRaw = 12 + clock.offsetHours - city.lng / 15 - mid.eqT;

    const sunrise = (() => {
      const { dhuhr, ha } = hourForAlt(6, -0.833);
      return dhuhr - ha;
    })();
    const maghrib = (() => {
      const { dhuhr, ha } = hourForAlt(18, -0.833);
      return dhuhr + ha;
    })();
    const fajr = (() => {
      const { dhuhr, ha } = hourForAlt(4.5, -city.fajrAngle);
      return dhuhr - ha;
    })();
    const asr = (() => {
      const { dec } = computeSolarCoords(baseJd + (15 - clock.offsetHours) / 24 - city.lng / 360);
      const asrAlt = Math.atan(1 / (1 + Math.tan(Math.abs(city.lat * RAD - dec)))) * DEG;
      const { dhuhr, ha } = hourForAlt(15, asrAlt);
      return dhuhr + ha;
    })();
    const isha = city.ishaOffset
      ? maghrib + city.ishaOffset / 60
      : (() => {
          const { dhuhr, ha } = hourForAlt(19.5, -city.ishaAngle);
          return dhuhr + ha;
        })();

    return {
      fajr: fajr * 60,
      sunrise: sunrise * 60,
      dhuhr: dhuhrRaw * 60,
      asr: asr * 60,
      maghrib: maghrib * 60,
      isha: isha * 60
    };
  };

  const computeQiblaAngle = city => {
    const kLat = 21.4225 * RAD;
    const kLng = 39.8262 * RAD;
    const lat = city.lat * RAD;
    const dLng = kLng - city.lng * RAD;
    const y = Math.sin(dLng);
    const x = Math.cos(lat) * Math.tan(kLat) - Math.sin(lat) * Math.cos(dLng);
    return Math.round(((Math.atan2(y, x) * DEG) + 360) % 360);
  };

  const formatMinsToHHMM = totalMins => {
    const mins = ((Math.round(totalMins) % 1440) + 1440) % 1440;
    const h = Math.floor(mins / 60);
    const m = mins % 60;
    return String(h).padStart(2, "0") + ":" + String(m).padStart(2, "0");
  };

  const citySelect = $("#solar-city-select");
  const solarArcProgress = $("#solar-arc-progress");
  const solarOrbGroup = $("#solar-orb-group");
  const solarSkyStage = $("#solar-sky-stage");
  const solarScrub = $("#solar-time-scrub");
  const solarLiveReset = $("#solar-live-reset");
  const solarClockReadout = $("#solar-clock-readout");
  const solarNextName = $("#solar-next-name");
  const solarNextTime = $("#solar-next-time");
  const solarCountdown = $("#solar-countdown");
  const solarQiblaDeg = $("#solar-qibla-deg");
  const solarPhaseStatus = $("#solar-phase-status");

  if (citySelect) {
    let manualMinutes = null;
    const timezoneCity = {
      "Europe/Istanbul": "istanbul",
      "Asia/Riyadh": "makkah",
      "Asia/Jerusalem": "quds",
      "Africa/Cairo": "cairo",
      "Asia/Kuala_Lumpur": "kualaLumpur",
      "Asia/Jakarta": "jakarta",
      "Europe/London": "london",
      "Europe/Paris": "paris",
      "Europe/Berlin": "berlin"
    };
    let selectedCityKey = timezoneCity[ Intl.DateTimeFormat().resolvedOptions().timeZone ] || "makkah";
    try {
      const savedCity = localStorage.getItem("noor-site-city");
      if (savedCity && CITIES[savedCity]) selectedCityKey = savedCity;
    } catch (_) {}
    if (!CITIES[selectedCityKey] || !Array.from(citySelect.options).some(option => option.value === selectedCityKey)) {
      selectedCityKey = "makkah";
    }
    citySelect.value = selectedCityKey;

    let ARC_TOTAL_LEN = 386;
    if (solarArcProgress && typeof solarArcProgress.getTotalLength === "function") {
      try {
        const measuredLength = solarArcProgress.getTotalLength();
        if (Number.isFinite(measuredLength) && measuredLength > 0) ARC_TOTAL_LEN = measuredLength;
      } catch (_) {}
    }

    const updateCityOptionLabels = () => {
      const cityNames = trRaw("home.tools.cities");
      if (!cityNames || typeof cityNames !== "object") return;
      Array.from(citySelect.options).forEach(opt => {
        if (cityNames[opt.value]) opt.textContent = cityNames[opt.value];
      });
    };

    const renderSolar = () => {
      updateCityOptionLabels();
      const city = CITIES[selectedCityKey] || CITIES.makkah;
      const clock = getCityClockParts(new Date(), city.tz);
      const times = computePrayerHours(city, clock);
      const nowMins = manualMinutes !== null ? manualMinutes : clock.decimalMinutes;

      if (solarScrub && manualMinutes === null) {
        solarScrub.value = String(Math.floor(nowMins));
      }
      if (solarClockReadout) {
        solarClockReadout.textContent = formatMinsToHHMM(nowMins);
      }

      const prayerOrder = [
        ["fajr", "home.tools.prayerFajr", "الفجر"],
        ["sunrise", "home.tools.prayerSunrise", "الشروق"],
        ["dhuhr", "home.tools.prayerDhuhr", "الظهر"],
        ["asr", "home.tools.prayerAsr", "العصر"],
        ["maghrib", "home.tools.prayerMaghrib", "المغرب"],
        ["isha", "home.tools.prayerIsha", "العشاء"]
      ];

      let nextPrayer = prayerOrder[0];
      let minDiff = (times.fajr + 1440) - nowMins;
      let foundNext = false;

      for (let i = 0; i < prayerOrder.length; i += 1) {
        const [key] = prayerOrder[i];
        const tEl = $(`[data-prayer-time="${key}"]`);
        if (tEl) tEl.textContent = formatMinsToHHMM(times[key]);

        if (!foundNext && times[key] > nowMins) {
          nextPrayer = prayerOrder[i];
          minDiff = times[key] - nowMins;
          foundNext = true;
        }
      }

      $$("[data-prayer-key]").forEach(chip => {
        chip.classList.toggle("is-next", chip.dataset.prayerKey === nextPrayer[0]);
      });

      if (solarNextName) solarNextName.textContent = tr(nextPrayer[1], nextPrayer[2]);
      if (solarNextTime) solarNextTime.textContent = formatMinsToHHMM(times[nextPrayer[0]]);
      if (solarCountdown) {
        const diff = Math.max(0, Math.round(minDiff));
        const h = Math.floor(diff / 60);
        const m = diff % 60;
        const hhmm = (h > 0 ? h + "h " : "") + m + "m";
        solarCountdown.textContent = tr("home.tools.solarRemainingPrefix", "متبقي ") + hhmm;
      }

      if (solarQiblaDeg) {
        solarQiblaDeg.textContent = formatNum(computeQiblaAngle(city)) + "°";
      }

      // Calculate solar progress along semi-ellipse arc (cx=180, cy=126, rx=144, ry=96)
      const isDay = nowMins >= times.sunrise && nowMins <= times.maghrib;
      let progress = 0;
      if (isDay) {
        progress = Math.max(0, Math.min(1, (nowMins - times.sunrise) / Math.max(1, times.maghrib - times.sunrise)));
      } else {
        const nightLen = 1440 - (times.maghrib - times.sunrise);
        const elapsedNight = nowMins > times.maghrib
          ? nowMins - times.maghrib
          : (1440 - times.maghrib) + nowMins;
        progress = Math.max(0, Math.min(1, elapsedNight / Math.max(1, nightLen)));
      }

      const angle = Math.PI * (1 - progress);
      const orbX = 180 + 144 * Math.cos(angle);
      const orbY = 126 - 96 * Math.sin(angle);

      if (solarOrbGroup) {
        solarOrbGroup.setAttribute("transform", `translate(${orbX.toFixed(1)} ${orbY.toFixed(1)})`);
      }
      if (solarArcProgress) {
        solarArcProgress.style.strokeDasharray = ARC_TOTAL_LEN.toFixed(1);
        solarArcProgress.style.strokeDashoffset = (ARC_TOTAL_LEN * (1 - progress)).toFixed(1);
      }

      if (solarSkyStage) {
        solarSkyStage.classList.toggle("is-night-phase", !isDay);
      }
      if (solarPhaseStatus) {
        const pct = Math.round(progress * 100);
        solarPhaseStatus.textContent = isDay
          ? tr("home.tools.solarDayPhase", "انقضاء النهار") + " · " + formatNum(pct) + "%"
          : tr("home.tools.solarNightPhase", "مسار الليل الساكن");
      }
    };

    citySelect.addEventListener("change", () => {
      selectedCityKey = CITIES[citySelect.value] ? citySelect.value : "makkah";
      manualMinutes = null;
      try {
        localStorage.setItem("noor-site-city", selectedCityKey);
      } catch (_) {}
      renderSolar();
    });

    if (solarScrub) {
      solarScrub.addEventListener("input", () => {
        manualMinutes = Number(solarScrub.value);
        renderSolar();
      });
    }

    if (solarLiveReset) {
      solarLiveReset.addEventListener("click", () => {
        manualMinutes = null;
        renderSolar();
      });
    }

    renderSolar();
    window.setInterval(() => {
      if (!document.hidden && manualMinutes === null) renderSolar();
    }, 30000);
    window.addEventListener("noor:langchange", renderSolar);
  }

  // =========================================================
  // 3. INTERACTIVE SMART TV PREVIEW + WORKING REMOTE CONTROL
  // =========================================================
  const tvShowcase = $("#tv-showcase-panel");
  const tvTileButtons = $$("[data-tv-tab]");
  const tvRemoteButtons = $$("[data-remote-key]");
  const tvFocusText = $("#tv-remote-focus-text");
  const tvViewEyebrow = $("#tv-view-eyebrow");
  const tvViewHeadline = $("#tv-view-headline");
  const tvViewSublist = $("#tv-view-sublist");
  const tvCardKicker = $("#tv-card-kicker");
  const tvCardMain = $("#tv-card-main");
  const tvCardMeta = $("#tv-card-meta");
  const tvCardAction = $("#tv-card-action");

  if (tvShowcase && tvTileButtons.length) {
    const VIEW_KEYS = ["quran", "juz", "recitations", "adhkar"];
    const HASH_FOR_VIEW = {
      quran: "./tv/#quran",
      juz: "./tv/#juz",
      recitations: "./tv/#recitations",
      adhkar: "./tv/#adhkar"
    };
    let activeIndex = 0;

    const renderTvPreview = (idx, pulseFocus) => {
      activeIndex = ((idx % VIEW_KEYS.length) + VIEW_KEYS.length) % VIEW_KEYS.length;
      const viewKey = VIEW_KEYS[activeIndex];
      const details = trRaw("home.tvSection.viewDetails." + viewKey);

      tvTileButtons.forEach((btn, i) => {
        const selected = i === activeIndex;
        btn.classList.toggle("is-active", selected);
        btn.setAttribute("aria-selected", String(selected));
      });

      if (details && typeof details === "object") {
        if (tvViewEyebrow && details.eyebrow) tvViewEyebrow.textContent = details.eyebrow;
        if (tvViewHeadline && details.headlineHtml) tvViewHeadline.innerHTML = details.headlineHtml;
        if (tvViewSublist && details.sublist) tvViewSublist.textContent = details.sublist;
        if (tvCardKicker && details.cardKicker) tvCardKicker.textContent = details.cardKicker;
        if (tvCardMain && details.cardMain) tvCardMain.textContent = details.cardMain;
        if (tvCardMeta && details.cardMeta) tvCardMeta.textContent = details.cardMeta;
        if (tvCardAction && details.cardAction) tvCardAction.textContent = details.cardAction;
      }

      if (tvCardAction) {
        const currentLang = window.NoorI18n && typeof window.NoorI18n.getLang === "function"
          ? window.NoorI18n.getLang()
          : "";
        const base = HASH_FOR_VIEW[viewKey] || "./tv/";
        tvCardAction.href = currentLang && currentLang !== "ar"
          ? base.replace("#", "?lang=" + encodeURIComponent(currentLang) + "#")
          : base;
      }

      if (tvFocusText) {
        const labelSpan = tvTileButtons[activeIndex]?.querySelector("span");
        const tileLabel = labelSpan ? labelSpan.textContent : "";
        tvFocusText.textContent = tr("home.tvSection.focusPrefix", "التركيز: ") + tileLabel;
      }

      if (pulseFocus) {
        tvShowcase.classList.remove("is-view-switching");
        void tvShowcase.offsetWidth;
        tvShowcase.classList.add("is-view-switching");
      }
    };

    const handleDirection = dir => {
      const isRtl = document.documentElement.dir !== "ltr";
      if (dir === "left") renderTvPreview(activeIndex + (isRtl ? -1 : -1), true);
      else if (dir === "right") renderTvPreview(activeIndex + (isRtl ? 1 : 1), true);
      else if (dir === "up") renderTvPreview(activeIndex - 1, true);
      else if (dir === "down") renderTvPreview(activeIndex + 1, true);
      else if (dir === "back") renderTvPreview(0, true);
      else if (dir === "ok") {
        renderTvPreview(activeIndex, true);
        if (tvCardAction) tvCardAction.focus();
      }
    };

    tvTileButtons.forEach(btn => {
      btn.addEventListener("click", () => {
        renderTvPreview(Number(btn.dataset.tvTab || 0), true);
      });
    });

    tvRemoteButtons.forEach(btn => {
      btn.addEventListener("click", () => {
        const key = btn.dataset.remoteKey;
        if (key) handleDirection(key);
      });
    });

    tvShowcase.addEventListener("keydown", event => {
      if (event.key === "ArrowLeft") { event.preventDefault(); handleDirection("left"); }
      else if (event.key === "ArrowRight") { event.preventDefault(); handleDirection("right"); }
      else if (event.key === "ArrowUp") { event.preventDefault(); handleDirection("up"); }
      else if (event.key === "ArrowDown") { event.preventDefault(); handleDirection("down"); }
      else if (event.key === "Enter") {
        if (document.activeElement === tvShowcase) {
          event.preventDefault();
          handleDirection("ok");
        }
      } else if (event.key === "Backspace" || event.key === "Escape") {
        event.preventDefault();
        handleDirection("back");
      }
    });

    renderTvPreview(0, false);
    window.addEventListener("noor:langchange", () => renderTvPreview(activeIndex, false));
  }
})();
