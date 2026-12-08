(() => {
  "use strict";
  const q = (selector, root = document) => root.querySelector(selector);
  const qa = (selector, root = document) => Array.prototype.slice.call(root.querySelectorAll(selector));
  const views = ["home", "quran", "juz", "recitations", "adhkar", "favorites"];
  let currentView = "home";
  let surahs = [];
  let ayahsBySurah = new Map();
  let quranLoadPromise = null;

  let currentSurah = Number(readStorage("noor-tv-last-surah", "1")) || 1;
  let currentAyah = Number(readStorage("noor-tv-last-ayah", "1")) || 1;
  let currentFontSize = Number(readStorage("noor-tv-font-size", "27")) || 27;
  let continuousAutoAdvance = readStorage("noor-tv-autoplay", "1") !== "0";
  let currentSpeedIndex = Number(readStorage("noor-tv-speed-idx", "0")) || 0;
  const speedOptions = [1.0, 1.25, 1.5, 0.75];

  let period = "morning";
  let currentDhikr = 0;
  let dhikrTaps = 0;
  let currentReciterIndex = Number(readStorage("noor-tv-reciter", "0")) || 0;
  let favoriteSurahs = new Set(readJsonStorage("noor-tv-fav-surahs", []));
  let bookmarkedAyahs = readJsonStorage("noor-tv-bookmarked-ayahs", []); // array of "surahId:ayahNumber"

  const reciters = [
    { name: "الشيخ مشاري راشد العفاسي", style: "تلاوة مرتلة هادئة", folder: "Alafasy_128kbps" },
    { name: "الشيخ محمود خليل الحصري", style: "مصحف معلم متقن", folder: "Husary_64kbps" },
    { name: "الشيخ عبد الباسط عبد الصمد", style: "ترتيل خاشع", folder: "Abdul_Basit_Murattal_64kbps" },
    { name: "الشيخ ماهر المعيقلي", style: "تلاوة الحرم المكي", folder: "MaherAlMuaiqly128kbps" },
    { name: "الشيخ عبد الرحمن السديس", style: "تلاوة الحرم المكي", folder: "Abdurrahmaan_As-Sudais_192kbps" },
    { name: "الشيخ سعود الشريم", style: "ترتيل الحرم المكي", folder: "Saood_ash-Shuraym_128kbps" },
    { name: "الشيخ سعد الغامدي", style: "تلاوة عذبة هادئة", folder: "Ghamadi_40kbps" }
  ];

  const JUZ_STARTS = [
    { juz: 1, surahId: 1, ayah: 1, surahName: "الفاتحة" },
    { juz: 2, surahId: 2, ayah: 142, surahName: "البقرة" },
    { juz: 3, surahId: 2, ayah: 253, surahName: "البقرة" },
    { juz: 4, surahId: 3, ayah: 93, surahName: "آل عمران" },
    { juz: 5, surahId: 4, ayah: 24, surahName: "النساء" },
    { juz: 6, surahId: 4, ayah: 148, surahName: "النساء" },
    { juz: 7, surahId: 5, ayah: 82, surahName: "المائدة" },
    { juz: 8, surahId: 6, ayah: 111, surahName: "الأنعام" },
    { juz: 9, surahId: 7, ayah: 88, surahName: "الأعراف" },
    { juz: 10, surahId: 8, ayah: 41, surahName: "الأنفال" },
    { juz: 11, surahId: 9, ayah: 93, surahName: "التوبة" },
    { juz: 12, surahId: 11, ayah: 6, surahName: "هود" },
    { juz: 13, surahId: 12, ayah: 53, surahName: "يوسف" },
    { juz: 14, surahId: 15, ayah: 1, surahName: "الحجر" },
    { juz: 15, surahId: 17, ayah: 1, surahName: "الإسراء" },
    { juz: 16, surahId: 18, ayah: 75, surahName: "الكهف" },
    { juz: 17, surahId: 21, ayah: 1, surahName: "الأنبياء" },
    { juz: 18, surahId: 23, ayah: 1, surahName: "المؤمنون" },
    { juz: 19, surahId: 25, ayah: 21, surahName: "الفرقان" },
    { juz: 20, surahId: 27, ayah: 56, surahName: "النمل" },
    { juz: 21, surahId: 29, ayah: 46, surahName: "العنكبوت" },
    { juz: 22, surahId: 33, ayah: 31, surahName: "الأحزاب" },
    { juz: 23, surahId: 36, ayah: 28, surahName: "يس" },
    { juz: 24, surahId: 39, ayah: 32, surahName: "الزمر" },
    { juz: 25, surahId: 41, ayah: 47, surahName: "فصلت" },
    { juz: 26, surahId: 46, ayah: 1, surahName: "الأحقاف" },
    { juz: 27, surahId: 51, ayah: 31, surahName: "الذاريات" },
    { juz: 28, surahId: 58, ayah: 1, surahName: "المجادلة" },
    { juz: 29, surahId: 67, ayah: 1, surahName: "الملك" },
    { juz: 30, surahId: 78, ayah: 1, surahName: "النبأ" }
  ];

  const adhkar = [
    { periods: ["morning"], title: "ذكر الصباح", text: "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ", source: "صحيح مسلم (٢٧٢٣)", repeatCount: 1, repeat: "مرة واحدة" },
    { periods: ["evening"], title: "ذكر المساء", text: "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا", source: "صحيح مسلم (٢٧٢٣)", repeatCount: 1, repeat: "مرة واحدة" },
    { periods: ["morning"], title: "دعاء الصباح", text: "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ", source: "سنن أبي داود (٥٠٦٨) وجامع الترمذي (٣٣٩١)", repeatCount: 1, repeat: "مرة واحدة" },
    { periods: ["evening"], title: "دعاء المساء", text: "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ", source: "سنن أبي داود (٥٠٦٨) وجامع الترمذي (٣٣٩١)", repeatCount: 1, repeat: "مرة واحدة" },
    { periods: ["morning", "evening"], title: "التحصين باسم الله", text: "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ", source: "سنن أبي داود (٥٠٨٨) وجامع الترمذي (٣٣٨٨)", repeatCount: 3, repeat: "ثلاث مرات" },
    { periods: ["morning", "evening"], title: "سيد الاستغفار", text: "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ", source: "صحيح البخاري (٦٣٠٦)", repeatCount: 1, repeat: "مرة واحدة" },
    { periods: ["morning", "evening", "sleep"], title: "المعوّذات الثلاث", text: "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ قُلْ أَعُوذُ بِرَبِّ النَّاسِ", source: "سنن أبي داود (٥٠٨٢) وصحيح البخاري (٥٠١٧)", repeatCount: 3, repeat: "ثلاث مرات" },
    { periods: ["morning", "evening"], title: "التسبيح المضاعف", text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ", source: "صحيح مسلم (٢٧٢٦)", repeatCount: 3, repeat: "ثلاث مرات" },
    { periods: ["prayer"], title: "الاستغفار والسلام بعد الصلاة", text: "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ", source: "صحيح مسلم (٥٩١)", repeatCount: 1, repeat: "دبر كل صلاة مفروضة" },
    { periods: ["prayer"], title: "التهليل دبر الصلاة", text: "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ وَلَا مُعْطِيَ لِمَا مَنَعْتَ وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ", source: "صحيح البخاري (٨٤٤) ومسلم (٥٩٣)", repeatCount: 1, repeat: "دبر كل صلاة مفروضة" },
    { periods: ["prayer"], title: "المعونة على الذكر والشكر", text: "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", source: "سنن أبي داود (١٥٢٢)", repeatCount: 1, repeat: "دبر كل صلاة" },
    { periods: ["prayer"], title: "التسبيح دبر كل صلاة", text: "سُبْحَانَ اللَّهِ (٣٣) وَالْحَمْدُ لِلَّهِ (٣٣) وَاللَّهُ أَكْبَرُ (٣٣) وَتَمَامُ الْمِائَةِ: لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", source: "صحيح مسلم (٥٩٧)", repeatCount: 33, repeat: "٣٣ مرة لكل منها" },
    { periods: ["sleep"], title: "دعاء النوم", text: "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا", source: "صحيح البخاري (٦٣٢٤)", repeatCount: 1, repeat: "مرة واحدة عند النوم" },
    { periods: ["sleep"], title: "آية الكرسي قبل النوم", text: "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ...", source: "صحيح البخاري (٢٣١١)", repeatCount: 1, repeat: "مرة واحدة؛ لا يزال عليك من الله حافظ" },
    { periods: ["sleep"], title: "تسبيح المنام", text: "سُبْحَانَ اللَّهِ (٣٣) وَالْحَمْدُ لِلَّهِ (٣٣) وَاللَّهُ أَكْبَرُ (٣٤)", source: "صحيح البخاري (٣١١٣) ومسلم (٢٧٢٧)", repeatCount: 34, repeat: "عند أخذ المضجع" },
    { periods: ["sleep"], title: "تفويض الأمر عند النوم", text: "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ", source: "صحيح البخاري (٢٤٧) ومسلم (٢٧١٠)", repeatCount: 1, repeat: "آخر ما يُقال قبل النوم" },
    { periods: ["dua"], title: "جامع خيري الدنيا والآخرة", text: "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", source: "سورة البقرة (٢٠١) · أكثر دعاء النبي ﷺ", repeatCount: 1, repeat: "دعاء مأثور" },
    { periods: ["dua"], title: "سؤال الهدى والتقى والغنى", text: "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى", source: "صحيح مسلم (٢٧٢١)", repeatCount: 1, repeat: "دعاء نبوي جامع" },
    { periods: ["dua"], title: "الثبات على الدين", text: "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ", source: "جامع الترمذي (٢١٤٠)؛ صحيح", repeatCount: 3, repeat: "يُكثر منه في السجود والأدعية" },
    { periods: ["dua"], title: "دعاء الكرب والتسبيح", text: "لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ", source: "سورة الأنبياء (٨٧) وجامع الترمذي (٣٥٠٥)", repeatCount: 3, repeat: "عند الكرب والحاجة" },
    { periods: ["dua"], title: "جوامع الخير كله", text: "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنَ الْخَيْرِ كُلِّهِ عَاجِلِهِ وَآجِلِهِ مَا عَلِمْتُ مِنْهُ وَمَا لَمْ أَعْلَمْ، وَأَعُوذُ بِكَ مِنَ الشَّرِّ كُلِّهِ عَاجِلِهِ وَآجِلِهِ مَا عَلِمْتُ مِنْهُ وَمَا لَمْ أَعْلَمْ", source: "سنن ابن ماجه (٣٨٤٦)؛ صحيح الألباني", repeatCount: 1, repeat: "من جوامع الدعاء" }
  ];

  function readStorage(key, fallback) {
    try { return localStorage.getItem(key) || fallback; } catch (_) { return fallback; }
  }
  function writeStorage(key, value) {
    try { localStorage.setItem(key, String(value)); } catch (_) {}
  }
  function readJsonStorage(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch (_) {
      return fallback;
    }
  }

  function updateHomeSummary() {
    const surahObj = surahs.find(s => s.id === currentSurah);
    const titleNode = q("#home-resume-title");
    const favSummaryNode = q("#home-fav-summary");
    if (titleNode) {
      titleNode.textContent = (surahObj ? "سورة " + surahObj.name : "السورة " + currentSurah) + " · الآية " + currentAyah;
    }
    if (favSummaryNode) {
      favSummaryNode.textContent = "المفضلة: " + favoriteSurahs.size + " سور · " + bookmarkedAyahs.length + " آيات";
    }
  }

  function setView(name, push) {
    currentView = views.indexOf(name) >= 0 ? name : "home";
    views.forEach(view => {
      const el = q("#" + view + "-view");
      if (el) el.hidden = view !== currentView;
    });
    if (push !== false) history.pushState({ view: currentView }, "", "#" + currentView);

    if (currentView === "home") updateHomeSummary();
    if (currentView === "juz") renderJuzGrid();
    if (currentView === "adhkar") renderDhikr();
    if (currentView === "quran") {
      loadQuran().then(() => {
        renderSurah(currentSurah, { keepPlayback: !q("#recitation-audio").paused, scrollToAyah: currentAyah });
        window.setTimeout(() => restoreViewFocus(currentView), 60);
      });
    }
    if (currentView === "recitations") {
      loadQuran().then(() => {
        renderRecitationsStudio();
        window.setTimeout(() => restoreViewFocus(currentView), 60);
      });
    }
    if (currentView === "favorites") {
      loadQuran().then(() => {
        renderFavoritesView();
        window.setTimeout(() => restoreViewFocus(currentView), 60);
      });
    }

    window.setTimeout(() => restoreViewFocus(currentView), 50);
  }

  function loadQuran() {
    if (surahs.length) return Promise.resolve();
    if (quranLoadPromise) return quranLoadPromise;

    const progressEl = q("#quran-progress");
    if (progressEl) progressEl.textContent = "جارٍ تحميل المصحف العثماني...";

    quranLoadPromise = Promise.all([
      fetch("./data/quran-metadata.xml"),
      fetch("./data/quran-uthmani.txt")
    ]).then(async ([metaRes, textRes]) => {
      if (!metaRes.ok || !textRes.ok) throw new Error("تعذر تنزيل ملفات المصحف");
      const [xmlText, quranText] = await Promise.all([metaRes.text(), textRes.text()]);
      const xml = new DOMParser().parseFromString(xmlText, "application/xml");
      if (xml.querySelector("parsererror")) throw new Error("ملف بيانات السور غير صالح");

      surahs = Array.prototype.slice.call(xml.querySelectorAll("sura")).map(node => ({
        id: Number(node.getAttribute("index")),
        name: node.getAttribute("name"),
        ayas: Number(node.getAttribute("ayas")),
        type: node.getAttribute("type") === "Meccan" ? "مكية" : "مدنية"
      }));
      if (surahs.length !== 114) throw new Error("عدد السور لا يطابق المصحف الكامل");

      quranText.split(/\r?\n/).forEach(line => {
        if (!line) return;
        const first = line.indexOf("|");
        const second = line.indexOf("|", first + 1);
        if (first < 1 || second < 0) return;
        const surahId = Number(line.slice(0, first));
        const ayahId = Number(line.slice(first + 1, second));
        const text = line.slice(second + 1);
        if (!surahId || !ayahId || !text) return;
        if (!ayahsBySurah.has(surahId)) ayahsBySurah.set(surahId, []);
        ayahsBySurah.get(surahId).push({ number: ayahId, text });
      });

      buildSurahList(q("#surah-list"), q("#surah-search") ? q("#surah-search").value : "", id => {
        renderSurah(id, { keepPlayback: false, scrollToAyah: 1 });
      });
      updateHomeSummary();
      const status = q("#storage-status");
      if (status) status.textContent = "المصحف جاهز (١١٤ سورة)";
    }).catch(error => {
      if (progressEl) progressEl.textContent = error.message || "تعذر تحميل المصحف";
      const area = q("#ayah-list");
      if (area) area.textContent = "تحقق من اتصال الإنترنت ثم أعد فتح المصحف.";
      quranLoadPromise = null;
    });

    return quranLoadPromise;
  }

  function buildSurahList(container, query, onSelect) {
    if (!container) return;
    container.replaceChildren();
    const trimmed = (query || "").trim();
    const list = surahs.filter(s => !trimmed || s.name.includes(trimmed) || String(s.id) === trimmed);
    list.forEach(surah => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "surah-button" + (surah.id === currentSurah ? " active" : "");
      btn.dataset.surah = String(surah.id);
      const favPrefix = favoriteSurahs.has(surah.id) ? "★ " : "";
      btn.textContent = favPrefix + surah.id + ". " + surah.name;
      btn.addEventListener("click", () => onSelect(surah.id));
      container.append(btn);
    });
  }

  function highlightActiveAyah(scrollCenter) {
    qa(".ayah-block.is-playing").forEach(el => el.classList.remove("is-playing"));
    const target = q('.ayah-block[data-ayah="' + currentAyah + '"]');
    if (target) {
      target.classList.add("is-playing");
      if (scrollCenter) {
        target.scrollIntoView({ behavior: "smooth", block: "center" });
      }
    }
    const indicator = q("#active-ayah-indicator");
    if (indicator) {
      indicator.textContent = "الآية النشطة: " + currentAyah + " · اضغط على أي آية للتلاوة";
    }
    syncBookmarkButtonLabel();
    updateRecitationsNowCard();
  }

  function syncFavoriteButtonLabel() {
    const btn = q("#surah-favorite-toggle");
    if (!btn) return;
    const isFav = favoriteSurahs.has(currentSurah);
    btn.textContent = isFav ? "★ في المفضلة" : "☆ تفضيل السورة";
    btn.setAttribute("aria-pressed", String(isFav));
  }

  function syncBookmarkButtonLabel() {
    const btn = q("#ayah-bookmark-toggle");
    if (!btn) return;
    const key = currentSurah + ":" + currentAyah;
    const saved = bookmarkedAyahs.indexOf(key) >= 0;
    btn.textContent = saved ? "🔖 محفوظة (" + currentAyah + ")" : "🔖 حفظ آية " + currentAyah;
  }

  function syncPlayButtons(isPlaying, labelOverride) {
    const playText = labelOverride || (isPlaying ? "إيقاف مؤقت" : "تشغيل التلاوة");
    const mainBtn = q("#recitation-play");
    const studioBtn = q("#rec-view-play");
    if (mainBtn) mainBtn.textContent = playText;
    if (studioBtn) studioBtn.textContent = playText;
  }

  function stopRecitation(message) {
    const audio = q("#recitation-audio");
    if (audio) {
      audio.pause();
      audio.removeAttribute("src");
      audio.load();
    }
    if (q("#recitation-status")) q("#recitation-status").textContent = message || "تم إيقاف التلاوة.";
    syncPlayButtons(false, "تشغيل التلاوة");
  }

  function playCurrentAyah() {
    const surah = surahs.find(item => item.id === currentSurah);
    if (!surah) return;
    const ayah = Math.min(surah.ayas, Math.max(1, currentAyah));
    currentAyah = ayah;
    writeStorage("noor-tv-last-surah", currentSurah);
    writeStorage("noor-tv-last-ayah", currentAyah);
    highlightActiveAyah(true);

    const reciter = reciters[currentReciterIndex] || reciters[0];
    const audio = q("#recitation-audio");
    const surahNumber = String(currentSurah).padStart(3, "0");
    const ayahNumber = String(currentAyah).padStart(3, "0");
    audio.playbackRate = speedOptions[currentSpeedIndex] || 1.0;
    audio.src = "https://everyayah.com/data/" + reciter.folder + "/" + surahNumber + ayahNumber + ".mp3";

    if (q("#recitation-status")) {
      q("#recitation-status").textContent = "يتلو الآن " + reciter.name + " · سورة " + surah.name + " · الآية " + ayah;
    }
    syncPlayButtons(true);
    const attempt = audio.play();
    if (attempt && typeof attempt.catch === "function") {
      attempt.catch(() => {
        if (q("#recitation-status")) {
          q("#recitation-status").textContent = "تعذر بدء الصوت. تحقق من اتصال التلفاز بالإنترنت ثم أعد المحاولة.";
        }
        syncPlayButtons(false, "إعادة التشغيل");
      });
    }
  }

  function moveAyah(delta) {
    const surah = surahs.find(item => item.id === currentSurah);
    if (!surah) return;
    const candidate = currentAyah + delta;
    if (candidate > surah.ayas && currentSurah < 114) {
      renderSurah(currentSurah + 1, { keepPlayback: true, scrollToAyah: 1 });
      playCurrentAyah();
      return;
    }
    if (candidate < 1 && currentSurah > 1) {
      const prevSurah = surahs.find(item => item.id === currentSurah - 1);
      const lastAyah = prevSurah ? prevSurah.ayas : 1;
      renderSurah(currentSurah - 1, { keepPlayback: true, scrollToAyah: lastAyah });
      playCurrentAyah();
      return;
    }
    currentAyah = Math.min(surah.ayas, Math.max(1, candidate));
    playCurrentAyah();
  }

  function renderSurah(id, options) {
    const opts = options || {};
    const surah = surahs.find(item => item.id === id);
    const ayahs = ayahsBySurah.get(id);
    if (!surah || !ayahs) return;

    if (!opts.keepPlayback) {
      stopRecitation("اختر تشغيل التلاوة للاستماع المتصل.");
    }
    const sameSurah = currentSurah === id;
    currentSurah = id;
    currentAyah = Math.min(surah.ayas, Math.max(1, opts.scrollToAyah || (sameSurah ? currentAyah : 1)));
    writeStorage("noor-tv-last-surah", currentSurah);
    writeStorage("noor-tv-last-ayah", currentAyah);

    q("#surah-name").textContent = "سورة " + surah.name;
    q("#surah-meta").textContent = surah.type + " · " + surah.ayas + " آيات · عرض مصحف متصل";
    q("#quran-progress").textContent = "السورة " + id + " من ١١٤";
    q("#bismillah").hidden = id === 1 || id === 9;

    const area = q("#ayah-list");
    area.replaceChildren();
    ayahs.forEach(ayah => {
      const span = document.createElement("span");
      span.className = "ayah-block";
      span.dataset.ayah = String(ayah.number);
      span.tabIndex = 0;
      span.setAttribute("role", "button");
      span.setAttribute("aria-label", "تلاوة الآية " + ayah.number + " من سورة " + surah.name);
      span.append(document.createTextNode(ayah.text + " "));
      const marker = document.createElement("span");
      marker.className = "ayah-marker";
      marker.textContent = String(ayah.number);
      span.append(marker, document.createTextNode(" "));

      const triggerPlayFromAyah = () => {
        currentAyah = ayah.number;
        playCurrentAyah();
      };
      span.addEventListener("click", triggerPlayFromAyah);
      span.addEventListener("keydown", e => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          triggerPlayFromAyah();
        }
      });
      area.append(span);
    });

    qa(".surah-button").forEach(btn => {
      const active = Number(btn.dataset.surah) === id;
      btn.classList.toggle("active", active);
      btn.setAttribute("aria-pressed", String(active));
    });
    area.style.fontSize = currentFontSize + "px";
    const activeButton = q('.surah-button[data-surah="' + id + '"]');
    if (activeButton) activeButton.scrollIntoView({ block: "nearest" });

    syncFavoriteButtonLabel();
    highlightActiveAyah(currentAyah > 1);
    updateHomeSummary();
  }

  function renderJuzGrid() {
    const grid = q("#juz-grid");
    if (!grid) return;
    grid.replaceChildren();
    JUZ_STARTS.forEach(entry => {
      const card = document.createElement("button");
      card.type = "button";
      card.className = "juz-card";
      const titleEl = document.createElement("strong");
      titleEl.textContent = "الجزء " + entry.juz;
      const metaEl = document.createElement("small");
      metaEl.textContent = "يبدأ من سورة " + entry.surahName + " · الآية " + entry.ayah;
      card.append(titleEl, metaEl);
      card.addEventListener("click", () => {
        currentSurah = entry.surahId;
        currentAyah = entry.ayah;
        writeStorage("noor-tv-last-surah", currentSurah);
        writeStorage("noor-tv-last-ayah", currentAyah);
        setView("quran");
      });
      grid.append(card);
    });
  }

  function updateRecitationsNowCard() {
    const surah = surahs.find(s => s.id === currentSurah);
    const reciter = reciters[currentReciterIndex] || reciters[0];
    const ayahs = ayahsBySurah.get(currentSurah);
    const ayahObj = ayahs ? ayahs.find(a => a.number === currentAyah) : null;

    if (q("#rec-now-title")) q("#rec-now-title").textContent = surah ? "سورة " + surah.name : "سورة " + currentSurah;
    if (q("#rec-now-sub")) q("#rec-now-sub").textContent = "الآية " + currentAyah + " · " + reciter.name;
    if (q("#rec-now-text")) {
      q("#rec-now-text").textContent = ayahObj ? ("﴿ " + ayahObj.text + " ﴾ (" + ayahObj.number + ")") : "جاهز لبدء التلاوة المتصلة.";
    }
    if (q("#reciter-name")) q("#reciter-name").textContent = reciter.name;
  }

  function renderRecitationsStudio() {
    const recGrid = q("#rec-reciter-grid");
    if (recGrid) {
      recGrid.replaceChildren();
      reciters.forEach((reciter, idx) => {
        const card = document.createElement("button");
        card.type = "button";
        card.className = "rec-reciter-card" + (idx === currentReciterIndex ? " active" : "");
        const copyWrap = document.createElement("div");
        const nameEl = document.createElement("strong");
        nameEl.textContent = reciter.name;
        const styleEl = document.createElement("small");
        styleEl.textContent = reciter.style;
        copyWrap.append(nameEl, styleEl);
        const stateEl = document.createElement("span");
        stateEl.textContent = idx === currentReciterIndex ? "المختار" : "اختيار";
        card.append(copyWrap, stateEl);
        card.addEventListener("click", () => {
          currentReciterIndex = idx;
          writeStorage("noor-tv-reciter", currentReciterIndex);
          renderRecitationsStudio();
          if (!q("#recitation-audio").paused) playCurrentAyah();
        });
        recGrid.append(card);
      });
    }

    buildSurahList(q("#rec-surah-list"), q("#rec-surah-search") ? q("#rec-surah-search").value : "", id => {
      renderSurah(id, { keepPlayback: true, scrollToAyah: 1 });
      playCurrentAyah();
      renderRecitationsStudio();
    });
    updateRecitationsNowCard();
  }

  function renderFavoritesView() {
    const lastSurah = surahs.find(s => s.id === currentSurah);
    if (q("#fav-last-read-title")) {
      q("#fav-last-read-title").textContent = lastSurah ? "سورة " + lastSurah.name : "السورة " + currentSurah;
    }
    if (q("#fav-last-read-text")) {
      q("#fav-last-read-text").textContent = "توقفت عند الآية " + currentAyah + " · القارئ: " + (reciters[currentReciterIndex] || reciters[0]).name;
    }

    const favSurahGrid = q("#fav-surah-grid");
    if (favSurahGrid) {
      favSurahGrid.replaceChildren();
      const favIds = Array.from(favoriteSurahs).sort((a, b) => a - b);
      if (!favIds.length) {
        const empty = document.createElement("p");
        empty.textContent = "لم تضف سوراً للمفضلة بعد. اضغط «تفضيل السورة» داخل المصحف لإضافتها.";
        favSurahGrid.append(empty);
      } else {
        favIds.forEach(id => {
          const surah = surahs.find(s => s.id === id);
          if (!surah) return;
          const row = document.createElement("div");
          row.className = "fav-item-card";
          const info = document.createElement("div");
          const titleEl = document.createElement("strong");
          titleEl.textContent = "سورة " + surah.name;
          const metaEl = document.createElement("small");
          metaEl.textContent = surah.type + " · " + surah.ayas + " آيات";
          info.append(titleEl, metaEl);
          const actions = document.createElement("div");
          actions.style.display = "flex";
          actions.style.gap = "8px";
          const openBtn = document.createElement("button");
          openBtn.type = "button";
          openBtn.className = "soft-button";
          openBtn.textContent = "قراءة";
          openBtn.addEventListener("click", () => {
            currentSurah = surah.id;
            currentAyah = 1;
            setView("quran");
          });
          const removeBtn = document.createElement("button");
          removeBtn.type = "button";
          removeBtn.className = "soft-button";
          removeBtn.textContent = "إزالة";
          removeBtn.addEventListener("click", () => {
            favoriteSurahs.delete(surah.id);
            writeStorage("noor-tv-fav-surahs", JSON.stringify(Array.from(favoriteSurahs)));
            renderFavoritesView();
          });
          actions.append(openBtn, removeBtn);
          row.append(info, actions);
          favSurahGrid.append(row);
        });
      }
    }

    const favAyahList = q("#fav-ayah-list");
    if (favAyahList) {
      favAyahList.replaceChildren();
      if (!bookmarkedAyahs.length) {
        const empty = document.createElement("p");
        empty.textContent = "لا توجد آيات محفوظة بعد. استخدم زر «حفظ الآية» داخل المصحف.";
        favAyahList.append(empty);
      } else {
        bookmarkedAyahs.forEach(key => {
          const [sIdStr, aNumStr] = String(key).split(":");
          const sId = Number(sIdStr);
          const aNum = Number(aNumStr);
          const surah = surahs.find(s => s.id === sId);
          const ayahs = ayahsBySurah.get(sId);
          const ayahObj = ayahs ? ayahs.find(a => a.number === aNum) : null;
          if (!surah || !ayahObj) return;
          const row = document.createElement("div");
          row.className = "fav-item-card";
          const info = document.createElement("div");
          const titleEl = document.createElement("strong");
          titleEl.textContent = surah.name + " · الآية " + aNum;
          const snippetEl = document.createElement("small");
          snippetEl.textContent = ayahObj.text.slice(0, 80) + (ayahObj.text.length > 80 ? "..." : "");
          info.append(titleEl, snippetEl);
          const actions = document.createElement("div");
          actions.style.display = "flex";
          actions.style.gap = "8px";
          const openBtn = document.createElement("button");
          openBtn.type = "button";
          openBtn.className = "soft-button";
          openBtn.textContent = "عرض وتلاوة";
          openBtn.addEventListener("click", () => {
            currentSurah = sId;
            currentAyah = aNum;
            setView("quran");
            window.setTimeout(() => playCurrentAyah(), 120);
          });
          const removeBtn = document.createElement("button");
          removeBtn.type = "button";
          removeBtn.className = "soft-button";
          removeBtn.textContent = "حذف";
          removeBtn.addEventListener("click", () => {
            bookmarkedAyahs = bookmarkedAyahs.filter(k => k !== key);
            writeStorage("noor-tv-bookmarked-ayahs", JSON.stringify(bookmarkedAyahs));
            renderFavoritesView();
          });
          actions.append(openBtn, removeBtn);
          row.append(info, actions);
          favAyahList.append(row);
        });
      }
    }
  }

  function renderDhikr() {
    const list = adhkar.filter(item => item.periods.indexOf(period) >= 0);
    if (!list.length) return;
    currentDhikr = Math.min(currentDhikr, list.length - 1);
    const item = list[currentDhikr];
    q("#dhikr-count").textContent = "الذكر " + (currentDhikr + 1) + " من " + list.length;
    q("#dhikr-title").textContent = item.title;
    q("#dhikr-text").textContent = item.text;
    q("#dhikr-source").textContent = "المصدر: " + item.source;
    q("#dhikr-repeat").textContent = "التكرار: " + item.repeat;
    const tapBtn = q("#dhikr-tap-btn");
    if (tapBtn) {
      const target = item.repeatCount || 1;
      tapBtn.textContent = dhikrTaps >= target ? "تم بحمد الله ✓" : ("عدّاد الذكر (" + dhikrTaps + " / " + target + ")");
    }
    qa("[data-period]").forEach(btn => btn.classList.toggle("active", btn.dataset.period === period));
  }

  function moveDhikr(delta) {
    const list = adhkar.filter(item => item.periods.indexOf(period) >= 0);
    currentDhikr = (currentDhikr + delta + list.length) % list.length;
    dhikrTaps = 0;
    renderDhikr();
  }

  // Event Wiring
  qa("[data-open]").forEach(button => {
    button.addEventListener("click", () => {
      if (button.dataset.open === "adhkar" && button.dataset.adhkarPeriod) {
        period = button.dataset.adhkarPeriod;
        currentDhikr = 0;
        dhikrTaps = 0;
      }
      setView(button.dataset.open);
    });
  });

  qa("[data-home]").forEach(button => button.addEventListener("click", () => setView("home")));

  qa("[data-period]").forEach(button => {
    button.addEventListener("click", () => {
      period = button.dataset.period;
      currentDhikr = 0;
      dhikrTaps = 0;
      renderDhikr();
    });
  });

  if (q("#home-resume-btn")) {
    q("#home-resume-btn").addEventListener("click", () => setView("quran"));
  }
  if (q("#fav-resume-read-btn")) {
    q("#fav-resume-read-btn").addEventListener("click", () => setView("quran"));
  }
  if (q("#fav-resume-play-btn")) {
    q("#fav-resume-play-btn").addEventListener("click", () => {
      setView("quran");
      loadQuran().then(() => playCurrentAyah());
    });
  }
  if (q("#rec-view-open-mushaf")) {
    q("#rec-view-open-mushaf").addEventListener("click", () => setView("quran"));
  }

  if (q("#surah-search")) {
    q("#surah-search").addEventListener("input", e => {
      buildSurahList(q("#surah-list"), e.target.value, id => renderSurah(id, { keepPlayback: false, scrollToAyah: 1 }));
    });
  }
  if (q("#rec-surah-search")) {
    q("#rec-surah-search").addEventListener("input", e => {
      buildSurahList(q("#rec-surah-list"), e.target.value, id => {
        renderSurah(id, { keepPlayback: true, scrollToAyah: 1 });
        playCurrentAyah();
        renderRecitationsStudio();
      });
    });
  }

  if (q("#surah-favorite-toggle")) {
    q("#surah-favorite-toggle").addEventListener("click", () => {
      if (favoriteSurahs.has(currentSurah)) favoriteSurahs.delete(currentSurah);
      else favoriteSurahs.add(currentSurah);
      writeStorage("noor-tv-fav-surahs", JSON.stringify(Array.from(favoriteSurahs)));
      syncFavoriteButtonLabel();
      buildSurahList(q("#surah-list"), q("#surah-search") ? q("#surah-search").value : "", id => {
        renderSurah(id, { keepPlayback: false, scrollToAyah: 1 });
      });
      updateHomeSummary();
    });
  }

  if (q("#ayah-bookmark-toggle")) {
    q("#ayah-bookmark-toggle").addEventListener("click", () => {
      const key = currentSurah + ":" + currentAyah;
      const idx = bookmarkedAyahs.indexOf(key);
      if (idx >= 0) bookmarkedAyahs.splice(idx, 1);
      else bookmarkedAyahs.push(key);
      writeStorage("noor-tv-bookmarked-ayahs", JSON.stringify(bookmarkedAyahs));
      syncBookmarkButtonLabel();
      updateHomeSummary();
    });
  }

  if (q("#autoplay-toggle")) {
    const syncAuto = () => {
      q("#autoplay-toggle").classList.toggle("active", continuousAutoAdvance);
      q("#autoplay-toggle").setAttribute("aria-pressed", String(continuousAutoAdvance));
      q("#autoplay-toggle").textContent = continuousAutoAdvance ? "استمرار تلقائي ✓" : "استمرار متوقف";
    };
    syncAuto();
    q("#autoplay-toggle").addEventListener("click", () => {
      continuousAutoAdvance = !continuousAutoAdvance;
      writeStorage("noor-tv-autoplay", continuousAutoAdvance ? "1" : "0");
      syncAuto();
    });
  }

  if (q("#speed-cycle")) {
    const syncSpeed = () => {
      const sp = speedOptions[currentSpeedIndex] || 1.0;
      q("#speed-cycle").textContent = "السرعة " + sp + "×";
      const audio = q("#recitation-audio");
      if (audio) audio.playbackRate = sp;
    };
    syncSpeed();
    q("#speed-cycle").addEventListener("click", () => {
      currentSpeedIndex = (currentSpeedIndex + 1) % speedOptions.length;
      writeStorage("noor-tv-speed-idx", currentSpeedIndex);
      syncSpeed();
    });
  }

  function moveSurah(delta) {
    if (!surahs.length) return;
    renderSurah(Math.min(114, Math.max(1, currentSurah + delta)), { keepPlayback: false, scrollToAyah: 1 });
  }
  q("#surah-previous").addEventListener("click", () => moveSurah(-1));
  q("#surah-next").addEventListener("click", () => moveSurah(1));

  q("#reciter-name").textContent = reciters[currentReciterIndex].name;
  q("#reciter-cycle").addEventListener("click", () => {
    currentReciterIndex = (currentReciterIndex + 1) % reciters.length;
    writeStorage("noor-tv-reciter", currentReciterIndex);
    q("#reciter-name").textContent = reciters[currentReciterIndex].name;
    q("#recitation-status").textContent = "تم اختيار " + reciters[currentReciterIndex].name;
    if (!q("#recitation-audio").paused) playCurrentAyah();
  });

  function togglePlayPause() {
    const audio = q("#recitation-audio");
    if (audio.src && !audio.paused) {
      audio.pause();
      syncPlayButtons(false, "متابعة التلاوة");
      if (q("#recitation-status")) q("#recitation-status").textContent = "التلاوة متوقفة مؤقتاً عند الآية " + currentAyah;
    } else if (audio.src && audio.paused) {
      const attempt = audio.play();
      if (attempt && typeof attempt.catch === "function") attempt.catch(() => playCurrentAyah());
      syncPlayButtons(true);
      if (q("#recitation-status")) q("#recitation-status").textContent = "متابعة التلاوة · الآية " + currentAyah;
    } else {
      playCurrentAyah();
    }
  }

  const bindClick = (selector, handler) => {
    const node = q(selector);
    if (node) node.addEventListener("click", handler);
  };

  bindClick("#recitation-play", togglePlayPause);
  bindClick("#rec-view-play", togglePlayPause);
  bindClick("#recitation-stop", () => stopRecitation());
  bindClick("#ayah-previous", () => moveAyah(-1));
  bindClick("#ayah-next", () => moveAyah(1));
  bindClick("#rec-prev-ayah", () => moveAyah(-1));
  bindClick("#rec-next-ayah", () => moveAyah(1));
  bindClick("#rec-prev-surah", () => {
    renderSurah(Math.max(1, currentSurah - 1), { keepPlayback: true, scrollToAyah: 1 });
    playCurrentAyah();
  });
  bindClick("#rec-next-surah", () => {
    renderSurah(Math.min(114, currentSurah + 1), { keepPlayback: true, scrollToAyah: 1 });
    playCurrentAyah();
  });

  // Seamless cross-ayah AND cross-surah continuous playback
  const audioEl = q("#recitation-audio");
  if (audioEl) {
    audioEl.addEventListener("ended", () => {
      const surah = surahs.find(item => item.id === currentSurah);
      if (!surah) return;
      if (currentAyah < surah.ayas) {
        currentAyah += 1;
        playCurrentAyah();
      } else if (continuousAutoAdvance && currentSurah < 114) {
        renderSurah(currentSurah + 1, { keepPlayback: true, scrollToAyah: 1 });
        playCurrentAyah();
      } else {
        if (q("#recitation-status")) q("#recitation-status").textContent = "اكتملت تلاوة السورة بحمد الله.";
        syncPlayButtons(false, "إعادة التشغيل");
      }
    });

    audioEl.addEventListener("error", function () {
      if (!this.getAttribute("src")) return;
      if (q("#recitation-status")) {
        q("#recitation-status").textContent = "تعذر تحميل ملف التلاوة من EveryAyah. تحقق من الاتصال أو جرّب قارئاً آخر.";
      }
      syncPlayButtons(false, "إعادة التشغيل");
    });
  }

  bindClick("#dhikr-previous", () => moveDhikr(-1));
  bindClick("#dhikr-next", () => moveDhikr(1));
  bindClick("#dhikr-tap-btn", () => {
    const list = adhkar.filter(item => item.periods.indexOf(period) >= 0);
    const item = list[currentDhikr];
    if (!item) return;
    const target = item.repeatCount || 1;
    if (dhikrTaps < target) {
      dhikrTaps += 1;
      renderDhikr();
    } else {
      moveDhikr(1);
    }
  });

  bindClick("#font-smaller", () => {
    currentFontSize = Math.max(19, currentFontSize - 2);
    writeStorage("noor-tv-font-size", currentFontSize);
    if (q("#ayah-list")) q("#ayah-list").style.fontSize = currentFontSize + "px";
  });
  bindClick("#font-larger", () => {
    currentFontSize = Math.min(46, currentFontSize + 2);
    writeStorage("noor-tv-font-size", currentFontSize);
    if (q("#ayah-list")) q("#ayah-list").style.fontSize = currentFontSize + "px";
  });
  bindClick("#return-site", () => { location.href = "../"; });

  // Custom TV Remote Focus-Navigation System
  const FOCUSABLE_SELECTOR = 'button:not([disabled]), a[href], input:not([disabled]), [tabindex="0"], [data-tv-focusable]';
  const lastFocusByView = new Map();
  let activeFocusedEl = null;

  function isElementFocusable(node) {
    if (!node || typeof node.getBoundingClientRect !== "function") return false;
    if (node.disabled || node.hasAttribute("disabled") || node.getAttribute("aria-hidden") === "true") return false;
    if (node.closest("[hidden]")) return false;
    const style = window.getComputedStyle ? window.getComputedStyle(node) : null;
    if (style && (style.display === "none" || style.visibility === "hidden")) return false;
    const rect = node.getBoundingClientRect();
    return rect.width > 0 && rect.height > 0;
  }

  function getFocusableElements() {
    const viewRoot = q("#" + currentView + "-view");
    const scopedNodes = [];
    const header = q(".tv-header");
    const footer = q(".tv-footer");
    if (header) scopedNodes.push.apply(scopedNodes, qa(FOCUSABLE_SELECTOR, header));
    if (viewRoot && !viewRoot.hidden) scopedNodes.push.apply(scopedNodes, qa(FOCUSABLE_SELECTOR, viewRoot));
    if (footer) scopedNodes.push.apply(scopedNodes, qa(FOCUSABLE_SELECTOR, footer));
    const seen = new Set();
    return scopedNodes.filter(node => {
      if (seen.has(node) || !isElementFocusable(node)) return false;
      seen.add(node);
      return true;
    });
  }

  function describeFocusedElement(node) {
    if (!node) return "التحكم بالريموت جاهز";
    const aria = node.getAttribute("aria-label");
    if (aria && aria.trim()) return aria.trim();
    const strong = node.querySelector && node.querySelector("strong");
    const raw = (strong ? strong.textContent : node.textContent) || node.getAttribute("placeholder") || "";
    const clean = raw.replace(/\s+/g, " ").trim();
    return clean ? ("المحدد: " + clean.slice(0, 26)) : "التحكم بالريموت جاهز";
  }

  function setTvFocus(target, options) {
    if (!target || !isElementFocusable(target)) return false;
    const opts = options || {};
    qa(".tv-focused").forEach(el => {
      if (el !== target) el.classList.remove("tv-focused");
    });
    target.classList.add("tv-focused");
    activeFocusedEl = target;
    if (target.closest("#" + currentView + "-view")) {
      lastFocusByView.set(currentView, target);
    }

    if (document.activeElement !== target) {
      try {
        target.focus({ preventScroll: true });
      } catch (_) {
        target.focus();
      }
    }

    if (!opts.skipScroll && typeof target.scrollIntoView === "function") {
      const reduced = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
      target.scrollIntoView({
        behavior: reduced ? "auto" : "smooth",
        block: "nearest",
        inline: "nearest"
      });
    }

    const badge = q("#remote-focus-badge");
    if (badge) badge.textContent = describeFocusedElement(target);
    return true;
  }

  function restoreViewFocus(viewName) {
    const viewRoot = q("#" + viewName + "-view");
    if (!viewRoot || viewRoot.hidden) return false;
    const remembered = lastFocusByView.get(viewName);
    if (remembered && isElementFocusable(remembered)) {
      return setTvFocus(remembered, { skipScroll: true });
    }
    const defaultMarker = q('[data-tv-default-focus="' + viewName + '"]', viewRoot);
    if (defaultMarker) {
      if (isElementFocusable(defaultMarker)) return setTvFocus(defaultMarker, { skipScroll: true });
      const nested = qa(FOCUSABLE_SELECTOR, defaultMarker).find(isElementFocusable);
      if (nested) return setTvFocus(nested, { skipScroll: true });
    }
    const first = qa(FOCUSABLE_SELECTOR, viewRoot).find(isElementFocusable) || getFocusableElements()[0];
    return first ? setTvFocus(first, { skipScroll: true }) : false;
  }

  function scoreCandidate(curRect, candRect, direction, requireOverlap) {
    const curCx = curRect.left + curRect.width / 2;
    const curCy = curRect.top + curRect.height / 2;
    const candCx = candRect.left + candRect.width / 2;
    const candCy = candRect.top + candRect.height / 2;
    const dx = candCx - curCx;
    const dy = candCy - curCy;

    const primary = direction === "left" ? -dx
      : direction === "right" ? dx
      : direction === "up" ? -dy
      : dy;
    if (primary <= 4) return Infinity;

    const isHorizontal = direction === "left" || direction === "right";
    const overlap = isHorizontal
      ? Math.min(curRect.bottom, candRect.bottom) - Math.max(curRect.top, candRect.top)
      : Math.min(curRect.right, candRect.right) - Math.max(curRect.left, candRect.left);

    if (requireOverlap && overlap <= -14) return Infinity;

    const secondary = isHorizontal ? Math.abs(dy) : Math.abs(dx);
    const alignmentPenalty = overlap > 0 ? 0.55 : 2.1;
    return primary + secondary * alignmentPenalty + (secondary * secondary) / Math.max(primary, 12);
  }

  function focusInDirection(direction) {
    let current = isElementFocusable(activeFocusedEl) ? activeFocusedEl
      : isElementFocusable(document.activeElement) ? document.activeElement
      : null;

    if (!current || current === document.body) {
      return restoreViewFocus(currentView);
    }

    const curRect = current.getBoundingClientRect();
    const candidates = getFocusableElements().filter(node => node !== current);
    if (!candidates.length) return false;

    const findBest = requireOverlap => {
      let best = null;
      let bestScore = Infinity;
      candidates.forEach(node => {
        const s = scoreCandidate(curRect, node.getBoundingClientRect(), direction, requireOverlap);
        if (s < bestScore) {
          bestScore = s;
          best = node;
        }
      });
      return best;
    };

    const nextTarget = findBest(true) || findBest(false);
    return nextTarget ? setTvFocus(nextTarget) : false;
  }

  function normalizeRemoteDirection(event) {
    const key = event.key || "";
    const code = event.keyCode || event.which || 0;
    if (key === "ArrowLeft" || key === "DPAD_LEFT" || code === 37) return "left";
    if (key === "ArrowUp" || key === "DPAD_UP" || code === 38) return "up";
    if (key === "ArrowRight" || key === "DPAD_RIGHT" || code === 39) return "right";
    if (key === "ArrowDown" || key === "DPAD_DOWN" || code === 40) return "down";
    return null;
  }

  function isConfirmRemoteKey(event) {
    const key = event.key || "";
    const code = event.keyCode || event.which || 0;
    return key === "Enter" || key === "Select" || key === "Accept" || key === " " || code === 13 || code === 23;
  }

  function isBackRemoteKey(event) {
    const key = event.key || "";
    const code = event.keyCode || event.which || 0;
    return key === "Escape" || key === "Backspace" || key === "BrowserBack" || key === "GoBack" || key === "XF86Back" || code === 461 || code === 10009;
  }

  document.addEventListener("focusin", event => {
    if (isElementFocusable(event.target) && event.target !== activeFocusedEl) {
      setTvFocus(event.target, { skipScroll: true });
    }
  });

  document.addEventListener("keydown", event => {
    if (event.defaultPrevented) return;
    const active = document.activeElement;
    const isInput = active && active.tagName === "INPUT";
    const direction = normalizeRemoteDirection(event);

    if (direction) {
      if (isInput && (direction === "left" || direction === "right")) {
        return;
      }
      if (focusInDirection(direction)) {
        event.preventDefault();
      }
      return;
    }

    if (isConfirmRemoteKey(event)) {
      if (isInput) {
        if (event.key === "Enter" || event.keyCode === 23) {
          event.preventDefault();
          const listBtn = q("#" + currentView + "-view .surah-button");
          if (listBtn && isElementFocusable(listBtn)) setTvFocus(listBtn);
        }
        return;
      }
      const target = isElementFocusable(activeFocusedEl) ? activeFocusedEl
        : isElementFocusable(active) ? active : null;
      if (target) {
        const tag = target.tagName;
        if (event.keyCode === 23 || (tag !== "BUTTON" && tag !== "A")) {
          event.preventDefault();
          target.click();
        }
      }
      return;
    }

    if (event.key === "MediaPlayPause" || event.key === "MediaPlay" || event.key === "MediaPause") {
      if (currentView === "quran" || currentView === "recitations") {
        event.preventDefault();
        togglePlayPause();
      }
      return;
    }
    if (event.key === "MediaTrackNext" || event.key === "PageDown") {
      if (currentView === "quran" || currentView === "recitations") {
        event.preventDefault();
        moveAyah(1);
      } else if (currentView === "adhkar") {
        event.preventDefault();
        moveDhikr(1);
      }
      return;
    }
    if (event.key === "MediaTrackPrevious" || event.key === "PageUp") {
      if (currentView === "quran" || currentView === "recitations") {
        event.preventDefault();
        moveAyah(-1);
      } else if (currentView === "adhkar") {
        event.preventDefault();
        moveDhikr(-1);
      }
      return;
    }

    if (isBackRemoteKey(event)) {
      if (isInput && event.key === "Backspace") return;
      event.preventDefault();
      if (isInput) {
        active.blur();
        restoreViewFocus(currentView);
      } else if (currentView !== "home") {
        setView("home");
      }
    }
  });

  window.addEventListener("popstate", () => {
    const requested = location.hash.replace("#", "");
    setView(views.indexOf(requested) >= 0 ? requested : "home", false);
  });

  loadQuran();
  const initialHash = location.hash.replace("#", "");
  if (views.indexOf(initialHash) >= 0 && initialHash !== "home") {
    setView(initialHash, false);
  } else {
    updateHomeSummary();
    window.setTimeout(() => restoreViewFocus("home"), 60);
  }

  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
      navigator.serviceWorker.register("./service-worker.js").then(() => {
        if (q("#storage-status")) q("#storage-status").textContent = "تجربة الشاشة جاهزة دون انقطاع";
      }).catch(() => {
        if (q("#storage-status")) q("#storage-status").textContent = "تجربة الشاشة عبر المتصفح";
      });
    });
  }
})();

