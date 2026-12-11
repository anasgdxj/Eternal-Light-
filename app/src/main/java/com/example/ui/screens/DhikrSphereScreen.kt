package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.engine.AmbientSoundState
import com.example.domain.model.DhikrCategory
import com.example.domain.model.DhikrPreset
import com.example.domain.model.OverlayCustomizationSettings
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.NoorSegmentedTabs
import com.example.ui.components.RemindersBadgeButton
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.example.R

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
    smartHapticsEnabled: Boolean = true
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, 3)
    }

    val tabs = listOf(
        stringResource(R.string.tab_tasbih) to Icons.Rounded.RadioButtonChecked,
        stringResource(R.string.tab_adhkar) to Icons.Rounded.AutoAwesome,
        stringResource(R.string.tab_floating_island) to Icons.Rounded.Layers,
        stringResource(R.string.tab_mihrab) to Icons.Rounded.SelfImprovement
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ArabicSectionHeader(
                title = stringResource(R.string.dhikr_title),
                subtitle = stringResource(R.string.dhikr_subtitle, lifetimeCount),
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
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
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
                        showHeader = false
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
    val counterContentDescription = stringResource(R.string.dhikr_counter_cd, currentCount, targetCount)
    val noorColors = LocalNoorColors.current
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

    val infinite = rememberInfiniteTransition(label = "sphere_breath")
    val ambientBreath by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_breath"
    )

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Airy Floating Active Dhikr Header (swipeable horizontally to switch presets)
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
                    Text(
                        text = activePreset.textArabic,
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = AmiriFontFamily),
                        color = noorColors.goldPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = activePreset.virtueArabic,
                        style = MaterialTheme.typography.bodyMedium,
                        color = noorColors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LuminousPillBadge(
                            text = activePreset.sourceArabic,
                            containerColor = noorColors.emeraldSoftContainer.copy(alpha = 0.7f),
                            contentColor = noorColors.emeraldAccent
                        )
                        LuminousPillBadge(
                            text = stringResource(R.string.dhikr_swipe),
                            icon = Icons.Rounded.Swipe
                        )
                    }
                }
            }

            // Large Centered Interactive Luminous Contemplation Sphere
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(284.dp)
                            .graphicsLayer {
                                scaleX = tapScale.value
                                scaleY = tapScale.value
                            }
                            .clip(CircleShape)
                            .semantics {
                                contentDescription = counterContentDescription
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button
                            ) {
                                scope.launch {
                                    val completedCycle = onTapDhikr()
                                    if (smartHapticsEnabled) {
                                        haptic.performHapticFeedback(
                                            if (completedCycle) HapticFeedbackType.LongPress
                                            else HapticFeedbackType.TextHandleMove
                                        )
                                    }
                                }
                                scope.launch {
                                    tapScale.snapTo(0.92f)
                                    tapScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 360f))
                                }
                                scope.launch {
                                    val rippleAnim = Animatable(0f)
                                    if (activeRipples.size >= 5) activeRipples.removeAt(0)
                                    activeRipples.add(rippleAnim)
                                    rippleAnim.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
                                    delay(30L)
                                    activeRipples.remove(rippleAnim)
                                }
                            }
                            .testTag("dhikr_sphere_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        val gold = noorColors.goldPrimary
                        val goldSoft = noorColors.goldSoft
                        val emerald = noorColors.emeraldAccent
                        val trackColor = noorColors.subtleDivider
                        val surfaceBg = MaterialTheme.colorScheme.surface
                        val rippleSnapshot = activeRipples.map { it.value }

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val minDim = size.minDimension
                            val outerRadius = minDim * 0.42f

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        gold.copy(alpha = 0.30f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = minDim * 0.5f * ambientBreath
                                ),
                                radius = minDim * 0.5f * ambientBreath
                            )

                            rippleSnapshot.forEach { progress ->
                                val alpha = (1f - progress) * 0.58f
                                val r = outerRadius * (0.72f + progress * 0.52f)
                                drawCircle(
                                    color = goldSoft.copy(alpha = alpha),
                                    radius = r,
                                    style = Stroke(width = (2.8f - 1.5f * progress).dp.toPx())
                                )
                            }

                            drawCircle(
                                color = trackColor,
                                radius = outerRadius,
                                style = Stroke(width = 10.dp.toPx())
                            )

                            val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
                            drawArc(
                                brush = Brush.sweepGradient(listOf(gold, emerald, goldSoft, gold)),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = Size(outerRadius * 2f, outerRadius * 2f),
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )

                            val innerR = outerRadius * 0.80f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        gold.copy(alpha = 0.24f),
                                        surfaceBg.copy(alpha = 0.94f)
                                    ),
                                    center = Offset(center.x, center.y - innerR * 0.22f),
                                    radius = innerR * 1.25f
                                ),
                                radius = innerR
                            )
                            drawCircle(
                                color = gold.copy(alpha = 0.42f),
                                radius = innerR,
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = currentCount.toString(),
                                style = MaterialTheme.typography.displayLarge,
                                color = noorColors.goldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.dhikr_of, targetCount),
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.dhikr_tap),
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.textSecondary.copy(alpha = 0.82f)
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
                                label = { Text("$target", style = MaterialTheme.typography.labelLarge) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.2f),
                                    selectedLabelColor = noorColors.goldPrimary
                                ),
                                modifier = Modifier.testTag("dhikr_target_$target")
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = noorColors.glassSurface,
                            border = BorderStroke(1.dp, noorColors.glassBorder)
                        ) {
                            IconButton(
                                onClick = onReset,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dhikr_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.dhikr_reset),
                                    tint = noorColors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Category Chips & Horizontal Presets
            item {
                Text(
                    text = stringResource(R.string.dhikr_change),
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
                            label = { Text(stringResource(R.string.dhikr_all)) }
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
                            label = { Text(category.titleArabic) }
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
                            LuminousPillBadge(text = preset.category.titleArabic)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = preset.textArabic,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.textPrimary,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.dhikr_target, preset.defaultTarget, preset.sourceArabic),
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Quick switch card into Floating Island tab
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
                            shape = CircleShape,
                            color = noorColors.goldPrimary.copy(alpha = 0.16f),
                            modifier = Modifier.size(42.dp)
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
                                text = stringResource(R.string.dhikr_island),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.dhikr_try_island),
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
