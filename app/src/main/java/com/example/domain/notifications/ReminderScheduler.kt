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
import java.util.Calendar
import java.util.TimeZone

object ReminderScheduler {

    const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_TARGET_ROUTE = "extra_target_route"
    const val EXTRA_REQUEST_CODE = "extra_request_code"

    private const val TYPE_CUSTOM = "custom"
    private const val TYPE_PRAYER = "prayer"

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

    fun rescheduleAll(
        context: Context,
        prefs: UserPreferencesState,
        reminders: ReminderSettingsState
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // 1. Custom daily reminders (Morning Adhkar, Evening Adhkar, Custom Prayer, Daily Wird)
        reminders.customConfigs().forEach { config ->
            if (config.enabled) {
                val triggerAt = computeNextTriggerMillis(config.hour24, config.minute)
                val (title, body) = customReminderCopy(config.kind)
                scheduleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = config.kind.requestCode,
                    triggerAtMillis = triggerAt,
                    type = TYPE_CUSTOM,
                    reminderId = config.kind.id,
                    title = title,
                    body = body,
                    targetRoute = config.kind.targetRoute
                )
            } else {
                cancelAlarm(context, alarmManager, config.kind.requestCode)
            }
        }

        // 2. Automatic 5 daily prayer reminders based on active city/GPS + offset
        val activeCity = resolveActiveCity(prefs)
        val nowMillis = System.currentTimeMillis()
        val todaySchedule = PrayerTimeCalculator.computeSchedule(
            city = activeCity,
            method = prefs.calculationMethod,
            isFromGps = prefs.useGpsCoordinates && prefs.gpsLatitude != null,
            nowMillis = nowMillis
        )
        val tz = TimeZone.getTimeZone(activeCity.timeZoneId)

        autoPrayerKeys.forEach { key ->
            val reqCode = prayerRequestCode(key)
            if (reminders.enabledAutoPrayers.contains(key)) {
                val entry = todaySchedule.entries.firstOrNull { it.key == key }
                if (entry != null) {
                    val cal = Calendar.getInstance(tz).apply {
                        timeInMillis = nowMillis
                        set(Calendar.HOUR_OF_DAY, entry.hour24)
                        set(Calendar.MINUTE, entry.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.MINUTE, -reminders.prayerOffset.minutesBefore)
                    }
                    if (cal.timeInMillis <= nowMillis + 5_000L) {
                        val tomorrowSchedule = PrayerTimeCalculator.computeSchedule(
                            city = activeCity,
                            method = prefs.calculationMethod,
                            isFromGps = prefs.useGpsCoordinates && prefs.gpsLatitude != null,
                            nowMillis = nowMillis + 86_400_000L
                        )
                        val tomorrowEntry = tomorrowSchedule.entries.firstOrNull { it.key == key } ?: entry
                        cal.timeInMillis = nowMillis
                        cal.add(Calendar.DAY_OF_YEAR, 1)
                        cal.set(Calendar.HOUR_OF_DAY, tomorrowEntry.hour24)
                        cal.set(Calendar.MINUTE, tomorrowEntry.minute)
                        cal.set(Calendar.SECOND, 0)
                        cal.set(Calendar.MILLISECOND, 0)
                        cal.add(Calendar.MINUTE, -reminders.prayerOffset.minutesBefore)
                    }

                    val offsetNote = if (reminders.prayerOffset.minutesBefore == 0) {
                        "حان الآن موعد صلاة ${key.nameArabic} في ${activeCity.nameArabic}."
                    } else {
                        "اقترب موعد صلاة ${key.nameArabic} بعد ${reminders.prayerOffset.minutesBefore} دقائق (${entry.formattedTime})."
                    }

                    scheduleAlarm(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = reqCode,
                        triggerAtMillis = cal.timeInMillis,
                        type = TYPE_PRAYER,
                        reminderId = key.name,
                        title = "تذكير صلاة ${key.nameArabic}",
                        body = offsetNote,
                        targetRoute = "prayer"
                    )
                }
            } else {
                cancelAlarm(context, alarmManager, reqCode)
            }
        }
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

    private fun customReminderCopy(kind: ReminderKind): Pair<String, String> = when (kind) {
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
        targetRoute: String
    ) {
        val intent = Intent(context, NoorReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, type)
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            putExtra(EXTRA_REQUEST_CODE, requestCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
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
