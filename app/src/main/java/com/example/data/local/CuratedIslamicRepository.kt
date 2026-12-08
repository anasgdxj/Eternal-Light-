package com.example.data.local

import com.example.domain.model.CityLocation
import com.example.domain.model.DhikrCategory
import com.example.domain.model.DhikrPreset
import com.example.domain.model.HadithGrade
import com.example.domain.model.KnowledgeCategory
import com.example.domain.model.KnowledgeEntry
import com.example.domain.model.WirdHabitTemplate

object CuratedIslamicRepository {

    val cities: List<CityLocation> = listOf(
        CityLocation("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
        CityLocation("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6111, "Asia/Riyadh"),
        CityLocation("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        CityLocation("cairo", "القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        CityLocation("quds", "القدس", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
        CityLocation("amman", "عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        CityLocation("damascus", "دمشق", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        CityLocation("baghdad", "بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        CityLocation("dubai", "دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        CityLocation("doha", "الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        CityLocation("kuwait", "الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        CityLocation("muscat", "مسقط", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        CityLocation("rabat", "الرباط", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
        CityLocation("tunis", "تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        CityLocation("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        CityLocation("khartoum", "الخرطوم", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        CityLocation("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        CityLocation("london", "لندن", "المملكة المتحدة", 51.5072, -0.1276, "Europe/London")
    )

    val dhikrPresets: List<DhikrPreset> = listOf(
        DhikrPreset(
            id = "subhanallah",
            textArabic = "سُبْحَانَ اللَّهِ",
            virtueArabic = "تُكتب بها ألف حسنة عند قولها مائة مرة.",
            sourceArabic = "صحيح مسلم (٢٦٩٨)",
            defaultTarget = 100,
            category = DhikrCategory.TASBIH
        ),
        DhikrPreset(
            id = "alhamdulillah",
            textArabic = "الْحَمْدُ لِلَّهِ",
            virtueArabic = "تملأ الميزان، وهي رأس الشكر والرضا بما قسم الله.",
            sourceArabic = "رواه مسلم (٢٢٣)",
            defaultTarget = 33,
            category = DhikrCategory.TASBIH
        ),
        DhikrPreset(
            id = "allahuakbar",
            textArabic = "اللَّهُ أَكْبَرُ",
            virtueArabic = "من أذكار دبر الصلاة ثلاثاً وثلاثين مع التسبيح والتحميد.",
            sourceArabic = "صحيح مسلم (٥٩٧)",
            defaultTarget = 33,
            category = DhikrCategory.TASBIH
        ),
        DhikrPreset(
            id = "lailahaillallah",
            textArabic = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            virtueArabic = "من قالها في يوم مائة مرة كانت له عدل عشر رقاب، وحرزاً من الشيطان.",
            sourceArabic = "متفق عليه: البخاري (٣٢٩٣) ومسلم (٢٦٩١)",
            defaultTarget = 100,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "subhanallah_wabihamdihi",
            textArabic = "سُبْحَانَ اللَّهِ الْعَظِيمِ، سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            virtueArabic = "كلمتان خفيفتان على اللسان، ثقيلتان في الميزان، حبيبتان إلى الرحمن.",
            sourceArabic = "متفق عليه: البخاري (٦٤٠٦) ومسلم (٢٦٩٤)",
            defaultTarget = 33,
            category = DhikrCategory.TASBIH
        ),
        DhikrPreset(
            id = "istighfar",
            textArabic = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
            virtueArabic = "ورد عنه ﷺ أنه يستغفر الله ويتوب إليه أكثر من سبعين مرة في اليوم.",
            sourceArabic = "صحيح البخاري (٦٣٠٧)",
            defaultTarget = 100,
            category = DhikrCategory.ISTIGHFAR
        ),
        DhikrPreset(
            id = "salawat",
            textArabic = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            virtueArabic = "من صلى على النبي ﷺ صلاةً صلى الله عليه بها عشراً.",
            sourceArabic = "رواه مسلم (٤٠٨)",
            defaultTarget = 100,
            category = DhikrCategory.ISTIGHFAR
        ),
        DhikrPreset(
            id = "hasbunallah",
            textArabic = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا",
            virtueArabic = "من قالها حين يصبح وحين يمسي ثلاثاً كان حقاً على الله أن يرضيه يوم القيامة.",
            sourceArabic = "رواه أبو داود (٥٠٧٢) وحسّنه جمع من الحفاظ",
            defaultTarget = 3,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "sayyid_al_istighfar",
            textArabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            virtueArabic = "سيد الاستغفار، ويقال في الصباح والمساء مرة واحدة.",
            sourceArabic = "صحيح البخاري (٦٣٠٦)",
            defaultTarget = 1,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "asbahna_wa_asbahal_mulku",
            textArabic = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
            virtueArabic = "من أذكار الصباح المأثورة.",
            sourceArabic = "صحيح مسلم (٢٧٢٣)",
            defaultTarget = 1,
            category = DhikrCategory.MORNING
        ),
        DhikrPreset(
            id = "amsayna_wa_amsal_mulku",
            textArabic = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
            virtueArabic = "من أذكار المساء المأثورة.",
            sourceArabic = "صحيح مسلم (٢٧٢٣)",
            defaultTarget = 1,
            category = DhikrCategory.EVENING
        ),
        DhikrPreset(
            id = "allahumma_bika_asbahna",
            textArabic = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",
            virtueArabic = "دعاء الصباح.",
            sourceArabic = "سنن أبي داود (٥٠٦٨) وجامع الترمذي (٣٣٩١)",
            defaultTarget = 1,
            category = DhikrCategory.MORNING
        ),
        DhikrPreset(
            id = "allahumma_bika_amsayna",
            textArabic = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",
            virtueArabic = "دعاء المساء.",
            sourceArabic = "سنن أبي داود (٥٠٦٨) وجامع الترمذي (٣٣٩١)",
            defaultTarget = 1,
            category = DhikrCategory.EVENING
        ),
        DhikrPreset(
            id = "bismillah_ladhi_la_yadurru",
            textArabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            virtueArabic = "يقال ثلاث مرات صباحاً وثلاث مرات مساءً.",
            sourceArabic = "سنن أبي داود (٥٠٨٨) وجامع الترمذي (٣٣٨٨)",
            defaultTarget = 3,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "allahumma_inni_asaluka_alafiyah",
            textArabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ",
            virtueArabic = "كان النبي ﷺ لا يدع هذا الدعاء حين يصبح وحين يمسي.",
            sourceArabic = "سنن أبي داود (٥٠٧٤)؛ صحيح الألباني",
            defaultTarget = 1,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "audhu_bikalimatillah",
            textArabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            virtueArabic = "تعوّذٌ من شر ما خلق، ويقال عند المساء.",
            sourceArabic = "صحيح مسلم (٢٧٠٩)؛ ثلاثاً في صحيح ابن حبان (١٠٢٢)",
            defaultTarget = 3,
            category = DhikrCategory.EVENING
        ),
        DhikrPreset(
            id = "subhanallah_wa_bihamdihi_100",
            textArabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            virtueArabic = "مائة مرة في اليوم.",
            sourceArabic = "صحيح مسلم (٢٦٩٢)",
            defaultTarget = 100,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "la_ilaha_illallah_10",
            textArabic = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            virtueArabic = "وردت صيغة العشر مرات في أذكار اليوم.",
            sourceArabic = "صحيح البخاري (٦٤٠٤) وصحيح مسلم (٢٦٩٣)",
            defaultTarget = 10,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "hasbi_allah_7",
            textArabic = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ، عَلَيْهِ تَوَكَّلْتُ، وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            virtueArabic = "ورد عن بعض الصحابة في الصباح والمساء سبع مرات، وفي رفعه خلاف؛ لا ينسب هنا جزماً إلى النبي ﷺ.",
            sourceArabic = "أبو داود (٥٠٨١) موقوفاً؛ صححه بعض أهل العلم",
            defaultTarget = 7,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "three_quls_morning_evening",
            textArabic = "قُلْ هُوَ اللَّهُ أَحَدٌ، اللَّهُ الصَّمَدُ، لَمْ يَلِدْ وَلَمْ يُولَدْ، وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ.\n\nقُلْ أَعُوذُ بِرَبِّ الْفَلَقِ، مِنْ شَرِّ مَا خَلَقَ، وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ، وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ، وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ.\n\nقُلْ أَعُوذُ بِرَبِّ النَّاسِ، مَلِكِ النَّاسِ، إِلَٰهِ النَّاسِ، مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ، الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ، مِنَ الْجِنَّةِ وَالنَّاسِ",
            virtueArabic = "تُقرأ السور الثلاث ثلاث مرات حين تصبح وحين تمسي.",
            sourceArabic = "سنن أبي داود (٥٠٨٢)، وجامع الترمذي (٣٥٧٥)؛ حديث حسن صحيح",
            defaultTarget = 3,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "allahumma_afini_fi_badani",
            textArabic = "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ",
            virtueArabic = "دعاء بالعافية في البدن والسمع والبصر، يقال ثلاث مرات صباحاً وثلاث مرات مساءً.",
            sourceArabic = "سنن أبي داود (٥٠٩٠)؛ إسناده حسن",
            defaultTarget = 3,
            category = DhikrCategory.MORNING_EVENING
        ),
        DhikrPreset(
            id = "allahumma_ma_asbaha_bi_min_nimah",
            textArabic = "اللَّهُمَّ مَا أَصْبَحَ بِي مِنْ نِعْمَةٍ، أَوْ بِأَحَدٍ مِنْ خَلْقِكَ، فَمِنْكَ وَحْدَكَ لَا شَرِيكَ لَكَ، فَلَكَ الْحَمْدُ وَلَكَ الشُّكْرُ",
            virtueArabic = "من قاله حين يصبح فقد أدى شكر يومه.",
            sourceArabic = "سنن أبي داود (٥٠٧٣)",
            defaultTarget = 1,
            category = DhikrCategory.MORNING
        ),
        DhikrPreset(
            id = "allahumma_ma_amsa_bi_min_nimah",
            textArabic = "اللَّهُمَّ مَا أَمْسَى بِي مِنْ نِعْمَةٍ، أَوْ بِأَحَدٍ مِنْ خَلْقِكَ، فَمِنْكَ وَحْدَكَ لَا شَرِيكَ لَكَ، فَلَكَ الْحَمْدُ وَلَكَ الشُّكْرُ",
            virtueArabic = "من قاله حين يمسي فقد أدى شكر ليلته.",
            sourceArabic = "سنن أبي داود (٥٠٧٣)",
            defaultTarget = 1,
            category = DhikrCategory.EVENING
        ),
        DhikrPreset(
            id = "tahlil",
            textArabic = "لَا إِلَهَ إِلَّا اللَّهُ",
            virtueArabic = "أفضل الذكر.",
            sourceArabic = "جامع الترمذي (٣٣٨٣)؛ حسن",
            defaultTarget = 100,
            category = DhikrCategory.TASBIH
        ),
        DhikrPreset(
            id = "la_hawla_wa_la_quwwata",
            textArabic = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            virtueArabic = "كنز من كنوز الجنة.",
            sourceArabic = "متفق عليه: البخاري (٦٣٨٤) ومسلم (٢٧٠٤)",
            defaultTarget = 33,
            category = DhikrCategory.TASBIH
        ),
        DhikrPreset(
            id = "subhanallah_wa_alhamdulillah",
            textArabic = "سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ",
            virtueArabic = "يملآن ما بين السماوات والأرض.",
            sourceArabic = "صحيح مسلم (٢٢٣)",
            defaultTarget = 33,
            category = DhikrCategory.TASBIH
        ),
        DhikrPreset(
            id = "astaghfirullah",
            textArabic = "أَسْتَغْفِرُ اللَّهَ",
            virtueArabic = "كان النبي ﷺ يستغفر الله ويتوب إليه في اليوم أكثر من سبعين مرة.",
            sourceArabic = "صحيح البخاري (٦٣٠٧)",
            defaultTarget = 100,
            category = DhikrCategory.ISTIGHFAR
        ),
        DhikrPreset(
            id = "allahumma_salli_ala_muhammad",
            textArabic = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
            virtueArabic = "من صلى على النبي ﷺ صلاة صلى الله عليه بها عشراً.",
            sourceArabic = "صحيح مسلم (٤٠٨)",
            defaultTarget = 100,
            category = DhikrCategory.ISTIGHFAR
        ),
        DhikrPreset(
            id = "rabbi_ighfir_li_wa_tub_alayya",
            textArabic = "رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ، إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ",
            virtueArabic = "كان الصحابة يعدّون هذا الدعاء مائة مرة في المجلس الواحد.",
            sourceArabic = "سنن أبي داود (١٥١٦)؛ صحيح الألباني",
            defaultTarget = 100,
            category = DhikrCategory.ISTIGHFAR
        ),
        DhikrPreset(
            id = "allahumma_ainni_ala_dhikrika",
            textArabic = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            virtueArabic = "وصية نبوية تُقال دبر كل صلاة.",
            sourceArabic = "سنن أبي داود (١٥٢٢)؛ صحيح الألباني",
            defaultTarget = 1,
            category = DhikrCategory.DUA
        ),
        DhikrPreset(
            id = "allahumma_inni_asaluka_alhuda",
            textArabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى",
            virtueArabic = "من دعاء النبي ﷺ الجامع.",
            sourceArabic = "صحيح مسلم (٢٧٢١)",
            defaultTarget = 1,
            category = DhikrCategory.DUA
        ),
        DhikrPreset(
            id = "dua_dhun_nun",
            textArabic = "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            virtueArabic = "دعوة ذي النون، وجاء في الحديث فضل الدعاء بها.",
            sourceArabic = "جامع الترمذي (٣٥٠٥)؛ صحيح",
            defaultTarget = 1,
            category = DhikrCategory.DUA
        ),
        DhikrPreset(
            id = "after_prayer_istighfar_salam",
            textArabic = "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            virtueArabic = "يُقال فور التسليم من الصلاة المكتوبة.",
            sourceArabic = "صحيح مسلم (٥٩١)",
            defaultTarget = 1,
            category = DhikrCategory.PRAYER
        ),
        DhikrPreset(
            id = "after_prayer_la_ilaha_illallah",
            textArabic = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ",
            virtueArabic = "كان النبي ﷺ يقولها دبر كل صلاة مكتوبة.",
            sourceArabic = "متفق عليه: البخاري (٨٤٤) ومسلم (٥٩٣)",
            defaultTarget = 1,
            category = DhikrCategory.PRAYER
        ),
        DhikrPreset(
            id = "after_prayer_tasbih_33",
            textArabic = "سُبْحَانَ اللَّهِ (٣٣) وَالْحَمْدُ لِلَّهِ (٣٣) وَاللَّهُ أَكْبَرُ (٣٣)، ثُمَّ تَمَامُ الْمِائَةِ: لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            virtueArabic = "مَن سبّح دبر كل صلاة بهذه الصيغة غُفرت خطاياه وإن كانت مثل زبد البحر.",
            sourceArabic = "صحيح مسلم (٥٩٧)",
            defaultTarget = 1,
            category = DhikrCategory.PRAYER
        ),
        DhikrPreset(
            id = "after_prayer_ayat_kursi",
            textArabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            virtueArabic = "مَن قرأ آية الكرسي دبر كل صلاة مكتوبة لم يمنعه من دخول الجنة إلا أن يموت.",
            sourceArabic = "النسائي في السنن الكبرى (٩٩٢٨)؛ صححه الألباني",
            defaultTarget = 1,
            category = DhikrCategory.PRAYER
        ),
        DhikrPreset(
            id = "sleep_bismika_rabbi",
            textArabic = "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ",
            virtueArabic = "يُقال عند أخذ المضجع للنوم بعد نفض الفراش.",
            sourceArabic = "متفق عليه: البخاري (٦٣٢٠) ومسلم (٢٧١٤)",
            defaultTarget = 1,
            category = DhikrCategory.SLEEP
        ),
        DhikrPreset(
            id = "sleep_allahumma_bismika_amutu",
            textArabic = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            virtueArabic = "الذكر الموجز عند النوم.",
            sourceArabic = "صحيح البخاري (٦٣٢٤)",
            defaultTarget = 1,
            category = DhikrCategory.SLEEP
        ),
        DhikrPreset(
            id = "sleep_allahumma_qini_adhabaka",
            textArabic = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
            virtueArabic = "يُقال ثلاث مرات عند وضع الخد على الكف للنوم.",
            sourceArabic = "سنن أبي داود (٥٠٤٥) وجامع الترمذي (٣٣٩٨)؛ صحيح",
            defaultTarget = 3,
            category = DhikrCategory.SLEEP
        ),
        DhikrPreset(
            id = "sleep_tasbih_fatimah",
            textArabic = "سُبْحَانَ اللَّهِ (٣٣) وَالْحَمْدُ لِلَّهِ (٣٣) وَاللَّهُ أَكْبَرُ (٣٤)",
            virtueArabic = "وصية النبي ﷺ لعلي وفاطمة رضي الله عنهما عند أخذ المضاجع.",
            sourceArabic = "متفق عليه: البخاري (٦٣١٨) ومسلم (٢٧٢٧)",
            defaultTarget = 1,
            category = DhikrCategory.SLEEP
        ),
        DhikrPreset(
            id = "sleep_aslamtu_nafsi",
            textArabic = "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ",
            virtueArabic = "آخر ما يُقال قبل النوم على طهارة.",
            sourceArabic = "متفق عليه: البخاري (٢٤٧) ومسلم (٢٧١٠)",
            defaultTarget = 1,
            category = DhikrCategory.SLEEP
        ),
        DhikrPreset(
            id = "dua_rabbana_atina",
            textArabic = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            virtueArabic = "كان أكثر دعاء النبي ﷺ.",
            sourceArabic = "سورة البقرة (٢٠١)؛ متفق عليه: البخاري (٦٣٨٩)",
            defaultTarget = 1,
            category = DhikrCategory.DUA
        ),
        DhikrPreset(
            id = "dua_ya_muqallib_al_qulub",
            textArabic = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
            virtueArabic = "من أكثر دعاء النبي ﷺ طلباً للثبات على الهداية.",
            sourceArabic = "جامع الترمذي (٢١٤٠)؛ صحيح",
            defaultTarget = 3,
            category = DhikrCategory.DUA
        ),
        DhikrPreset(
            id = "dua_jawami_alkhayr",
            textArabic = "اللَّهُمَّ اغْفِرْ لِي وَارْحَمْنِي وَاهْدِنِي وَعَافِنِي وَارْزُقْنِي",
            virtueArabic = "كلمات جامعات لخير الدنيا والآخرة.",
            sourceArabic = "صحيح مسلم (٢٦٩٧)",
            defaultTarget = 1,
            category = DhikrCategory.DUA
        )
    )

    const val FLOATING_OVERLAY_MAX_VISIBLE_CHARACTERS = 48

    private val floatingOverlayExcludedIds = setOf("hasbunallah", "hasbi_allah_7")

    /**
     * Short, single-line remembrances only. Arabic diacritics and spaces do not inflate the
     * visible character count. Long morning/evening passages remain in their reading screens.
     */
    val floatingOverlayDhikrPresets: List<DhikrPreset> = dhikrPresets.filter { preset ->
        val visibleText = preset.textArabic
            .replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "")
            .filterNot { it.isWhitespace() }

        preset.id !in floatingOverlayExcludedIds &&
            visibleText.codePointCount(0, visibleText.length) <= FLOATING_OVERLAY_MAX_VISIBLE_CHARACTERS &&
            '\n' !in preset.textArabic &&
            '\r' !in preset.textArabic
    }

    fun dhikrPresetsForCategory(category: DhikrCategory?): List<DhikrPreset> {
        if (category == null) return dhikrPresets

        val includeSharedMorningEvening = category == DhikrCategory.MORNING ||
            category == DhikrCategory.EVENING

        return dhikrPresets.filter { preset ->
            preset.category == category ||
                (includeSharedMorningEvening && preset.category == DhikrCategory.MORNING_EVENING)
        }
    }

    val knowledgeEntries: List<KnowledgeEntry> = listOf(
        KnowledgeEntry(
            id = "h_niyyah",
            titleArabic = "إنما الأعمال بالنيات",
            bodyArabic = "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى دُنْيَا يُصِيبُهَا أَوْ إِلَى امْرَأَةٍ يَنْكِحُهَا فَهِجْرَتُهُ إِلَى مَا هَاجَرَ إِلَيْهِ».",
            narratorArabic = "أمير المؤمنين عمر بن الخطاب رضي الله عنه",
            sourceArabic = "صحيح البخاري (١) وصحيح مسلم (١٩٠٧)",
            grade = HadithGrade.MUTTAFAQ_ALAYH,
            category = KnowledgeCategory.HADITH,
            reflectionTipArabic = "جدّد نيتك قبل كل عمل يومي ليتحول العادي إلى عبادة مثابة."
        ),
        KnowledgeEntry(
            id = "h_dhikr_life",
            titleArabic = "حياة القلب بذكر الله",
            bodyArabic = "«مَثَلُ الَّذِي يَذْكُرُ رَبَّهُ وَالَّذِي لَا يَذْكُرُ رَبَّهُ مَثَلُ الْحَيِّ وَالْمَيِّتِ».",
            narratorArabic = "أبو موسى الأشعري رضي الله عنه",
            sourceArabic = "صحيح البخاري (٦٤٠٧)",
            grade = HadithGrade.SAHIH,
            category = KnowledgeCategory.AQIDAH,
            reflectionTipArabic = "لا تجعل لسانك يفتر عن ذكر خفيف بين مهامك اليومية."
        ),
        KnowledgeEntry(
            id = "h_quran_mahir",
            titleArabic = "منزلة قارئ القرآن",
            bodyArabic = "«الْمَاهِرُ بِالْقُرْآنِ مَعَ السَّفَرَةِ الْكِرَامِ الْبَرَرَةِ، وَالَّذِي يَقْرَأُ الْقُرْآنَ وَيَتَتَعْتَعُ فِيهِ وَهُوَ عَلَيْهِ شَاقٌّ لَهُ أَجْرَانِ».",
            narratorArabic = "أم المؤمنين عائشة رضي الله عنها",
            sourceArabic = "صحيح مسلم (٧٩٨)",
            grade = HadithGrade.SAHIH,
            category = KnowledgeCategory.HADITH,
            reflectionTipArabic = "لا يصدّك ثقل اللسان أو بطء القراءة عن المصحف؛ فالمجاهدة لها أجر مضاعف."
        ),
        KnowledgeEntry(
            id = "h_kindness",
            titleArabic = "الرفق زينة كل أمر",
            bodyArabic = "«إِنَّ الرِّفْقَ لَا يَكُونُ فِي شَيْءٍ إِلَّا زَانَهُ، وَلَا يُنْزَعُ مِنْ شَيْءٍ إِلَّا شَانَهُ».",
            narratorArabic = "أم المؤمنين عائشة رضي الله عنها",
            sourceArabic = "صحيح مسلم (٢٥٩٤)",
            grade = HadithGrade.SAHIH,
            category = KnowledgeCategory.MANNERS,
            reflectionTipArabic = "تأمّل كيف يتبدل وقع الكلمة والقرار حين يغلب عليهما اللين والحلم."
        ),
        KnowledgeEntry(
            id = "h_consistent_deed",
            titleArabic = "أحب الأعمال أدومها",
            bodyArabic = "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ تَعَالَى أَدْوَمُهَا وَإِنْ قَلَّ».",
            narratorArabic = "أم المؤمنين عائشة رضي الله عنها",
            sourceArabic = "صحيح البخاري (٦٤٦٤) وصحيح مسلم (٧٨٣)",
            grade = HadithGrade.MUTTAFAQ_ALAYH,
            category = KnowledgeCategory.AQIDAH,
            reflectionTipArabic = "وردٌ يسير تداوم عليه كل يوم خير من اندفاعٍ مؤقت ثم انقطاع."
        ),
        KnowledgeEntry(
            id = "h_believer_affair",
            titleArabic = "أمر المؤمن كله خير",
            bodyArabic = "«عَجَبًا لِأَمْرِ الْمُؤْمِنِ، إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ، وَلَيْسَ ذَاكَ لِأَحَدٍ إِلَّا لِلْمُؤْمِنِ: إِنْ أَصَابَتْهُ سَرَّاءُ شَكَرَ فَكَانَ خَيْرًا لَهُ، وَإِنْ أَصَابَتْهُ ضَرَّاءُ صَبَرَ فَكَانَ خَيْرًا لَهُ».",
            narratorArabic = "صهيب الرومي رضي الله عنه",
            sourceArabic = "صحيح مسلم (٢٩٩٩)",
            grade = HadithGrade.SAHIH,
            category = KnowledgeCategory.AQIDAH,
            reflectionTipArabic = "تقلّب الأحوال بين السراء والضراء ميدانان للعبودية: الشكر والصبر."
        ),
        KnowledgeEntry(
            id = "h_good_word",
            titleArabic = "الكلمة الطيبة صدقة",
            bodyArabic = "«...وَالْكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ، وَبِكُلِّ خَطْوَةٍ تَمْشِيهَا إِلَى الصَّلَاةِ صَدَقَةٌ، وَتُمِيطُ الأَذَى عَنِ الطَّرِيقِ صَدَقَةٌ».",
            narratorArabic = "أبو هريرة رضي الله عنه",
            sourceArabic = "صحيح البخاري (٢٩٨٩) وصحيح مسلم (١٠٠٩)",
            grade = HadithGrade.MUTTAFAQ_ALAYH,
            category = KnowledgeCategory.MANNERS,
            reflectionTipArabic = "افتح يومك بكلمة تجبر خاطراً أو تُدخل سروراً على أهل بيتك."
        ),
        KnowledgeEntry(
            id = "h_seerah_mercy",
            titleArabic = "وصف رحمة النبي ﷺ وأخلاقه",
            bodyArabic = "كان النبي ﷺ أحسن الناس خُلقاً، لا يقابل السيئة بالسيئة ولكن يعفو ويصفح، وكان خلقه القرآن؛ يبادر بالسلام ويخفض جناحه لأصحابه ويدعو بالخير لمن آذاه.",
            narratorArabic = "مستخلص من شمائل النبي ﷺ الثابتة",
            sourceArabic = "صحيح البخاري (كتاب الأدب والمناقب) وصحيح مسلم (كتاب الفضائل)",
            grade = HadithGrade.SAHIH,
            category = KnowledgeCategory.SEERAH,
            reflectionTipArabic = "اتّبع خُلقاً واحداً من هديه ﷺ في تعاملك اليوم مع من حولك."
        )
    )

    val dailyWirdTemplates: List<WirdHabitTemplate> = listOf(
        WirdHabitTemplate("wird_fajr_morning", "أذكار الصباح", "حصن اليوم وبداية السكينة"),
        WirdHabitTemplate("wird_quran", "ورد التلاوة والتدبر", "قراءة صفحة أو سورة بتأمل"),
        WirdHabitTemplate("wird_duha", "صلاة الضحى", "صدقة عن مفاصل البدن"),
        WirdHabitTemplate("wird_evening", "أذكار المساء", "طمأنينة الغروب وختام النهار"),
        WirdHabitTemplate("wird_witr", "الوتر وقيام الليل", "خلوة صادقة قبل المنام"),
        WirdHabitTemplate("wird_kindness", "أثر نافع أو صدقة", "كلمة طيبة أو صلة رحم أو معروف")
    )
}
