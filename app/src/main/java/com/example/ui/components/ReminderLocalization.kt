package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerReminderOffset
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderTargetDestination

@Composable
internal fun ReminderKind.localizedReminderTitle(): String = stringResource(
    when (this) {
        ReminderKind.CUSTOM_PRAYER -> R.string.reminder_kind_custom_prayer
        ReminderKind.MORNING_ADHKAR -> R.string.reminder_kind_morning_adhkar
        ReminderKind.EVENING_ADHKAR -> R.string.reminder_kind_evening_adhkar
        ReminderKind.DAILY_WIRD -> R.string.reminder_kind_daily_wird
    }
)

@Composable
internal fun PrayerReminderOffset.localizedReminderLabel(): String = when (this) {
    PrayerReminderOffset.AT_TIME -> stringResource(R.string.reminder_offset_at_time)
    else -> stringResource(R.string.reminder_offset_before_adhan, minutesBefore)
}

@Composable
internal fun ReminderTargetDestination.localizedReminderLabel(): String = stringResource(
    when (this) {
        ReminderTargetDestination.PRAYER -> R.string.reminder_destination_prayer
        ReminderTargetDestination.MORNING_ADHKAR -> R.string.reminder_destination_morning_adhkar
        ReminderTargetDestination.EVENING_ADHKAR -> R.string.reminder_destination_evening_adhkar
        ReminderTargetDestination.QURAN -> R.string.reminder_destination_quran
        ReminderTargetDestination.DHIKR -> R.string.reminder_destination_dhikr
        ReminderTargetDestination.JOURNAL -> R.string.reminder_destination_journal
    }
)

@Composable
internal fun PrayerKey.localizedReminderLabel(): String = stringResource(
    when (this) {
        PrayerKey.FAJR -> R.string.reminder_prayer_fajr
        PrayerKey.SUNRISE -> R.string.reminder_prayer_sunrise
        PrayerKey.DHUHR -> R.string.reminder_prayer_dhuhr
        PrayerKey.ASR -> R.string.reminder_prayer_asr
        PrayerKey.MAGHRIB -> R.string.reminder_prayer_maghrib
        PrayerKey.ISHA -> R.string.reminder_prayer_isha
    }
)
