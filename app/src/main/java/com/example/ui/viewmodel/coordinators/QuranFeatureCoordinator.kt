package com.example.ui.viewmodel.coordinators

import android.app.Application
import com.example.data.local.CuratedQuranData
import com.example.data.local.JournalDao
import com.example.data.local.JournalEntryEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.QuranAudioDownloadProgress
import com.example.data.local.QuranAudioDownloadRepository
import com.example.data.local.QuranEncTafsirRepository
import com.example.data.local.QuranTafsirCacheEntity
import com.example.data.local.QuranTafsirDao
import com.example.data.local.QuranTextRepository
import com.example.data.local.UserPreferencesState
import com.example.domain.engine.AmbientSoundEngine
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.engine.QuranAudioController
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.QuranAudioDownloadState
import com.example.domain.model.RecitationState
import com.example.domain.model.Reciter
import com.example.domain.model.ReflectionMood
import com.example.domain.model.Surah
import com.example.widget.NoorHomeWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Owns Quran Surah catalog loading, Tafsir caching/refreshing, audio recitation,
 * offline surah audio downloads, ayah bookmarks, and reading position persistence.
 */
class QuranFeatureCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val prefsManager: PreferencesManager,
    private val preferences: StateFlow<UserPreferencesState>,
    private val quranTafsirDao: QuranTafsirDao,
    private val journalDao: JournalDao,
    private val audioController: QuranAudioController,
    private val ambientSoundEngine: AmbientSoundEngine
) {
    private val quranTafsirRepository = QuranEncTafsirRepository(quranTafsirDao)
    private val quranAudioDownloadRepository = QuranAudioDownloadRepository(application)

    val recitationState: StateFlow<RecitationState> = audioController.state
    val sleepTimerRemainingSeconds: StateFlow<Int?> = audioController.sleepTimerRemainingSeconds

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

    private val _quranAudioDownloadState = MutableStateFlow(QuranAudioDownloadState())
    val quranAudioDownloadState: StateFlow<QuranAudioDownloadState> =
        _quranAudioDownloadState.asStateFlow()

    private var tafsirLoadJob: Job? = null
    private var tafsirLoadGeneration: Long = 0L
    private var quranAudioDownloadJob: Job? = null
    private var quranAudioDownloadStateGeneration: Long = 0L

    fun initialize() {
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
        scope.launch {
            preferences.collect { prefs ->
                audioController.setPlaybackSpeed(prefs.quranPlaybackSpeed)
            }
        }
        scope.launch {
            _isQuranLoading.value = true
            _quranLoadError.value = null
            try {
                _quranSurahs.value = QuranTextRepository(application).loadSurahs()
                _selectedSurahId.value?.let(::loadTafsirForSurah)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _quranLoadError.value =
                    "تعذر تحميل بيانات المصحف المحلي. تحقق من ملفات بيانات القرآن داخل التطبيق."
            } finally {
                _isQuranLoading.value = false
            }
        }
    }

    fun openSurah(surahId: Int, targetAyahNumber: Int? = null) {
        _selectedSurahId.value = surahId
        val resolvedAyah = targetAyahNumber?.coerceAtLeast(1)
            ?: if (preferences.value.lastReadSurahId == surahId) {
                preferences.value.lastReadAyahNumber.coerceAtLeast(1)
            } else {
                1
            }
        _requestedAyahScroll.value = resolvedAyah
        scope.launch {
            prefsManager.setLastRead(surahId, resolvedAyah)
            NoorHomeWidgetUpdater.refreshQuran(application)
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

    fun updateQuranSearch(query: String) {
        _quranSearchQuery.value = query
    }

    fun adjustQuranFontSize(deltaSp: Float) {
        val next = (preferences.value.quranFontSizeSp + deltaSp).coerceIn(18f, 36f)
        scope.launch { prefsManager.setQuranFontSize(next) }
    }

    fun toggleQuranReadingMode() {
        scope.launch {
            prefsManager.setQuranContinuousMushafMode(!preferences.value.quranContinuousMushafMode)
        }
    }

    fun toggleQuranSepiaMode() {
        scope.launch {
            prefsManager.setQuranSepiaMode(!preferences.value.quranSepiaMode)
        }
    }

    fun toggleBookmarkedAyah(surahId: Int, ayahNumber: Int) {
        scope.launch {
            prefsManager.toggleBookmarkedAyah(surahId, ayahNumber)
            NoorHomeWidgetUpdater.refreshQuran(application)
        }
    }

    fun toggleFavoriteSurah(surahId: Int) {
        scope.launch {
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
        scope.launch {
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
        scope.launch {
            prefsManager.setLastRead(surahId, ayahNumber)
            NoorHomeWidgetUpdater.refreshQuran(application)
        }
    }

    fun selectReciter(reciter: Reciter) {
        scope.launch {
            prefsManager.setSelectedReciter(reciter.id)
        }
        val activeState = recitationState.value
        if (activeState.status == AudioPlaybackStatus.LOADING ||
            activeState.status == AudioPlaybackStatus.PLAYING ||
            activeState.status == AudioPlaybackStatus.PAUSED ||
            activeState.status == AudioPlaybackStatus.ERROR
        ) {
            val surah = _quranSurahs.value.firstOrNull { it.id == activeState.surahId } ?: return
            ambientSoundEngine.stopForBackground()
            audioController.playAyah(surah, activeState.ayahNumber, reciter)
        }
    }

    fun toggleFavoriteReciter(reciterId: String) {
        scope.launch {
            prefsManager.toggleFavoriteReciter(reciterId)
        }
    }

    fun setQuranPlaybackSpeed(speed: Float) {
        audioController.setPlaybackSpeed(speed)
        scope.launch {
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
            current.status != AudioPlaybackStatus.IDLE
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

    fun setRecitationSleepTimerMinutes(minutes: Int?) {
        audioController.setSleepTimerMinutes(minutes)
    }

    fun stopRecitationBeforeAmbientPlayback() {
        when (recitationState.value.status) {
            AudioPlaybackStatus.LOADING,
            AudioPlaybackStatus.PLAYING,
            AudioPlaybackStatus.PAUSED -> audioController.stop()
            else -> Unit
        }
    }

    fun refreshQuranAudioDownload(surah: Surah, reciter: Reciter) {
        if (quranAudioDownloadJob?.isActive == true) return
        val generation = ++quranAudioDownloadStateGeneration
        _quranAudioDownloadState.value = QuranAudioDownloadState(
            reciterId = reciter.id,
            surahId = surah.id,
            totalAyahs = surah.ayahCount
        )

        scope.launch {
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

        quranAudioDownloadJob = scope.launch {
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
        scope.launch {
            activeJob.join()
            refreshQuranAudioDownload(surah, reciter)
        }
    }

    fun deleteQuranSurahAudio(surah: Surah, reciter: Reciter) {
        if (quranAudioDownloadJob?.isActive == true) return
        val generation = ++quranAudioDownloadStateGeneration
        scope.launch {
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

    fun release() {
        tafsirLoadJob?.cancel()
        quranAudioDownloadJob?.cancel()
        audioController.release()
    }

    private fun activeReciter(): Reciter {
        return CuratedQuranData.reciters.firstOrNull {
            it.id == preferences.value.selectedReciterId
        } ?: CuratedQuranData.reciters.first()
    }

    private fun loadTafsirForSurah(surahId: Int) {
        val surah = _quranSurahs.value.firstOrNull { it.id == surahId } ?: return
        val generation = ++tafsirLoadGeneration
        tafsirLoadJob?.cancel()
        tafsirLoadJob = scope.launch {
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
        rows: List<QuranTafsirCacheEntity>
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

    private fun QuranAudioDownloadProgress.toUiState(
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
}
