package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.CustomPushReminder
import com.example.membership.CachedMembershipRecord
import com.example.membership.CloudSyncPayload
import com.example.domain.model.OverlayCustomizationSettings
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerReminderOffset
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderSettingsState
import com.example.domain.model.ReminderTargetDestination
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.NoorUiFont
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Base64

private val Context.noorDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_preferences")

data class UserPreferencesState(
    val appLanguage: AppLanguage = AppLanguage.AR,
    val lightingMode: NoorLightingMode = NoorLightingMode.SACRED_NIGHT,
    val uiFontId: String = NoorUiFont.IBM_PLEX.id,
    val uiTextScale: Float = 1.0f,
    val selectedCityId: String = "makkah",
    val gpsLatitude: Double? = null,
    val gpsLongitude: Double? = null,
    val useGpsCoordinates: Boolean = false,
    val calculationMethod: PrayerCalculationMethod = PrayerCalculationMethod.UMM_AL_QURA,
    val lastReadSurahId: Int = 1,
    val lastReadAyahNumber: Int = 1,
    val quranFontSizeSp: Float = 24f,
    val quranContinuousMushafMode: Boolean = true,
    val quranSepiaMode: Boolean = false,
    val bookmarkedAyahKeys: Set<String> = emptySet(),
    val favoriteSurahIds: Set<Int> = emptySet(),
    val selectedReciterId: String = "alafasy",
    val favoriteReciterIds: Set<String> = setOf("alafasy"),
    val quranPlaybackSpeed: Float = 1.0f,
    val selectedDhikrId: String = "subhanallah",
    val dhikrCurrentCount: Int = 0,
    val dhikrTargetCount: Int = 33,
    val dhikrLifetimeCount: Int = 0,
    val smartHapticsEnabled: Boolean = true,
    val telemetryEnabled: Boolean = false,
    val khatmahTargetDays: Int = 30,
    val completedKhatmahJuz: Set<Int> = emptySet(),
    val favoriteAsmaIds: Set<Int> = emptySet()
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LIGHTING_MODE = stringPreferencesKey("lighting_mode")
        val UI_FONT_ID = stringPreferencesKey("ui_font_id")
        val UI_TEXT_SCALE = floatPreferencesKey("ui_text_scale")
        val SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
        val GPS_LAT = doublePreferencesKey("gps_lat")
        val GPS_LON = doublePreferencesKey("gps_lon")
        val USE_GPS = booleanPreferencesKey("use_gps")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val LAST_SURAH_ID = intPreferencesKey("last_surah_id")
        val LAST_AYAH_NUM = intPreferencesKey("last_ayah_num")
        val QURAN_FONT_SP = floatPreferencesKey("quran_font_sp")
        val QURAN_CONTINUOUS_MUSHAF = booleanPreferencesKey("quran_continuous_mushaf")
        val QURAN_SEPIA_MODE = booleanPreferencesKey("quran_sepia_mode")
        val QURAN_BOOKMARKED_AYAHS = stringSetPreferencesKey("quran_bookmarked_ayahs")
        val QURAN_FAVORITE_SURAHS = stringSetPreferencesKey("quran_favorite_surahs")
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val FAVORITE_RECITERS = stringSetPreferencesKey("favorite_reciters")
        val QURAN_PLAYBACK_SPEED = floatPreferencesKey("quran_playback_speed")
        val DHIKR_ID = stringPreferencesKey("dhikr_id")
        val DHIKR_CURRENT = intPreferencesKey("dhikr_current")
        val DHIKR_TARGET = intPreferencesKey("dhikr_target")
        val DHIKR_LIFETIME = intPreferencesKey("dhikr_lifetime")
        val DHIKR_SMART_HAPTICS = booleanPreferencesKey("dhikr_smart_haptics")
        val TELEMETRY_ENABLED = booleanPreferencesKey("telemetry_enabled")
        val KHATMAH_TARGET_DAYS = intPreferencesKey("khatmah_target_days")
        val KHATMAH_COMPLETED_JUZ = stringSetPreferencesKey("khatmah_completed_juz")
        val FAVORITE_ASMA_IDS = stringSetPreferencesKey("favorite_asma_ids")
        val REM_CUSTOM_PRAYER_ENABLED = booleanPreferencesKey("rem_custom_prayer_enabled")
        val REM_CUSTOM_PRAYER_HOUR = intPreferencesKey("rem_custom_prayer_hour")
        val REM_CUSTOM_PRAYER_MIN = intPreferencesKey("rem_custom_prayer_min")
        val REM_CUSTOM_PRAYER_MSG = stringPreferencesKey("rem_custom_prayer_msg")
        val REM_MORNING_ENABLED = booleanPreferencesKey("rem_morning_enabled")
        val REM_MORNING_HOUR = intPreferencesKey("rem_morning_hour")
        val REM_MORNING_MIN = intPreferencesKey("rem_morning_min")
        val REM_MORNING_MSG = stringPreferencesKey("rem_morning_msg")
        val REM_EVENING_ENABLED = booleanPreferencesKey("rem_evening_enabled")
        val REM_EVENING_HOUR = intPreferencesKey("rem_evening_hour")
        val REM_EVENING_MIN = intPreferencesKey("rem_evening_min")
        val REM_EVENING_MSG = stringPreferencesKey("rem_evening_msg")
        val REM_WIRD_ENABLED = booleanPreferencesKey("rem_wird_enabled")
        val REM_WIRD_HOUR = intPreferencesKey("rem_wird_hour")
        val REM_WIRD_MIN = intPreferencesKey("rem_wird_min")
        val REM_WIRD_MSG = stringPreferencesKey("rem_wird_msg")
        val REM_AUTO_PRAYERS = stringSetPreferencesKey("rem_auto_prayers")
        val REM_PRAYER_OFFSET = stringPreferencesKey("rem_prayer_offset")
        val REM_CUSTOM_PUSH_LIST = stringPreferencesKey("rem_custom_push_list")
        val OVERLAY_STYLE_ID = intPreferencesKey("overlay_style_id")
        val OVERLAY_OPACITY = floatPreferencesKey("overlay_opacity")
        val OVERLAY_FONT_SP = floatPreferencesKey("overlay_font_sp")
        val OVERLAY_DURATION_SEC = intPreferencesKey("overlay_duration_sec")
        val OVERLAY_REPEAT_INTERVAL_SEC = intPreferencesKey("overlay_repeat_interval_sec")
        val OVERLAY_HAPTIC = booleanPreferencesKey("overlay_haptic")
        val MEMBERSHIP_CACHED_UID = stringPreferencesKey("membership_cached_uid")
        val MEMBERSHIP_CACHED_EMAIL = stringPreferencesKey("membership_cached_email")
        val MEMBERSHIP_CACHED_PLAN_ID = stringPreferencesKey("membership_cached_plan_id")
        val MEMBERSHIP_CACHED_PLAN_AR = stringPreferencesKey("membership_cached_plan_ar")
        val MEMBERSHIP_CACHED_PLAN_EN = stringPreferencesKey("membership_cached_plan_en")
        val MEMBERSHIP_CACHED_STATUS = stringPreferencesKey("membership_cached_status")
        val MEMBERSHIP_CACHED_EXPIRES_AT = stringPreferencesKey("membership_cached_expires_at")
        val MEMBERSHIP_LAST_VERIFIED_MS = longPreferencesKey("membership_last_verified_ms")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.noorDataStore.data.map { prefs ->
        val mode = prefs[Keys.LIGHTING_MODE]?.let { raw ->
            NoorLightingMode.entries.firstOrNull { it.name == raw }
        } ?: NoorLightingMode.SACRED_NIGHT

        val method = prefs[Keys.CALC_METHOD]?.let { raw ->
            PrayerCalculationMethod.entries.firstOrNull { it.id == raw }
        } ?: PrayerCalculationMethod.UMM_AL_QURA

        val completedJuz = (prefs[Keys.KHATMAH_COMPLETED_JUZ] ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .filter { it in 1..30 }
            .toSet()

        val favAsma = (prefs[Keys.FAVORITE_ASMA_IDS] ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .filter { it in 1..99 }
            .toSet()

        val favSurahs = (prefs[Keys.QURAN_FAVORITE_SURAHS] ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .filter { it in 1..114 }
            .toSet()

        val resolvedLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
        val resolvedFontId = prefs[Keys.UI_FONT_ID]?.let { NoorUiFont.fromId(it).id }
            ?: NoorUiFont.IBM_PLEX.id

        UserPreferencesState(
            appLanguage = resolvedLanguage,
            lightingMode = mode,
            uiFontId = resolvedFontId,
            uiTextScale = (prefs[Keys.UI_TEXT_SCALE] ?: 1.0f).coerceIn(0.90f, 1.20f),
            selectedCityId = prefs[Keys.SELECTED_CITY_ID] ?: "makkah",
            gpsLatitude = prefs[Keys.GPS_LAT],
            gpsLongitude = prefs[Keys.GPS_LON],
            useGpsCoordinates = prefs[Keys.USE_GPS] ?: false,
            calculationMethod = method,
            lastReadSurahId = (prefs[Keys.LAST_SURAH_ID] ?: 1).coerceIn(1, 114),
            lastReadAyahNumber = (prefs[Keys.LAST_AYAH_NUM] ?: 1).coerceAtLeast(1),
            quranFontSizeSp = (prefs[Keys.QURAN_FONT_SP] ?: 24f).coerceIn(18f, 36f),
            quranContinuousMushafMode = prefs[Keys.QURAN_CONTINUOUS_MUSHAF] ?: true,
            quranSepiaMode = prefs[Keys.QURAN_SEPIA_MODE] ?: false,
            bookmarkedAyahKeys = prefs[Keys.QURAN_BOOKMARKED_AYAHS] ?: emptySet(),
            favoriteSurahIds = favSurahs,
            selectedReciterId = prefs[Keys.RECITER_ID] ?: "alafasy",
            favoriteReciterIds = prefs[Keys.FAVORITE_RECITERS] ?: setOf("alafasy"),
            quranPlaybackSpeed = (prefs[Keys.QURAN_PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            selectedDhikrId = prefs[Keys.DHIKR_ID] ?: "subhanallah",
            dhikrCurrentCount = (prefs[Keys.DHIKR_CURRENT] ?: 0).coerceAtLeast(0),
            dhikrTargetCount = (prefs[Keys.DHIKR_TARGET] ?: 33).coerceIn(1, 10000),
            dhikrLifetimeCount = (prefs[Keys.DHIKR_LIFETIME] ?: 0).coerceAtLeast(0),
            smartHapticsEnabled = prefs[Keys.DHIKR_SMART_HAPTICS] ?: true,
            telemetryEnabled = prefs[Keys.TELEMETRY_ENABLED] ?: false,
            khatmahTargetDays = (prefs[Keys.KHATMAH_TARGET_DAYS] ?: 30).coerceIn(7, 90),
            completedKhatmahJuz = completedJuz,
            favoriteAsmaIds = favAsma
        )
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.noorDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun setLightingMode(mode: NoorLightingMode) {
        context.noorDataStore.edit { it[Keys.LIGHTING_MODE] = mode.name }
    }

    suspend fun setUiFontId(fontId: String) {
        val safeFontId = NoorUiFont.fromId(fontId).id
        context.noorDataStore.edit { it[Keys.UI_FONT_ID] = safeFontId }
    }

    suspend fun setUiTextScale(scale: Float) {
        context.noorDataStore.edit { it[Keys.UI_TEXT_SCALE] = scale.coerceIn(0.90f, 1.20f) }
    }

    suspend fun selectCity(cityId: String) {
        context.noorDataStore.edit {
            it[Keys.SELECTED_CITY_ID] = cityId
            it[Keys.USE_GPS] = false
        }
    }

    suspend fun setGpsLocation(latitude: Double, longitude: Double) {
        context.noorDataStore.edit {
            it[Keys.GPS_LAT] = latitude
            it[Keys.GPS_LON] = longitude
            it[Keys.USE_GPS] = true
        }
    }

    suspend fun setCalculationMethod(method: PrayerCalculationMethod) {
        context.noorDataStore.edit { it[Keys.CALC_METHOD] = method.id }
    }

    suspend fun setLastRead(surahId: Int, ayahNumber: Int) {
        context.noorDataStore.edit {
            it[Keys.LAST_SURAH_ID] = surahId.coerceIn(1, 114)
            it[Keys.LAST_AYAH_NUM] = ayahNumber.coerceAtLeast(1)
        }
    }

    suspend fun setQuranFontSize(sizeSp: Float) {
        context.noorDataStore.edit { it[Keys.QURAN_FONT_SP] = sizeSp.coerceIn(18f, 36f) }
    }

    suspend fun setQuranContinuousMushafMode(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.QURAN_CONTINUOUS_MUSHAF] = enabled }
    }

    suspend fun setQuranSepiaMode(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.QURAN_SEPIA_MODE] = enabled }
    }

    suspend fun toggleBookmarkedAyah(surahId: Int, ayahNumber: Int) {
        if (surahId !in 1..114 || ayahNumber < 1) return
        val key = "$surahId:$ayahNumber"
        context.noorDataStore.edit { prefs ->
            val current = prefs[Keys.QURAN_BOOKMARKED_AYAHS] ?: emptySet()
            prefs[Keys.QURAN_BOOKMARKED_AYAHS] = if (current.contains(key)) current - key else current + key
        }
    }

    suspend fun toggleFavoriteSurah(surahId: Int) {
        if (surahId !in 1..114) return
        val key = surahId.toString()
        context.noorDataStore.edit { prefs ->
            val current = prefs[Keys.QURAN_FAVORITE_SURAHS] ?: emptySet()
            prefs[Keys.QURAN_FAVORITE_SURAHS] = if (current.contains(key)) current - key else current + key
        }
    }

    suspend fun setSelectedReciter(reciterId: String) {
        context.noorDataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun toggleFavoriteReciter(reciterId: String) {
        context.noorDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_RECITERS] ?: setOf("alafasy")
            prefs[Keys.FAVORITE_RECITERS] = if (current.contains(reciterId)) {
                current - reciterId
            } else {
                current + reciterId
            }
        }
    }

    suspend fun setQuranPlaybackSpeed(speed: Float) {
        context.noorDataStore.edit {
            it[Keys.QURAN_PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f)
        }
    }

    /**
     * Atomically increments the tasbih counter from the current DataStore value.
     * DataStore serializes edit transactions, so taps from the screen and widget cannot overwrite each other.
     */
    suspend fun incrementDhikrAtomically(): Boolean {
        var reachedTarget = false
        context.noorDataStore.edit { prefs ->
            val current = (prefs[Keys.DHIKR_CURRENT] ?: 0).coerceAtLeast(0)
            val target = (prefs[Keys.DHIKR_TARGET] ?: 33).coerceIn(1, 10000)
            val next = current + 1
            reachedTarget = next == target
            prefs[Keys.DHIKR_CURRENT] = if (next > target) 1 else next
            val lifetime = (prefs[Keys.DHIKR_LIFETIME] ?: 0).coerceAtLeast(0)
            prefs[Keys.DHIKR_LIFETIME] = if (lifetime == Int.MAX_VALUE) Int.MAX_VALUE else lifetime + 1
        }
        return reachedTarget
    }

    suspend fun updateDhikrState(
        dhikrId: String? = null,
        currentCount: Int? = null,
        targetCount: Int? = null,
        incrementLifetimeBy: Int = 0
    ) {
        context.noorDataStore.edit { prefs ->
            dhikrId?.let { prefs[Keys.DHIKR_ID] = it }
            currentCount?.let { prefs[Keys.DHIKR_CURRENT] = it.coerceAtLeast(0) }
            targetCount?.let { prefs[Keys.DHIKR_TARGET] = it.coerceIn(1, 10000) }
            if (incrementLifetimeBy > 0) {
                prefs[Keys.DHIKR_LIFETIME] = (prefs[Keys.DHIKR_LIFETIME] ?: 0) + incrementLifetimeBy
            }
        }
    }

    suspend fun setSmartHapticsEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.DHIKR_SMART_HAPTICS] = enabled }
    }

    suspend fun setTelemetryEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.TELEMETRY_ENABLED] = enabled }
    }

    suspend fun setKhatmahTargetDays(days: Int) {
        context.noorDataStore.edit { it[Keys.KHATMAH_TARGET_DAYS] = days.coerceIn(7, 90) }
    }

    suspend fun toggleKhatmahJuz(juzNumber: Int) {
        if (juzNumber !in 1..30) return
        context.noorDataStore.edit { prefs ->
            val key = juzNumber.toString()
            val current = prefs[Keys.KHATMAH_COMPLETED_JUZ] ?: emptySet()
            prefs[Keys.KHATMAH_COMPLETED_JUZ] = if (current.contains(key)) current - key else current + key
        }
    }

    suspend fun resetKhatmahProgress() {
        context.noorDataStore.edit { it[Keys.KHATMAH_COMPLETED_JUZ] = emptySet() }
    }

    suspend fun toggleFavoriteAsma(asmaId: Int) {
        if (asmaId !in 1..99) return
        context.noorDataStore.edit { prefs ->
            val key = asmaId.toString()
            val current = prefs[Keys.FAVORITE_ASMA_IDS] ?: emptySet()
            prefs[Keys.FAVORITE_ASMA_IDS] = if (current.contains(key)) current - key else current + key
        }
    }

    suspend fun mergeRestoredBackup(
        payload: com.example.data.backup.NoorBackupPayload
    ): Pair<Int, Int> {
        var addedBookmarks = 0
        var addedJuz = 0
        context.noorDataStore.edit { prefs ->
            val existingBookmarks = prefs[Keys.QURAN_BOOKMARKED_AYAHS] ?: emptySet()
            val mergedBookmarks = existingBookmarks + payload.bookmarkedAyahKeys
            addedBookmarks = (mergedBookmarks.size - existingBookmarks.size).coerceAtLeast(0)
            prefs[Keys.QURAN_BOOKMARKED_AYAHS] = mergedBookmarks

            val existingFavSurahs = prefs[Keys.QURAN_FAVORITE_SURAHS] ?: emptySet()
            prefs[Keys.QURAN_FAVORITE_SURAHS] = existingFavSurahs + payload.favoriteSurahIds.map { it.toString() }

            val existingFavAsma = prefs[Keys.FAVORITE_ASMA_IDS] ?: emptySet()
            prefs[Keys.FAVORITE_ASMA_IDS] = existingFavAsma + payload.favoriteAsmaIds.map { it.toString() }

            val existingJuz = prefs[Keys.KHATMAH_COMPLETED_JUZ] ?: emptySet()
            val mergedJuz = existingJuz + payload.completedKhatmahJuz.map { it.toString() }
            addedJuz = (mergedJuz.size - existingJuz.size).coerceAtLeast(0)
            prefs[Keys.KHATMAH_COMPLETED_JUZ] = mergedJuz

            prefs[Keys.KHATMAH_TARGET_DAYS] = payload.khatmahTargetDays.coerceIn(7, 90)
            prefs[Keys.LAST_SURAH_ID] = payload.lastReadSurahId.coerceIn(1, 114)
            prefs[Keys.LAST_AYAH_NUM] = payload.lastReadAyahNumber.coerceAtLeast(1)
            prefs[Keys.QURAN_FONT_SP] = payload.quranFontSizeSp.coerceIn(18f, 36f)
            prefs[Keys.QURAN_CONTINUOUS_MUSHAF] = payload.quranContinuousMushafMode
            prefs[Keys.QURAN_SEPIA_MODE] = payload.quranSepiaMode
            prefs[Keys.DHIKR_ID] = payload.selectedDhikrId
            val currentLifetime = prefs[Keys.DHIKR_LIFETIME] ?: 0
            prefs[Keys.DHIKR_LIFETIME] = maxOf(currentLifetime, payload.dhikrLifetimeCount)
        }
        return addedBookmarks to addedJuz
    }

    val reminderSettingsFlow: Flow<ReminderSettingsState> = context.noorDataStore.data.map { prefs ->
        val prayerKeys = (prefs[Keys.REM_AUTO_PRAYERS] ?: emptySet()).mapNotNull { name ->
            PrayerKey.entries.firstOrNull { it.name == name }
        }.toSet()
        val offset = prefs[Keys.REM_PRAYER_OFFSET]?.let { raw ->
            PrayerReminderOffset.entries.firstOrNull { it.name == raw }
        } ?: PrayerReminderOffset.AT_TIME

        ReminderSettingsState(
            customPrayerEnabled = prefs[Keys.REM_CUSTOM_PRAYER_ENABLED] ?: false,
            customPrayerHour = prefs[Keys.REM_CUSTOM_PRAYER_HOUR] ?: ReminderKind.CUSTOM_PRAYER.defaultHour,
            customPrayerMinute = prefs[Keys.REM_CUSTOM_PRAYER_MIN] ?: ReminderKind.CUSTOM_PRAYER.defaultMinute,
            customPrayerMessage = prefs[Keys.REM_CUSTOM_PRAYER_MSG] ?: "",
            morningAdhkarEnabled = prefs[Keys.REM_MORNING_ENABLED] ?: false,
            morningAdhkarHour = prefs[Keys.REM_MORNING_HOUR] ?: ReminderKind.MORNING_ADHKAR.defaultHour,
            morningAdhkarMinute = prefs[Keys.REM_MORNING_MIN] ?: ReminderKind.MORNING_ADHKAR.defaultMinute,
            morningAdhkarMessage = prefs[Keys.REM_MORNING_MSG] ?: "",
            eveningAdhkarEnabled = prefs[Keys.REM_EVENING_ENABLED] ?: false,
            eveningAdhkarHour = prefs[Keys.REM_EVENING_HOUR] ?: ReminderKind.EVENING_ADHKAR.defaultHour,
            eveningAdhkarMinute = prefs[Keys.REM_EVENING_MIN] ?: ReminderKind.EVENING_ADHKAR.defaultMinute,
            eveningAdhkarMessage = prefs[Keys.REM_EVENING_MSG] ?: "",
            dailyWirdEnabled = prefs[Keys.REM_WIRD_ENABLED] ?: false,
            dailyWirdHour = prefs[Keys.REM_WIRD_HOUR] ?: ReminderKind.DAILY_WIRD.defaultHour,
            dailyWirdMinute = prefs[Keys.REM_WIRD_MIN] ?: ReminderKind.DAILY_WIRD.defaultMinute,
            dailyWirdMessage = prefs[Keys.REM_WIRD_MSG] ?: "",
            enabledAutoPrayers = prayerKeys,
            prayerOffset = offset,
            customPushReminders = CustomPushReminderCodec.decode(prefs[Keys.REM_CUSTOM_PUSH_LIST].orEmpty())
        )
    }

    suspend fun updateReminderSettings(
        transform: (ReminderSettingsState) -> ReminderSettingsState
    ): ReminderSettingsState {
        val current = reminderSettingsFlow.first()
        val updated = transform(current)
        context.noorDataStore.edit { prefs ->
            prefs[Keys.REM_CUSTOM_PRAYER_ENABLED] = updated.customPrayerEnabled
            prefs[Keys.REM_CUSTOM_PRAYER_HOUR] = updated.customPrayerHour
            prefs[Keys.REM_CUSTOM_PRAYER_MIN] = updated.customPrayerMinute
            prefs[Keys.REM_CUSTOM_PRAYER_MSG] = updated.customPrayerMessage.take(240)
            prefs[Keys.REM_MORNING_ENABLED] = updated.morningAdhkarEnabled
            prefs[Keys.REM_MORNING_HOUR] = updated.morningAdhkarHour
            prefs[Keys.REM_MORNING_MIN] = updated.morningAdhkarMinute
            prefs[Keys.REM_MORNING_MSG] = updated.morningAdhkarMessage.take(240)
            prefs[Keys.REM_EVENING_ENABLED] = updated.eveningAdhkarEnabled
            prefs[Keys.REM_EVENING_HOUR] = updated.eveningAdhkarHour
            prefs[Keys.REM_EVENING_MIN] = updated.eveningAdhkarMinute
            prefs[Keys.REM_EVENING_MSG] = updated.eveningAdhkarMessage.take(240)
            prefs[Keys.REM_WIRD_ENABLED] = updated.dailyWirdEnabled
            prefs[Keys.REM_WIRD_HOUR] = updated.dailyWirdHour
            prefs[Keys.REM_WIRD_MIN] = updated.dailyWirdMinute
            prefs[Keys.REM_WIRD_MSG] = updated.dailyWirdMessage.take(240)
            prefs[Keys.REM_AUTO_PRAYERS] = updated.enabledAutoPrayers.map { it.name }.toSet()
            prefs[Keys.REM_PRAYER_OFFSET] = updated.prayerOffset.name
            prefs[Keys.REM_CUSTOM_PUSH_LIST] = CustomPushReminderCodec.encode(updated.customPushReminders)
        }
        return updated
    }

    val overlaySettingsFlow: Flow<OverlayCustomizationSettings> = context.noorDataStore.data.map { prefs ->
        OverlayCustomizationSettings(
            selectedStyleId = (prefs[Keys.OVERLAY_STYLE_ID] ?: 1).coerceIn(1, 30),
            opacity = (prefs[Keys.OVERLAY_OPACITY] ?: 0.92f).coerceIn(0.45f, 1.0f),
            fontSizeSp = (prefs[Keys.OVERLAY_FONT_SP] ?: 15f).coerceIn(12f, 22f),
            autoDismissSeconds = (prefs[Keys.OVERLAY_DURATION_SEC] ?: 6).coerceIn(4, 10),
            repeatIntervalSeconds = (prefs[Keys.OVERLAY_REPEAT_INTERVAL_SEC] ?: 30).coerceIn(15, 120),
            hapticEnabled = prefs[Keys.OVERLAY_HAPTIC] ?: true,
            isOverlayActive = false
        )
    }

    suspend fun updateOverlaySettings(
        transform: (OverlayCustomizationSettings) -> OverlayCustomizationSettings
    ): OverlayCustomizationSettings {
        val current = overlaySettingsFlow.first()
        val updated = transform(current)
        context.noorDataStore.edit { prefs ->
            prefs[Keys.OVERLAY_STYLE_ID] = updated.selectedStyleId.coerceIn(1, 30)
            prefs[Keys.OVERLAY_OPACITY] = updated.opacity.coerceIn(0.45f, 1.0f)
            prefs[Keys.OVERLAY_FONT_SP] = updated.fontSizeSp.coerceIn(12f, 22f)
            prefs[Keys.OVERLAY_DURATION_SEC] = updated.autoDismissSeconds.coerceIn(4, 10)
            prefs[Keys.OVERLAY_REPEAT_INTERVAL_SEC] = updated.repeatIntervalSeconds.coerceIn(15, 120)
            prefs[Keys.OVERLAY_HAPTIC] = updated.hapticEnabled
        }
        return updated
    }

    val membershipCacheFlow: Flow<CachedMembershipRecord> = context.noorDataStore.data.map { prefs ->
        CachedMembershipRecord(
            uid = prefs[Keys.MEMBERSHIP_CACHED_UID].orEmpty(),
            email = prefs[Keys.MEMBERSHIP_CACHED_EMAIL].orEmpty(),
            planId = prefs[Keys.MEMBERSHIP_CACHED_PLAN_ID] ?: "free",
            planNameAr = prefs[Keys.MEMBERSHIP_CACHED_PLAN_AR] ?: "العضوية المجانية",
            planNameEn = prefs[Keys.MEMBERSHIP_CACHED_PLAN_EN] ?: "Noor Al-Abad Free",
            status = prefs[Keys.MEMBERSHIP_CACHED_STATUS] ?: "free",
            expiresAt = prefs[Keys.MEMBERSHIP_CACHED_EXPIRES_AT]?.takeIf { it.isNotBlank() },
            lastVerifiedMs = prefs[Keys.MEMBERSHIP_LAST_VERIFIED_MS] ?: 0L
        )
    }

    suspend fun saveMembershipCache(record: CachedMembershipRecord) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.MEMBERSHIP_CACHED_UID] = record.uid
            prefs[Keys.MEMBERSHIP_CACHED_EMAIL] = record.email
            prefs[Keys.MEMBERSHIP_CACHED_PLAN_ID] = record.planId
            prefs[Keys.MEMBERSHIP_CACHED_PLAN_AR] = record.planNameAr
            prefs[Keys.MEMBERSHIP_CACHED_PLAN_EN] = record.planNameEn
            prefs[Keys.MEMBERSHIP_CACHED_STATUS] = record.status
            prefs[Keys.MEMBERSHIP_CACHED_EXPIRES_AT] = record.expiresAt.orEmpty()
            prefs[Keys.MEMBERSHIP_LAST_VERIFIED_MS] = record.lastVerifiedMs
        }
    }

    suspend fun clearMembershipCache() {
        context.noorDataStore.edit { prefs ->
            prefs.remove(Keys.MEMBERSHIP_CACHED_UID)
            prefs.remove(Keys.MEMBERSHIP_CACHED_EMAIL)
            prefs.remove(Keys.MEMBERSHIP_CACHED_PLAN_ID)
            prefs.remove(Keys.MEMBERSHIP_CACHED_PLAN_AR)
            prefs.remove(Keys.MEMBERSHIP_CACHED_PLAN_EN)
            prefs.remove(Keys.MEMBERSHIP_CACHED_STATUS)
            prefs.remove(Keys.MEMBERSHIP_CACHED_EXPIRES_AT)
            prefs.remove(Keys.MEMBERSHIP_LAST_VERIFIED_MS)
        }
    }

    suspend fun applyCloudSync(payload: CloudSyncPayload) {
        context.noorDataStore.edit { prefs ->
            prefs[Keys.LAST_SURAH_ID] = payload.lastReadSurahId.coerceIn(1, 114)
            prefs[Keys.LAST_AYAH_NUM] = payload.lastReadAyahNumber.coerceAtLeast(1)
            prefs[Keys.KHATMAH_TARGET_DAYS] = payload.khatmahTargetDays.coerceIn(7, 90)
            val existingJuz = prefs[Keys.KHATMAH_COMPLETED_JUZ] ?: emptySet()
            prefs[Keys.KHATMAH_COMPLETED_JUZ] = existingJuz + payload.completedKhatmahJuz
                .filter { it in 1..30 }.map { it.toString() }
            val existingFavSurahs = prefs[Keys.QURAN_FAVORITE_SURAHS] ?: emptySet()
            prefs[Keys.QURAN_FAVORITE_SURAHS] = existingFavSurahs + payload.favoriteSurahIds
                .filter { it in 1..114 }.map { it.toString() }
            val existingFavAsma = prefs[Keys.FAVORITE_ASMA_IDS] ?: emptySet()
            prefs[Keys.FAVORITE_ASMA_IDS] = existingFavAsma + payload.favoriteAsmaIds
                .filter { it in 1..99 }.map { it.toString() }
            val existingBookmarks = prefs[Keys.QURAN_BOOKMARKED_AYAHS] ?: emptySet()
            prefs[Keys.QURAN_BOOKMARKED_AYAHS] = existingBookmarks + payload.bookmarkedAyahKeys
            val currentLifetime = prefs[Keys.DHIKR_LIFETIME] ?: 0
            prefs[Keys.DHIKR_LIFETIME] = maxOf(currentLifetime, payload.dhikrLifetimeCount.coerceAtLeast(0))
        }
    }
}

