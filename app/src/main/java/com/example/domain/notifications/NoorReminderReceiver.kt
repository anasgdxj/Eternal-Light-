package com.example.domain.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.local.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NoorReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "نُور الأَبَد"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "حان وقت الذكر والصلاة"
        val targetRoute = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_ROUTE) ?: "portal"
        val requestCode = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, 1001)

        try {
            NoorNotificationHelper.showReminderNotification(
                context = context,
                notificationId = requestCode,
                titleArabic = title,
                bodyArabic = body,
                targetRoute = targetRoute
            )
        } catch (exception: Exception) {
            Log.e("NoorReminder", "Failed to display reminder notification $requestCode", exception)
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val prefsManager = PreferencesManager(appContext)
                val prefs = prefsManager.preferencesFlow.first()
                val reminders = prefsManager.reminderSettingsFlow.first()
                ReminderScheduler.rescheduleAll(appContext, prefs, reminders)
            } catch (exception: Exception) {
                Log.e("NoorReminder", "Failed to reschedule reminder $requestCode", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
