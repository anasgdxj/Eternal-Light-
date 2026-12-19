package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.SmartHapticEngine
import com.example.domain.model.DhikrCategory
import com.example.domain.model.DhikrPreset
import com.example.domain.model.OverlayCustomizationSettings
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.NoorSegmentedTabs
import com.example.ui.components.RemindersBadgeButton
import com.example.ui.components.SanctuaryCard
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DhikrSphereScreen(
    selectedDhikrId: String,
    currentCount: Int,
    targetCount: Int,
    lifetimeCount: Int,
    activeRemindersCount: Int,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onCycleAmbientSoundscape: () -> Unit,
    onAutoMuteWhenTimerEnds: () -> Unit,
    onOpenReminders: () -> Unit,
    onTapDhikr: suspend () -> Boolean,
    onReset: () -> Unit,
    onSelectPreset: (DhikrPreset) -> Unit,
    onSelectTarget: (Int) -> Unit,
    overlaySettings: OverlayCustomizationSettings,
    onSelectOverlayStyle: (Int) -> Unit,
    onSetOverlayOpacity: (Float) -> Unit,
    onSetOverlayFontSize: (Float) -> Unit,
    onSetOverlayDuration: (Int) -> Unit,
    onSetOverlayRepeatInterval: (Int) -> Unit,
    onSetOverlayHaptic: (Boolean) -> Unit,
    onLaunchLiveOverlay: () -> Unit,
    onStopLiveOverlay: () -> Unit,
    initialTab: Int = 0,
    smartHapticsEnabled: Boolean = true,
    isPlusActive: Boolean = false,
    onOpenPlusUpgrade: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, 3)
    }

    val tabs = remember(strings) {
        listOf(
            strings.dhikrTabTasbih to Icons.Rounded.RadioButtonChecked,
            strings.dhikrTabAdhkar to Icons.Rounded.AutoAwesome,
            strings.dhikrTabOverlay to Icons.Rounded.Layers,
            strings.dhikrTabMihrab to Icons.Rounded.SelfImprovement
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ArabicSectionHeader(
                title = strings.dhikrHubTitle,
                subtitle = "${strings.lifetimeLabel}: $lifetimeCount",
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AmbientSoundControlPill(
                            soundState = ambientSoundState,
                            onToggleMute = onToggleAmbientMute,
                            onCycleSoundscape = onCycleAmbientSoundscape,
                            compact = true
                        )
                        RemindersBadgeButton(
                            activeCount = activeRemindersCount,
                            onClick = onOpenReminders
                        )
                    }
                }
            )

            NoorSegmentedTabs(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "dhikr_hub_tab"
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "dhikr_hub_content"
            ) { tab ->
                when (tab) {
                    0 -> TasbihSphereContent(
                        selectedDhikrId = selectedDhikrId,
                        currentCount = currentCount,
                        targetCount = targetCount,
                        smartHapticsEnabled = smartHapticsEnabled,
                        onTapDhikr = onTapDhikr,
                        onReset = onReset,
                        onSelectPreset = onSelectPreset,
                        onSelectTarget = onSelectTarget,
                        onJumpToFloatingAthkar = { selectedTab = 2 }
                    )

                    1 -> MorningEveningAdhkarScreen(showHeader = false)

                    2 -> FloatingAthkarScreen(
                        settings = overlaySettings,
                        onSelectStyle = onSelectOverlayStyle,
                        onSetOpacity = onSetOverlayOpacity,
                        onSetFontSize = onSetOverlayFontSize,
                        onSetDuration = onSetOverlayDuration,
                        onSetRepeatInterval = onSetOverlayRepeatInterval,
                        onSetHaptic = onSetOverlayHaptic,
                        onLaunchLiveOverlay = onLaunchLiveOverlay,
                        onStopLiveOverlay = onStopLiveOverlay,
                        showHeader = false,
                        isPlusActive = isPlusActive,
                        onOpenPlusUpgrade = onOpenPlusUpgrade
                    )

                    else -> MihrabKhushuScreen(
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = onToggleAmbientMute,
                        onCycleAmbientSoundscape = onCycleAmbientSoundscape,
                        onAutoMuteWhenTimerEnds = onAutoMuteWhenTimerEnds,
                        showHeader = false
                    )
                }
            }
        }
    }
}

