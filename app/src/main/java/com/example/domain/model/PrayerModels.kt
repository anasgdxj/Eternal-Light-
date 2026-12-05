package com.example.domain.model

data class CityLocation(
    val id: String,
    val nameArabic: String,
    val countryArabic: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

enum class PrayerCalculationMethod(
    val id: String,
    val nameArabic: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    UMM_AL_QURA(
        id = "umm_al_qura",
        nameArabic = "أم القرى (مكة المكرمة)",
        fajrAngle = 18.5,
        ishaAngle = 0.0,
        ishaMinutesAfterMaghrib = 90
    ),
    MUSLIM_WORLD_LEAGUE(
        id = "mwl",
        nameArabic = "رابطة العالم الإسلامي",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    EGYPTIAN(
        id = "egyptian",
        nameArabic = "الهيئة المصرية العامة",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    KARACHI(
        id = "karachi",
        nameArabic = "جامعة العلوم الإسلامية بكراتشي",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    )
}

enum class PrayerKey(val nameArabic: String, val isObligatory: Boolean = true) {
    FAJR("الفجر"),
    SUNRISE("الشروق", isObligatory = false),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء")
}

data class PrayerTimeEntry(
    val key: PrayerKey,
    val formattedTime: String,
    val hour24: Int,
    val minute: Int,
    val isNext: Boolean = false
)

data class PrayerSchedule(
    val city: CityLocation,
    val hijriDateArabic: String,
    val gregorianDateArabic: String,
    val entries: List<PrayerTimeEntry>,
    val nextPrayer: PrayerTimeEntry?,
    val countdownText: String,
    val intervalProgress: Float,
    val qiblaBearingDegrees: Double,
    val isFromGps: Boolean
)
