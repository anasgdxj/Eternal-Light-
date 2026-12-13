package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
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
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var selectedHour by remember(target) { mutableIntStateOf(target.hour24) }
    var selectedMinute by remember(target) { mutableIntStateOf(target.minute) }
    var pickerKey by remember(target) { mutableIntStateOf(0) }
    var customMessage by remember(target) { mutableStateOf(target.customMessage) }

    val quickPresets = remember(target.kind, prayerSchedule, isAr) {
        buildSunBasedQuickPresets(target.kind, prayerSchedule, isAr)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = if (isAr) {
                    "تخصيص ${strings.reminderKindTitle(target.kind)}"
                } else {
                    "Customize ${strings.reminderKindTitle(target.kind)}"
                },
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
                        text = if (isAr) "ضبط سريع حسب مواقيت اليوم" else "Quick Prayer-Based Presets",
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
                                label = { Text(preset.label) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
                                    selectedLabelColor = noorColors.goldPrimary
                                )
                            )
                        }
                    }
                }

                key(pickerKey) {
                    val pickerState = rememberTimePickerState(
                        initialHour = selectedHour,
                        initialMinute = selectedMinute,
                        is24Hour = false
                    )
                    LaunchedEffect(pickerState.hour, pickerState.minute) {
                        selectedHour = pickerState.hour
                        selectedMinute = pickerState.minute
                    }
                    TimeInput(state = pickerState)
                }

                OutlinedTextField(
                    value = customMessage,
                    onValueChange = { if (it.length <= 240) customMessage = it },
                    label = { Text(if (isAr) "نص الإشعار المخصص (اختياري)" else "Custom Message (optional)") },
                    placeholder = {
                        Text(
                            if (isAr) "مثال: حافظ على أذكار الصباح والمعوذات" else "e.g., Remember your morning Adhkar"
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("builtin_reminder_custom_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedHour, selectedMinute, customMessage.trim()) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = noorColors.goldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("confirm_time_picker")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = noorColors.textSecondary)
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
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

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
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = if (initial == null) {
                    if (isAr) "إضافة إشعار مخصص" else "New Custom Reminder"
                } else {
                    if (isAr) "تعديل الإشعار المخصص" else "Edit Custom Reminder"
                },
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
                    label = { Text(if (isAr) "عنوان الإشعار" else "Title") },
                    placeholder = {
                        Text(if (isAr) "مثال: صلاة الضحى / قراءة سورة الملك" else "e.g., Duha Prayer / Surah Al-Mulk")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_push_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { if (it.length <= 240) body = it },
                    label = { Text(if (isAr) "نص التنبيه" else "Message") },
                    placeholder = {
                        Text(if (isAr) "رسالة تظهر في الإشعار يومياً" else "Daily notification message")
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_push_body_input")
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isAr) "التوقيت اليومي الدقيق" else "Daily Time",
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.goldPrimary
                )
                TimeInput(state = pickerState)

                Text(
                    text = if (isAr) "الشاشة المفتوحة عند الضغط" else "Destination Screen",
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
                            label = { Text(strings.reminderDestLabel(dest)) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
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
                        titleArabic = title.trim().ifEmpty { strings.appName },
                        bodyArabic = body.trim().ifEmpty { "ألا بذكر الله تطمئن القلوب." },
                        hour24 = pickerState.hour,
                        minute = pickerState.minute,
                        enabled = initial?.enabled ?: true,
                        targetRoute = targetRoute
                    )
                    onSave(saved)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = noorColors.goldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("confirm_custom_push_reminder")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = noorColors.textSecondary)
            }
        }
    )
}

private data class QuickSunPreset(
    val label: String,
    val hour24: Int,
    val minute: Int
)

private fun buildSunBasedQuickPresets(
    kind: ReminderKind,
    schedule: PrayerSchedule?,
    isAr: Boolean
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
                add(QuickSunPreset(if (isAr) "بعد الفجر بـ ١٥ د" else "15m after Fajr", h, m))
            }
            shiftTime(PrayerKey.SUNRISE, 15)?.let { (h, m) ->
                add(QuickSunPreset(if (isAr) "بعد الشروق بـ ١٥ د" else "15m after Sunrise", h, m))
            }
        }
        ReminderKind.EVENING_ADHKAR -> buildList {
            shiftTime(PrayerKey.ASR, 15)?.let { (h, m) ->
                add(QuickSunPreset(if (isAr) "بعد العصر بـ ١٥ د" else "15m after Asr", h, m))
            }
            shiftTime(PrayerKey.MAGHRIB, -20)?.let { (h, m) ->
                add(QuickSunPreset(if (isAr) "قبل المغرب بـ ٢٠ د" else "20m before Maghrib", h, m))
            }
        }
        else -> emptyList()
    }
}
