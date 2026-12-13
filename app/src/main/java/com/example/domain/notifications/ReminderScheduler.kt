package com.example.domain.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.UserPreferencesState
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.model.CityLocation
import com.example.domain.model.PrayerKey
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderSettingsState
import com.example.domain.model.ScheduledReminderConfig
import java.util.Calendar
import java.util.TimeZone

object ReminderScheduler {

    const val ACTION_SNOOZE_REMINDER = "com.example.action.SNOOZE_REMINDER"

    const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_TARGET_ROUTE = "extra_target_route"
    const val EXTRA_REQUEST_CODE = "extra_request_code"
    const val EXTRA_IS_PRAYER_ALERT = "extra_is_prayer_alert"

    private const val TYPE_CUSTOM = "custom"
    private const val TYPE_PRAYER = "prayer"
    private const val TYPE_CUSTOM_PUSH = "custom_push"
    private const val TYPE_SNOOZE = "snooze"

    private const val CUSTOM_PUSH_BASE_CODE = 3000
    private const val MAX_CUSTOM_PUSH_SLOTS = 50
    private const val SNOOZE_BASE_CODE = 4000

    private val autoPrayerKeys = listOf(
        PrayerKey.FAJR,
        PrayerKey.DHUHR,
        PrayerKey.ASR,
        PrayerKey.MAGHRIB,
        PrayerKey.ISHA
    )

    fun prayerRequestCode(key: PrayerKey): Int = 2000 + key.ordinal

