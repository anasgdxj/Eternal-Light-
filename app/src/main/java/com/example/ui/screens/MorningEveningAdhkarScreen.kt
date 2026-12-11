package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NavigateBefore
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.model.DhikrCategory
import com.example.domain.model.DhikrPreset
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.NoorCircularProgressRing
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import androidx.compose.ui.res.stringResource
import com.example.R

@Composable
fun MorningEveningAdhkarScreen(
    showHeader: Boolean = true,
    initialCategory: DhikrCategory? = null,
    onNavigateBack: (() -> Unit)? = null
) {
    val noorColors = LocalNoorColors.current
    val haptic = LocalHapticFeedback.current
    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }
    var selectedCategory by rememberSaveable {
        mutableStateOf(initialCategory ?: DhikrCategory.MORNING)
    }
    LaunchedEffect(initialCategory) {
        if (initialCategory != null) {
            selectedCategory = initialCategory
        }
    }
    var focusDeckMode by rememberSaveable { mutableStateOf(true) }
    var activeDeckIndex by rememberSaveable(selectedCategory) { mutableIntStateOf(0) }
    val completedInSession = remember(selectedCategory) { mutableStateMapOf<String, Int>() }

    val adhkar = remember(selectedCategory) {
        CuratedIslamicRepository.dhikrPresetsForCategory(selectedCategory)
    }
    val safeDeckIndex = activeDeckIndex.coerceIn(0, (adhkar.size - 1).coerceAtLeast(0))
    val completedCount = remember(adhkar, completedInSession.size, completedInSession.values.sum()) {
        adhkar.count { (completedInSession[it.id] ?: 0) >= it.defaultTarget }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (showHeader) Modifier.statusBarsPadding() else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = if (showHeader) 16.dp else 4.dp,
                end = 20.dp,
                bottom = 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (showHeader) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onNavigateBack != null) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("adhkar_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.adhkar_back),
                                    tint = noorColors.goldPrimary
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            ArabicSectionHeader(
                                title = "الأَذْكَارُ وَالأَدْعِيَةُ الْمَأْثُورَةُ",
                                subtitle = "الصباح، المساء، الصلاة، النوم، والأدعية الجامعة في بطاقات تركيز أو قائمة"
                            )
                        }
                    }
                }
            }

            // Category Switcher & Mode Toggle Row
            item {
                val categoryOptions = remember {
                    listOf(
                        Triple(DhikrCategory.MORNING, "morning_adhkar_tab", Icons.Rounded.WbSunny),
                        Triple(DhikrCategory.EVENING, "evening_adhkar_tab", Icons.Rounded.NightsStay),
                        Triple(DhikrCategory.PRAYER, "prayer_adhkar_tab", Icons.Rounded.Mosque),
                        Triple(DhikrCategory.SLEEP, "sleep_adhkar_tab", Icons.Rounded.Bedtime),
                        Triple(DhikrCategory.DUA, "dua_adhkar_tab", Icons.Rounded.VolunteerActivism)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categoryOptions, key = { it.first.name }) { (category, tag, icon) ->
                            val isSelected = selectedCategory == category
                            val accentColor = when (category) {
                                DhikrCategory.EVENING, DhikrCategory.SLEEP -> noorColors.emeraldAccent
                                else -> noorColors.goldPrimary
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategory = category
                                    activeDeckIndex = 0
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(category.titleArabic) },
                                modifier = Modifier.testTag(tag),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentColor.copy(alpha = 0.18f),
                                    selectedLabelColor = accentColor
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = selectedCategory.titleArabic,
                                style = MaterialTheme.typography.titleLarge,
                                color = noorColors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("adhkar_section_title")
                            )
                            Text(
                                text = stringResource(R.string.adhkar_completed, completedCount, adhkar.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = noorColors.emeraldAccent
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = focusDeckMode,
                                onClick = { focusDeckMode = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Style, null, modifier = Modifier.size(15.dp))
                                },
                                label = { Text(stringResource(R.string.adhkar_focus)) },
                                modifier = Modifier.testTag("adhkar_mode_focus")
                            )
                            FilterChip(
                                selected = !focusDeckMode,
                                onClick = { focusDeckMode = false },
                                leadingIcon = {
                                    Icon(Icons.Rounded.FormatListBulleted, null, modifier = Modifier.size(15.dp))
                                },
                                label = { Text(stringResource(R.string.adhkar_list)) },
                                modifier = Modifier.testTag("adhkar_mode_list")
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = {
                            if (adhkar.isEmpty()) 0f
                            else (completedCount.toFloat() / adhkar.size.toFloat()).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = noorColors.emeraldAccent,
                        trackColor = noorColors.subtleDivider,
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            if (focusDeckMode && adhkar.isNotEmpty()) {
                item {
                    val activePreset = adhkar[safeDeckIndex]
                    val currentTapCount = completedInSession[activePreset.id] ?: 0
                    val remaining = (activePreset.defaultTarget - currentTapCount).coerceAtLeast(0)
                    val isAllFinished = completedCount >= adhkar.size

                    AnimatedContent(
                        targetState = safeDeckIndex,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "adhkar_deck_card"
                    ) { idx ->
                        val preset = adhkar[idx]
                        val taps = completedInSession[preset.id] ?: 0
                        val left = (preset.defaultTarget - taps).coerceAtLeast(0)
                        val progress = (taps.toFloat() / preset.defaultTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

                        SanctuaryCard(
                            highlighted = left == 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("adhkar_focus_deck_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LuminousPillBadge(
                                    text = stringResource(R.string.adhkar_number, idx + 1, adhkar.size),
                                    icon = Icons.Rounded.AutoAwesome
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (safeDeckIndex > 0) activeDeckIndex = safeDeckIndex - 1
                                        },
                                        enabled = safeDeckIndex > 0,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NavigateNext,
                                            contentDescription = stringResource(R.string.adhkar_previous),
                                            tint = if (safeDeckIndex > 0) noorColors.textPrimary else noorColors.textSecondary.copy(alpha = 0.35f)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (safeDeckIndex < adhkar.lastIndex) activeDeckIndex = safeDeckIndex + 1
                                        },
                                        enabled = safeDeckIndex < adhkar.lastIndex,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NavigateBefore,
                                            contentDescription = stringResource(R.string.adhkar_next),
                                            tint = if (safeDeckIndex < adhkar.lastIndex) noorColors.textPrimary else noorColors.textSecondary.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = preset.textArabic,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = preset.virtueArabic,
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.adhkar_source, preset.sourceArabic),
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.emeraldAccent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = noorColors.glassSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (left == 0) noorColors.emeraldAccent else noorColors.goldPrimary.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            val next = (taps + 1).coerceAtMost(preset.defaultTarget)
                                            completedInSession[preset.id] = next
                                            if (next >= preset.defaultTarget) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (safeDeckIndex < adhkar.lastIndex) {
                                                    activeDeckIndex = safeDeckIndex + 1
                                                }
                                            } else {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                        .testTag("adhkar_focus_tap_button")
                                ) {
                                    NoorCircularProgressRing(
                                        progress = progress,
                                        size = 112.dp,
                                        strokeWidth = 7.dp,
                                        accentColor = if (left == 0) noorColors.emeraldAccent else noorColors.goldPrimary
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            if (left == 0) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = stringResource(R.string.adhkar_done),
                                                    tint = noorColors.emeraldAccent,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.adhkar_done),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = noorColors.emeraldAccent
                                                )
                                            } else {
                                                Text(
                                                    text = "$left",
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = noorColors.goldPrimary
                                                )
                                                Text(
                                                    text = stringResource(R.string.adhkar_of, preset.defaultTarget),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = noorColors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isAllFinished) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            completedInSession.clear()
                                            activeDeckIndex = 0
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.adhkar_restart))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                items(adhkar, key = { it.id }) { preset ->
                    val taps = completedInSession[preset.id] ?: 0
                    AdhkarReadingCard(
                        preset = preset,
                        currentTaps = taps,
                        onTapCount = {
                            val next = if (taps >= preset.defaultTarget) 0 else taps + 1
                            completedInSession[preset.id] = next
                            haptic.performHapticFeedback(
                                if (next >= preset.defaultTarget) HapticFeedbackType.LongPress
                                else HapticFeedbackType.TextHandleMove
                            )
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun AdhkarReadingCard(
    preset: DhikrPreset,
    currentTaps: Int,
    onTapCount: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val isDone = currentTaps >= preset.defaultTarget

    SanctuaryCard(
        highlighted = isDone,
        onClick = onTapCount,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reading_adhkar_${preset.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isDone) stringResource(R.string.adhkar_done) else stringResource(R.string.adhkar_tap_count, currentTaps, preset.defaultTarget),
                style = MaterialTheme.typography.labelMedium,
                color = if (isDone) noorColors.emeraldAccent else noorColors.textSecondary
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = (if (isDone) noorColors.emeraldAccent else noorColors.goldPrimary).copy(alpha = 0.14f)
            ) {
                Text(
                    text = "${preset.defaultTarget} ${stringResource(if (preset.defaultTarget == 1) R.string.adhkar_once else R.string.adhkar_many)}",
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDone) noorColors.emeraldAccent else noorColors.goldPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = preset.textArabic,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily),
            color = noorColors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = preset.virtueArabic,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = noorColors.textSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "المصدر: ${preset.sourceArabic}",
            style = MaterialTheme.typography.labelMedium,
            color = noorColors.emeraldAccent
        )
    }
}
