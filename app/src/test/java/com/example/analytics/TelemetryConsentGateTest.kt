package com.example.analytics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryConsentGateTest {

    @Test
    fun disabledByDefaultHasNoEnabledGeneration() {
        val gate = TelemetryConsentGate()

        assertTrue(gate.currentEnabledGeneration() == null)
    }

    @Test
    fun enablingCreatesAValidConsentGeneration() {
        val gate = TelemetryConsentGate()

        val generation = gate.setEnabled(true)

        assertNotNull(generation)
        assertTrue(gate.isCurrent(generation))
        assertTrue(gate.currentEnabledGeneration() == generation)
    }

    @Test
    fun disablingInvalidatesOutstandingWork() {
        val gate = TelemetryConsentGate()
        val generation = gate.setEnabled(true)

        gate.setEnabled(false)

        assertFalse(gate.isCurrent(generation))
        assertTrue(gate.currentEnabledGeneration() == null)
    }

    @Test
    fun reEnablingDoesNotReviveAnEarlierConsentGeneration() {
        val gate = TelemetryConsentGate()
        val previousGeneration = gate.setEnabled(true)

        gate.setEnabled(false)
        val currentGeneration = gate.setEnabled(true)

        assertFalse(gate.isCurrent(previousGeneration))
        assertTrue(gate.isCurrent(currentGeneration))
    }
}
