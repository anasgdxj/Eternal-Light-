package com.example.ui.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupRestoreSummary
import com.example.data.backup.NoorBackupManager
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.CuratedQuranData
import com.example.data.local.JournalEntryEntity
import com.example.data.local.KnowledgeBookmarkEntity
import com.example.data.local.NoorDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.QuranEncTafsirRepository
import com.example.data.local.QuranTextRepository
import com.example.data.local.QuranAudioDownloadRepository
import com.example.data.local.UserPreferencesState
import com.example.data.local.DailyWirdCompletionEntity
import com.example.domain.engine.AmbientSoundEngine
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.AmbientSoundscape
import com.example.domain.engine.CompassSensorManager
import com.example.domain.engine.LocationFixPolicy
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.engine.QuranAudioController
import com.example.domain.model.CityLocation
import com.example.domain.model.CustomPushReminder
import com.example.domain.model.DhikrPreset
import com.example.domain.model.KnowledgeCategory
import com.example.domain.model.KnowledgeEntry
import com.example.domain.model.OverlayCustomizationSettings
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerReminderOffset
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.RecitationState
import com.example.domain.model.QuranAudioDownloadState
import com.example.domain.model.Reciter
import com.example.domain.model.ReflectionMood
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderSettingsState
import com.example.domain.model.Surah
import kotlinx.coroutines.Job
import com.example.BuildConfig
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateUiState
import com.example.data.update.UpdateCheckResult
import com.example.domain.notifications.NoorNotificationHelper
import com.example.domain.notifications.ReminderScheduler
import com.example.domain.overlay.FloatingAthkarOverlayService
import com.example.membership.MembershipCachePolicy
import com.example.membership.MembershipRepository
import com.example.membership.MembershipUiState
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.NoorLightingMode
import com.example.widget.NoorHomeWidgetUpdater
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.TimeZone

class NoorViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsManager = PreferencesManager(application)
    private val database = NoorDatabase.getInstance(application)
    private val journalDao = database.journalDao()
    private val wirdDao = database.wirdDao()
    private val bookmarkDao = database.bookmarkDao()
    private val quranTafsirDao = database.quranTafsirDao()
    private val quranTafsirRepository = QuranEncTafsirRepository(quranTafsirDao)
    private var tafsirLoadJob: Job? = null
    private var tafsirLoadGeneration: Long = 0L

    private val quranAudioDownloadRepository = QuranAudioDownloadRepository(application)
    private val audioController = QuranAudioController(application, viewModelScope)
    private val ambientSoundEngine = AmbientSoundEngine(viewModelScope)
    private val compassManager = CompassSensorManager(application)
    private val membershipRepository = MembershipRepository(application, prefsManager)

    val membershipUiState: StateFlow<MembershipUiState> = membershipRepository.uiState

    private val _todayKey = MutableStateFlow(PrayerTimeCalculator.currentDateKey())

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

    val recitationState: StateFlow<RecitationState> = audioController.state
    val sleepTimerRemainingSeconds: StateFlow<Int?> = audioController.sleepTimerRemainingSeconds

    private val _quranAudioDownloadState = MutableStateFlow(QuranAudioDownloadState())
    val quranAudioDownloadState: StateFlow<QuranAudioDownloadState> =
        _quranAudioDownloadState.asStateFlow()
    private var quranAudioDownloadJob: Job? = null
    private var quranAudioDownloadStateGeneration: Long = 0L
    val ambientSoundState: StateFlow<AmbientSoundState> = ambientSoundEngine.state

    val compassAzimuth: StateFlow<Float?> = compassManager.azimuthDegrees
    val hasCompassHardware: Boolean get() = compassManager.hasCompassHardware

    private val _tickerMillis = MutableStateFlow(System.currentTimeMillis())

    val prayerSchedule: StateFlow<PrayerSchedule> = combine(
        preferences,
        _tickerMillis
    ) { prefs, nowMillis ->
        val fallbackCity = CuratedIslamicRepository.cities.firstOrNull { it.id == prefs.selectedCityId }
            ?: CuratedIslamicRepository.cities.first()

        val activeCity = if (prefs.useGpsCoordinates && prefs.gpsLatitude != null && prefs.gpsLongitude != null) {
            CityLocation(
                id = "gps",
                nameArabic = "موقعك الحالي",
                countryArabic = "تحديد جغرافي تلقائي",
                latitude = prefs.gpsLatitude,
                longitude = prefs.gpsLongitude,
                timeZoneId = TimeZone.getDefault().id
            )
        } else {
            fallbackCity
        }

        PrayerTimeCalculator.computeSchedule(
            city = activeCity,
            method = prefs.calculationMethod,
            isFromGps = prefs.useGpsCoordinates && prefs.gpsLatitude != null,
            nowMillis = nowMillis
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PrayerTimeCalculator.computeSchedule(
            city = CuratedIslamicRepository.cities.first(),
            method = PrayerCalculationMethod.UMM_AL_QURA,
            isFromGps = false
        )
    )

    val journalEntries: StateFlow<List<JournalEntryEntity>> = journalDao.observeEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val completedWirdIds: StateFlow<Set<String>> = _todayKey
        .flatMapLatest { dateKey -> wirdDao.observeCompletedHabitIds(dateKey) }
        .map { completedIds -> completedIds.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val activeWirdDaysCount: StateFlow<Int> = wirdDao.observeActiveDaysCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val bookmarkedKnowledgeIds: StateFlow<Set<String>> = bookmarkDao.observeBookmarkedIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Quran selection state
    private val _selectedSurahId = MutableStateFlow<Int?>(null)
    val selectedSurahId: StateFlow<Int?> = _selectedSurahId.asStateFlow()

    private val _requestedAyahScroll = MutableStateFlow<Int?>(null)
    val requestedAyahScroll: StateFlow<Int?> = _requestedAyahScroll.asStateFlow()

    private val _quranSearchQuery = MutableStateFlow("")
    val quranSearchQuery: StateFlow<String> = _quranSearchQuery.asStateFlow()

    private val _quranSurahs = MutableStateFlow<List<Surah>>(emptyList())
    val quranSurahs: StateFlow<List<Surah>> = _quranSurahs.asStateFlow()

    private val _isQuranLoading = MutableStateFlow(true)
    val isQuranLoading: StateFlow<Boolean> = _isQuranLoading.asStateFlow()

    private val _quranLoadError = MutableStateFlow<String?>(null)
    val quranLoadError: StateFlow<String?> = _quranLoadError.asStateFlow()

    private val _isTafsirLoading = MutableStateFlow(false)
    val isTafsirLoading: StateFlow<Boolean> = _isTafsirLoading.asStateFlow()

    private val _tafsirLoadError = MutableStateFlow<String?>(null)
    val tafsirLoadError: StateFlow<String?> = _tafsirLoadError.asStateFlow()

    // Knowledge filter state
    private val _knowledgeCategory = MutableStateFlow(KnowledgeCategory.ALL)
    val knowledgeCategory: StateFlow<KnowledgeCategory> = _knowledgeCategory.asStateFlow()

    private val _knowledgeSearchQuery = MutableStateFlow("")
    val knowledgeSearchQuery: StateFlow<String> = _knowledgeSearchQuery.asStateFlow()

    private val _showOnlyBookmarkedKnowledge = MutableStateFlow(false)
    val showOnlyBookmarkedKnowledge: StateFlow<Boolean> = _showOnlyBookmarkedKnowledge.asStateFlow()

    // Location permission status message
    private val _locationFeedback = MutableStateFlow<String?>(null)
    val locationFeedback: StateFlow<String?> = _locationFeedback.asStateFlow()
    private var locationRequestCancellation: CancellationTokenSource? = null

    // App update state preserved across navigation
    private val _appUpdateState = MutableStateFlow(AppUpdateUiState())
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()
    private var appUpdateCheckJob: Job? = null
    private var appUpdateDownloadJob: Job? = null

    init {
        audioController.configureSurahNavigation(
            onResolveNextSurah = { currentSurahId ->
                _quranSurahs.value.firstOrNull { it.id == currentSurahId + 1 }
            },
            onResolvePreviousSurah = { currentSurahId ->
                _quranSurahs.value.firstOrNull { it.id == currentSurahId - 1 }
            },
            onPositionChanged = { playingSurah, playingAyah ->
                markAyahRead(playingSurah.id, playingAyah)
                val currentlyViewingSurahId = _selectedSurahId.value
                if (currentlyViewingSurahId != null && currentlyViewingSurahId != playingSurah.id) {
                    openSurah(playingSurah.id, playingAyah)
                }
            }
        )
        viewModelScope.launch {
            preferences.collect { prefs ->
                audioController.setPlaybackSpeed(prefs.quranPlaybackSpeed)
            }
        }
        viewModelScope.launch {
            _isQuranLoading.value = true
            _quranLoadError.value = null
            try {
                _quranSurahs.value = QuranTextRepository(getApplication()).loadSurahs()
                _selectedSurahId.value?.let(::loadTafsirForSurah)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _quranLoadError.value = "تعذر تحميل بيانات المصحف المحلي. تحقق من ملفات بيانات القرآن داخل التطبيق."
            } finally {
                _isQuranLoading.value = false
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val now = System.currentTimeMillis()
                _tickerMillis.value = now
                _todayKey.value = PrayerTimeCalculator.currentDateKey()
            }
        }
        checkForAppUpdates(silent = true)
        viewModelScope.launch {
            val isArabic = prefsManager.preferencesFlow.first().appLanguage == AppLanguage.AR
            membershipRepository.initializeAndSync(isArabic = isArabic)
        }
        viewModelScope.launch(Dispatchers.IO) {
            val initialPrefs = prefsManager.preferencesFlow.first()
            val initialReminders = prefsManager.reminderSettingsFlow.first()
            if (initialReminders.activeCount > 0) {
                ReminderScheduler.rescheduleAll(getApplication(), initialPrefs, initialReminders)
            }
        }
    }

    fun startCompass() {
        compassManager.start()
    }

    fun stopCompass() {
        compassManager.stop()
    }

    fun cycleLightingMode() {
        val current = preferences.value.lightingMode
        val next = when (current) {
            NoorLightingMode.SACRED_NIGHT -> NoorLightingMode.MORNING_LIGHT
            NoorLightingMode.MORNING_LIGHT -> NoorLightingMode.AUTO_TIME
            NoorLightingMode.AUTO_TIME -> NoorLightingMode.SACRED_NIGHT
        }
        viewModelScope.launch {
            prefsManager.setLightingMode(next)
            NoorHomeWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun setLightingMode(mode: NoorLightingMode) {
        viewModelScope.launch {
            prefsManager.setLightingMode(mode)
            NoorHomeWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsManager.setAppLanguage(language) }
    }

    fun selectUiFont(fontId: String) {
        val plusActive = membershipUiState.value.isPlusActive
        if (!MembershipCachePolicy.isFontAllowed(fontId, plusActive)) {
            return
        }
        viewModelScope.launch { prefsManager.setUiFontId(fontId) }
    }

    fun setUiTextScale(scale: Float) {
        viewModelScope.launch { prefsManager.setUiTextScale(scale) }
    }

    fun setSmartHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setSmartHapticsEnabled(enabled) }
    }

    fun setTelemetryEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setTelemetryEnabled(enabled) }
    }

    // ---- In-App Update Actions ----
    fun checkForAppUpdates(silent: Boolean = false) {
        if (appUpdateCheckJob?.isActive == true || _appUpdateState.value.isDownloading) return

        appUpdateCheckJob = viewModelScope.launch {
            _appUpdateState.update {
                it.copy(
                    isChecking = true,
                    downloadErrorArabic = null
                )
            }
            val result = AppUpdateChecker.check(
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE,
                expectedPackage = BuildConfig.APPLICATION_ID
            )

            val cachedApk = if (result is UpdateCheckResult.Available) {
                withContext(Dispatchers.IO) {
                    AppUpdateChecker.findCachedVerifiedApk(result, getApplication<Application>().cacheDir)
                }
            } else {
                null
            }

            _appUpdateState.update { current ->
                if (silent && result is UpdateCheckResult.Failed && current.checkResult == null) {
                    current.copy(isChecking = false)
                } else {
                    current.copy(
                        checkResult = result,
                        isChecking = false,
                        verifiedApkFile = cachedApk,
                        totalBytes = (result as? UpdateCheckResult.Available)?.sizeBytes ?: 0L,
                        downloadedBytes = if (cachedApk != null && result is UpdateCheckResult.Available) {
                            result.sizeBytes
                        } else {
                            0L
                        },
                        checkedAtMillis = System.currentTimeMillis()
                    )
                }
            }
        }
    }

    fun downloadVerifiedAppUpdate() {
        val available = _appUpdateState.value.checkResult as? UpdateCheckResult.Available ?: return
        if (appUpdateDownloadJob?.isActive == true || _appUpdateState.value.isDownloading) return

        appUpdateDownloadJob = viewModelScope.launch {
            _appUpdateState.update {
                it.copy(
                    isDownloading = true,
                    downloadedBytes = 0L,
                    totalBytes = available.sizeBytes,
                    downloadErrorArabic = null
                )
            }
            try {
                val verifiedFile = AppUpdateChecker.downloadAndVerify(
                    update = available,
                    cacheDir = getApplication<Application>().cacheDir,
                    onProgress = { downloaded, total ->
                        _appUpdateState.update { state ->
                            state.copy(
                                downloadedBytes = downloaded,
                                totalBytes = total
                            )
                        }
                    }
                )
                _appUpdateState.update {
                    it.copy(
                        isDownloading = false,
                        downloadedBytes = available.sizeBytes,
                        totalBytes = available.sizeBytes,
                        verifiedApkFile = verifiedFile,
                        downloadErrorArabic = null
                    )
                }
            } catch (cancelled: CancellationException) {
                _appUpdateState.update {
                    it.copy(isDownloading = false)
                }
                throw cancelled
            } catch (_: SecurityException) {
                _appUpdateState.update {
                    it.copy(
                        isDownloading = false,
                        verifiedApkFile = null,
                        downloadErrorArabic = "تعذر مطابقة التوقيع الرقمي (SHA-256) للملف. يمكنك التنزيل من الموقع الرسمي أو إعادة المحاولة."
                    )
                }
            } catch (_: Exception) {
                _appUpdateState.update {
                    it.copy(
                        isDownloading = false,
                        downloadErrorArabic = "تعذر إكمال تنزيل ملف التحديث. تحقق من اتصالك بالإنترنت ثم أعد المحاولة."
                    )
                }
            }
        }
    }

    fun clearAppUpdateDownloadError() {
        _appUpdateState.update { it.copy(downloadErrorArabic = null) }
    }

    // ---- Quran Actions ----
    fun openSurah(surahId: Int, targetAyahNumber: Int? = null) {
        _selectedSurahId.value = surahId
        val resolvedAyah = targetAyahNumber?.coerceAtLeast(1)
            ?: if (preferences.value.lastReadSurahId == surahId) {
                preferences.value.lastReadAyahNumber.coerceAtLeast(1)
            } else {
                1
            }
        _requestedAyahScroll.value = resolvedAyah
        viewModelScope.launch {
            prefsManager.setLastRead(surahId, resolvedAyah)
            NoorHomeWidgetUpdater.refreshQuran(getApplication())
        }
        loadTafsirForSurah(surahId)
    }

    fun consumeRequestedAyahScroll() {
        _requestedAyahScroll.value = null
    }

    fun closeSurahReader() {
        _selectedSurahId.value = null
        _requestedAyahScroll.value = null
        tafsirLoadGeneration += 1L
        tafsirLoadJob?.cancel()
        _isTafsirLoading.value = false
    }

    fun retryTafsir() {
        _selectedSurahId.value?.let(::loadTafsirForSurah)
    }

    private fun loadTafsirForSurah(surahId: Int) {
        val surah = _quranSurahs.value.firstOrNull { it.id == surahId } ?: return
        val generation = ++tafsirLoadGeneration
        tafsirLoadJob?.cancel()
        tafsirLoadJob = viewModelScope.launch {
            if (generation != tafsirLoadGeneration) return@launch
            _isTafsirLoading.value = true
            _tafsirLoadError.value = null
            try {
                val cached = quranTafsirDao.getSurahTafsir(surahId)
                    .sortedBy { it.ayahNumber }
                if (generation != tafsirLoadGeneration) return@launch

                val completeCache = cached.takeIf { rows ->
                    rows.size == surah.ayahCount &&
                        rows.map { it.ayahNumber } == (1..surah.ayahCount).toList()
                }

                if (completeCache != null) {
                    applyTafsirRows(surahId, completeCache)
                    if (quranTafsirRepository.isCacheFresh(completeCache, surah.ayahCount)) {
                        return@launch
                    }
                }

                try {
                    val refreshed = quranTafsirRepository.refreshSurah(
                        surahId = surahId,
                        expectedAyahCount = surah.ayahCount
                    )
                    if (generation != tafsirLoadGeneration) return@launch
                    applyTafsirRows(surahId, refreshed)
                    _tafsirLoadError.value = null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    if (generation == tafsirLoadGeneration) {
                        _tafsirLoadError.value = if (completeCache != null) {
                            "تعذر تحديث التفسير من QuranEnc حالياً؛ تعرض النسخة المحفوظة على جهازك."
                        } else {
                            "تعذر تحميل التفسير. تحقق من اتصال الإنترنت ثم أعد المحاولة."
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == tafsirLoadGeneration) {
                    _tafsirLoadError.value =
                        "تعذر قراءة بيانات التفسير المحفوظة. يمكنك إعادة المحاولة."
                }
            } finally {
                if (generation == tafsirLoadGeneration) {
                    _isTafsirLoading.value = false
                }
            }
        }
    }

    private fun applyTafsirRows(
        surahId: Int,
        rows: List<com.example.data.local.QuranTafsirCacheEntity>
    ) {
        val byAyahNumber = rows.associateBy { it.ayahNumber }
        val source = "${QuranEncTafsirRepository.SOURCE_NAME} — ${QuranEncTafsirRepository.SOURCE_SITE}، الإصدار ${rows.firstOrNull()?.sourceVersion ?: QuranEncTafsirRepository.SOURCE_VERSION} (${QuranEncTafsirRepository.SOURCE_VERSION_DATE})"

        _quranSurahs.value = _quranSurahs.value.map { surah ->
            if (surah.id != surahId) {
                surah
            } else {
                surah.copy(
                    ayahs = surah.ayahs.map { ayah ->
                        val tafsir = byAyahNumber[ayah.numberInSurah]
                        if (tafsir == null) {
                            ayah
                        } else {
                            ayah.copy(
                                tafsirText = tafsir.tafsirText,
                                tafsirFootnotes = tafsir.footnotes,
                                tafsirSource = source
                            )
                        }
                    }
                )
            }
        }
    }

    fun updateQuranSearch(query: String) {
        _quranSearchQuery.value = query
    }

    fun adjustQuranFontSize(deltaSp: Float) {
        val next = (preferences.value.quranFontSizeSp + deltaSp).coerceIn(18f, 36f)
        viewModelScope.launch { prefsManager.setQuranFontSize(next) }
    }

    fun toggleQuranReadingMode() {
        viewModelScope.launch {
            prefsManager.setQuranContinuousMushafMode(!preferences.value.quranContinuousMushafMode)
        }
    }

    fun toggleQuranSepiaMode() {
        viewModelScope.launch {
            prefsManager.setQuranSepiaMode(!preferences.value.quranSepiaMode)
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val currentPrefs = prefsManager.preferencesFlow.first()
        val entries = journalDao.getAllEntriesSnapshot()
        NoorBackupManager.encodeToJson(
            prefs = currentPrefs,
            journalEntries = entries
        )
    }

    suspend fun importBackupJson(rawJson: String): Result<BackupRestoreSummary> =
        withContext(Dispatchers.IO) {
            val decoded = NoorBackupManager.decodeFromJson(rawJson)
            decoded.map { payload ->
                val (addedBookmarks, addedJuz) = prefsManager.mergeRestoredBackup(payload)
                val existingEntries = journalDao.getAllEntriesSnapshot()
                val existingFingerprints = existingEntries
                    .map { "${it.title}|${it.body}" }
                    .toMutableSet()
                var restoredJournals = 0
                payload.journalEntries.forEach { record ->
                    val fp = "${record.title}|${record.body}"
                    if (existingFingerprints.add(fp)) {
                        journalDao.insertEntry(
                            JournalEntryEntity(
                                title = record.title,
                                body = record.body,
                                moodKey = record.moodKey,
                                hijriDate = record.hijriDate.ifBlank {
                                    PrayerTimeCalculator.formatHijriDateArabic()
                                },
                                createdAtMillis = record.createdAtMillis
                            )
                        )
                        restoredJournals += 1
                    }
                }
                NoorHomeWidgetUpdater.refreshAll(getApplication())
                BackupRestoreSummary(
                    restoredJournalEntries = restoredJournals,
                    mergedBookmarkedAyahs = addedBookmarks,
                    mergedCompletedJuz = addedJuz
                )
            }
        }

    fun toggleBookmarkedAyah(surahId: Int, ayahNumber: Int) {
        viewModelScope.launch {
            prefsManager.toggleBookmarkedAyah(surahId, ayahNumber)
            NoorHomeWidgetUpdater.refreshQuran(getApplication())
        }
    }

    fun toggleFavoriteSurah(surahId: Int) {
        viewModelScope.launch {
            prefsManager.toggleFavoriteSurah(surahId)
        }
    }

    fun saveAyahReflectionToJournal(
        surahNameArabic: String,
        ayahNumber: Int,
        ayahText: String,
        noteBody: String
    ) {
        val cleanNote = noteBody.trim()
        if (cleanNote.isEmpty()) return
        val hijri = PrayerTimeCalculator.formatHijriDateArabic()
        val fullBody = "﴿$ayahText﴾\n[$surahNameArabic • آية $ayahNumber]\n\n$cleanNote"
        viewModelScope.launch {
            journalDao.insertEntry(
                JournalEntryEntity(
                    title = "تدبر من $surahNameArabic (آية $ayahNumber)",
                    body = fullBody,
                    moodKey = ReflectionMood.CONTEMPLATION.name,
                    hijriDate = hijri
                )
            )
        }
    }

    fun markAyahRead(surahId: Int, ayahNumber: Int) {
        viewModelScope.launch {
            prefsManager.setLastRead(surahId, ayahNumber)
            NoorHomeWidgetUpdater.refreshQuran(getApplication())
        }
    }

    fun selectReciter(reciter: Reciter) {
        viewModelScope.launch {
            prefsManager.setSelectedReciter(reciter.id)
        }
        val activeState = recitationState.value
        if (activeState.status == com.example.domain.model.AudioPlaybackStatus.LOADING ||
            activeState.status == com.example.domain.model.AudioPlaybackStatus.PLAYING ||
            activeState.status == com.example.domain.model.AudioPlaybackStatus.PAUSED ||
            activeState.status == com.example.domain.model.AudioPlaybackStatus.ERROR
        ) {
            val surah = _quranSurahs.value.firstOrNull { it.id == activeState.surahId } ?: return
            ambientSoundEngine.stopForBackground()
            audioController.playAyah(surah, activeState.ayahNumber, reciter)
        }
    }

    fun toggleFavoriteReciter(reciterId: String) {
        viewModelScope.launch {
            prefsManager.toggleFavoriteReciter(reciterId)
        }
    }

    fun setQuranPlaybackSpeed(speed: Float) {
        audioController.setPlaybackSpeed(speed)
        viewModelScope.launch {
            prefsManager.setQuranPlaybackSpeed(speed)
        }
    }

    fun cycleQuranRepeatMode() {
        audioController.cycleRepeatMode()
    }

    fun updateQuranHifzLoop(
        enabled: Boolean,
        startAyah: Int,
        endAyah: Int,
        repeatPerAyah: Int,
        maxAyahInSurah: Int
    ) {
        audioController.updateHifzLoop(
            enabled = enabled,
            startAyah = startAyah,
            endAyah = endAyah,
            repeatPerAyah = repeatPerAyah,
            maxAyahInSurah = maxAyahInSurah
        )
    }

    fun playNextAyah(surah: Surah) {
        ambientSoundEngine.stopForBackground()
        val reciter = activeReciter()
        audioController.playNextAyah(surah, reciter)
        val updatedState = recitationState.value
        val activeSurahId = updatedState.surahId.takeIf { it in 1..114 } ?: surah.id
        markAyahRead(activeSurahId, updatedState.ayahNumber)
        if (_selectedSurahId.value != null && _selectedSurahId.value != activeSurahId) {
            openSurah(activeSurahId, updatedState.ayahNumber)
        }
    }

    fun playPreviousAyah(surah: Surah) {
        ambientSoundEngine.stopForBackground()
        val reciter = activeReciter()
        audioController.playPreviousAyah(surah, reciter)
        val updatedState = recitationState.value
        val activeSurahId = updatedState.surahId.takeIf { it in 1..114 } ?: surah.id
        markAyahRead(activeSurahId, updatedState.ayahNumber)
        if (_selectedSurahId.value != null && _selectedSurahId.value != activeSurahId) {
            openSurah(activeSurahId, updatedState.ayahNumber)
        }
    }

    fun seekRecitation(fraction: Float) {
        audioController.seekToFraction(fraction)
    }

    fun playOrToggleAyah(surah: Surah, ayahNumber: Int) {
        ambientSoundEngine.stopForBackground()
        val reciter = activeReciter()
        val current = recitationState.value
        if (current.surahId == surah.id && current.ayahNumber == ayahNumber &&
            current.status != com.example.domain.model.AudioPlaybackStatus.IDLE
        ) {
            audioController.togglePlayPause(surah, ayahNumber, reciter)
        } else {
            audioController.playAyah(surah, ayahNumber, reciter)
        }
        markAyahRead(surah.id, ayahNumber)
    }

    fun stopRecitation() {
        audioController.stop()
    }

    fun refreshQuranAudioDownload(surah: Surah, reciter: Reciter) {
        if (quranAudioDownloadJob?.isActive == true) return
        val generation = ++quranAudioDownloadStateGeneration
        _quranAudioDownloadState.value = QuranAudioDownloadState(
            reciterId = reciter.id,
            surahId = surah.id,
            totalAyahs = surah.ayahCount
        )

        viewModelScope.launch {
            try {
                val progress = quranAudioDownloadRepository.getSurahProgress(reciter, surah)
                if (generation == quranAudioDownloadStateGeneration &&
                    quranAudioDownloadJob?.isActive != true
                ) {
                    _quranAudioDownloadState.value = progress.toUiState(reciter, surah)
                }
            } catch (exception: Exception) {
                if (generation == quranAudioDownloadStateGeneration) {
                    _quranAudioDownloadState.value = QuranAudioDownloadState(
                        reciterId = reciter.id,
                        surahId = surah.id,
                        totalAyahs = surah.ayahCount,
                        errorMessage = exception.message
                            ?: "تعذر قراءة حالة ملفات التلاوة المحفوظة."
                    )
                }
            }
        }
    }

    fun downloadQuranSurahAudio(surah: Surah, reciter: Reciter) {
        if (quranAudioDownloadJob?.isActive == true) return
        val generation = ++quranAudioDownloadStateGeneration

        _quranAudioDownloadState.value = QuranAudioDownloadState(
            reciterId = reciter.id,
            surahId = surah.id,
            totalAyahs = surah.ayahCount,
            isDownloading = true
        )

        quranAudioDownloadJob = viewModelScope.launch {
            try {
                val progress = quranAudioDownloadRepository.downloadSurah(
                    reciter = reciter,
                    surah = surah,
                    onProgress = { currentProgress ->
                        if (generation == quranAudioDownloadStateGeneration) {
                            _quranAudioDownloadState.value =
                                currentProgress.toUiState(reciter, surah, isDownloading = true)
                        }
                    }
                )
                if (generation == quranAudioDownloadStateGeneration) {
                    _quranAudioDownloadState.value = progress.toUiState(reciter, surah)
                }
            } catch (cancelled: CancellationException) {
                if (generation == quranAudioDownloadStateGeneration) {
                    _quranAudioDownloadState.value = quranAudioDownloadState.value.copy(
                        isDownloading = false,
                        errorMessage = "تم إيقاف التنزيل؛ الآيات المكتملة محفوظة ويمكن استكمال الباقي لاحقاً."
                    )
                }
                throw cancelled
            } catch (exception: Exception) {
                if (generation == quranAudioDownloadStateGeneration) {
                    _quranAudioDownloadState.value = quranAudioDownloadState.value.copy(
                        isDownloading = false,
                        errorMessage = exception.message
                            ?: "تعذر إكمال تنزيل التلاوة. تحقق من الاتصال ثم أعد المحاولة."
                    )
                }
            } finally {
                quranAudioDownloadJob = null
            }
        }
    }

    fun cancelQuranSurahAudioDownload(surah: Surah, reciter: Reciter) {
        val activeJob = quranAudioDownloadJob
        if (activeJob == null) {
            refreshQuranAudioDownload(surah, reciter)
            return
        }

        activeJob.cancel()
        viewModelScope.launch {
            activeJob.join()
            refreshQuranAudioDownload(surah, reciter)
        }
    }

    fun deleteQuranSurahAudio(surah: Surah, reciter: Reciter) {
        if (quranAudioDownloadJob?.isActive == true) return
        val generation = ++quranAudioDownloadStateGeneration
        viewModelScope.launch {
            try {
                quranAudioDownloadRepository.deleteSurah(reciter, surah.id)
                if (generation == quranAudioDownloadStateGeneration) {
                    _quranAudioDownloadState.value = QuranAudioDownloadState(
                        reciterId = reciter.id,
                        surahId = surah.id,
                        totalAyahs = surah.ayahCount
                    )
                }
            } catch (exception: Exception) {
                if (generation == quranAudioDownloadStateGeneration) {
                    _quranAudioDownloadState.value = quranAudioDownloadState.value.copy(
                        errorMessage = exception.message ?: "تعذر حذف ملفات التلاوة."
                    )
                }
            }
        }
    }

    private fun com.example.data.local.QuranAudioDownloadProgress.toUiState(
        reciter: Reciter,
        surah: Surah,
        isDownloading: Boolean = false
    ): QuranAudioDownloadState = QuranAudioDownloadState(
        reciterId = reciter.id,
        surahId = surah.id,
        downloadedAyahs = downloadedAyahs,
        totalAyahs = totalAyahs,
        downloadedBytes = downloadedBytes,
        isDownloading = isDownloading,
        errorMessage = null
    )

    fun setRecitationSleepTimerMinutes(minutes: Int?) {
        audioController.setSleepTimerMinutes(minutes)
    }

    /**
     * Quran recitation continues in the background via [com.example.domain.engine.QuranRecitationService]
     * with lock-screen MediaSession controls; only non-media ambient soundscape stops on background.
     */
    fun stopAudioForBackground() {
        ambientSoundEngine.stopForBackground()
    }

    private fun stopRecitationBeforeAmbientPlayback() {
        when (recitationState.value.status) {
            com.example.domain.model.AudioPlaybackStatus.LOADING,
            com.example.domain.model.AudioPlaybackStatus.PLAYING,
            com.example.domain.model.AudioPlaybackStatus.PAUSED -> audioController.stop()
            else -> Unit
        }
    }

    private fun activeReciter(): Reciter {
        return CuratedQuranData.reciters.firstOrNull {
            it.id == preferences.value.selectedReciterId
        } ?: CuratedQuranData.reciters.first()
    }

    // ---- Prayer & Location Actions ----
    fun selectCity(cityId: String) {
        _locationFeedback.value = null
        viewModelScope.launch {
            prefsManager.selectCity(cityId)
            rescheduleRemindersInternal()
            NoorHomeWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun selectCalculationMethod(method: PrayerCalculationMethod) {
        viewModelScope.launch {
            prefsManager.setCalculationMethod(method)
            rescheduleRemindersInternal()
            NoorHomeWidgetUpdater.refreshAll(getApplication())
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchCoarseLocation() {
        val app = getApplication<Application>()
        val client = LocationServices.getFusedLocationProviderClient(app)

        locationRequestCancellation?.cancel()
        val cancellation = CancellationTokenSource()
        locationRequestCancellation = cancellation
        _locationFeedback.value = "جارٍ طلب قراءة حديثة لموقعك لتحديث المواقيت والقبلة..."

        fun finishRequest() {
            if (locationRequestCancellation === cancellation) {
                locationRequestCancellation = null
            }
            cancellation.cancel()
        }

        fun showNoFreshLocation() {
            _locationFeedback.value =
                "لم تصل قراءة حديثة من الجهاز. فعّل خدمات الموقع ثم أعد المحاولة، أو اختر المدينة يدوياً."
            finishRequest()
        }

        fun acceptLocation(location: Location?, maxAgeMillis: Long) {
            val now = System.currentTimeMillis()
            val acceptable = location != null && LocationFixPolicy.isAcceptable(
                latitude = location.latitude,
                longitude = location.longitude,
                fixTimeMillis = location.time,
                nowMillis = now,
                maxAgeMillis = maxAgeMillis
            )

            if (!acceptable || location == null) {
                showNoFreshLocation()
                return
            }

            viewModelScope.launch {
                try {
                    prefsManager.setGpsLocation(location.latitude, location.longitude)
                    rescheduleRemindersInternal()
                    NoorHomeWidgetUpdater.refreshAll(getApplication())
                    _locationFeedback.value =
                        "تم تحديد موقع حديث وتحديث المواقيت واتجاه القبلة."
                } catch (_: Exception) {
                    _locationFeedback.value =
                        "وصل الموقع، لكن تعذر حفظه. أعد المحاولة أو اختر المدينة يدوياً."
                } finally {
                    finishRequest()
                }
            }
        }

        fun useRecentCachedLocation() {
            try {
                client.lastLocation
                    .addOnSuccessListener { lastLocation ->
                        acceptLocation(
                            location = lastLocation,
                            maxAgeMillis = LocationFixPolicy.MAX_CACHED_LOCATION_AGE_MILLIS
                        )
                    }
                    .addOnFailureListener {
                        showNoFreshLocation()
                    }
            } catch (_: SecurityException) {
                _locationFeedback.value =
                    "إذن الموقع غير متاح. اسمح بالموقع التقريبي من إعدادات التطبيق أو اختر المدينة يدوياً."
                finishRequest()
            }
        }

        try {
            val request = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
                .setMaxUpdateAgeMillis(0L)
                .setDurationMillis(25_000L)
                .build()

            client.getCurrentLocation(request, cancellation.token)
                .addOnSuccessListener { currentLocation ->
                    if (currentLocation != null) {
                        acceptLocation(currentLocation, maxAgeMillis = 60_000L)
                    } else {
                        useRecentCachedLocation()
                    }
                }
                .addOnFailureListener {
                    useRecentCachedLocation()
                }
        } catch (_: SecurityException) {
            _locationFeedback.value =
                "إذن الموقع غير متاح. اسمح بالموقع التقريبي من إعدادات التطبيق أو اختر المدينة يدوياً."
            finishRequest()
        } catch (_: IllegalStateException) {
            showNoFreshLocation()
        }
    }

    fun setLocationDeniedFeedback() {
        _locationFeedback.value =
            "لم يتم منح إذن الموقع. يمكنك تفعيل الموقع التقريبي من إعدادات التطبيق أو اختيار المدينة يدوياً."
    }

    // ---- Scheduled Reminder Actions ----
    fun setCustomReminder(
        kind: ReminderKind,
        enabled: Boolean,
        hour24: Int,
        minute: Int,
        customMessage: String? = null
    ) {
        viewModelScope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                when (kind) {
                    ReminderKind.CUSTOM_PRAYER -> current.copy(
                        customPrayerEnabled = enabled,
                        customPrayerHour = hour24,
                        customPrayerMinute = minute,
                        customPrayerMessage = customMessage?.trim() ?: current.customPrayerMessage
                    )
                    ReminderKind.MORNING_ADHKAR -> current.copy(
                        morningAdhkarEnabled = enabled,
                        morningAdhkarHour = hour24,
                        morningAdhkarMinute = minute,
                        morningAdhkarMessage = customMessage?.trim() ?: current.morningAdhkarMessage
                    )
                    ReminderKind.EVENING_ADHKAR -> current.copy(
                        eveningAdhkarEnabled = enabled,
                        eveningAdhkarHour = hour24,
                        eveningAdhkarMinute = minute,
                        eveningAdhkarMessage = customMessage?.trim() ?: current.eveningAdhkarMessage
                    )
                    ReminderKind.DAILY_WIRD -> current.copy(
                        dailyWirdEnabled = enabled,
                        dailyWirdHour = hour24,
                        dailyWirdMinute = minute,
                        dailyWirdMessage = customMessage?.trim() ?: current.dailyWirdMessage
                    )
                }
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun upsertCustomPushReminder(reminder: CustomPushReminder) {
        viewModelScope.launch {
            val clean = reminder.copy(
                titleArabic = reminder.titleArabic.trim().ifEmpty { "تذكير أَنْسَقُور" }.take(80),
                bodyArabic = reminder.bodyArabic.trim().ifEmpty { "ألا بذكر الله تطمئن القلوب." }.take(240)
            )
            val maxAllowed = membershipUiState.value.entitlements.maxCustomReminders.coerceAtLeast(2)
            val updated = prefsManager.updateReminderSettings { current ->
                val exists = current.customPushReminders.any { it.id == clean.id }
                val nextList = if (exists) {
                    current.customPushReminders.map { if (it.id == clean.id) clean else it }
                } else if (MembershipCachePolicy.canAddCustomReminder(
                        currentCount = current.customPushReminders.size,
                        maxAllowed = maxAllowed,
                        isEditExisting = false
                    )
                ) {
                    (current.customPushReminders + clean).take(maxAllowed)
                } else {
                    current.customPushReminders
                }
                current.copy(customPushReminders = nextList)
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun toggleCustomPushReminder(id: String) {
        viewModelScope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                current.copy(
                    customPushReminders = current.customPushReminders.map { item ->
                        if (item.id == id) item.copy(enabled = !item.enabled) else item
                    }
                )
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun deleteCustomPushReminder(id: String) {
        viewModelScope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                current.copy(
                    customPushReminders = current.customPushReminders.filterNot { it.id == id }
                )
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun scheduleSunnahFastingReminder() {
        upsertCustomPushReminder(
            CustomPushReminder(
                id = "sunnah_fasting_evening",
                titleArabic = "تذكير صيام السنّة والأيام البيض",
                bodyArabic = "تذكّر نية الصيام إن صادف غداً الأيام البيض أو الإثنين والخميس — تسحروا فإن في السحور بركة.",
                hour24 = 20,
                minute = 30,
                enabled = true,
                targetRoute = "lunar"
            )
        )
    }

    fun toggleAutoPrayerReminder(key: PrayerKey) {
        viewModelScope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                val nextSet = if (current.enabledAutoPrayers.contains(key)) {
                    current.enabledAutoPrayers - key
                } else {
                    current.enabledAutoPrayers + key
                }
                current.copy(enabledAutoPrayers = nextSet)
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun setPrayerReminderOffset(offset: PrayerReminderOffset) {
        viewModelScope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                current.copy(prayerOffset = offset)
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun rescheduleRemindersOnPermissionChange() {
        viewModelScope.launch {
            rescheduleRemindersInternal()
        }
    }

    fun sendTestReminderNotification(
        titleArabic: String = "نُور الأَبَد • تذكير تجريبي",
        bodyArabic: String = "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾ — التنبيهات المجدولة تعمل بدقة."
    ) {
        NoorNotificationHelper.showReminderNotification(
            context = getApplication(),
            notificationId = 9999,
            titleArabic = titleArabic,
            bodyArabic = bodyArabic,
            targetRoute = "adhkar_morning"
        )
    }

    private suspend fun rescheduleRemindersInternal(
        overrideReminders: ReminderSettingsState? = null
    ) {
        val freshPrefs = prefsManager.preferencesFlow.first()
        val freshReminders = overrideReminders ?: prefsManager.reminderSettingsFlow.first()
        withContext(Dispatchers.IO) {
            ReminderScheduler.rescheduleAll(getApplication(), freshPrefs, freshReminders)
        }
    }

    // ---- Ambient Sound Controls ----
    fun activateAmbientFromEntryGesture() {
        ambientSoundEngine.activateFromUserGesture(unmuteIfInitial = false)
    }

    fun toggleAmbientMute() {
        if (ambientSoundEngine.state.value.isMuted) {
            stopRecitationBeforeAmbientPlayback()
        }
        ambientSoundEngine.toggleMute()
    }

    fun cycleAmbientSoundscape() {
        stopRecitationBeforeAmbientPlayback()
        ambientSoundEngine.cycleSoundscape()
    }

    fun selectAmbientSoundscape(soundscape: AmbientSoundscape) {
        stopRecitationBeforeAmbientPlayback()
        ambientSoundEngine.setSoundscape(soundscape)
    }

    // ---- Dhikr Actions ----
    suspend fun incrementDhikr(): Boolean {
        ambientSoundEngine.playSoftDhikrPulse()
        val reachedTarget = prefsManager.incrementDhikrAtomically()
        NoorHomeWidgetUpdater.refreshTasbih(getApplication())
        return reachedTarget
    }

    fun resetDhikrCount() {
        viewModelScope.launch {
            prefsManager.updateDhikrState(currentCount = 0)
            NoorHomeWidgetUpdater.refreshTasbih(getApplication())
        }
    }

    fun selectDhikrPreset(preset: DhikrPreset) {
        viewModelScope.launch {
            prefsManager.updateDhikrState(
                dhikrId = preset.id,
                currentCount = 0,
                targetCount = preset.defaultTarget
            )
            NoorHomeWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun setDhikrTarget(target: Int) {
        viewModelScope.launch {
            prefsManager.updateDhikrState(
                targetCount = target.coerceAtLeast(1),
                currentCount = 0
            )
            NoorHomeWidgetUpdater.refreshTasbih(getApplication())
        }
    }

    // ---- Knowledge Actions ----
    fun setKnowledgeCategory(category: KnowledgeCategory) {
        _knowledgeCategory.value = category
    }

    fun setKnowledgeSearch(query: String) {
        _knowledgeSearchQuery.value = query
    }

    fun toggleBookmarkedFilter() {
        _showOnlyBookmarkedKnowledge.value = !_showOnlyBookmarkedKnowledge.value
    }

    fun toggleBookmark(entry: KnowledgeEntry) {
        viewModelScope.launch {
            if (bookmarkedKnowledgeIds.value.contains(entry.id)) {
                bookmarkDao.removeBookmark(entry.id)
            } else {
                bookmarkDao.addBookmark(KnowledgeBookmarkEntity(entryId = entry.id))
            }
        }
    }

    // ---- Journal & Daily Wird Actions ----
    fun toggleWirdHabit(habitId: String) {
        viewModelScope.launch {
            val dateKey = _todayKey.value
            if (completedWirdIds.value.contains(habitId)) {
                wirdDao.unmarkCompleted(dateKey, habitId)
            } else {
                wirdDao.markCompleted(DailyWirdCompletionEntity(dateKey = dateKey, habitId = habitId))
            }
        }
    }

    fun addJournalReflection(title: String, body: String, mood: ReflectionMood) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return
        val resolvedTitle = cleanTitle.ifEmpty { "تأمل في ${mood.labelArabic}" }
        val hijri = PrayerTimeCalculator.formatHijriDateArabic()
        viewModelScope.launch {
            journalDao.insertEntry(
                JournalEntryEntity(
                    title = resolvedTitle,
                    body = cleanBody,
                    moodKey = mood.name,
                    hijriDate = hijri
                )
            )
        }
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch {
            journalDao.deleteById(id)
        }
    }

    // ---- Khatmah Orbit & Asma Allah Actions ----
    fun selectKhatmahTargetDays(days: Int) {
        viewModelScope.launch {
            prefsManager.setKhatmahTargetDays(days)
        }
    }

    fun toggleKhatmahJuz(juzNumber: Int) {
        viewModelScope.launch {
            prefsManager.toggleKhatmahJuz(juzNumber)
            NoorHomeWidgetUpdater.refreshQuran(getApplication())
        }
    }

    fun resetKhatmahProgress() {
        viewModelScope.launch {
            prefsManager.resetKhatmahProgress()
            NoorHomeWidgetUpdater.refreshQuran(getApplication())
        }
    }

    fun toggleFavoriteAsma(asmaId: Int) {
        viewModelScope.launch {
            prefsManager.toggleFavoriteAsma(asmaId)
        }
    }

    // ---- Floating Athkar Overlay Actions ----
    fun selectOverlayStyle(styleId: Int) {
        val state = membershipUiState.value
        if (!MembershipCachePolicy.isOverlayStyleAllowed(
                styleId = styleId,
                maxFreeStyles = state.entitlements.maxFloatingOverlayStyles,
                isPlusActive = state.isPlusActive
            )
        ) {
            return
        }
        viewModelScope.launch {
            prefsManager.updateOverlaySettings { it.copy(selectedStyleId = styleId.coerceIn(1, 30)) }
        }
    }

    fun setOverlayOpacity(opacity: Float) {
        viewModelScope.launch {
            prefsManager.updateOverlaySettings { it.copy(opacity = opacity.coerceIn(0.45f, 1.0f)) }
        }
    }

    fun setOverlayFontSize(fontSizeSp: Float) {
        viewModelScope.launch {
            prefsManager.updateOverlaySettings { it.copy(fontSizeSp = fontSizeSp.coerceIn(12f, 22f)) }
        }
    }

    fun setOverlayDuration(seconds: Int) {
        viewModelScope.launch {
            prefsManager.updateOverlaySettings { it.copy(autoDismissSeconds = seconds.coerceIn(4, 10)) }
        }
    }

    fun setOverlayRepeatInterval(seconds: Int) {
        viewModelScope.launch {
            prefsManager.updateOverlaySettings { it.copy(repeatIntervalSeconds = seconds.coerceIn(15, 120)) }
        }
    }

    fun setOverlayHaptic(enabled: Boolean) {
        viewModelScope.launch {
            prefsManager.updateOverlaySettings { it.copy(hapticEnabled = enabled) }
        }
    }

    fun launchLiveOverlayTest() {
        FloatingAthkarOverlayService.startOrTrigger(
            context = getApplication(),
            styleId = overlaySettings.value.selectedStyleId
        )
    }

    fun stopLiveOverlay() {
        FloatingAthkarOverlayService.stop(getApplication())
    }

    // ---- ANASQOR PLUS Membership & Cloud Sync ----
    fun refreshMembershipOnForeground() {
        viewModelScope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.refreshPlans()
            if (membershipUiState.value.isSignedIn) {
                membershipRepository.refreshMembershipFromServer(isArabic = isArabic)
            }
        }
    }

    fun refreshMembershipStatus() {
        viewModelScope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.refreshPlans()
            membershipRepository.refreshMembershipFromServer(isArabic = isArabic)
        }
    }

    fun signInMember(email: String, password: String) {
        viewModelScope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.signIn(email, password, isArabic)
        }
    }

    fun signUpMember(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.signUp(email, password, displayName, isArabic)
        }
    }

    fun sendMemberPasswordReset(email: String) {
        viewModelScope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.sendPasswordReset(email, isArabic)
        }
    }

    fun signOutMember() {
        viewModelScope.launch {
            membershipRepository.signOut()
        }
    }

    fun uploadCloudProgress() {
        viewModelScope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.uploadCloudProgress(preferences.value, isArabic)
        }
    }

    fun restoreCloudProgress() {
        viewModelScope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            val restored = membershipRepository.restoreCloudProgress(isArabic)
            if (restored != null) {
                prefsManager.applyCloudSync(restored)
                NoorHomeWidgetUpdater.refreshAll(getApplication())
            }
        }
    }

    fun requestMembershipCheckout(planId: String) {
        viewModelScope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.requestPlanCheckout(planId, isArabic)
        }
    }

    fun clearMembershipFeedback() {
        membershipRepository.clearFeedback()
    }

    override fun onCleared() {
        super.onCleared()
        tafsirLoadJob?.cancel()
        appUpdateCheckJob?.cancel()
        appUpdateDownloadJob?.cancel()
        quranAudioDownloadJob?.cancel()
        locationRequestCancellation?.cancel()
        locationRequestCancellation = null
        audioController.release()
        ambientSoundEngine.release()
        compassManager.stop()
    }
}
