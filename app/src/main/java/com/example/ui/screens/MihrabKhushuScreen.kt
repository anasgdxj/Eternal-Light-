package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.NavigateBefore
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.ShareCardPayload
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.components.ShareCardDesignerSheet
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals
import kotlinx.coroutines.delay
import java.util.Locale

private data class ContemplationVerse(
    val ayahText: String,
    val surahRef: String,
    val tafsirHint: String
)

private val curatedContemplationVerses = listOf(
    ContemplationVerse(
        "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
        "سورة الرعد • الآية ٢٨",
        "سكينة القلب الحقيقية تنبع من صلة العبد بخالقه واستحضار معيته."
    ),
    ContemplationVerse(
        "﴿وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ﴾",
        "سورة الحديد • الآية ٤",
        "معية علمٍ وإحاطةٍ ولطفٍ تُبدد وحشة الليل ومخاوف النفس."
    ),
    ContemplationVerse(
        "﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾",
        "سورة الشرح • الآيتان ٥-٦",
        "الفرج مصاحبٌ للضيق لا ينتظر انتهاءه؛ فاطمئن لوعد الله."
    ),
    ContemplationVerse(
        "﴿أَمَّن يُجِيبُ الْمُضْطَرَّ إِذَا دَعَاهُ وَيَكْشِفُ السُّوءَ﴾",
        "سورة النمل • الآية ٦٢",
        "انكسر بين يدي ربك في خلوة السكينة فباب الإجابة مفتوح."
    ),
    ContemplationVerse(
        "﴿وَتَوَكَّلْ عَلَى الْحَيِّ الَّذِي لَا يَمُوتُ﴾",
        "سورة الفرقان • الآية ٥٨",
        "تفويض الأمر للحي القيوم يريح العقل من أعباء المستقبل."
    )
)

private val duskTimerMinutesOptions = listOf(0, 5, 10, 15, 30)

