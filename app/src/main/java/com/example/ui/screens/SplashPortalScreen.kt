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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import com.example.ui.icons.NoorIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.model.DhikrPreset
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.Surah
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.NoorBentoTile
import com.example.ui.components.NoorCircularProgressRing
import com.example.ui.components.PortalQuickSearchSection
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
    QURAN("quran", "قراءة وتدبر", "المصحف والتفسير والتلاوة", NoorIcons.MushafOpen),
    DHIKR("dhikr", "مسبحة النور", "تسبيح هادئ وموجات نورانية", NoorIcons.TasbihRosary),
    ADHKAR("adhkar", "أذكار الصباح والمساء", "الأوراد المأثورة اليومية", NoorIcons.AdhkarSunrise),
    FLOATING_ATHKAR("floating_athkar", "الجزيرة العائمة", "٣٠ نمطاً فوق التطبيقات", NoorIcons.FloatingIsle),
    PRAYER("prayer", "مواقيت وقبلة", "أفق الصلاة واتجاه القبلة", NoorIcons.QiblaCompass),
    LUNAR("lunar", "منازل القمر", "الهلال والأيام البيض", NoorIcons.LunarCrescent),
    ASMA("asma", "أسماء الله الحسنى", "٩٩ اسماً ومناجاة", NoorIcons.AsmaStar),
    KHATMAH("khatmah", "مدار الختمة", "خريطة الأجزاء الثلاثين", NoorIcons.KhatmahOrbit),
    MIHRAB("mihrab", "محراب الخشوع", "خلوة وتنفس ومؤقت غسق", NoorIcons.MihrabSanctuary),
    KNOWLEDGE("knowledge", "منارة العلم", "الأحاديث الموثقة والآداب", NoorIcons.KnowledgeLantern),
    JOURNAL("journal", "دفتر الأثر", "الورد اليومي والخواطر", NoorIcons.JournalQuill)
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
    onContinueLastRead: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    dhikrCurrentCount: Int = 0,
    dhikrTargetCount: Int = 33,
    dhikrLifetimeCount: Int = 0,
    activeWirdDays: Int = 0,
    khatmahCompletedCount: Int = 0,
    hasAvailableUpdate: Boolean = false,
    onOpenQuickSearchSurah: (Int, Int) -> Unit = { surahId, _ -> onContinueLastRead(surahId) },
    onOpenQuickSearchDhikr: (DhikrPreset) -> Unit = { onSelectIntent(SanctuaryIntentRoute.DHIKR) },
    onOpenQuickSearchKnowledge: (String) -> Unit = { onSelectIntent(SanctuaryIntentRoute.KNOWLEDGE) }
) {
    var showingSplash by remember(showSplashInitially) { mutableStateOf(showSplashInitially) }

    LaunchedEffect(showingSplash) {
        if (showingSplash) {
            delay(1900L)
            showingSplash = false
            onSplashDismissed()
        }
    }

    AnimatedContent(
        targetState = showingSplash,
        transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(480)) },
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
                dhikrCurrentCount = dhikrCurrentCount,
                dhikrTargetCount = dhikrTargetCount,
                dhikrLifetimeCount = dhikrLifetimeCount,
                activeWirdDays = activeWirdDays,
                khatmahCompletedCount = khatmahCompletedCount,
                activeRemindersCount = activeRemindersCount,
                onOpenReminders = onOpenReminders,
                onSelectIntent = onSelectIntent,
                onContinueLastRead = onContinueLastRead,
                onOpenSettings = onOpenSettings,
                hasAvailableUpdate = hasAvailableUpdate,
                onOpenQuickSearchSurah = onOpenQuickSearchSurah,
                onOpenQuickSearchDhikr = onOpenQuickSearchDhikr,
                onOpenQuickSearchKnowledge = onOpenQuickSearchKnowledge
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
            animation = tween(2500, easing = FastOutSlowInEasing),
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
                .alpha(if (noorColors.isSacredNight) 0.42f else 0.34f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            noorColors.skyTop.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.50f),
                            noorColors.skyHorizon.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        Canvas(modifier = Modifier.size(310.dp)) {
            val c = center
            val baseR = size.minDimension * 0.36f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(noorColors.goldPrimary.copy(alpha = 0.36f), Color.Transparent),
                    center = c,
                    radius = baseR * 1.45f
                ),
                radius = baseR * 1.45f,
                center = c
            )
            drawCircle(
                color = noorColors.goldPrimary.copy(alpha = 0.25f),
                radius = baseR * 1.08f,
                center = c,
                style = Stroke(width = 1.4.dp.toPx())
            )
            val squareSize = baseR * 1.32f
            rotate(rotation, pivot = c) {
                drawRect(
                    color = noorColors.goldPrimary.copy(alpha = 0.45f),
                    topLeft = Offset(c.x - squareSize / 2f, c.y - squareSize / 2f),
                    size = Size(squareSize, squareSize),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            rotate(rotation + 45f, pivot = c) {
                drawRect(
                    color = noorColors.emeraldAccent.copy(alpha = 0.36f),
                    topLeft = Offset(c.x - squareSize / 2f, c.y - squareSize / 2f),
                    size = Size(squareSize, squareSize),
                    style = Stroke(width = 1.5.dp.toPx())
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
                text = stringResource(R.string.portal_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = noorColors.textPrimary.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(42.dp))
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
                contentPadding = PaddingValues(horizontal = 30.dp, vertical = 14.dp)
            ) {
                Text(
                    text = stringResource(R.string.portal_enter),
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
    dhikrCurrentCount: Int,
    dhikrTargetCount: Int,
    dhikrLifetimeCount: Int,
    activeWirdDays: Int,
    khatmahCompletedCount: Int,
    activeRemindersCount: Int,
    onOpenReminders: () -> Unit,
    onSelectIntent: (SanctuaryIntentRoute) -> Unit,
    onContinueLastRead: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    hasAvailableUpdate: Boolean = false,
    onOpenQuickSearchSurah: (Int, Int) -> Unit,
    onOpenQuickSearchDhikr: (DhikrPreset) -> Unit,
    onOpenQuickSearchKnowledge: (String) -> Unit
) {
    val noorColors = LocalNoorColors.current
    var portalSearchQuery by rememberSaveable { mutableStateOf("") }
    val greeting = remember(prayerSchedule.nextPrayer?.key) { timeOfDayGreetingArabic() }
    val lastSurah = remember(lastReadSurahId, surahs) {
        surahs.firstOrNull { it.id == lastReadSurahId } ?: surahs.firstOrNull()
    }
    val sanctuaryCapsules = remember {
        listOf(
            SanctuaryIntentRoute.ADHKAR,
            SanctuaryIntentRoute.FLOATING_ATHKAR,
            SanctuaryIntentRoute.ASMA,
            SanctuaryIntentRoute.KHATMAH,
            SanctuaryIntentRoute.MIHRAB,
            SanctuaryIntentRoute.LUNAR
        )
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
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact Top Sanctuary Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                text = "${prayerSchedule.hijriDateArabic} • ${noorColors.skyMood.arabicLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = noorColors.textSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("portal_settings_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = NoorIcons.IslamicRosetteSettings,
                                        contentDescription = if (hasAvailableUpdate) {
                                            "الإعدادات — يتوفر تحديث جديد"
                                        } else {
                                            "الإعدادات وعن التطبيق"
                                        },
                                        tint = noorColors.goldPrimary
                                    )
                                    if (hasAvailableUpdate) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(noorColors.emeraldAccent)
                                        )
                                    }
                                }
                            }
                            ThemeModeToggleChip(
                                lightingMode = lightingMode,
                                onCycleMode = onCycleLightingMode
                            )
                        }
                    }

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

            // Unified Quick Search across Quran, Adhkar, Hadith & Asma Allah
            item {
                PortalQuickSearchSection(
                    query = portalSearchQuery,
                    onQueryChange = { portalSearchQuery = it },
                    surahs = surahs,
                    onOpenSurahAyah = onOpenQuickSearchSurah,
                    onOpenDhikrPreset = onOpenQuickSearchDhikr,
                    onOpenKnowledgeSearch = onOpenQuickSearchKnowledge,
                    onOpenAsmaAllah = { onSelectIntent(SanctuaryIntentRoute.ASMA) }
                )
            }

            // 1. Living Celestial Horizon Hero (Prayer & Serenity)
            item {
                Surface(
                    onClick = { onSelectIntent(SanctuaryIntentRoute.PRAYER) },
                    shape = RoundedCornerShape(30.dp),
                    border = BorderStroke(0.9.dp, noorColors.glassBorder),
                    color = noorColors.glassSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_next_prayer_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(
                                id = if (noorColors.isSacredNight) R.drawable.img_portal_sanctuary_1796505657307
                                else R.drawable.img_dawn_light_1796505657360
                            ),
                            contentDescription = stringResource(R.string.portal_sanctuary_alt),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(if (noorColors.isSacredNight) 0.30f else 0.25f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.70f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        )

                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LuminousPillBadge(
                                    text = greeting,
                                    icon = Icons.Rounded.Spa
                                )
                                LuminousPillBadge(
                                    text = prayerSchedule.city.nameArabic,
                                    icon = NoorIcons.QiblaCompass,
                                    containerColor = noorColors.emeraldAccent.copy(alpha = 0.14f),
                                    contentColor = noorColors.emeraldAccent
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
                                style = MaterialTheme.typography.headlineLarge,
                                color = noorColors.textPrimary
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = noorColors.goldPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "الصلاة القادمة: ${prayerSchedule.nextPrayer?.key?.nameArabic ?: ""}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = noorColors.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = prayerSchedule.countdownText,
                                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = AmiriFontFamily),
                                        color = noorColors.goldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                    border = BorderStroke(0.75.dp, noorColors.glassBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "موعد الأذان",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = noorColors.textSecondary
                                        )
                                        Text(
                                            text = prayerSchedule.nextPrayer?.formattedTime ?: "--:--",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = noorColors.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            PortalMiniHorizonArc(progress = prayerSchedule.intervalProgress)
                        }
                    }
                }
            }

            // 2. Asymmetric Bento Row: Resume Quran + Dhikr/Wird Progress
            item {
                val surahAyahTotal = (lastSurah?.ayahCount ?: 7).coerceAtLeast(1)
                val quranProgress = (lastReadAyahNumber.toFloat() / surahAyahTotal.toFloat()).coerceIn(0f, 1f)
                val dhikrProgress = (dhikrCurrentCount.toFloat() / dhikrTargetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NoorBentoTile(
                        title = lastSurah?.nameArabic ?: stringResource(R.string.portal_mushaf_title),
                        subtitle = lastSurah?.let {
                            "آية ${QuranSearchHelper.toArabicIndicDigits(lastReadAyahNumber)} • الجزء ${QuranSearchHelper.lookupJuzForAyah(it.id, lastReadAyahNumber)}"
                        } ?: stringResource(R.string.portal_start_recitation),
                        icon = NoorIcons.MushafOpen,
                        accentColor = noorColors.emeraldAccent,
                        highlighted = true,
                        onClick = { lastSurah?.let { onContinueLastRead(it.id) } ?: onSelectIntent(SanctuaryIntentRoute.QURAN) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("portal_resume_quran_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoorCircularProgressRing(
                                progress = quranProgress,
                                size = 46.dp,
                                strokeWidth = 4.5.dp,
                                accentColor = noorColors.emeraldAccent,
                                secondaryColor = noorColors.goldPrimary
                            ) {
                                Text(
                                    text = "${(quranProgress * 100).toInt()}٪",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = noorColors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = stringResource(R.string.portal_continue_recitation),
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.emeraldAccent
                            )
                        }
                    }

                    NoorBentoTile(
                        title = stringResource(R.string.portal_tasbih_title),
                        subtitle = stringResource(R.string.portal_tasbih_summary, dhikrCurrentCount, dhikrTargetCount, completedWirdCount, totalWirdCount),
                        icon = NoorIcons.TasbihRosary,
                        accentColor = noorColors.goldPrimary,
                        onClick = { onSelectIntent(SanctuaryIntentRoute.DHIKR) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("intent_card_dhikr")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoorCircularProgressRing(
                                progress = dhikrProgress,
                                size = 46.dp,
                                strokeWidth = 4.5.dp,
                                accentColor = noorColors.goldPrimary,
                                secondaryColor = noorColors.emeraldAccent
                            ) {
                                Text(
                                    text = "$dhikrCurrentCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = noorColors.goldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "سبّح الآن",
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.goldPrimary
                            )
                        }
                    }
                }
            }

            // 3. Horizontal Sanctuary Capsules Dock (All Connected Realms in 1 Swipe)
            item {
                Text(
                    text = "رحاب السكينة والعبادة",
                    style = MaterialTheme.typography.titleMedium,
                    color = noorColors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(sanctuaryCapsules, key = { it.route }) { intent ->
                        val badgeHint = if (intent == SanctuaryIntentRoute.KHATMAH) {
                            "$khatmahCompletedCount/٣٠"
                        } else null
                        Surface(
                            onClick = { onSelectIntent(intent) },
                            shape = RoundedCornerShape(22.dp),
                            color = noorColors.glassSurface,
                            border = BorderStroke(0.8.dp, noorColors.glassBorder),
                            modifier = Modifier
                                .width(118.dp)
                                .testTag("intent_card_${intent.route}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = noorColors.goldPrimary.copy(alpha = 0.14f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = intent.icon,
                                            contentDescription = intent.titleArabic,
                                            tint = noorColors.goldPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = intent.titleArabic,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = noorColors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = badgeHint ?: intent.subtitleArabic,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = noorColors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 4. Knowledge & Journal Quick Bento Pair
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NoorBentoTile(
                        title = stringResource(R.string.portal_mushaf_title),
                        subtitle = stringResource(R.string.portal_mushaf_summary, surahs.size),
                        icon = NoorIcons.MushafOpen,
                        accentColor = noorColors.goldPrimary,
                        onClick = { onSelectIntent(SanctuaryIntentRoute.QURAN) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("intent_card_quran")
                    )
                    NoorBentoTile(
                        title = stringResource(R.string.portal_knowledge_title),
                        subtitle = stringResource(R.string.portal_knowledge_summary),
                        icon = NoorIcons.KnowledgeLantern,
                        accentColor = noorColors.emeraldAccent,
                        onClick = { onSelectIntent(SanctuaryIntentRoute.KNOWLEDGE) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("intent_card_knowledge")
                    )
                }
            }

            item {
                SanctuaryCard(
                    onClick = { onSelectIntent(SanctuaryIntentRoute.JOURNAL) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("intent_card_journal")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = noorColors.emeraldAccent.copy(alpha = 0.14f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = NoorIcons.JournalQuill,
                                        contentDescription = null,
                                        tint = noorColors.emeraldAccent
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "دفتر الأثر والورد اليومي",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = noorColors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                val streakSummary = buildString {
                                    append("سلسلة المداومة: $activeWirdDays يوم")
                                    if (dhikrLifetimeCount > 0) {
                                        append(" • التسبيح الكلي: $dhikrLifetimeCount")
                                    }
                                }
                                Text(
                                    text = streakSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.textSecondary
                                )
                            }
                        }
                        LuminousPillBadge(
                            text = "$completedWirdCount / $totalWirdCount",
                            containerColor = noorColors.emeraldAccent.copy(alpha = 0.14f),
                            contentColor = noorColors.emeraldAccent
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(104.dp))
            }
        }
    }
}

@Composable
private fun PortalMiniHorizonArc(progress: Float) {
    val noorColors = LocalNoorColors.current
    val gold = noorColors.goldPrimary
    val track = noorColors.subtleDivider
    val emerald = noorColors.emeraldAccent

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val left = 8.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val span = (right - left).coerceAtLeast(32f)
        val baseY = size.height - 6.dp.toPx()
        val clamped = progress.coerceIn(0.03f, 0.97f)

        var prev = Offset(left, baseY)
        val steps = 20
        for (i in 1..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = left + span * t
            val y = baseY - (4f * t * (1f - t)) * (size.height - 12.dp.toPx())
            val curr = Offset(x, y)
            drawLine(
                color = if (t <= clamped) gold else track,
                start = prev,
                end = curr,
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            prev = curr
        }

        val orbX = left + span * clamped
        val orbY = baseY - (4f * clamped * (1f - clamped)) * (size.height - 12.dp.toPx())
        drawCircle(
            color = emerald.copy(alpha = 0.35f),
            radius = 9.dp.toPx(),
            center = Offset(orbX, orbY)
        )
        drawCircle(
            color = gold,
            radius = 4.2.dp.toPx(),
            center = Offset(orbX, orbY)
        )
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
