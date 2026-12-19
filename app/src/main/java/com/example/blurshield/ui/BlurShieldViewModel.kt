package com.example.blurshield.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.blurshield.data.BlurShieldPreferencesDataStore
import com.example.blurshield.data.InstalledAppsRepository
import com.example.blurshield.data.PinSecurityHelper
import com.example.blurshield.model.AppFilterMode
import com.example.blurshield.model.BlurShieldServiceStatus
import com.example.blurshield.model.BlurShieldUiState
import com.example.blurshield.model.ProtectionMode
import com.example.blurshield.overlay.BlurShieldForegroundService
import com.example.domain.notifications.NoorNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BlurShieldViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsDataStore = BlurShieldPreferencesDataStore(application)
    private val appsRepository = InstalledAppsRepository(application)

    private val localControlState = MutableStateFlow(
        LocalControlState(
            hasOverlayPermission = Settings.canDrawOverlays(application),
            hasNotificationPermission = NoorNotificationHelper.hasNotificationPermission(application)
        )
    )

    val uiState: StateFlow<BlurShieldUiState> = combine(
        prefsDataStore.settingsFlow,
        BlurShieldForegroundService.liveState,
        localControlState
    ) { settings, live, local ->
        val resolvedStatus = when {
            !local.hasOverlayPermission -> BlurShieldServiceStatus.WAITING_FOR_PERMISSIONS
            live.isRunning -> live.status
            else -> BlurShieldServiceStatus.INACTIVE
        }
        BlurShieldUiState(
            settings = settings,
            serviceStatus = resolvedStatus,
            isShieldActive = live.isRunning,
            hasOverlayPermission = local.hasOverlayPermission,
            hasNotificationPermission = local.hasNotificationPermission,
            installedApps = local.installedApps,
            isLoadingApps = local.isLoadingApps,
            appSearchQuery = local.appSearchQuery,
            appFilterMode = local.appFilterMode,
            lastInferenceMs = live.lastInferenceMs,
            activeRegionsCount = live.activeRegionsCount,
            pinErrorMessage = local.pinErrorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BlurShieldUiState()
    )

    init {
        refreshPermissions()
        loadInstalledApps()
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        localControlState.update {
            it.copy(
                hasOverlayPermission = Settings.canDrawOverlays(ctx),
                hasNotificationPermission = NoorNotificationHelper.hasNotificationPermission(ctx)
            )
        }
    }

    fun loadInstalledApps() {
        if (localControlState.value.isLoadingApps) return
        viewModelScope.launch {
            localControlState.update { it.copy(isLoadingApps = true) }
            val apps = appsRepository.loadLaunchableApps()
            localControlState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun updateAppSearchQuery(query: String) {
        localControlState.update { it.copy(appSearchQuery = query) }
    }

    fun setAppFilterMode(mode: AppFilterMode) {
        localControlState.update { it.copy(appFilterMode = mode) }
    }

    suspend fun loadAppIcon(packageName: String): Bitmap? = appsRepository.loadAppIcon(packageName)

    fun toggleIncludedPackage(packageName: String) {
        viewModelScope.launch {
            prefsDataStore.toggleIncludedPackage(packageName)
        }
    }

    fun selectRecommendedVideoAppsOnly() {
        viewModelScope.launch {
            val recommended = localControlState.value.installedApps
                .filter { it.isRecommendedTarget }
                .map { it.packageName }
                .toSet()
            prefsDataStore.setIncludedPackages(
                recommended.ifEmpty { com.example.blurshield.model.BlurShieldSettings.DEFAULT_TARGET_PACKAGES }
            )
        }
    }

    fun selectAllNonSensitiveApps() {
        viewModelScope.launch {
            val nonSensitive = localControlState.value.installedApps
                .filterNot { it.isExcludedSensitiveApp }
                .map { it.packageName }
                .toSet()
            prefsDataStore.setIncludedPackages(nonSensitive)
        }
    }

    fun clearAllIncludedPackages() {
        viewModelScope.launch {
            prefsDataStore.setIncludedPackages(emptySet())
        }
    }

    fun selectProtectionMode(mode: ProtectionMode) {
        viewModelScope.launch {
            prefsDataStore.setProtectionMode(mode)
        }
    }

    fun setFrameIntervalMs(intervalMs: Long) {
        viewModelScope.launch {
            prefsDataStore.setFrameIntervalMs(intervalMs)
        }
    }

    fun setBlurIntensity(intensity: Float) {
        viewModelScope.launch {
            prefsDataStore.setBlurIntensity(intensity)
        }
    }

    fun setHoldToPeekEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsDataStore.setHoldToPeekEnabled(enabled)
        }
    }

    fun setKidsLockPin(pin: String): Boolean {
        if (!PinSecurityHelper.isValidPinFormat(pin)) {
            localControlState.update { it.copy(pinErrorMessage = "أدخل رمز PIN مكوّناً من ٤ أرقام فقط.") }
            return false
        }
        localControlState.update { it.copy(pinErrorMessage = null) }
        viewModelScope.launch {
            prefsDataStore.saveKidsLockPin(pin)
        }
        return true
    }

    fun verifyAndUnlockKidsSettings(enteredPin: String): Boolean {
        val settings = uiState.value.settings
        val valid = PinSecurityHelper.verifyPin(enteredPin, settings.pinHash, settings.pinSalt)
        if (valid) {
            localControlState.update { it.copy(pinErrorMessage = null) }
            viewModelScope.launch {
                prefsDataStore.setSettingsLocked(false)
            }
        } else {
            localControlState.update { it.copy(pinErrorMessage = "رمز PIN غير صحيح، حاول مرة أخرى.") }
        }
        return valid
    }

    fun lockKidsSettings() {
        viewModelScope.launch {
            prefsDataStore.setSettingsLocked(true)
        }
    }

    fun clearPinError() {
        localControlState.update { it.copy(pinErrorMessage = null) }
    }

    fun startShieldWithProjection(resultCode: Int, dataIntent: Intent) {
        BlurShieldForegroundService.start(getApplication(), resultCode, dataIntent)
    }

    fun stopShield() {
        BlurShieldForegroundService.stop(getApplication())
    }

    private data class LocalControlState(
        val hasOverlayPermission: Boolean = false,
        val hasNotificationPermission: Boolean = true,
        val installedApps: List<com.example.blurshield.model.InstalledAppItem> = emptyList(),
        val isLoadingApps: Boolean = false,
        val appSearchQuery: String = "",
        val appFilterMode: AppFilterMode = AppFilterMode.ALL,
        val pinErrorMessage: String? = null
    )
}