@Composable
private fun TasbihSphereContent(
    selectedDhikrId: String,
    currentCount: Int,
    targetCount: Int,
    smartHapticsEnabled: Boolean,
    onTapDhikr: suspend () -> Boolean,
    onReset: () -> Unit,
    onSelectPreset: (DhikrPreset) -> Unit,
    onSelectTarget: (Int) -> Unit,
    onJumpToFloatingAthkar: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf<DhikrCategory?>(null) }
    val visiblePresets = remember(selectedCategory) {
        CuratedIslamicRepository.dhikrPresetsForCategory(selectedCategory)
    }

    val activePreset = remember(selectedDhikrId) {
        CuratedIslamicRepository.dhikrPresets.firstOrNull { it.id == selectedDhikrId }
            ?: CuratedIslamicRepository.dhikrPresets.first()
    }

    val progressTarget = (currentCount.toFloat() / targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
        label = "dhikr_progress"
    )

    val tapScale = remember { Animatable(1f) }
    val activeRipples = remember { mutableStateListOf<Animatable<Float, *>>() }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    fun switchPresetByStep(step: Int) {
        val all = if (visiblePresets.isNotEmpty()) visiblePresets else CuratedIslamicRepository.dhikrPresets
        val idx = all.indexOfFirst { it.id == activePreset.id }.coerceAtLeast(0)
        val nextIdx = (idx + step + all.size) % all.size
        onSelectPreset(all[nextIdx])
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .pointerInput(visiblePresets, activePreset.id) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, dragAmount ->
                                    dragAccumulator += dragAmount
                                },
                                onDragEnd = {
                                    if (dragAccumulator > 70f) {
                                        switchPresetByStep(-1)
                                    } else if (dragAccumulator < -70f) {
                                        switchPresetByStep(1)
                                    }
                                    dragAccumulator = 0f
                                },
                                onDragCancel = { dragAccumulator = 0f }
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = activePreset.textArabic,
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = AmiriFontFamily),
                            color = noorColors.goldPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = activePreset.virtueArabic,
                        style = MaterialTheme.typography.bodyMedium,
                        color = noorColors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LuminousPillBadge(
                            text = activePreset.sourceArabic,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = noorColors.textSecondary
                        )
                        LuminousPillBadge(
                            text = if (strings.language == AppLanguage.AR) "اسحب للتبديل" else "Swipe",
                            icon = Icons.Rounded.Swipe
                        )
                    }
                }
            }

            // Minimal Matte Tasbih Sphere
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(268.dp)
                            .graphicsLayer {
                                scaleX = tapScale.value
                                scaleY = tapScale.value
                            }
                            .clip(CircleShape)
                            .semantics {
                                contentDescription = "$currentCount / $targetCount"
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button
                            ) {
                                scope.launch {
                                    val nextCount = currentCount + 1
                                    val completedCycle = onTapDhikr()
                                    if (smartHapticsEnabled) {
                                        val pulseKind = when {
                                            completedCycle -> SmartHapticEngine.TasbihPulseKind.TARGET_COMPLETED
                                            nextCount % 33 == 0 -> SmartHapticEngine.TasbihPulseKind.MILESTONE_33
                                            else -> SmartHapticEngine.TasbihPulseKind.SINGLE_TICK
                                        }
                                        SmartHapticEngine.triggerTasbihPulse(context, pulseKind)
                                        if (completedCycle) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    }
                                }
                                scope.launch {
                                    tapScale.snapTo(0.94f)
                                    tapScale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 360f))
                                }
                                scope.launch {
                                    val rippleAnim = Animatable(0f)
                                    if (activeRipples.size >= 4) activeRipples.removeAt(0)
                                    activeRipples.add(rippleAnim)
                                    rippleAnim.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
                                    delay(30L)
                                    activeRipples.remove(rippleAnim)
                                }
                            }
                            .testTag("dhikr_sphere_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        val gold = noorColors.goldPrimary
                        val trackColor = noorColors.subtleDivider
                        val surfaceBg = MaterialTheme.colorScheme.surface
                        val borderColor = noorColors.glassBorder
                        val rippleSnapshot = activeRipples.map { it.value }

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val minDim = size.minDimension
                            val outerRadius = minDim * 0.43f

                            rippleSnapshot.forEach { progress ->
                                val alpha = (1f - progress) * 0.42f
                                val r = outerRadius * (0.76f + progress * 0.34f)
                                drawCircle(
                                    color = gold.copy(alpha = alpha),
                                    radius = r,
                                    style = Stroke(width = (2.2f - 1.2f * progress).dp.toPx())
                                )
                            }

                            drawCircle(
                                color = trackColor,
                                radius = outerRadius,
                                style = Stroke(width = 8.dp.toPx())
                            )

                            val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
                            drawArc(
                                color = gold,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = Size(outerRadius * 2f, outerRadius * 2f),
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Eyes-free tactile cadence notches at 1/3, 2/3, 3/3 checkpoints
                            if (targetCount >= 33) {
                                listOf(1f / 3f, 2f / 3f, 1f).forEach { fraction ->
                                    val angleRad = Math.toRadians((fraction * 360.0) - 90.0)
                                    val notchR = outerRadius + 10.dp.toPx()
                                    val nx = center.x + (notchR * kotlin.math.cos(angleRad)).toFloat()
                                    val ny = center.y + (notchR * kotlin.math.sin(angleRad)).toFloat()
                                    val reached = animatedProgress >= fraction - 0.01f
                                    drawCircle(
                                        color = if (reached) gold else trackColor,
                                        radius = if (reached) 3.5.dp.toPx() else 2.2.dp.toPx(),
                                        center = Offset(nx, ny)
                                    )
                                }
                            }

                            val innerR = outerRadius * 0.82f
                            drawCircle(
                                color = surfaceBg,
                                radius = innerR
                            )
                            drawCircle(
                                color = borderColor,
                                radius = innerR,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = currentCount.toString(),
                                style = MaterialTheme.typography.displayLarge.tabularNumerals(),
                                color = noorColors.goldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "/ $targetCount",
                                style = MaterialTheme.typography.titleMedium.tabularNumerals(),
                                color = noorColors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.tapToTasbih,
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(33, 99, 100).forEach { target ->
                            FilterChip(
                                selected = targetCount == target,
                                onClick = { onSelectTarget(target) },
                                label = {
                                    Text(
                                        "$target",
                                        style = MaterialTheme.typography.labelLarge.tabularNumerals()
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                    selectedLabelColor = noorColors.goldPrimary
                                ),
                                modifier = Modifier.testTag("dhikr_target_$target")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, noorColors.glassBorder)
                        ) {
                            IconButton(
                                onClick = onReset,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dhikr_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = strings.reset,
                                    tint = noorColors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (strings.language == AppLanguage.AR) "تبديل الذكر" else "Switch Dhikr",
                    style = MaterialTheme.typography.titleLarge,
                    color = noorColors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(strings.quranFilterAll) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                selectedLabelColor = noorColors.goldPrimary
                            )
                        )
                    }
                    items(
                        listOf(
                            DhikrCategory.MORNING,
                            DhikrCategory.EVENING,
                            DhikrCategory.TASBIH,
                            DhikrCategory.ISTIGHFAR,
                            DhikrCategory.DUA
                        ),
                        key = { it.name }
                    ) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(strings.dhikrCategoryLabel(category)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                selectedLabelColor = noorColors.goldPrimary
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(visiblePresets, key = { it.id }) { preset ->
                        val isSelected = preset.id == activePreset.id
                        SanctuaryCard(
                            highlighted = isSelected,
                            onClick = { onSelectPreset(preset) },
                            modifier = Modifier
                                .width(220.dp)
                                .testTag("dhikr_preset_${preset.id}")
                        ) {
                            LuminousPillBadge(text = strings.dhikrCategoryLabel(preset.category))
                            Spacer(modifier = Modifier.height(8.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = preset.textArabic,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                                    color = noorColors.textPrimary,
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${strings.targetLabel}: ${preset.defaultTarget} • ${preset.sourceArabic}",
                                style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                color = noorColors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            item {
                SanctuaryCard(
                    highlighted = false,
                    onClick = onJumpToFloatingAthkar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dhikr_open_floating_athkar_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = noorColors.goldPrimary.copy(alpha = 0.12f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = null,
                                    tint = noorColors.goldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = SanctuaryIntentRoute.FLOATING_ATHKAR.localizedTitle(strings),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = SanctuaryIntentRoute.FLOATING_ATHKAR.localizedSubtitle(strings),
                                style = MaterialTheme.typography.bodySmall,
                                color = noorColors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
