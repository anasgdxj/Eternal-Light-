package com.example.domain.model

data class Ayah(
    val numberInSurah: Int,
    val globalNumber: Int,
    val arabicText: String,
    val tafsirText: String? = null,
    val tafsirFootnotes: String? = null,
    val tafsirSource: String? = null
)

data class Surah(
    val id: Int,
    val nameArabic: String,
    val revelationTypeArabic: String,
    val ayahCount: Int,
    val subtitleArabic: String,
    val ayahs: List<Ayah>,
    val hasBismillah: Boolean = true
)

data class Reciter(
    val id: String,
    val nameArabic: String,
    val styleArabic: String,
    val sourceAttributionArabic: String,
    val everyAyahFolder: String
) {
    fun ayahAudioUrl(surahId: Int, ayahNumber: Int): String {
        require(surahId in 1..114) { "Surah number must be between 1 and 114." }
        require(ayahNumber in 1..286) { "Ayah number must be between 1 and 286." }
        require(everyAyahFolder.matches(Regex("^[A-Za-z0-9_-]{1,80}$"))) {
            "Invalid EveryAyah recitation folder."
        }
        val s = surahId.toString().padStart(3, '0')
        val a = ayahNumber.toString().padStart(3, '0')
        return "https://everyayah.com/data/$everyAyahFolder/$s$a.mp3"
    }
}

enum class AudioPlaybackStatus(val labelArabic: String) {
    IDLE("جاهز للتلاوة"),
    LOADING("جارٍ تهيئة التلاوة..."),
    PLAYING("يتلو الآن"),
    PAUSED("متوقف مؤقتاً"),
    ERROR("تعذر تشغيل التلاوة")
}

enum class RecitationRepeatMode(val labelArabic: String) {
    NONE("متابعة متسلسلة"),
    REPEAT_AYAH("تكرار الآية"),
    REPEAT_SURAH("تكرار السورة")
}

data class HifzLoopConfig(
    val enabled: Boolean = false,
    val startAyah: Int = 1,
    val endAyah: Int = 3,
    val repeatPerAyah: Int = 3,
    val currentRepeatIndex: Int = 1
)

data class RecitationState(
    val surahId: Int = 1,
    val ayahNumber: Int = 1,
    val status: AudioPlaybackStatus = AudioPlaybackStatus.IDLE,
    val reciter: Reciter? = null,
    val progressFraction: Float = 0f,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RecitationRepeatMode = RecitationRepeatMode.NONE,
    val durationMs: Int = 0,
    val positionMs: Int = 0,
    val statusMessage: String? = null,
    val hifzLoop: HifzLoopConfig = HifzLoopConfig()
)
