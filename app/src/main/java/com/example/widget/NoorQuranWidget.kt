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
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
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
import com.example.data.local.QuranTextRepository

private data class NoorQuranWidgetState(
    val surahNameArabic: String,
    val revelationTypeArabic: String,
    val ayahNumber: Int,
    val ayahCount: Int,
    val ayahExcerpt: String,
    val khatmah: KhatmahWidgetStats,
    val bookmarkedCount: Int,
    val palette: NoorWidgetPalette
)

class NoorQuranWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_COMPACT, SIZE_WIDE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = loadSafePreferences(context)
        val palette = createWidgetPalette(prefs.lightingMode)
        val repo = QuranTextRepository(context)
        val summary = runCatching {
            repo.loadSurahSummaries()[prefs.lastReadSurahId]
        }.getOrNull()

        val surahName = summary?.nameArabic ?: "سورة الفاتحة"
        val ayahCount = summary?.ayahCount ?: 7
        val safeAyahNumber = prefs.lastReadAyahNumber.coerceIn(1, ayahCount)
        val excerpt = runCatching {
            repo.loadAyahExcerpt(prefs.lastReadSurahId, safeAyahNumber)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"

        val state = NoorQuranWidgetState(
            surahNameArabic = surahName,
            revelationTypeArabic = summary?.revelationTypeArabic ?: "مكية",
            ayahNumber = safeAyahNumber,
            ayahCount = ayahCount,
            ayahExcerpt = excerpt,
            khatmah = NoorWidgetHelpers.calculateKhatmahStats(prefs.completedKhatmahJuz),
            bookmarkedCount = prefs.bookmarkedAyahKeys.size,
            palette = palette
        )

        provideContent {
            GlanceTheme {
                NoorQuranWidgetContent(context = context, state = state)
            }
        }
    }

    companion object {
        private val SIZE_COMPACT = DpSize(120.dp, 110.dp)
        private val SIZE_WIDE = DpSize(230.dp, 110.dp)
    }
}

@Composable
private fun NoorQuranWidgetContent(
    context: Context,
    state: NoorQuranWidgetState
) {
    val size = LocalSize.current
    val palette = state.palette
    val isCompact = size.width < 200.dp

    if (isCompact) {
        Column(
            modifier = widgetRootModifier(
                context = context,
                palette = palette,
                route = "quran_resume",
                paddingDp = 12
            ).fillMaxSize(),
            verticalAlignment = Alignment.Vertical.Top
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "المصحف",
                    style = TextStyle(
                        color = palette.goldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "${state.khatmah.completedJuz}/٣٠",
                    modifier = GlanceModifier
                        .background(ImageProvider(palette.goldPillDrawableRes))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    style = TextStyle(
                        color = palette.goldSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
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
                    text = state.surahNameArabic,
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = "الآية ${state.ayahNumber} من ${state.ayahCount}",
                    style = TextStyle(
                        color = palette.emeraldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Text(
                    text = "﴿${state.ayahExcerpt}﴾",
                    style = TextStyle(
                        color = palette.textMuted,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            WidgetProgressBar(
                fraction = state.khatmah.fraction,
                palette = palette,
                heightDp = 4
            )
        }
        return
    }

    Column(
        modifier = widgetRootModifier(
            context = context,
            palette = palette,
            route = "quran_resume",
            paddingDp = 14
        ).fillMaxSize(),
        verticalAlignment = Alignment.Vertical.Top
    ) {
        WidgetBrandHeader(
            title = "المصحف والختمة",
            badgeText = "الختمة ${state.khatmah.completedJuz} / ٣٠ جزء (${state.khatmah.percent}٪)",
            palette = palette,
            useEmeraldBadge = false
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(palette.cardDrawableRes))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "${state.surahNameArabic} • الآية ${state.ayahNumber}",
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = "متابعة ←",
                    modifier = GlanceModifier
                        .background(ImageProvider(palette.emeraldPillDrawableRes))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    style = TextStyle(
                        color = palette.emeraldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = "﴿${state.ayahExcerpt}﴾",
                style = TextStyle(
                    color = palette.goldSoft,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Start
                ),
                maxLines = 2
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Column(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetProgressBar(
                fraction = state.khatmah.fraction,
                palette = palette,
                heightDp = 5
            )
            Spacer(modifier = GlanceModifier.height(5.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "${state.revelationTypeArabic} • ${state.ayahCount} آية",
                    style = TextStyle(
                        color = palette.textMuted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "${state.bookmarkedCount} آية محفوظة",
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

class NoorQuranWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoorQuranWidget()
}
