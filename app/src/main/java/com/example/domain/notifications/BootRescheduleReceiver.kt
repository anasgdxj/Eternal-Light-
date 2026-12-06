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

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val supportedActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED
        )
        val receivedAction = intent.action
        if (receivedAction !in supportedActions) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefsManager = PreferencesManager(appContext)
                val prefs = prefsManager.preferencesFlow.first()
                val reminders = prefsManager.reminderSettingsFlow.first()
                ReminderScheduler.rescheduleAll(appContext, prefs, reminders)
            } catch (exception: Exception) {
                Log.e(
                    TAG,
                    "Failed to reschedule reminders after $receivedAction",
                    exception
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "NoorReminder"
    }
}
