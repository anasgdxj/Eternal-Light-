package com.example.membership

import com.example.domain.icons.NoorAppIconStyle
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class MembershipTier(val id: String) {
    FREE("free"),
    MONTHLY("monthly"),
    YEARLY("yearly"),
    LIFETIME("lifetime");

    companion object {
        fun fromId(id: String?): MembershipTier =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: FREE
    }
}

enum class MembershipEffectiveStatus(val id: String) {
    FREE("free"),
    ACTIVE("active"),
    EXPIRED("expired"),
    REVOKED("revoked"),
    DISABLED("disabled");

    companion object {
        fun fromId(id: String?): MembershipEffectiveStatus =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: FREE
    }
}

data class MembershipEntitlements(
    val cloudBackupSync: Boolean = false,
    val premiumTypographyAndIcons: Boolean = false,
    val allFloatingOverlayStyles: Boolean = false,
    val unlimitedCustomReminders: Boolean = false,
    val extendedKhatmahAnalytics: Boolean = false,
    val plusSupporterBadge: Boolean = false,
    val maxCustomReminders: Int = 2,
    val maxFloatingOverlayStyles: Int = 8
) {
    companion object {
        val FREE_DEFAULT = MembershipEntitlements()
        val PLUS_DEFAULT = MembershipEntitlements(
            cloudBackupSync = true,
            premiumTypographyAndIcons = true,
            allFloatingOverlayStyles = true,
            unlimitedCustomReminders = true,
            extendedKhatmahAnalytics = true,
            plusSupporterBadge = true,
            maxCustomReminders = 100,
            maxFloatingOverlayStyles = 30
        )
    }
}

data class MembershipPlanInfo(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val priceCents: Int,
    val currency: String,
    val durationDays: Int?,
    val badgeText: String?,
    val features: List<String>
)

data class PaymentGatewayState(
    val enabled: Boolean = false,
    val mode: String = "disabled",
    val notice: String = "بوابة الدفع معطلة حالياً؛ الترقية متاحة من لوحة الإدارة حتى تفعيل البوابة."
)

data class MembershipAccountSnapshot(
    val uid: String,
    val email: String,
    val displayName: String,
    val planId: String,
    val planNameAr: String,
    val planNameEn: String,
    val effectiveStatus: MembershipEffectiveStatus,
    val isPlus: Boolean,
    val startedAt: String?,
    val expiresAt: String?,
    val daysRemaining: Int?,
    val source: String,
    val entitlements: MembershipEntitlements
)

data class CachedMembershipRecord(
    val uid: String = "",
    val email: String = "",
    val planId: String = "free",
    val planNameAr: String = "العضوية المجانية",
    val planNameEn: String = "Noor Al-Abad Free",
    val status: String = "free",
    val expiresAt: String? = null,
    val lastVerifiedMs: Long = 0L
)

data class CloudSyncPayload(
    val lastReadSurahId: Int = 1,
    val lastReadAyahNumber: Int = 1,
    val khatmahTargetDays: Int = 30,
    val completedKhatmahJuz: List<Int> = emptyList(),
    val favoriteSurahIds: List<Int> = emptyList(),
    val favoriteAsmaIds: List<Int> = emptyList(),
    val bookmarkedAyahKeys: List<String> = emptyList(),
    val dhikrLifetimeCount: Int = 0,
    val clientUpdatedAt: String = ""
)

data class MembershipUiState(
    val isSignedIn: Boolean = false,
    val email: String = "",
    val uid: String = "",
    val isLoading: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val isPlusActive: Boolean = false,
    val planId: String = "free",
    val planNameAr: String = "العضوية المجانية",
    val planNameEn: String = "Noor Al-Abad Free",
    val effectiveStatus: MembershipEffectiveStatus = MembershipEffectiveStatus.FREE,
    val expiresAt: String? = null,
    val daysRemaining: Int? = null,
    val source: String = "local",
    val entitlements: MembershipEntitlements = MembershipEntitlements.FREE_DEFAULT,
    val plans: List<MembershipPlanInfo> = emptyList(),
    val paymentGateway: PaymentGatewayState = PaymentGatewayState(),
    val lastVerifiedMs: Long = 0L,
    val lastCloudSyncAt: String? = null,
    val feedbackMessage: String? = null,
    val feedbackIsError: Boolean = false
)

object MembershipCachePolicy {
    const val OFFLINE_GRACE_MILLIS: Long = 72L * 3_600_000L

    private val FREE_FONT_IDS = setOf("ibm_plex", "cairo")

    fun isFontAllowed(fontId: String, isPlusActive: Boolean): Boolean =
        isPlusActive || FREE_FONT_IDS.contains(fontId)

    fun isAppIconAllowed(style: NoorAppIconStyle, isPlusActive: Boolean): Boolean =
        isPlusActive || style == NoorAppIconStyle.MISHKAT_EMERALD

    fun isOverlayStyleAllowed(styleId: Int, maxFreeStyles: Int = 8, isPlusActive: Boolean): Boolean =
        isPlusActive || styleId in 1..maxFreeStyles

    fun canAddCustomReminder(currentCount: Int, maxAllowed: Int, isEditExisting: Boolean): Boolean =
        isEditExisting || currentCount < maxAllowed

    fun resolveCachedIsPlus(
        record: CachedMembershipRecord,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (record.uid.isBlank()) return false
        if (record.planId.equals("free", ignoreCase = true)) return false
        if (!record.status.equals("active", ignoreCase = true)) return false
        if (record.lastVerifiedMs <= 0L) return false
        if (nowMillis - record.lastVerifiedMs > OFFLINE_GRACE_MILLIS) return false

        val expiresRaw = record.expiresAt
        if (!expiresRaw.isNullOrBlank()) {
            val expiresMs = parseIsoTimestampMillis(expiresRaw) ?: return false
            if (expiresMs <= nowMillis) return false
        }
        return true
    }

    fun parseIsoTimestampMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(raw.trim())?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    fun formatIsoUtc(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(java.util.Date(millis))
    }
}
