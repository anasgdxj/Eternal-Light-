package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.JournalEntryEntity
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.model.ReflectionMood
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.NoorCircularProgressRing
import com.example.ui.components.NoorSegmentedTabs
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import androidx.compose.ui.res.stringResource
import com.example.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JournalWirdScreen(
    completedWirdIds: Set<String>,
    activeDaysCount: Int,
    journalEntries: List<JournalEntryEntity>,
    khatmahTargetDays: Int = 30,
    completedKhatmahJuz: Set<Int> = emptySet(),
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit = {},
    onToggleWirdHabit: (String) -> Unit,
    onAddJournalReflection: (title: String, body: String, mood: ReflectionMood) -> Unit,
    onDeleteJournalEntry: (Long) -> Unit,
    onSelectKhatmahTargetDays: (Int) -> Unit = {},
    onToggleKhatmahJuz: (Int) -> Unit = {},
    onResetKhatmah: () -> Unit = {},
    onOpenQuranSurah: (Int) -> Unit = {},
    initialTab: Int = 0
) {
    val noorColors = LocalNoorColors.current
    val hijriToday = remember { PrayerTimeCalculator.formatHijriDateArabic() }
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, 1)
    }

    val tabs = remember {
        listOf(
            stringResource(R.string.journal_tab_wird) to Icons.Rounded.EditNote,
            stringResource(R.string.journal_tab_khatmah) to Icons.Rounded.AutoAwesome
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
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ArabicSectionHeader(
                title = stringResource(R.string.journal_title),
                subtitle = stringResource(R.string.journal_subtitle, hijriToday),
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
                        LuminousPillBadge(
                            text = stringResource(R.string.journal_days, activeDaysCount),
                            icon = Icons.Rounded.LocalFireDepartment
                        )
                    }
                }
            )

            NoorSegmentedTabs(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "journal_hub_tab"
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "journal_hub_content"
            ) { tab ->
                if (tab == 0) {
                    JournalAndWirdContent(
                        completedWirdIds = completedWirdIds,
                        activeDaysCount = activeDaysCount,
                        completedKhatmahCount = completedKhatmahJuz.size,
                        journalEntries = journalEntries,
                        onToggleWirdHabit = onToggleWirdHabit,
                        onAddJournalReflection = onAddJournalReflection,
                        onDeleteJournalEntry = onDeleteJournalEntry,
                        onOpenKhatmahTab = { selectedTab = 1 }
                    )
                } else {
                    KhatmahOrbitScreen(
                        targetDays = khatmahTargetDays,
                        completedJuz = completedKhatmahJuz,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = onToggleAmbientMute,
                        onSelectTargetDays = onSelectKhatmahTargetDays,
                        onToggleJuz = onToggleKhatmahJuz,
                        onResetKhatmah = onResetKhatmah,
                        onOpenQuranSurah = onOpenQuranSurah,
                        showHeader = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun JournalAndWirdContent(
    completedWirdIds: Set<String>,
    activeDaysCount: Int,
    completedKhatmahCount: Int,
    journalEntries: List<JournalEntryEntity>,
    onToggleWirdHabit: (String) -> Unit,
    onAddJournalReflection: (title: String, body: String, mood: ReflectionMood) -> Unit,
    onDeleteJournalEntry: (Long) -> Unit,
    onOpenKhatmahTab: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val templates = CuratedIslamicRepository.dailyWirdTemplates
    val completedCount = templates.count { completedWirdIds.contains(it.id) }
    val wirdProgress = if (templates.isNotEmpty()) completedCount.toFloat() / templates.size.toFloat() else 0f
    val streakProgress = (activeDaysCount.toFloat() / 30f).coerceIn(0.08f, 1f)
    val khatmahProgress = (completedKhatmahCount.toFloat() / 30f).coerceIn(0f, 1f)

    var showNewEntrySheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 3-Ring Progress Trio Summary Card
            item {
                SanctuaryCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NoorCircularProgressRing(
                                progress = wirdProgress,
                                size = 78.dp,
                                strokeWidth = 6.dp,
                                accentColor = noorColors.emeraldAccent,
                                secondaryColor = noorColors.goldPrimary
                            ) {
                                Text(
                                    text = "$completedCount/${templates.size}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.emeraldAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.journal_daily_wird),
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.textSecondary
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NoorCircularProgressRing(
                                progress = streakProgress,
                                size = 78.dp,
                                strokeWidth = 6.dp,
                                accentColor = noorColors.goldPrimary,
                                secondaryColor = noorColors.goldSoft
                            ) {
                                Text(
                                    text = "$activeDaysCount",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.goldPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.journal_streak),
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.textSecondary
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenKhatmahTab)
                                .padding(4.dp)
                        ) {
                            NoorCircularProgressRing(
                                progress = khatmahProgress,
                                size = 78.dp,
                                strokeWidth = 6.dp,
                                accentColor = noorColors.goldSoft,
                                secondaryColor = noorColors.emeraldAccent
                            ) {
                                Text(
                                    text = "$completedKhatmahCount/30",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.journal_khatmah),
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.goldPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        templates.forEach { habit ->
                            val done = completedWirdIds.contains(habit.id)
                            Surface(
                                onClick = { onToggleWirdHabit(habit.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (done) noorColors.emeraldSoftContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.background.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = 0.8.dp,
                                    color = if (done) noorColors.emeraldAccent.copy(alpha = 0.5f)
                                    else noorColors.subtleDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("wird_habit_${habit.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = stringResource(if (done) R.string.journal_complete else R.string.journal_incomplete),
                                        tint = if (done) noorColors.emeraldAccent else noorColors.textSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.titleArabic,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = noorColors.textPrimary
                                        )
                                        Text(
                                            text = habit.subtitleArabic,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = noorColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Journal Section Header + Add Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.journal_notes),
                        style = MaterialTheme.typography.titleLarge,
                        color = noorColors.textPrimary
                    )
                    Button(
                        onClick = { showNewEntrySheet = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = noorColors.goldPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_journal_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.journal_new_note), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (journalEntries.isEmpty()) {
                item {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.journal_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.journal_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(journalEntries, key = { _, e -> e.id }) { idx, entry ->
                    val mood = ReflectionMood.entries.firstOrNull { it.name == entry.moodKey }
                        ?: ReflectionMood.CONTEMPLATION

                    // Vertical Hijri Timeline Entry Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Timeline node & line
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(noorColors.goldPrimary)
                            )
                            if (idx < journalEntries.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(1.5.dp)
                                        .weight(1f)
                                        .padding(vertical = 4.dp)
                                        .background(noorColors.subtleDivider)
                                )
                            }
                        }

                        SanctuaryCard(
                            cornerRadius = 22.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("journal_entry_${entry.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LuminousPillBadge(text = mood.labelArabic)
                                    Text(
                                        text = entry.hijriDate,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = noorColors.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteJournalEntry(entry.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_journal_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.journal_delete),
                                        tint = noorColors.textSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.goldPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = entry.body,
                                style = MaterialTheme.typography.bodyLarge,
                                color = noorColors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewEntrySheet) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var selectedMood by remember { mutableStateOf(ReflectionMood.SERENITY) }

        ModalBottomSheet(
            onDismissRequest = { showNewEntrySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.journal_add_note),
                    style = MaterialTheme.typography.headlineMedium,
                    color = noorColors.textPrimary
                )

                Text(
                    text = stringResource(R.string.journal_mood),
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReflectionMood.entries.forEach { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = mood },
                            label = { Text(mood.labelArabic, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("mood_chip_${mood.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_title_input"),
                    label = { Text(stringResource(R.string.journal_note_title)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = noorColors.goldPrimary,
                        unfocusedBorderColor = noorColors.glassBorder
                    )
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .testTag("journal_body_input"),
                    label = { Text(stringResource(R.string.journal_note_body)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = noorColors.goldPrimary,
                        unfocusedBorderColor = noorColors.glassBorder
                    )
                )

                Button(
                    onClick = {
                        if (body.isNotBlank()) {
                            onAddJournalReflection(title, body, selectedMood)
                            showNewEntrySheet = false
                        }
                    },
                    enabled = body.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("save_journal_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.journal_save),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}
