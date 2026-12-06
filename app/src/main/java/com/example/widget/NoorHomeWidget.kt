package com.example.widget

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.PreferencesManager
import com.example.domain.engine.HijriLunarEngine
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.model.CityLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

private data class NoorWidgetUiState(
    val cityNameArabic: String,
    val hijriDateArabic: String,
    val lunarPhaseArabic: String,
    val nextPrayerNameArabic: String,
    val nextPrayerTimeArabic: String,
    val countdownText: String,
    val rotatingDhikrArabic: String
)

class NoorHomeWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = try {
            PreferencesManager(context).preferencesFlow.first()
        } catch (_: Throwable) {
            null
        }

        val fallbackCity = CuratedIslamicRepository.cities.firstOrNull {
            it.id == (prefs?.selectedCityId ?: "makkah")
        } ?: CuratedIslamicRepository.cities.first()

        val activeCity = if (
            prefs != null &&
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

        val method = prefs?.calculationMethod
            ?: com.example.domain.model.PrayerCalculationMethod.UMM_AL_QURA
        val schedule = PrayerTimeCalculator.computeSchedule(
            city = activeCity,
            method = method,
            isFromGps = prefs?.useGpsCoordinates == true && prefs.gpsLatitude != null
        )
        val lunarSnapshot = HijriLunarEngine.computeSnapshot()

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val dhikrList = CuratedIslamicRepository.dhikrPresets
        val activeDhikr = dhikrList.firstOrNull { it.id == prefs?.selectedDhikrId }
            ?: dhikrList[hour % dhikrList.size]
        val rotatingDhikr = dhikrList[(hour + 1) % dhikrList.size]

        val widgetState = NoorWidgetUiState(
            cityNameArabic = schedule.city.nameArabic,
            hijriDateArabic = schedule.hijriDateArabic,
            lunarPhaseArabic = "${lunarSnapshot.phaseKind.labelArabic} • ${lunarSnapshot.illuminationPercent}٪",
            nextPrayerNameArabic = schedule.nextPrayer?.key?.nameArabic ?: "الفجر",
            nextPrayerTimeArabic = schedule.nextPrayer?.formattedTime ?: "--:--",
            countdownText = schedule.countdownText,
            rotatingDhikrArabic = rotatingDhikr.textArabic.ifBlank { activeDhikr.textArabic }
        )

        provideContent {
            GlanceTheme {
                NoorWidgetContent(state = widgetState)
            }
        }
    }
}

@Composable
private fun NoorWidgetContent(state: NoorWidgetUiState) {
    val bgNight = ColorProvider(Color(0xFF0B1422))
    val cardNight = ColorProvider(Color(0xFF142238))
    val gold = ColorProvider(Color(0xFFE3BE6E))
    val emerald = ColorProvider(Color(0xFF56D4A0))
    val textPrimary = ColorProvider(Color(0xFFF5F1E6))
    val textMuted = ColorProvider(Color(0xFFAEC0D6))

    var rootModifier = GlanceModifier
        .fillMaxSize()
        .background(bgNight)
        .padding(14.dp)
        .clickable(actionStartActivity<MainActivity>())

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        rootModifier = rootModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        rootModifier = rootModifier.cornerRadius(20.dp)
    }

    Column(
        modifier = rootModifier,
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "نُور الأَبَد",
                style = TextStyle(
                    color = gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "${state.cityNameArabic} • ${state.hijriDateArabic}",
                style = TextStyle(
                    color = textMuted,
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(cardNight)
                .cornerRadius(14.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "الصلاة القادمة: ${state.nextPrayerNameArabic}",
                    style = TextStyle(
                        color = textMuted,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = state.nextPrayerTimeArabic,
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Column(horizontalAlignment = Alignment.Horizontal.End) {
                Text(
                    text = "المتبقي",
                    style = TextStyle(
                        color = emerald,
                        fontSize = 10.sp
                    )
                )
                Text(
                    text = state.countdownText,
                    style = TextStyle(
                        color = gold,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "«${state.rotatingDhikrArabic}»",
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = textPrimary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Start
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = state.lunarPhaseArabic,
                style = TextStyle(
                    color = emerald,
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
        }
    }
}

class NoorHomeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoorHomeWidget()
}

object NoorHomeWidgetUpdater {
    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                NoorHomeWidget().updateAll(appContext)
            } catch (_: Throwable) {
            }
        }
    }
}