@Composable
fun MihrabKhushuScreen(
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onCycleAmbientSoundscape: () -> Unit,
    onAutoMuteWhenTimerEnds: () -> Unit,
    showHeader: Boolean = true
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var sessionActive by remember { mutableStateOf(false) }
    var selectedDurationMin by remember { mutableIntStateOf(10) }
    var remainingSeconds by remember { mutableIntStateOf(10 * 60) }
    var duskDimming by remember { mutableFloatStateOf(0.08f) }
    var verseIndex by remember { mutableIntStateOf(0) }
    var breathPhase by remember { mutableIntStateOf(0) } // 0 idle, 1 inhale, 2 hold, 3 exhale
    var sharePayload by remember { mutableStateOf<ShareCardPayload?>(null) }

    val breathProgress = remember { Animatable(0.35f) }

    LaunchedEffect(sessionActive) {
        if (!sessionActive) {
            breathPhase = 0
            breathProgress.animateTo(0.35f, tween(700))
            return@LaunchedEffect
        }
        while (sessionActive) {
            breathPhase = 1
            breathProgress.animateTo(1f, tween(4000, easing = FastOutSlowInEasing))
            breathPhase = 2
            delay(2000L)
            breathPhase = 3
            breathProgress.animateTo(0.25f, tween(6000, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(sessionActive, selectedDurationMin) {
        if (!sessionActive || selectedDurationMin == 0) return@LaunchedEffect
        while (sessionActive && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
        if (sessionActive && remainingSeconds <= 0) {
            sessionActive = false
            onAutoMuteWhenTimerEnds()
        }
    }

    val breathCue = when (breathPhase) {
        1 -> if (isAr) "شهيق هادئ مع استحضار الطمأنينة…" else "Calm inhale — invite stillness…"
        2 -> if (isAr) "سكونٌ ووقارٌ في القلب…" else "Hold gently in quiet presence…"
        3 -> if (isAr) "زفيرٌ يُذهب القلق والضيق…" else "Slow exhale — release worry…"
        else -> if (isAr) "تنفّس بعمق وتأمّل الآية بهدوء" else "Breathe slowly and reflect on the verse"
    }

    val activeVerse = curatedContemplationVerses[verseIndex]

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .then(if (showHeader) Modifier.statusBarsPadding() else Modifier),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = if (showHeader) 16.dp else 4.dp,
                end = 20.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showHeader) {
                item {
                    ArabicSectionHeader(
                        title = if (isAr) "محراب الخشوع" else "Contemplation Mihrab",
                        subtitle = if (isAr) {
                            "خلوة تدبر وتنفس هادئ مع مؤقت الغسق"
                        } else {
                            "Guided breathing, quiet reflection, and dusk timer"
                        },
                        trailing = {
                            AmbientSoundControlPill(
                                soundState = ambientSoundState,
                                onToggleMute = onToggleAmbientMute,
                                onCycleSoundscape = onCycleAmbientSoundscape,
                                compact = true
                            )
                        }
                    )
                }
            }

            // Breathing Halo & Contemplation Session Centerpiece
            item {
                SanctuaryCard(
                    highlighted = sessionActive,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mihrab_breathing_card")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val timerLabel = if (selectedDurationMin == 0) {
                                if (isAr) "جلسة مفتوحة" else "Open session"
                            } else {
                                String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60)
                            }
                            LuminousPillBadge(
                                text = timerLabel,
                                icon = Icons.Rounded.Timer
                            )
                            AmbientSoundControlPill(
                                soundState = ambientSoundState,
                                onToggleMute = onToggleAmbientMute,
                                onCycleSoundscape = onCycleAmbientSoundscape,
                                compact = true
                            )
                        }

                        Box(
                            modifier = Modifier.size(216.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val gold = noorColors.goldPrimary
                            val goldSoft = noorColors.goldSoft
                            val track = noorColors.subtleDivider
                            val p = breathProgress.value
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val baseR = size.minDimension * 0.22f
                                val maxR = size.minDimension * 0.45f
                                val r = baseR + (maxR - baseR) * p
                                drawCircle(
                                    color = track,
                                    radius = maxR,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                drawCircle(
                                    color = gold.copy(alpha = 0.08f + 0.08f * p),
                                    radius = r
                                )
                                drawCircle(
                                    color = gold.copy(alpha = 0.72f),
                                    radius = r,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                drawCircle(
                                    color = goldSoft.copy(alpha = 0.55f),
                                    radius = r * 0.65f,
                                    style = Stroke(width = 1.25.dp.toPx())
                                )
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = if (sessionActive) "خشوع" else "سكون",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                                    color = noorColors.goldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = breathCue,
                            style = MaterialTheme.typography.titleMedium,
                            color = noorColors.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        Button(
                            onClick = {
                                if (!sessionActive && selectedDurationMin > 0 && remainingSeconds <= 0) {
                                    remainingSeconds = selectedDurationMin * 60
                                }
                                sessionActive = !sessionActive
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = noorColors.goldPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mihrab_toggle_session_button")
                        ) {
                            Icon(
                                imageVector = if (sessionActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (sessionActive) {
                                    if (isAr) "إيقاف الجلسة مؤقتاً" else "Pause Session"
                                } else {
                                    if (isAr) "بدء جلسة التدبر والتنفس" else "Start Reflection Session"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Single Selected Contemplation Ayah
            item {
                SanctuaryCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            LuminousPillBadge(text = activeVerse.surahRef)
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    verseIndex = (verseIndex - 1 + curatedContemplationVerses.size) % curatedContemplationVerses.size
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isAr) Icons.Rounded.NavigateNext else Icons.Rounded.NavigateBefore,
                                    contentDescription = if (isAr) "الآية السابقة" else "Previous Ayah",
                                    tint = noorColors.textPrimary
                                )
                            }
                            IconButton(
                                onClick = {
                                    verseIndex = (verseIndex + 1) % curatedContemplationVerses.size
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isAr) Icons.Rounded.NavigateBefore else Icons.Rounded.NavigateNext,
                                    contentDescription = if (isAr) "الآية التالية" else "Next Ayah",
                                    tint = noorColors.textPrimary
                                )
                            }
                            IconButton(
                                onClick = {
                                    sharePayload = ShareCardPayload(
                                        categoryLabel = "تدبر من محراب الخشوع",
                                        mainTextArabic = activeVerse.ayahText,
                                        attributionArabic = activeVerse.surahRef,
                                        reflectionHint = activeVerse.tafsirHint
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mihrab_share_verse_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = strings.shareLabel,
                                    tint = noorColors.goldPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = activeVerse.ayahText,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.goldPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = activeVerse.tafsirHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Dusk Timer & Progressive Screen Dimming Inline Controls
            item {
                SanctuaryCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isAr) "مؤقت الغسق لإطفاء الصوت تلقائياً" else "Sleep Timer for Quiet Sound",
                        style = MaterialTheme.typography.titleMedium,
                        color = noorColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(duskTimerMinutesOptions) { mins ->
                            val label = if (mins == 0) {
                                if (isAr) "مفتوح" else "Open"
                            } else {
                                if (isAr) "$mins د" else "${mins}m"
                            }
                            FilterChip(
                                selected = selectedDurationMin == mins,
                                onClick = {
                                    selectedDurationMin = mins
                                    remainingSeconds = mins * 60
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.tabularNumerals()
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
                                    selectedLabelColor = noorColors.goldPrimary
                                ),
                                modifier = Modifier.testTag("mihrab_timer_$mins")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BrightnessMedium,
                            contentDescription = if (isAr) "تخفيت الإضاءة الليلية" else "Screen dimming",
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isAr) {
                                "تعتيم الغسق: ${(duskDimming * 100).toInt()}%"
                            } else {
                                "Screen Dimming: ${(duskDimming * 100).toInt()}%"
                            },
                            style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                            color = noorColors.textPrimary
                        )
                    }
                    Slider(
                        value = duskDimming,
                        onValueChange = { duskDimming = it.coerceIn(0f, 0.72f) },
                        valueRange = 0f..0.72f,
                        colors = SliderDefaults.colors(
                            thumbColor = noorColors.goldPrimary,
                            activeTrackColor = noorColors.goldPrimary,
                            inactiveTrackColor = noorColors.subtleDivider
                        ),
                        modifier = Modifier.testTag("mihrab_dim_slider")
                    )
                }
            }
        }

        if (duskDimming > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = duskDimming))
            )
        }
    }

    sharePayload?.let { payload ->
        ShareCardDesignerSheet(
            payload = payload,
            onDismiss = { sharePayload = null }
        )
    }
}
