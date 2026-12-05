package com.example.domain.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NoorReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "نُور الأَبَد"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "حان وقت الذكر والصلاة"
        val targetRoute = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_ROUTE) ?: "portal"
        val requestCode = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, 1001)

        NoorNotificationHelper.showReminderNotification(
            context = context,
            notificationId = requestCode,
            titleArabic = title,
            bodyArabic = body,
            targetRoute = targetRoute
        )

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefsManager = PreferencesManager(context.applicationContext)
                val prefs = prefsManager.preferencesFlow.first()
                val reminders = prefsManager.reminderSettingsFlow.first()
                ReminderScheduler.rescheduleAll(context.applicationContext, prefs, reminders)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
