package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.hardware.GeomagneticField
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.engine.AmbientSoundState
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerSchedule
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.NoorSegmentedTabs
import com.example.ui.components.RemindersBadgeButton
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.example.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerQiblaScreen(
    schedule: PrayerSchedule,
    activeMethod: PrayerCalculationMethod,
    compassAzimuth: Float?,
    hasCompassHardware: Boolean,
    locationFeedback: String?,
    activeRemindersCount: Int,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onOpenReminders: () -> Unit,
    onStartCompass: () -> Unit,
    onStopCompass: () -> Unit,
    onFetchLocation: () -> Unit,
    onLocationDenied: () -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectMethod: (PrayerCalculationMethod) -> Unit,
    hasSunnahFastingReminder: Boolean = false,
    onScheduleSunnahFastingReminder: (() -> Unit)? = null,
    initialTab: Int = 0
) {
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, 1)
    }

    var showCitySheet by remember { mutableStateOf(false) }
    var showMethodSheet by remember { mutableStateOf(false) }
    var manualPreviewHeading by remember { mutableFloatStateOf(0f) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> onStartCompass()
                Lifecycle.Event.ON_PAUSE -> onStopCompass()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onStartCompass()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopCompass()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onFetchLocation() else onLocationDenied()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ArabicSectionHeader(
                title = stringResource(R.string.section_prayer_title),
                subtitle = "${schedule.hijriDateArabic} • ${schedule.gregorianDateArabic}",
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AmbientSoundControlPill(
                            soundState = ambientSoundState,
                            onToggleMute = onToggleAmbientMute,
                            compact = true
                        )
                        RemindersBadgeButton(
                            activeCount = activeRemindersCount,
                            onClick = onOpenReminders
                        )
                    }
                }
            )

            NoorSegmentedTabs(
                tabs = listOf(
                    "المواقيت والقبلة" to Icons.Rounded.Explore,
                    "منازل القمر" to Icons.Rounded.NightsStay
                ),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "prayer_lunar_tab"
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "prayer_lunar_switch",
                modifier = Modifier.weight(1f)
            ) { tab ->
                if (tab == 1) {
                    LunarCalendarScreen(
                        activeRemindersCount = activeRemindersCount,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = onToggleAmbientMute,
                        onOpenReminders = onOpenReminders,
                        hasSunnahFastingReminder = hasSunnahFastingReminder,
                        onScheduleSunnahFastingReminder = onScheduleSunnahFastingReminder,
                        showHeader = false
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 2.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Celestial Sky Dome Hero
                        item {
                            Surface(
                                shape = RoundedCornerShape(30.dp),
                                color = noorColors.glassSurface,
                                border = BorderStroke(0.95.dp, noorColors.glassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    noorColors.skyTop.copy(alpha = 0.65f),
                                                    noorColors.skyHorizon.copy(alpha = 0.85f)
                                                )
                                            )
                                        )
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            LuminousPillBadge(
                                                text = schedule.city.nameArabic,
                                                icon = if (schedule.isFromGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationCity
                                            )
                                            LuminousPillBadge(
                                                text = activeMethod.nameArabic,
                                                containerColor = noorColors.emeraldAccent.copy(alpha = 0.14f),
                                                contentColor = noorColors.emeraldAccent
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))
                                        LivingSkyHorizonArc(progress = schedule.intervalProgress)
                                        Spacer(modifier = Modifier.height(10.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            Column {
                                                Text(
                                                    text = stringResource(R.string.prayer_next, schedule.nextPrayer?.key?.nameArabic ?: ""),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = noorColors.textSecondary
                                                )
                                                Text(
                                                    text = schedule.countdownText,
                                                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = AmiriFontFamily),
                                                    color = noorColors.goldPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                                                border = BorderStroke(0.75.dp, noorColors.glassBorder)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.prayer_adhan),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = noorColors.textSecondary
                                                    )
                                                    Text(
                                                        text = schedule.nextPrayer?.formattedTime ?: "--:--",
                                                        style = MaterialTheme.typography.titleLarge,
                                                        color = noorColors.textPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Horizontal 5-Prayer Timeline Capsules
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = noorColors.goldPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.prayer_today),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = noorColors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(schedule.entries, key = { it.key.name }) { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = if (entry.isNext) {
                                            noorColors.goldPrimary.copy(alpha = 0.22f)
                                        } else {
                                            noorColors.glassSurface
                                        },
                                        border = BorderStroke(
                                            width = if (entry.isNext) 1.3.dp else 0.75.dp,
                                            color = if (entry.isNext) noorColors.goldPrimary else noorColors.glassBorder
                                        ),
                                        modifier = Modifier.width(102.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = entry.key.nameArabic,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (entry.isNext) noorColors.goldPrimary else noorColors.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = entry.formattedTime,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (entry.isNext) noorColors.goldSoft else noorColors.textSecondary
                                            )
                                            if (entry.isNext) {
                                                LuminousPillBadge(text = stringResource(R.string.prayer_upcoming))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Location & Calculation Method Controls
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) onFetchLocation()
                                        else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("gps_location_button"),
                                    shape = CircleShape,
                                    border = BorderStroke(0.9.dp, noorColors.glassBorder)
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.prayer_my_location), style = MaterialTheme.typography.labelLarge)
                                }

                                OutlinedButton(
                                    onClick = { showCitySheet = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("city_picker_button"),
                                    shape = CircleShape,
                                    border = BorderStroke(0.9.dp, noorColors.glassBorder)
                                ) {
                                    Icon(Icons.Rounded.LocationCity, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.prayer_city), style = MaterialTheme.typography.labelLarge)
                                }

                                OutlinedButton(
                                    onClick = { showMethodSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("calc_method_button"),
                                    shape = CircleShape,
                                    border = BorderStroke(0.9.dp, noorColors.glassBorder)
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.prayer_calc_method), modifier = Modifier.size(18.dp))
                                }
                            }
                            if (!locationFeedback.isNullOrBlank()) {
                                val permissionIssue = locationFeedback.contains("إذن") ||
                                    locationFeedback.contains("منح")
                                val locationIssue = locationFeedback.contains("قراءة") ||
                                    locationFeedback.contains("خدمات الموقع") ||
                                    locationFeedback.contains("تعذر")
                                val showSystemSettings = permissionIssue || locationIssue

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = locationFeedback,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (showSystemSettings) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        noorColors.emeraldAccent
                                    }
                                )

                                if (showSystemSettings) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedButton(
                                        onClick = {
                                            val settingsIntent = if (permissionIssue) {
                                                Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.fromParts("package", context.packageName, null)
                                                )
                                            } else {
                                                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                            }
                                            runCatching { context.startActivity(settingsIntent) }
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(0.8.dp, noorColors.glassBorder),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("location_settings_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Settings,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (permissionIssue) "إعدادات إذن التطبيق" else "إعدادات خدمات الموقع",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }

                        // Interactive Qibla Compass Card
                        item {
                            val magneticDeclination = remember(schedule.city.latitude, schedule.city.longitude) {
                                GeomagneticField(
                                    schedule.city.latitude.toFloat(),
                                    schedule.city.longitude.toFloat(),
                                    0f,
                                    System.currentTimeMillis()
                                ).declination
                            }
                            val activeHeading = compassAzimuth?.let {
                                (it + magneticDeclination + 360f) % 360f
                            } ?: manualPreviewHeading
                            val qiblaDeg = schedule.qiblaBearingDegrees.toFloat()
                            val relativeQibla = (qiblaDeg - activeHeading + 360f) % 360f
                            val isAligned = abs(((relativeQibla + 540f) % 360f) - 180f) < 6f
                            val animatedQiblaAngle by animateFloatAsState(
                                targetValue = relativeQibla,
                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
                                label = "qibla_needle"
                            )
                            val animatedDialAngle by animateFloatAsState(
                                targetValue = -activeHeading,
                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
                                label = "compass_dial"
                            )

                            SanctuaryCard(
                                highlighted = isAligned,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qibla_compass_card")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Explore, contentDescription = null, tint = noorColors.goldPrimary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.prayer_qibla_compass),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = noorColors.textPrimary
                                        )
                                    }
                                    LuminousPillBadge(
                                        text = stringResource(R.string.prayer_north, qiblaDeg.roundToInt()),
                                        containerColor = if (isAligned) noorColors.emeraldAccent.copy(alpha = 0.2f)
                                        else noorColors.goldPrimary.copy(alpha = 0.14f),
                                        contentColor = if (isAligned) noorColors.emeraldAccent else noorColors.goldPrimary
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(226.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val gold = noorColors.goldPrimary
                                    val emerald = noorColors.emeraldAccent
                                    val ringColor = noorColors.glassBorder
                                    val northColor = noorColors.textSecondary
                                    Canvas(modifier = Modifier.size(210.dp)) {
                                        val radius = size.minDimension * 0.45f
                                        if (isAligned) {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(emerald.copy(alpha = 0.28f), Color.Transparent),
                                                    center = center,
                                                    radius = radius * 1.24f
                                                ),
                                                radius = radius * 1.24f
                                            )
                                        }
                                        drawCircle(
                                            color = ringColor,
                                            radius = radius,
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                        drawCircle(
                                            color = ringColor.copy(alpha = 0.4f),
                                            radius = radius * 0.72f,
                                            style = Stroke(width = 1.dp.toPx())
                                        )
                                        rotate(animatedDialAngle, pivot = center) {
                                            drawCircle(
                                                color = northColor,
                                                radius = 4.5.dp.toPx(),
                                                center = Offset(center.x, center.y - radius + 8.dp.toPx())
                                            )
                                        }
                                        rotate(animatedQiblaAngle, pivot = center) {
                                            val pointerColor = if (isAligned) emerald else gold
                                            val path = Path().apply {
                                                moveTo(center.x, center.y - radius + 12.dp.toPx())
                                                lineTo(center.x - 11.dp.toPx(), center.y + 8.dp.toPx())
                                                lineTo(center.x, center.y)
                                                lineTo(center.x + 11.dp.toPx(), center.y + 8.dp.toPx())
                                                close()
                                            }
                                            drawPath(path = path, color = pointerColor)
                                            drawLine(
                                                color = pointerColor.copy(alpha = 0.45f),
                                                start = center,
                                                end = Offset(center.x, center.y + radius * 0.55f),
                                                strokeWidth = 2.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        drawCircle(
                                            color = if (isAligned) emerald else gold,
                                            radius = 6.dp.toPx()
                                        )
                                    }
                                }

                                Text(
                                    text = if (isAligned) {
                                        "أنت متجه الآن نحو القبلة بإذن الله"
                                    } else if (compassAzimuth != null) {
                                        "أدر الجهاز أفقياً حتى يشير السهم الذهبي إلى الأعلى"
                                    } else {
                                        "مستشعر البوصلة غير متاح؛ حرّك المنزلق لمعاينة الاتجاه (${manualPreviewHeading.roundToInt()}°)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isAligned) noorColors.emeraldAccent else noorColors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (!hasCompassHardware || compassAzimuth == null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Slider(
                                        value = manualPreviewHeading,
                                        onValueChange = { manualPreviewHeading = it },
                                        valueRange = 0f..359f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = noorColors.goldPrimary,
                                            activeTrackColor = noorColors.goldPrimary
                                        ),
                                        modifier = Modifier.testTag("qibla_manual_slider")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCitySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.prayer_choose_city),
                    style = MaterialTheme.typography.headlineMedium,
                    color = noorColors.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CuratedIslamicRepository.cities, key = { it.id }) { city ->
                        val selected = city.id == schedule.city.id && !schedule.isFromGps
                        SanctuaryCard(
                            highlighted = selected,
                            onClick = {
                                onSelectCity(city.id)
                                showCitySheet = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = city.nameArabic,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = noorColors.textPrimary
                                    )
                                    Text(
                                        text = city.countryArabic,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = noorColors.textSecondary
                                    )
                                }
                                if (selected) LuminousPillBadge(text = stringResource(R.string.prayer_selected))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showMethodSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMethodSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.prayer_calc_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = noorColors.textPrimary
                )
                PrayerCalculationMethod.entries.forEach { method ->
                    val selected = method == activeMethod
                    SanctuaryCard(
                        highlighted = selected,
                        onClick = {
                            onSelectMethod(method)
                            showMethodSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = method.nameArabic,
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.textPrimary
                            )
                            if (selected) LuminousPillBadge(text = stringResource(R.string.prayer_enabled))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun LivingSkyHorizonArc(progress: Float) {
    val noorColors = LocalNoorColors.current
    val infinite = rememberInfiniteTransition(label = "horizon_breath")
    val glowPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.26f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "horizon_glow"
    )
    val gold = noorColors.goldPrimary
    val goldSoft = noorColors.goldSoft
    val emerald = noorColors.emeraldAccent
    val track = noorColors.subtleDivider

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val w = size.width
        val h = size.height
        val arcLeft = 16.dp.toPx()
        val arcRight = w - 16.dp.toPx()
        val arcWidth = (arcRight - arcLeft).coerceAtLeast(40f)
        val baselineY = h - 12.dp.toPx()
        val arcPeak = h - 24.dp.toPx()
        val clamped = progress.coerceIn(0.02f, 0.98f)

        drawLine(
            color = track,
            start = Offset(arcLeft, baselineY),
            end = Offset(arcRight, baselineY),
            strokeWidth = 1.2.dp.toPx()
        )

        val points = 32
        var prev = Offset(arcLeft, baselineY)
        for (i in 1..points) {
            val t = i.toFloat() / points.toFloat()
            val x = arcLeft + arcWidth * t
            val y = baselineY - (4f * t * (1f - t)) * arcPeak
            val curr = Offset(x, y)
            drawLine(
                color = if (t <= clamped) gold.copy(alpha = 0.85f) else track,
                start = prev,
                end = curr,
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            prev = curr
        }

        val orbX = arcLeft + arcWidth * clamped
        val orbY = baselineY - (4f * clamped * (1f - clamped)) * arcPeak
        val orbPos = Offset(orbX, orbY)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(goldSoft.copy(alpha = 0.35f), emerald.copy(alpha = 0.18f), Color.Transparent),
                center = orbPos,
                radius = 22.dp.toPx() * glowPulse
            ),
            radius = 22.dp.toPx() * glowPulse,
            center = orbPos
        )
        drawCircle(
            color = goldSoft,
            radius = 6.5.dp.toPx(),
            center = orbPos
        )
    }
}
