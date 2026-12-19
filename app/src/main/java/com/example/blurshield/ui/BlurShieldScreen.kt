package com.example.blurshield.ui

import android.app.Activity
import android.content.Context
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.blurshield.model.BlurShieldServiceStatus
import com.example.blurshield.model.BlurShieldUiState
import com.example.blurshield.model.ProtectionMode
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.LocalNoorColors
import kotlin.math.roundToLong

@Composable
fun BlurShieldScreen(
    viewModel: BlurShieldViewModel,
    onNavigateBack: () -> Unit,
    onOpenAppSelection: () -> Unit,
    onOpenPermissionDisclosure: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val noorColors = LocalNoorColors.current

    var showCreatePinDialog by remember { mutableStateOf(false) }
    var showVerifyPinDialog by remember { mutableStateOf(false) }
    var pendingUnlockedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    BackHandler(onBack = onNavigateBack)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            viewModel.startShieldWithProjection(result.resultCode, data)
        }
    }

    fun requestStartShield() {
        if (!uiState.hasOverlayPermission) {
            onOpenPermissionDisclosure()
            return
        }
        val projectionManager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            ?: return
        mediaProjectionLauncher.launch(projectionManager.createScreenCaptureIntent())
    }

    fun guardWithKidsPinIfNeeded(action: () -> Unit) {
        if (uiState.isKidsPinGateRequired) {
            pendingUnlockedAction = action
            viewModel.clearPinError()
            showVerifyPinDialog = true
        } else {
            action()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    BlurShieldTopHeader(
                        onNavigateBack = onNavigateBack
                    )
                }

                // 1. Primary Status & Master Switch Card
                item {
                    BlurShieldStatusCard(
                        uiState = uiState,
                        onToggleShield = { enable ->
                            if (enable) {
                                requestStartShield()
                            } else {
                                guardWithKidsPinIfNeeded { viewModel.stopShield() }
                            }
                        },
                        onOpenDisclosure = onOpenPermissionDisclosure
                    )
                }

                // 2. Protection Modes (Smart / Strict / Kids Lock)
                item {
                    ProtectionModesCard(
                        selectedMode = uiState.settings.protectionMode,
                        isPinSet = uiState.settings.isKidsLockPinSet,
                        isSettingsLocked = uiState.isKidsPinGateRequired,
                        onSelectMode = { mode ->
                            if (mode == ProtectionMode.KIDS_LOCK && !uiState.settings.isKidsLockPinSet) {
                                showCreatePinDialog = true
                            } else {
                                guardWithKidsPinIfNeeded { viewModel.selectProtectionMode(mode) }
                            }
                        },
                        onSetupOrChangePin = {
                            guardWithKidsPinIfNeeded {
                                viewModel.clearPinError()
                                showCreatePinDialog = true
                            }
                        },
                        onToggleLock = {
                            if (uiState.isKidsPinGateRequired) {
                                guardWithKidsPinIfNeeded { }
                            } else if (uiState.settings.isKidsLockPinSet) {
                                viewModel.lockKidsSettings()
                            } else {
                                showCreatePinDialog = true
                            }
                        }
                    )
                }

                // 3. Included Apps & Permissions Disclosure Navigation Cards
                item {
                    SanctuaryCard(
                        onClick = { guardWithKidsPinIfNeeded(onOpenAppSelection) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("blur_shield_apps_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = noorColors.emeraldAccent.copy(alpha = 0.14f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Apps,
                                            contentDescription = null,
                                            tint = noorColors.emeraldAccent
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "التطبيقات المشمولة بالحماية",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.textPrimary
                                    )
                                    Text(
                                        text = "مفعّل على ${uiState.settings.includedPackages.size} تطبيق • الكاميرا والمعرض مستبعدان",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = noorColors.textSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = noorColors.textSecondary
                            )
                        }
                    }
                }

                item {
                    SanctuaryCard(
                        onClick = onOpenPermissionDisclosure,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("blur_shield_disclosure_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = noorColors.goldPrimary.copy(alpha = 0.14f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PrivacyTip,
                                            contentDescription = null,
                                            tint = noorColors.goldPrimary
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "الشفافية والصلاحيات (On-Device)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.textPrimary
                                    )
                                    Text(
                                        text = if (uiState.hasOverlayPermission) {
                                            "صلاحية الظهور فوق التطبيقات مفعّلة • معالجة محلية ١٠٠٪"
                                        } else {
                                            "مطلوب تفعيل إذن الظهور فوق التطبيقات للبدء"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (uiState.hasOverlayPermission) noorColors.emeraldAccent else noorColors.goldPrimary
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = noorColors.textSecondary
                            )
                        }
                    }
                }

                // 4. Performance, Blur Intensity & Hold-to-Peek Tuning
                item {
                    BlurShieldTuningCard(
                        uiState = uiState,
                        onSetFrameIntervalMs = { ms -> guardWithKidsPinIfNeeded { viewModel.setFrameIntervalMs(ms) } },
                        onSetBlurIntensity = { intensity -> guardWithKidsPinIfNeeded { viewModel.setBlurIntensity(intensity) } },
                        onToggleHoldToPeek = { enabled -> guardWithKidsPinIfNeeded { viewModel.setHoldToPeekEnabled(enabled) } }
                    )
                }

                item {
                    Spacer(modifier = Modifier.navigationBarsPadding().height(20.dp))
                }
            }
        }
    }

    if (showCreatePinDialog) {
        KidsPinEntryDialog(
            title = "تعيين رمز قفل العائلة (PIN)",
            subtitle = "أدخل رمزاً من ٤ أرقام لمنع تعديل وضع الحماية أو تعطيل الدرع.",
            errorMessage = uiState.pinErrorMessage,
            onConfirm = { pin ->
                if (viewModel.setKidsLockPin(pin)) {
                    showCreatePinDialog = false
                }
            },
            onDismiss = {
                viewModel.clearPinError()
                showCreatePinDialog = false
            }
        )
    }

    if (showVerifyPinDialog) {
        KidsPinEntryDialog(
            title = "الإعدادات مقفلة بوضع العائلة",
            subtitle = "أدخل رمز PIN للمتابعة وإلغاء قفل التعديل مؤقتاً.",
            errorMessage = uiState.pinErrorMessage,
            onConfirm = { pin ->
                if (viewModel.verifyAndUnlockKidsSettings(pin)) {
                    showVerifyPinDialog = false
                    pendingUnlockedAction?.invoke()
                    pendingUnlockedAction = null
                }
            },
            onDismiss = {
                viewModel.clearPinError()
                pendingUnlockedAction = null
                showVerifyPinDialog = false
            }
        )
    }
}

