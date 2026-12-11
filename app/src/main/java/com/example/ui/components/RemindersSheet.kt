package com.example.ui.components

import android.content.Context
import androidx.compose.ui.res.stringResource
import com.example.R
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
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.CustomPushReminder
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerReminderOffset
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderSettingsState
import com.example.domain.model.ReminderTargetDestination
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
                contentDescription = stringResource(R.string.reminders_button_accessibility),
                tint = if (hasActive) noorColors.goldPrimary else noorColors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (hasActive) stringResource(R.string.reminders_button_count, activeCount) else stringResource(R.string.reminders_button_title),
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
    prayerSchedule: PrayerSchedule? = null,
    onDismiss: () -> Unit,
    onSetCustomReminder: (kind: ReminderKind, enabled: Boolean, hour24: Int, minute: Int, customMessage: String?) -> Unit,
    onToggleAutoPrayer: (PrayerKey) -> Unit,
    onSelectPrayerOffset: (PrayerReminderOffset) -> Unit,
    onSendTestNotification: () -> Unit,
    onUpsertCustomPushReminder: (CustomPushReminder) -> Unit = {},
    onToggleCustomPushReminder: (String) -> Unit = {},
    onDeleteCustomPushReminder: (String) -> Unit = {},
    onExactAlarmPermissionGranted: () -> Unit = {}
) {
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(NoorNotificationHelper.hasNotificationPermission(context))
    }
    var canShowHeadsUp by remember {
        mutableStateOf(NoorNotificationHelper.canShowHeadsUp(context))
    }
    var canScheduleExactAlarms by remember {
        mutableStateOf(NoorNotificationHelper.canScheduleExactAlarms(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = NoorNotificationHelper.hasNotificationPermission(context)
                canShowHeadsUp = NoorNotificationHelper.canShowHeadsUp(context)
                val nowExact = NoorNotificationHelper.canScheduleExactAlarms(context)
                if (!canScheduleExactAlarms && nowExact) {
                    onExactAlarmPermissionGranted()
                }
                canScheduleExactAlarms = nowExact
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var pendingActionAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    var editingConfig by remember { mutableStateOf<ScheduledReminderConfig?>(null) }
    var showCustomPushDialog by remember { mutableStateOf(false) }
    var editingCustomPush by remember { mutableStateOf<CustomPushReminder?>(null) }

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
                .heightIn(max = 680.dp)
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
                        text = stringResource(R.string.reminders_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = noorColors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.reminders_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                LuminousPillBadge(text = stringResource(R.string.reminders_active_count, reminderSettings.activeCount))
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
                                text = stringResource(R.string.reminders_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.goldPrimary
                            )
                            Text(
                                text = stringResource(R.string.reminders_permission_message),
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
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("grant_notification_permission_button")
                        ) {
                            Text(stringResource(R.string.reminders_enable), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Exact Alarm precision card (Android 12+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (canScheduleExactAlarms) {
                        noorColors.emeraldSoftContainer.copy(alpha = 0.48f)
                    } else {
                        noorColors.goldPrimary.copy(alpha = 0.12f)
                    },
                    border = BorderStroke(
                        0.9.dp,
                        if (canScheduleExactAlarms) {
                            noorColors.emeraldAccent.copy(alpha = 0.42f)
                        } else {
                            noorColors.goldPrimary.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AlarmOn,
                                contentDescription = stringResource(R.string.reminders_exact_alarm_accessibility),
                                tint = if (canScheduleExactAlarms) noorColors.emeraldAccent else noorColors.goldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = if (canScheduleExactAlarms) {
                                        stringResource(R.string.reminders_exact_alarm_enabled_title)
                                    } else {
                                        stringResource(R.string.reminders_exact_alarm_required_title)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (canScheduleExactAlarms) noorColors.emeraldAccent else noorColors.textPrimary
                                )
                                Text(
                                    text = if (canScheduleExactAlarms) {
                                        stringResource(R.string.reminders_exact_alarm_enabled_message)
                                    } else {
                                        stringResource(R.string.reminders_exact_alarm_required_message)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.textSecondary
                                )
                            }
                        }
                        if (!canScheduleExactAlarms) {
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { NoorNotificationHelper.openExactAlarmSettings(context) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("grant_exact_alarm_permission_button")
                            ) {
                                Text(stringResource(R.string.reminders_allow))
                            }
                        }
                    }
                }
            }

            // Automatic 5 Daily Prayers Reminders
            SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.reminders_city_prayers_title, cityNameArabic),
                    style = MaterialTheme.typography.titleLarge,
                    color = noorColors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.reminders_city_prayers_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    autoPrayers.forEach { key ->
                        val enabled = reminderSettings.enabledAutoPrayers.contains(key)
                        val exactClock = prayerSchedule?.entries
                            ?.firstOrNull { it.key == key }
                            ?.formattedTime
                        val prayerLabel = key.localizedReminderLabel()
                        val chipLabel = if (exactClock != null) {
                            stringResource(R.string.reminders_prayer_chip_time, prayerLabel, exactClock)
                        } else {
                            prayerLabel
                        }
                        FilterChip(
                            selected = enabled,
                            onClick = {
                                if (!enabled) {
                                    runWithNotificationPermission { onToggleAutoPrayer(key) }
                                } else {
                                    onToggleAutoPrayer(key)
                                }
                            },
                            label = { Text(chipLabel, style = MaterialTheme.typography.labelLarge) },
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
                    text = stringResource(R.string.reminders_before_adhan),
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
                            label = { Text(offset.localizedReminderLabel(), style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("prayer_offset_${offset.name}")
                        )
                    }
                }
            }

            // Built-in Morning / Evening Adhkar & Daily Reminders with customizable copy
            Text(
                text = stringResource(R.string.reminders_daily_adhkar_title),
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
                                text = config.kind.localizedReminderTitle(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            if (config.customMessage.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "«${config.customMessage}»",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.emeraldAccent,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                                        contentDescription = stringResource(R.string.reminders_edit_time_accessibility),
                                        tint = noorColors.goldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.reminders_customize_time, formatLocalizedTime(context, config.hour24, config.minute)),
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
                                        onSetCustomReminder(
                                            config.kind,
                                            true,
                                            config.hour24,
                                            config.minute,
                                            config.customMessage
                                        )
                                    }
                                } else {
                                    onSetCustomReminder(
                                        config.kind,
                                        false,
                                        config.hour24,
                                        config.minute,
                                        config.customMessage
                                    )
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

            // Custom Push Notifications Builder
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.reminders_custom_push_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = noorColors.textPrimary
                )
                OutlinedButton(
                    onClick = {
                        editingCustomPush = null
                        showCustomPushDialog = true
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, noorColors.emeraldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_custom_push_reminder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAlert,
                        contentDescription = null,
                        tint = noorColors.emeraldAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.reminders_add_custom), color = noorColors.emeraldAccent)
                }
            }

            if (reminderSettings.customPushReminders.isEmpty()) {
                SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.reminders_custom_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary
                    )
                }
            } else {
                reminderSettings.customPushReminders.forEach { item ->
                    val destLabel = ReminderTargetDestination.fromRoute(item.targetRoute).localizedReminderLabel()
                    SanctuaryCard(
                        highlighted = item.enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_push_card_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.titleArabic,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.textPrimary
                                )
                                Text(
                                    text = item.bodyArabic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.reminders_custom_push_meta, formatLocalizedTime(context, item.hour24, item.minute), destLabel),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = noorColors.goldPrimary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        editingCustomPush = item
                                        showCustomPushDialog = true
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.reminders_edit_custom_accessibility),
                                        tint = noorColors.goldPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCustomPushReminder(item.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.reminders_delete_custom_accessibility),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                                Switch(
                                    checked = item.enabled,
                                    onCheckedChange = {
                                        if (!item.enabled) {
                                            runWithNotificationPermission { onToggleCustomPushReminder(item.id) }
                                        } else {
                                            onToggleCustomPushReminder(item.id)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                                        checkedTrackColor = noorColors.emeraldAccent
                                    )
                                )
                            }
                        }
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
                        text = stringResource(R.string.reminders_heads_up_hint),
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = noorColors.textPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        runWithNotificationPermission { onSendTestNotification() }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("test_notification_button"),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = noorColors.goldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.reminders_test_now),
                        style = MaterialTheme.typography.labelLarge,
                        color = noorColors.goldPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { NoorNotificationHelper.openReminderNotificationSettings(context) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("notification_display_settings_button"),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, noorColors.glassBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = noorColors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.reminders_channels),
                        style = MaterialTheme.typography.labelLarge,
                        color = noorColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    editingConfig?.let { target ->
        BuiltInReminderEditDialog(
            target = target,
            prayerSchedule = prayerSchedule,
            onDismiss = { editingConfig = null },
            onSave = { hour, minute, customMsg ->
                runWithNotificationPermission {
                    onSetCustomReminder(target.kind, true, hour, minute, customMsg)
                }
                editingConfig = null
            }
        )
    }

    if (showCustomPushDialog) {
        CustomPushReminderEditorDialog(
            initial = editingCustomPush,
            onDismiss = { showCustomPushDialog = false },
            onSave = { reminder ->
                runWithNotificationPermission {
                    onUpsertCustomPushReminder(reminder)
                }
                showCustomPushDialog = false
            }
        )
    }
}

private fun formatLocalizedTime(context: Context, hour24: Int, minute: Int): String {
    val period = context.getString(if (hour24 < 12) R.string.time_period_am else R.string.time_period_pm)
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(context.resources.configuration.locales[0], "%02d:%02d %s", h12, minute, period)
}
