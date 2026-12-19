package com.example

import com.example.blurshield.data.PinSecurityHelper
import com.example.blurshield.model.AppFilterMode
import com.example.blurshield.model.BlurShieldSettings
import com.example.blurshield.model.BlurShieldUiState
import com.example.blurshield.model.DetectionResult
import com.example.blurshield.model.InstalledAppItem
import com.example.blurshield.model.NormalizedBlurRect
import com.example.blurshield.model.ProtectionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlurShieldUnitTest {

    @Test
    fun pinSecurityHelper_validatesHashesAndVerifiesCorrectly() {
        assertTrue(PinSecurityHelper.isValidPinFormat("1234"))
        assertFalse(PinSecurityHelper.isValidPinFormat("123"))
        assertFalse(PinSecurityHelper.isValidPinFormat("12a4"))

        val salt1 = PinSecurityHelper.generateSalt()
        val salt2 = PinSecurityHelper.generateSalt()
        assertNotEquals(salt1, salt2)

        val hash = PinSecurityHelper.hashPin("4829", salt1)
        assertTrue(PinSecurityHelper.verifyPin("4829", hash, salt1))
        assertFalse(PinSecurityHelper.verifyPin("4820", hash, salt1))
        assertFalse(PinSecurityHelper.verifyPin("4829", hash, salt2))
    }

    @Test
    fun protectionMode_andUiStateFiltering_workAsExpected() {
        assertEquals(ProtectionMode.STRICT, ProtectionMode.fromId("strict"))
        assertEquals(ProtectionMode.KIDS_LOCK, ProtectionMode.fromId("kids_lock"))
        assertEquals(ProtectionMode.SMART, ProtectionMode.fromId("unknown"))

        val apps = listOf(
            InstalledAppItem("com.google.android.youtube", "YouTube", isRecommendedTarget = true),
            InstalledAppItem("com.zhiliaoapp.musically", "TikTok", isRecommendedTarget = true),
            InstalledAppItem("com.android.camera", "Camera", isExcludedSensitiveApp = true)
        )
        val settings = BlurShieldSettings(
            protectionMode = ProtectionMode.KIDS_LOCK,
            includedPackages = setOf("com.google.android.youtube"),
            isKidsLockPinSet = true,
            isSettingsLockedByPin = true
        )
        val searchState = BlurShieldUiState(
            settings = settings,
            installedApps = apps,
            appSearchQuery = "youtube"
        )
        assertTrue(searchState.isKidsPinGateRequired)
        assertEquals(1, searchState.selectedInstalledCount)
        assertEquals(1, searchState.filteredApps.size)
        assertEquals("YouTube", searchState.filteredApps.first().appName)

        assertEquals(
            1,
            searchState.copy(appSearchQuery = "", appFilterMode = AppFilterMode.SELECTED).filteredApps.size
        )
        assertEquals(
            2,
            searchState.copy(appSearchQuery = "", appFilterMode = AppFilterMode.RECOMMENDED).filteredApps.size
        )
        assertEquals(
            1,
            searchState.copy(appSearchQuery = "", appFilterMode = AppFilterMode.SENSITIVE).filteredApps.size
        )
    }

    @Test
    fun detectionResult_reportsProtectedContentProperly() {
        val empty = DetectionResult()
        assertFalse(empty.hasProtectedContent)

        val region = NormalizedBlurRect(0.2f, 0.2f, 0.6f, 0.7f)
        assertTrue(region.isValid())
        assertTrue(DetectionResult(regions = listOf(region)).hasProtectedContent)
        assertTrue(DetectionResult(shouldMaskWholeScreen = true).hasProtectedContent)
    }
}
