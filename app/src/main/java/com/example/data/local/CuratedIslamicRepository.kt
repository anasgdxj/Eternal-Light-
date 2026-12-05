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
            virtueArabic = "تنزيه الله عن كل نقص، وتُكتب بها ألف حسنة أو يُحطّ ألف خطيئة لمن سبّح مائة تسبيحة.",
            sourceArabic = "رواه مسلم (٢٦٩٨)",
            defaultTarget = 33,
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
            virtueArabic = "تعظيم الخالق فوق كل همٍّ وشأن دنيوي.",
            sourceArabic = "متفق عليه في التسبيح دبر الصلوات",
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
            textArabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
            virtueArabic = "كلمتان خفيفتان على اللسان، ثقيلتان في الميزان، حبيبتان إلى الرحمن.",
            sourceArabic = "متفق عليه: البخاري (٦٤٠٦) ومسلم (٢٦٩٤)",
            defaultTarget = 33,
            category = DhikrCategory.TASBIH
        ),
        DhikrPreset(
            id = "istighfar",
            textArabic = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
            virtueArabic = "طهارة للقلب ومفتاح للفرج والسكينة.",
            sourceArabic = "ثابت في هدي النبي ﷺ في الاستغفار (البخاري ٦٣٠٧)",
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
        )
    )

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
