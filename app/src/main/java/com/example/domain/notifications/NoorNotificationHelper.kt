package com.example.domain.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NoorNotificationHelper {

    const val CHANNEL_ID = "noor_daily_reminders"
    const val CHANNEL_PRAYER_ID = "noor_prayer_times"
    const val EXTRA_TARGET_ROUTE = "extra_target_route"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun canShowHeadsUp(context: Context): Boolean {
        ensureChannel(context)
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        val dailyChannel = manager.getNotificationChannel(CHANNEL_ID) ?: return false
        val prayerChannel = manager.getNotificationChannel(CHANNEL_PRAYER_ID) ?: dailyChannel
        return dailyChannel.importance >= NotificationManager.IMPORTANCE_HIGH &&
            prayerChannel.importance >= NotificationManager.IMPORTANCE_HIGH
    }

    fun openReminderNotificationSettings(context: Context) {
        ensureChannel(context)
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra("app_package", context.packageName)
                putExtra("app_uid", context.applicationInfo.uid)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val dailyChannel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    enableVibration(true)
                    enableLights(true)
                }
                manager.createNotificationChannel(dailyChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_PRAYER_ID) == null) {
                val prayerChannel = NotificationChannel(
                    CHANNEL_PRAYER_ID,
                    context.getString(R.string.prayer_notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.prayer_notification_channel_desc)
                    enableVibration(true)
                    enableLights(true)
                }
                manager.createNotificationChannel(prayerChannel)
            }
        }
    }

    fun showReminderNotification(
        context: Context,
        notificationId: Int,
        titleArabic: String,
        bodyArabic: String,
        targetRoute: String,
        isPrayerAlert: Boolean = false,
        enableSnooze: Boolean = true
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (isPrayerAlert) CHANNEL_PRAYER_ID else CHANNEL_ID
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_noor)
            .setContentTitle(titleArabic)
            .setContentText(bodyArabic)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyArabic))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(
                if (isPrayerAlert) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_REMINDER
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (enableSnooze) {
            val snoozeIntent = Intent(context, NoorReminderReceiver::class.java).apply {
                action = ReminderScheduler.ACTION_SNOOZE_REMINDER
                putExtra(ReminderScheduler.EXTRA_TITLE, titleArabic)
                putExtra(ReminderScheduler.EXTRA_BODY, bodyArabic)
                putExtra(ReminderScheduler.EXTRA_TARGET_ROUTE, targetRoute)
                putExtra(ReminderScheduler.EXTRA_REQUEST_CODE, notificationId)
                putExtra(ReminderScheduler.EXTRA_IS_PRAYER_ALERT, isPrayerAlert)
            }
            val snoozePi = PendingIntent.getBroadcast(
                context,
                5000 + (notificationId.coerceAtLeast(0) % 1000),
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_stat_noor,
                "تأجيل ١٠ د",
                snoozePi
            )
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
        }
    }
}