@Composable
private fun BlurShieldTopHeader(onNavigateBack: () -> Unit) {
    val noorColors = LocalNoorColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = noorColors.glassSurface,
            border = BorderStroke(0.8.dp, noorColors.glassBorder)
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("blur_shield_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع",
                    tint = noorColors.goldPrimary
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "درع التغبيش الذكي",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.textPrimary
            )
            Text(
                text = "غضّ البصر وحماية التركيز فوق التطبيقات محلياً",
                style = MaterialTheme.typography.bodySmall,
                color = noorColors.textSecondary
            )
        }
        LuminousPillBadge(
            text = "محلي ١٠٠٪",
            containerColor = noorColors.emeraldAccent.copy(alpha = 0.14f),
            contentColor = noorColors.emeraldAccent
        )
    }
}

@Composable
private fun BlurShieldStatusCard(
    uiState: BlurShieldUiState,
    onToggleShield: (Boolean) -> Unit,
    onOpenDisclosure: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val statusLabel = when (uiState.serviceStatus) {
        BlurShieldServiceStatus.INACTIVE -> "الدرع متوقف حالياً"
        BlurShieldServiceStatus.WAITING_FOR_PERMISSIONS -> "بانتظار تفعيل الصلاحيات"
        BlurShieldServiceStatus.ACTIVE_MONITORING -> "نشط • يراقب الشاشة محلياً"
        BlurShieldServiceStatus.ACTIVE_SHIELDING -> "نشط • يحجب ${uiState.activeRegionsCount} منطقة الآن"
        BlurShieldServiceStatus.PEEKING_TEMPORARILY -> "كشف مؤقت للمعاينة…"
    }

    SanctuaryCard(
        highlighted = uiState.isShieldActive,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = (if (uiState.isShieldActive) noorColors.emeraldAccent else noorColors.goldPrimary)
                        .copy(alpha = 0.16f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.isShieldActive) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (uiState.isShieldActive) noorColors.emeraldAccent else noorColors.goldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (uiState.isShieldActive) "الحماية مفعّلة" else "تشغيل درع التغبيش",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.isShieldActive) noorColors.emeraldAccent else noorColors.textSecondary
                    )
                }
            }
            Switch(
                checked = uiState.isShieldActive,
                onCheckedChange = onToggleShield,
                modifier = Modifier.testTag("blur_shield_master_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                    checkedTrackColor = noorColors.emeraldAccent
                )
            )
        }

        AnimatedVisibility(visible = uiState.isShieldActive && uiState.lastInferenceMs > 0L) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LuminousPillBadge(
                        text = "السرعة: ${uiState.lastInferenceMs} ms",
                        containerColor = noorColors.goldPrimary.copy(alpha = 0.12f),
                        contentColor = noorColors.goldPrimary
                    )
                    LuminousPillBadge(
                        text = "${uiState.settings.targetFps} إطار/ث",
                        containerColor = noorColors.emeraldAccent.copy(alpha = 0.12f),
                        contentColor = noorColors.emeraldAccent
                    )
                }
            }
        }

        AnimatedVisibility(visible = !uiState.hasOverlayPermission) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenDisclosure,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text("مراجعة الصلاحيات وتفعيل الإذن أولاً", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProtectionModesCard(
    selectedMode: ProtectionMode,
    isPinSet: Boolean,
    isSettingsLocked: Boolean,
    onSelectMode: (ProtectionMode) -> Unit,
    onSetupOrChangePin: () -> Unit,
    onToggleLock: () -> Unit
) {
    val noorColors = LocalNoorColors.current

    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "وضع الحماية والفلترة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.textPrimary
            )
            if (selectedMode == ProtectionMode.KIDS_LOCK) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = noorColors.goldPrimary.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleLock)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isSettingsLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isSettingsLocked) "مقفل بـ PIN" else "قفل الآن",
                            style = MaterialTheme.typography.labelMedium,
                            color = noorColors.goldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ProtectionMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) {
                        noorColors.emeraldAccent.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.dp else 0.75.dp,
                        color = if (isSelected) noorColors.emeraldAccent else noorColors.glassBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("blur_mode_${mode.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelectMode(mode) },
                            colors = RadioButtonDefaults.colors(selectedColor = noorColors.emeraldAccent)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.titleArabic,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = mode.subtitleArabic,
                                style = MaterialTheme.typography.bodySmall,
                                color = noorColors.textSecondary
                            )
                        }
                        if (mode == ProtectionMode.KIDS_LOCK) {
                            Icon(
                                imageVector = Icons.Rounded.ChildCare,
                                contentDescription = null,
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSetupOrChangePin,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.8.dp, noorColors.glassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isPinSet) "تغيير رمز PIN لوضع العائلة" else "إعداد رمز PIN لوضع العائلة")
        }
    }
}