    fun computeNextTriggerMillis(
        hour24: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun computeNextPrayerTriggerMillis(
        todayHour24: Int,
        todayMinute: Int,
        tomorrowHour24: Int,
        tomorrowMinute: Int,
        offsetMinutesBefore: Int,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, todayHour24)
            set(Calendar.MINUTE, todayMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -offsetMinutesBefore)
        }
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.timeInMillis = nowMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, tomorrowHour24)
            cal.set(Calendar.MINUTE, tomorrowMinute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.MINUTE, -offsetMinutesBefore)
        }
        return cal.timeInMillis
    }

    fun resolveCustomReminderCopy(config: ScheduledReminderConfig): Pair<String, String> {
        val (defaultTitle, defaultBody) = defaultReminderCopy(config.kind)
        val custom = config.customMessage.trim()
        return defaultTitle to (custom.ifEmpty { defaultBody })
    }

    fun rescheduleAll(
        context: Context,
        prefs: UserPreferencesState,
        reminders: ReminderSettingsState
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // 1. Built-in Daily Reminders (Morning Adhkar, Evening Adhkar, Custom Prayer, Daily Wird)
        reminders.customConfigs().forEach { config ->
            if (config.enabled) {
                val triggerAt = computeNextTriggerMillis(config.hour24, config.minute)
                val (title, body) = resolveCustomReminderCopy(config)
                scheduleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = config.kind.requestCode,
                    triggerAtMillis = triggerAt,
                    type = TYPE_CUSTOM,
                    reminderId = config.kind.id,
                    title = title,
                    body = body,
                    targetRoute = config.kind.targetRoute,
                    isPrayerAlert = config.kind == ReminderKind.CUSTOM_PRAYER
                )
            } else {
                cancelAlarm(context, alarmManager, config.kind.requestCode)
            }
        }

        // 2. Automatic 5 Daily Prayer Reminders based on active city/GPS + offset
        val activeCity = resolveActiveCity(prefs)
        val nowMillis = System.currentTimeMillis()
        val todaySchedule = PrayerTimeCalculator.computeSchedule(
            city = activeCity,
            method = prefs.calculationMethod,
            isFromGps = prefs.useGpsCoordinates && prefs.gpsLatitude != null,
            nowMillis = nowMillis
        )
        val tomorrowSchedule = PrayerTimeCalculator.computeSchedule(
            city = activeCity,
            method = prefs.calculationMethod,
            isFromGps = prefs.useGpsCoordinates && prefs.gpsLatitude != null,
            nowMillis = nowMillis + 86_400_000L
        )
        val tz = TimeZone.getTimeZone(activeCity.timeZoneId)

        autoPrayerKeys.forEach { key ->
            val reqCode = prayerRequestCode(key)
            if (reminders.enabledAutoPrayers.contains(key)) {
                val todayEntry = todaySchedule.entries.firstOrNull { it.key == key }
                if (todayEntry != null) {
                    val tomorrowEntry = tomorrowSchedule.entries.firstOrNull { it.key == key } ?: todayEntry
                    val triggerAtMillis = computeNextPrayerTriggerMillis(
                        todayHour24 = todayEntry.hour24,
                        todayMinute = todayEntry.minute,
                        tomorrowHour24 = tomorrowEntry.hour24,
                        tomorrowMinute = tomorrowEntry.minute,
                        offsetMinutesBefore = reminders.prayerOffset.minutesBefore,
                        nowMillis = nowMillis,
                        timeZone = tz
                    )

                    val offsetNote = if (reminders.prayerOffset.minutesBefore == 0) {
                        "حان الآن موعد صلاة ${key.nameArabic} في ${activeCity.nameArabic} (${todayEntry.formattedTime})."
                    } else {
                        "اقترب موعد صلاة ${key.nameArabic} بعد ${reminders.prayerOffset.minutesBefore} دقائق (${todayEntry.formattedTime})."
                    }

                    scheduleAlarm(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = reqCode,
                        triggerAtMillis = triggerAtMillis,
                        type = TYPE_PRAYER,
                        reminderId = key.name,
                        title = "تذكير صلاة ${key.nameArabic}",
                        body = offsetNote,
                        targetRoute = "prayer",
                        isPrayerAlert = true
                    )
                }
            } else {
                cancelAlarm(context, alarmManager, reqCode)
            }
        }

        // 3. User-created Custom Push Notifications (up to MAX_CUSTOM_PUSH_SLOTS)
        val activeSlots = reminders.customPushReminders.take(MAX_CUSTOM_PUSH_SLOTS)
        activeSlots.forEachIndexed { index, item ->
            val reqCode = CUSTOM_PUSH_BASE_CODE + index
            if (item.enabled) {
                val triggerAt = computeNextTriggerMillis(item.hour24, item.minute)
                val safeTitle = item.titleArabic.trim().ifEmpty { "تذكير نُور الأَبَد" }
                val safeBody = item.bodyArabic.trim().ifEmpty { "ألا بذكر الله تطمئن القلوب." }
                scheduleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = reqCode,
                    triggerAtMillis = triggerAt,
                    type = TYPE_CUSTOM_PUSH,
                    reminderId = item.id,
                    title = safeTitle,
                    body = safeBody,
                    targetRoute = item.targetRoute,
                    isPrayerAlert = item.targetRoute == "prayer"
                )
            } else {
                cancelAlarm(context, alarmManager, reqCode)
            }
        }
        for (unusedIndex in activeSlots.size until MAX_CUSTOM_PUSH_SLOTS) {
            cancelAlarm(context, alarmManager, CUSTOM_PUSH_BASE_CODE + unusedIndex)
        }
    }

    fun scheduleSnoozeAlarm(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        targetRoute: String,
        isPrayerAlert: Boolean,
        delayMinutes: Int = 10
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val reqCode = SNOOZE_BASE_CODE + (notificationId.coerceAtLeast(0) % 500)
        val triggerAtMillis = System.currentTimeMillis() + delayMinutes.coerceIn(1, 60) * 60_000L
        scheduleAlarm(
            context = context,
            alarmManager = alarmManager,
            requestCode = reqCode,
            triggerAtMillis = triggerAtMillis,
            type = TYPE_SNOOZE,
            reminderId = "snooze_$notificationId",
            title = title,
            body = body,
            targetRoute = targetRoute,
            isPrayerAlert = isPrayerAlert
        )
    }

    private fun resolveActiveCity(prefs: UserPreferencesState): CityLocation {
        val fallback = CuratedIslamicRepository.cities.firstOrNull { it.id == prefs.selectedCityId }
            ?: CuratedIslamicRepository.cities.first()
        return if (prefs.useGpsCoordinates && prefs.gpsLatitude != null && prefs.gpsLongitude != null) {
            CityLocation(
                id = "gps",
                nameArabic = "موقعك الحالي",
                countryArabic = "تحديد جغرافي تلقائي",
                latitude = prefs.gpsLatitude,
                longitude = prefs.gpsLongitude,
                timeZoneId = TimeZone.getDefault().id
            )
        } else {
            fallback
        }
    }

    private fun defaultReminderCopy(kind: ReminderKind): Pair<String, String> = when (kind) {
        ReminderKind.CUSTOM_PRAYER ->
            "نُور الأَبَد • تذكير الصلاة" to "حافظ على صلاتك في وقتها؛ أرحنا بها يا بلال."
        ReminderKind.MORNING_ADHKAR ->
            "نُور الأَبَد • أذكار الصباح" to "أصبحنا وأصبح الملك لله؛ ابدأ يومك بحصن الذكر والطمأنينة."
        ReminderKind.EVENING_ADHKAR ->
            "نُور الأَبَد • أذكار المساء" to "أمسينا وأمسى الملك لله؛ وقت السكينة وأذكار المساء."
        ReminderKind.DAILY_WIRD ->
            "نُور الأَبَد • الورد والمحاسبة" to "دقائق خاشعة مع ورد القرآن وتدوين أثرك اليومي."
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        type: String,
        reminderId: String,
        title: String,
        body: String,
        targetRoute: String,
        isPrayerAlert: Boolean
    ) {
        val intent = Intent(context, NoorReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, type)
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            putExtra(EXTRA_REQUEST_CODE, requestCode)
            putExtra(EXTRA_IS_PRAYER_ALERT, isPrayerAlert)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (NoorNotificationHelper.canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                return
            } catch (_: SecurityException) {
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, NoorReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }
}
