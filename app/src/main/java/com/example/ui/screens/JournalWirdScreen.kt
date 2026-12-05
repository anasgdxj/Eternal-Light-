package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.JournalEntryEntity
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.model.ReflectionMood
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JournalWirdScreen(
    completedWirdIds: Set<String>,
    activeDaysCount: Int,
    journalEntries: List<JournalEntryEntity>,
    onToggleWirdHabit: (String) -> Unit,
    onAddJournalReflection: (title: String, body: String, mood: ReflectionMood) -> Unit,
    onDeleteJournalEntry: (Long) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val templates = CuratedIslamicRepository.dailyWirdTemplates
    val completedCount = templates.count { completedWirdIds.contains(it.id) }
    val progress = if (templates.isNotEmpty()) completedCount.toFloat() / templates.size.toFloat() else 0f
    val hijriToday = remember { PrayerTimeCalculator.formatHijriDateArabic() }

    var showNewEntrySheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ArabicSectionHeader(
                    title = "دَفْتَرُ الأَثَرِ وَالوِرْد",
                    subtitle = "$hijriToday • محفوظ محلياً على جهازك",
                    trailing = {
                        LuminousPillBadge(
                            text = "أيام المواظبة: $activeDaysCount",
                            icon = Icons.Rounded.LocalFireDepartment
                        )
                    }
                )
            }

            // Daily Wird Progress Summary Card
            item {
                SanctuaryCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "وردك اليومي",
                            style = MaterialTheme.typography.titleLarge,
                            color = noorColors.textPrimary
                        )
                        LuminousPillBadge(
                            text = "$completedCount / ${templates.size} مكتمل",
                            containerColor = noorColors.emeraldAccent.copy(alpha = 0.16f),
                            contentColor = noorColors.emeraldAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = noorColors.emeraldAccent,
                        trackColor = noorColors.subtleDivider
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        templates.forEach { habit ->
                            val done = completedWirdIds.contains(habit.id)
                            Surface(
                                onClick = { onToggleWirdHabit(habit.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (done) noorColors.emeraldSoftContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.background.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    width = 0.85.dp,
                                    color = if (done) noorColors.emeraldAccent.copy(alpha = 0.5f)
                                    else noorColors.subtleDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("wird_habit_${habit.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (done) "مكتمل" else "غير مكتمل",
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
                        text = "خواطر التدبر والمحاسبة",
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
                        Text("خاطرة جديدة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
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
                                text = "دفتر خواطرك بانتظار أول أثر",
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "دوّن آيةً لامست قلبك، أو دعاءً، أو نعمةً تستحق الشكر اليوم.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(journalEntries, key = { it.id }) { entry ->
                    val mood = ReflectionMood.entries.firstOrNull { it.name == entry.moodKey }
                        ?: ReflectionMood.CONTEMPLATION
                    SanctuaryCard(
                        modifier = Modifier
                            .fillMaxWidth()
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
                                    contentDescription = "حذف الخاطرة",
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

            item { Spacer(modifier = Modifier.height(104.dp)) }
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
                    text = "تدوين خاطرة وأثر جديد",
                    style = MaterialTheme.typography.headlineMedium,
                    color = noorColors.textPrimary
                )

                Text(
                    text = "الحالة القلبية",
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
                    label = { Text("عنوان الخاطرة (اختياري)") },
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
                    label = { Text("اكتب تأملك أو دعاءك هنا...") },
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
                        text = "حفظ في دفتر الأثر",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}
