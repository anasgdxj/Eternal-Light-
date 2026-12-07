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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.analytics.NoorTelemetry
import com.example.domain.notifications.NoorNotificationHelper

class TvLauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NoorTelemetry.initialize(applicationContext)
        NoorTelemetry.logAction("tv_launcher_opened", "smart_tv")
        setContent {
            TvLauncherScreen { route ->
                startActivity(Intent(this, MainActivity::class.java).apply {
                    putExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE, route)
                })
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
            .background(Brush.linearGradient(listOf(Color(0xFF0C1712), Color(0xFF182B20), Color(0xFF0C1712))))
            .padding(horizontal = 64.dp, vertical = 42.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            androidx.compose.material3.Text("نُور الأَبَد", color = Color(0xFFF0D8A8), fontSize = 38.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.Text("واحة السكينة والذِّكر والتدبّر", color = Color(0xFFD8E0D8), fontSize = 19.sp)
            Spacer(Modifier.height(34.dp))
            androidx.compose.material3.Text("اختر وجهتك باستخدام أزرار الاتجاهات ثم اضغط اختيار", color = Color(0xFFB8C7BA), fontSize = 15.sp)
            Spacer(Modifier.height(22.dp))

            destinations.chunked(3).forEachIndexed { rowIndex, rowItems ->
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
                if (rowIndex != destinations.chunked(3).lastIndex) Spacer(Modifier.height(18.dp))
            }
            Spacer(Modifier.height(24.dp))
            androidx.compose.material3.Text("استخدم زر الرجوع في جهاز التحكم للعودة إلى هذه القائمة", color = Color(0xFF84988A), fontSize = 13.sp)
        }
    }
}

@Composable
private fun TvDestinationCard(
    destination: TvDestination,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(if (focused) Color(0xFF345846) else Color(0xFF1B2D23))
            .border(if (focused) 3.dp else 1.dp, if (focused) Color(0xFFE5C78F) else Color(0xFF405548), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.Center
    ) {
        androidx.compose.material3.Text(destination.symbol, color = Color(0xFFE8D1A4), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        androidx.compose.material3.Text(destination.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 27.sp)
        Spacer(Modifier.height(3.dp))
        androidx.compose.material3.Text(destination.description, color = Color(0xFFCAD6CC), fontSize = 12.sp, lineHeight = 18.sp)
    }
}
