package com.example.ui.viewmodel.coordinators

import android.app.Application
import com.example.BuildConfig
import com.example.data.backup.BackupRestoreSummary
import com.example.data.backup.NoorBackupManager
import com.example.data.local.JournalDao
import com.example.data.local.JournalEntryEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPreferencesState
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateUiState
import com.example.data.update.UpdateCheckResult
import com.example.domain.engine.AmbientSoundEngine
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.AmbientSoundscape
import com.example.domain.engine.PrayerTimeCalculator
import com.example.membership.MembershipCachePolicy
import com.example.membership.MembershipRepository
import com.example.membership.MembershipUiState
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.NoorLightingMode
import com.example.widget.NoorHomeWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Owns appearance/font/language settings, backup export/import, verified in-app updates,
 * ANASQOR PLUS cloud membership sync, and ambient soundscapes.
 */
class SettingsSyncCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val prefsManager: PreferencesManager,
    private val preferences: StateFlow<UserPreferencesState>,
    private val journalDao: JournalDao,
    private val membershipRepository: MembershipRepository,
    private val ambientSoundEngine: AmbientSoundEngine,
    private val onStopRecitationBeforeAmbient: () -> Unit
) {
    val membershipUiState: StateFlow<MembershipUiState> = membershipRepository.uiState
    val ambientSoundState: StateFlow<AmbientSoundState> = ambientSoundEngine.state

    private val _appUpdateState = MutableStateFlow(AppUpdateUiState())
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()
    private var appUpdateCheckJob: Job? = null
    private var appUpdateDownloadJob: Job? = null

    fun initialize() {
        checkForAppUpdates(silent = true)
        scope.launch {
            val isArabic = prefsManager.preferencesFlow.first().appLanguage == AppLanguage.AR
            membershipRepository.initializeAndSync(isArabic = isArabic)
        }
    }

    fun cycleLightingMode() {
        val current = preferences.value.lightingMode
        val next = when (current) {
            NoorLightingMode.SACRED_NIGHT -> NoorLightingMode.MORNING_LIGHT
            NoorLightingMode.MORNING_LIGHT -> NoorLightingMode.AUTO_TIME
            NoorLightingMode.AUTO_TIME -> NoorLightingMode.SACRED_NIGHT
        }
        scope.launch {
            prefsManager.setLightingMode(next)
            NoorHomeWidgetUpdater.refreshAll(application)
        }
    }

    fun setLightingMode(mode: NoorLightingMode) {
        scope.launch {
            prefsManager.setLightingMode(mode)
            NoorHomeWidgetUpdater.refreshAll(application)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        scope.launch { prefsManager.setAppLanguage(language) }
    }

    fun selectUiFont(fontId: String) {
        val plusActive = membershipUiState.value.isPlusActive
        if (!MembershipCachePolicy.isFontAllowed(fontId, plusActive)) {
            return
        }
        scope.launch { prefsManager.setUiFontId(fontId) }
    }

    fun setUiTextScale(scale: Float) {
        scope.launch { prefsManager.setUiTextScale(scale) }
    }

    fun setSmartHapticsEnabled(enabled: Boolean) {
        scope.launch { prefsManager.setSmartHapticsEnabled(enabled) }
    }

    fun setTelemetryEnabled(enabled: Boolean) {
        scope.launch { prefsManager.setTelemetryEnabled(enabled) }
    }

    fun checkForAppUpdates(silent: Boolean = false) {
        if (appUpdateCheckJob?.isActive == true || _appUpdateState.value.isDownloading) return

        appUpdateCheckJob = scope.launch {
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
                    AppUpdateChecker.findCachedVerifiedApk(result, application.cacheDir)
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

        appUpdateDownloadJob = scope.launch {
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
                    cacheDir = application.cacheDir,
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
                NoorHomeWidgetUpdater.refreshAll(application)
                BackupRestoreSummary(
                    restoredJournalEntries = restoredJournals,
                    mergedBookmarkedAyahs = addedBookmarks,
                    mergedCompletedJuz = addedJuz
                )
            }
        }

    fun activateAmbientFromEntryGesture() {
        ambientSoundEngine.activateFromUserGesture(unmuteIfInitial = false)
    }

    fun toggleAmbientMute() {
        if (ambientSoundEngine.state.value.isMuted) {
            onStopRecitationBeforeAmbient()
        }
        ambientSoundEngine.toggleMute()
    }

    fun cycleAmbientSoundscape() {
        onStopRecitationBeforeAmbient()
        ambientSoundEngine.cycleSoundscape()
    }

    fun selectAmbientSoundscape(soundscape: AmbientSoundscape) {
        onStopRecitationBeforeAmbient()
        ambientSoundEngine.setSoundscape(soundscape)
    }

    fun stopAudioForBackground() {
        ambientSoundEngine.stopForBackground()
    }

    fun refreshMembershipOnForeground() {
        scope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.refreshPlans()
            if (membershipUiState.value.isSignedIn) {
                membershipRepository.refreshMembershipFromServer(isArabic = isArabic)
            }
        }
    }

    fun refreshMembershipStatus() {
        scope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.refreshPlans()
            membershipRepository.refreshMembershipFromServer(isArabic = isArabic)
        }
    }

    fun signInMember(email: String, password: String) {
        scope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.signIn(email, password, isArabic)
        }
    }

    fun signUpMember(email: String, password: String, displayName: String) {
        scope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.signUp(email, password, displayName, isArabic)
        }
    }

    fun sendMemberPasswordReset(email: String) {
        scope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.sendPasswordReset(email, isArabic)
        }
    }

    fun signOutMember() {
        scope.launch {
            membershipRepository.signOut()
        }
    }

    fun uploadCloudProgress() {
        scope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.uploadCloudProgress(preferences.value, isArabic)
        }
    }

    fun restoreCloudProgress() {
        scope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            val restored = membershipRepository.restoreCloudProgress(isArabic)
            if (restored != null) {
                prefsManager.applyCloudSync(restored)
                NoorHomeWidgetUpdater.refreshAll(application)
            }
        }
    }

    fun requestMembershipCheckout(planId: String) {
        scope.launch {
            val isArabic = preferences.value.appLanguage == AppLanguage.AR
            membershipRepository.requestPlanCheckout(planId, isArabic)
        }
    }

    fun clearMembershipFeedback() {
        membershipRepository.clearFeedback()
    }

    fun release() {
        appUpdateCheckJob?.cancel()
        appUpdateDownloadJob?.cancel()
        ambientSoundEngine.release()
    }
}
