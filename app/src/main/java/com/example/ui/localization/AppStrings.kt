package com.example.ui.localization

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.domain.engine.AmbientSoundscape
import com.example.domain.engine.LunarPhaseKind
import com.example.domain.icons.NoorAppIconStyle
import com.example.domain.model.CityLocation
import com.example.domain.model.DhikrCategory
import com.example.domain.model.HadithGrade
import com.example.domain.model.KnowledgeCategory
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerReminderOffset
import com.example.domain.model.ReflectionMood
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderTargetDestination
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.NoorSkyMood
import com.example.ui.theme.NoorUiFont

enum class AppLanguage(
    val code: String,
    val displayLabel: String,
    val isRtl: Boolean
) {
    AR(code = "ar", displayLabel = "العربية", isRtl = true),
    EN(code = "en", displayLabel = "English", isRtl = false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AR
    }
}

@Immutable
data class AppStrings(
    val language: AppLanguage,
    val appName: String,
    val appTagline: String,
    val enterSanctuary: String,
    val back: String,
    val close: String,
    val retry: String,
    val save: String,
    val cancel: String,
    val reset: String,
    val loadingDefault: String,
    val emptyDefault: String,
    val errorDefault: String,

    // Destinations & Tabs
    val navPortal: String,
    val navQuran: String,
    val navPrayer: String,
    val navDhikr: String,
    val navKnowledge: String,
    val navJournal: String,
    val realmsDrawerTitle: String,
    val openNavigationMenu: String,
    val closeNavigationMenu: String,

    // Portal / Home
    val settingsLabel: String,
    val settingsUpdateAvailableDesc: String,
    val remindersLabel: String,
    val activeRemindersCountSuffix: String,
    val quietSoundLabel: String,
    val cycleSoundLabel: String,
    val searchPlaceholderPortal: String,
    val nextPrayerLabel: String,
    val adhanTimeLabel: String,
    val continueReadingLabel: String,
    val startReadingLabel: String,
    val tasbihNowLabel: String,
    val realmsSectionTitle: String,
    val mushafCardTitle: String,
    val mushafCardSubtitle: String,
    val knowledgeCardTitle: String,
    val knowledgeCardSubtitle: String,
    val journalCardTitle: String,
    val streakLabel: String,
    val totalTasbihLabel: String,
    val dayUnit: String,
    val ayahWord: String,
    val juzWord: String,

    // Settings Screen
    val settingsTitle: String,
    val settingsSubtitle: String,
    val sectionLanguage: String,
    val languageDescription: String,
    val sectionAppearance: String,
    val darkModeTitle: String,
    val darkModeSubtitleDark: String,
    val darkModeSubtitleLight: String,
    val darkModeSubtitleAuto: String,
    val followTimeOfDayTitle: String,
    val textSizeTitle: String,
    val textSizeSmall: String,
    val textSizeDefault: String,
    val textSizeLarge: String,
    val textSizeExtraLarge: String,
    val primaryFontTitle: String,
    val primaryFontSubtitle: String,
    val appearanceAdvancedRow: String,
    val moreFontsTitle: String,
    val appIconTitle: String,
    val appIconChangedPrefix: String,
    val sectionReadingDhikr: String,
    val connectedMushafTitle: String,
    val connectedMushafSubtitle: String,
    val mushafPaperModeTitle: String,
    val mushafPaperModeSubtitle: String,
    val tasbihHapticsTitle: String,
    val tasbihHapticsSubtitle: String,
    val sectionNotificationsSound: String,
    val remindersRowTitle: String,
    val remindersRowActiveFormat: String,
    val remindersRowNone: String,
    val quietAmbientTitle: String,
    val quietAmbientSubtitleOn: String,
    val quietAmbientSubtitleOff: String,
    val cycleAmbientButton: String,
    val sectionAbout: String,
    val versionBuildTitle: String,
    val privacyPolicyTitle: String,
    val shareAppTitle: String,
    val shareAppSubtitle: String,
    val officialWebsiteTitle: String,
    val developerTitle: String,
    val developerName: String,
    val developerDuaBannerTitle: String,
    val developerDuaAmeenCountPrefix: String,
    val developerDuaSayAmeen: String,
    val sectionAdvanced: String,
    val advancedSummaryHint: String,
    val backupRestoreTitle: String,
    val backupRestoreSubtitle: String,
    val exportBackupButton: String,
    val importBackupButton: String,
    val backupLoadingMessage: String,
    val backupExportSuccess: String,
    val backupExportError: String,
    val backupImportErrorFallback: String,
    val mushafFontSizeTitle: String,
    val mushafFontPreviewVerse: String,
    val updatesTitle: String,
    val updateCheckingMessage: String,
    val updateIdleMessage: String,
    val updateUpToDateMessage: String,
    val updateAvailablePrefix: String,
    val updateMandatoryNotice: String,
    val updateShaNotice: String,
    val updateCheckNowButton: String,
    val updateDownloadButton: String,
    val updateInstallButton: String,
    val updatePermissionButton: String,
    val updateBrowserButton: String,
    val updatePermissionHint: String,
    val updateInstallFailedHint: String,
    val updateBadgeDownloading: String,
    val updateBadgeChecking: String,
    val updateBadgeReady: String,
    val updateBadgeAvailable: String,
    val updateBadgeUpToDate: String,
    val updateBadgeOffline: String,
    val updateBadgeAuto: String,
    val telemetryTitle: String,
    val telemetrySubtitle: String,
    val followChannelsHint: String,
    val channelInstagram: String,
    val channelYoutube: String,
    val channelTelegram: String,

    // Prayer & Lunar
    val prayerHubTitle: String,
    val prayerHubSubtitle: String,
    val prayerTabTimes: String,
    val prayerTabLunar: String,
    val qiblaDirectionLabel: String,
    val useGpsButton: String,
    val selectCityTitle: String,
    val calculationMethodTitle: String,
    val lunarIlluminationLabel: String,
    val sunnahFastingReminderBtn: String,
    val sunnahFastingScheduledLabel: String,

    // Quran & Reader
    val quranHubTitle: String,
    val quranSearchPlaceholder: String,
    val quranFilterAll: String,
    val quranFilterJuz: String,
    val quranFilterFavorites: String,
    val quranFilterRecitations: String,
    val quranLoadingText: String,
    val quranErrorTitle: String,
    val quranEmptySearch: String,
    val tafsirLabel: String,
    val tafsirLoadingText: String,
    val tafsirErrorFallback: String,
    val bookmarkLabel: String,
    val copyLabel: String,
    val shareLabel: String,
    val playLabel: String,
    val pauseLabel: String,
    val ayahLabel: String,
    val prevSurahLabel: String,
    val nextSurahLabel: String,

    // Dhikr & Adhkar & Mihrab & Overlay
    val dhikrHubTitle: String,
    val dhikrTabTasbih: String,
    val dhikrTabAdhkar: String,
    val dhikrTabOverlay: String,
    val dhikrTabMihrab: String,
    val tapToTasbih: String,
    val targetLabel: String,
    val lifetimeLabel: String,

    // Knowledge & Asma
    val knowledgeHubTitle: String,
    val knowledgeHubSubtitle: String,
    val knowledgeTabHadith: String,
    val knowledgeTabAsma: String,
    val knowledgeSavedChip: String,
    val knowledgeSearchPlaceholder: String,
    val knowledgeEmptySearch: String,
    val asmaSearchPlaceholder: String,
    val asmaEmptySearch: String,

    // Journal & Khatmah
    val journalHubTitle: String,
    val journalTabWird: String,
    val journalTabKhatmah: String,
    val dailyWirdTitle: String,
    val streakDaysTitle: String,
    val khatmahOrbitTitle: String,
    val newReflectionButton: String,
    val journalEmptyTitle: String,
    val journalEmptyBody: String,
    val saveReflectionButton: String,
    val khatmahPlanTitle: String,
    val khatmahReadNowButton: String,

    // Reminders Sheet
    val remindersSheetTitle: String,
    val autoPrayerAlertsTitle: String,
    val reminderOffsetTitle: String,
    val scheduledRemindersTitle: String,
    val customAlertsTitle: String,
    val addCustomAlertButton: String,
    val sendTestAlertButton: String,
    val exactAlarmNotice: String,
    val openExactAlarmSettings: String,
    val noCustomAlertsEmpty: String,

    // Noor Al-Abad Plus Membership
    val plusBrandTitle: String,
    val plusSettingsTitle: String,
    val plusSettingsSubtitleFree: String,
    val plusSettingsSubtitleActive: String,
    val plusStatusFreeBadge: String,
    val plusStatusActiveBadge: String,
    val plusStatusExpiredBadge: String,
    val plusStatusRevokedBadge: String,
    val plusStatusDisabledBadge: String,
    val plusAuthSectionTitle: String,
    val plusAuthSignInTab: String,
    val plusAuthSignUpTab: String,
    val plusAuthEmailLabel: String,
    val plusAuthPasswordLabel: String,
    val plusAuthNameLabel: String,
    val plusAuthSignInButton: String,
    val plusAuthSignUpButton: String,
    val plusAuthForgotPasswordButton: String,
    val plusAuthSignOutButton: String,
    val plusRefreshStatusButton: String,
    val plusCloudSyncTitle: String,
    val plusCloudSyncSubtitle: String,
    val plusUploadSyncButton: String,
    val plusRestoreSyncButton: String,
    val plusFreeGuaranteeTitle: String,
    val plusFreeGuaranteeBody: String,
    val plusPlansTitle: String,
    val plusUpgradeNowCta: String
) {
    fun prayerName(key: PrayerKey): String = if (language == AppLanguage.AR) key.nameArabic else when (key) {
        PrayerKey.FAJR -> "Fajr"
        PrayerKey.SUNRISE -> "Sunrise"
        PrayerKey.DHUHR -> "Dhuhr"
        PrayerKey.ASR -> "Asr"
        PrayerKey.MAGHRIB -> "Maghrib"
        PrayerKey.ISHA -> "Isha"
    }

    fun calcMethod(method: PrayerCalculationMethod): String =
        if (language == AppLanguage.AR) method.nameArabic else when (method) {
            PrayerCalculationMethod.UMM_AL_QURA -> "Umm Al-Qura (Makkah)"
            PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE -> "Muslim World League"
            PrayerCalculationMethod.EGYPTIAN -> "Egyptian General Authority"
            PrayerCalculationMethod.KARACHI -> "University of Islamic Sciences, Karachi"
        }

    fun lightingModeLabel(mode: NoorLightingMode): String =
        if (language == AppLanguage.AR) mode.arabicLabel else when (mode) {
            NoorLightingMode.SACRED_NIGHT -> "Dark Mode"
            NoorLightingMode.MORNING_LIGHT -> "Light Mode"
            NoorLightingMode.AUTO_TIME -> "Auto (Time)"
        }

    fun skyMoodLabel(mood: NoorSkyMood): String =
        if (language == AppLanguage.AR) mood.arabicLabel else when (mood) {
            NoorSkyMood.FAJR_DAWN -> "Fajr Dawn"
            NoorSkyMood.MORNING_LIGHT -> "Morning Light"
            NoorSkyMood.ASR_AMBER -> "Warm Asr"
            NoorSkyMood.MAGHRIB_DUSK -> "Maghrib Dusk"
            NoorSkyMood.SACRED_NIGHT -> "Sacred Night"
        }

    fun fontLabel(font: NoorUiFont): String =
        if (language == AppLanguage.AR) font.labelArabic else when (font) {
            NoorUiFont.CAIRO -> "Cairo"
            NoorUiFont.TAJAWAL -> "Tajawal"
            NoorUiFont.ALMARAI -> "Almarai"
            NoorUiFont.IBM_PLEX -> "IBM Plex Sans Arabic"
            NoorUiFont.NOTO_NASKH -> "Noto Naskh Arabic"
        }

    fun fontDescription(font: NoorUiFont): String =
        if (language == AppLanguage.AR) font.descriptionArabic else when (font) {
            NoorUiFont.CAIRO -> "Clear geometric sans for daily reading"
            NoorUiFont.TAJAWAL -> "Light modern sans for headings"
            NoorUiFont.ALMARAI -> "Comfortable, crisp letterforms"
            NoorUiFont.IBM_PLEX -> "Structured editorial interface font"
            NoorUiFont.NOTO_NASKH -> "Classic calligraphic body style"
        }

    fun soundscapeTitle(scape: AmbientSoundscape): String =
        if (language == AppLanguage.AR) scape.titleArabic else when (scape) {
            AmbientSoundscape.DAWN_BREEZE -> "Dawn Breeze"
            AmbientSoundscape.TRANQUIL_WATER -> "Tranquil Water"
            AmbientSoundscape.SACRED_HARMONIC -> "Quiet Harmonic"
        }

    fun soundscapeSubtitle(scape: AmbientSoundscape): String =
        if (language == AppLanguage.AR) scape.subtitleArabic else when (scape) {
            AmbientSoundscape.DAWN_BREEZE -> "Gentle air breeze"
            AmbientSoundscape.TRANQUIL_WATER -> "Soft flowing water"
            AmbientSoundscape.SACRED_HARMONIC -> "Low ambient resonance"
        }

    fun iconTitle(style: NoorAppIconStyle): String =
        if (language == AppLanguage.AR) style.titleArabic else when (style) {
            NoorAppIconStyle.MISHKAT_EMERALD -> "Noor Mihrab"
            NoorAppIconStyle.CELESTIAL_NIGHT -> "Sacred Night"
            NoorAppIconStyle.SACRED_STAR -> "Eight-Point Star"
        }

    fun iconSubtitle(style: NoorAppIconStyle): String =
        if (language == AppLanguage.AR) style.subtitleArabic else when (style) {
            NoorAppIconStyle.MISHKAT_EMERALD -> "Classic arch emblem"
            NoorAppIconStyle.CELESTIAL_NIGHT -> "Crescent & Mushaf"
            NoorAppIconStyle.SACRED_STAR -> "Rub' al-Hizb geometry"
        }

    fun dhikrCategoryLabel(category: DhikrCategory): String =
        if (language == AppLanguage.AR) category.titleArabic else when (category) {
            DhikrCategory.TASBIH -> "Tasbih & Praise"
            DhikrCategory.MORNING -> "Morning Adhkar"
            DhikrCategory.EVENING -> "Evening Adhkar"
            DhikrCategory.MORNING_EVENING -> "Morning & Evening"
            DhikrCategory.PRAYER -> "After Prayer"
            DhikrCategory.SLEEP -> "Before Sleep"
            DhikrCategory.ISTIGHFAR -> "Istighfar & Salawat"
            DhikrCategory.DUA -> "Supplications"
        }

    fun knowledgeCategoryLabel(category: KnowledgeCategory): String =
        if (language == AppLanguage.AR) category.titleArabic else when (category) {
            KnowledgeCategory.ALL -> "All"
            KnowledgeCategory.HADITH -> "Prophetic Hadith"
            KnowledgeCategory.MANNERS -> "Manners & Ethics"
            KnowledgeCategory.AQIDAH -> "Faith & Purification"
            KnowledgeCategory.SEERAH -> "Seerah & Guidance"
        }

    fun hadithGradeLabel(grade: HadithGrade): String =
        if (language == AppLanguage.AR) grade.labelArabic else when (grade) {
            HadithGrade.MUTTAFAQ_ALAYH -> "Muttafaq Alayh"
            HadithGrade.SAHIH -> "Sahih"
            HadithGrade.HASAN -> "Hasan"
        }

    fun reflectionMoodLabel(mood: ReflectionMood): String =
        if (language == AppLanguage.AR) mood.labelArabic else when (mood) {
            ReflectionMood.SERENITY -> "Serenity"
            ReflectionMood.GRATITUDE -> "Gratitude"
            ReflectionMood.CONTEMPLATION -> "Reflection"
            ReflectionMood.DUA -> "Dua"
            ReflectionMood.RESOLVE -> "Resolve"
        }

    fun reminderKindTitle(kind: ReminderKind): String =
        if (language == AppLanguage.AR) kind.titleArabic else when (kind) {
            ReminderKind.CUSTOM_PRAYER -> "Daily Prayer Reminder"
            ReminderKind.MORNING_ADHKAR -> "Morning Adhkar"
            ReminderKind.EVENING_ADHKAR -> "Evening Adhkar"
            ReminderKind.DAILY_WIRD -> "Quran Wird & Reflection"
        }

    fun reminderOffsetLabel(offset: PrayerReminderOffset): String =
        if (language == AppLanguage.AR) offset.labelArabic else when (offset) {
            PrayerReminderOffset.AT_TIME -> "At Adhan time"
            PrayerReminderOffset.FIVE_MIN_BEFORE -> "5 min before"
            PrayerReminderOffset.TEN_MIN_BEFORE -> "10 min before"
            PrayerReminderOffset.FIFTEEN_MIN_BEFORE -> "15 min before"
            PrayerReminderOffset.THIRTY_MIN_BEFORE -> "30 min before"
        }

    fun reminderDestLabel(dest: ReminderTargetDestination): String =
        if (language == AppLanguage.AR) dest.labelArabic else when (dest) {
            ReminderTargetDestination.PRAYER -> "Prayer Times"
            ReminderTargetDestination.MORNING_ADHKAR -> "Morning Adhkar"
            ReminderTargetDestination.EVENING_ADHKAR -> "Evening Adhkar"
            ReminderTargetDestination.QURAN -> "Noble Quran"
            ReminderTargetDestination.DHIKR -> "Dhikr Counter"
            ReminderTargetDestination.JOURNAL -> "Wird Journal"
        }

    fun cityName(city: CityLocation): String =
        if (language == AppLanguage.AR) city.nameArabic else when (city.id) {
            "gps" -> "Current Location"
            "makkah" -> "Makkah"
            "madinah" -> "Madinah"
            "riyadh" -> "Riyadh"
            "cairo" -> "Cairo"
            "quds" -> "Jerusalem"
            "amman" -> "Amman"
            "damascus" -> "Damascus"
            "baghdad" -> "Baghdad"
            "dubai" -> "Dubai"
            "doha" -> "Doha"
            "kuwait" -> "Kuwait City"
            "muscat" -> "Muscat"
            "rabat" -> "Rabat"
            "tunis" -> "Tunis"
            "algiers" -> "Algiers"
            "khartoum" -> "Khartoum"
            "istanbul" -> "Istanbul"
            "london" -> "London"
            else -> city.nameArabic
        }

    fun cityCountry(city: CityLocation): String =
        if (language == AppLanguage.AR) city.countryArabic else when (city.id) {
            "gps" -> "Automatic GPS"
            "makkah", "madinah", "riyadh" -> "Saudi Arabia"
            "cairo" -> "Egypt"
            "quds" -> "Palestine"
            "amman" -> "Jordan"
            "damascus" -> "Syria"
            "baghdad" -> "Iraq"
            "dubai" -> "UAE"
            "doha" -> "Qatar"
            "kuwait" -> "Kuwait"
            "muscat" -> "Oman"
            "rabat" -> "Morocco"
            "tunis" -> "Tunisia"
            "algiers" -> "Algeria"
            "khartoum" -> "Sudan"
            "istanbul" -> "Turkey"
            "london" -> "United Kingdom"
            else -> city.countryArabic
        }

    fun lunarPhaseLabel(phase: LunarPhaseKind): String =
        if (language == AppLanguage.AR) phase.labelArabic else when (phase) {
            LunarPhaseKind.NEW_MOON -> "New Moon"
            LunarPhaseKind.WAXING_CRESCENT -> "Waxing Crescent"
            LunarPhaseKind.FIRST_QUARTER -> "First Quarter"
            LunarPhaseKind.WAXING_GIBBOUS -> "Waxing Gibbous"
            LunarPhaseKind.FULL_MOON -> "Full Moon"
            LunarPhaseKind.WANING_GIBBOUS -> "Waning Gibbous"
            LunarPhaseKind.LAST_QUARTER -> "Last Quarter"
            LunarPhaseKind.WANING_CRESCENT -> "Waning Crescent"
        }

    fun lunarPhaseReflection(phase: LunarPhaseKind): String =
        if (language == AppLanguage.AR) phase.reflectionArabic else when (phase) {
            LunarPhaseKind.NEW_MOON -> "A new lunar month and renewed intention"
            LunarPhaseKind.WAXING_CRESCENT -> "A gentle crescent signaling growth and light"
            LunarPhaseKind.FIRST_QUARTER -> "Steadfastness halfway toward the bright nights"
            LunarPhaseKind.WAXING_GIBBOUS -> "Approaching the blessed White Days (13–15)"
            LunarPhaseKind.FULL_MOON -> "Peak illumination in the heart of the White Days"
            LunarPhaseKind.WANING_GIBBOUS -> "Quiet gratitude and steady remembrance"
            LunarPhaseKind.LAST_QUARTER -> "Calm reflection through the closing days"
            LunarPhaseKind.WANING_CRESCENT -> "Preparing for a new month with istighfar"
        }

    fun timeOfDayGreeting(hour24: Int): String = if (language == AppLanguage.AR) {
        when (hour24) {
            in 4..6 -> "سكينة الفجر والإشراق"
            in 7..11 -> "ضحى النور والبركة"
            in 12..15 -> "طمأنينة الظهيرة"
            in 16..18 -> "نسائم العصر والغروب"
            else -> "خلوة الليل القدسي"
        }
    } else {
        when (hour24) {
            in 4..6 -> "Dawn Serenity"
            in 7..11 -> "Morning Light"
            in 12..15 -> "Midday Stillness"
            in 16..18 -> "Evening Glow"
            else -> "Night Sanctuary"
        }
    }
}

