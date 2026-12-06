package com.example.data.local

data class JuzInfo(
    val number: Int,
    val titleArabic: String,
    val startSurahArabic: String,
    val pageCount: Int = 20,
    val linkedSurahId: Int? = null
)

data class KhatmahPlanOption(
    val days: Int,
    val labelArabic: String,
    val descriptionArabic: String
)

object CuratedKhatmahCatalog {

    const val TOTAL_MUSHAF_PAGES = 604

    val planOptions: List<KhatmahPlanOption> = listOf(
        KhatmahPlanOption(7, "٧ أيام", "ختمة همّة عالية (حوالي ٤ أجزاء يومياً)"),
        KhatmahPlanOption(15, "١٥ يوماً", "ختمة نصف شهرية (جزءان يومياً)"),
        KhatmahPlanOption(30, "٣٠ يوماً", "الختمة الشهرية المعتادة (جزء يومياً)"),
        KhatmahPlanOption(60, "٦٠ يوماً", "ختمة تأنٍّ وتدبر (نصف جزء يومياً)")
    )

    val ajza: List<JuzInfo> = listOf(
        JuzInfo(1, "الم", "الفاتحة ١ — البقرة ١٤١", 21, linkedSurahId = 1),
        JuzInfo(2, "سَيَقُولُ", "البقرة ١٤٢ — البقرة ٢٥٢", 20),
        JuzInfo(3, "تِلْكَ الرُّسُلُ", "البقرة ٢٥٣ — آل عمران ٩٢", 20),
        JuzInfo(4, "لَنْ تَنَالُوا", "آل عمران ٩٣ — النساء ٢٣", 20),
        JuzInfo(5, "وَالْمُحْصَنَاتُ", "النساء ٢٤ — النساء ١٤٧", 20),
        JuzInfo(6, "لَا يُحِبُّ اللَّهُ", "النساء ١٤٨ — المائدة ٨١", 20),
        JuzInfo(7, "وَإِذَا سَمِعُوا", "المائدة ٨٢ — الأنعام ١١٠", 20),
        JuzInfo(8, "وَلَوْ أَنَّنَا", "الأنعام ١١١ — الأعراف ٨٧", 20),
        JuzInfo(9, "قَالَ الْمَلَأُ", "الأعراف ٨٨ — الأنفال ٤٠", 20),
        JuzInfo(10, "وَاعْلَمُوا", "الأنفال ٤١ — التوبة ٩٢", 20),
        JuzInfo(11, "يَعْتَذِرُونَ", "التوبة ٩٣ — هود ٥", 20),
        JuzInfo(12, "وَمَا مِنْ دَابَّةٍ", "هود ٦ — يوسف ٥٢", 20),
        JuzInfo(13, "وَمَا أُبَرِّئُ", "يوسف ٥٣ — إبراهيم ٥٢", 20),
        JuzInfo(14, "رُبَمَا", "الحجر ١ — النحل ١٢٨", 20),
        JuzInfo(15, "سُبْحَانَ الَّذِي", "الإسراء ١ — الكهف ٧٤", 20),
        JuzInfo(16, "قَالَ أَلَمْ", "الكهف ٧٥ — طه ١٣٥", 20),
        JuzInfo(17, "اقْتَرَبَ لِلنَّاسِ", "الأنبياء ١ — الحج ٧٨", 20),
        JuzInfo(18, "قَدْ أَفْلَحَ", "المؤمنون ١ — الفرقان ٢٠", 20),
        JuzInfo(19, "وَقَالَ الَّذِينَ", "الفرقان ٢١ — النمل ٥٥", 20),
        JuzInfo(20, "أَمَّنْ خَلَقَ", "النمل ٥٦ — العنكبوت ٤٥", 20),
        JuzInfo(21, "اتْلُ مَا أُوحِيَ", "العنكبوت ٤٦ — الأحزاب ٣٠", 20),
        JuzInfo(22, "وَمَنْ يَقْنُتْ", "الأحزاب ٣١ — يس ٢٧", 20),
        JuzInfo(23, "وَمَا لِيَ", "يس ٢٨ — الزمر ٣١", 20),
        JuzInfo(24, "فَمَنْ أَظْلَمُ", "الزمر ٣٢ — فصلت ٤٦", 20),
        JuzInfo(25, "إِلَيْهِ يُرَدُّ", "فصلت ٤٧ — الجاثية ٣٧", 20),
        JuzInfo(26, "حم", "الأحقاف ١ — الذاريات ٣٠", 20),
        JuzInfo(27, "قَالَ فَمَا خَطْبُكُمْ", "الذاريات ٣١ — الحديد ٢٩", 20),
        JuzInfo(28, "قَدْ سَمِعَ اللَّهُ", "المجادلة ١ — التحريم ١٢", 20),
        JuzInfo(29, "تَبَارَكَ الَّذِي", "الملك ١ — المرسلات ٥٠", 20),
        JuzInfo(30, "عَمَّ", "النبأ ١ — الناس ٦", 23, linkedSurahId = 93)
    )

    fun calculateDailyPagesRequired(completedJuzNumbers: Set<Int>, targetDays: Int): Int {
        val completed = completedJuzNumbers.filter { it in 1..30 }.toSet()
        val remainingPages = ajza
            .filterNot { it.number in completed }
            .sumOf { it.pageCount }

        if (remainingPages == 0) return 0
        val safeTargetDays = targetDays.coerceAtLeast(1)
        return ((remainingPages + safeTargetDays - 1) / safeTargetDays).coerceAtLeast(1)
    }
}
