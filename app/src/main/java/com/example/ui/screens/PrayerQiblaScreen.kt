package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals
import kotlin.math.abs
import kotlin.math.roundToInt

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
    val strings = LocalAppStrings.current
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
                title = strings.prayerHubTitle,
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
                    strings.prayerTabTimes to Icons.Rounded.Explore,
                    strings.prayerTabLunar to Icons.Rounded.NightsStay
                ),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "prayer_lunar_tab"
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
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
                        // Matte Hero Card
                        item {
                            SanctuaryCard(
                                highlighted = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LuminousPillBadge(
                                        text = strings.cityName(schedule.city),
                                        icon = if (schedule.isFromGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationCity
                                    )
                                    LuminousPillBadge(
                                        text = strings.calcMethod(activeMethod),
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = noorColors.textSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                LivingSkyHorizonArc(progress = schedule.intervalProgress)
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column {
                                        val nextName = schedule.nextPrayer?.key?.let { strings.prayerName(it) }.orEmpty()
                                        Text(
                                            text = "${strings.nextPrayerLabel}: $nextName",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = noorColors.textSecondary
                                        )
                                        Text(
                                            text = schedule.countdownText,
                                            style = MaterialTheme.typography.displayMedium.tabularNumerals(),
                                            color = noorColors.goldPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = BorderStroke(0.75.dp, noorColors.glassBorder)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = strings.adhanTimeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = noorColors.textSecondary
                                            )
                                            Text(
                                                text = schedule.nextPrayer?.formattedTime ?: "--:--",
                                                style = MaterialTheme.typography.titleLarge.tabularNumerals(),
                                                color = noorColors.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Horizontal Prayer Timeline Capsules
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = noorColors.goldPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = strings.prayerTabTimes,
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
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (entry.isNext) {
                                            noorColors.goldPrimary.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (entry.isNext) 1.dp else 0.75.dp,
                                            color = if (entry.isNext) noorColors.goldPrimary else noorColors.glassBorder
                                        ),
                                        modifier = Modifier.width(104.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = strings.prayerName(entry.key),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (entry.isNext) noorColors.goldPrimary else noorColors.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = entry.formattedTime,
                                                style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                                                color = if (entry.isNext) noorColors.goldPrimary else noorColors.textSecondary
                                            )
                                            if (entry.isNext) {
                                                LuminousPillBadge(text = strings.nextPrayerLabel)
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
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.75.dp, noorColors.glassBorder)
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.useGpsButton, style = MaterialTheme.typography.labelLarge)
                                }

                                OutlinedButton(
                                    onClick = { showCitySheet = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("city_picker_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.75.dp, noorColors.glassBorder)
                                ) {
                                    Icon(Icons.Rounded.LocationCity, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.selectCityTitle, style = MaterialTheme.typography.labelLarge)
                                }

                                OutlinedButton(
                                    onClick = { showMethodSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("calc_method_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.75.dp, noorColors.glassBorder)
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = strings.calculationMethodTitle, modifier = Modifier.size(18.dp))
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
                                        noorColors.goldPrimary
                                    }
                                )

                                if (showSystemSettings) {
                                    Spacer(modifier = Modifier.height(6.dp))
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
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(0.75.dp, noorColors.glassBorder),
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
                                            text = if (strings.language == AppLanguage.AR) {
                                                if (permissionIssue) "إعدادات إذن التطبيق" else "إعدادات خدمات الموقع"
                                            } else {
                                                if (permissionIssue) "App Permissions" else "Location Settings"
                                            },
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
                                            text = strings.qiblaDirectionLabel,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = noorColors.textPrimary
                                        )
                                    }
                                    LuminousPillBadge(
                                        text = "${qiblaDeg.roundToInt()}°",
                                        containerColor = if (isAligned) noorColors.goldPrimary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isAligned) noorColors.goldPrimary else noorColors.textSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(216.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val gold = noorColors.goldPrimary
                                    val ringColor = noorColors.glassBorder
                                    val northColor = noorColors.textSecondary
                                    Canvas(modifier = Modifier.size(204.dp)) {
                                        val radius = size.minDimension * 0.45f
                                        if (isAligned) {
                                            drawCircle(
                                                color = gold.copy(alpha = 0.14f),
                                                radius = radius * 1.12f
                                            )
                                        }
                                        drawCircle(
                                            color = ringColor,
                                            radius = radius,
                                            style = Stroke(width = 1.6.dp.toPx())
                                        )
                                        drawCircle(
                                            color = ringColor.copy(alpha = 0.45f),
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
                                            val path = Path().apply {
                                                moveTo(center.x, center.y - radius + 12.dp.toPx())
                                                lineTo(center.x - 10.dp.toPx(), center.y + 8.dp.toPx())
                                                lineTo(center.x, center.y)
                                                lineTo(center.x + 10.dp.toPx(), center.y + 8.dp.toPx())
                                                close()
                                            }
                                            drawPath(path = path, color = gold)
                                            drawLine(
                                                color = gold.copy(alpha = 0.4f),
                                                start = center,
                                                end = Offset(center.x, center.y + radius * 0.55f),
                                                strokeWidth = 2.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        drawCircle(
                                            color = gold,
                                            radius = 5.5.dp.toPx()
                                        )
                                    }
                                }

                                val compassHint = if (strings.language == AppLanguage.AR) {
                                    when {
                                        isAligned -> "أنت متجه الآن نحو القبلة بإذن الله"
                                        compassAzimuth != null -> "أدر الجهاز أفقياً حتى يشير السهم الذهبي إلى الأعلى"
                                        else -> "مستشعر البوصلة غير متاح؛ حرّك المنزلق للمعاينة (${manualPreviewHeading.roundToInt()}°)"
                                    }
                                } else {
                                    when {
                                        isAligned -> "Aligned directly with the Qibla"
                                        compassAzimuth != null -> "Rotate horizontally until the gold pointer faces up"
                                        else -> "Compass sensor unavailable; drag slider to preview (${manualPreviewHeading.roundToInt()}°)"
                                    }
                                }
                                Text(
                                    text = compassHint,
                                    style = MaterialTheme.typography.bodyMedium.tabularNumerals(),
                                    color = if (isAligned) noorColors.goldPrimary else noorColors.textSecondary,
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
                    text = strings.selectCityTitle,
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
                                        text = strings.cityName(city),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = noorColors.textPrimary
                                    )
                                    Text(
                                        text = strings.cityCountry(city),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = noorColors.textSecondary
                                    )
                                }
                                if (selected) {
                                    LuminousPillBadge(
                                        text = if (strings.language == AppLanguage.AR) "مختارة" else "Selected"
                                    )
                                }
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
                    text = strings.calculationMethodTitle,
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
                                text = strings.calcMethod(method),
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                LuminousPillBadge(
                                    text = if (strings.language == AppLanguage.AR) "مفعّلة" else "Active"
                                )
                            }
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
    val gold = noorColors.goldPrimary
    val track = noorColors.subtleDivider

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(78.dp)
    ) {
        val w = size.width
        val h = size.height
        val arcLeft = 14.dp.toPx()
        val arcRight = w - 14.dp.toPx()
        val arcWidth = (arcRight - arcLeft).coerceAtLeast(40f)
        val baselineY = h - 10.dp.toPx()
        val arcPeak = h - 22.dp.toPx()
        val clamped = progress.coerceIn(0.02f, 0.98f)

        drawLine(
            color = track,
            start = Offset(arcLeft, baselineY),
            end = Offset(arcRight, baselineY),
            strokeWidth = 1.dp.toPx()
        )

        val points = 32
        var prev = Offset(arcLeft, baselineY)
        for (i in 1..points) {
            val t = i.toFloat() / points.toFloat()
            val x = arcLeft + arcWidth * t
            val y = baselineY - (4f * t * (1f - t)) * arcPeak
            val curr = Offset(x, y)
            drawLine(
                color = if (t <= clamped) gold else track,
                start = prev,
                end = curr,
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            prev = curr
        }

        val orbX = arcLeft + arcWidth * clamped
        val orbY = baselineY - (4f * clamped * (1f - clamped)) * arcPeak
        val orbPos = Offset(orbX, orbY)
        drawCircle(
            color = gold.copy(alpha = 0.25f),
            radius = 11.dp.toPx(),
            center = orbPos
        )
        drawCircle(
            color = gold,
            radius = 5.5.dp.toPx(),
            center = orbPos
        )
    }
}
