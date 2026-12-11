package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.PrayerTimeCalculator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import kotlinx.coroutines.delay
import java.util.Calendar

object DeveloperDuaPreferences {
    private const val PREFS_NAME = "noor_developer_dua"
    private const val KEY_LAST_SHOWN_DATE = "last_shown_date"
    private const val KEY_DISMISSED_DATE = "dismissed_date"
    private const val KEY_AMEEN_COUNT = "ameen_count"
    private const val KEY_BANNER_ENABLED = "banner_enabled"

    val duaMessages: List<String> = listOf(
        "اللهم اغفر لأنس الشيخ وارحمه، وبارك له في عمره وعمله، واجعل هذا التطبيق صدقةً جاريةً ونوراً لا ينقطع.",
        "اللهم بارك لأنس الشيخ، واكتب له أجر كل آيةٍ تُتلى وذكرٍ يُردد وانتفاعٍ بهذه الواحة الإيمانية.",
        "اللهم ارزق أنس الشيخ التوفيق والإخلاص والقبول، ولا تحرمه أجر كل قلبٍ اطمأنّ بذكر الله هنا.",
        "اللهم اجعل نُور الأَبَد شاهداً لأنس الشيخ بالخير في الدنيا والآخرة، وبارك له في رزقه وأهله وعافيته."
    )

    fun messageForToday(): String {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR).coerceAtLeast(0)
        return duaMessages[dayOfYear % duaMessages.size]
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isBannerEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BANNER_ENABLED, true)

    fun setBannerEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BANNER_ENABLED, enabled).apply()
    }

    fun getAmeenCount(context: Context): Int =
        prefs(context).getInt(KEY_AMEEN_COUNT, 0).coerceAtLeast(0)

    fun shouldAutoShowToday(context: Context): Boolean {
        if (!isBannerEnabled(context)) return false
        val today = PrayerTimeCalculator.currentDateKey()
        val shared = prefs(context)
        val lastShown = shared.getString(KEY_LAST_SHOWN_DATE, null)
        val dismissed = shared.getString(KEY_DISMISSED_DATE, null)
        return lastShown != today && dismissed != today
    }

    fun markShownToday(context: Context) {
        val today = PrayerTimeCalculator.currentDateKey()
        prefs(context).edit().putString(KEY_LAST_SHOWN_DATE, today).apply()
    }

    fun dismissForToday(context: Context) {
        val today = PrayerTimeCalculator.currentDateKey()
        prefs(context).edit()
            .putString(KEY_LAST_SHOWN_DATE, today)
            .putString(KEY_DISMISSED_DATE, today)
            .apply()
    }

    fun recordAmeen(context: Context): Int {
        val shared = prefs(context)
        val next = (shared.getInt(KEY_AMEEN_COUNT, 0).coerceAtLeast(0)) + 1
        val today = PrayerTimeCalculator.currentDateKey()
        shared.edit()
            .putInt(KEY_AMEEN_COUNT, next)
            .putString(KEY_LAST_SHOWN_DATE, today)
            .putString(KEY_DISMISSED_DATE, today)
            .apply()
        return next
    }
}

@Composable
fun DeveloperDuaFloatingCard(
    message: String,
    onAmeenClick: () -> Unit,
    onDismissForToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val haptics = LocalHapticFeedback.current
    var saidAmeen by remember { mutableStateOf(false) }

    LaunchedEffect(saidAmeen) {
        if (saidAmeen) {
            delay(1450L)
            onAmeenClick()
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.45f)),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LuminousPillBadge(
                    text = stringResource(R.string.developer_dua_badge),
                    icon = Icons.Rounded.Favorite,
                    containerColor = noorColors.goldPrimary.copy(alpha = 0.14f),
                    contentColor = noorColors.goldPrimary
                )
                IconButton(
                    onClick = onDismissForToday,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("developer_dua_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.developer_dua_dismiss_content_desc),
                        tint = noorColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = AmiriFontFamily
                ),
                color = noorColors.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismissForToday,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.developer_dua_hide_today),
                        style = MaterialTheme.typography.labelMedium,
                        color = noorColors.textSecondary
                    )
                }

                AnimatedContent(
                    targetState = saidAmeen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "dua_ameen_state"
                ) { confirmed ->
                    if (confirmed) {
                        LuminousPillBadge(
                            text = stringResource(R.string.developer_dua_accepted),
                            containerColor = noorColors.emeraldAccent.copy(alpha = 0.18f),
                            contentColor = noorColors.emeraldAccent
                        )
                    } else {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                saidAmeen = true
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = noorColors.goldPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("developer_dua_ameen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.developer_dua_ameen),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeveloperDuaSettingsSection(
    bannerEnabled: Boolean,
    ameenCount: Int,
    onToggleBannerEnabled: (Boolean) -> Unit,
    onSayAmeen: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val haptics = LocalHapticFeedback.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = noorColors.goldPrimary.copy(alpha = 0.08f),
            border = BorderStroke(0.8.dp, noorColors.goldPrimary.copy(alpha = 0.30f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = DeveloperDuaPreferences.messageForToday(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AmiriFontFamily),
                    color = noorColors.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (ameenCount > 0) {
                            stringResource(R.string.developer_dua_count, ameenCount)
                        } else {
                            stringResource(R.string.developer_dua_encourage)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = noorColors.textSecondary
                    )
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSayAmeen()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = noorColors.goldPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_developer_dua_ameen_button")
                    ) {
                        Text(stringResource(R.string.developer_dua_ameen), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
            border = BorderStroke(0.8.dp, noorColors.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.developer_dua_settings_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.developer_dua_settings_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary
                    )
                }
                Switch(
                    checked = bannerEnabled,
                    onCheckedChange = onToggleBannerEnabled,
                    modifier = Modifier.testTag("settings_developer_dua_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                        checkedTrackColor = noorColors.emeraldAccent
                    )
                )
            }
        }
    }
}
