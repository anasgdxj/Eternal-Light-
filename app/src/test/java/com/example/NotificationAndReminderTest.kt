package com.example

import android.app.Notification
import android.app.NotificationManager
import android.net.Uri
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.domain.notifications.NoorNotificationHelper
import com.example.domain.notifications.ReminderScheduler
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationAndReminderTest {

    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun `reminder scheduled later today stays on the same day`() {
        val now = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.DECEMBER, 6, 6, 30, 0)
        }
        val expected = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.DECEMBER, 6, 7, 0, 0)
        }

        val actual = ReminderScheduler.computeNextTriggerMillis(
            hour24 = 7,
            minute = 0,
            nowMillis = now.timeInMillis,
            timeZone = utc
        )

        assertEquals(expected.timeInMillis, actual)
    }

    @Test
    fun `reminder time already passed moves to tomorrow`() {
        val now = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.DECEMBER, 6, 7, 1, 0)
        }
        val expected = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.DECEMBER, 7, 7, 0, 0)
        }

        val actual = ReminderScheduler.computeNextTriggerMillis(
            hour24 = 7,
            minute = 0,
            nowMillis = now.timeInMillis,
            timeZone = utc
        )

        assertEquals(expected.timeInMillis, actual)
        assertEquals(true, actual > now.timeInMillis)
    }

    @Test
    fun `notification channel is created with heads up importance`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NoorNotificationHelper.ensureChannel(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = manager.getNotificationChannel(NoorNotificationHelper.CHANNEL_ID)

        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel?.importance)
        assertEquals(true, NoorNotificationHelper.canShowHeadsUp(context))
    }


    @Test
    fun `prayer and daily reminder channels use separate branded sounds and vibration patterns`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NoorNotificationHelper.ensureChannel(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val daily = manager.getNotificationChannel(NoorNotificationHelper.CHANNEL_ID)
        val prayer = manager.getNotificationChannel(NoorNotificationHelper.CHANNEL_PRAYER_ID)

        assertNotNull(daily)
        assertNotNull(prayer)
        assertEquals(
            Uri.parse("android.resource://${context.packageName}/${R.raw.noor_notification_chime}"),
            daily?.sound
        )
        assertEquals(
            Uri.parse("android.resource://${context.packageName}/${R.raw.noor_prayer_chime}"),
            prayer?.sound
        )
        assertNotEquals(daily?.sound, prayer?.sound)
        assertArrayEquals(longArrayOf(0, 120, 70, 120), daily?.vibrationPattern)
        assertArrayEquals(longArrayOf(0, 220, 100, 220), prayer?.vibrationPattern)
        assertEquals(Notification.VISIBILITY_PRIVATE, daily?.lockscreenVisibility)
    }

    @Test
    fun `large notification identity is rendered from the Noor brand vector`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(NoorNotificationHelper.createBrandLargeIcon(context))
    }

    @Test
    fun `monochrome status icon is available to Android notifications`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(context.getDrawable(R.drawable.ic_stat_noor))
    }
}
