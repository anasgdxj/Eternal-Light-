package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoorEntitlementResponseParserTest {
    @Test
    fun parsesFreeEntitlement() {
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

        assertEquals("plus_monthly", result.plan)
        assertEquals("active", result.status)
        assertEquals("2027-01-01T00:00:00.000Z", result.expiresAt)
    }

    @Test
    fun acceptsLifetimeEntitlementWithoutExpiry() {
        val result = parseNoorEntitlementResponse(
            """{"plan":"plus_lifetime","status":"active","features":[],"startsAt":"2026-12-01T00:00:00.000Z","expiresAt":null}"""
        )

        assertEquals("plus_lifetime", result.plan)
        assertEquals("active", result.status)
        assertNull(result.expiresAt)
    }

    @Test
    fun rejectsUnknownPlansAndInactiveStatuses() {
        val unknownPlan = parseNoorEntitlementResponse(
            """{"plan":"enterprise","status":"active","expiresAt":null}"""
        )
        val inactivePlus = parseNoorEntitlementResponse(
            """{"plan":"plus_yearly","status":"inactive","expiresAt":"2027-01-01T00:00:00.000Z"}"""
        )

        assertEquals(NoorEntitlementUi(), unknownPlan)
        assertEquals(NoorEntitlementUi(), inactivePlus)
    }

    @Test
    fun malformedResponseFallsBackToFree() {
        assertEquals(NoorEntitlementUi(), parseNoorEntitlementResponse("not-json"))
    }
}
