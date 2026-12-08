package com.example.domain.model

enum class ReminderKind(
    val id: String,
    val requestCode: Int,
    val titleArabic: String,
    val defaultHour: Int,
    val defaultMinute: Int,
    val targetRoute: String
) {
    CUSTOM_PRAYER(
        id = "custom_prayer",
        requestCode = 1001,
        titleArabic = "تذكير الصلاة اليومي",
        defaultHour = 12,
        defaultMinute = 0,
        targetRoute = "prayer"
    ),
    MORNING_ADHKAR(
        id = "morning_adhkar",
        requestCode = 1002,
        titleArabic = "أذكار الصباح",
        defaultHour = 6,
        defaultMinute = 0,
        targetRoute = "adhkar_morning"
    ),
    EVENING_ADHKAR(
        id = "evening_adhkar",
        requestCode = 1003,
        titleArabic = "أذكار المساء",
        defaultHour = 17,
        defaultMinute = 30,
        targetRoute = "adhkar_evening"
    ),
    DAILY_WIRD(
        id = "daily_wird",
        requestCode = 1004,
        titleArabic = "ورد القرآن والمحاسبة",
        defaultHour = 21,
        defaultMinute = 0,
        targetRoute = "journal"
    )
}

enum class PrayerReminderOffset(val minutesBefore: Int, val labelArabic: String) {
    AT_TIME(0, "عند وقت الأذان"),
    FIVE_MIN_BEFORE(5, "قبل الأذان بـ ٥ دقائق"),
    TEN_MIN_BEFORE(10, "قبل الأذان بـ ١٠ دقائق"),
    FIFTEEN_MIN_BEFORE(15, "قبل الأذان بـ ١٥ دقيقة"),
    THIRTY_MIN_BEFORE(30, "قبل الأذان بـ ٣٠ دقيقة")
}

enum class ReminderTargetDestination(val route: String, val labelArabic: String) {
    PRAYER("prayer", "مواقيت الصلاة"),
    MORNING_ADHKAR("adhkar_morning", "أذكار الصباح"),
    EVENING_ADHKAR("adhkar_evening", "أذكار المساء"),
    QURAN("quran", "المصحف الشريف"),
    DHIKR("dhikr", "مسبحة النور"),
    JOURNAL("journal", "دفتر الأثر");

    companion object {
        fun fromRoute(route: String?): ReminderTargetDestination =
            entries.firstOrNull { it.route == route } ?: DHIKR
    }
}

data class CustomPushReminder(
    val id: String,
    val titleArabic: String,
    val bodyArabic: String,
    val hour24: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val targetRoute: String = ReminderTargetDestination.DHIKR.route
)

data class ScheduledReminderConfig(
    val kind: ReminderKind,
    val enabled: Boolean,
    val hour24: Int,
    val minute: Int,
    val customMessage: String = ""
)

data class ReminderSettingsState(
    val customPrayerEnabled: Boolean = false,
    val customPrayerHour: Int = ReminderKind.CUSTOM_PRAYER.defaultHour,
    val customPrayerMinute: Int = ReminderKind.CUSTOM_PRAYER.defaultMinute,
    val customPrayerMessage: String = "",

    val morningAdhkarEnabled: Boolean = false,
    val morningAdhkarHour: Int = ReminderKind.MORNING_ADHKAR.defaultHour,
    val morningAdhkarMinute: Int = ReminderKind.MORNING_ADHKAR.defaultMinute,
    val morningAdhkarMessage: String = "",

    val eveningAdhkarEnabled: Boolean = false,
    val eveningAdhkarHour: Int = ReminderKind.EVENING_ADHKAR.defaultHour,
    val eveningAdhkarMinute: Int = ReminderKind.EVENING_ADHKAR.defaultMinute,
    val eveningAdhkarMessage: String = "",

    val dailyWirdEnabled: Boolean = false,
    val dailyWirdHour: Int = ReminderKind.DAILY_WIRD.defaultHour,
    val dailyWirdMinute: Int = ReminderKind.DAILY_WIRD.defaultMinute,
    val dailyWirdMessage: String = "",

    val enabledAutoPrayers: Set<PrayerKey> = emptySet(),
    val prayerOffset: PrayerReminderOffset = PrayerReminderOffset.AT_TIME,
    val customPushReminders: List<CustomPushReminder> = emptyList()
) {
    fun customConfigs(): List<ScheduledReminderConfig> = listOf(
        ScheduledReminderConfig(
            kind = ReminderKind.CUSTOM_PRAYER,
            enabled = customPrayerEnabled,
            hour24 = customPrayerHour,
            minute = customPrayerMinute,
            customMessage = customPrayerMessage
        ),
        ScheduledReminderConfig(
            kind = ReminderKind.MORNING_ADHKAR,
            enabled = morningAdhkarEnabled,
            hour24 = morningAdhkarHour,
            minute = morningAdhkarMinute,
            customMessage = morningAdhkarMessage
        ),
        ScheduledReminderConfig(
            kind = ReminderKind.EVENING_ADHKAR,
            enabled = eveningAdhkarEnabled,
            hour24 = eveningAdhkarHour,
            minute = eveningAdhkarMinute,
            customMessage = eveningAdhkarMessage
        ),
        ScheduledReminderConfig(
            kind = ReminderKind.DAILY_WIRD,
            enabled = dailyWirdEnabled,
            hour24 = dailyWirdHour,
            minute = dailyWirdMinute,
            customMessage = dailyWirdMessage
        )
    )

    val activeCount: Int
        get() = customConfigs().count { it.enabled } +
            enabledAutoPrayers.size +
            customPushReminders.count { it.enabled }
}
