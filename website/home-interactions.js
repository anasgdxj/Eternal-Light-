

    // Escape values returned by third-party APIs before injecting into HTML templates.
    function escapeHtml(value) {
      return String(value ?? '').replace(/[&<>"']/g, character => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
      })[character]);
    }

/* ==========================================================================
       1. خلفية Canvas الحية (نجوم وجزيئات ضوئية تتفاعل مع المؤشر والثيم)
       ========================================================================== */
    const canvas = document.getElementById('ambient-canvas');
    const ctx = canvas?.getContext?.('2d') || null;
    let particles = [];
    let pointer = { x: -1000, y: -1000 };
    let canvasFrame = 0;
    let motionPaused = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    // Hero cursor spotlight: keep the newest pointer sample and batch updates per frame.
    const heroSection = document.getElementById('noor-hero');
    let heroSpotlightFrame = 0;
    let latestHeroPointer = null;

    function clearHeroSpotlight() {
      if (heroSpotlightFrame) cancelAnimationFrame(heroSpotlightFrame);
      heroSpotlightFrame = 0;
      latestHeroPointer = null;
      heroSection?.classList.remove('has-pointer-focus');
    }

    if (heroSection && window.matchMedia('(hover: hover) and (pointer: fine)').matches) {
      heroSection.addEventListener('pointermove', (event) => {
        if (motionPaused) {
          clearHeroSpotlight();
          return;
        }
        latestHeroPointer = { clientX: event.clientX, clientY: event.clientY };
        if (heroSpotlightFrame) return;

        heroSpotlightFrame = requestAnimationFrame(() => {
          heroSpotlightFrame = 0;
          if (motionPaused || !latestHeroPointer) {
            if (motionPaused) clearHeroSpotlight();
            return;
          }
          const point = latestHeroPointer;
          latestHeroPointer = null;
          const rect = heroSection.getBoundingClientRect();
          if (!rect.width || !rect.height) {
            clearHeroSpotlight();
            return;
          }
          const x = ((point.clientX - rect.left) / rect.width) * 100;
          const y = ((point.clientY - rect.top) / rect.height) * 100;
          heroSection.style.setProperty('--hero-pointer-x', `${x.toFixed(2)}%`);
          heroSection.style.setProperty('--hero-pointer-y', `${y.toFixed(2)}%`);
          heroSection.classList.add('has-pointer-focus');
        });
      }, { passive: true });
      heroSection.addEventListener('pointerleave', clearHeroSpotlight, { passive: true });    }

    const motionPreference = window.matchMedia('(prefers-reduced-motion: reduce)');
    const onMotionPreferenceChange = (event) => {
      if (event.matches) clearHeroSpotlight();
    };
    if (typeof motionPreference.addEventListener === 'function') {
      motionPreference.addEventListener('change', onMotionPreferenceChange);
    } else if (typeof motionPreference.addListener === 'function') {
      motionPreference.addListener(onMotionPreferenceChange);
    }

    function resizeCanvas() {
      if (!canvas || !ctx) return;
      canvas.width = window.innerWidth;
      canvas.height = window.innerHeight;
      initParticles();
    }

    function initParticles() {
      const count = Math.min(65, Math.floor((canvas.width * canvas.height) / 22000));
      particles = Array.from({ length: count }, () => ({
        x: Math.random() * canvas.width,
        y: Math.random() * canvas.height,
        radius: Math.random() * 1.9 + 0.6,
        vx: (Math.random() - 0.5) * 0.28,
        vy: -Math.random() * 0.32 - 0.08,
        alpha: Math.random() * 0.65 + 0.2,
        pulseSpeed: Math.random() * 0.02 + 0.008,
        phase: Math.random() * Math.PI * 2
      }));
    }

    function animateCanvas() {
      if (!canvas || !ctx) return;
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      const isDark = document.documentElement.getAttribute('data-theme') !== 'warm';
      const baseColor = isDark ? '216, 174, 86' : '168, 108, 28';

      particles.forEach(p => {
        p.x += p.vx;
        p.y += p.vy;
        p.phase += p.pulseSpeed;

        // تفاعل لطيف مع حركة الماوس
        const dx = pointer.x - p.x;
        const dy = pointer.y - p.y;
        const dist = Math.hypot(dx, dy);
        if (dist > 0.001 && dist < 160) {
          p.x -= (dx / dist) * 0.35;
          p.y -= (dy / dist) * 0.35;
        }

        if (p.y < -10) p.y = canvas.height + 10;
        if (p.x < -10) p.x = canvas.width + 10;
        if (p.x > canvas.width + 10) p.x = -10;

        const currentAlpha = p.alpha * (0.65 + 0.35 * Math.sin(p.phase));
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
        ctx.fillStyle = `rgba(${baseColor}, ${currentAlpha})`;
        ctx.fill();
      });

      if (!motionPaused && !document.hidden) canvasFrame = requestAnimationFrame(animateCanvas);
      else canvasFrame = 0;
    }

    function toggleMotion() {
      motionPaused = !motionPaused;
      if (motionPaused) clearHeroSpotlight();
      document.documentElement.classList.toggle('motion-paused', motionPaused);
      const button = document.getElementById('motion-toggle');
      button.textContent = motionPaused ? 'تشغيل الحركة' : 'إيقاف الحركة';
      button.setAttribute('aria-pressed', String(motionPaused));
      if (motionPaused) {
        cancelAnimationFrame(canvasFrame);
        if (ctx && canvas) ctx.clearRect(0, 0, canvas.width, canvas.height);
        if (tiltCard) tiltCard.style.transform = 'none';
      } else {
        animateCanvas();
      }
    }

    document.addEventListener('visibilitychange', () => {
      if (document.hidden) {
        if (canvasFrame) cancelAnimationFrame(canvasFrame);
        canvasFrame = 0;
        return;
      }
      if (!motionPaused && !canvasFrame) animateCanvas();
    });

    window.addEventListener('resize', resizeCanvas);
    let glassPointerFrame = 0;
    let latestGlassPointerEvent = null;
    window.addEventListener('pointermove', (e) => {
      pointer.x = e.clientX;
      pointer.y = e.clientY;
      if (motionPaused) return;
      latestGlassPointerEvent = e;
      if (glassPointerFrame) return;
      glassPointerFrame = requestAnimationFrame(() => {
        glassPointerFrame = 0;
        const ev = latestGlassPointerEvent;
        if (!ev) return;
        document.querySelectorAll('.bento-card, .floating-pill').forEach(surface => {
          const rect = surface.getBoundingClientRect();
          if (rect.width <= 0 || rect.height <= 0) return;
          surface.style.setProperty('--mouse-x', `${(ev.clientX - rect.left).toFixed(1)}px`);
          surface.style.setProperty('--mouse-y', `${(ev.clientY - rect.top).toFixed(1)}px`);
        });
      });
    }, { passive: true });

    /* ==========================================================================
       2. مسرح الهاتف ثلاثي الأبعاد (3D Tilt Effect)
       ========================================================================== */
    const phoneWrapper = document.getElementById('phone-stage-wrapper');
    const tiltCard = document.getElementById('tilt-phone-card');

    if (phoneWrapper && tiltCard) {
      phoneWrapper.addEventListener('pointermove', (e) => {
        if (motionPaused || !window.matchMedia('(hover: hover) and (pointer: fine)').matches) return;
        const rect = phoneWrapper.getBoundingClientRect();
        if (!rect.width || !rect.height) return;
        const x = (e.clientX - rect.left) / rect.width - 0.5;
        const y = (e.clientY - rect.top) / rect.height - 0.5;
        const rotateY = x * 12;
        const rotateX = -y * 12;
        tiltCard.style.transform = `rotateX(${rotateX}deg) rotateY(${rotateY}deg)`;
      }, { passive: true });

      phoneWrapper.addEventListener('pointerleave', () => {
        tiltCard.style.transform = 'rotateX(0deg) rotateY(0deg)';
      }, { passive: true });
    }

    /* ==========================================================================
       3. تبديل الوضعين (الليل القدسي / أصيل دافئ)
       ========================================================================== */
    function setTheme(theme) {
      document.documentElement.setAttribute('data-theme', theme);
      const slider = document.getElementById('theme-slider-pill');
      const darkBtn = document.getElementById('btn-theme-dark');
      const warmBtn = document.getElementById('btn-theme-warm');
      const stageBadge = document.getElementById('stage-theme-badge');

      if (theme === 'dark') {
        slider.style.transform = 'translateX(0%)';
        darkBtn.style.color = 'var(--accent-contrast)';
        warmBtn.style.color = 'var(--text-secondary)';
        stageBadge.textContent = 'الليل القدسي';
      } else {
        // في RTL التحرك لليسار يكون بقيمة سالبة
        slider.style.transform = 'translateX(-100%)';
        warmBtn.style.color = 'var(--accent-contrast)';
        darkBtn.style.color = 'var(--text-secondary)';
        stageBadge.textContent = 'أصيل دافئ';
      }
    }

    /* ==========================================================================
       4. شاشات مسرح الهاتف التفاعلي
       ========================================================================== */
    const phoneScreensData = {
      mushaf: `
        <div class="morph-in space-y-3 my-auto">
          <div class="flex items-center justify-between text-[11px] text-muted-custom">
            <span>سُورَةُ الفَاتِحَةِ</span>
            <span>الجزء ١ · صفحة ١</span>
          </div>
          <div class="bento-card rounded-2xl p-3.5 text-center">
            <p class="font-quran text-xl leading-[2.1] text-main">
              بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ۝ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ۝ الرَّحْمَٰنِ الرَّحِيمِ ۝ مَالِكِ يَوْمِ الدِّينِ
            </p>
          </div>
          <div class="flex items-center justify-between text-[11px] pt-1">
            <span class="text-accent font-bold">رسم عثماني · Tanzil</span>
            <span class="text-muted-custom">تفسير ميسر ↗</span>
          </div>
        </div>
      `,
      khatma: `
        <div class="morph-in space-y-4 my-auto">
          <div class="flex items-center justify-between">
            <span class="text-xs font-extrabold text-main">خطة الختمة (٣٠ يوماً)</span>
            <span class="text-xs font-black text-accent">٤٥٪</span>
          </div>
          <div class="w-full h-2.5 rounded-full bento-card overflow-hidden">
            <div class="h-full bg-accent rounded-full transition-all duration-700" style="width: 45%"></div>
          </div>
          <div class="bento-card rounded-2xl p-3.5 space-y-1">
            <div class="text-[11px] text-muted-custom">ورد اليوم الرابع عشر</div>
            <div class="text-xs font-extrabold text-main">سورة الحجر (١) — سورة النحل (١٢٨)</div>
          </div>
        </div>
      `,
      adhkar: `
        <div class="morph-in space-y-3 my-auto">
          <div class="flex items-center justify-between text-xs">
            <span class="font-extrabold text-accent">أذكار الصباح والمساء</span>
            <span class="px-2 py-0.5 rounded-full bg-accent-soft text-[11px] font-bold">٣ / ٣</span>
          </div>
          <div class="bento-card rounded-2xl p-3.5">
            <p class="font-quran text-lg leading-loose text-main text-center">
              أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ
            </p>
          </div>
        </div>
      `
    };

    function switchPhoneScreen(key) {
      ['mushaf', 'khatma', 'adhkar'].forEach(k => {
        const btn = document.getElementById('scr-btn-' + k);
        btn.className = k === key
          ? 'py-2 rounded-xl bg-accent transition-all duration-300 shadow-sm'
          : 'py-2 rounded-xl text-sub hover:text-main transition-all duration-300';
      });
      document.getElementById('phone-screen-body').innerHTML = phoneScreensData[key];
    }

    /* ==========================================================================
       5. المسبحة الإلكترونية بحلقة SVG وموجات ضوئية + حفظ تلقائي
       ========================================================================== */
    const tasbihList = [
      'سُبْحَانَ اللَّهِ',
      'الْحَمْدُ لِلَّهِ',
      'لَا إِلَٰهَ إِلَّا اللَّهُ',
      'اللَّهُ أَكْبَرُ',
      'أَسْتَغْفِرُ اللَّهَ'
    ];
    function readTasbihNumber(key, fallback) {
      try {
        const raw = localStorage.getItem(key);
        if (raw === null) return fallback;
        const value = Number(raw);
        return Number.isFinite(value) && value >= 0 ? Math.floor(value) : fallback;
      } catch (_) {
        return fallback;
      }
    }

    function persistTasbihState() {
      try {
        localStorage.setItem('noor_tasbih_count', String(tasbihState.count));
        localStorage.setItem('noor_tasbih_goal', String(tasbihState.goal));
        localStorage.setItem('noor_tasbih_total', String(tasbihState.total));
      } catch (_) {
        // The counter remains usable in memory when browser storage is unavailable.
      }
    }

    const storedTasbihGoal = readTasbihNumber('noor_tasbih_goal', 33);
    let tasbihState = {
      phraseIdx: 0,
      count: readTasbihNumber('noor_tasbih_count', 0),
      goal: storedTasbihGoal === 100 ? 100 : 33,
      total: readTasbihNumber('noor_tasbih_total', 0)
    };
    const RING_CIRCUMFERENCE = 2 * Math.PI * 88; // ~552.92

    function renderTasbihPhrases() {
      const bar = document.getElementById('tasbih-phrases-bar');
      bar.innerHTML = tasbihList.map((txt, idx) => `
        <button onclick="selectTasbihPhrase(${idx})" class="px-3 py-1 rounded-xl text-xs font-bold transition-all ${idx === tasbihState.phraseIdx ? 'bg-accent shadow-sm' : 'theme-elevated text-sub hover:text-main'}">
          ${txt}
        </button>
      `).join('');
    }

    function selectTasbihPhrase(idx) {
      tasbihState.phraseIdx = idx;
      tasbihState.count = 0;
      saveAndSyncTasbih();
      renderTasbihPhrases();
    }

    function handleTasbihTap() {
      tasbihState.count++;
      tasbihState.total++;
      saveAndSyncTasbih();

      // إطلاق موجة ضوئية متوسعة
      const container = document.getElementById('tasbih-wave-container');
      const wave = document.createElement('span');
      wave.className = 'tasbih-wave';
      container.appendChild(wave);
      setTimeout(() => wave.remove(), 760);

      if (tasbihState.count === tasbihState.goal) {
        showToast(`أتممت ${tasbihState.goal} تسبيحة — تقبّل الله طاعتك`);
      }
    }

    function toggleTasbihGoal() {
      tasbihState.goal = tasbihState.goal === 33 ? 100 : 33;
      saveAndSyncTasbih();
    }

    function resetTasbihCounter() {
      tasbihState.count = 0;
      saveAndSyncTasbih();
    }

    function saveAndSyncTasbih() {
      persistTasbihState();

      document.getElementById('tasbih-phrase-display').textContent = tasbihList[tasbihState.phraseIdx];
      document.getElementById('tasbih-number-display').textContent = tasbihState.count;
      document.getElementById('tasbih-goal-label').textContent = tasbihState.goal;
      document.getElementById('tasbih-total-session').textContent = tasbihState.total;

      const progress = Math.min(1, (tasbihState.count % tasbihState.goal || (tasbihState.count > 0 && tasbihState.count % tasbihState.goal === 0 ? tasbihState.goal : 0)) / tasbihState.goal);
      const offset = RING_CIRCUMFERENCE * (1 - progress);
      document.getElementById('tasbih-progress-ring').style.strokeDashoffset = offset;
    }

    /* ==========================================================================
       6. مواقيت الصلاة وقوس الشمس التفاعلي
       ========================================================================== */
    const citiesData = {
      damascus: { city: 'Damascus', country: 'Syria', label: 'دمشق، سوريا', fallback: [['الفجر','05:12'],['الشروق','06:38'],['الظهر','12:24'],['العصر','15:32'],['المغرب','18:09'],['العشاء','19:28']] },
      aleppo: { city: 'Aleppo', country: 'Syria', label: 'حلب، سوريا', fallback: [['الفجر','05:08'],['الشروق','06:36'],['الظهر','12:20'],['العصر','15:26'],['المغرب','18:03'],['العشاء','19:23']] },
      makkah: { city: 'Makkah', country: 'Saudi Arabia', label: 'مكة المكرمة', fallback: [['الفجر','05:15'],['الشروق','06:31'],['الظهر','12:22'],['العصر','15:41'],['المغرب','18:13'],['العشاء','19:43']] },
      madinah: { city: 'Madinah', country: 'Saudi Arabia', label: 'المدينة المنورة', fallback: [['الفجر','05:18'],['الشروق','06:36'],['الظهر','12:25'],['العصر','15:42'],['المغرب','18:14'],['العشاء','19:44']] },
      cairo: { city: 'Cairo', country: 'Egypt', label: 'القاهرة، مصر', fallback: [['الفجر','05:18'],['الشروق','06:42'],['الظهر','12:30'],['العصر','15:40'],['المغرب','18:18'],['العشاء','19:35']] },
      amman: { city: 'Amman', country: 'Jordan', label: 'عمّان، الأردن', fallback: [['الفجر','05:14'],['الشروق','06:39'],['الظهر','12:26'],['العصر','15:34'],['المغرب','18:12'],['العشاء','19:30']] },
      istanbul: { city: 'Istanbul', country: 'Turkey', label: 'إسطنبول، تركيا', fallback: [['الفجر','05:32'],['الشروق','07:04'],['الظهر','12:48'],['العصر','15:45'],['المغرب','18:31'],['العشاء','19:54']] }
    };
    let activePrayerCity = 'damascus';
    let activePrayerTimes = [];
    let prayerTimezone = Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
    let prayerTimer = null;

    function cityClock(timeZone) {
      return new Intl.DateTimeFormat('en-GB', { timeZone, hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23' }).format(new Date());
    }

    function renderPrayerTimes(times, sourceLabel) {
      activePrayerTimes = times;
      const now = cityClock(prayerTimezone);
      const [hh, mm] = now.split(':').map(Number);
      const nowMinutes = hh * 60 + mm;
      const prayerOnly = times.filter(([name]) => name !== 'الشروق');
      let next = prayerOnly.find(([name, time]) => {
        const [h, m] = time.split(':').map(Number);
        return h * 60 + m > nowMinutes;
      });
      let nextMinutes;
      if (next) {
        const [h,m] = next[1].split(':').map(Number);
        nextMinutes = h * 60 + m;
      } else {
        next = [prayerOnly[0][0], prayerOnly[0][1]];
        const [h,m] = next[1].split(':').map(Number);
        nextMinutes = h * 60 + m + 1440;
      }
      const secondsNow = hh * 3600 + mm * 60 + Number(now.split(':')[2]);
      let remaining = nextMinutes * 60 - secondsNow;
      const hours = Math.floor(remaining / 3600);
      const minutes = Math.floor((remaining % 3600) / 60);
      const seconds = remaining % 60;
      const countdown = [hours, minutes, seconds].map(v => String(v).padStart(2,'0')).join(':');
      document.getElementById('next-prayer-pill').textContent = `القادمة: ${next[0]} · ${countdown}`;

      const sunrise = times.find(([name]) => name === 'الشروق');
      const sunset = times.find(([name]) => name === 'المغرب');
      const fajr = times.find(([name]) => name === 'الفجر');
      const [nowH, nowM] = now.split(':').map(Number);
      const dayStart = fajr ? fajr[1].split(':').map(Number) : [6,0];
      const dayEnd = sunset ? sunset[1].split(':').map(Number) : [18,0];
      const startM = dayStart[0]*60+dayStart[1], endM = dayEnd[0]*60+dayEnd[1];
      const t = Math.max(0, Math.min(1, ((nowH*60+nowM)-startM) / Math.max(1,endM-startM)));
      const sx = (1-t)*(1-t)*35 + 2*(1-t)*t*200 + t*t*365;
      const sy = (1-t)*(1-t)*90 + 2*(1-t)*t*(-18) + t*t*90;
      document.getElementById('sun-orb-group').setAttribute('transform', `translate(${sx.toFixed(1)}, ${sy.toFixed(1)})`);
      const arc = document.getElementById('sun-active-arc');
      arc.style.strokeDasharray = '520';
      arc.style.strokeDashoffset = String(520 * (1-t));

      const highlightName = next[0];
      document.getElementById('prayer-times-grid').innerHTML = times.map(([name,time]) => `
        <div class="rounded-2xl p-3 text-center transition-all ${name === highlightName ? 'bg-accent-soft border border-accent-custom scale-[1.03]' : 'theme-elevated'}">
          <div class="text-[11px] ${name === highlightName ? 'text-accent font-extrabold' : 'text-muted-custom'}">${escapeHtml(name)}</div>
          <div class="text-base sm:text-lg font-black text-main mt-0.5 tabular-nums">${escapeHtml(time)}</div>
        </div>`).join('');
      let status = document.getElementById('prayer-source-status');
      if (!status) {
        status = document.createElement('p'); status.id = 'prayer-source-status';
        status.className = 'bento-inner text-[10px] text-muted-custom text-left';
        document.getElementById('prayer-times-grid').after(status);
      }
      status.textContent = sourceLabel;
    }

    async function changePrayerCity(cityKey) {
      activePrayerCity = citiesData[cityKey] ? cityKey : 'damascus';
      const city = citiesData[activePrayerCity];
      document.getElementById('prayer-city-select').value = activePrayerCity;
      document.getElementById('prayer-times-grid').innerHTML = '<div class="col-span-full text-center text-xs text-sub py-3">جارٍ جلب مواقيت الصلاة…</div>';
      try {
        const url = `https://api.aladhan.com/v1/timingsByCity?city=${encodeURIComponent(city.city)}&country=${encodeURIComponent(city.country)}&method=3`;
        const response = await fetch(url, { headers: { Accept: 'application/json' }, cache: 'no-store' });
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        const payload = await response.json();
        if (payload.code !== 200 || !payload.data?.timings) throw new Error('Invalid prayer response');
        const t = payload.data.timings;
        const clean = value => String(value || '').match(/\d{2}:\d{2}/)?.[0];
        const mapped = [['الفجر',clean(t.Fajr)],['الشروق',clean(t.Sunrise)],['الظهر',clean(t.Dhuhr)],['العصر',clean(t.Asr)],['المغرب',clean(t.Maghrib)],['العشاء',clean(t.Isha)]];
        if (mapped.some(([,v]) => !v)) throw new Error('Incomplete prayer times');
        prayerTimezone = payload.data.meta?.timezone || 'UTC';
        renderPrayerTimes(mapped, `المصدر: AlAdhan · ${city.label} · تُحدّث حسب التاريخ والمدينة`);
      } catch (error) {
        prayerTimezone = Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
        renderPrayerTimes(city.fallback, `تعذّر الاتصال بمصدر المواقيت؛ المعروض تقديري وغير مُحدّث · ${city.label}`);
      }
      clearInterval(prayerTimer);
      prayerTimer = setInterval(() => renderPrayerTimes(activePrayerTimes, document.getElementById('prayer-source-status')?.textContent || ''), 1000);
    }

    /* ==========================================================================
       7. آية اليوم بالرسم العثماني
       ========================================================================== */
    const ayahsCollection = [
      {
        surah: 'سورة الشرح · الآية ٥ - ٦',
        text: '﴿ فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾',
        tafsir: 'التفسير الميسر: فإن مع الضيق والشدة سعةً وفرجاً، إن مع الضيق والشدة سعةً وفرجاً.'
      },
      {
        surah: 'سورة الرعد · الآية ٢٨',
        text: '﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾',
        tafsir: 'التفسير الميسر: ألا بذكر الله وطاعته تسكن القلوب وتستأنس وتزول عنها وحشتها.'
      },
      {
        surah: 'سورة الطلاق · الآية ٣',
        text: '﴿ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ۚ إِنَّ اللَّهَ بَالِغُ أَمْرِهِ ﴾',
        tafsir: 'التفسير الميسر: ومن يثق بالله في كفايته أمره فهو كافيه، إن الله منفذ أمره لا يفوته شيء.'
      }
    ];
    let ayahIdx = 0;

    function cycleDailyAyah() {
      ayahIdx = (ayahIdx + 1) % ayahsCollection.length;
      const item = ayahsCollection[ayahIdx];
      document.getElementById('daily-ayah-surah').textContent = item.surah;
      const body = document.getElementById('daily-ayah-body');
      body.innerHTML = `
        <div class="morph-in space-y-2">
          <p class="font-quran text-2xl sm:text-3xl leading-[2] text-main text-center">${item.text}</p>
          <p class="text-xs text-sub text-center leading-relaxed">${item.tafsir}</p>
        </div>
      `;
    }

    function copyDailyAyah(e) {
      if (e) createRipple(e);
      const item = ayahsCollection[ayahIdx];
      copyStringToClipboard(`${item.text}\n(${item.surah}) — تطبيق أَنْسَقُور`, 'تم نسخ الآية الكريمة');
    }

    /* ==========================================================================
       8. محاكي شاشة التلفاز (Android TV + D-Pad Focus Ring)
       ========================================================================== */
    const tvSections = [
      { code: '01', title: 'المصحف المتصل', desc: 'عرض صفحتين متقابلتين بالرسم العثماني بخط عريض واضح للقراءة الجماعية.', badge: 'جاهز للقراءة' },
      { code: '02', title: 'الأجزاء الثلاثون', desc: 'فهرس بصري سريع يتيح الانتقال لأي جزء أو سورة بضغطات ريموت معدودة.', badge: 'تنقل سريع' },
      { code: '03', title: 'استوديو التلاوات', desc: 'تشغيل التلاوات الخاشعة عبر EveryAyah مع عرض الآية المتلوة على الشاشة.', badge: 'صوت نقي' },
      { code: '04', title: 'أذكار الصباح', desc: 'شرائح أذكار متتابعة بتصميم ليلي مريح للعين في أرجاء المنزل.', badge: 'حصن المسلم' }
    ];
    let tvActiveIndex = 0;

    function renderTvStage() {
      const container = document.getElementById('tv-cards-container');
      container.innerHTML = tvSections.map((sec, idx) => {
        const isFocused = idx === tvActiveIndex;
        return `
          <div onclick="tvActiveIndex=${idx}; renderTvStage();" class="cursor-pointer rounded-2xl p-4 transition-all duration-300 border-2 ${isFocused ? 'bento-card border-accent-custom scale-[1.04] shadow-xl' : 'border-transparent opacity-65 hover:opacity-90'}">
            <div class="flex items-center justify-between text-[11px] font-extrabold ${isFocused ? 'text-accent' : 'text-muted-custom'}">
              <span>${sec.code}</span>
              ${isFocused ? '<span>●</span>' : ''}
            </div>
            <div class="font-extrabold text-sm text-main mt-2">${sec.title}</div>
            <div class="text-[11px] text-sub mt-1 line-clamp-2 leading-relaxed">${sec.desc}</div>
          </div>
        `;
      }).join('');

      const active = tvSections[tvActiveIndex];
      document.getElementById('tv-live-preview-banner').innerHTML = `
        <div class="bento-inner morph-in space-y-0.5">
          <div class="text-xs font-extrabold text-accent">${active.title}</div>
          <div class="text-xs text-sub">${active.desc}</div>
        </div>
        <span class="bento-inner px-3 py-1 rounded-full bg-accent-soft text-[11px] font-bold shrink-0 self-start sm:self-center">
          ${active.badge}
        </span>
      `;
    }

    function moveTvFocus(step) {
      tvActiveIndex = (tvActiveIndex + step + tvSections.length) % tvSections.length;
      renderTvStage();
    }

    function confirmTvFocus(e) {
      if (e) createRipple(e);
      showToast(`TV: تم فتح «${tvSections[tvActiveIndex].title}»`);
    }

    /* ==========================================================================
       9. قسم التقييمات الفورية
       ========================================================================== */
    let currentRating = 5;
    let userReviews = [];

    function selectRating(val) {
      currentRating = Math.max(1, Math.min(5, Number(val) || 5));
      document.querySelectorAll('.rating-star').forEach((el, i) => {
        const selected = i < currentRating;
        el.style.opacity = selected ? '1' : '0.28';
        el.setAttribute('aria-pressed', String(selected));
      });
    }

    function renderReviews() {
      const box = document.getElementById('feedback-items-container');
      if (!box) return;
      box.replaceChildren();

      if (!userReviews.length) {
        const empty = document.createElement('p');
        empty.className = 'text-xs text-sub text-center py-3';
        empty.textContent = 'لا توجد تقييمات معتمدة للعرض حالياً.';
        box.append(empty);
        return;
      }

      userReviews.forEach(rev => {
        const card = document.createElement('article');
        card.className = 'morph-in theme-elevated rounded-2xl px-4 py-3 space-y-2';

        const header = document.createElement('div');
        header.className = 'flex items-center justify-between gap-3';
        const author = document.createElement('strong');
        author.className = 'text-xs font-bold text-main';
        author.textContent = String(rev.name || 'زائر أَنْسَقُور');
        const stars = document.createElement('span');
        stars.className = 'text-xs text-accent shrink-0';
        const rating = Math.max(0, Math.min(5, Math.floor(Number(rev.rating) || 0)));
        stars.textContent = '★'.repeat(rating) + '☆'.repeat(5 - rating);
        header.append(author, stars);

        const message = document.createElement('p');
        message.className = 'text-xs text-sub leading-relaxed';
        message.textContent = String(rev.comment || '');

        card.append(header, message);
        box.append(card);
      });
    }

    async function loadSiteCommunityStats() {
      const status = document.getElementById('community-stats-status');
      try {
        const response = await fetch('/api/site-stats', {
          headers: { Accept: 'application/json' },
          cache: 'no-store'
        });
        if (!response.ok) throw new Error('stats_unavailable');
        const data = await response.json();
        const count = Math.max(0, Number(data.ratingCount) || 0);
        const average = count > 0 && data.ratingAverage != null
          ? Number(data.ratingAverage).toFixed(1)
          : '—';

        document.getElementById('rating-average').textContent = average;
        document.getElementById('rating-count').textContent = count.toLocaleString('ar');
        document.getElementById('download-count').textContent =
          Math.max(0, Number(data.downloads) || 0).toLocaleString('ar');

        userReviews = Array.isArray(data.reviews) ? data.reviews : [];
        renderReviews();
        if (status) status.textContent = 'بيانات مباشرة من الموقع';
      } catch (_) {
        if (status) status.textContent = 'تعذر تحديث البيانات حالياً';
        const box = document.getElementById('feedback-items-container');
        if (box) {
          box.replaceChildren();
          const message = document.createElement('p');
          message.className = 'text-xs text-sub text-center py-3';
          message.textContent = 'تعذر تحميل الآراء والإحصاءات. حاول تحديث الصفحة.';
          box.append(message);
        }
      }
    }

    async function handleFeedbackSubmit(e) {
      e.preventDefault();
      const form = e.currentTarget;
      const input = document.getElementById('feedback-text-input');
      const txt = input.value.trim();
      const button = form.querySelector('button[type="submit"]');
      if (txt.length < 12) {
        showToast('اكتب رأياً لا يقل عن 12 حرفاً');
        return;
      }

      if (button) {
        button.disabled = true;
        button.textContent = 'جارٍ إرسال التقييم…';
      }

      try {
        const response = await fetch('/api/reviews', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
          body: JSON.stringify({
            name: 'زائر أَنْسَقُور',
            rating: currentRating,
            comment: txt,
            company: ''
          })
        });
        const result = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(result.error || 'تعذر إرسال التقييم.');
        input.value = '';
        showToast('وصل تقييمك، وسيظهر للجميع بعد مراجعته واعتماده.');
        await loadSiteCommunityStats();
      } catch (error) {
        showToast(error.message || 'تعذر إرسال التقييم حالياً.');
      } finally {
        if (button) {
          button.disabled = false;
          button.textContent = 'نشر الرأي';
        }
      }
    }

    /* ==========================================================================
       10. النوافذ المنبثقة وتأثيرات Ripple و Scroll Reveal
       ========================================================================== */
    function openDownloadModal(mode, e) {
      if (e) createRipple(e);
      const modal = document.getElementById('download-modal');
      modal.classList.add('open');

      const mob = document.getElementById('modal-opt-mobile');
      const tv = document.getElementById('modal-opt-tv');
      if (mode === 'tv') {
        tv.classList.add('border-accent-custom');
        tv.classList.remove('border-transparent');
        mob.classList.remove('border-accent-custom');
        mob.classList.add('border-transparent');
      } else {
        mob.classList.add('border-accent-custom');
        mob.classList.remove('border-transparent');
        tv.classList.remove('border-accent-custom');
        tv.classList.add('border-transparent');
      }
    }

    function closeDownloadModal() {
      document.getElementById('download-modal').classList.remove('open');
    }

    function startApkDownload(label, e) {
      if (e) createRipple(e);

      // One signed Android package supports both phone and Android TV launchers.
      const downloadUrl = new URL('/downloads/app-release.apk', window.location.origin);
      const link = document.createElement('a');
      link.href = downloadUrl.toString();
      link.download = 'noor-alabad.apk';
      link.rel = 'noopener';
      link.hidden = true;
      document.body.appendChild(link);
      link.click();
      link.remove();

      closeDownloadModal();
      showToast('بدأ تنزيل ' + (label || 'أَنْسَقُور') + '؛ تحقق من إشعارات التنزيل.');
    }

    function openPrivacyModal() {
      document.getElementById('privacy-modal').classList.add('open');
    }

    function closePrivacyModal() {
      document.getElementById('privacy-modal').classList.remove('open');
    }

    function createRipple(event) {
      const btn = event.currentTarget;
      if (!btn) return;
      const circle = document.createElement('span');
      const diameter = Math.max(btn.clientWidth, btn.clientHeight);
      const rect = btn.getBoundingClientRect();
      circle.style.width = circle.style.height = `${diameter}px`;
      circle.style.left = `${event.clientX - rect.left - diameter / 2}px`;
      circle.style.top = `${event.clientY - rect.top - diameter / 2}px`;
      circle.className = 'ripple-wave';
      btn.appendChild(circle);
      setTimeout(() => circle.remove(), 600);
    }

    async function copyStringToClipboard(text, msg) {
      let copied = false;
      let ta = null;

      try {
        if (navigator.clipboard?.writeText && window.isSecureContext) {
          try {
            await navigator.clipboard.writeText(String(text));
            copied = true;
          } catch (_) {
            // Continue with the legacy selection-based fallback.
          }
        }

        if (!copied) {
          ta = document.createElement('textarea');
          ta.value = String(text);
          ta.setAttribute('readonly', '');
          ta.style.position = 'fixed';
          ta.style.opacity = '0';
          ta.style.pointerEvents = 'none';
          document.body.appendChild(ta);
          ta.select();
          copied = document.execCommand('copy') === true;
        }

        if (!copied) throw new Error('clipboard_unavailable');
        showToast(msg);
      } catch (_) {
        showToast('تعذّر النسخ');
      } finally {
        ta?.remove();
      }
    }

    function copyShareLink() {
      copyStringToClipboard('https://noor-alabad.pages.dev/', 'تم نسخ رابط موقع أَنْسَقُور');
    }

    let toastTimeout;
    function showToast(msg) {
      const toast = document.getElementById('toast-notification');
      toast.textContent = msg;
      toast.classList.remove('opacity-0', 'translate-y-4');
      clearTimeout(toastTimeout);
      toastTimeout = setTimeout(() => {
        toast.classList.add('opacity-0', 'translate-y-4');
      }, 2800);
    }

    // تحديث شريط التقدم العلوي وحركة Parallax
    let scrollUpdateFrame = 0;
    window.addEventListener('scroll', () => {
      if (scrollUpdateFrame) return;
      scrollUpdateFrame = requestAnimationFrame(() => {
        scrollUpdateFrame = 0;
        const scrollTop = window.scrollY;
        const docHeight = document.documentElement.scrollHeight - window.innerHeight;
        const pct = docHeight > 0 ? (scrollTop / docHeight) * 100 : 0;
        document.getElementById('scroll-progress').style.width = `${pct}%`;

        const blurDepth = Math.min(1, scrollTop / 240);
        const headerBlur = (18 + blurDepth * 12).toFixed(1);
        const headerSat = Math.round(165 + blurDepth * 40);
        document.documentElement.style.setProperty('--header-blur', `${headerBlur}px`);
        document.documentElement.style.setProperty('--header-sat', `${headerSat}%`);
        const navPill = document.querySelector('.floating-pill');
        if (navPill) navPill.classList.toggle('is-scrolled', scrollTop > 24);

        const orb1 = document.getElementById('orb-1');
        const orb2 = document.getElementById('orb-2');
        if (orb1) orb1.style.transform = `translateY(${scrollTop * 0.14}px)`;
        if (orb2) orb2.style.transform = `translateY(${-scrollTop * 0.1}px)`;
      });
    }, { passive: true });

    // مراقبة ظهور العناصر أثناء التمرير (IntersectionObserver)
    function initScrollReveals() {
      const revealElements = document.querySelectorAll('.reveal-up');
      if (!('IntersectionObserver' in window)) {
        revealElements.forEach(el => el.classList.add('is-visible'));
        return;
      }

      const observer = new IntersectionObserver((entries) => {
        entries.forEach(entry => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
            observer.unobserve(entry.target);
          }
        });
      }, { threshold: 0.12 });

      revealElements.forEach(el => observer.observe(el));
    }

    window.addEventListener('keydown', (event) => {
      if (event.key === 'Escape') { closeDownloadModal(); closePrivacyModal(); }
      if (event.key === 'ArrowRight') moveTvFocus(-1);
      if (event.key === 'ArrowLeft') moveTvFocus(1);
      if (event.key === 'ArrowUp') moveTvFocus(-2);
      if (event.key === 'ArrowDown') moveTvFocus(2);
      if (event.key === 'Enter' && document.activeElement?.closest('#tv-cards-container')) confirmTvFocus();
    });

    // التهيئة بعد اكتمال بناء DOM، دون انتظار الصور أو بقية موارد الصفحة.
    function initializeHomepage() {
      resizeCanvas();
      if (!motionPaused) animateCanvas();
      if (motionPaused) document.documentElement.classList.add('motion-paused');
      const motionButton = document.getElementById('motion-toggle');
      motionButton.textContent = motionPaused ? 'تشغيل الحركة' : 'إيقاف الحركة';
      motionButton.setAttribute('aria-pressed', String(motionPaused));
      switchPhoneScreen('mushaf');
      renderTasbihPhrases();
      saveAndSyncTasbih();
      changePrayerCity(document.getElementById('prayer-city-select').value || 'damascus');
      renderTvStage();
      renderReviews();
      loadSiteCommunityStats();
      initScrollReveals();
    }

    if (document.readyState === 'loading') {
      document.addEventListener('DOMContentLoaded', initializeHomepage, { once: true });
    } else {
      initializeHomepage();
    }
  