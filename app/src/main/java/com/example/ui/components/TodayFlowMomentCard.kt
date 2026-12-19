package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PrayerSchedule
import com.example.ui.icons.NoorIcons
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.screens.SanctuaryIntentRoute
import com.example.ui.theme.LocalNoorColors
import java.util.Calendar

private data class TodayFlowMoment(
    val badge: String,
    val title: String,
    val body: String,
    val ctaLabel: String,
    val icon: ImageVector,
    val targetRoute: SanctuaryIntentRoute
)

/**
 * Contextual "Today Flow" card that adapts automatically to the current prayer interval & hour
 * rather than showing a static museum of icons.
 */
@Composable
fun TodayFlowMomentCard(
    prayerSchedule: PrayerSchedule,
    completedWirdCount: Int,
    totalWirdCount: Int,
    onNavigateIntent: (SanctuaryIntentRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val nextPrayerName = prayerSchedule.nextPrayer?.key?.let { strings.prayerName(it) }.orEmpty()

    val moment = remember(hour, prayerSchedule.intervalProgress, nextPrayerName, completedWirdCount, isAr) {
        when {
            hour in 0..4 -> TodayFlowMoment(
                badge = if (isAr) "لحظتك الآن • الثلث الأخير" else "Moment • Last Third",
                title = if (isAr) "خلوة السحر والاستغفار" else "Pre-Dawn Stillness",
                body = if (isAr) {
                    "وقت السكون والإجابة؛ افتح محراب الخشوع لجلسة تنفس وتدبر هادئة قبل الفجر."
                } else {
                    "Quiet hours before Fajr. Enter Mihrab Focus for calm reflection."
                },
                ctaLabel = if (isAr) "دخول المحراب" else "Enter Mihrab",
                icon = NoorIcons.MihrabSanctuary,
                targetRoute = SanctuaryIntentRoute.MIHRAB
            )
            prayerSchedule.intervalProgress >= 0.84f && nextPrayerName.isNotBlank() -> TodayFlowMoment(
                badge = if (isAr) "اقترب الأذان" else "Prayer Approaching",
                title = if (isAr) "استعدّ لصلاة $nextPrayerName" else "Prepare for $nextPrayerName",
                body = if (isAr) {
                    "باقي وقت يسير على $nextPrayerName؛ هيّئ قلبك للوضوء والخشوع وتفقد القبلة."
                } else {
                    "Only a short window remains before $nextPrayerName."
                },
                ctaLabel = if (isAr) "المواقيت والقبلة" else "Prayer & Qibla",
                icon = NoorIcons.QiblaCompass,
                targetRoute = SanctuaryIntentRoute.PRAYER
            )
            hour in 5..10 -> TodayFlowMoment(
                badge = if (isAr) "لحظتك الآن • البكور" else "Moment • Morning",
                title = if (isAr) "تحصين الصباح والورد" else "Morning Adhkar & Wird",
                body = if (isAr) {
                    "ابدأ يومك بأذكار الصباح (${completedWirdCount}/${totalWirdCount} من وردك اليومي)."
                } else {
                    "Begin your day with Morning Adhkar ($completedWirdCount/$totalWirdCount completed)."
                },
                ctaLabel = if (isAr) "أذكار الصباح" else "Open Adhkar",
                icon = NoorIcons.AdhkarSunrise,
                targetRoute = SanctuaryIntentRoute.ADHKAR
            )
            hour in 15..18 -> TodayFlowMoment(
                badge = if (isAr) "لحظتك الآن • الأصيل" else "Moment • Afternoon",
                title = if (isAr) "أذكار المساء وحفظ البصر" else "Evening Adhkar & Gaze Shield",
                body = if (isAr) {
                    "احفظ قلبك بأذكار المساء وفعّل درع التغبيش الذكي أثناء تصفح الفيديو."
                } else {
                    "Read Evening Adhkar or enable Smart Blur Shield while browsing."
                },
                ctaLabel = if (isAr) "تفعيل الدرع" else "Open Shield",
                icon = NoorIcons.BlurShield,
                targetRoute = SanctuaryIntentRoute.BLUR_SHIELD
            )
            else -> TodayFlowMoment(
                badge = if (isAr) "لحظتك الآن • السكينة" else "Moment • Stillness",
                title = if (isAr) "تلاوة مطمئنة وذكر" else "Calm Recitation & Dhikr",
                body = if (isAr) {
                    "خصّص دقائق هادئة لقراءة وردك من المصحف الشريف واستحضار الطمأنينة."
                } else {
                    "Dedicate a few peaceful minutes to Quran recitation and reflection."
                },
                ctaLabel = if (isAr) "فتح المصحف" else "Open Mushaf",
                icon = NoorIcons.MushafOpen,
                targetRoute = SanctuaryIntentRoute.QURAN
            )
        }
    }

    NoorQuietCard(
        cornerRadius = 16.dp,
        contentPadding = 16.dp,
        containerColor = noorColors.emeraldSoftContainer.copy(alpha = if (noorColors.isSacredNight) 0.78f else 0.92f),
        borderColor = noorColors.emeraldAccent.copy(alpha = 0.30f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("portal_today_flow_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = noorColors.emeraldAccent.copy(alpha = 0.16f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = moment.icon,
                        contentDescription = null,
                        tint = noorColors.emeraldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = moment.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.emeraldAccent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = moment.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = moment.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onNavigateIntent(moment.targetRoute) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = moment.ctaLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
