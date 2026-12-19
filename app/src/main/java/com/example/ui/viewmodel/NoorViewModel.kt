package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupRestoreSummary
import com.example.data.local.JournalEntryEntity
import com.example.data.local.NoorDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPreferencesState
import com.example.data.update.AppUpdateUiState
import com.example.domain.engine.AmbientSoundEngine
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.AmbientSoundscape
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.engine.QuranAudioController
import com.example.domain.model.CustomPushReminder
import com.example.domain.model.DhikrPreset
import com.example.domain.model.KnowledgeCategory
import com.example.domain.model.KnowledgeEntry
import com.example.domain.model.OverlayCustomizationSettings
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerReminderOffset
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.QuranAudioDownloadState
import com.example.domain.model.RecitationState
import com.example.domain.model.Reciter
import com.example.domain.model.ReflectionMood
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderSettingsState
import com.example.domain.model.Surah
import com.example.domain.overlay.FloatingAthkarOverlayService
import com.example.membership.MembershipRepository
import com.example.membership.MembershipUiState
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.NoorLightingMode
import com.example.ui.viewmodel.coordinators.DhikrJournalCoordinator
import com.example.ui.viewmodel.coordinators.PrayerRemindersCoordinator
import com.example.ui.viewmodel.coordinators.QuranFeatureCoordinator
import com.example.ui.viewmodel.coordinators.SettingsSyncCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Slim root ViewModel composing feature-scoped coordinators ([QuranFeatureCoordinator],
 * [PrayerRemindersCoordinator], [DhikrJournalCoordinator], [SettingsSyncCoordinator])
 * while maintaining stable reactive UI state contracts.
 */
class NoorViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsManager = PreferencesManager(application)
    private val database = NoorDatabase.getInstance(application)
    private val journalDao = database.journalDao()
    private val wirdDao = database.wirdDao()
    private val bookmarkDao = database.bookmarkDao()
    private val quranTafsirDao = database.quranTafsirDao()

    private val audioController = QuranAudioController(application, viewModelScope)
    private val ambientSoundEngine = AmbientSoundEngine(viewModelScope)
    private val membershipRepository = MembershipRepository(application, prefsManager)

    private val todayKey = MutableStateFlow(PrayerTimeCalculator.currentDateKey())

    val preferences: StateFlow<UserPreferencesState> = prefsManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferencesState())

    val reminderSettings: StateFlow<ReminderSettingsState> = prefsManager.reminderSettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReminderSettingsState())

    val overlaySettings: StateFlow<OverlayCustomizationSettings> = combine(
        prefsManager.overlaySettingsFlow,
        FloatingAthkarOverlayService.isRunningFlow
    ) { settings, running ->
        settings.copy(isOverlayActive = running)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, OverlayCustomizationSettings())

    val quranCoordinator = QuranFeatureCoordinator(
        application = application,
        scope = viewModelScope,
        prefsManager = prefsManager,
        preferences = preferences,
        quranTafsirDao = quranTafsirDao,
        journalDao = journalDao,
        audioController = audioController,
        ambientSoundEngine = ambientSoundEngine
    )

    val prayerCoordinator = PrayerRemindersCoordinator(
        application = application,
        scope = viewModelScope,
        prefsManager = prefsManager,
        preferences = preferences,
        membershipUiState = membershipRepository.uiState,
        todayKey = todayKey
    )

    val dhikrCoordinator = DhikrJournalCoordinator(
        application = application,
        scope = viewModelScope,
        prefsManager = prefsManager,
        membershipUiState = membershipRepository.uiState,
        overlaySettings = overlaySettings,
        journalDao = journalDao,
        wirdDao = wirdDao,
        bookmarkDao = bookmarkDao,
        ambientSoundEngine = ambientSoundEngine,
        todayKey = todayKey
    )

    val settingsCoordinator = SettingsSyncCoordinator(
        application = application,
        scope = viewModelScope,
        prefsManager = prefsManager,
        preferences = preferences,
        journalDao = journalDao,
        membershipRepository = membershipRepository,
        ambientSoundEngine = ambientSoundEngine,
        onStopRecitationBeforeAmbient = quranCoordinator::stopRecitationBeforeAmbientPlayback
    )

    val membershipUiState: StateFlow<MembershipUiState> = settingsCoordinator.membershipUiState
    val recitationState: StateFlow<RecitationState> = quranCoordinator.recitationState
    val sleepTimerRemainingSeconds: StateFlow<Int?> = quranCoordinator.sleepTimerRemainingSeconds
    val quranAudioDownloadState: StateFlow<QuranAudioDownloadState> = quranCoordinator.quranAudioDownloadState
    val ambientSoundState: StateFlow<AmbientSoundState> = settingsCoordinator.ambientSoundState
    val compassAzimuth: StateFlow<Float?> = prayerCoordinator.compassAzimuth
    val hasCompassHardware: Boolean get() = prayerCoordinator.hasCompassHardware
    val prayerSchedule: StateFlow<PrayerSchedule> = prayerCoordinator.prayerSchedule
    val journalEntries: StateFlow<List<JournalEntryEntity>> = dhikrCoordinator.journalEntries
    val completedWirdIds: StateFlow<Set<String>> = dhikrCoordinator.completedWirdIds
    val activeWirdDaysCount: StateFlow<Int> = dhikrCoordinator.activeWirdDaysCount
    val bookmarkedKnowledgeIds: StateFlow<Set<String>> = dhikrCoordinator.bookmarkedKnowledgeIds
    val selectedSurahId: StateFlow<Int?> = quranCoordinator.selectedSurahId
    val requestedAyahScroll: StateFlow<Int?> = quranCoordinator.requestedAyahScroll
    val quranSearchQuery: StateFlow<String> = quranCoordinator.quranSearchQuery
    val quranSurahs: StateFlow<List<Surah>> = quranCoordinator.quranSurahs
    val isQuranLoading: StateFlow<Boolean> = quranCoordinator.isQuranLoading
    val quranLoadError: StateFlow<String?> = quranCoordinator.quranLoadError
    val isTafsirLoading: StateFlow<Boolean> = quranCoordinator.isTafsirLoading
    val tafsirLoadError: StateFlow<String?> = quranCoordinator.tafsirLoadError
    val knowledgeCategory: StateFlow<KnowledgeCategory> = dhikrCoordinator.knowledgeCategory
    val knowledgeSearchQuery: StateFlow<String> = dhikrCoordinator.knowledgeSearchQuery
    val showOnlyBookmarkedKnowledge: StateFlow<Boolean> = dhikrCoordinator.showOnlyBookmarkedKnowledge
    val locationFeedback: StateFlow<String?> = prayerCoordinator.locationFeedback
    val appUpdateState: StateFlow<AppUpdateUiState> = settingsCoordinator.appUpdateState

    init {
        quranCoordinator.initialize()
        prayerCoordinator.initialize()
        settingsCoordinator.initialize()
    }

    fun startCompass() = prayerCoordinator.startCompass()
    fun stopCompass() = prayerCoordinator.stopCompass()

    fun cycleLightingMode() = settingsCoordinator.cycleLightingMode()
    fun setLightingMode(mode: NoorLightingMode) = settingsCoordinator.setLightingMode(mode)
    fun setAppLanguage(language: AppLanguage) = settingsCoordinator.setAppLanguage(language)
    fun selectUiFont(fontId: String) = settingsCoordinator.selectUiFont(fontId)
    fun setUiTextScale(scale: Float) = settingsCoordinator.setUiTextScale(scale)
    fun setSmartHapticsEnabled(enabled: Boolean) = settingsCoordinator.setSmartHapticsEnabled(enabled)
    fun setTelemetryEnabled(enabled: Boolean) = settingsCoordinator.setTelemetryEnabled(enabled)

    fun checkForAppUpdates(silent: Boolean = false) = settingsCoordinator.checkForAppUpdates(silent)
    fun downloadVerifiedAppUpdate() = settingsCoordinator.downloadVerifiedAppUpdate()
    fun clearAppUpdateDownloadError() = settingsCoordinator.clearAppUpdateDownloadError()

    fun openSurah(surahId: Int, targetAyahNumber: Int? = null) =
        quranCoordinator.openSurah(surahId, targetAyahNumber)

    fun consumeRequestedAyahScroll() = quranCoordinator.consumeRequestedAyahScroll()
    fun closeSurahReader() = quranCoordinator.closeSurahReader()
    fun retryTafsir() = quranCoordinator.retryTafsir()
    fun updateQuranSearch(query: String) = quranCoordinator.updateQuranSearch(query)
    fun adjustQuranFontSize(deltaSp: Float) = quranCoordinator.adjustQuranFontSize(deltaSp)
    fun toggleQuranReadingMode() = quranCoordinator.toggleQuranReadingMode()
    fun toggleQuranSepiaMode() = quranCoordinator.toggleQuranSepiaMode()
    suspend fun exportBackupJson(): String = settingsCoordinator.exportBackupJson()
    suspend fun importBackupJson(rawJson: String): Result<BackupRestoreSummary> =
        settingsCoordinator.importBackupJson(rawJson)

    fun toggleBookmarkedAyah(surahId: Int, ayahNumber: Int) =
        quranCoordinator.toggleBookmarkedAyah(surahId, ayahNumber)

    fun toggleFavoriteSurah(surahId: Int) = quranCoordinator.toggleFavoriteSurah(surahId)

    fun saveAyahReflectionToJournal(
        surahNameArabic: String,
        ayahNumber: Int,
        ayahText: String,
        noteBody: String
    ) = quranCoordinator.saveAyahReflectionToJournal(surahNameArabic, ayahNumber, ayahText, noteBody)

    fun markAyahRead(surahId: Int, ayahNumber: Int) = quranCoordinator.markAyahRead(surahId, ayahNumber)
    fun selectReciter(reciter: Reciter) = quranCoordinator.selectReciter(reciter)
    fun toggleFavoriteReciter(reciterId: String) = quranCoordinator.toggleFavoriteReciter(reciterId)
    fun setQuranPlaybackSpeed(speed: Float) = quranCoordinator.setQuranPlaybackSpeed(speed)
    fun cycleQuranRepeatMode() = quranCoordinator.cycleQuranRepeatMode()
    fun updateQuranHifzLoop(
        enabled: Boolean,
        startAyah: Int,
        endAyah: Int,
        repeatPerAyah: Int,
        maxAyahInSurah: Int
    ) = quranCoordinator.updateQuranHifzLoop(enabled, startAyah, endAyah, repeatPerAyah, maxAyahInSurah)

    fun playNextAyah(surah: Surah) = quranCoordinator.playNextAyah(surah)
    fun playPreviousAyah(surah: Surah) = quranCoordinator.playPreviousAyah(surah)
    fun seekRecitation(fraction: Float) = quranCoordinator.seekRecitation(fraction)
    fun playOrToggleAyah(surah: Surah, ayahNumber: Int) = quranCoordinator.playOrToggleAyah(surah, ayahNumber)
    fun stopRecitation() = quranCoordinator.stopRecitation()

    fun refreshQuranAudioDownload(surah: Surah, reciter: Reciter) =
        quranCoordinator.refreshQuranAudioDownload(surah, reciter)

    fun downloadQuranSurahAudio(surah: Surah, reciter: Reciter) =
        quranCoordinator.downloadQuranSurahAudio(surah, reciter)

    fun cancelQuranSurahAudioDownload(surah: Surah, reciter: Reciter) =
        quranCoordinator.cancelQuranSurahAudioDownload(surah, reciter)

    fun deleteQuranSurahAudio(surah: Surah, reciter: Reciter) =
        quranCoordinator.deleteQuranSurahAudio(surah, reciter)

    fun setRecitationSleepTimerMinutes(minutes: Int?) =
        quranCoordinator.setRecitationSleepTimerMinutes(minutes)

    fun stopAudioForBackground() = settingsCoordinator.stopAudioForBackground()

    fun selectCity(cityId: String) = prayerCoordinator.selectCity(cityId)
    fun selectCalculationMethod(method: PrayerCalculationMethod) = prayerCoordinator.selectCalculationMethod(method)
    fun fetchCoarseLocation() = prayerCoordinator.fetchCoarseLocation()
    fun setLocationDeniedFeedback() = prayerCoordinator.setLocationDeniedFeedback()

    fun setCustomReminder(
        kind: ReminderKind,
        enabled: Boolean,
        hour24: Int,
        minute: Int,
        customMessage: String? = null
    ) = prayerCoordinator.setCustomReminder(kind, enabled, hour24, minute, customMessage)

    fun upsertCustomPushReminder(reminder: CustomPushReminder) =
        prayerCoordinator.upsertCustomPushReminder(reminder)

    fun toggleCustomPushReminder(id: String) = prayerCoordinator.toggleCustomPushReminder(id)
    fun deleteCustomPushReminder(id: String) = prayerCoordinator.deleteCustomPushReminder(id)
    fun scheduleSunnahFastingReminder() = prayerCoordinator.scheduleSunnahFastingReminder()
    fun toggleAutoPrayerReminder(key: PrayerKey) = prayerCoordinator.toggleAutoPrayerReminder(key)
    fun setPrayerReminderOffset(offset: PrayerReminderOffset) = prayerCoordinator.setPrayerReminderOffset(offset)
    fun rescheduleRemindersOnPermissionChange() = prayerCoordinator.rescheduleRemindersOnPermissionChange()
    fun sendTestReminderNotification(
        titleArabic: String = "نُور الأَبَد • تذكير تجريبي",
        bodyArabic: String = "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾ — التنبيهات المجدولة تعمل بدقة."
    ) = prayerCoordinator.sendTestReminderNotification(titleArabic, bodyArabic)

    fun activateAmbientFromEntryGesture() = settingsCoordinator.activateAmbientFromEntryGesture()
    fun toggleAmbientMute() = settingsCoordinator.toggleAmbientMute()
    fun cycleAmbientSoundscape() = settingsCoordinator.cycleAmbientSoundscape()
    fun selectAmbientSoundscape(soundscape: AmbientSoundscape) = settingsCoordinator.selectAmbientSoundscape(soundscape)

    suspend fun incrementDhikr(): Boolean = dhikrCoordinator.incrementDhikr()
    fun resetDhikrCount() = dhikrCoordinator.resetDhikrCount()
    fun selectDhikrPreset(preset: DhikrPreset) = dhikrCoordinator.selectDhikrPreset(preset)
    fun setDhikrTarget(target: Int) = dhikrCoordinator.setDhikrTarget(target)

    fun setKnowledgeCategory(category: KnowledgeCategory) = dhikrCoordinator.setKnowledgeCategory(category)
    fun setKnowledgeSearch(query: String) = dhikrCoordinator.setKnowledgeSearch(query)
    fun toggleBookmarkedFilter() = dhikrCoordinator.toggleBookmarkedFilter()
    fun toggleBookmark(entry: KnowledgeEntry) = dhikrCoordinator.toggleBookmark(entry)

    fun toggleWirdHabit(habitId: String) = dhikrCoordinator.toggleWirdHabit(habitId)
    fun addJournalReflection(title: String, body: String, mood: ReflectionMood) =
        dhikrCoordinator.addJournalReflection(title, body, mood)

    fun deleteJournalEntry(id: Long) = dhikrCoordinator.deleteJournalEntry(id)
    fun selectKhatmahTargetDays(days: Int) = dhikrCoordinator.selectKhatmahTargetDays(days)
    fun toggleKhatmahJuz(juzNumber: Int) = dhikrCoordinator.toggleKhatmahJuz(juzNumber)
    fun resetKhatmahProgress() = dhikrCoordinator.resetKhatmahProgress()
    fun toggleFavoriteAsma(asmaId: Int) = dhikrCoordinator.toggleFavoriteAsma(asmaId)

    fun selectOverlayStyle(styleId: Int) = dhikrCoordinator.selectOverlayStyle(styleId)
    fun setOverlayOpacity(opacity: Float) = dhikrCoordinator.setOverlayOpacity(opacity)
    fun setOverlayFontSize(fontSizeSp: Float) = dhikrCoordinator.setOverlayFontSize(fontSizeSp)
    fun setOverlayDuration(seconds: Int) = dhikrCoordinator.setOverlayDuration(seconds)
    fun setOverlayRepeatInterval(seconds: Int) = dhikrCoordinator.setOverlayRepeatInterval(seconds)
    fun setOverlayHaptic(enabled: Boolean) = dhikrCoordinator.setOverlayHaptic(enabled)
    fun launchLiveOverlayTest() = dhikrCoordinator.launchLiveOverlayTest()
    fun stopLiveOverlay() = dhikrCoordinator.stopLiveOverlay()

    fun refreshMembershipOnForeground() = settingsCoordinator.refreshMembershipOnForeground()
    fun refreshMembershipStatus() = settingsCoordinator.refreshMembershipStatus()
    fun signInMember(email: String, password: String) = settingsCoordinator.signInMember(email, password)
    fun signUpMember(email: String, password: String, displayName: String) =
        settingsCoordinator.signUpMember(email, password, displayName)

    fun sendMemberPasswordReset(email: String) = settingsCoordinator.sendMemberPasswordReset(email)
    fun signOutMember() = settingsCoordinator.signOutMember()
    fun uploadCloudProgress() = settingsCoordinator.uploadCloudProgress()
    fun restoreCloudProgress() = settingsCoordinator.restoreCloudProgress()
    fun requestMembershipCheckout(planId: String) = settingsCoordinator.requestMembershipCheckout(planId)
    fun clearMembershipFeedback() = settingsCoordinator.clearMembershipFeedback()

    override fun onCleared() {
        super.onCleared()
        quranCoordinator.release()
        prayerCoordinator.release()
        settingsCoordinator.release()
    }
}