object CustomPushReminderCodec {
    fun encode(items: List<CustomPushReminder>): String {
        return items.take(100).joinToString("\n") { item ->
            val fields = listOf(
                encodeText(item.id),
                encodeText(item.titleArabic),
                encodeText(item.bodyArabic),
                item.hour24.coerceIn(0, 23).toString(),
                item.minute.coerceIn(0, 59).toString(),
                item.enabled.toString(),
                encodeText(item.targetRoute)
            )
            fields.joinToString("|")
        }
    }

    fun decode(raw: String): List<CustomPushReminder> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 7) return@mapNotNull null
                val id = decodeText(parts[0]).ifBlank { return@mapNotNull null }
                val title = decodeText(parts[1])
                val body = decodeText(parts[2])
                val hour = parts[3].toIntOrNull()?.coerceIn(0, 23) ?: return@mapNotNull null
                val minute = parts[4].toIntOrNull()?.coerceIn(0, 59) ?: return@mapNotNull null
                val enabled = parts[5].toBooleanStrictOrNull() ?: true
                val route = ReminderTargetDestination.fromRoute(decodeText(parts[6])).route
                CustomPushReminder(
                    id = id,
                    titleArabic = title,
                    bodyArabic = body,
                    hour24 = hour,
                    minute = minute,
                    enabled = enabled,
                    targetRoute = route
                )
            }
            .toList()
    }

    private fun encodeText(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))

    private fun decodeText(encoded: String): String = runCatching {
        String(Base64.getUrlDecoder().decode(encoded), Charsets.UTF_8)
    }.getOrDefault("")
}
