package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.analytics.NoorTelemetry
import com.example.domain.notifications.NoorNotificationHelper
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorAlAbadTheme
import com.example.ui.theme.NoorLightingMode

class TvLauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NoorTelemetry.initialize(applicationContext)
        NoorTelemetry.logAction("tv_launcher_opened", "smart_tv")
        setContent {
            NoorAlAbadTheme(lightingMode = NoorLightingMode.SACRED_NIGHT) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TvLauncherScreen { route ->
                        startActivity(Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE, route)
                        })
                    }
                }
            }
        }
    }
}

private data class TvDestination(
    val title: String,
    val description: String,
    val route: String,
    val symbol: String
)

@Composable
private fun TvLauncherScreen(onOpen: (String) -> Unit) {
    val noorColors = LocalNoorColors.current
    val destinations = remember {
        listOf(
            TvDestination("القرآن الكريم", "المصحف والتلاوة والتفسير", "quran", "۞"),
            TvDestination("أذكار الصباح والمساء", "الأذكار اليومية المأثورة", "adhkar", "☾"),
            TvDestination("المسبحة والأذكار", "التسبيح والاستغفار", "dhikr", "✧"),
            TvDestination("مواقيت الصلاة والقبلة", "مواقيت الصلاة واتجاه القبلة", "prayer", "◉"),
            TvDestination("المعرفة الإسلامية", "الأحاديث والآداب والمراجع", "knowledge", "✦"),
            TvDestination("الورد اليومي", "متابعة عاداتك التعبدية", "journal", "▤")
        )
    }
    val firstFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { firstFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        noorColors.skyTop,
                        noorColors.skyHorizon,
                        noorColors.skyTop
                    )
                )
            )
            .padding(horizontal = 64.dp, vertical = 42.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "نُور الأَبَد",
                style = MaterialTheme.typography.displayMedium,
                color = noorColors.goldPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "واحة السكينة والذِّكر والتدبّر",
                style = MaterialTheme.typography.titleMedium,
                color = noorColors.textPrimary
            )
            Spacer(Modifier.height(34.dp))
            Text(
                text = "اختر وجهتك باستخدام أزرار الاتجاهات ثم اضغط اختيار",
                style = MaterialTheme.typography.bodyMedium,
                color = noorColors.textSecondary
            )
            Spacer(Modifier.height(22.dp))

            val rows = destinations.chunked(3)
            rows.forEachIndexed { rowIndex, rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    rowItems.forEachIndexed { columnIndex, destination ->
                        val isFirst = rowIndex == 0 && columnIndex == 0
                        TvDestinationCard(
                            destination = destination,
                            modifier = Modifier.weight(1f).height(142.dp).then(
                                if (isFirst) Modifier.focusRequester(firstFocusRequester) else Modifier
                            ),
                            onClick = { onOpen(destination.route) }
                        )
                    }
                }
                if (rowIndex != rows.lastIndex) Spacer(Modifier.height(18.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "استخدم زر الرجوع في جهاز التحكم للعودة إلى هذه القائمة",
                style = MaterialTheme.typography.bodySmall,
                color = noorColors.textSecondary.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
private fun TvDestinationCard(
    destination: TvDestination,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(if (focused) noorColors.emeraldSoftContainer else noorColors.glassSurface)
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) noorColors.goldPrimary else noorColors.glassBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = destination.symbol,
            color = noorColors.goldSoft,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = destination.title,
            style = MaterialTheme.typography.titleLarge,
            color = noorColors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = destination.description,
            style = MaterialTheme.typography.bodySmall,
            color = noorColors.textSecondary
        )
    }
}