val ArabicStrings = AppStrings(
    language = AppLanguage.AR,
    appName = "نُور الأَبَد",
    appTagline = "رفيق القرآن الكريم والأذكار ومواقيت الصلاة",
    enterSanctuary = "الدخول إلى السكينة",
    back = "رجوع",
    close = "إغلاق",
    retry = "إعادة المحاولة",
    save = "حفظ",
    cancel = "إلغاء",
    reset = "تصفير",
    loadingDefault = "جارٍ التحميل…",
    emptyDefault = "لا توجد عناصر حالياً.",
    errorDefault = "حدث خطأ غير متوقع.",

    navPortal = "الرئيسية",
    navQuran = "المصحف",
    navPrayer = "المواقيت",
    navDhikr = "الذكر",
    navKnowledge = "المعرفة",
    navJournal = "الأثر",
    realmsDrawerTitle = "التنقل في نُور الأَبَد",
    openNavigationMenu = "فتح قائمة التنقل",
    closeNavigationMenu = "إغلاق قائمة التنقل",

    settingsLabel = "الإعدادات",
    settingsUpdateAvailableDesc = "الإعدادات — يتوفر تحديث جديد",
    remindersLabel = "التنبيهات",
    activeRemindersCountSuffix = "مفعّل",
    quietSoundLabel = "صوت هادئ",
    cycleSoundLabel = "تبديل",
    searchPlaceholderPortal = "ابحث في القرآن، الأذكار، الأحاديث والأسماء…",
    nextPrayerLabel = "الصلاة القادمة",
    adhanTimeLabel = "موعد الأذان",
    continueReadingLabel = "متابعة التلاوة",
    startReadingLabel = "ابدأ التلاوة",
    tasbihNowLabel = "سبّح الآن",
    realmsSectionTitle = "مسارات العبادة اليومية",
    mushafCardTitle = "المصحف الشريف",
    mushafCardSubtitle = "١١٤ سورة بالتفسير والتلاوة",
    knowledgeCardTitle = "منارة العلم",
    knowledgeCardSubtitle = "الأحاديث الموثقة والأسماء الحسنى",
    journalCardTitle = "دفتر الأثر والورد اليومي",
    streakLabel = "سلسلة المداومة",
    totalTasbihLabel = "التسبيح الكلي",
    dayUnit = "يوم",
    ayahWord = "آية",
    juzWord = "الجزء",

    settingsTitle = "الإعدادات",
    settingsSubtitle = "اللغة، المظهر، القراءة والتنبيهات",
    sectionLanguage = "اللغة",
    languageDescription = "اختر لغة واجهة التطبيق",
    sectionAppearance = "المظهر والخط",
    darkModeTitle = "الوضع الداكن",
    darkModeSubtitleDark = "خلفية فحمية هادئة مريحة للعين",
    darkModeSubtitleLight = "خلفية فاتحة نظيفة وواضحة",
    darkModeSubtitleAuto = "يتبدّل تلقائياً حسب وقت اليوم",
    followTimeOfDayTitle = "تبديل تلقائي حسب الوقت",
    textSizeTitle = "حجم نص الواجهة",
    textSizeSmall = "صغير",
    textSizeDefault = "افتراضي",
    textSizeLarge = "كبير",
    textSizeExtraLarge = "أكبر",
    primaryFontTitle = "الخط الرئيسي",
    primaryFontSubtitle = "IBM Plex Sans Arabic",
    appearanceAdvancedRow = "متقدم: خطوط أخرى وأيقونة التطبيق",
    moreFontsTitle = "خطوط الواجهة",
    appIconTitle = "أيقونة التطبيق",
    appIconChangedPrefix = "تم تغيير أيقونة التطبيق إلى",
    sectionReadingDhikr = "القراءة والذكر",
    connectedMushafTitle = "وضع المصحف المتصل",
    connectedMushafSubtitle = "عرض الآيات متتابعة كصفحة مصحف واحدة",
    mushafPaperModeTitle = "ورق المصحف الدافئ",
    mushafPaperModeSubtitle = "خلفية دافئة مريحة للتلاوة الطويلة",
    tasbihHapticsTitle = "الاهتزاز الذكي للتسبيح",
    tasbihHapticsSubtitle = "نبضة خفيفة عند كل تسبيحة وإتمام الدور",
    sectionNotificationsSound = "التنبيهات والصوت",
    remindersRowTitle = "التنبيهات المجدولة",
    remindersRowActiveFormat = "مفعّلة",
    remindersRowNone = "لا توجد تنبيهات مفعّلة",
    quietAmbientTitle = "الصوت الهادئ المحيطي",
    quietAmbientSubtitleOn = "يعمل حالياً",
    quietAmbientSubtitleOff = "مكتوم",
    cycleAmbientButton = "تغيير المشهد",
    sectionAbout = "عن التطبيق",
    versionBuildTitle = "الإصدار والبناء",
    privacyPolicyTitle = "سياسة الخصوصية",
    shareAppTitle = "مشاركة التطبيق",
    shareAppSubtitle = "إرسال رابط نُور الأَبَد الرسمي",
    officialWebsiteTitle = "الموقع الرسمي",
    developerTitle = "المطوّر",
    developerName = "أنس الشيخ (anasgdxj)",
    developerDuaBannerTitle = "نافذة الدعاء اليومية",
    developerDuaAmeenCountPrefix = "آمين",
    developerDuaSayAmeen = "تأمين",
    sectionAdvanced = "إعدادات متقدمة",
    advancedSummaryHint = "النسخ الاحتياطي، خط المصحف، والتحديثات",
    backupRestoreTitle = "النسخ الاحتياطي والاستعادة",
    backupRestoreSubtitle = "تصدير أو استيراد الخواطر، العلامات، والختمة بصيغة JSON",
    exportBackupButton = "تصدير نسخة",
    importBackupButton = "استعادة نسخة",
    backupLoadingMessage = "جارٍ معالجة النسخة الاحتياطية…",
    backupExportSuccess = "تم حفظ النسخة الاحتياطية بنجاح.",
    backupExportError = "تعذر تصدير النسخة الاحتياطية.",
    backupImportErrorFallback = "تعذر استعادة الملف المختار.",
    mushafFontSizeTitle = "حجم خط المصحف",
    mushafFontPreviewVerse = "﴿بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ • أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
    updatesTitle = "تحديثات التطبيق",
    updateCheckingMessage = "يجري التحقق من وجود تحديث موقّع…",
    updateIdleMessage = "تحقق من أحدث إصدار رسمي عبر القناة الآمنة.",
    updateUpToDateMessage = "أنت تستخدم أحدث إصدار متاح من نُور الأَبَد.",
    updateAvailablePrefix = "يتوفر إصدار جديد",
    updateMandatoryNotice = "تحديث مهم لضمان استقرار التطبيق وأمانه.",
    updateShaNotice = "يتم التحقق من بصمة SHA-256 تلقائياً قبل التثبيت.",
    updateCheckNowButton = "التحقق من التحديثات",
    updateDownloadButton = "تنزيل التحديث",
    updateInstallButton = "تثبيت التحديث",
    updatePermissionButton = "السماح بتثبيت التحديثات",
    updateBrowserButton = "التنزيل عبر المتصفح",
    updatePermissionHint = "امنح صلاحية التثبيت لهذا التطبيق من إعدادات النظام للمتابعة.",
    updateInstallFailedHint = "تعذر فتح المثبّت مباشرة. يمكنك التنزيل من الموقع الرسمي.",
    updateBadgeDownloading = "جارٍ التنزيل",
    updateBadgeChecking = "جارٍ الفحص",
    updateBadgeReady = "جاهز للتثبيت",
    updateBadgeAvailable = "تحديث متاح",
    updateBadgeUpToDate = "محدّث",
    updateBadgeOffline = "تعذر الاتصال",
    updateBadgeAuto = "آمن وموقّع",
    telemetryTitle = "إحصائيات الاستخدام المجهولة",
    telemetrySubtitle = "اختياري بالكامل — يساعد على تحسين استقرار التطبيق دون جمع أي بيانات شخصية",
    followChannelsHint = "قنوات المطوّر",
    channelInstagram = "إنستغرام",
    channelYoutube = "يوتيوب",
    channelTelegram = "تيليغرام",

    prayerHubTitle = "مواقيت الصلاة والقبلة",
    prayerHubSubtitle = "أوقات الصلاة الدقيقة، البوصلة، ومنازل القمر",
    prayerTabTimes = "المواقيت والقبلة",
    prayerTabLunar = "التقويم الهجري",
    qiblaDirectionLabel = "اتجاه القبلة",
    useGpsButton = "تحديد الموقع تلقائياً",
    selectCityTitle = "اختيار المدينة",
    calculationMethodTitle = "طريقة الحساب",
    lunarIlluminationLabel = "نسبة الإضاءة",
    sunnahFastingReminderBtn = "تذكير صيام السنّة والأيام البيض",
    sunnahFastingScheduledLabel = "تم تفعيل تذكير صيام السنّة",

    quranHubTitle = "المصحف الشريف",
    quranSearchPlaceholder = "ابحث عن سورة أو آية…",
    quranFilterAll = "السور",
    quranFilterJuz = "الأجزاء",
    quranFilterFavorites = "المفضلة",
    quranFilterRecitations = "التلاوات",
    quranLoadingText = "جارٍ تحميل المصحف الشريف…",
    quranErrorTitle = "تعذر تحميل المصحف",
    quranEmptySearch = "لا توجد نتائج مطابقة لبحثك.",
    tafsirLabel = "التفسير",
    tafsirLoadingText = "جارٍ تحميل التفسير…",
    tafsirErrorFallback = "تعذر تحميل التفسير حالياً.",
    bookmarkLabel = "حفظ",
    copyLabel = "نسخ",
    shareLabel = "مشاركة",
    playLabel = "تلاوة",
    pauseLabel = "إيقاف",
    ayahLabel = "آية",
    prevSurahLabel = "السورة السابقة",
    nextSurahLabel = "السورة التالية",

    dhikrHubTitle = "الذكر والسكينة",
    dhikrTabTasbih = "المسبحة",
    dhikrTabAdhkar = "الأذكار",
    dhikrTabOverlay = "الذكر العائم",
    dhikrTabMihrab = "المحراب",
    tapToTasbih = "انقر للتسبيح",
    targetLabel = "الهدف",
    lifetimeLabel = "الإجمالي",

    knowledgeHubTitle = "منارة العلم",
    knowledgeHubSubtitle = "أحاديث موثقة بالتخريج وأسماء الله الحسنى",
    knowledgeTabHadith = "الحديث والآداب",
    knowledgeTabAsma = "أسماء الله الحسنى",
    knowledgeSavedChip = "المحفوظة",
    knowledgeSearchPlaceholder = "ابحث في الأحاديث أو المصادر…",
    knowledgeEmptySearch = "لا توجد نصوص مطابقة لبحثك.",
    asmaSearchPlaceholder = "ابحث بالاسم أو المعنى…",
    asmaEmptySearch = "لا توجد أسماء مطابقة للبحث.",

    journalHubTitle = "دفتر الأثر والختمة",
    journalTabWird = "الورد والخواطر",
    journalTabKhatmah = "مدار الختمة",
    dailyWirdTitle = "ورد اليوم",
    streakDaysTitle = "أيام المواظبة",
    khatmahOrbitTitle = "مدار الختمة",
    newReflectionButton = "خاطرة جديدة",
    journalEmptyTitle = "دفتر خواطرك بانتظار أول أثر",
    journalEmptyBody = "دوّن آيةً لامست قلبك، أو دعاءً، أو نعمةً تستحق الشكر اليوم.",
    saveReflectionButton = "حفظ الخاطرة",
    khatmahPlanTitle = "خطة الختمة",
    khatmahReadNowButton = "اقرأ الآن",

    remindersSheetTitle = "التنبيهات المجدولة",
    autoPrayerAlertsTitle = "تنبيهات الصلوات",
    reminderOffsetTitle = "توقيت التنبيه",
    scheduledRemindersTitle = "الأذكار والورد اليومي",
    customAlertsTitle = "تنبيهات مخصصة",
    addCustomAlertButton = "إضافة تنبيه",
    sendTestAlertButton = "إرسال تنبيه تجريبي",
    exactAlarmNotice = "يوصى بالسماح بالمنبّه الدقيق لضمان وصول تنبيهات الصلاة في وقتها.",
    openExactAlarmSettings = "فتح إعدادات المنبه",
    noCustomAlertsEmpty = "لا توجد تنبيهات مخصصة بعد.",

    plusBrandTitle = "نُور الأَبَد بلس",
    plusSettingsTitle = "عضوية نُور الأَبَد بلس",
    plusSettingsSubtitleFree = "العضوية المجانية • سجّل دخولك أو استعرض المزايا الإضافية",
    plusSettingsSubtitleActive = "عضوية بلس موثقة ومفعّلة",
    plusStatusFreeBadge = "مجاني",
    plusStatusActiveBadge = "PLUS مفعّل",
    plusStatusExpiredBadge = "منتهية",
    plusStatusRevokedBadge = "ملغاة",
    plusStatusDisabledBadge = "معطّل",
    plusAuthSectionTitle = "حساب نُور الأَبَد الموحّد",
    plusAuthSignInTab = "تسجيل الدخول",
    plusAuthSignUpTab = "حساب جديد",
    plusAuthEmailLabel = "البريد الإلكتروني",
    plusAuthPasswordLabel = "كلمة المرور",
    plusAuthNameLabel = "الاسم (اختياري)",
    plusAuthSignInButton = "دخول إلى الحساب",
    plusAuthSignUpButton = "إنشاء وربط الحساب",
    plusAuthForgotPasswordButton = "نسيت كلمة المرور؟",
    plusAuthSignOutButton = "تسجيل الخروج",
    plusRefreshStatusButton = "تحديث الحالة",
    plusCloudSyncTitle = "المزامنة السحابية بين الويب والتطبيق",
    plusCloudSyncSubtitle = "احفظ واستعد التلاوة الأخيرة والختمة والمفضلات عبر أجهزتك",
    plusUploadSyncButton = "رفع التقدّم للسحابة",
    plusRestoreSyncButton = "استعادة من السحابة",
    plusFreeGuaranteeTitle = "العبادات الأساسية مجانية 100% دائماً",
    plusFreeGuaranteeBody = "القرآن الكريم والتفسير والتلاوات والأذكار ومواقيت الصلاة والقبلة والمسبحة ومنازل القمر والأسماء الحسنى والحديث تبقى مجانية بلا إعلانات وبلا قيود.",
    plusPlansTitle = "خطط نُور الأَبَد بلس",
    plusUpgradeNowCta = "الترقية إلى PLUS"
)

