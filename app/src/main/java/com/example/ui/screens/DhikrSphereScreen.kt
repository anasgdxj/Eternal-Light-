package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.domain.model.DhikrPreset
import com.example.domain.model.DhikrCategory
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.RemindersBadgeButton
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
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
    onOpenReminders: () -> Unit,
    onOpenFloatingAthkar: () -> Unit,
    onTapDhikr: () -> Boolean,
    onReset: () -> Unit,
    onSelectPreset: (DhikrPreset) -> Unit,
    onSelectTarget: (Int) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf<DhikrCategory?>(null) }
    val visiblePresets = remember(selectedCategory) {
        selectedCategory?.let { category ->
            CuratedIslamicRepository.dhikrPresets.filter { preset ->
                preset.category == category || (category == DhikrCategory.MORNING_EVENING && preset.category in listOf(DhikrCategory.MORNING, DhikrCategory.EVENING))
            }
        } ?: CuratedIslamicRepository.dhikrPresets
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
    var framePulse by remember { mutableLongStateOf(0L) }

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

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ArabicSectionHeader(
                    title = "وَاحَةُ الذِّكْر",
                    subtitle = "تسبيح حيّ بموجات نورانية • المجموع: $lifetimeCount",
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AmbientSoundControlPill(
                                soundState = ambientSoundState,
                                onToggleMute = onToggleAmbientMute,
                                compact = true
                            )
                            RemindersBadgeButton(
                                activeCount = activeRemindersCount,
                                onClick = onOpenReminders
                            )
                        }
                    }
                )
            }

            // Active Dhikr Text & Source
            item {
                SanctuaryCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = activePreset.textArabic,
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = AmiriFontFamily),
                        color = noorColors.goldPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = activePreset.virtueArabic,
                        style = MaterialTheme.typography.bodyMedium,
                        color = noorColors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "المصدر: ${activePreset.sourceArabic}",
                        style = MaterialTheme.typography.labelMedium,
                        color = noorColors.emeraldAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Interactive Luminous Contemplation Sphere
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(260.dp)
                            .graphicsLayer {
                                scaleX = tapScale.value
                                scaleY = tapScale.value
                            }
                            .clip(CircleShape)
                            .semantics {
                                contentDescription = "كرة الذكر التفاعلية، العدد الحالي $currentCount من $targetCount"
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button
                            ) {
                                val completedCycle = onTapDhikr()
                                haptic.performHapticFeedback(
                                    if (completedCycle) HapticFeedbackType.LongPress
                                    else HapticFeedbackType.TextHandleMove
                                )
                                framePulse++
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

                            // Ambient halo
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        gold.copy(alpha = 0.28f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = minDim * 0.5f * ambientBreath
                                ),
                                radius = minDim * 0.5f * ambientBreath
                            )

                            // Multi-ripple expanding light waves on every touch
                            rippleSnapshot.forEach { progress ->
                                val alpha = (1f - progress) * 0.55f
                                val r = outerRadius * (0.70f + progress * 0.52f)
                                drawCircle(
                                    color = goldSoft.copy(alpha = alpha),
                                    radius = r,
                                    style = Stroke(width = (2.8f - 1.5f * progress).dp.toPx())
                                )
                            }

                            // Track ring
                            drawCircle(
                                color = trackColor,
                                radius = outerRadius,
                                style = Stroke(width = 10.dp.toPx())
                            )

                            // Progress arc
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

                            // Inner luminous sphere
                            val innerR = outerRadius * 0.80f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        gold.copy(alpha = 0.24f),
                                        surfaceBg.copy(alpha = 0.95f)
                                    ),
                                    center = Offset(center.x, center.y - innerR * 0.22f),
                                    radius = innerR * 1.25f
                                ),
                                radius = innerR
                            )
                            drawCircle(
                                color = gold.copy(alpha = 0.4f),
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
                                text = "من $targetCount",
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "اضغط للتسبيح",
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.textSecondary.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Target Chips + Reset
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
                                    contentDescription = "تصفير العداد",
                                    tint = noorColors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Preset Adhkar Selector
            item {
                Text(
                    text = "الأذكار المأثورة",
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
                            label = { Text("الكل") }
                        )
                    }
                    items(
                        listOf(DhikrCategory.MORNING, DhikrCategory.EVENING, DhikrCategory.TASBIH, DhikrCategory.ISTIGHFAR),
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
                                text = "الهدف: ${preset.defaultTarget} • ${preset.sourceArabic}",
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Shortcut to Floating Overlay Athkar (30 Dynamic Island Styles)
            item {
                SanctuaryCard(
                    highlighted = true,
                    onClick = onOpenFloatingAthkar,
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
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = null,
                                    tint = noorColors.goldPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الجزيرة العائمة للأذكار (٣٠ نمطاً)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = "أذكار مرنة تظهر فوق التطبيقات بأسلوب ديناميكي غير مزعج",
                                style = MaterialTheme.typography.bodySmall,
                                color = noorColors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "فتح واحة الأذكار العائمة",
                            tint = noorColors.goldPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(104.dp))
            }
        }
    }
}
