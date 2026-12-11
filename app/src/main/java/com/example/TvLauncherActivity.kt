package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.analytics.NoorTelemetry
import com.example.i18n.NoorLocaleManager
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPreferencesState
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.notifications.NoorNotificationHelper
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorAlAbadTheme
import com.example.ui.theme.NoorLightingMode

class TvLauncherActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(NoorLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NoorTelemetry.initialize(applicationContext)
        val preferencesManager = PreferencesManager(applicationContext)

        setContent {
            val prefs by preferencesManager.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferencesState()
            )

            LaunchedEffect(prefs.telemetryEnabled) {
                NoorTelemetry.setCollectionEnabled(prefs.telemetryEnabled)
                if (prefs.telemetryEnabled) {
                    NoorTelemetry.refreshHeartbeat()
                    NoorTelemetry.logFeatureOpened("smart_tv")
                    NoorTelemetry.logAction("tv_launcher_opened", "smart_tv")
                }
            }
            NoorAlAbadTheme(lightingMode = NoorLightingMode.SACRED_NIGHT, uiFontId = prefs.uiFontId) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (NoorLocaleManager.isRtl(this@TvLauncherActivity)) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    TvLauncherScreen(
                        prefs = prefs,
                        onOpen = { route ->
                            startActivity(Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                putExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE, route)
                            })
                        }
                    )
                }
            }
        }
    }
}

private data class TvDestination(
    val id: String,
    val title: String,
    val description: String,
    val route: String,
    val symbol: String,
    val badge: String? = null
)

