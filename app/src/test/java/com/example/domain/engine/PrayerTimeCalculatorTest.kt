package com.example.domain.engine

import com.example.domain.model.CityLocation
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrayerTimeCalculatorTest {

    private val istanbul = CityLocation(
        id = "istanbul",
        nameArabic = "إسطنبول",
        countryArabic = "تركيا",
        latitude = 41.0082,
        longitude = 28.9784,
        timeZoneId = "Europe/Istanbul"
    )

    @Test
    fun qiblaBearingIsBoundedAndPointsNorthFromTheKaaba() {
        val istanbulBearing = PrayerTimeCalculator.calculateQiblaBearing(
            istanbul.latitude,
            istanbul.longitude
        )
        assertTrue("Bearing must be in [0, 360)", istanbulBearing >= 0.0 && istanbulBearing < 360.0)

        val atKaaba = PrayerTimeCalculator.calculateQiblaBearing(21.422487, 39.826206)
        assertEquals(0.0, atKaaba, 1e-6)
    }

    @Test
    fun scheduleContainsAllDailyEventsInChronologicalOrder() {
        val localTime = Calendar.getInstance(TimeZone.getTimeZone(istanbul.timeZoneId)).apply {
            clear()
            set(2026, Calendar.JUNE, 15, 12, 0, 0)
        }

        val schedule = PrayerTimeCalculator.computeSchedule(
            city = istanbul,
            method = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
            isFromGps = false,
            nowMillis = localTime.timeInMillis
        )

        assertEquals(
            listOf(
                PrayerKey.FAJR,
                PrayerKey.SUNRISE,
                PrayerKey.DHUHR,
                PrayerKey.ASR,
                PrayerKey.MAGHRIB,
                PrayerKey.ISHA
            ),
            schedule.entries.map { it.key }
        )
        assertEquals(6, schedule.entries.size)

        val seconds = schedule.entries.map { it.hour24 * 3600 + it.minute * 60 }
        assertTrue(
            "Prayer events should be ordered from Fajr through Isha",
            seconds.zipWithNext().all { (earlier, later) -> earlier < later }
        )
        assertNotNull(schedule.nextPrayer)
        assertTrue(schedule.countdownText.matches(Regex("\\d{2}:\\d{2}:\\d{2}")))
        assertTrue(schedule.intervalProgress in 0f..1f)
    }
}
