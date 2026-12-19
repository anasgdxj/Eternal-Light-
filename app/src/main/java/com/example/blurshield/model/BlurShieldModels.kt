package com.example.blurshield.model

import androidx.compose.runtime.Immutable

enum class ProtectionMode(
    val id: String,
    val titleArabic: String,
    val subtitleArabic: String,
    val defaultIntervalMs: Long,
    val regionPaddingFactor: Float,
    val enableWholeScreenFallback: Boolean
) {
    SMART(
        id = "smart",
        titleArabic = "الوضع الذكي (Smart)",
        subtitleArabic = "تغبيش تلقائي للوجوه والأشخاص فقط مع إبقاء باقي الشاشة واضحاً",
        defaultIntervalMs = 280L,
        regionPaddingFactor = 1.65f,
        enableWholeScreenFallback = false
    ),
    STRICT(
        id = "strict",
        titleArabic = "الوضع الصارم (Strict)",
        subtitleArabic = "حجب موسّع للمشهد عند رصد أكثر من شخص أو اقتراب المحتوى",
        defaultIntervalMs = 200L,
        regionPaddingFactor = 2.35f,
        enableWholeScreenFallback = true
    ),
    KIDS_LOCK(
        id = "kids_lock",
        titleArabic = "وضع العائلة والأطفال (Kids Lock)",
        subtitleArabic = "حماية قصوى مع قفل الإعدادات برمز PIN لمنع التعطيل العرضي",
        defaultIntervalMs = 180L,
        regionPaddingFactor = 2.50f,
        enableWholeScreenFallback = true
    );

    companion object {
        fun fromId(id: String?): ProtectionMode =
            entries.firstOrNull { it.id == id } ?: SMART
    }
}

@Immutable
data class NormalizedBlurRect(
    val leftFraction: Float,
    val topFraction: Float,
    val rightFraction: Float,
    val bottomFraction: Float,
    val confidence: Float = 1f,
    val label: String = "person"
) {
    fun isValid(): Boolean =
        rightFraction > leftFraction && bottomFraction > topFraction
}

@Immutable
data class DetectionResult(
    val regions: List<NormalizedBlurRect> = emptyList(),
    val shouldMaskWholeScreen: Boolean = false,
    val activePackageName: String? = null,
    val inferenceTimeMs: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    val hasProtectedContent: Boolean
        get() = shouldMaskWholeScreen || regions.isNotEmpty()
}

@Immutable
data class InstalledAppItem(
    val packageName: String,
    val appName: String,
    val isRecommendedTarget: Boolean = false,
    val isExcludedSensitiveApp: Boolean = false
)

enum class BlurShieldServiceStatus {
    INACTIVE,
    WAITING_FOR_PERMISSIONS,
    ACTIVE_MONITORING,
    ACTIVE_SHIELDING,
    PEEKING_TEMPORARILY
}

enum class AppFilterMode(val titleArabic: String) {
    ALL("الكل"),
    SELECTED("المحددة"),
    RECOMMENDED("الموصى بها"),
    SENSITIVE("المستبعدة")
}

@Immutable
data class BlurShieldSettings(
    val protectionMode: ProtectionMode = ProtectionMode.SMART,
    val includedPackages: Set<String> = DEFAULT_TARGET_PACKAGES,
    val frameIntervalMs: Long = 250L,
    val blurIntensity: Float = 0.85f,
    val holdToPeekEnabled: Boolean = true,
    val isKidsLockPinSet: Boolean = false,
    val isSettingsLockedByPin: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = ""
) {
    val targetFps: Int
        get() = (1000L / frameIntervalMs.coerceIn(100L, 1000L)).toInt().coerceIn(1, 10)

    companion object {
        val DEFAULT_TARGET_PACKAGES: Set<String> = setOf(
            "com.google.android.youtube",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.instagram.android",
            "com.android.chrome"
        )
    }
}

@Immutable
data class BlurShieldUiState(
    val settings: BlurShieldSettings = BlurShieldSettings(),
    val serviceStatus: BlurShieldServiceStatus = BlurShieldServiceStatus.INACTIVE,
    val isShieldActive: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val installedApps: List<InstalledAppItem> = emptyList(),
    val isLoadingApps: Boolean = false,
    val appSearchQuery: String = "",
    val appFilterMode: AppFilterMode = AppFilterMode.ALL,
    val lastInferenceMs: Long = 0L,
    val activeRegionsCount: Int = 0,
    val pinErrorMessage: String? = null
) {
    val filteredApps: List<InstalledAppItem>
        get() {
            val baseList = when (appFilterMode) {
                AppFilterMode.ALL -> installedApps
                AppFilterMode.SELECTED -> installedApps.filter { settings.includedPackages.contains(it.packageName) }
                AppFilterMode.RECOMMENDED -> installedApps.filter { it.isRecommendedTarget }
                AppFilterMode.SENSITIVE -> installedApps.filter { it.isExcludedSensitiveApp }
            }
            val q = appSearchQuery.trim()
            if (q.isEmpty()) return baseList
            return baseList.filter {
                it.appName.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }

    val selectedInstalledCount: Int
        get() = installedApps.count { settings.includedPackages.contains(it.packageName) }

    val isKidsPinGateRequired: Boolean
        get() = settings.protectionMode == ProtectionMode.KIDS_LOCK &&
            settings.isKidsLockPinSet &&
            settings.isSettingsLockedByPin
}
