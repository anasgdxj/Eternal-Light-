package com.example.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPreferencesState
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.model.CityLocation
import com.example.domain.model.DhikrCategory
import com.example.domain.model.DhikrPreset
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerSchedule
import com.example.domain.notifications.NoorNotificationHelper
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.resolveIsSacredNight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

internal data class NoorWidgetPalette(
    val isDark: Boolean,
    val bgDrawableRes: Int,
    val cardDrawableRes: Int,
    val goldPillDrawableRes: Int,
    val emeraldPillDrawableRes: Int,
    val tasbihButtonDrawableRes: Int,
    val goldPrimary: ColorProvider,
    val goldSoft: ColorProvider,
    val emeraldAccent: ColorProvider,
    val textPrimary: ColorProvider,
    val textMuted: ColorProvider,
    val trackColor: ColorProvider,
    val activeSlotColor: ColorProvider,
    val subtleSlotColor: ColorProvider
)

internal fun createWidgetPalette(lightingMode: NoorLightingMode): NoorWidgetPalette {
    val isDark = resolveIsSacredNight(lightingMode)
    return if (isDark) {
        NoorWidgetPalette(
            isDark = true,
            bgDrawableRes = R.drawable.widget_bg_night,
            cardDrawableRes = R.drawable.widget_card_night,
            goldPillDrawableRes = R.drawable.widget_pill_gold_night,
            emeraldPillDrawableRes = R.drawable.widget_pill_emerald_night,
            tasbihButtonDrawableRes = R.drawable.widget_button_tasbih_night,
            goldPrimary = ColorProvider(Color(0xFFE7C472)),
            goldSoft = ColorProvider(Color(0xFFF9E8B7)),
            emeraldAccent = ColorProvider(Color(0xFF4AD2A3)),
            textPrimary = ColorProvider(Color(0xFFF6F2E9)),
            textMuted = ColorProvider(Color(0xFFA8B8D0)),
            trackColor = ColorProvider(Color(0xFF1E324B)),
            activeSlotColor = ColorProvider(Color(0xFF203A4F)),
            subtleSlotColor = ColorProvider(Color(0xFF101E33))
        )
    } else {
        NoorWidgetPalette(
            isDark = false,
            bgDrawableRes = R.drawable.widget_bg_light,
            cardDrawableRes = R.drawable.widget_card_light,
            goldPillDrawableRes = R.drawable.widget_pill_gold_light,
            emeraldPillDrawableRes = R.drawable.widget_pill_emerald_light,
            tasbihButtonDrawableRes = R.drawable.widget_button_tasbih_light,
            goldPrimary = ColorProvider(Color(0xFF9B711E)),
            goldSoft = ColorProvider(Color(0xFF7B560E)),
            emeraldAccent = ColorProvider(Color(0xFF157A5B)),
            textPrimary = ColorProvider(Color(0xFF1B202C)),
            textMuted = ColorProvider(Color(0xFF5D6577)),
            trackColor = ColorProvider(Color(0xFFE2D6BF)),
            activeSlotColor = ColorProvider(Color(0xFFF3E4C2)),
            subtleSlotColor = ColorProvider(Color(0xFFF7F0E3))
        )
    }
}

enum class SmartAdhkarPeriod(
    val category: DhikrCategory,
    val badgeArabic: String,
    val targetRoute: String
) {
    MORNING(DhikrCategory.MORNING, "أذكار الصباح", "adhkar_morning"),
    PRAYER(DhikrCategory.PRAYER, "أذكار الصلاة", "adhkar_prayer"),
    EVENING(DhikrCategory.EVENING, "أذكار المساء", "adhkar_evening"),
    SLEEP(DhikrCategory.SLEEP, "أذكار النوم", "adhkar_sleep")
}

data class KhatmahWidgetStats(
    val completedJuz: Int,
    val totalJuz: Int,
    val percent: Int,
    val fraction: Float
)

object NoorWidgetHelpers {

    fun parseCountdownMillis(countdownText: String): Long {
        val parts = countdownText.trim().split(":")
        if (parts.size != 3) return 0L
        val h = parts[0].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val m = parts[1].toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
        val s = parts[2].toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
        return ((h * 3600L) + (m * 60L) + s) * 1000L
    }

    fun formatQiblaCardinalArabic(bearingDegrees: Double): String {
        val normalized = ((bearingDegrees % 360.0) + 360.0) % 360.0
        val direction = when {
            normalized >= 337.5 || normalized < 22.5 -> "شمال"
            normalized < 67.5 -> "شمال شرق"
            normalized < 112.5 -> "شرق"
            normalized < 157.5 -> "جنوب شرق"
            normalized < 202.5 -> "جنوب"
            normalized < 247.5 -> "جنوب غرب"
            normalized < 292.5 -> "غرب"
            else -> "شمال غرب"
        }
        return "${normalized.roundToInt()}° $direction"
    }

    fun resolveSmartAdhkarPeriod(hour24: Int): SmartAdhkarPeriod {
        val normalizedHour = ((hour24 % 24) + 24) % 24
        return when (normalizedHour) {
            in 4..11 -> SmartAdhkarPeriod.MORNING
            in 12..14 -> SmartAdhkarPeriod.PRAYER
            in 15..20 -> SmartAdhkarPeriod.EVENING
            else -> SmartAdhkarPeriod.SLEEP
        }
    }

    fun calculateKhatmahStats(completedJuzSet: Set<Int>): KhatmahWidgetStats {
        val completed = completedJuzSet.count { it in 1..30 }
        val fraction = (completed.toFloat() / 30f).coerceIn(0f, 1f)
        val percent = ((completed * 100f) / 30f).roundToInt().coerceIn(0, 100)
        return KhatmahWidgetStats(
            completedJuz = completed,
            totalJuz = 30,
            percent = percent,
            fraction = fraction
        )
    }

