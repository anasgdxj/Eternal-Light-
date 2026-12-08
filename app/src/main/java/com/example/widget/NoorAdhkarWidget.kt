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
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.example.data.local.CuratedIslamicRepository
import java.util.Calendar

private data class NoorAdhkarWidgetState(
    val period: SmartAdhkarPeriod,
    val dhikrTextArabic: String,
    val targetRepeat: Int,
    val sourceArabic: String,
    val positionLabel: String,
    val palette: NoorWidgetPalette
)

class NoorAdhkarWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_COMPACT, SIZE_WIDE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = loadSafePreferences(context)
        val palette = createWidgetPalette(prefs.lightingMode)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val period = NoorWidgetHelpers.resolveSmartAdhkarPeriod(hour)

        val entries = CuratedIslamicRepository.dhikrPresetsForCategory(period.category)
            .ifEmpty { CuratedIslamicRepository.dhikrPresets }
        val offset = NoorWidgetPreferencesStore.getAdhkarOffset(context)
        val index = offset % entries.size
        val activeEntry = entries[index]

        val state = NoorAdhkarWidgetState(
            period = period,
            dhikrTextArabic = activeEntry.textArabic,
            targetRepeat = activeEntry.defaultTarget,
            sourceArabic = activeEntry.sourceArabic,
            positionLabel = "${index + 1}/${entries.size}",
            palette = palette
        )

        provideContent {
            GlanceTheme {
                NoorAdhkarWidgetContent(context = context, state = state)
            }
        }
    }

    companion object {
        private val SIZE_COMPACT = DpSize(120.dp, 110.dp)
        private val SIZE_WIDE = DpSize(230.dp, 110.dp)
    }
}

@Composable
private fun NoorAdhkarWidgetContent(
    context: Context,
    state: NoorAdhkarWidgetState
) {
    val size = LocalSize.current
    val palette = state.palette
    val isCompact = size.width < 200.dp

    Column(
        modifier = widgetRootModifier(
            context = context,
            palette = palette,
            route = state.period.targetRoute,
            paddingDp = if (isCompact) 11 else 14
        ).fillMaxSize(),
        verticalAlignment = Alignment.Vertical.Top
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = state.period.badgeArabic,
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = palette.goldPrimary,
                    fontSize = if (isCompact) 11.sp else 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )

            Text(
                text = "التالي ↻",
                modifier = GlanceModifier
                    .background(ImageProvider(palette.emeraldPillDrawableRes))
                    .clickable(actionRunCallback<CycleAdhkarAction>())
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                style = TextStyle(
                    color = palette.emeraldAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ImageProvider(palette.cardDrawableRes))
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = state.dhikrTextArabic,
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Start
                    ),
                    maxLines = if (isCompact) 3 else 3
                )
            }
        }

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            val repeatLabel = when (state.targetRepeat) {
                1 -> "مرة واحدة"
                3 -> "٣ مرات"
                else -> "${state.targetRepeat} مرة"
            }
            Text(
                text = "$repeatLabel • ${state.positionLabel}",
                modifier = GlanceModifier
                    .background(ImageProvider(palette.goldPillDrawableRes))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                style = TextStyle(
                    color = palette.goldSoft,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            if (!isCompact) {
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = state.sourceArabic,
                    style = TextStyle(
                        color = palette.textMuted,
                        fontSize = 10.sp,
                        textAlign = TextAlign.End
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

class CycleAdhkarAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        NoorWidgetPreferencesStore.incrementAdhkarOffset(context)
        NoorAdhkarWidget().updateAll(context)
    }
}

class NoorAdhkarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoorAdhkarWidget()
}
