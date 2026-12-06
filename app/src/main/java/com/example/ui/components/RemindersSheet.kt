package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerReminderOffset
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderSettingsState
import com.example.domain.model.ScheduledReminderConfig
import com.example.domain.notifications.NoorNotificationHelper
import com.example.ui.theme.LocalNoorColors
import java.util.Locale

@Composable
fun RemindersBadgeButton(
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val hasActive = activeCount > 0
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("open_reminders_button"),
        shape = CircleShape,
        color = if (hasActive) noorColors.goldPrimary.copy(alpha = 0.16f) else noorColors.glassSurface,
        border = BorderStroke(
            1.dp,
            if (hasActive) noorColors.goldPrimary.copy(alpha = 0.55f) else noorColors.glassBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
                Icon(
                    imageVector = if (hasActive) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = "التنبيهات والتذكيرات المجدولة",
                    tint = if (hasActive) noorColors.goldPrimary else noorColors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            Text(
                text = if (hasActive) "التنبيهات ($activeCount)" else "التنبيهات",
                style = MaterialTheme.typography.labelLarge,
                color = if (hasActive) noorColors.goldPrimary else noorColors.textPrimary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RemindersBottomSheet(
    reminderSettings: ReminderSettingsState,
    cityNameArabic: String,
    onDismiss: () -> Unit,
    onSetCustomReminder: (kind: ReminderKind, enabled: Boolean, hour24: Int, minute: Int) -> Unit,
    onToggleAutoPrayer: (PrayerKey) -> Unit,
    onSelectPrayerOffset: (PrayerReminderOffset) -> Unit,
    onSendTestNotification: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(NoorNotificationHelper.hasNotificationPermission(context))
    }
    var canShowHeadsUp by remember {
        mutableStateOf(NoorNotificationHelper.canShowHeadsUp(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = NoorNotificationHelper.hasNotificationPermission(context)
                canShowHeadsUp = NoorNotificationHelper.canShowHeadsUp(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var pendingActionAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    var editingConfig by remember { mutableStateOf<ScheduledReminderConfig?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            NoorNotificationHelper.ensureChannel(context)
            canShowHeadsUp = NoorNotificationHelper.canShowHeadsUp(context)
            pendingActionAfterPermission?.invoke()
        }
        pendingActionAfterPermission = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (hasPermission || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            action()
        } else {
            pendingActionAfterPermission = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val autoPrayers = remember {
        listOf(
            PrayerKey.FAJR,
            PrayerKey.DHUHR,
            PrayerKey.ASR,
            PrayerKey.MAGHRIB,
            PrayerKey.ISHA
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "التنبيهات والتذكيرات اليومية",
                        style = MaterialTheme.typography.headlineMedium,
                        color = noorColors.textPrimary
                    )
                    Text(
                        text = "جدولة يومية للصلاة والأذكار بأوقات محددة من اختيارك",
                        style = MaterialTheme.typography.bodyMedium,
                        color = noorColors.textSecondary
                    )
                }
                LuminousPillBadge(text = "${reminderSettings.activeCount} مفعّل")
            }

            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = noorColors.goldPrimary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إذن الإشعارات مطلوب",
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.goldPrimary
                            )
                            Text(
                                text = "اسمح بالإشعارات لتصلك تذكيرات الصلاة والأذكار في موعدها.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = noorColors.goldPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("grant_notification_permission_button")
                        ) {
                            Text("تفعيل", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Custom Time Reminders Section
            Text(
                text = "تذكيرات بأوقات مخصصة يومياً",
                style = MaterialTheme.typography.titleLarge,
                color = noorColors.textPrimary
            )

            reminderSettings.customConfigs().forEach { config ->
                SanctuaryCard(
                    highlighted = config.enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_reminder_card_${config.kind.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = config.kind.titleArabic,
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = noorColors.goldPrimary.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, noorColors.goldPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { editingConfig = config }
                                    .testTag("pick_time_${config.kind.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = "تعديل الوقت",
                                        tint = noorColors.goldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = formatTime12hArabic(config.hour24, config.minute),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = noorColors.goldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Switch(
                            checked = config.enabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    runWithNotificationPermission {
                                        onSetCustomReminder(config.kind, true, config.hour24, config.minute)
                                    }
                                } else {
                                    onSetCustomReminder(config.kind, false, config.hour24, config.minute)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("switch_reminder_${config.kind.id}")
                        )
                    }
                }
            }

            // Automatic 5 Daily Prayers Reminders
            SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "تنبيهات الصلوات الخمس ($cityNameArabic)",
                    style = MaterialTheme.typography.titleLarge,
                    color = noorColors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "تتحدث تلقائياً حسب مواقيت مدينتك وطريقة الحساب المختارة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = noorColors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    autoPrayers.forEach { key ->
                        val enabled = reminderSettings.enabledAutoPrayers.contains(key)
                        FilterChip(
                            selected = enabled,
                            onClick = {
                                if (!enabled) {
                                    runWithNotificationPermission { onToggleAutoPrayer(key) }
                                } else {
                                    onToggleAutoPrayer(key)
                                }
                            },
                            label = { Text(key.nameArabic, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.emeraldAccent.copy(alpha = 0.2f),
                                selectedLabelColor = noorColors.emeraldAccent
                            ),
                            modifier = Modifier.testTag("auto_prayer_chip_${key.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "توقيت التنبيه",
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrayerReminderOffset.entries.forEach { offset ->
                        FilterChip(
                            selected = reminderSettings.prayerOffset == offset,
                            onClick = { onSelectPrayerOffset(offset) },
                            label = { Text(offset.labelArabic, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("prayer_offset_${offset.name}")
                        )
                    }
                }
            }

            if (hasPermission && !canShowHeadsUp) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = noorColors.goldPrimary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "الإشعارات مسموحة، لكن ظهورها المنبثق قد يكون معطلاً من إعدادات Android أو قناة التذكيرات.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = noorColors.textPrimary
                    )
                }
            }

            OutlinedButton(
                onClick = { NoorNotificationHelper.openReminderNotificationSettings(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("notification_display_settings_button"),
                shape = CircleShape,
                border = BorderStroke(1.dp, noorColors.glassBorder)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = noorColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "إعدادات ظهور الإشعارات",
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.textPrimary
                )
            }

            // Test Notification Action
            OutlinedButton(
                onClick = {
                    runWithNotificationPermission {
                        onSendTestNotification()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("test_notification_button"),
                shape = CircleShape,
                border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                    tint = noorColors.goldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تجربة إشعار الآن",
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.goldPrimary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (editingConfig != null) {
        val target = editingConfig!!
        val pickerState = rememberTimePickerState(
            initialHour = target.hour24,
            initialMinute = target.minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { editingConfig = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "اختيار وقت ${target.kind.titleArabic}",
                    style = MaterialTheme.typography.titleLarge,
                    color = noorColors.textPrimary
                )
            },
            text = {
                TimePicker(state = pickerState)
            },
            confirmButton = {
                Button(
                    onClick = {
                        runWithNotificationPermission {
                            onSetCustomReminder(
                                target.kind,
                                true,
                                pickerState.hour,
                                pickerState.minute
                            )
                        }
                        editingConfig = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("confirm_time_picker")
                ) {
                    Text("حفظ وتفعيل")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingConfig = null }) {
                    Text("إلغاء", color = noorColors.textSecondary)
                }
            }
        )
    }
}

private fun formatTime12hArabic(hour24: Int, minute: Int): String {
    val period = if (hour24 < 12) "ص" else "م"
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%02d:%02d %s", h12, minute, period)
}
