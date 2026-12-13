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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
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
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NightBackground
import com.example.ui.theme.NightSurface
import com.example.ui.theme.tabularNumerals
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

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
    showHeader: Boolean = true,
    isPlusActive: Boolean = false,
    onOpenPlusUpgrade: () -> Unit = {}
) {
    if (showHeader && onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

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
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, noorColors.glassBorder)
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("floating_athkar_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = noorColors.textPrimary
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    ArabicSectionHeader(
                        title = if (isAr) "الجزيرة العائمة للأذكار" else "Floating Dhikr Overlay",
                        subtitle = if (isAr) "٣٠ نمطاً فوق التطبيقات بأسلوب هادئ" else "30 subtle floating styles across apps"
                    )
                }
            }
        }

        // Pinned Live Notch / Island Stage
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
                isAr = isAr,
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
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overlay_permission_card")
                    ) {
                        Text(
                            text = if (isAr) "صلاحية الظهور فوق التطبيقات" else "Display Over Other Apps",
                            style = MaterialTheme.typography.titleMedium,
                            color = noorColors.goldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isAr) {
                                "لإظهار جزيرة الأذكار العائمة فوق التطبيقات الأخرى، يلزم تفعيل خيار «الظهور في الأعلى» لتطبيق نُور الأَبَد في النظام."
                            } else {
                                "Enable the \"Display over other apps\" permission in Android settings so Nour Al-Abad can gently show dhikr cards."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = noorColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = ::openAndroidOverlaySettings,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = noorColors.goldPrimary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_overlay_settings_button")
                            ) {
                                Text(
                                    text = if (isAr) "منح الصلاحية الآن" else "Grant Permission",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            OutlinedButton(
                                onClick = { showPermissionPrompt = false },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.75.dp, noorColors.glassBorder),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (isAr) "لاحقاً" else "Later",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = noorColors.textPrimary
                                )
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
                        shape = RoundedCornerShape(12.dp),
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
                            text = if (settings.isOverlayActive) {
                                if (isAr) "إظهار ذكر الآن" else "Show Dhikr Now"
                            } else {
                                if (isAr) "تشغيل فوق التطبيقات" else "Start Overlay"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (settings.isOverlayActive) {
                        OutlinedButton(
                            onClick = onStopLiveOverlay,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.75.dp, noorColors.goldPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stop_live_overlay_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = if (isAr) "إيقاف الخدمة العائمة" else "Stop overlay",
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isAr) "إيقاف" else "Stop",
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.goldPrimary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (showTuningPanel) noorColors.goldPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            0.75.dp,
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
                                contentDescription = if (isAr) "تخصيص الجزيرة" else "Customize overlay",
                                tint = noorColors.goldPrimary
                            )
                        }
                    }
                }
            }

            // Expandable Customization Panel
            item {
                AnimatedVisibility(visible = showTuningPanel) {
                    SanctuaryCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isAr) "تخصيص الجزيرة والسلوك الذكي" else "Overlay Appearance & Timing",
                            style = MaterialTheme.typography.titleMedium,
                            color = noorColors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SliderControlRow(
                            label = if (isAr) "درجة الشفافية" else "Opacity",
                            valueLabel = "${(settings.opacity * 100).roundToInt()}%",
                            value = settings.opacity,
                            valueRange = 0.45f..1.0f,
                            onValueChange = onSetOpacity,
                            tag = "overlay_opacity_slider"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SliderControlRow(
                            label = if (isAr) "حجم خط الذكر" else "Font Size",
                            valueLabel = "${settings.fontSizeSp.roundToInt()} sp",
                            value = settings.fontSizeSp,
                            valueRange = 12f..22f,
                            onValueChange = onSetFontSize,
                            tag = "overlay_font_slider"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SliderControlRow(
                            label = if (isAr) "مدة ظهور الذكر" else "Display Duration",
                            valueLabel = if (isAr) "${settings.autoDismissSeconds} ث" else "${settings.autoDismissSeconds}s",
                            value = settings.autoDismissSeconds.toFloat(),
                            valueRange = 4f..10f,
                            steps = 5,
                            onValueChange = { onSetDuration(it.roundToInt()) },
                            tag = "overlay_duration_slider"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SliderControlRow(
                            label = if (isAr) "الفاصل بين الأذكار المتتابعة" else "Repeat Interval",
                            valueLabel = if (isAr) "${settings.repeatIntervalSeconds} ث" else "${settings.repeatIntervalSeconds}s",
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
                                    text = if (isAr) "اهتزاز لمسي لطيف" else "Subtle Haptic Feedback",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = noorColors.textPrimary
                                )
                                Text(
                                    text = if (isAr) "نبضة خفيفة عند النقر أو السحب للإخفاء" else "Light vibration when tapping or dismissing",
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
                            text = if (isAr) "معرض الأنماط الـ ٣٠" else "30 Overlay Styles",
                            style = MaterialTheme.typography.titleLarge,
                            color = noorColors.textPrimary
                        )
                        LuminousPillBadge(
                            text = if (isAr) "${filteredStyles.size} نمط" else "${filteredStyles.size} styles",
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
                                label = { Text(if (isAr) "الكل (٣٠)" else "All (30)") },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
                                    selectedLabelColor = noorColors.goldPrimary
                                ),
                                modifier = Modifier.testTag("overlay_cat_all")
                            )
                        }
                        items(OverlayCategory.entries) { cat ->
                            val label = if (isAr) {
                                "${cat.titleArabic} (${cat.rangeLabel})"
                            } else {
                                "${cat.overlayCategoryTitleEn()} (${cat.rangeLabel})"
                            }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(label) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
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
                        val isLocked = !isPlusActive && style.id > 8
                        OverlayStyleGridCard(
                            style = style,
                            isSelected = style.id == settings.selectedStyleId,
                            isLocked = isLocked,
                            isAr = isAr,
                            onSelect = {
                                if (isLocked) {
                                    onOpenPlusUpgrade()
                                } else {
                                    onSelectStyle(style.id)
                                    previewVisible = true
                                    previewExpanded = false
                                    previewPinnedOpen = true
                                    previewReplayKey++
                                }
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

private fun OverlayCategory.overlayCategoryTitleEn(): String = when (this) {
    OverlayCategory.DYNAMIC_ISLAND -> "Dynamic Island"
    OverlayCategory.SIDE_TABS -> "Side Tabs"
    OverlayCategory.SMART_BUBBLES -> "Smart Bubbles"
    OverlayCategory.FRAMELESS_TEXT -> "Frameless Text"
    OverlayCategory.BOTTOM_SMART -> "Bottom Smart"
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
    isAr: Boolean,
    onToggleStage: () -> Unit,
    onReplay: () -> Unit,
    onNextDhikr: () -> Unit,
    onToggleExpand: () -> Unit,
    onIncrementTasbih: () -> Unit,
    onDismissPreview: () -> Unit
) {
    val noorColors = LocalNoorColors.current

    SanctuaryCard(highlighted = true, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                LuminousPillBadge(
                    text = if (isAr) {
                        "نمط #${style.id} • ${style.category.titleArabic}"
                    } else {
                        "Style #${style.id} • ${style.category.overlayCategoryTitleEn()}"
                    },
                    icon = Icons.Rounded.AutoAwesome
                )
                Spacer(modifier = Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = style.nameAr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                        contentDescription = if (isAr) "تبديل الذكر" else "Next Dhikr",
                        tint = noorColors.goldPrimary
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
                        contentDescription = if (isAr) "إعادة تشغيل الحركة" else "Replay animation",
                        tint = noorColors.goldPrimary
                    )
                }
                IconButton(
                    onClick = onToggleStage,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (stageExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (stageExpanded) {
                            if (isAr) "طي المعاينة الحية" else "Collapse preview"
                        } else {
                            if (isAr) "إظهار المعاينة الحية" else "Expand preview"
                        },
                        tint = noorColors.textSecondary
                    )
                }
            }
        }

        AnimatedVisibility(visible = stageExpanded) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NightBackground,
                    border = BorderStroke(0.75.dp, noorColors.goldPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NightSurface)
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
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                            )
                            Text(
                                text = if (visible) {
                                    if (isAr) "انقر على الجزيرة للتوسيع أو اسحبها للإخفاء" else "Tap the overlay to expand or swipe to dismiss"
                                } else {
                                    if (isAr) "تم الإخفاء • اضغط إعادة التشغيل" else "Dismissed • Tap Replay"
                                },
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
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = noorColors.goldPrimary.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onReplay)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, tint = noorColors.goldPrimary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (isAr) "إظهار" else "Show",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = noorColors.goldPrimary
                                    )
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
                style = MaterialTheme.typography.labelLarge.tabularNumerals(),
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
    isLocked: Boolean = false,
    isAr: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    SanctuaryCard(
        highlighted = isSelected,
        onClick = onSelect,
        cornerRadius = 16.dp,
        modifier = modifier.testTag("overlay_style_card_${style.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) noorColors.goldPrimary else noorColors.goldPrimary.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "${style.id}",
                    style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else noorColors.goldPrimary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = if (isAr) "نمط مختار" else "Selected style",
                    tint = noorColors.goldPrimary,
                    modifier = Modifier.size(18.dp)
                )
            } else if (isLocked) {
                LuminousPillBadge(text = "PLUS")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = style.nameAr,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = noorColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isAr) {
                "${style.shapeType.labelArabic} • ${style.position.labelArabic}"
            } else {
                style.category.overlayCategoryTitleEn()
            },
            style = MaterialTheme.typography.labelSmall,
            color = noorColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
