package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.model.DhikrPreset
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.Surah
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.LocalNoorHazeState
import com.example.ui.components.NoorBentoTile
import com.example.ui.components.NoorCircularProgressRing
import com.example.ui.components.PortalQuickSearchSection
import com.example.ui.components.RemindersBadgeButton
import com.example.ui.components.SanctuaryCard
import com.example.ui.components.ThemeModeToggleChip
import com.example.ui.icons.NoorIcons
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.AppStrings
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AnasqorLargeTitleHeader
import com.example.ui.theme.AnasqorStickyCollapsedBar
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.rememberIsHeaderCollapsed
import com.example.ui.theme.tabularNumerals
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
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
    JOURNAL("journal", "دفتر الأثر", "الورد اليومي والخواطر", NoorIcons.JournalQuill);

    fun localizedTitle(strings: AppStrings): String =
        if (strings.language == AppLanguage.AR) titleArabic else when (this) {
            QURAN -> "Quran & Tafsir"
            DHIKR -> "Tasbih"
            ADHKAR -> "Daily Adhkar"
            FLOATING_ATHKAR -> "Floating Dhikr"
            PRAYER -> "Prayer & Qibla"
            LUNAR -> "Hijri Moon"
            ASMA -> "99 Names"
            KHATMAH -> "Khatmah Orbit"
            MIHRAB -> "Mihrab Focus"
            KNOWLEDGE -> "Knowledge Hub"
            JOURNAL -> "Wird & Journal"
        }

    fun localizedSubtitle(strings: AppStrings): String =
        if (strings.language == AppLanguage.AR) subtitleArabic else when (this) {
            QURAN -> "114 Surahs & recitation"
            DHIKR -> "Calm counter & targets"
            ADHKAR -> "Morning, evening & sleep"
            FLOATING_ATHKAR -> "30 floating themes"
            PRAYER -> "Prayer times & compass"
            LUNAR -> "Hijri phases & fasting"
            ASMA -> "99 Names of Allah"
            KHATMAH -> "30-Juz completion map"
            MIHRAB -> "Guided breathing & dim"
            KNOWLEDGE -> "Verified Hadith library"
            JOURNAL -> "Daily habits & notes"
        }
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
            delay(1750L)
            showingSplash = false
            onSplashDismissed()
        }
    }

    AnimatedContent(
        targetState = showingSplash,
        transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(360)) },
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
    val strings = LocalAppStrings.current
    val infinite = rememberInfiniteTransition(label = "splash_breath")
    val ringScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(220.dp)) {
            val radius = size.minDimension * 0.42f * ringScale
            drawCircle(
                color = noorColors.goldPrimary.copy(alpha = 0.14f),
                radius = radius,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = noorColors.goldPrimary.copy(alpha = 0.28f),
                radius = radius * 0.78f,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .padding(32.dp)
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "نُور الأَبَد",
                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = AmiriFontFamily),
                    color = noorColors.goldPrimary,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.appTagline,
                style = MaterialTheme.typography.bodyLarge,
                color = noorColors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(38.dp))
            Button(
                onClick = onEnterNow,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("enter_sanctuary_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = noorColors.goldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
            ) {
                Text(
                    text = strings.enterSanctuary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalHazeApi::class)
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
    val strings = LocalAppStrings.current
    val portalHazeState = LocalNoorHazeState.current ?: rememberHazeState()
    val portalGlassStyle = remember(noorColors.isSacredNight) {
        GlassStyle.regular.then {
            tint(
                if (noorColors.isSacredNight) Color(0xB31A1D23)
                else Color(0xAFFFFFFF)
            )
            specularIntensity(0.72f)
            ambientResponse(0.54f)
            edgeSoftness(14.dp)
            shape(RoundedCornerShape(22.dp))
        }
    }
    var portalSearchQuery by rememberSaveable { mutableStateOf("") }
    val greeting = remember(strings.language, prayerSchedule.nextPrayer?.key) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        strings.timeOfDayGreeting(hour)
    }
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

    val listState = rememberLazyListState()
    val isHeaderCollapsed = rememberIsHeaderCollapsed(listState, thresholdPx = 68)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial iOS Collapsing Large Title Header
            item(key = "portal_large_header", contentType = "large_title") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnasqorLargeTitleHeader(
                        title = strings.appName,
                        subtitle = "${prayerSchedule.hijriDateArabic} • ${strings.skyMoodLabel(noorColors.skyMood)}",
                        isCollapsed = isHeaderCollapsed,
                        trailingActions = {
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
                                            strings.settingsUpdateAvailableDesc
                                        } else {
                                            strings.settingsLabel
                                        },
                                        tint = noorColors.textPrimary
                                    )
                                    if (hasAvailableUpdate) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(noorColors.goldPrimary)
                                        )
                                    }
                                }
                            }
                            ThemeModeToggleChip(
                                lightingMode = lightingMode,
                                onCycleMode = onCycleLightingMode
                            )
                        }
                    )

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

            // Unified Quick Search
            item {
                PortalQuickSearchSection(
                    query = portalSearchQuery,
                    onQueryChange = { portalSearchQuery = it },
                    surahs = surahs,
                    onOpenSurahAyah = onOpenQuickSearchSurah,
                    onOpenDhikrPreset = onOpenQuickSearchDhikr,
                    onOpenKnowledgeSearch = onOpenQuickSearchKnowledge,
                    onOpenAsmaAllah = { onSelectIntent(SanctuaryIntentRoute.ASMA) },
                    hazeState = portalHazeState
                )
            }

            // Next Prayer Hero Card (Clean Matte Editorial Surface)
            item {
                Surface(
                    onClick = { onSelectIntent(SanctuaryIntentRoute.PRAYER) },
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.23f)),
                    color = Color.Transparent,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .hazeGlass(input = HazeInput.Sources(state = portalHazeState), style = portalGlassStyle)
                        .testTag("portal_next_prayer_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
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
                                text = strings.cityName(prayerSchedule.city),
                                icon = NoorIcons.QiblaCompass,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = noorColors.textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.textPrimary,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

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
                                    val nextPrayerName = prayerSchedule.nextPrayer?.key?.let { strings.prayerName(it) }.orEmpty()
                                    Text(
                                        text = "${strings.nextPrayerLabel}: $nextPrayerName",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = noorColors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = prayerSchedule.countdownText,
                                    style = MaterialTheme.typography.displaySmall.tabularNumerals(),
                                    color = noorColors.goldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(0.75.dp, noorColors.glassBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = strings.adhanTimeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = noorColors.textSecondary
                                    )
                                    Text(
                                        text = prayerSchedule.nextPrayer?.formattedTime ?: "--:--",
                                        style = MaterialTheme.typography.titleMedium.tabularNumerals(),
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

            // Asymmetric Bento Row: Resume Quran + Tasbih Progress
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
                        title = lastSurah?.nameArabic ?: strings.mushafCardTitle,
                        subtitle = lastSurah?.let {
                            val ayahNumText = if (strings.language == AppLanguage.AR) {
                                QuranSearchHelper.toArabicIndicDigits(lastReadAyahNumber)
                            } else {
                                lastReadAyahNumber.toString()
                            }
                            val juzNum = QuranSearchHelper.lookupJuzForAyah(it.id, lastReadAyahNumber)
                            "${strings.ayahWord} $ayahNumText • ${strings.juzWord} $juzNum"
                        } ?: strings.startReadingLabel,
                        icon = NoorIcons.MushafOpen,
                        accentColor = noorColors.goldPrimary,
                        highlighted = true,
                        onClick = { lastSurah?.let { onContinueLastRead(it.id) } ?: onSelectIntent(SanctuaryIntentRoute.QURAN) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("portal_resume_quran_card"),
                        hazeState = portalHazeState
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoorCircularProgressRing(
                                progress = quranProgress,
                                size = 44.dp,
                                strokeWidth = 4.dp,
                                accentColor = noorColors.goldPrimary,
                                secondaryColor = noorColors.goldSoft
                            ) {
                                val pctSuffix = if (strings.language == AppLanguage.AR) "٪" else "%"
                                Text(
                                    text = "${(quranProgress * 100).toInt()}$pctSuffix",
                                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                    color = noorColors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = strings.continueReadingLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.goldPrimary
                            )
                        }
                    }

                    NoorBentoTile(
                        title = strings.dhikrTabTasbih,
                        subtitle = "$dhikrCurrentCount / $dhikrTargetCount • $completedWirdCount/$totalWirdCount",
                        icon = NoorIcons.TasbihRosary,
                        accentColor = noorColors.goldPrimary,
                        onClick = { onSelectIntent(SanctuaryIntentRoute.DHIKR) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("intent_card_dhikr"),
                        hazeState = portalHazeState
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoorCircularProgressRing(
                                progress = dhikrProgress,
                                size = 44.dp,
                                strokeWidth = 4.dp,
                                accentColor = noorColors.goldPrimary,
                                secondaryColor = noorColors.goldSoft
                            ) {
                                Text(
                                    text = "$dhikrCurrentCount",
                                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                    color = noorColors.goldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = strings.tasbihNowLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.goldPrimary
                            )
                        }
                    }
                }
            }

            // Horizontal Sanctuary Capsules
            item {
                Text(
                    text = strings.realmsSectionTitle,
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
                            "$khatmahCompletedCount/30"
                        } else null
                        Surface(
                            onClick = { onSelectIntent(intent) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, noorColors.glassBorder),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .width(120.dp)
                                .testTag("intent_card_${intent.route}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = noorColors.goldPrimary.copy(alpha = 0.12f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = intent.icon,
                                            contentDescription = intent.localizedTitle(strings),
                                            tint = noorColors.goldPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = intent.localizedTitle(strings),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = noorColors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = badgeHint ?: intent.localizedSubtitle(strings),
                                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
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

            // Mushaf & Knowledge Quick Bento Pair
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NoorBentoTile(
                        title = strings.mushafCardTitle,
                        subtitle = strings.mushafCardSubtitle,
                        icon = NoorIcons.MushafOpen,
                        accentColor = noorColors.goldPrimary,
                        onClick = { onSelectIntent(SanctuaryIntentRoute.QURAN) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("intent_card_quran")
                    )
                    NoorBentoTile(
                        title = strings.knowledgeCardTitle,
                        subtitle = strings.knowledgeCardSubtitle,
                        icon = NoorIcons.KnowledgeLantern,
                        accentColor = noorColors.textSecondary,
                        onClick = { onSelectIntent(SanctuaryIntentRoute.KNOWLEDGE) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("intent_card_knowledge")
                    )
                }
            }

            // Journal & Daily Wird Summary Card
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
                                shape = RoundedCornerShape(10.dp),
                                color = noorColors.goldPrimary.copy(alpha = 0.12f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = NoorIcons.JournalQuill,
                                        contentDescription = null,
                                        tint = noorColors.goldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = strings.journalCardTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = noorColors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                val streakSummary = buildString {
                                    append("${strings.streakLabel}: $activeWirdDays ${strings.dayUnit}")
                                    if (dhikrLifetimeCount > 0) {
                                        append(" • ${strings.totalTasbihLabel}: $dhikrLifetimeCount")
                                    }
                                }
                                Text(
                                    text = streakSummary,
                                    style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                    color = noorColors.textSecondary
                                )
                            }
                        }
                        LuminousPillBadge(
                            text = "$completedWirdCount / $totalWirdCount",
                            containerColor = noorColors.goldPrimary.copy(alpha = 0.12f),
                            contentColor = noorColors.goldPrimary
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(104.dp))
            }
        }

        AnasqorStickyCollapsedBar(
            title = strings.appName,
            visible = isHeaderCollapsed,
            modifier = Modifier.align(Alignment.TopCenter),
            trailingContent = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = NoorIcons.IslamicRosetteSettings,
                        contentDescription = strings.settingsLabel,
                        tint = noorColors.textPrimary
                    )
                }
                ThemeModeToggleChip(
                    lightingMode = lightingMode,
                    onCycleMode = onCycleLightingMode
                )
            }
        )
    }
}

@Composable
private fun PortalMiniHorizonArc(progress: Float) {
    val noorColors = LocalNoorColors.current
    val gold = noorColors.goldPrimary
    val track = noorColors.subtleDivider

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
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
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            prev = curr
        }

        val orbX = left + span * clamped
        val orbY = baseY - (4f * clamped * (1f - clamped)) * (size.height - 12.dp.toPx())
        drawCircle(
            color = gold.copy(alpha = 0.25f),
            radius = 8.dp.toPx(),
            center = Offset(orbX, orbY)
        )
        drawCircle(
            color = gold,
            radius = 4.dp.toPx(),
            center = Offset(orbX, orbY)
        )
    }
}
