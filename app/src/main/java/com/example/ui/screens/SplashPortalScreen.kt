package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.AmbientSoundState
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.Surah
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.RemindersBadgeButton
import com.example.ui.components.SanctuaryCard
import com.example.ui.components.ThemeModeToggleChip
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import kotlinx.coroutines.delay
import java.util.Calendar

enum class SanctuaryIntentRoute(
    val route: String,
    val titleArabic: String,
    val subtitleArabic: String,
    val icon: ImageVector
) {
    QURAN("quran", "قراءة وتدبر", "القرآن الكريم والتفسير والتلاوة", Icons.AutoMirrored.Rounded.MenuBook),
    DHIKR("dhikr", "أذكار وورد", "مسبحة النور والذكر الهادئ", Icons.Rounded.RadioButtonChecked),
    ADHKAR("adhkar", "أذكار الصباح والمساء", "الأذكار المأثورة للقراءة اليومية", Icons.Rounded.AutoAwesome),
    FLOATING_ATHKAR("floating_athkar", "الجزيرة العائمة", "٣٠ نمطاً للأذكار العائمة فوق التطبيقات", Icons.Rounded.Layers),
    PRAYER("prayer", "مواقيت وقبلة", "أوقات الصلاة والعد التنازلي والقبلة", Icons.Rounded.Explore),
    KNOWLEDGE("knowledge", "علم ومعرفة", "الأحاديث الموثقة والآداب النبوية", Icons.Rounded.AutoAwesome),
    JOURNAL("journal", "دفتر الأثر", "ورد اليوم وخواطر المحاسبة", Icons.Rounded.EditNote)
}

@Composable
fun SplashAndPortalScreen(
    showSplashInitially: Boolean,
    onSplashDismissed: () -> Unit,
    lightingMode: NoorLightingMode,
    onCycleLightingMode: () -> Unit,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onCycleAmbientSoundscape: () -> Unit,
    prayerSchedule: PrayerSchedule,
    surahs: List<Surah>,
    lastReadSurahId: Int,
    lastReadAyahNumber: Int,
    completedWirdCount: Int,
    totalWirdCount: Int,
    activeRemindersCount: Int,
    onOpenReminders: () -> Unit,
    onSelectIntent: (SanctuaryIntentRoute) -> Unit,
    onContinueLastRead: (Int) -> Unit
) {
    var showingSplash by remember(showSplashInitially) { mutableStateOf(showSplashInitially) }

    LaunchedEffect(showingSplash) {
        if (showingSplash) {
            delay(2200L)
            showingSplash = false
            onSplashDismissed()
        }
    }

    AnimatedContent(
        targetState = showingSplash,
        transitionSpec = { fadeIn(tween(650)) togetherWith fadeOut(tween(550)) },
        label = "splash_to_portal"
    ) { isSplash ->
        if (isSplash) {
            BreathingLuminousSplash(
                onEnterNow = {
                    showingSplash = false
                    onSplashDismissed()
                }
            )
        } else {
            PortalGatewayContent(
                lightingMode = lightingMode,
                onCycleLightingMode = onCycleLightingMode,
                ambientSoundState = ambientSoundState,
                onToggleAmbientMute = onToggleAmbientMute,
                onCycleAmbientSoundscape = onCycleAmbientSoundscape,
                prayerSchedule = prayerSchedule,
                surahs = surahs,
                lastReadSurahId = lastReadSurahId,
                lastReadAyahNumber = lastReadAyahNumber,
                completedWirdCount = completedWirdCount,
                totalWirdCount = totalWirdCount,
                activeRemindersCount = activeRemindersCount,
                onOpenReminders = onOpenReminders,
                onSelectIntent = onSelectIntent,
                onContinueLastRead = onContinueLastRead
            )
        }
    }
}

