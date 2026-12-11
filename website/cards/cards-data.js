(function registerNoorShareCards(global) {
  "use strict";

  const languages = ["ar", "tr", "en", "de", "fr", "id", "ur"];

  const ui = {
    ar: {
      languageLabel: "لغة الصفحة", backWebsite: "العودة للموقع", backCards: "مكتبة البطاقات",
      directoryEyebrow: "آيات وأذكار موثقة", directoryTitle: "كلمات من الوحي، تُشارك بخير.",
      directoryDescription: "بطاقات نصوص قرآنية وأذكار من مصادرها الأصلية. افتح البطاقة، راجع مرجعها، ثم شاركها مع من تحب.",
      quranLabel: "آية من القرآن الكريم", hadithLabel: "ذكر ورد في حديث صحيح",
      excerptLabel: "مقتطف دعاء من الآية", sourceLabel: "المصدر الموثق",
      shareTitle: "شارك البطاقة", shareDescription: "أرسل هذه البطاقة لمن تحب، واحتفظ برابطها للرجوع إليها.",
      copyText: "نسخ النص والمصدر", copyLink: "نسخ رابط البطاقة",
      copiedText: "تم نسخ النص مع مرجعه ورابط نور الأبد.", copyFailed: "تعذر النسخ تلقائياً. حاول مرة أخرى.",
      downloadImage: "تحميل صورة البطاقة", browseCards: "تصفح البطاقات",
      cardCount: "٦ بطاقات موثقة", relatedCards: "بطاقات أخرى", homeLink: "مكتبة الآيات والأذكار",
      openSource: "فتح المصدر الأصلي", brandTagline: "ذِكرٌ يبقى، وأثرٌ طيّب."
    },
    tr: {
      languageLabel: "Sayfa dili", backWebsite: "Siteye dön", backCards: "Kart kitaplığı",
      directoryEyebrow: "Kaynakları doğrulanmış ayetler ve zikirler", directoryTitle: "Vahiyden sözler, iyilik için paylaşın.",
      directoryDescription: "Kur'an duaları ve zikirler, özgün kaynaklarıyla. Kartı açın, referansını kontrol edin ve sevdiklerinizle paylaşın.",
      quranLabel: "Kur'an ayeti", hadithLabel: "Sahih hadiste geçen zikir",
      excerptLabel: "Ayetten dua bölümü", sourceLabel: "Doğrulanmış kaynak",
      shareTitle: "Kartı paylaşın", shareDescription: "Bu kartı sevdiklerinize gönderin ve bağlantısını saklayın.",
      copyText: "Metni ve kaynağı kopyala", copyLink: "Kart bağlantısını kopyala",
      copiedText: "Metin, kaynak ve Noor Al-Abad bağlantısı kopyalandı.", copyFailed: "Otomatik kopyalama başarısız. Yeniden deneyin.",
      downloadImage: "Kart görselini indir", browseCards: "Kartlara göz at",
      cardCount: "6 doğrulanmış kart", relatedCards: "Diğer kartlar", homeLink: "Ayet ve zikir kartları",
      openSource: "Asıl kaynağı aç", brandTagline: "Kalıcı bir zikir, güzel bir iz."
    },
    en: {
      languageLabel: "Page language", backWebsite: "Back to website", backCards: "Card library",
      directoryEyebrow: "Verified Quranic verses and dhikr", directoryTitle: "Words from revelation, shared with care.",
      directoryDescription: "Quranic supplications and a dhikr entry with their original sources. Open a card, check its reference, and share it.",
      quranLabel: "Quran verse", hadithLabel: "Dhikr mentioned in an authentic hadith",
      excerptLabel: "Supplication excerpt from the verse", sourceLabel: "Verified source",
      shareTitle: "Share this card", shareDescription: "Send this card to someone you care about and keep its link for later.",
      copyText: "Copy text and source", copyLink: "Copy card link",
      copiedText: "Text, source reference and Noor Al-Abad link copied.", copyFailed: "Automatic copying failed. Please try again.",
      downloadImage: "Download card image", browseCards: "Browse cards",
      cardCount: "6 verified cards", relatedCards: "More cards", homeLink: "Quran and dhikr cards",
      openSource: "Open original source", brandTagline: "A lasting remembrance, a gentle trace."
    },
    de: {
      languageLabel: "Seitensprache", backWebsite: "Zur Website", backCards: "Kartensammlung",
      directoryEyebrow: "Verifizierte Koranverse und Dhikr", directoryTitle: "Worte der Offenbarung, zum Teilen.",
      directoryDescription: "Koranische Bittgebete und ein Dhikr mit ihren Originalquellen. Karte öffnen, Quelle prüfen und teilen.",
      quranLabel: "Koranvers", hadithLabel: "Dhikr aus einem authentischen Hadith",
      excerptLabel: "Bittgebetsauszug aus dem Vers", sourceLabel: "Verifizierte Quelle",
      shareTitle: "Diese Karte teilen", shareDescription: "Teilen Sie diese Karte mit jemandem und bewahren Sie den Link auf.",
      copyText: "Text und Quelle kopieren", copyLink: "Kartenlink kopieren",
      copiedText: "Text, Quellenangabe und Noor-Al-Abad-Link kopiert.", copyFailed: "Automatisches Kopieren fehlgeschlagen. Bitte erneut versuchen.",
      downloadImage: "Kartenbild herunterladen", browseCards: "Karten ansehen",
      cardCount: "6 verifizierte Karten", relatedCards: "Weitere Karten", homeLink: "Koran- und Dhikr-Karten",
      openSource: "Originalquelle öffnen", brandTagline: "Eine bleibende Erinnerung, eine gute Spur."
    },
    fr: {
      languageLabel: "Langue de la page", backWebsite: "Retour au site", backCards: "Bibliothèque de cartes",
      directoryEyebrow: "Versets coraniques et dhikr vérifiés", directoryTitle: "Des paroles de révélation à partager.",
      directoryDescription: "Des invocations coraniques et un dhikr avec leurs sources originales. Ouvrez une carte, vérifiez sa référence et partagez-la.",
      quranLabel: "Verset du Coran", hadithLabel: "Dhikr mentionné dans un hadith authentique",
      excerptLabel: "Extrait d’invocation du verset", sourceLabel: "Source vérifiée",
      shareTitle: "Partager cette carte", shareDescription: "Envoyez cette carte à vos proches et gardez son lien.",
      copyText: "Copier le texte et la source", copyLink: "Copier le lien de la carte",
      copiedText: "Texte, référence et lien Noor Al-Abad copiés.", copyFailed: "La copie automatique a échoué. Veuillez réessayer.",
      downloadImage: "Télécharger l’image", browseCards: "Parcourir les cartes",
      cardCount: "6 cartes vérifiées", relatedCards: "Autres cartes", homeLink: "Cartes du Coran et du dhikr",
      openSource: "Ouvrir la source originale", brandTagline: "Un rappel durable, une belle trace."
    },
    id: {
      languageLabel: "Bahasa halaman", backWebsite: "Kembali ke situs", backCards: "Perpustakaan kartu",
      directoryEyebrow: "Ayat Al-Qur'an dan zikir terverifikasi", directoryTitle: "Kalam wahyu, dibagikan dengan kebaikan.",
      directoryDescription: "Doa-doa Al-Qur'an dan zikir dengan sumber aslinya. Buka kartu, periksa rujukannya, lalu bagikan.",
      quranLabel: "Ayat Al-Qur'an", hadithLabel: "Zikir yang disebut dalam hadis sahih",
      excerptLabel: "Kutipan doa dari ayat", sourceLabel: "Sumber terverifikasi",
      shareTitle: "Bagikan kartu ini", shareDescription: "Kirim kartu ini kepada orang terdekat dan simpan tautannya.",
      copyText: "Salin teks dan sumber", copyLink: "Salin tautan kartu",
      copiedText: "Teks, rujukan sumber, dan tautan Noor Al-Abad disalin.", copyFailed: "Penyalinan otomatis gagal. Silakan coba lagi.",
      downloadImage: "Unduh gambar kartu", browseCards: "Jelajahi kartu",
      cardCount: "6 kartu terverifikasi", relatedCards: "Kartu lainnya", homeLink: "Kartu Al-Qur'an dan zikir",
      openSource: "Buka sumber asli", brandTagline: "Zikir yang abadi, jejak yang baik."
    },
    ur: {
      languageLabel: "صفحے کی زبان", backWebsite: "ویب سائٹ پر واپس", backCards: "کارڈ لائبریری",
      directoryEyebrow: "مستند قرآنی آیات اور اذکار", directoryTitle: "وحی کے کلمات، خیر کے ساتھ شیئر کریں۔",
      directoryDescription: "قرآنی دعائیں اور ذکر ان کے اصل مراجع کے ساتھ۔ کارڈ کھولیں، حوالہ دیکھیں اور دوسروں کے ساتھ شیئر کریں۔",
      quranLabel: "قرآن کریم کی آیت", hadithLabel: "صحیح حدیث میں وارد ذکر",
      excerptLabel: "آیت سے دعائیہ اقتباس", sourceLabel: "مصدقہ ماخذ",
      shareTitle: "یہ کارڈ شیئر کریں", shareDescription: "یہ کارڈ اپنے عزیزوں کو بھیجیں اور اس کا لنک محفوظ رکھیں۔",
      copyText: "متن اور ماخذ کاپی کریں", copyLink: "کارڈ کا لنک کاپی کریں",
      copiedText: "متن، حوالہ اور نور الابَد کا لنک کاپی ہو گیا۔", copyFailed: "خودکار کاپی ناکام ہوئی۔ دوبارہ کوشش کریں۔",
      downloadImage: "کارڈ کی تصویر ڈاؤن لوڈ کریں", browseCards: "کارڈز دیکھیں",
      cardCount: "۶ مستند کارڈز", relatedCards: "مزید کارڈز", homeLink: "قرآنی آیات اور اذکار کے کارڈز",
      openSource: "اصل ماخذ کھولیں", brandTagline: "باقی رہنے والا ذکر، اچھا اثر۔"
    }
  };

  const cards = [
    {
      slug: "dua-rabbana-201",
      kind: "quran",
      excerpt: false,
      referenceCode: "2:201",
      sourceUrl: "https://quran.com/ar/al-baqarah/201",
      imagePath: "/assets/cards/dua-rabbana-201.png",
      arabicText: "رَبَّنَآ ءَاتِنَا فِي ٱلدُّنْيَا حَسَنَةٗ وَفِي ٱلْأٓخِرَةِ حَسَنَةٗ وَقِنَا عَذَابَ ٱلنَّارِ",
      title: {
        ar: "دعاء خير الدنيا والآخرة", tr: "Dünya ve ahiret için hayır duası",
        en: "A prayer for good in this life and the Hereafter",
        de: "Ein Bittgebet um Gutes im Diesseits und Jenseits",
        fr: "Invocation pour le bien ici-bas et dans l’au-delà",
        id: "Doa kebaikan dunia dan akhirat", ur: "دنیا اور آخرت کی بھلائی کی دعا"
      },
      description: {
        ar: "دعاء قرآني جامع من سورة البقرة، الآية 201.",
        tr: "Bakara Suresi 201. ayette geçen bir dua.",
        en: "A Quranic supplication from Al-Baqarah, verse 201.",
        de: "Ein koranisches Bittgebet aus Al-Baqara, Vers 201.",
        fr: "Une invocation coranique de la sourate Al-Baqara, verset 201.",
        id: "Doa Al-Qur'an dari Surah Al-Baqarah ayat 201.",
        ur: "سورۃ البقرہ، آیت 201 سے قرآنی دعا۔"
      },
      reference: {
        ar: "سورة البقرة · الآية 201", tr: "Bakara Suresi · 201. ayet",
        en: "Al-Baqarah · 2:201", de: "Al-Baqara · 2:201",
        fr: "Al-Baqara · 2:201", id: "Al-Baqarah · 2:201", ur: "سورۃ البقرہ · آیت 201"
      }
    },
    {
      slug: "dua-steadfast-hearts-3-8",
      kind: "quran",
      excerpt: false,
      referenceCode: "3:8",
      sourceUrl: "https://quran.com/3:8",
      imagePath: "/assets/cards/dua-steadfast-hearts-3-8.png",
      arabicText: "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ ٱلْوَهَّابُ",
      title: {
        ar: "دعاء الثبات على الهداية", tr: "Hidayette sabit kalma duası",
        en: "A prayer for steadfast hearts", de: "Ein Bittgebet um Standhaftigkeit im Glauben",
        fr: "Invocation pour garder un cœur ferme", id: "Doa agar hati tetap teguh",
        ur: "ہدایت پر ثابت قدمی کی دعا"
      },
      description: {
        ar: "دعاء من سورة آل عمران، الآية 8، بطلب الثبات والرحمة.",
        tr: "Âl-i İmrân Suresi 8. ayette geçen sebat ve rahmet duası.",
        en: "A supplication from Ali 'Imran, verse 8, asking for steadfastness and mercy.",
        de: "Ein Bittgebet aus Ali Imran, Vers 8, um Standhaftigkeit und Barmherzigkeit.",
        fr: "Une invocation d’Ali 'Imran, verset 8, pour la fermeté et la miséricorde.",
        id: "Doa dari Ali 'Imran ayat 8 untuk keteguhan hati dan rahmat.",
        ur: "سورۃ آل عمران، آیت 8 سے ثابت قدمی اور رحمت کی دعا۔"
      },
      reference: {
        ar: "سورة آل عمران · الآية 8", tr: "Âl-i İmrân Suresi · 8. ayet",
        en: "Ali 'Imran · 3:8", de: "Ali Imran · 3:8",
        fr: "Ali 'Imran · 3:8", id: "Ali 'Imran · 3:8", ur: "سورۃ آل عمران · آیت 8"
      }
    },
    {
      slug: "dua-prayer-and-family-14-40-41",
      kind: "quran",
      excerpt: false,
      referenceCode: "14:40–41",
      sourceUrl: "https://quran.com/ibrahim/40-41",
      imagePath: "/assets/cards/dua-prayer-and-family-14-40-41.png",
      arabicText: "رَبِّ ٱجْعَلْنِى مُقِيمَ ٱلصَّلَوٰةِ وَمِن ذُرِّيَّتِى ۚ رَبَّنَا وَتَقَبَّلْ دُعَآءِ\nرَبَّنَا ٱغْفِرْ لِى وَلِوَٰلِدَىَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
      title: {
        ar: "دعاء إقامة الصلاة والذرية", tr: "Namazı ve nesli için dua",
        en: "A prayer for prayer and family", de: "Ein Bittgebet für Gebet und Familie",
        fr: "Invocation pour la prière et la famille", id: "Doa untuk salat dan keluarga",
        ur: "نماز اور اولاد کے لیے دعا"
      },
      description: {
        ar: "دعاء إبراهيم عليه السلام في سورة إبراهيم، الآيتين 40 و41.",
        tr: "İbrahim Suresi 40–41. ayetlerdeki İbrahim'in duası.",
        en: "The supplication of Ibrahim in Surah Ibrahim, verses 40–41.",
        de: "Das Bittgebet Ibrahims in Sure Ibrahim, Verse 40–41.",
        fr: "L’invocation d’Ibrahim dans la sourate Ibrahim, versets 40–41.",
        id: "Doa Nabi Ibrahim dalam Surah Ibrahim ayat 40–41.",
        ur: "سورۃ ابراہیم، آیات 40 اور 41 میں حضرت ابراہیم علیہ السلام کی دعا۔"
      },
      reference: {
        ar: "سورة إبراهيم · الآيتان 40–41", tr: "İbrahim Suresi · 40–41. ayetler",
        en: "Ibrahim · 14:40–41", de: "Ibrahim · 14:40–41",
        fr: "Ibrahim · 14:40–41", id: "Ibrahim · 14:40–41", ur: "سورۃ ابراہیم · آیات 40–41"
      }
    },
    {
      slug: "dua-for-believers-59-10",
      kind: "quran",
      excerpt: false,
      referenceCode: "59:10",
      sourceUrl: "https://quran.com/al-hashr/10",
      imagePath: "/assets/cards/dua-for-believers-59-10.png",
      arabicText: "وَٱلَّذِينَ جَآءُو مِنۢ بَعْدِهِمْ يَقُولُونَ رَبَّنَا ٱغْفِرْ لَنَا وَلِإِخْوَٰنِنَا ٱلَّذِينَ سَبَقُونَا بِٱلْإِيمَٰنِ وَلَا تَجْعَلْ فِى قُلُوبِنَا غِلًّۭا لِّلَّذِينَ ءَامَنُواْ رَبَّنَآ إِنَّكَ رَءُوفٌۭ رَّحِيمٌ",
      title: {
        ar: "دعاء المغفرة للمؤمنين وسلامة القلب", tr: "Müminler için bağışlanma ve temiz kalp duası",
        en: "A prayer for believers and a sound heart", de: "Ein Bittgebet für die Gläubigen und ein reines Herz",
        fr: "Invocation pour les croyants et un cœur pur",
        id: "Doa ampunan bagi orang beriman dan hati yang bersih",
        ur: "اہل ایمان کے لیے مغفرت اور صاف دل کی دعا"
      },
      description: {
        ar: "دعاء للمؤمنين وسلامة القلب من سورة الحشر، الآية 10.",
        tr: "Haşr Suresi 10. ayette müminler için yapılan dua.",
        en: "A supplication for believers from Al-Hashr, verse 10.",
        de: "Ein Bittgebet für die Gläubigen aus Al-Haschr, Vers 10.",
        fr: "Une invocation pour les croyants dans Al-Hashr, verset 10.",
        id: "Doa untuk orang beriman dari Surah Al-Hashr ayat 10.",
        ur: "سورۃ الحشر، آیت 10 میں اہل ایمان کے لیے دعا۔"
      },
      reference: {
        ar: "سورة الحشر · الآية 10", tr: "Haşr Suresi · 10. ayet",
        en: "Al-Hashr · 59:10", de: "Al-Haschr · 59:10",
        fr: "Al-Hashr · 59:10", id: "Al-Hashr · 59:10", ur: "سورۃ الحشر · آیت 10"
      }
    },
    {
      slug: "dua-rabbana-286",
      kind: "quran",
      excerpt: true,
      referenceCode: "2:286",
      sourceUrl: "https://quran.com/ar/al-baqarah/286",
      imagePath: "/assets/cards/dua-rabbana-286.png",
      arabicText: "رَبَّنَا لَا تُؤَاخِذْنَآ إِن نَّسِينَآ أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَآ إِصْرٗا كَمَا حَمَلْتَهُۥ عَلَى ٱلَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِۦ ۖ وَٱعْفُ عَنَّا وَٱغْفِرْ لَنَا وَٱرْحَمْنَآ ۚ أَنتَ مَوْلَىٰنَا فَٱنصُرْنَا عَلَى ٱلْقَوْمِ ٱلْكَٰفِرِينَ",
      title: {
        ar: "دعاء العفو والمغفرة والرحمة", tr: "Af, bağışlanma ve merhamet duası",
        en: "A prayer for pardon, forgiveness and mercy",
        de: "Ein Bittgebet um Vergebung und Barmherzigkeit",
        fr: "Invocation pour le pardon et la miséricorde",
        id: "Doa memohon maaf, ampunan, dan rahmat",
        ur: "معافی، بخشش اور رحمت کی دعا"
      },
      description: {
        ar: "مقطع الدعاء في ختام سورة البقرة، الآية 286؛ وليس الآية كاملة.",
        tr: "Bakara Suresi 286. ayetin sonundaki dua bölümü; ayetin tamamı değildir.",
        en: "The supplication excerpt at the end of Al-Baqarah 2:286; not the full verse.",
        de: "Der Bittgebetsauszug am Ende von Al-Baqara 2:286, nicht der vollständige Vers.",
        fr: "L’extrait d’invocation à la fin d’Al-Baqara 2:286, et non le verset entier.",
        id: "Kutipan doa di akhir Al-Baqarah 2:286, bukan keseluruhan ayat.",
        ur: "سورۃ البقرہ 2:286 کے آخر میں دعائیہ اقتباس؛ مکمل آیت نہیں۔"
      },
      reference: {
        ar: "سورة البقرة · مقتطف من الآية 286", tr: "Bakara Suresi · 286. ayetten dua bölümü",
        en: "Al-Baqarah · excerpt from 2:286", de: "Al-Baqara · Auszug aus 2:286",
        fr: "Al-Baqara · extrait de 2:286", id: "Al-Baqarah · kutipan dari 2:286",
        ur: "سورۃ البقرہ · آیت 286 سے اقتباس"
      }
    },
    {
      slug: "dhikr-la-hawla-bukhari-6384",
      kind: "hadith",
      excerpt: false,
      referenceCode: "Sahih al-Bukhari 6384",
      sourceUrl: "https://sunnah.com/bukhari:6384",
      imagePath: "/assets/cards/dhikr-la-hawla-bukhari-6384.png",
      arabicText: "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
      title: {
        ar: "ذكر لا حول ولا قوة إلا بالله", tr: "La havle ve la kuvvete illa billah",
        en: "La hawla wa la quwwata illa billah",
        de: "La hawla wa la quwwata illa billah",
        fr: "La hawla wa la quwwata illa billah",
        id: "La hawla wa la quwwata illa billah",
        ur: "لا حول ولا قوۃ الا باللہ"
      },
      description: {
        ar: "ذكر ورد في صحيح البخاري 6384، ووُصف بأنه كنز من كنوز الجنة.",
        tr: "Sahih al-Buhari 6384'te cennet hazinelerinden biri olarak anılan zikir.",
        en: "A dhikr mentioned in Sahih al-Bukhari 6384 as one of the treasures of Paradise.",
        de: "Ein Dhikr, der in Sahih al-Bukhari 6384 als ein Schatz des Paradieses erwähnt wird.",
        fr: "Un dhikr cité dans Sahih al-Bukhari 6384 parmi les trésors du Paradis.",
        id: "Zikir yang disebut dalam Sahih al-Bukhari 6384 sebagai salah satu perbendaharaan surga.",
        ur: "صحیح البخاری 6384 میں وارد ذکر، جسے جنت کے خزانوں میں سے بتایا گیا۔"
      },
      reference: {
        ar: "صحيح البخاري · الحديث 6384", tr: "Sahih al-Buhari · Hadis 6384",
        en: "Sahih al-Bukhari · Hadith 6384", de: "Sahih al-Bukhari · Hadith 6384",
        fr: "Sahih al-Bukhari · Hadith 6384", id: "Sahih al-Bukhari · Hadis 6384",
        ur: "صحیح البخاری · حدیث 6384"
      }
    }
  ];

  global.NoorShareCards = Object.freeze({ languages, ui, cards });
})(window);
