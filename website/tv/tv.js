(() => {
  "use strict";
  const q = (selector, root = document) => root.querySelector(selector);
  const qa = (selector, root = document) => Array.prototype.slice.call(root.querySelectorAll(selector));
  const views = ["home", "quran", "adhkar"];
  let currentView = "home";
  let surahs = [];
  let ayahsBySurah = new Map();
  let currentSurah = Number(readStorage("noor-tv-last-surah", "1")) || 1;
  let currentFontSize = Number(readStorage("noor-tv-font-size", "25")) || 25;
  let period = "morning";
  let currentDhikr = 0;
  let currentAyah = 1;
  let currentReciterIndex = 0;
  const reciters = [
    {name:"الشيخ مشاري راشد العفاسي",folder:"Alafasy_128kbps"},
    {name:"الشيخ محمود خليل الحصري",folder:"Husary_64kbps"},
    {name:"الشيخ عبد الباسط عبد الصمد",folder:"Abdul_Basit_Murattal_64kbps"},
    {name:"الشيخ ماهر المعيقلي",folder:"MaherAlMuaiqly128kbps"},
    {name:"الشيخ عبد الرحمن السديس",folder:"Abdurrahmaan_As-Sudais_192kbps"},
    {name:"الشيخ سعود الشريم",folder:"Saood_ash-Shuraym_128kbps"},
    {name:"الشيخ سعد الغامدي",folder:"Ghamadi_40kbps"}
  ];

  function readStorage(key, fallback) {
    try { return localStorage.getItem(key) || fallback; } catch (_) { return fallback; }
  }
  function writeStorage(key, value) {
    try { localStorage.setItem(key, String(value)); } catch (_) {}
  }

  const adhkar = [
    {periods:["morning"],title:"ذكر الصباح",text:"أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",source:"صحيح مسلم (٢٧٢٣)",repeat:"مرة واحدة"},
    {periods:["evening"],title:"ذكر المساء",text:"أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",source:"صحيح مسلم (٢٧٢٣)",repeat:"مرة واحدة"},
    {periods:["morning"],title:"دعاء الصباح",text:"اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",source:"سنن أبي داود (٥٠٦٨) وجامع الترمذي (٣٣٩١)",repeat:"مرة واحدة"},
    {periods:["evening"],title:"دعاء المساء",text:"اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",source:"سنن أبي داود (٥٠٦٨) وجامع الترمذي (٣٣٩١)",repeat:"مرة واحدة"},
    {periods:["morning","evening"],title:"التحصين باسم الله",text:"بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",source:"سنن أبي داود (٥٠٨٨) وجامع الترمذي (٣٣٨٨)",repeat:"ثلاث مرات صباحاً وثلاث مرات مساءً"},
    {periods:["morning","evening"],title:"سيد الاستغفار",text:"اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",source:"صحيح البخاري (٦٣٠٦)",repeat:"مرة واحدة"},
    {periods:["morning","evening"],title:"المعوّذات",text:"قُلْ هُوَ اللَّهُ أَحَدٌ، اللَّهُ الصَّمَدُ، لَمْ يَلِدْ وَلَمْ يُولَدْ، وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ. قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ، مِنْ شَرِّ مَا خَلَقَ، وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ، وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ، وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ. قُلْ أَعُوذُ بِرَبِّ النَّاسِ، مَلِكِ النَّاسِ، إِلَٰهِ النَّاسِ، مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ، الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ، مِنَ الْجِنَّةِ وَالنَّاسِ",source:"سنن أبي داود (٥٠٨٢) وجامع الترمذي (٣٥٧٥)؛ حديث حسن صحيح",repeat:"ثلاث مرات"},
    {periods:["morning","evening"],title:"سبحان الله وبحمده",text:"سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",source:"صحيح مسلم (٢٦٩٢)",repeat:"مائة مرة في اليوم"},
    {periods:["evening"],title:"الاستعاذة بكلمات الله",text:"أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",source:"أحمد والنسائي في عمل اليوم والليلة والترمذي؛ وردت ثلاثاً في المساء",repeat:"ثلاث مرات مساءً"}
  ];

  function setView(name, push) {
    currentView = views.indexOf(name) >= 0 ? name : "home";
    views.forEach(function(view) { q("#" + view + "-view").hidden = view !== currentView; });
    if (push !== false) history.pushState({view:currentView}, "", "#" + currentView);
    if (currentView === "quran") loadQuran();
    if (currentView === "adhkar") renderDhikr();
    const first = q("#" + currentView + "-view button");
    if (first) window.setTimeout(function(){ first.focus(); }, 40);
  }

  async function loadQuran() {
    if (surahs.length) { renderSurah(currentSurah); return; }
    q("#quran-progress").textContent = "جارٍ تحميل المصحف...";
    try {
      const responses = await Promise.all([
        fetch("./data/quran-metadata.xml"),
        fetch("./data/quran-uthmani.txt")
      ]);
      if (!responses[0].ok || !responses[1].ok) throw new Error("تعذر تنزيل ملفات المصحف");
      const xmlText = await responses[0].text();
      const quranText = await responses[1].text();
      const xml = new DOMParser().parseFromString(xmlText, "application/xml");
      if (xml.querySelector("parsererror")) throw new Error("ملف بيانات السور غير صالح");
      surahs = Array.prototype.slice.call(xml.querySelectorAll("sura")).map(function(node) {
        return {
          id:Number(node.getAttribute("index")),
          name:node.getAttribute("name"),
          ayas:Number(node.getAttribute("ayas")),
          type:node.getAttribute("type") === "Meccan" ? "مكية" : "مدنية"
        };
      });
      if (surahs.length !== 114) throw new Error("عدد السور لا يطابق المصحف الكامل");
      quranText.split(/\r?\n/).forEach(function(line) {
        if (!line) return;
        const first = line.indexOf("|");
        const second = line.indexOf("|", first + 1);
        if (first < 1 || second < 0) return;
        const surahId = Number(line.slice(0, first));
        const ayahId = Number(line.slice(first + 1, second));
        const text = line.slice(second + 1);
        if (!surahId || !ayahId || !text) return;
        if (!ayahsBySurah.has(surahId)) ayahsBySurah.set(surahId, []);
        ayahsBySurah.get(surahId).push({number:ayahId,text:text});
      });
      const totalAyahs = Array.from(ayahsBySurah.values()).reduce(function(sum, list){ return sum + list.length; }, 0);
      if (totalAyahs !== 6236) throw new Error("عدد آيات المصحف لا يطابق بيانات المصدر");
      buildSurahList();
      q("#quran-progress").textContent = "١١٤ سورة · ٦٬٢٣٦ آية";
      q("#storage-status").textContent = "المصحف جاهز للقراءة";
      renderSurah(currentSurah);
    } catch (error) {
      q("#quran-progress").textContent = error.message || "تعذر تحميل المصحف";
      q("#ayah-list").textContent = "تحقق من اتصال الإنترنت ثم أعد فتح المصحف.";
    }
  }

  function buildSurahList() {
    const list = q("#surah-list");
    list.replaceChildren();
    surahs.forEach(function(surah) {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "surah-button";
      button.dataset.surah = String(surah.id);
      button.textContent = surah.id + ". " + surah.name;
      button.addEventListener("click", function(){ renderSurah(surah.id); });
      list.append(button);
    });
  }

  function stopRecitation(message) {
    const audio = q("#recitation-audio");
    if (audio) {
      audio.pause();
      audio.removeAttribute("src");
      audio.load();
    }
    q("#recitation-status").textContent = message || "تم إيقاف التلاوة.";
    q("#recitation-play").textContent = "تشغيل التلاوة";
  }

  function playCurrentAyah() {
    const surah = surahs.find(function(item){ return item.id === currentSurah; });
    if (!surah) return;
    const ayah = Math.min(surah.ayas, Math.max(1, currentAyah));
    currentAyah = ayah;
    const reciter = reciters[currentReciterIndex];
    const audio = q("#recitation-audio");
    const surahNumber = String(currentSurah).padStart(3, "0");
    const ayahNumber = String(currentAyah).padStart(3, "0");
    audio.src = "https://everyayah.com/data/" + reciter.folder + "/" + surahNumber + ayahNumber + ".mp3";
    q("#recitation-status").textContent = "جارٍ تحميل تلاوة " + reciter.name + " · الآية " + ayah;
    q("#recitation-play").textContent = "إيقاف مؤقت";
    const attempt = audio.play();
    if (attempt && typeof attempt.catch === "function") {
      attempt.catch(function() {
        q("#recitation-status").textContent = "تعذر بدء الصوت. تحقق من اتصال التلفاز بالإنترنت ثم أعد المحاولة.";
        q("#recitation-play").textContent = "إعادة التشغيل";
      });
    }
  }

  function moveAyah(delta) {
    const surah = surahs.find(function(item){ return item.id === currentSurah; });
    if (!surah) return;
    currentAyah = Math.min(surah.ayas, Math.max(1, currentAyah + delta));
    playCurrentAyah();
  }

  function renderSurah(id) {
    const surah = surahs.find(function(item){ return item.id === id; });
    const ayahs = ayahsBySurah.get(id);
    if (!surah || !ayahs || ayahs.length !== surah.ayas) return;
    stopRecitation("اختر تشغيل التلاوة للاستماع.");
    currentSurah = id;
    currentAyah = 1;
    writeStorage("noor-tv-last-surah", currentSurah);
    q("#surah-name").textContent = "سورة " + surah.name;
    q("#surah-meta").textContent = surah.type + " · " + surah.ayas + " آيات";
    q("#quran-progress").textContent = "السورة " + id + " من ١١٤";
    q("#bismillah").hidden = id === 1 || id === 9;
    const area = q("#ayah-list");
    area.replaceChildren();
    ayahs.forEach(function(ayah) {
      const span = document.createElement("span");
      span.className = "ayah-block";
      span.append(document.createTextNode(ayah.text + " "));
      const marker = document.createElement("span");
      marker.className = "ayah-marker";
      marker.textContent = String(ayah.number);
      span.append(marker, document.createTextNode(" "));
      area.append(span);
    });
    qa(".surah-button").forEach(function(button) {
      const active = Number(button.dataset.surah) === id;
      button.classList.toggle("active", active);
      button.setAttribute("aria-pressed", String(active));
    });
    area.style.fontSize = currentFontSize + "px";
    const activeButton = q('.surah-button[data-surah="' + id + '"]');
    if (activeButton) activeButton.scrollIntoView({block:"nearest"});
    area.scrollTop = 0;
  }

  function moveSurah(delta) {
    if (!surahs.length) return;
    renderSurah(Math.min(114, Math.max(1, currentSurah + delta)));
  }

  function renderDhikr() {
    const list = adhkar.filter(function(item){ return item.periods.indexOf(period) >= 0; });
    if (!list.length) return;
    currentDhikr = Math.min(currentDhikr, list.length - 1);
    const item = list[currentDhikr];
    q("#dhikr-count").textContent = "الذكر " + (currentDhikr + 1) + " من " + list.length;
    q("#dhikr-title").textContent = item.title;
    q("#dhikr-text").textContent = item.text;
    q("#dhikr-source").textContent = item.source;
    q("#dhikr-repeat").textContent = item.repeat;
    qa("[data-period]").forEach(function(button){ button.classList.toggle("active", button.dataset.period === period); });
  }

  function moveDhikr(delta) {
    const list = adhkar.filter(function(item){ return item.periods.indexOf(period) >= 0; });
    currentDhikr = (currentDhikr + delta + list.length) % list.length;
    renderDhikr();
  }

  qa("[data-open]").forEach(function(button){ button.addEventListener("click", function(){ setView(button.dataset.open); }); });
  qa("[data-home]").forEach(function(button){ button.addEventListener("click", function(){ setView("home"); }); });
  qa("[data-period]").forEach(function(button){
    button.addEventListener("click", function(){ period = button.dataset.period; currentDhikr = 0; renderDhikr(); });
  });
  q("#surah-previous").addEventListener("click", function(){ moveSurah(-1); });
  q("#surah-next").addEventListener("click", function(){ moveSurah(1); });
  q("#reciter-name").textContent = reciters[currentReciterIndex].name;
  q("#reciter-cycle").addEventListener("click", function() {
    currentReciterIndex = (currentReciterIndex + 1) % reciters.length;
    q("#reciter-name").textContent = reciters[currentReciterIndex].name;
    q("#recitation-status").textContent = "تم اختيار " + reciters[currentReciterIndex].name;
    if (!q("#recitation-audio").paused) playCurrentAyah();
  });
  q("#recitation-play").addEventListener("click", function() {
    const audio = q("#recitation-audio");
    if (audio.src && !audio.paused) {
      audio.pause();
      q("#recitation-play").textContent = "متابعة التلاوة";
      q("#recitation-status").textContent = "التلاوة متوقفة مؤقتاً.";
    } else if (audio.src && audio.paused) {
      const attempt = audio.play();
      if (attempt && typeof attempt.catch === "function") attempt.catch(function(){ playCurrentAyah(); });
      q("#recitation-play").textContent = "إيقاف مؤقت";
      q("#recitation-status").textContent = "متابعة التلاوة · الآية " + currentAyah;
    } else {
      playCurrentAyah();
    }
  });
  q("#recitation-stop").addEventListener("click", function(){ stopRecitation(); });
  q("#ayah-previous").addEventListener("click", function(){ moveAyah(-1); });
  q("#ayah-next").addEventListener("click", function(){ moveAyah(1); });
  q("#recitation-audio").addEventListener("ended", function() {
    const surah = surahs.find(function(item){ return item.id === currentSurah; });
    if (surah && currentAyah < surah.ayas) {
      currentAyah += 1;
      playCurrentAyah();
    } else {
      q("#recitation-status").textContent = "اكتملت تلاوة السورة.";
      q("#recitation-play").textContent = "إعادة التشغيل";
    }
  });
  q("#recitation-audio").addEventListener("error", function() {
    if (!this.getAttribute("src")) return;
    q("#recitation-status").textContent = "تعذر تحميل ملف التلاوة من EveryAyah. تحقق من الاتصال أو جرّب قارئاً آخر.";
    q("#recitation-play").textContent = "إعادة التشغيل";
  });
  q("#dhikr-previous").addEventListener("click", function(){ moveDhikr(-1); });
  q("#dhikr-next").addEventListener("click", function(){ moveDhikr(1); });
  q("#font-smaller").addEventListener("click", function(){
    currentFontSize = Math.max(18, currentFontSize - 2);
    writeStorage("noor-tv-font-size", currentFontSize);
    q("#ayah-list").style.fontSize = currentFontSize + "px";
  });
  q("#font-larger").addEventListener("click", function(){
    currentFontSize = Math.min(44, currentFontSize + 2);
    writeStorage("noor-tv-font-size", currentFontSize);
    q("#ayah-list").style.fontSize = currentFontSize + "px";
  });
  q("#return-site").addEventListener("click", function(){ location.href = "../"; });

  function focusInDirection(direction) {
    const current = document.activeElement;
    if (!current || !current.getBoundingClientRect) return false;
    const rect = current.getBoundingClientRect();
    const centerX = rect.left + rect.width / 2;
    const centerY = rect.top + rect.height / 2;
    const candidates = qa('button:not([disabled]), a[href], [tabindex="0"]')
      .filter(function(node){ return node !== current && !node.closest("[hidden]"); });
    let best = null;
    let bestScore = Infinity;
    candidates.forEach(function(node) {
      const r = node.getBoundingClientRect();
      const dx = r.left + r.width / 2 - centerX;
      const dy = r.top + r.height / 2 - centerY;
      const primary = direction === "left" ? -dx : direction === "right" ? dx : direction === "up" ? -dy : dy;
      const secondary = direction === "left" || direction === "right" ? Math.abs(dy) : Math.abs(dx);
      if (primary <= 3) return;
      const score = primary + secondary * 1.8 + secondary * secondary / Math.max(primary, 1);
      if (score < bestScore) { bestScore = score; best = node; }
    });
    if (!best) return false;
    best.focus();
    best.scrollIntoView({block:"nearest",inline:"nearest"});
    return true;
  }

  document.addEventListener("keydown", function(event) {
    const keys = ["ArrowLeft","ArrowRight","ArrowUp","ArrowDown"];
    if (keys.indexOf(event.key) >= 0) {
      if (focusInDirection(event.key.replace("Arrow","").toLowerCase())) event.preventDefault();
      return;
    }
    if ((event.key === "Escape" || event.key === "Backspace" || event.key === "BrowserBack") && currentView !== "home") {
      event.preventDefault();
      setView("home");
    }
  });

  window.addEventListener("popstate", function() {
    const requested = location.hash.replace("#", "");
    setView(views.indexOf(requested) >= 0 ? requested : "home", false);
  });

  if ("serviceWorker" in navigator) {
    window.addEventListener("load", function() {
      navigator.serviceWorker.register("./service-worker.js").then(function() {
        q("#storage-status").textContent = "تجربة الشاشة جاهزة";
      }).catch(function(){
        q("#storage-status").textContent = "تجربة الشاشة عبر المتصفح";
      });
    });
  }
})();