@Composable
private fun BlurShieldTuningCard(
    uiState: BlurShieldUiState,
    onSetFrameIntervalMs: (Long) -> Unit,
    onSetBlurIntensity: (Float) -> Unit,
    onToggleHoldToPeek: (Boolean) -> Unit
) {
    val noorColors = LocalNoorColors.current

    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "الأداء وكشف المعاينة",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = noorColors.textPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))

        // FPS / Battery Interval Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = noorColors.goldPrimary, modifier = Modifier.size(18.dp))
                Text(
                    text = "معدل الفحص الذكي (توفير البطارية)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = noorColors.textPrimary
                )
            }
            Text(
                text = "${uiState.settings.targetFps} إطار/ث",
                style = MaterialTheme.typography.labelLarge,
                color = noorColors.goldPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = uiState.settings.targetFps.toFloat(),
            onValueChange = { fps ->
                val clampedFps = fps.roundToLong().coerceIn(1L, 8L)
                onSetFrameIntervalMs((1000L / clampedFps).coerceIn(120L, 1000L))
            },
            valueRange = 1f..8f,
            steps = 6,
            colors = SliderDefaults.colors(
                thumbColor = noorColors.goldPrimary,
                activeTrackColor = noorColors.emeraldAccent
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Blur Intensity Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "كثافة التغبيش والحجب",
                style = MaterialTheme.typography.bodyMedium,
                color = noorColors.textPrimary
            )
            Text(
                text = "${(uiState.settings.blurIntensity * 100).toInt()}٪",
                style = MaterialTheme.typography.labelLarge,
                color = noorColors.emeraldAccent,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = uiState.settings.blurIntensity,
            onValueChange = onSetBlurIntensity,
            valueRange = 0.40f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = noorColors.emeraldAccent,
                activeTrackColor = noorColors.emeraldAccent
            )
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.RemoveRedEye, contentDescription = null, tint = noorColors.goldPrimary, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = "كشف مؤقت بضغطة مطولة (Hold to Peek)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary
                    )
                    Text(
                        text = "يسمح برفع التغبيش لثوانٍ أثناء الضغط ثم يعود تلقائياً",
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary
                    )
                }
            }
            Switch(
                checked = uiState.settings.holdToPeekEnabled,
                onCheckedChange = onToggleHoldToPeek,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                    checkedTrackColor = noorColors.emeraldAccent
                )
            )
        }
    }
}

@Composable
private fun KidsPinEntryDialog(
    title: String,
    subtitle: String,
    errorMessage: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pinText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pinText,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            pinText = input
                        }
                    },
                    label = { Text("رمز PIN (٤ أرقام)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorMessage != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pinText) },
                enabled = pinText.length == 4
            ) {
                Text("تأكيد")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
