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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.PreferencesManager
import kotlinx.coroutines.flow.first

private data class NoorTasbihWidgetState(
    val dhikrTextArabic: String,
    val currentCount: Int,
    val targetCount: Int,
    val lifetimeCount: Int,
    val progressFraction: Float,
    val palette: NoorWidgetPalette
)

class NoorTasbihWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_COMPACT, SIZE_WIDE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = loadSafePreferences(context)
        val palette = createWidgetPalette(prefs.lightingMode)
        val presets = NoorWidgetHelpers.resolveTasbihPresets()
        val activePreset = CuratedIslamicRepository.dhikrPresets.firstOrNull {
            it.id == prefs.selectedDhikrId
        } ?: presets.first()

        val target = prefs.dhikrTargetCount.coerceAtLeast(1)
        val current = prefs.dhikrCurrentCount.coerceAtLeast(0)
        val fraction = (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)

        val state = NoorTasbihWidgetState(
            dhikrTextArabic = activePreset.textArabic,
            currentCount = current,
            targetCount = target,
            lifetimeCount = prefs.dhikrLifetimeCount,
            progressFraction = fraction,
            palette = palette
        )

        provideContent {
            GlanceTheme {
                NoorTasbihWidgetContent(context = context, state = state)
            }
        }
    }

    companion object {
        private val SIZE_COMPACT = DpSize(120.dp, 110.dp)
        private val SIZE_WIDE = DpSize(230.dp, 110.dp)
    }
}

@Composable
private fun NoorTasbihWidgetContent(
    context: Context,
    state: NoorTasbihWidgetState
) {
    val size = LocalSize.current
    val palette = state.palette
    val isCompact = size.width < 200.dp

    Column(
        modifier = widgetRootModifier(
            context = context,
            palette = palette,
            route = "dhikr",
            paddingDp = if (isCompact) 11 else 14
        ).fillMaxSize(),
        verticalAlignment = Alignment.Vertical.Top
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = if (isCompact) "المسبحة" else "المسبحة الفورية",
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartNoorRoute(context, "dhikr")),
                style = TextStyle(
                    color = palette.goldPrimary,
                    fontSize = if (isCompact) 12.sp else 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )

            if (!isCompact) {
                Text(
                    text = "تصفير",
                    modifier = GlanceModifier
                        .background(ImageProvider(palette.goldPillDrawableRes))
                        .clickable(actionRunCallback<ResetTasbihAction>())
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    style = TextStyle(
                        color = palette.goldSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
            }

            Text(
                text = "تبديل ↻",
                modifier = GlanceModifier
                    .background(ImageProvider(palette.emeraldPillDrawableRes))
                    .clickable(actionRunCallback<NextTasbihPresetAction>())
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                style = TextStyle(
                    color = palette.emeraldAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ImageProvider(palette.tasbihButtonDrawableRes))
                    .clickable(actionRunCallback<IncrementTasbihAction>())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                Text(
                    text = state.dhikrTextArabic,
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontSize = if (isCompact) 12.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = if (isCompact) 1 else 2
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                ) {
                    Text(
                        text = "${state.currentCount}",
                        style = TextStyle(
                            color = palette.goldPrimary,
                            fontSize = if (isCompact) 20.sp else 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = " / ${state.targetCount}",
                        style = TextStyle(
                            color = palette.textMuted,
                            fontSize = if (isCompact) 12.sp else 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }

        Column(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetProgressBar(
                fraction = state.progressFraction,
                palette = palette,
                heightDp = if (isCompact) 4 else 5
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = if (isCompact) "اضغط للتسبيح" else "اضغط الدائرة للتسبيح الفوري",
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(
                        color = palette.textMuted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = "الإجمالي: ${state.lifetimeCount}",
                    style = TextStyle(
                        color = palette.emeraldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

class IncrementTasbihAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val prefsManager = PreferencesManager(context)
        val currentState = prefsManager.preferencesFlow.first()
        val target = currentState.dhikrTargetCount.coerceAtLeast(1)
        val next = currentState.dhikrCurrentCount + 1
        prefsManager.updateDhikrState(
            currentCount = if (next > target) 1 else next,
            incrementLifetimeBy = 1
        )
        NoorTasbihWidget().updateAll(context)
    }
}

class ResetTasbihAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val prefsManager = PreferencesManager(context)
        prefsManager.updateDhikrState(currentCount = 0)
        NoorTasbihWidget().updateAll(context)
    }
}

class NextTasbihPresetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val prefsManager = PreferencesManager(context)
        val currentState = prefsManager.preferencesFlow.first()
        val presets = NoorWidgetHelpers.resolveTasbihPresets()
        val currentIdx = presets.indexOfFirst { it.id == currentState.selectedDhikrId }
        val nextPreset = presets[(currentIdx + 1) % presets.size]
        prefsManager.updateDhikrState(
            dhikrId = nextPreset.id,
            currentCount = 0,
            targetCount = nextPreset.defaultTarget
        )
        NoorTasbihWidget().updateAll(context)
        NoorHomeWidget().updateAll(context)
    }
}

class NoorTasbihWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoorTasbihWidget()
}
