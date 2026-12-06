package com.example.domain.notifications

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderSchedulerTest {

    private val istanbulTimeZone = TimeZone.getTimeZone("Europe/Istanbul")

    private fun localDateTime(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0
    ): Calendar = Calendar.getInstance(istanbulTimeZone).apply {
        clear()
        set(year, month, day, hour, minute, second)
        set(Calendar.MILLISECOND, 0)
    }

    @Test
    fun schedulesFutureTimeOnTheSameLocalDay() {
        val now = localDateTime(2026, Calendar.DECEMBER, 6, 8, 30)
        val expected = localDateTime(2026, Calendar.DECEMBER, 6, 9, 15)

        val actual = ReminderScheduler.computeNextTriggerMillis(
            hour24 = 9,
            minute = 15,
            nowMillis = now.timeInMillis,
            timeZone = istanbulTimeZone
        )

        assertEquals(expected.timeInMillis, actual)
    }

    @Test
    fun schedulesPastTimeOnTheFollowingLocalDay() {
        val now = localDateTime(2026, Calendar.DECEMBER, 6, 10, 30)
        val expected = localDateTime(2026, Calendar.DECEMBER, 7, 8, 0)

        val actual = ReminderScheduler.computeNextTriggerMillis(
            hour24 = 8,
            minute = 0,
            nowMillis = now.timeInMillis,
            timeZone = istanbulTimeZone
        )

        assertEquals(expected.timeInMillis, actual)
    }

    @Test
    fun avoidsSchedulingWithinFiveSecondsOfTheCurrentTime() {
        val now = localDateTime(2026, Calendar.DECEMBER, 6, 9, 59, 55)
        val expected = localDateTime(2026, Calendar.DECEMBER, 7, 10, 0)

        val actual = ReminderScheduler.computeNextTriggerMillis(
            hour24 = 10,
            minute = 0,
            nowMillis = now.timeInMillis,
            timeZone = istanbulTimeZone
        )

        assertEquals(expected.timeInMillis, actual)
    }

    @Test
    fun respectsTheSuppliedTimeZone() {
        val now = localDateTime(2026, Calendar.DECEMBER, 6, 23, 0)
        val expected = localDateTime(2026, Calendar.DECEMBER, 7, 6, 45)

        val actual = ReminderScheduler.computeNextTriggerMillis(
            hour24 = 6,
            minute = 45,
            nowMillis = now.timeInMillis,
            timeZone = istanbulTimeZone
        )

        val actualCalendar = Calendar.getInstance(istanbulTimeZone).apply {
            timeInMillis = actual
        }
        assertEquals(expected.get(Calendar.DAY_OF_YEAR), actualCalendar.get(Calendar.DAY_OF_YEAR))
        assertEquals(expected.get(Calendar.HOUR_OF_DAY), actualCalendar.get(Calendar.HOUR_OF_DAY))
        assertEquals(expected.get(Calendar.MINUTE), actualCalendar.get(Calendar.MINUTE))
    }
}