@Composable
private fun BreathingLuminousSplash(onEnterNow: () -> Unit) {
    val noorColors = LocalNoorColors.current
    val infinite = rememberInfiniteTransition(label = "splash_breath")
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(32000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(
                id = if (noorColors.isSacredNight) R.drawable.img_portal_sanctuary_1796505657307
                else R.drawable.img_dawn_light_1796505657360
            ),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (noorColors.isSacredNight) 0.42f else 0.35f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Canvas(modifier = Modifier.size(300.dp)) {
            val c = center
            val baseR = size.minDimension * 0.36f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(noorColors.goldPrimary.copy(alpha = 0.35f), Color.Transparent),
                    center = c,
                    radius = baseR * 1.4f
                ),
                radius = baseR * 1.4f,
                center = c
            )
            drawCircle(
                color = noorColors.goldPrimary.copy(alpha = 0.25f),
                radius = baseR * 1.08f,
                center = c,
                style = Stroke(width = 1.4.dp.toPx())
            )
            val squareSize = baseR * 1.3f
            rotate(rotation, pivot = c) {
                drawRect(
                    color = noorColors.goldPrimary.copy(alpha = 0.45f),
                    topLeft = Offset(c.x - squareSize / 2f, c.y - squareSize / 2f),
                    size = Size(squareSize, squareSize),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
            rotate(rotation + 45f, pivot = c) {
                drawRect(
                    color = noorColors.goldSoft.copy(alpha = 0.38f),
                    topLeft = Offset(c.x - squareSize / 2f, c.y - squareSize / 2f),
                    size = Size(squareSize, squareSize),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .padding(32.dp)
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "نُور الأَبَد",
                style = MaterialTheme.typography.displayLarge.copy(fontFamily = AmiriFontFamily),
                color = noorColors.goldSoft,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "واحةُ السَّكِينةِ وَالذِّكْرِ وَالتَّدَبُّر",
                style = MaterialTheme.typography.titleMedium,
                color = noorColors.textPrimary.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(40.dp))
            Button(
                onClick = onEnterNow,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("enter_sanctuary_button"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = noorColors.goldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "الدخول إلى السكينة",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PortalGatewayContent(
    lightingMode: NoorLightingMode,
    onCycleLightingMode: () -> Unit,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onCycleAmbientSoundscape: () -> Unit,
    prayerSchedule: PrayerSchedule,
    surahs: List<Surah>,
    lastReadSurahId: Int,
    lastReadAyahNumber: Int,
    completedWirdCount: Int,
    totalWirdCount: Int,
    activeRemindersCount: Int,
    onOpenReminders: () -> Unit,
    onSelectIntent: (SanctuaryIntentRoute) -> Unit,
    onContinueLastRead: (Int) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val greeting = remember { timeOfDayGreetingArabic() }
    val lastSurah = remember(lastReadSurahId, surahs) {
        surahs.firstOrNull { it.id == lastReadSurahId } ?: surahs.firstOrNull()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "نُور الأَبَد",
                                style = MaterialTheme.typography.headlineLarge,
                                color = noorColors.goldPrimary
                            )
                            Text(
                                text = prayerSchedule.hijriDateArabic,
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                        }
                        ThemeModeToggleChip(
                            lightingMode = lightingMode,
                            onCycleMode = onCycleLightingMode
                        )
                    }

                    // Inline contextual controls right inside the portal view
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AmbientSoundControlPill(
                            soundState = ambientSoundState,
                            onToggleMute = onToggleAmbientMute,
                            onCycleSoundscape = onCycleAmbientSoundscape
                        )
                        RemindersBadgeButton(
                            activeCount = activeRemindersCount,
                            onClick = onOpenReminders
                        )
                    }
                }
            }

            // Atmospheric Hero Portal Banner
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, noorColors.glassBorder),
                    color = noorColors.glassSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(
                                id = if (noorColors.isSacredNight) R.drawable.img_portal_sanctuary_1796505657307
                                else R.drawable.img_dawn_light_1796505657360
                            ),
                            contentDescription = "مشهد بوابة النور",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(if (noorColors.isSacredNight) 0.34f else 0.28f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(20.dp)) {
                            LuminousPillBadge(
                                text = greeting,
                                icon = Icons.Rounded.Spa
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
                                style = MaterialTheme.typography.headlineLarge,
                                color = noorColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "اختر وجهتك الآن في رحاب السكينة والعلم والعمل الصالح.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectIntent(SanctuaryIntentRoute.PRAYER) }
                                        .testTag("portal_next_prayer_card"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                    border = BorderStroke(0.8.dp, noorColors.glassBorder)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = noorColors.goldPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "الصلاة القادمة: ${prayerSchedule.nextPrayer?.key?.nameArabic ?: ""}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = noorColors.textSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = prayerSchedule.countdownText,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = noorColors.goldPrimary
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { lastSurah?.let { onContinueLastRead(it.id) } }
                                        .testTag("portal_resume_quran_card"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                    border = BorderStroke(0.8.dp, noorColors.glassBorder)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.MenuBook,
                                                contentDescription = null,
                                                tint = noorColors.emeraldAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "موضع التلاوة",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = noorColors.textSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = lastSurah?.let { "${it.nameArabic} • آية $lastReadAyahNumber" } ?: "جارٍ تجهيز المصحف الشريف",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = noorColors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "بوّابات السكينة السريعة",
                    style = MaterialTheme.typography.titleLarge,
                    color = noorColors.textPrimary
                )
            }

            // 5 Quick Intent Cards
            items(SanctuaryIntentRoute.entries.size) { index ->
                val intent = SanctuaryIntentRoute.entries[index]
                val extraBadge = when (intent) {
                    SanctuaryIntentRoute.JOURNAL -> "$completedWirdCount / $totalWirdCount من ورد اليوم"
                    SanctuaryIntentRoute.PRAYER -> prayerSchedule.city.nameArabic
                    SanctuaryIntentRoute.QURAN -> "${surahs.size} سورة مع التفسير"
                    else -> null
                }
                SanctuaryCard(
                    onClick = { onSelectIntent(intent) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("intent_card_${intent.route}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = noorColors.goldPrimary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = intent.icon,
                                    contentDescription = intent.titleArabic,
                                    tint = noorColors.goldPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = intent.titleArabic,
                                style = MaterialTheme.typography.titleLarge,
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = intent.subtitleArabic,
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                        }
                        if (extraBadge != null) {
                            LuminousPillBadge(text = extraBadge)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(104.dp))
            }
        }
    }
}

private fun timeOfDayGreetingArabic(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 4..6 -> "سَكِينَةُ الفَجْرِ وَالإِشْرَاق"
        in 7..11 -> "ضُحَى النُّورِ وَالبَرَكَة"
        in 12..15 -> "طُمَأْنِينَةُ الظَّهِيرَة"
        in 16..18 -> "نَسَائِمُ العَصْرِ وَالغُرُوب"
        else -> "خَلْوَةُ اللَّيْلِ القُدْسِيّ"
    }
}