@Composable
private fun TvLauncherScreen(
    prefs: UserPreferencesState,
    onOpen: (String) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val primarySections = remember(prefs.favoriteSurahIds.size) {
        val favBadge = if (prefs.favoriteSurahIds.isNotEmpty()) {
            "${QuranSearchHelper.toArabicIndicDigits(prefs.favoriteSurahIds.size)} مفضلة"
        } else {
            "محفوظات"
        }
        listOf(
            TvDestination("quran", "المصحف والسور", "القراءة المتصلة بالخط العثماني والتفسير", "quran", "۞", "١١٤ سورة"),
            TvDestination("juz", "الأجزاء الثلاثون", "تصفح الأجزاء والانتقال الفوري لأول آية", "quran_juz", "◈", "٣٠ جزءاً"),
            TvDestination("recitations", "التلاوات الصوتية", "استماع متصل بين السور بـ ٧ قراء وتتبع للآية", "quran_recitations", "♫", "بث مباشر"),
            TvDestination("morning", "أذكار الصباح", "الأوراد والأذكار المأثورة لبداية اليوم", "adhkar_morning", "☀", "حصن المسلم"),
            TvDestination("evening", "أذكار المساء", "تحصينات المساء والأدعية الثابتة", "adhkar_evening", "☾", "المساء"),
            TvDestination("prayer_sleep", "أذكار الصلاة والنوم", "أذكار دبر الصلاة وسنن النوم", "adhkar_prayer", "❖", "مأثورات"),
            TvDestination("dua", "الأدعية المأثورة", "جوامع الدعاء من الكتاب والسنة", "adhkar_dua", "✦", "دعاء"),
            TvDestination("favorites", "المفضلة والأثر", "سورك المفضلة ومواضع التلاوة المحفوظة", "quran_favorites", "★", favBadge),
            TvDestination("prayer", "المواقيت والقبلة", "مواقيت الصلوات الخمس واتجاه القبلة", "prayer", "◉", "المواقيت")
        )
    }

    val utilitySections = remember {
        listOf(
            TvDestination("sleep_direct", "أذكار النوم", "الأوراد الثابتة قبل المنام", "adhkar_sleep", "☽"),
            TvDestination("dhikr", "المسبحة والذكر", "التسبيح والاستغفار بتفاعل مريح", "dhikr", "✧"),
            TvDestination("journal_settings", "الورد والإعدادات", "خطوط القراءة والمظهر والتحديث", "settings", "⚙")
        )
    }

    val firstFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { firstFocusRequester.requestFocus() }
    }

    val resumeSurahLabel = QuranSearchHelper.toArabicIndicDigits(prefs.lastReadSurahId)
    val resumeAyahLabel = QuranSearchHelper.toArabicIndicDigits(prefs.lastReadAyahNumber)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        noorColors.skyTop,
                        noorColors.skyHorizon,
                        noorColors.skyTop
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tv_launcher_list"),
            contentPadding = PaddingValues(horizontal = 54.dp, vertical = 34.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "نُور الأَبَد",
                            style = MaterialTheme.typography.displayMedium.copy(fontFamily = AmiriFontFamily),
                            color = noorColors.goldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "واحة القرآن الكريم والأذكار والتلاوات • واجهة الشاشة الذكية",
                            style = MaterialTheme.typography.titleMedium,
                            color = noorColors.textPrimary
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = noorColors.glassSurface,
                        modifier = Modifier.border(1.dp, noorColors.glassBorder, CircleShape)
                    ) {
                        Text(
                            text = "↑ ↓ ← → للتنقل • OK للاختيار • Back للرجوع",
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldSoft,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            item {
                TvResumeHeroCard(
                    surahDigits = resumeSurahLabel,
                    ayahDigits = resumeAyahLabel,
                    favoritesCount = prefs.favoriteSurahIds.size,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(firstFocusRequester)
                        .testTag("tv_resume_card"),
                    onResumeClick = { onOpen("quran_resume") }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "الأقسام الرئيسية للقرآن والأذكار",
                        style = MaterialTheme.typography.titleLarge,
                        color = noorColors.goldPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    val rows = primarySections.chunked(3)
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            rowItems.forEach { destination ->
                                TvDestinationCard(
                                    destination = destination,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(148.dp),
                                    onClick = { onOpen(destination.route) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "أدوات ومراجع إضافية",
                        style = MaterialTheme.typography.titleMedium,
                        color = noorColors.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        utilitySections.forEach { destination ->
                            TvDestinationCard(
                                destination = destination,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(118.dp),
                                onClick = { onOpen(destination.route) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvResumeHeroCard(
    surahDigits: String,
    ayahDigits: String,
    favoritesCount: Int,
    modifier: Modifier = Modifier,
    onResumeClick: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(targetValue = if (focused) 1.015f else 1f, label = "tv_resume_scale")
    val shape = RoundedCornerShape(24.dp)

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(
                if (focused) noorColors.emeraldSoftContainer
                else noorColors.goldPrimary.copy(alpha = 0.14f)
            )
            .border(
                width = if (focused) 3.dp else 1.5.dp,
                color = if (focused) noorColors.goldPrimary else noorColors.goldPrimary.copy(alpha = 0.48f),
                shape = shape
            )
            .clickable(onClick = onResumeClick)
            .padding(horizontal = 28.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = "متابعة آخر قراءة وتلاوة متصلة",
                style = MaterialTheme.typography.titleLarge,
                color = noorColors.goldPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "السورة رقم $surahDigits • الآية $ayahDigits • السور المفضلة: ${QuranSearchHelper.toArabicIndicDigits(favoritesCount)}",
                style = MaterialTheme.typography.bodyLarge,
                color = noorColors.textPrimary
            )
        }
        Spacer(Modifier.width(16.dp))
        Surface(
            shape = CircleShape,
            color = noorColors.goldPrimary
        ) {
            Text(
                text = "فتح المصحف الآن",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun TvDestinationCard(
    destination: TvDestination,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(targetValue = if (focused) 1.03f else 1f, label = "tv_card_scale")
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(if (focused) noorColors.emeraldSoftContainer else noorColors.glassSurface)
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) noorColors.goldPrimary else noorColors.glassBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("tv_tile_${destination.id}")
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = destination.symbol,
                color = noorColors.goldSoft,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            destination.badge?.let { badgeText ->
                Surface(
                    shape = CircleShape,
                    color = noorColors.goldPrimary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = noorColors.goldPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = destination.title,
                style = MaterialTheme.typography.titleLarge,
                color = noorColors.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = destination.description,
                style = MaterialTheme.typography.bodyMedium,
                color = noorColors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
