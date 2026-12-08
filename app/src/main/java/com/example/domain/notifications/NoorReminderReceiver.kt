package com.example.domain.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.PreferencesManager
import com.example.widget.NoorHomeWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NoorReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "نُور الأَبَد"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "حان وقت الذكر والصلاة"
        val targetRoute = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_ROUTE) ?: "portal"
        val requestCode = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, 1001)
        val isPrayerAlert = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_PRAYER_ALERT, false)

        if (intent.action == ReminderScheduler.ACTION_SNOOZE_REMINDER) {
            runCatching {
                NotificationManagerCompat.from(appContext).cancel(requestCode)
            }
            ReminderScheduler.scheduleSnoozeAlarm(
                context = appContext,
                notificationId = requestCode,
                title = title,
                body = body,
                targetRoute = targetRoute,
                isPrayerAlert = isPrayerAlert,
                delayMinutes = 10
            )
            return
        }

        try {
            NoorNotificationHelper.showReminderNotification(
                context = appContext,
                notificationId = requestCode,
                titleArabic = title,
                bodyArabic = body,
                targetRoute = targetRoute,
                isPrayerAlert = isPrayerAlert,
                enableSnooze = true
            )
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to display reminder notification $requestCode", exception)
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefsManager = PreferencesManager(appContext)
                val prefs = prefsManager.preferencesFlow.first()
                val reminders = prefsManager.reminderSettingsFlow.first()
                ReminderScheduler.rescheduleAll(appContext, prefs, reminders)
                NoorHomeWidgetUpdater.refreshAllNow(appContext)
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to reschedule reminder $requestCode", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "NoorReminder"
    }
}