    fun resolveTasbihPresets(): List<DhikrPreset> {
        val concise = CuratedIslamicRepository.dhikrPresets.filter { preset ->
            (preset.category == DhikrCategory.TASBIH || preset.category == DhikrCategory.ISTIGHFAR) &&
                preset.textArabic.length <= 72
        }
        return concise.ifEmpty { CuratedIslamicRepository.floatingOverlayDhikrPresets }
    }
}

internal suspend fun loadSafePreferences(context: Context): UserPreferencesState {
    return try {
        PreferencesManager(context).preferencesFlow.first()
    } catch (_: Throwable) {
        UserPreferencesState()
    }
}

internal fun computeWidgetPrayerSchedule(prefs: UserPreferencesState): PrayerSchedule {
    val fallbackCity = CuratedIslamicRepository.cities.firstOrNull {
        it.id == prefs.selectedCityId
    } ?: CuratedIslamicRepository.cities.first()

    val activeCity = if (
        prefs.useGpsCoordinates &&
        prefs.gpsLatitude != null &&
        prefs.gpsLongitude != null
    ) {
        CityLocation(
            id = "gps",
            nameArabic = "موقعك الحالي",
            countryArabic = "تحديد جغرافي",
            latitude = prefs.gpsLatitude,
            longitude = prefs.gpsLongitude,
            timeZoneId = TimeZone.getDefault().id
        )
    } else {
        fallbackCity
    }

    val method: PrayerCalculationMethod = prefs.calculationMethod
    return PrayerTimeCalculator.computeSchedule(
        city = activeCity,
        method = method,
        isFromGps = prefs.useGpsCoordinates && prefs.gpsLatitude != null
    )
}

internal fun actionStartNoorRoute(context: Context, route: String): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        action = "com.example.noor.WIDGET_ROUTE_$route"
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE, route)
    }
    return actionStartActivity(intent)
}

internal fun widgetRootModifier(
    context: Context,
    palette: NoorWidgetPalette,
    route: String,
    paddingDp: Int = 14
): GlanceModifier {
    var modifier = GlanceModifier
        .fillMaxWidth()
        .background(ImageProvider(palette.bgDrawableRes))
        .padding(paddingDp.dp)
        .clickable(actionStartNoorRoute(context, route))

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        modifier = modifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        modifier = modifier.cornerRadius(24.dp)
    }
    return modifier
}

@Composable
internal fun WidgetBrandHeader(
    title: String,
    badgeText: String,
    palette: NoorWidgetPalette,
    useEmeraldBadge: Boolean = false
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = title,
            style = TextStyle(
                color = palette.goldPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        Text(
            text = badgeText,
            modifier = GlanceModifier
                .background(
                    ImageProvider(
                        if (useEmeraldBadge) palette.emeraldPillDrawableRes
                        else palette.goldPillDrawableRes
                    )
                )
                .padding(horizontal = 8.dp, vertical = 3.dp),
            style = TextStyle(
                color = if (useEmeraldBadge) palette.emeraldAccent else palette.goldSoft,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
    }
}

@Composable
internal fun WidgetLiveCountdown(
    context: Context,
    countdownText: String,
    isDark: Boolean,
    compact: Boolean = false
) {
    val deltaMillis = NoorWidgetHelpers.parseCountdownMillis(countdownText)
    val baseElapsedRealtime = SystemClock.elapsedRealtime() + deltaMillis
    val layoutRes = when {
        compact && isDark -> R.layout.widget_chrono_compact_dark
        compact && !isDark -> R.layout.widget_chrono_compact_light
        !compact && isDark -> R.layout.widget_chrono_dark
        else -> R.layout.widget_chrono_light
    }
    val remoteViews = RemoteViews(context.packageName, layoutRes).apply {
        setChronometer(R.id.widget_prayer_chrono, baseElapsedRealtime, null, true)
        setChronometerCountDown(R.id.widget_prayer_chrono, true)
    }
    AndroidRemoteViews(remoteViews = remoteViews)
}

@Composable
internal fun WidgetProgressBar(
    fraction: Float,
    palette: NoorWidgetPalette,
    heightDp: Int = 6
) {
    LinearProgressIndicator(
        progress = fraction.coerceIn(0f, 1f),
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .cornerRadius(99.dp),
        color = palette.emeraldAccent,
        backgroundColor = palette.trackColor
    )
}

internal object NoorWidgetPreferencesStore {
    private const val PREF_NAME = "noor_widget_state"
    private const val KEY_ADHKAR_OFFSET = "widget_adhkar_offset"

    fun getAdhkarOffset(context: Context): Int {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_ADHKAR_OFFSET, 0)
            .coerceAtLeast(0)
    }

    fun incrementAdhkarOffset(context: Context): Int {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val next = (prefs.getInt(KEY_ADHKAR_OFFSET, 0) + 1) % 10_000
        prefs.edit().putInt(KEY_ADHKAR_OFFSET, next).apply()
        return next
    }
}

object NoorHomeWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            refreshAllNow(appContext)
        }
    }

    fun refreshQuran(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching { NoorQuranWidget().updateAll(appContext) }
        }
    }

    fun refreshTasbih(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching { NoorTasbihWidget().updateAll(appContext) }
        }
    }

    suspend fun refreshAllNow(context: Context) {
        val appContext = context.applicationContext
        coroutineScope {
            launch { runCatching { NoorHomeWidget().updateAll(appContext) } }
            launch { runCatching { NoorQuranWidget().updateAll(appContext) } }
            launch { runCatching { NoorTasbihWidget().updateAll(appContext) } }
            launch { runCatching { NoorAdhkarWidget().updateAll(appContext) } }
        }
    }
}
