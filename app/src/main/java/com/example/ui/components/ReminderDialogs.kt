package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.CustomPushReminder
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderTargetDestination
import com.example.domain.model.ScheduledReminderConfig
import com.example.ui.theme.LocalNoorColors
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BuiltInReminderEditDialog(
    target: ScheduledReminderConfig,
    prayerSchedule: PrayerSchedule?,
    onDismiss: () -> Unit,
    onSave: (hour24: Int, minute: Int, customMessage: String) -> Unit
) {
    val noorColors = LocalNoorColors.current
    var selectedHour by remember(target) { mutableIntStateOf(target.hour24) }
    var selectedMinute by remember(target) { mutableIntStateOf(target.minute) }
    var pickerKey by remember(target) { mutableIntStateOf(0) }
    var customMessage by remember(target) { mutableStateOf(target.customMessage) }

    val quickPresets = remember(target.kind, prayerSchedule) {
        buildSunBasedQuickPresets(target.kind, prayerSchedule)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.reminder_customize_title, target.kind.localizedReminderTitle()),
                style = MaterialTheme.typography.titleLarge,
                color = noorColors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (quickPresets.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.reminder_quick_presets_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = noorColors.goldPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPresets.forEach { preset ->
                            FilterChip(
                                selected = selectedHour == preset.hour24 && selectedMinute == preset.minute,
                                onClick = {
                                    selectedHour = preset.hour24
                                    selectedMinute = preset.minute
                                    pickerKey++
                                },
                                label = { Text(stringResource(preset.labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.emeraldAccent.copy(alpha = 0.2f),
                                    selectedLabelColor = noorColors.emeraldAccent
                                )
                            )
                        }
                    }
                }

                androidx.compose.runtime.key(pickerKey) {
                    val pickerState = rememberTimePickerState(
                        initialHour = selectedHour,
                        initialMinute = selectedMinute,
                        is24Hour = false
                    )
                    androidx.compose.runtime.LaunchedEffect(pickerState.hour, pickerState.minute) {
                        selectedHour = pickerState.hour
                        selectedMinute = pickerState.minute
                    }
                    TimeInput(state = pickerState)
                }

                OutlinedTextField(
                    value = customMessage,
                    onValueChange = { if (it.length <= 240) customMessage = it },
                    label = { Text(stringResource(R.string.reminder_custom_message_label)) },
                    placeholder = { Text(stringResource(R.string.reminder_custom_message_hint)) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("builtin_reminder_custom_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedHour, selectedMinute, customMessage.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = noorColors.goldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("confirm_time_picker")
            ) {
                Text(stringResource(R.string.reminder_save_enable))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.reminder_cancel), color = noorColors.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomPushReminderEditorDialog(
    initial: CustomPushReminder?,
    onDismiss: () -> Unit,
    onSave: (CustomPushReminder) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val defaultPushTitle = stringResource(R.string.custom_push_default_title)
    var title by remember(initial) { mutableStateOf(initial?.titleArabic ?: "") }
    var body by remember(initial) { mutableStateOf(initial?.bodyArabic ?: "") }
    var targetRoute by remember(initial) {
        mutableStateOf(initial?.targetRoute ?: ReminderTargetDestination.DHIKR.route)
    }
    val pickerState = rememberTimePickerState(
        initialHour = initial?.hour24 ?: 9,
        initialMinute = initial?.minute ?: 0,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(if (initial == null) R.string.custom_push_add_title else R.string.custom_push_edit_title),
                style = MaterialTheme.typography.titleLarge,
                color = noorColors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text(stringResource(R.string.custom_push_title_label)) },
                    placeholder = { Text(stringResource(R.string.custom_push_title_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_push_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { if (it.length <= 240) body = it },
                    label = { Text(stringResource(R.string.custom_push_body_label)) },
                    placeholder = { Text(stringResource(R.string.custom_push_body_hint)) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_push_body_input")
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.custom_push_time_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.goldPrimary
                )
                TimeInput(state = pickerState)

                Text(
                    text = stringResource(R.string.custom_push_destination_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReminderTargetDestination.entries.forEach { dest ->
                        FilterChip(
                            selected = targetRoute == dest.route,
                            onClick = { targetRoute = dest.route },
                            label = { Text(dest.localizedReminderLabel()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = noorColors.goldPrimary
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = CustomPushReminder(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        titleArabic = title.trim().ifEmpty { defaultPushTitle },
                        bodyArabic = body.trim().ifEmpty { "ألا بذكر الله تطمئن القلوب." },
                        hour24 = pickerState.hour,
                        minute = pickerState.minute,
                        enabled = initial?.enabled ?: true,
                        targetRoute = targetRoute
                    )
                    onSave(saved)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = noorColors.goldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("confirm_custom_push_reminder")
            ) {
                Text(stringResource(R.string.custom_push_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.reminder_cancel), color = noorColors.textSecondary)
            }
        }
    )
}

private data class QuickSunPreset(
    val labelRes: Int,
    val hour24: Int,
    val minute: Int
)

private fun buildSunBasedQuickPresets(
    kind: ReminderKind,
    schedule: PrayerSchedule?
): List<QuickSunPreset> {
    if (schedule == null) return emptyList()
    val entries = schedule.entries
    fun shiftTime(key: PrayerKey, deltaMinutes: Int): Pair<Int, Int>? {
        val entry = entries.firstOrNull { it.key == key } ?: return null
        val total = ((entry.hour24 * 60 + entry.minute + deltaMinutes) % 1440 + 1440) % 1440
        return (total / 60) to (total % 60)
    }

    return when (kind) {
        ReminderKind.MORNING_ADHKAR -> buildList {
            shiftTime(PrayerKey.FAJR, 15)?.let { (h, m) ->
                add(QuickSunPreset(R.string.reminder_preset_after_fajr_15, h, m))
            }
            shiftTime(PrayerKey.SUNRISE, 15)?.let { (h, m) ->
                add(QuickSunPreset(R.string.reminder_preset_after_sunrise_15, h, m))
            }
        }
        ReminderKind.EVENING_ADHKAR -> buildList {
            shiftTime(PrayerKey.ASR, 15)?.let { (h, m) ->
                add(QuickSunPreset(R.string.reminder_preset_after_asr_15, h, m))
            }
            shiftTime(PrayerKey.MAGHRIB, -20)?.let { (h, m) ->
                add(QuickSunPreset(R.string.reminder_preset_before_maghrib_20, h, m))
            }
        }
        else -> emptyList()
    }
}
