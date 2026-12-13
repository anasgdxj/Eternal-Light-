package com.example

import com.example.domain.icons.NoorAppIconStyle
import com.example.membership.AnasqorPlusApiClient
import com.example.membership.CachedMembershipRecord
import com.example.membership.CloudSyncPayload
import com.example.membership.MembershipCachePolicy
import com.example.membership.MembershipEffectiveStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MembershipUnitTest {

    @Test
    fun `membership cache policy enforces UID, active status, expiry date, and 72h grace cap`() {
        val now = 1_800_000_000_000L
        val futureIso = MembershipCachePolicy.formatIsoUtc(now + 10L * 86_400_000L)
        val pastIso = MembershipCachePolicy.formatIsoUtc(now - 60_000L)

        // Valid monthly within 72h verification window
        val validMonthly = CachedMembershipRecord(
            uid = "user_1",
            email = "member@anasqor.app",
            planId = "monthly",
            status = "active",
            expiresAt = futureIso,
            lastVerifiedMs = now - 3_600_000L
        )
        assertTrue(MembershipCachePolicy.resolveCachedIsPlus(validMonthly, now))

        // Valid lifetime with null expiresAt within 72h grace window
        val validLifetime = validMonthly.copy(planId = "lifetime", expiresAt = null)
        assertTrue(MembershipCachePolicy.resolveCachedIsPlus(validLifetime, now))

        // Expired timestamp blocks offline cache even if lastVerifiedMs is recent
        assertFalse(
            MembershipCachePolicy.resolveCachedIsPlus(validMonthly.copy(expiresAt = pastIso), now)
        )

        // Stale verification (> 72h) blocks PLUS access until re-verified online
        assertFalse(
            MembershipCachePolicy.resolveCachedIsPlus(
                validMonthly.copy(lastVerifiedMs = now - MembershipCachePolicy.OFFLINE_GRACE_MILLIS - 1L),
                now
            )
        )

        // Revoked / Disabled / Free / Blank UID never unlock PLUS
        assertFalse(MembershipCachePolicy.resolveCachedIsPlus(validMonthly.copy(status = "revoked"), now))
        assertFalse(MembershipCachePolicy.resolveCachedIsPlus(validMonthly.copy(status = "disabled"), now))
        assertFalse(MembershipCachePolicy.resolveCachedIsPlus(validMonthly.copy(planId = "free"), now))
        assertFalse(MembershipCachePolicy.resolveCachedIsPlus(validMonthly.copy(uid = ""), now))
    }

    @Test
    fun `entitlement helpers preserve core free tiers and gate PLUS enhancements`() {
        // Fonts
        assertTrue(MembershipCachePolicy.isFontAllowed("ibm_plex", isPlusActive = false))
        assertTrue(MembershipCachePolicy.isFontAllowed("cairo", isPlusActive = false))
        assertFalse(MembershipCachePolicy.isFontAllowed("tajawal", isPlusActive = false))
        assertFalse(MembershipCachePolicy.isFontAllowed("noto_naskh", isPlusActive = false))
        assertTrue(MembershipCachePolicy.isFontAllowed("noto_naskh", isPlusActive = true))

        // App icons
        assertTrue(MembershipCachePolicy.isAppIconAllowed(NoorAppIconStyle.MISHKAT_EMERALD, isPlusActive = false))
        assertFalse(MembershipCachePolicy.isAppIconAllowed(NoorAppIconStyle.CELESTIAL_NIGHT, isPlusActive = false))
        assertFalse(MembershipCachePolicy.isAppIconAllowed(NoorAppIconStyle.SACRED_STAR, isPlusActive = false))
        assertTrue(MembershipCachePolicy.isAppIconAllowed(NoorAppIconStyle.SACRED_STAR, isPlusActive = true))

        // Floating overlay styles (1..8 free, 9..30 PLUS)
        assertTrue(MembershipCachePolicy.isOverlayStyleAllowed(1, maxFreeStyles = 8, isPlusActive = false))
        assertTrue(MembershipCachePolicy.isOverlayStyleAllowed(8, maxFreeStyles = 8, isPlusActive = false))
        assertFalse(MembershipCachePolicy.isOverlayStyleAllowed(9, maxFreeStyles = 8, isPlusActive = false))
        assertFalse(MembershipCachePolicy.isOverlayStyleAllowed(30, maxFreeStyles = 8, isPlusActive = false))
        assertTrue(MembershipCachePolicy.isOverlayStyleAllowed(30, maxFreeStyles = 8, isPlusActive = true))

        // Custom reminders (max 2 free, edits always allowed)
        assertTrue(MembershipCachePolicy.canAddCustomReminder(currentCount = 0, maxAllowed = 2, isEditExisting = false))
        assertTrue(MembershipCachePolicy.canAddCustomReminder(currentCount = 1, maxAllowed = 2, isEditExisting = false))
        assertFalse(MembershipCachePolicy.canAddCustomReminder(currentCount = 2, maxAllowed = 2, isEditExisting = false))
        assertTrue(MembershipCachePolicy.canAddCustomReminder(currentCount = 2, maxAllowed = 2, isEditExisting = true))
        assertTrue(MembershipCachePolicy.canAddCustomReminder(currentCount = 20, maxAllowed = 100, isEditExisting = false))
    }

    @Test
    fun `api client parses plans, membership me, and cloud sync responses matching Cloudflare endpoints`() {
        val plansJson = """
            {
              "plans": [
                {
                  "code": "monthly",
                  "nameAr": "نُور الأَبَد بلس شهري",
                  "nameEn": "Noor Al-Abad Plus Monthly",
                  "priceCents": 299,
                  "currency": "USD",
                  "durationDays": 30,
                  "badgeAr": "مرن شهرياً",
                  "features": [
                    {"key": "cloud_backup_sync", "titleAr": "مزامنة سحابية للختمة والمحفوظات"}
                  ]
                }
              ],
              "paymentGateway": {
                "enabled": false,
                "mode": "disabled",
                "noticeAr": "الدفع الإلكتروني معطّل حالياً."
              }
            }
        """.trimIndent()

        val plans = AnasqorPlusApiClient.parsePlansResponse(plansJson)
        assertEquals(1, plans.plans.size)
        assertEquals("monthly", plans.plans.first().id)
        assertEquals(299, plans.plans.first().priceCents)
        assertEquals(30, plans.plans.first().durationDays)
        assertEquals("مرن شهرياً", plans.plans.first().badgeText)
        assertEquals("مزامنة سحابية للختمة والمحفوظات", plans.plans.first().features.first())
        assertFalse(plans.paymentGateway.enabled)
        assertEquals("disabled", plans.paymentGateway.mode)

        val meJson = """
            {
              "user": {
                "uid": "uid_42",
                "email": "anas@example.com",
                "displayName": "Anas",
                "accountStatus": "active"
              },
              "membership": {
                "planCode": "yearly",
                "effectiveStatus": "active",
                "isPlus": true,
                "startedAt": "2026-12-01T00:00:00.000Z",
                "expiresAt": "2027-12-01T00:00:00.000Z",
                "remainingDays": 353,
                "source": "admin_manual"
              },
              "entitlements": {
                "cloudBackupSync": true,
                "premiumTypographyAndIcons": true,
                "allFloatingOverlayStyles": true,
                "unlimitedCustomReminders": true,
                "extendedKhatmahAnalytics": true,
                "plusSupporterBadge": true,
                "maxCustomReminders": 100,
                "maxFloatingOverlayStyles": 30
              },
              "paymentGateway": { "enabled": false, "mode": "disabled" }
            }
        """.trimIndent()

        val me = AnasqorPlusApiClient.parseMembershipMeResponse(meJson)
        assertEquals("uid_42", me.snapshot.uid)
        assertEquals("yearly", me.snapshot.planId)
        assertEquals(MembershipEffectiveStatus.ACTIVE, me.snapshot.effectiveStatus)
        assertTrue(me.snapshot.isPlus)
        assertEquals(353, me.snapshot.daysRemaining)
        assertEquals(100, me.snapshot.entitlements.maxCustomReminders)
        assertEquals(30, me.snapshot.entitlements.maxFloatingOverlayStyles)
        assertTrue(me.snapshot.entitlements.cloudBackupSync)

        val payload = CloudSyncPayload(
            lastReadSurahId = 18,
            lastReadAyahNumber = 10,
            khatmahTargetDays = 14,
            completedKhatmahJuz = listOf(1, 2, 16),
            favoriteSurahIds = listOf(1, 18),
            favoriteAsmaIds = listOf(1, 99),
            bookmarkedAyahKeys = listOf("18:10"),
            dhikrLifetimeCount = 550,
            clientUpdatedAt = "2026-12-13T00:00:00Z"
        )
        val encoded = AnasqorPlusApiClient.encodeCloudSyncPayload(payload)
        val fetched = AnasqorPlusApiClient.parseCloudSyncFetchResponse(
            """{"hasSnapshot":true,"updatedAt":"2026-12-13T00:01:00Z","snapshot":$encoded}"""
        )
        assertEquals("2026-12-13T00:01:00Z", fetched.updatedAt)
        assertEquals(18, fetched.snapshot?.lastReadSurahId)
        assertEquals(listOf(1, 2, 16), fetched.snapshot?.completedKhatmahJuz)
        assertEquals(550, fetched.snapshot?.dhikrLifetimeCount)

        val emptyFetched = AnasqorPlusApiClient.parseCloudSyncFetchResponse("""{"hasSnapshot":false,"snapshot":null}""")
        assertNull(emptyFetched.snapshot)
    }
}
