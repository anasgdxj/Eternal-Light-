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
        targetRoute = "dhikr"
    ),
    EVENING_ADHKAR(
        id = "evening_adhkar",
        requestCode = 1003,
        titleArabic = "أذكار المساء",
        defaultHour = 17,
        defaultMinute = 30,
        targetRoute = "dhikr"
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
    TEN_MIN_BEFORE(10, "قبل الأذان بـ ١٠ دقائق"),
    FIFTEEN_MIN_BEFORE(15, "قبل الأذان بـ ١٥ دقيقة")
}

data class ScheduledReminderConfig(
    val kind: ReminderKind,
    val enabled: Boolean,
    val hour24: Int,
    val minute: Int
)

data class ReminderSettingsState(
    val customPrayerEnabled: Boolean = false,
    val customPrayerHour: Int = ReminderKind.CUSTOM_PRAYER.defaultHour,
    val customPrayerMinute: Int = ReminderKind.CUSTOM_PRAYER.defaultMinute,

    val morningAdhkarEnabled: Boolean = false,
    val morningAdhkarHour: Int = ReminderKind.MORNING_ADHKAR.defaultHour,
    val morningAdhkarMinute: Int = ReminderKind.MORNING_ADHKAR.defaultMinute,

    val eveningAdhkarEnabled: Boolean = false,
    val eveningAdhkarHour: Int = ReminderKind.EVENING_ADHKAR.defaultHour,
    val eveningAdhkarMinute: Int = ReminderKind.EVENING_ADHKAR.defaultMinute,

    val dailyWirdEnabled: Boolean = false,
    val dailyWirdHour: Int = ReminderKind.DAILY_WIRD.defaultHour,
    val dailyWirdMinute: Int = ReminderKind.DAILY_WIRD.defaultMinute,

    val enabledAutoPrayers: Set<PrayerKey> = emptySet(),
    val prayerOffset: PrayerReminderOffset = PrayerReminderOffset.AT_TIME
) {
    fun customConfigs(): List<ScheduledReminderConfig> = listOf(
        ScheduledReminderConfig(ReminderKind.CUSTOM_PRAYER, customPrayerEnabled, customPrayerHour, customPrayerMinute),
        ScheduledReminderConfig(ReminderKind.MORNING_ADHKAR, morningAdhkarEnabled, morningAdhkarHour, morningAdhkarMinute),
        ScheduledReminderConfig(ReminderKind.EVENING_ADHKAR, eveningAdhkarEnabled, eveningAdhkarHour, eveningAdhkarMinute),
        ScheduledReminderConfig(ReminderKind.DAILY_WIRD, dailyWirdEnabled, dailyWirdHour, dailyWirdMinute)
    )

    val activeCount: Int
        get() = customConfigs().count { it.enabled } + enabledAutoPrayers.size
}
