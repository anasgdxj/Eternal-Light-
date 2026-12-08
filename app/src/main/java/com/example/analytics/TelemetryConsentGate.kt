package com.example.analytics

/**
 * Invalidates asynchronous telemetry work whenever the user changes consent.
 * A token is valid only for the exact enabled-consent session that created it.
 */
internal class TelemetryConsentGate {
    @Volatile
    private var enabled = false

    @Volatile
    private var generation = 0L

    @Synchronized
    fun setEnabled(value: Boolean): Long {
        generation += 1L
        enabled = value
        return generation
    }

    @Synchronized
    fun currentEnabledGeneration(): Long? {
        return if (enabled) generation else null
    }

    @Synchronized
    fun isCurrent(generationToken: Long): Boolean {
        return enabled && generation == generationToken
    }
}
