package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.ui.components.localizedNameRes
import com.example.ui.components.localizedLabelRes
import androidx.annotation.StringRes
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.AthkarOverlayStylesCatalog
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.model.AthkarOverlayStyle
import com.example.domain.model.OverlayCategory
import com.example.domain.model.OverlayCustomizationSettings
import com.example.domain.model.OverlayPosition
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.AthkarOverlayRenderer
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.LocalNoorColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@StringRes
private fun OverlayCategory.titleRes(): Int = when (this) {
    OverlayCategory.DYNAMIC_ISLAND -> R.string.floating_category_dynamic_island
    OverlayCategory.SIDE_TABS -> R.string.floating_category_side_tabs
    OverlayCategory.SMART_BUBBLES -> R.string.floating_category_smart_bubbles
    OverlayCategory.FRAMELESS_TEXT -> R.string.floating_category_frameless_text
    OverlayCategory.BOTTOM_SMART -> R.string.floating_category_bottom_smart
}

@Composable
fun FloatingAthkarScreen(
    settings: OverlayCustomizationSettings,
    onSelectStyle: (Int) -> Unit,
    onSetOpacity: (Float) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetDuration: (Int) -> Unit,
    onSetRepeatInterval: (Int) -> Unit,
    onSetHaptic: (Boolean) -> Unit,
    onLaunchLiveOverlay: () -> Unit,
    onStopLiveOverlay: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    showHeader: Boolean = true
) {
    if (showHeader && onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val noorColors = LocalNoorColors.current

    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var selectedCategory by remember { mutableStateOf<OverlayCategory?>(null) }
    var previewReplayKey by remember { mutableIntStateOf(0) }
    var previewExpanded by remember { mutableStateOf(false) }
    var previewVisible by remember { mutableStateOf(true) }
    var previewTasbihCount by remember { mutableIntStateOf(0) }
    var previewDhikrIndex by remember { mutableIntStateOf(0) }
    var previewProgress by remember { mutableFloatStateOf(1f) }
    var previewPinnedOpen by remember { mutableStateOf(true) }
    var showTuningPanel by remember { mutableStateOf(false) }
    var showPermissionPrompt by remember {
        mutableStateOf(!Settings.canDrawOverlays(context))
    }

    DisposableEffect(lifecycleOwner, settings.isOverlayActive) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val permissionGranted = Settings.canDrawOverlays(context)
                hasOverlayPermission = permissionGranted
                showPermissionPrompt = !permissionGranted
                if (!permissionGranted && settings.isOverlayActive) {
                    onStopLiveOverlay()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val granted = Settings.canDrawOverlays(context)
        hasOverlayPermission = granted
        if (granted) {
            showPermissionPrompt = false
            onLaunchLiveOverlay()
        }
    }

    val activeStyle = remember(settings.selectedStyleId) {
        AthkarOverlayStylesCatalog.byId(settings.selectedStyleId)
    }
    val activeDhikr = remember(previewDhikrIndex) {
        val list = CuratedIslamicRepository.floatingOverlayDhikrPresets
        list[previewDhikrIndex % list.size]
    }
    val filteredStyles = remember(selectedCategory) {
        if (selectedCategory == null) {
            AthkarOverlayStylesCatalog.allStyles
        } else {
            AthkarOverlayStylesCatalog.allStyles.filter { it.category == selectedCategory }
        }
    }

    LaunchedEffect(activeStyle.id, previewReplayKey, settings.autoDismissSeconds) {
        previewVisible = true
        previewExpanded = false
        previewProgress = 1f
        val stepMs = 60L
        val steps = (settings.autoDismissSeconds * 1000L / stepMs).toInt().coerceAtLeast(1)
        for (s in steps downTo 0) {
            if (!previewExpanded) {
                previewProgress = s.toFloat() / steps.toFloat()
            }
            delay(stepMs)
        }
    }

    fun requestOverlayPermissionAndRun() {
        if (Settings.canDrawOverlays(context)) {
            hasOverlayPermission = true
            showPermissionPrompt = false
            onLaunchLiveOverlay()
        } else {
            showPermissionPrompt = true
        }
    }

    fun openAndroidOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        overlayPermissionLauncher.launch(intent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (showHeader) Modifier.statusBarsPadding() else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onNavigateBack != null) {
                    Surface(
                        shape = CircleShape,
                        color = noorColors.glassSurface,
                        border = BorderStroke(1.dp, noorColors.glassBorder)
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("floating_athkar_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.floating_back),
                                tint = noorColors.textPrimary
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    ArabicSectionHeader(
                        title = stringResource(R.string.floating_title),
                        subtitle = stringResource(R.string.floating_subtitle)
                    )
                }
            }
        }

        // Pinned Live Notch / Island Stage so users see style changes instantly
        Box(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            LiveMiniPreviewStage(
                style = activeStyle,
                dhikrText = activeDhikr.textArabic,
                dhikrSource = activeDhikr.sourceArabic,
                settings = settings,
                previewKey = previewReplayKey,
                visible = previewVisible,
                expanded = previewExpanded,
                tasbihCount = previewTasbihCount,
                progress = previewProgress,
                stageExpanded = previewPinnedOpen,
                onToggleStage = { previewPinnedOpen = !previewPinnedOpen },
                onReplay = {
                    previewVisible = true
                    previewExpanded = false
                    previewReplayKey++
                },
                onNextDhikr = {
                    previewDhikrIndex++
                    previewVisible = true
                    previewReplayKey++
                },
                onToggleExpand = { previewExpanded = !previewExpanded },
                onIncrementTasbih = { previewTasbihCount++ },
                onDismissPreview = {
                    previewExpanded = false
                    previewVisible = false
                }
            )
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (showPermissionPrompt && !hasOverlayPermission) {
                item {
                    SanctuaryCard(
                        highlighted = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overlay_permission_card")
                    ) {
                        Text(
                            text = stringResource(R.string.floating_permission_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = noorColors.goldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.floating_permission_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = noorColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = ::openAndroidOverlaySettings,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = noorColors.goldPrimary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_overlay_settings_button")
                            ) {
                                Text(stringResource(R.string.floating_grant_permission), style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { showPermissionPrompt = false },
                                shape = CircleShape,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(stringResource(R.string.floating_later), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Primary Launch, Stop & Collapsible Tuning Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = ::requestOverlayPermissionAndRun,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = noorColors.goldPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("launch_live_overlay_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (settings.isOverlayActive) stringResource(R.string.floating_show_dhikr_now) else stringResource(R.string.floating_run_over_apps),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (settings.isOverlayActive) {
                        OutlinedButton(
                            onClick = onStopLiveOverlay,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stop_live_overlay_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = stringResource(R.string.floating_stop_service),
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.floating_stop),
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.goldPrimary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (showTuningPanel) noorColors.goldPrimary.copy(alpha = 0.2f) else noorColors.glassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (showTuningPanel) noorColors.goldPrimary else noorColors.glassBorder
                        )
                    ) {
                        IconButton(
                            onClick = { showTuningPanel = !showTuningPanel },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("overlay_toggle_tuning_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.floating_customize),
                                tint = noorColors.goldPrimary
                            )
                        }
                    }
                }
            }

            // Expandable Customization Panel
            item {
                AnimatedVisibility(visible = showTuningPanel) {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.floating_tuning_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = noorColors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SliderControlRow(
                            label = stringResource(R.string.floating_opacity),
                            valueLabel = stringResource(R.string.floating_percent_value, (settings.opacity * 100).roundToInt()),
                            value = settings.opacity,
                            valueRange = 0.45f..1.0f,
                            onValueChange = onSetOpacity,
                            tag = "overlay_opacity_slider"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SliderControlRow(
                            label = stringResource(R.string.floating_font_size),
                            valueLabel = stringResource(R.string.floating_points_value, settings.fontSizeSp.roundToInt()),
                            value = settings.fontSizeSp,
                            valueRange = 12f..22f,
                            onValueChange = onSetFontSize,
                            tag = "overlay_font_slider"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SliderControlRow(
                            label = stringResource(R.string.floating_duration),
                            valueLabel = stringResource(R.string.floating_seconds_value, settings.autoDismissSeconds),
                            value = settings.autoDismissSeconds.toFloat(),
                            valueRange = 4f..10f,
                            steps = 5,
                            onValueChange = { onSetDuration(it.roundToInt()) },
                            tag = "overlay_duration_slider"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SliderControlRow(
                            label = stringResource(R.string.floating_repeat_interval),
                            valueLabel = stringResource(R.string.floating_seconds_value, settings.repeatIntervalSeconds),
                            value = settings.repeatIntervalSeconds.toFloat(),
                            valueRange = 15f..120f,
                            steps = 6,
                            onValueChange = { onSetRepeatInterval(it.roundToInt()) },
                            tag = "overlay_repeat_interval_slider"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.floating_haptic_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = noorColors.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.floating_haptic_description),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.textSecondary
                                )
                            }
                            Switch(
                                checked = settings.hapticEnabled,
                                onCheckedChange = onSetHaptic,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = noorColors.goldPrimary
                                ),
                                modifier = Modifier.testTag("overlay_haptic_switch")
                            )
                        }
                    }
                }
            }

            // Category Filter Header & Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.floating_gallery_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = noorColors.textPrimary
                        )
                        LuminousPillBadge(
                            text = stringResource(R.string.floating_style_count, filteredStyles.size),
                            icon = Icons.Rounded.Layers
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text(stringResource(R.string.floating_all_styles)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.2f),
                                    selectedLabelColor = noorColors.goldPrimary
                                ),
                                modifier = Modifier.testTag("overlay_cat_all")
                            )
                        }
                        items(OverlayCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(stringResource(R.string.floating_category_with_range, stringResource(cat.titleRes()), cat.rangeLabel)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.2f),
                                    selectedLabelColor = noorColors.goldPrimary
                                ),
                                modifier = Modifier.testTag("overlay_cat_${cat.name}")
                            )
                        }
                    }
                }
            }

            val rows = filteredStyles.chunked(2)
            items(rows.size) { rowIndex ->
                val pair = rows[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { style ->
                        OverlayStyleGridCard(
                            style = style,
                            isSelected = style.id == settings.selectedStyleId,
                            onSelect = {
                                onSelectStyle(style.id)
                                previewVisible = true
                                previewExpanded = false
                                previewPinnedOpen = true
                                previewReplayKey++
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(104.dp)) }
        }
    }
}

