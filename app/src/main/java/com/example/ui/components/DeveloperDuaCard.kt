package com.example.ui.components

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.engine.PrayerTimeCalculator
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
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
    val strings = LocalAppStrings.current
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
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, noorColors.glassBorder),
        tonalElevation = 0.dp,
        shadowElevation = 4.dp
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
                    text = if (strings.language == AppLanguage.AR) "دعاءٌ بظهر الغيب" else "Daily Dua",
                    icon = Icons.Rounded.Favorite,
                    containerColor = noorColors.goldPrimary.copy(alpha = 0.12f),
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
                        contentDescription = strings.close,
                        tint = noorColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily),
                    color = noorColors.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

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
                        text = if (strings.language == AppLanguage.AR) "إخفاء لليوم" else "Dismiss today",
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
                            text = if (strings.language == AppLanguage.AR) "تقبّل الله منكم" else "May Allah accept",
                            containerColor = noorColors.goldPrimary.copy(alpha = 0.14f),
                            contentColor = noorColors.goldPrimary
                        )
                    } else {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                saidAmeen = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = noorColors.goldPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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
                                text = strings.developerDuaAmeenCountPrefix,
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
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current

    Column(modifier = Modifier.fillMaxWidth()) {
        GroupedSwitchRow(
            title = strings.developerDuaBannerTitle,
            subtitle = if (ameenCount > 0) "${strings.developerDuaAmeenCountPrefix}: $ameenCount" else null,
            checked = bannerEnabled,
            onCheckedChange = onToggleBannerEnabled,
            switchTestTag = "settings_developer_dua_switch"
        )
        GroupedHairlineDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = DeveloperDuaPreferences.messageForToday(),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = AmiriFontFamily),
                    color = noorColors.textSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSayAmeen()
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = noorColors.goldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_developer_dua_ameen_button")
            ) {
                Text(
                    text = strings.developerDuaSayAmeen,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