val EnglishStrings = AppStrings(
    language = AppLanguage.EN,
    appName = "Nour Al-Abad",
    appTagline = "Daily Quran, Dhikr, and Prayer Companion",
    enterSanctuary = "Enter Sanctuary",
    back = "Back",
    close = "Close",
    retry = "Try Again",
    save = "Save",
    cancel = "Cancel",
    reset = "Reset",
    loadingDefault = "Loading…",
    emptyDefault = "Nothing to show here yet.",
    errorDefault = "Something went wrong.",

    navPortal = "Home",
    navQuran = "Quran",
    navPrayer = "Prayer",
    navDhikr = "Dhikr",
    navKnowledge = "Knowledge",
    navJournal = "Journal",
    realmsDrawerTitle = "Navigate Nour Al-Abad",
    openNavigationMenu = "Open navigation menu",
    closeNavigationMenu = "Close navigation menu",

    settingsLabel = "Settings",
    settingsUpdateAvailableDesc = "Settings — Update available",
    remindersLabel = "Reminders",
    activeRemindersCountSuffix = "active",
    quietSoundLabel = "Quiet Sound",
    cycleSoundLabel = "Switch",
    searchPlaceholderPortal = "Search Quran, Adhkar, Hadith & Names…",
    nextPrayerLabel = "Next Prayer",
    adhanTimeLabel = "Adhan",
    continueReadingLabel = "Continue Reading",
    startReadingLabel = "Start Reading",
    tasbihNowLabel = "Count Dhikr",
    realmsSectionTitle = "Daily Worship & Study",
    mushafCardTitle = "Noble Quran",
    mushafCardSubtitle = "114 Surahs with Tafsir & Audio",
    knowledgeCardTitle = "Knowledge Hub",
    knowledgeCardSubtitle = "Verified Hadith & 99 Names of Allah",
    journalCardTitle = "Daily Wird & Reflections",
    streakLabel = "Active streak",
    totalTasbihLabel = "Total Tasbih",
    dayUnit = "d",
    ayahWord = "Ayah",
    juzWord = "Juz",

    settingsTitle = "Settings",
    settingsSubtitle = "Language, appearance, reading, and alerts",
    sectionLanguage = "Language",
    languageDescription = "Choose the app interface language",
    sectionAppearance = "Appearance",
    darkModeTitle = "Dark Mode",
    darkModeSubtitleDark = "Deep matte charcoal surface",
    darkModeSubtitleLight = "Clean neutral light surface",
    darkModeSubtitleAuto = "Follows time of day automatically",
    followTimeOfDayTitle = "Auto by time of day",
    textSizeTitle = "Text Size",
    textSizeSmall = "Small",
    textSizeDefault = "Default",
    textSizeLarge = "Large",
    textSizeExtraLarge = "XL",
    primaryFontTitle = "Typeface",
    primaryFontSubtitle = "IBM Plex Sans Arabic",
    appearanceAdvancedRow = "Advanced: More fonts & App icon",
    moreFontsTitle = "Interface Fonts",
    appIconTitle = "App Icon",
    appIconChangedPrefix = "App icon updated to",
    sectionReadingDhikr = "Reading & Dhikr",
    connectedMushafTitle = "Connected Mushaf Mode",
    connectedMushafSubtitle = "Read verses continuously as a flowing Mushaf page",
    mushafPaperModeTitle = "Warm Mushaf Paper",
    mushafPaperModeSubtitle = "Soft sepia tone for extended Quran reading",
    tasbihHapticsTitle = "Tasbih Haptic Feedback",
    tasbihHapticsSubtitle = "Subtle vibration on each count and target completion",
    sectionNotificationsSound = "Notifications & Sound",
    remindersRowTitle = "Reminders",
    remindersRowActiveFormat = "active",
    remindersRowNone = "No active reminders",
    quietAmbientTitle = "Quiet Sound",
    quietAmbientSubtitleOn = "Playing",
    quietAmbientSubtitleOff = "Muted",
    cycleAmbientButton = "Switch Sound",
    sectionAbout = "About",
    versionBuildTitle = "Version & Build",
    privacyPolicyTitle = "Privacy Policy",
    shareAppTitle = "Share App",
    shareAppSubtitle = "Send the official Nour Al-Abad website & APK link",
    officialWebsiteTitle = "Official Website",
    developerTitle = "Developer",
    developerName = "Anas Al-Sheikh (anasgdxj)",
    developerDuaBannerTitle = "Daily Dua Card",
    developerDuaAmeenCountPrefix = "Ameen",
    developerDuaSayAmeen = "Say Ameen",
    sectionAdvanced = "Advanced",
    advancedSummaryHint = "Backup & restore, Mushaf font size, and updates",
    backupRestoreTitle = "Backup & Restore",
    backupRestoreSubtitle = "Export or restore reflections, bookmarks, and Khatmah via JSON",
    exportBackupButton = "Export",
    importBackupButton = "Restore",
    backupLoadingMessage = "Processing backup file…",
    backupExportSuccess = "Backup saved successfully.",
    backupExportError = "Could not export backup file.",
    backupImportErrorFallback = "Could not restore the selected file.",
    mushafFontSizeTitle = "Mushaf Font Size",
    mushafFontPreviewVerse = "﴿بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ • أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
    updatesTitle = "App Updates",
    updateCheckingMessage = "Checking official signed release channel…",
    updateIdleMessage = "Check for the latest verified release.",
    updateUpToDateMessage = "You are running the latest official version.",
    updateAvailablePrefix = "New version available",
    updateMandatoryNotice = "Recommended critical update for stability and security.",
    updateShaNotice = "SHA-256 checksum is verified automatically before installation.",
    updateCheckNowButton = "Check for Updates",
    updateDownloadButton = "Download Update",
    updateInstallButton = "Install Update",
    updatePermissionButton = "Allow Package Installs",
    updateBrowserButton = "Download in Browser",
    updatePermissionHint = "Allow package installs for this app in system settings to continue.",
    updateInstallFailedHint = "Could not launch installer directly. Download from the official website.",
    updateBadgeDownloading = "Downloading",
    updateBadgeChecking = "Checking",
    updateBadgeReady = "Ready",
    updateBadgeAvailable = "Available",
    updateBadgeUpToDate = "Up to date",
    updateBadgeOffline = "Offline",
    updateBadgeAuto = "Verified",
    telemetryTitle = "Anonymous Usage Diagnostics",
    telemetrySubtitle = "Strictly opt-in — helps improve app reliability with zero personal data",
    followChannelsHint = "Developer Channels",
    channelInstagram = "Instagram",
    channelYoutube = "YouTube",
    channelTelegram = "Telegram",

    prayerHubTitle = "Prayer & Qibla",
    prayerHubSubtitle = "Accurate prayer times, Qibla compass, and Hijri calendar",
    prayerTabTimes = "Times & Qibla",
    prayerTabLunar = "Hijri Calendar",
    qiblaDirectionLabel = "Qibla Direction",
    useGpsButton = "Detect GPS Location",
    selectCityTitle = "Select City",
    calculationMethodTitle = "Calculation Method",
    lunarIlluminationLabel = "Illumination",
    sunnahFastingReminderBtn = "Enable Sunnah Fasting Reminder",
    sunnahFastingScheduledLabel = "Sunnah fasting reminder active",

    quranHubTitle = "Noble Quran",
    quranSearchPlaceholder = "Search Surah or Ayah…",
    quranFilterAll = "Surahs",
    quranFilterJuz = "Juz",
    quranFilterFavorites = "Favorites",
    quranFilterRecitations = "Audio",
    quranLoadingText = "Loading Noble Quran…",
    quranErrorTitle = "Could not load Quran data",
    quranEmptySearch = "No matching Surahs or Ayahs found.",
    tafsirLabel = "Tafsir",
    tafsirLoadingText = "Loading Tafsir…",
    tafsirErrorFallback = "Unable to load Tafsir right now.",
    bookmarkLabel = "Bookmark",
    copyLabel = "Copy",
    shareLabel = "Share",
    playLabel = "Play",
    pauseLabel = "Pause",
    ayahLabel = "Ayah",
    prevSurahLabel = "Previous Surah",
    nextSurahLabel = "Next Surah",

    dhikrHubTitle = "Dhikr & Serenity",
    dhikrTabTasbih = "Tasbih",
    dhikrTabAdhkar = "Adhkar",
    dhikrTabOverlay = "Floating",
    dhikrTabMihrab = "Mihrab",
    tapToTasbih = "Tap to count",
    targetLabel = "Target",
    lifetimeLabel = "Lifetime",

    knowledgeHubTitle = "Knowledge Hub",
    knowledgeHubSubtitle = "Verified Prophetic Hadith & 99 Names of Allah",
    knowledgeTabHadith = "Hadith & Etiquette",
    knowledgeTabAsma = "99 Names",
    knowledgeSavedChip = "Saved",
    knowledgeSearchPlaceholder = "Search Hadith or sources…",
    knowledgeEmptySearch = "No matching entries found.",
    asmaSearchPlaceholder = "Search by name or meaning…",
    asmaEmptySearch = "No matching Names found.",

    journalHubTitle = "Wird & Khatmah",
    journalTabWird = "Wird & Journal",
    journalTabKhatmah = "Khatmah Orbit",
    dailyWirdTitle = "Daily Wird",
    streakDaysTitle = "Streak Days",
    khatmahOrbitTitle = "Khatmah",
    newReflectionButton = "New Reflection",
    journalEmptyTitle = "Your journal awaits its first entry",
    journalEmptyBody = "Record an Ayah, a supplication, or a moment of gratitude today.",
    saveReflectionButton = "Save Reflection",
    khatmahPlanTitle = "Khatmah Plan",
    khatmahReadNowButton = "Read Now",

    remindersSheetTitle = "Scheduled Reminders",
    autoPrayerAlertsTitle = "Prayer Notifications",
    reminderOffsetTitle = "Notification Timing",
    scheduledRemindersTitle = "Daily Adhkar & Wird",
    customAlertsTitle = "Custom Reminders",
    addCustomAlertButton = "Add Reminder",
    sendTestAlertButton = "Send Test Alert",
    exactAlarmNotice = "Allow exact alarms in system settings so prayer reminders arrive precisely on time.",
    openExactAlarmSettings = "Alarm Settings",
    noCustomAlertsEmpty = "No custom reminders yet.",

    plusBrandTitle = "Noor Al-Abad Plus",
    plusSettingsTitle = "Noor Al-Abad Plus Membership",
    plusSettingsSubtitleFree = "Free plan • Sign in or explore optional PLUS enhancements",
    plusSettingsSubtitleActive = "Verified PLUS membership active",
    plusStatusFreeBadge = "Free",
    plusStatusActiveBadge = "PLUS Active",
    plusStatusExpiredBadge = "Expired",
    plusStatusRevokedBadge = "Revoked",
    plusStatusDisabledBadge = "Disabled",
    plusAuthSectionTitle = "Unified Noor Al-Abad Account",
    plusAuthSignInTab = "Sign In",
    plusAuthSignUpTab = "Create Account",
    plusAuthEmailLabel = "Email address",
    plusAuthPasswordLabel = "Password",
    plusAuthNameLabel = "Display name (optional)",
    plusAuthSignInButton = "Sign In",
    plusAuthSignUpButton = "Create & Link Account",
    plusAuthForgotPasswordButton = "Forgot password?",
    plusAuthSignOutButton = "Sign Out",
    plusRefreshStatusButton = "Refresh Status",
    plusCloudSyncTitle = "Cloud Sync (Website & Android)",
    plusCloudSyncSubtitle = "Back up and restore reading position, Khatmah progress, and bookmarks across devices",
    plusUploadSyncButton = "Upload Progress",
    plusRestoreSyncButton = "Restore from Cloud",
    plusFreeGuaranteeTitle = "Core Worship Remains 100% Free Forever",
    plusFreeGuaranteeBody = "Noble Quran, Tafsir, Recitations, Adhkar, Prayer Times, Qibla, Tasbih, Hijri Moon, 99 Names, and Hadith remain completely free with zero ads.",
    plusPlansTitle = "Noor Al-Abad Plus Plans",
    plusUpgradeNowCta = "Upgrade to PLUS"
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.AR -> ArabicStrings
    AppLanguage.EN -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf { ArabicStrings }
