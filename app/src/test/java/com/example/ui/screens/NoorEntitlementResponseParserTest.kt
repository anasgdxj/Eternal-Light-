package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoorEntitlementResponseParserTest {
    @Test
    fun parsesFreeEntitlementAsConfirmedFreeState() {
        val result = parseNoorEntitlementResponse(
            """{"plan":"free","status":"inactive","features":[],"startsAt":null,"expiresAt":null}"""
        )

        assertEquals(NoorEntitlementUi(), result)
    }

    @Test
    fun parsesActiveMonthlyEntitlementUsingBackendFieldNames() {
        val result = parseNoorEntitlementResponse(
            """{"plan":"plus_monthly","status":"active","features":["expanded_audio_library"],"startsAt":"2026-12-01T00:00:00.000Z","expiresAt":"2027-01-01T00:00:00.000Z"}"""
        )

        assertNotNull(result)
        assertEquals("plus_monthly", result?.plan)
        assertEquals("active", result?.status)
        assertEquals("2027-01-01T00:00:00.000Z", result?.expiresAt)
    }

    @Test
    fun acceptsLifetimeEntitlementWithoutExpiry() {
        val result = parseNoorEntitlementResponse(
            """{"plan":"plus_lifetime","status":"active","features":[],"startsAt":"2026-12-01T00:00:00.000Z","expiresAt":null}"""
        )

        assertNotNull(result)
        assertEquals("plus_lifetime", result?.plan)
        assertEquals("active", result?.status)
        assertNull(result?.expiresAt)
    }

    @Test
    fun rejectsUnknownPlansAndInactivePlusStates() {
        val unknownPlan = parseNoorEntitlementResponse(
            """{"plan":"enterprise","status":"active","expiresAt":null}"""
        )
        val inactivePlus = parseNoorEntitlementResponse(
            """{"plan":"plus_yearly","status":"inactive","expiresAt":"2027-01-01T00:00:00.000Z"}"""
        )

        assertNull(unknownPlan)
        assertNull(inactivePlus)
    }

    @Test
    fun malformedResponseIsNotMisrepresentedAsFree() {
        assertNull(parseNoorEntitlementResponse("not-json"))
    }

    @Test
    fun malformedPaidExpiryIsNotAccepted() {
        val result = parseNoorEntitlementResponse(
            """{"plan":"plus_yearly","status":"active","expiresAt":null}"""
        )

        assertNull(result)
    }
}
