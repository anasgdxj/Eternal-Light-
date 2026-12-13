package com.example.ui.components

import androidx.compose.runtime.Immutable
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.Surah
import com.example.ui.screens.SanctuaryIntentRoute
import java.util.Calendar

enum class TimelineNodeState {
    PASSED,
    CURRENT,
    UPCOMING
}

enum class TimelineNodeKind {
    PRAYER_WINDOW,
    QURAN_FLOW,
    ADHKAR_STATION,
    TASBIH_SPACE,
    WIRD_KHATMAH,
    SANCTUARY_TOOL
}

@Immutable
data class LivingTimelineStation(
    val id: String,
    val timeLabel: String,
    val title: String,
    val subtitle: String,
    val state: TimelineNodeState,
    val kind: TimelineNodeKind,
    val targetRoute: SanctuaryIntentRoute,
    val isResumeQuran: Boolean = false,
    val progressFraction: Float? = null,
    val badgeText: String? = null,
    val testTag: String
)

/**
 * Living Timeline Engine:
 * Builds the continuous chronological flow of the Muslim's day from Fajr through Qiyam,
 * weaving prayer stations, Adhkar, Quran continuation, Tasbih, and Khatmah into a single vertical narrative.
 */
object LivingTimelineEngine {

    fun buildDailyJourney(
        schedule: PrayerSchedule,
        lastSurah: Surah?,
        lastReadAyahNumber: Int,
        dhikrCurrentCount: Int,
        dhikrTargetCount: Int,
        completedWirdCount: Int,
        totalWirdCount: Int,
        khatmahCompletedCount: Int,
        activeWirdDays: Int,
        nowHour24: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        nowMinute: Int = Calendar.getInstance().get(Calendar.MINUTE)
    ): List<LivingTimelineStation> {
        val nowMinutes = nowHour24 * 60 + nowMinute
        val entries = schedule.entries.associateBy { it.key }
        val nextKey = schedule.nextPrayer?.key

        fun prayerState(key: PrayerKey): TimelineNodeState {
            val entry = entries[key] ?: return TimelineNodeState.UPCOMING
            if (nextKey == key) return TimelineNodeState.CURRENT
            val entryMinutes = entry.hour24 * 60 + entry.minute
            return if (entryMinutes <= nowMinutes) TimelineNodeState.PASSED else TimelineNodeState.UPCOMING
        }

        val surahTotal = (lastSurah?.ayahCount ?: 7).coerceAtLeast(1)
        val quranProgress = (lastReadAyahNumber.toFloat() / surahTotal.toFloat()).coerceIn(0.02f, 1f)
        val dhikrProgress = (dhikrCurrentCount.toFloat() / dhikrTargetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

        val stations = mutableListOf<LivingTimelineStation>()

        // 1. Fajr & Morning Adhkar
        val fajrEntry = entries[PrayerKey.FAJR]
        val sunriseEntry = entries[PrayerKey.SUNRISE]
        stations += LivingTimelineStation(
            id = "fajr_station",
            timeLabel = fajrEntry?.formattedTime ?: "04:30",
            title = "الفجر وبداية النور",
            subtitle = sunriseEntry?.let { "الشروق ${it.formattedTime} • أذكار الصباح والاستفتاح" } ?: "أذكار الصباح والاستفتاح",
            state = prayerState(PrayerKey.FAJR),
            kind = TimelineNodeKind.PRAYER_WINDOW,
            targetRoute = SanctuaryIntentRoute.PRAYER,
            badgeText = if (nextKey == PrayerKey.FAJR) "المحطة القادمة" else null,
            testTag = "timeline_station_fajr"
        )

        // 2. Morning Adhkar & Quran Reading Flow
        stations += LivingTimelineStation(
            id = "quran_station",
            timeLabel = "الورد القرآني",
            title = lastSurah?.nameArabic ?: "المصحف المرتل",
            subtitle = lastSurah?.let {
                "متابعة من آية ${QuranSearchHelper.toArabicIndicDigits(lastReadAyahNumber)} • الجزء ${QuranSearchHelper.lookupJuzForAyah(it.id, lastReadAyahNumber)}"
            } ?: "ابدأ التلاوة والتدبر اليومي",
            state = if (nowHour24 in 5..11) TimelineNodeState.CURRENT else TimelineNodeState.UPCOMING,
            kind = TimelineNodeKind.QURAN_FLOW,
            targetRoute = SanctuaryIntentRoute.QURAN,
            isResumeQuran = true,
            progressFraction = quranProgress,
            badgeText = "${(quranProgress * 100).toInt()}٪",
            testTag = "portal_resume_quran_card"
        )

        // 3. Dhuhr Station
        val dhuhrEntry = entries[PrayerKey.DHUHR]
        stations += LivingTimelineStation(
            id = "dhuhr_station",
            timeLabel = dhuhrEntry?.formattedTime ?: "12:15",
            title = "صلاة الظهر",
            subtitle = "وقفة سكينة في منتصف النهار",
            state = prayerState(PrayerKey.DHUHR),
            kind = TimelineNodeKind.PRAYER_WINDOW,
            targetRoute = SanctuaryIntentRoute.PRAYER,
            badgeText = if (nextKey == PrayerKey.DHUHR) "الآن التالي" else null,
            testTag = "timeline_station_dhuhr"
        )

        // 4. Open Tactile Tasbih Space
        stations += LivingTimelineStation(
            id = "tasbih_station",
            timeLabel = "الذكر الحي",
            title = "مساحة التسبيح التفاعلية",
            subtitle = "$dhikrCurrentCount من $dhikrTargetCount • اسحب يساراً أو المس للدخول الفوري",
            state = TimelineNodeState.CURRENT,
            kind = TimelineNodeKind.TASBIH_SPACE,
            targetRoute = SanctuaryIntentRoute.DHIKR,
            progressFraction = dhikrProgress,
            badgeText = "$dhikrCurrentCount / $dhikrTargetCount",
            testTag = "intent_card_dhikr"
        )

        // 5. Asr & Evening Adhkar
        val asrEntry = entries[PrayerKey.ASR]
        stations += LivingTimelineStation(
            id = "asr_station",
            timeLabel = asrEntry?.formattedTime ?: "15:30",
            title = "صلاة العصر وأذكار المساء",
            subtitle = "تحصين المساء والسكينة قبل الغروب",
            state = prayerState(PrayerKey.ASR),
            kind = TimelineNodeKind.ADHKAR_STATION,
            targetRoute = SanctuaryIntentRoute.ADHKAR,
            badgeText = if (nextKey == PrayerKey.ASR) "الآن التالي" else null,
            testTag = "intent_card_adhkar"
        )

        // 6. Maghrib Station
        val maghribEntry = entries[PrayerKey.MAGHRIB]
        stations += LivingTimelineStation(
            id = "maghrib_station",
            timeLabel = maghribEntry?.formattedTime ?: "18:05",
            title = "صلاة المغرب",
            subtitle = "غروب الشمس وتقويم الهلال والأيام البيض",
            state = prayerState(PrayerKey.MAGHRIB),
            kind = TimelineNodeKind.PRAYER_WINDOW,
            targetRoute = SanctuaryIntentRoute.LUNAR,
            badgeText = if (nextKey == PrayerKey.MAGHRIB) "الآن التالي" else null,
            testTag = "intent_card_lunar"
        )

        // 7. Isha, Wird & Khatmah Orbit
        val ishaEntry = entries[PrayerKey.ISHA]
        stations += LivingTimelineStation(
            id = "isha_wird_station",
            timeLabel = ishaEntry?.formattedTime ?: "19:30",
            title = "العشاء والورد اليومي",
            subtitle = "الورد: $completedWirdCount/$totalWirdCount • الختمة: $khatmahCompletedCount/٣٠ جزء • $activeWirdDays يوم مداومة",
            state = prayerState(PrayerKey.ISHA),
            kind = TimelineNodeKind.WIRD_KHATMAH,
            targetRoute = SanctuaryIntentRoute.JOURNAL,
            badgeText = "$completedWirdCount / $totalWirdCount",
            testTag = "intent_card_journal"
        )

        // 8. Night Sanctuary: Mihrab, Asma & Knowledge
        stations += LivingTimelineStation(
            id = "night_khushu_station",
            timeLabel = "خلوة الليل",
            title = "محراب الخشوع والتدبر",
            subtitle = "جلسات تنفس وخشوع في سكون الليل",
            state = if (nowHour24 >= 21 || nowHour24 < 4) TimelineNodeState.CURRENT else TimelineNodeState.UPCOMING,
            kind = TimelineNodeKind.SANCTUARY_TOOL,
            targetRoute = SanctuaryIntentRoute.MIHRAB,
            testTag = "intent_card_mihrab"
        )

        stations += LivingTimelineStation(
            id = "knowledge_station",
            timeLabel = "زاد الروح",
            title = "منارة العلم والأسماء الحسنى",
            subtitle = "الأحاديث الموثقة • ٩٩ اسماً من أسماء الله الحسنى",
            state = TimelineNodeState.UPCOMING,
            kind = TimelineNodeKind.SANCTUARY_TOOL,
            targetRoute = SanctuaryIntentRoute.KNOWLEDGE,
            testTag = "intent_card_knowledge"
        )

        return stations
    }
}
