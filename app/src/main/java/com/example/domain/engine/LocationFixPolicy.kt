package com.example.domain.engine

object LocationFixPolicy {
    const val MAX_CACHED_LOCATION_AGE_MILLIS = 5 * 60 * 1000L

    fun isAcceptable(
        latitude: Double?,
        longitude: Double?,
        fixTimeMillis: Long?,
        nowMillis: Long,
        maxAgeMillis: Long = MAX_CACHED_LOCATION_AGE_MILLIS
    ): Boolean {
        if (latitude == null || longitude == null || fixTimeMillis == null) return false
        if (!latitude.isFinite() || !longitude.isFinite()) return false
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return false
        if (fixTimeMillis <= 0L || maxAgeMillis < 0L) return false

        val ageMillis = nowMillis - fixTimeMillis
        return ageMillis in 0L..maxAgeMillis
    }
}
