package com.example.domain.engine

import android.icu.util.IslamicCalendar
import com.example.domain.model.CityLocation
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.PrayerTimeEntry
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

object PrayerTimeCalculator {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206

    private val hijriMonthsArabic = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val gregorianMonthsArabic = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val weekDaysArabic = mapOf(
        Calendar.SATURDAY to "السبت",
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة"
    )

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LON - longitude)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val bearing = Math.toDegrees(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    fun formatHijriDateArabic(nowMillis: Long = System.currentTimeMillis()): String {
        return try {
            val hijri = IslamicCalendar().apply { timeInMillis = nowMillis }
            val day = hijri.get(IslamicCalendar.DAY_OF_MONTH)
            val monthIdx = hijri.get(IslamicCalendar.MONTH).coerceIn(0, 11)
            val year = hijri.get(IslamicCalendar.YEAR)
            "$day ${hijriMonthsArabic[monthIdx]} $year هـ"
        } catch (_: Throwable) {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val jd = julianDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
            val l = (jd + 0.5).toLong() - 1948440 + 10632
            val n = (l - 1) / 10631
            val rem = l - 10631 * n + 354
            val j = ((10985 - rem) / 5316) * ((50 * rem) / 17719) + (rem / 5670) * ((43 * rem) / 15238)
            val adjusted = rem - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
            val month = ((24 * adjusted) / 709).toInt().coerceIn(1, 12)
            val day = (adjusted - (709 * month) / 24).toInt().coerceIn(1, 30)
            val year = (30 * n + j - 30).toInt()
            "$day ${hijriMonthsArabic[month - 1]} $year هـ"
        }
    }

    fun formatGregorianDateArabic(
        timeZoneId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
            timeInMillis = nowMillis
        }
        val dayName = weekDaysArabic[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val year = cal.get(Calendar.YEAR)
        return "$dayName، $day ${gregorianMonthsArabic[monthIdx]} $year م"
    }

    fun currentDateKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun computeSchedule(
        city: CityLocation,
        method: PrayerCalculationMethod,
        isFromGps: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): PrayerSchedule {
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tzHours = tz.getOffset(nowMillis) / 3_600_000.0

        val jd = julianDate(year, month, day) - city.longitude / (15.0 * 24.0)
        val (declination, eqTime) = sunPosition(jd)

        val dhuhrHours = fixHour(12.0 + tzHours - city.longitude / 15.0 - eqTime)
        val sunriseHours = sunAngleTime(city.latitude, declination, dhuhrHours, 0.833, ccw = true)
        val sunsetHours = sunAngleTime(city.latitude, declination, dhuhrHours, 0.833, ccw = false)
        val fajrHours = sunAngleTime(city.latitude, declination, dhuhrHours, method.fajrAngle, ccw = true)
        val asrHours = asrTime(city.latitude, declination, dhuhrHours, shadowFactor = 1.0)
        val maghribHours = sunsetHours
        val ishaHours = if (method.ishaMinutesAfterMaghrib != null) {
            maghribHours + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            sunAngleTime(city.latitude, declination, dhuhrHours, method.ishaAngle, ccw = false)
        }

        val rawHours = listOf(
            PrayerKey.FAJR to fajrHours,
            PrayerKey.SUNRISE to sunriseHours,
            PrayerKey.DHUHR to dhuhrHours,
            PrayerKey.ASR to asrHours,
            PrayerKey.MAGHRIB to maghribHours,
            PrayerKey.ISHA to ishaHours
        )

        val currentSecondsOfDay = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)

        val parsed = rawHours.map { (key, decimalHours) ->
            val totalMinutes = ((decimalHours * 60.0) + 0.5).toInt().coerceIn(0, 23 * 60 + 59)
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            PrayerTimeEntry(
                key = key,
                formattedTime = formatArabic12h(h, m),
                hour24 = h,
                minute = m,
                isNext = false
            )
        }

        val entrySeconds = parsed.map { it.hour24 * 3600 + it.minute * 60 }
        val nextIndex = entrySeconds.indexOfFirst { it > currentSecondsOfDay }

        val finalEntries: List<PrayerTimeEntry>
        val nextEntry: PrayerTimeEntry
        val remainingSeconds: Int
        val intervalProgress: Float

        if (nextIndex >= 0) {
            finalEntries = parsed.mapIndexed { idx, entry -> entry.copy(isNext = idx == nextIndex) }
            nextEntry = finalEntries[nextIndex]
            remainingSeconds = entrySeconds[nextIndex] - currentSecondsOfDay
            val prevSec = if (nextIndex > 0) entrySeconds[nextIndex - 1] else (entrySeconds.last() - 86400)
            val span = (entrySeconds[nextIndex] - prevSec).coerceAtLeast(1)
            intervalProgress = ((currentSecondsOfDay - prevSec).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        } else {
            // Next prayer is tomorrow's Fajr
            finalEntries = parsed.mapIndexed { idx, entry -> entry.copy(isNext = idx == 0) }
            nextEntry = finalEntries[0]
            remainingSeconds = (86400 - currentSecondsOfDay) + entrySeconds[0]
            val prevSec = entrySeconds.last()
            val span = ((86400 + entrySeconds[0]) - prevSec).coerceAtLeast(1)
            intervalProgress = ((currentSecondsOfDay - prevSec).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        val remH = remainingSeconds / 3600
        val remM = (remainingSeconds % 3600) / 60
        val remS = remainingSeconds % 60
        val countdownText = String.format(Locale.US, "%02d:%02d:%02d", remH, remM, remS)

        return PrayerSchedule(
            city = city,
            hijriDateArabic = formatHijriDateArabic(nowMillis),
            gregorianDateArabic = formatGregorianDateArabic(city.timeZoneId, nowMillis),
            entries = finalEntries,
            nextPrayer = nextEntry,
            countdownText = countdownText,
            intervalProgress = intervalProgress,
            qiblaBearingDegrees = calculateQiblaBearing(city.latitude, city.longitude),
            isFromGps = isFromGps
        )
    }

    private fun formatArabic12h(hour24: Int, minute: Int): String {
        val period = if (hour24 < 12) "ص" else "م"
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", h12, minute, period)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = Math.toDegrees(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
        val eqTime = q / 15.0 - fixHour(ra)
        val decl = Math.toDegrees(asin(sinDeg(e) * sinDeg(l)))
        return decl to eqTime
    }

    private fun sunAngleTime(
        latitude: Double,
        declination: Double,
        dhuhr: Double,
        angle: Double,
        ccw: Boolean
    ): Double {
        val num = -sinDeg(angle) - sinDeg(declination) * sinDeg(latitude)
        val den = cosDeg(declination) * cosDeg(latitude)
        val ratio = (num / den).coerceIn(-0.999, 0.999)
        val t = Math.toDegrees(acos(ratio)) / 15.0
        return dhuhr + if (ccw) -t else t
    }

    private fun asrTime(
        latitude: Double,
        declination: Double,
        dhuhr: Double,
        shadowFactor: Double
    ): Double {
        val angle = -Math.toDegrees(atan2(1.0, shadowFactor + tan(Math.toRadians(kotlin.math.abs(latitude - declination)))))
        return sunAngleTime(latitude, declination, dhuhr, angle, ccw = false)
    }

    private fun sinDeg(d: Double) = sin(d * PI / 180.0)
    private fun cosDeg(d: Double) = cos(d * PI / 180.0)
    private fun fixAngle(a: Double): Double {
        val res = a - 360.0 * floor(a / 360.0)
        return if (res < 0) res + 360.0 else res
    }
    private fun fixHour(h: Double): Double {
        val res = h - 24.0 * floor(h / 24.0)
        return if (res < 0) res + 24.0 else res
    }
}
