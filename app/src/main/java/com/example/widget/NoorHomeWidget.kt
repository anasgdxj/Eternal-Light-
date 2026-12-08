package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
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
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.engine.HijriLunarEngine
import com.example.domain.model.PrayerTimeEntry
import java.util.Calendar

private data class NoorPrayerWidgetState(
    val cityNameArabic: String,
    val hijriDateArabic: String,
    val lunarPhaseArabic: String,
    val qiblaTextArabic: String,
    val nextPrayerNameArabic: String,
    val nextPrayerTimeArabic: String,
    val countdownText: String,
    val intervalProgress: Float,
    val fivePrayers: List<PrayerTimeEntry>,
    val rotatingDhikrArabic: String,
    val dhikrRoute: String,
    val palette: NoorWidgetPalette
)

class NoorHomeWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_COMPACT, SIZE_MEDIUM, SIZE_LARGE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = loadSafePreferences(context)
        val palette = createWidgetPalette(prefs.lightingMode)
        val schedule = computeWidgetPrayerSchedule(prefs)
        val lunarSnapshot = HijriLunarEngine.computeSnapshot()

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val smartPeriod = NoorWidgetHelpers.resolveSmartAdhkarPeriod(hour)
        val periodEntries = CuratedIslamicRepository.dhikrPresetsForCategory(smartPeriod.category)
        val rotatingDhikr = if (periodEntries.isNotEmpty()) {
            periodEntries[hour % periodEntries.size]
        } else {
            CuratedIslamicRepository.dhikrPresets.first()
        }

        val state = NoorPrayerWidgetState(
            cityNameArabic = schedule.city.nameArabic,
            hijriDateArabic = schedule.hijriDateArabic,
            lunarPhaseArabic = "${lunarSnapshot.phaseKind.labelArabic} • ${lunarSnapshot.illuminationPercent}٪",
            qiblaTextArabic = "القبلة ${NoorWidgetHelpers.formatQiblaCardinalArabic(schedule.qiblaBearingDegrees)}",
            nextPrayerNameArabic = schedule.nextPrayer?.key?.nameArabic ?: "الفجر",
            nextPrayerTimeArabic = schedule.nextPrayer?.formattedTime ?: "--:--",
            countdownText = schedule.countdownText,
            intervalProgress = schedule.intervalProgress,
            fivePrayers = schedule.entries.filter { it.key.isObligatory },
            rotatingDhikrArabic = rotatingDhikr.textArabic,
            dhikrRoute = smartPeriod.targetRoute,
            palette = palette
        )

        provideContent {
            GlanceTheme {
                NoorPrayerWidgetContent(context = context, state = state)
            }
        }
    }

    companion object {
        private val SIZE_COMPACT = DpSize(120.dp, 110.dp)
        private val SIZE_MEDIUM = DpSize(230.dp, 110.dp)
        private val SIZE_LARGE = DpSize(230.dp, 200.dp)
    }
}

@Composable
private fun NoorPrayerWidgetContent(
    context: Context,
    state: NoorPrayerWidgetState
) {
    val size = LocalSize.current
    val palette = state.palette
    val isCompact = size.width < 200.dp
    val isExpandedHeight = size.height >= 185.dp

    if (isCompact) {
        CompactPrayerWidget(context = context, state = state, palette = palette)
        return
    }

    Column(
        modifier = widgetRootModifier(
            context = context,
            palette = palette,
            route = "prayer",
            paddingDp = 14
        ).fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        WidgetBrandHeader(
            title = "${state.cityNameArabic} • ${state.hijriDateArabic}",
            badgeText = state.qiblaTextArabic,
            palette = palette,
            useEmeraldBadge = true
        )

        Spacer(modifier = GlanceModifier.height(8.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(palette.cardDrawableRes))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "الصلاة القادمة • ${state.nextPrayerNameArabic}",
                    style = TextStyle(
                        color = palette.textMuted,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = state.nextPrayerTimeArabic,
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontSize = 18.sp,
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
                        color = palette.emeraldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                WidgetLiveCountdown(
                    context = context,
                    countdownText = state.countdownText,
                    isDark = palette.isDark,
                    compact = false
                )
            }
        }

        if (isExpandedHeight) {
            Spacer(modifier = GlanceModifier.height(8.dp))
            WidgetProgressBar(
                fraction = state.intervalProgress,
                palette = palette,
                heightDp = 5
            )
            Spacer(modifier = GlanceModifier.height(8.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                state.fivePrayers.forEachIndexed { index, entry ->
                    if (index > 0) {
                        Spacer(modifier = GlanceModifier.width(4.dp))
                    }
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(
                                if (entry.isNext) palette.activeSlotColor else palette.subtleSlotColor
                            )
                            .cornerRadius(12.dp)
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        Text(
                            text = entry.key.nameArabic,
                            style = TextStyle(
                                color = if (entry.isNext) palette.goldPrimary else palette.textMuted,
                                fontSize = 10.sp,
                                fontWeight = if (entry.isNext) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = entry.formattedTime.substringBefore(" "),
                            style = TextStyle(
                                color = if (entry.isNext) palette.textPrimary else palette.textMuted,
                                fontSize = 11.sp,
                                fontWeight = if (entry.isNext) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartNoorRoute(context, state.dhikrRoute)),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "«${state.rotatingDhikrArabic}»",
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Start
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = state.lunarPhaseArabic,
                style = TextStyle(
                    color = palette.emeraldAccent,
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactPrayerWidget(
    context: Context,
    state: NoorPrayerWidgetState,
    palette: NoorWidgetPalette
) {
    Column(
        modifier = widgetRootModifier(
            context = context,
            palette = palette,
            route = "prayer",
            paddingDp = 12
        ).fillMaxSize(),
        verticalAlignment = Alignment.Vertical.Top
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = state.cityNameArabic,
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = palette.textMuted,
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
            Text(
                text = state.qiblaTextArabic.substringBefore(" "),
                style = TextStyle(
                    color = palette.emeraldAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(palette.cardDrawableRes))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = state.nextPrayerNameArabic,
                style = TextStyle(
                    color = palette.emeraldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            Text(
                text = state.nextPrayerTimeArabic,
                style = TextStyle(
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            WidgetLiveCountdown(
                context = context,
                countdownText = state.countdownText,
                isDark = palette.isDark,
                compact = true
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        WidgetProgressBar(
            fraction = state.intervalProgress,
            palette = palette,
            heightDp = 4
        )
    }
}

class NoorHomeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoorHomeWidget()
}