@Composable
private fun LiveMiniPreviewStage(
    style: AthkarOverlayStyle,
    dhikrText: String,
    dhikrSource: String,
    settings: OverlayCustomizationSettings,
    previewKey: Int,
    visible: Boolean,
    expanded: Boolean,
    tasbihCount: Int,
    progress: Float,
    stageExpanded: Boolean,
    onToggleStage: () -> Unit,
    onReplay: () -> Unit,
    onNextDhikr: () -> Unit,
    onToggleExpand: () -> Unit,
    onIncrementTasbih: () -> Unit,
    onDismissPreview: () -> Unit
) {
    val noorColors = LocalNoorColors.current

    SanctuaryCard(highlighted = true, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                LuminousPillBadge(
                    text = stringResource(R.string.floating_style_badge, style.id, stringResource(style.category.titleRes())),
                    icon = Icons.Rounded.AutoAwesome
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(style.localizedNameRes()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = onNextDhikr,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("preview_next_dhikr_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.floating_next_dhikr),
                        tint = noorColors.emeraldAccent
                    )
                }
                IconButton(
                    onClick = onReplay,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("preview_replay_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.floating_replay_animation),
                        tint = noorColors.goldPrimary
                    )
                }
                IconButton(
                    onClick = onToggleStage,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (stageExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (stageExpanded) stringResource(R.string.floating_collapse_preview) else stringResource(R.string.floating_expand_preview),
                        tint = noorColors.textSecondary
                    )
                }
            }
        }

        AnimatedVisibility(visible = stageExpanded) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF0A101D),
                    border = BorderStroke(1.2.dp, noorColors.goldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF080D18),
                                        Color(0xFF121C33),
                                        Color(0xFF0A101D)
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.7f)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.06f))
                            )
                            Text(
                                text = if (visible) stringResource(R.string.floating_preview_instruction) else stringResource(R.string.floating_preview_hidden),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.52f)
                            )
                        }

                        if (visible) {
                            val alignment = when (style.position) {
                                OverlayPosition.TOP_CENTER -> Alignment.TopCenter
                                OverlayPosition.SIDE_EDGE -> Alignment.CenterStart
                                OverlayPosition.BOTTOM_SMART -> Alignment.BottomCenter
                            }
                            val padTop = if (style.position == OverlayPosition.TOP_CENTER) 16.dp else 0.dp
                            val padBottom = if (style.position == OverlayPosition.BOTTOM_SMART) 12.dp else 0.dp

                            Box(
                                modifier = Modifier
                                    .align(alignment)
                                    .padding(top = padTop, bottom = padBottom)
                            ) {
                                key(style.id, previewKey) {
                                    AthkarOverlayRenderer(
                                        style = style,
                                        dhikrText = dhikrText,
                                        dhikrSource = dhikrSource,
                                        opacity = settings.opacity,
                                        fontSizeSp = settings.fontSizeSp,
                                        expanded = expanded,
                                        tasbihCount = tasbihCount,
                                        autoDismissProgress = progress,
                                        hapticEnabled = settings.hapticEnabled,
                                        isPreviewMode = true,
                                        onToggleExpand = onToggleExpand,
                                        onIncrementTasbih = onIncrementTasbih,
                                        onDismiss = onDismissPreview
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = noorColors.goldPrimary.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .clickable(onClick = onReplay)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, tint = noorColors.goldPrimary, modifier = Modifier.size(14.dp))
                                    Text(stringResource(R.string.floating_show), style = MaterialTheme.typography.labelSmall, color = noorColors.goldPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    tag: String,
    steps: Int = 0
) {
    val noorColors = LocalNoorColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = noorColors.textPrimary
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = noorColors.goldPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = noorColors.goldPrimary,
                activeTrackColor = noorColors.goldPrimary,
                inactiveTrackColor = noorColors.subtleDivider
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun OverlayStyleGridCard(
    style: AthkarOverlayStyle,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    SanctuaryCard(
        highlighted = isSelected,
        onClick = onSelect,
        cornerRadius = 20.dp,
        modifier = modifier.testTag("overlay_style_card_${style.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) noorColors.goldPrimary else noorColors.goldPrimary.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "${style.id}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else noorColors.goldPrimary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.floating_selected_style),
                    tint = noorColors.emeraldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = style.nameAr,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = noorColors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${stringResource(style.shapeType.localizedLabelRes())} • ${stringResource(style.position.localizedLabelRes())}",
            style = MaterialTheme.typography.labelSmall,
            color = noorColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
