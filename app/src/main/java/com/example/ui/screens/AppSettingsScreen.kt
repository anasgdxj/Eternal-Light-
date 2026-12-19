package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateUiState
import com.example.domain.engine.AmbientSoundState
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.components.SettingsMushafFontRows
import com.example.ui.components.SettingsUpdateRows
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.NoorUiFont
import java.io.File

private const val NOOR_WEBSITE_URL = "https://noor-alabad.pages.dev/"
private const val NOOR_DOWNLOAD_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk"
private const val DEVELOPER_INSTAGRAM_URL = "https://www.instagram.com/anasgdxj/"
private const val DEVELOPER_YOUTUBE_URL = "https://www.youtube.com/@anasgdxj"
private const val DEVELOPER_TELEGRAM_URL = "https://t.me/Lightforever0"

@Composable
fun AppSettingsScreen(
    selectedFontId: String,
    onSelectFont: (String) -> Unit,
    onNavigateBack: () -> Unit,
    updateState: AppUpdateUiState = AppUpdateUiState(),
    onCheckUpdates: () -> Unit = {},
    onDownloadUpdate: () -> Unit = {},
    lightingMode: NoorLightingMode = NoorLightingMode.SACRED_NIGHT,
    onSelectLightingMode: (NoorLightingMode) -> Unit = {},
    quranFontSizeSp: Float = 24f,
    onAdjustQuranFontSize: (Float) -> Unit = {},
    continuousMushafMode: Boolean = false,
    onToggleContinuousMushaf: () -> Unit = {},
    smartHapticsEnabled: Boolean = true,
    onSetSmartHapticsEnabled: (Boolean) -> Unit = {},
    ambientSoundState: AmbientSoundState = AmbientSoundState(),
    onToggleAmbientMute: () -> Unit = {},
    onCycleAmbientSoundscape: () -> Unit = {},
    activeRemindersCount: Int = 0,
    onOpenReminders: () -> Unit = {},
    onOpenBlurShield: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val noorColors = LocalNoorColors.current

    var requiresInstallPermission by remember { mutableStateOf(false) }
    var installLaunchFailed by remember { mutableStateOf(false) }
    var pendingInstallApk by remember { mutableStateOf<File?>(null) }

    BackHandler(onBack = onNavigateBack)

    fun launchApkInstaller(apkFile: File) {
        if (!apkFile.isFile || apkFile.length() == 0L) {
            pendingInstallApk = null
            requiresInstallPermission = false
            installLaunchFailed = false
            onCheckUpdates()
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                requiresInstallPermission = true
                pendingInstallApk = apkFile
                return
            }

            requiresInstallPermission = false
            pendingInstallApk = null
            val apkUri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            installLaunchFailed = false
        } catch (_: Exception) {
            installLaunchFailed = true
        }
    }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
        ) {
            requiresInstallPermission = false
            pendingInstallApk?.let { apk ->
                launchApkInstaller(apk)
            }
        }
    }

    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                installPermissionLauncher.launch(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        }
    }

    // Re-check install permission automatically on resume in case user returned via system back
    DisposableEffect(lifecycleOwner, pendingInstallApk) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && requiresInstallPermission) {
                val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    context.packageManager.canRequestPackageInstalls()
                if (granted) {
                    requiresInstallPermission = false
                    pendingInstallApk?.let { apk ->
                        if (apk.exists()) {
                            launchApkInstaller(apk)
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (updateState.checkResult == null && !updateState.isChecking) {
            onCheckUpdates()
        }
    }

    fun openExternalUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    fun shareApplication() {
        val shareText = buildString {
            appendLine("نُور الأَبَد — رفيق القرآن الكريم والأذكار ومواقيت الصلاة.")
            appendLine()
            appendLine("الموقع الرسمي:")
            appendLine(NOOR_WEBSITE_URL)
            appendLine()
            appendLine("تنزيل أحدث إصدار Android:")
            appendLine(NOOR_DOWNLOAD_URL)
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "نُور الأَبَد — القرآن والذكر")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "مشاركة نُور الأَبَد"))
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            // Top Sanctuary Settings Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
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
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "العودة إلى البوابة",
                            tint = noorColors.goldPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الإعدادات وعن التطبيق",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary
                    )
                    Text(
                        text = "التحديث الآمن، المظهر، الخطوط، وتفضيلات الذكر",
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        SettingsUpdateRows(
                            updateState = updateState,
                            requiresInstallPermission = requiresInstallPermission,
                            installLaunchFailed = installLaunchFailed,
                            onCheckUpdates = {
                                installLaunchFailed = false
                                onCheckUpdates()
                            },
                            onDownloadUpdate = {
                                installLaunchFailed = false
                                onDownloadUpdate()
                            },
                            onInstallUpdate = { apk ->
                                launchApkInstaller(apk)
                                if (requiresInstallPermission) {
                                    openInstallPermissionSettings()
                                }
                            },
                            onOpenInstallPermissionSettings = ::openInstallPermissionSettings,
                            onOpenBrowserDownload = {
                                openExternalUrl(AppUpdateChecker.WEBSITE_DOWNLOAD_PAGE_URL)
                            }
                        )
                    }
                }

                item {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "المظهر والخطوط",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NoorLightingMode.entries.forEach { mode ->
                                val selected = mode == lightingMode
                                OutlinedButton(
                                    onClick = { onSelectLightingMode(mode) },
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) noorColors.goldPrimary else noorColors.glassBorder
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = mode.arabicLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) noorColors.goldPrimary else noorColors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NoorUiFont.entries.take(3).forEach { font ->
                                val selected = font.id == selectedFontId
                                OutlinedButton(
                                    onClick = { onSelectFont(font.id) },
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) noorColors.emeraldAccent else noorColors.glassBorder
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = font.labelArabic,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) noorColors.emeraldAccent else noorColors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "القراءة والذكر والتنبيهات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        SettingsMushafFontRows(
                            quranFontSizeSp = quranFontSizeSp,
                            onAdjustQuranFontSize = onAdjustQuranFontSize
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onToggleContinuousMushaf,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, noorColors.glassBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (continuousMushafMode) "مصحف متصل" else "آية بآية",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { onSetSmartHapticsEnabled(!smartHapticsEnabled) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, noorColors.glassBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (smartHapticsEnabled) "الاهتزاز: مفعّل" else "الاهتزاز: متوقف",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenReminders,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("إدارة التذكيرات (${activeRemindersCount})")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onToggleAmbientMute,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, noorColors.glassBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (ambientSoundState.isMuted) "الصوت الهادئ: مكتوم" else "الصوت الهادئ: نشط",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onCycleAmbientSoundscape,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, noorColors.glassBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "تغيير المشهد الصوتي",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                item {
                    SanctuaryCard(
                        onClick = onOpenBlurShield,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_blur_shield_row")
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
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = noorColors.emeraldAccent
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "درع التغبيش الذكي",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.textPrimary
                                    )
                                    Text(
                                        text = "حماية البصر فوق التطبيقات بمعالجة محلية ١٠٠٪",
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
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "شارك نُور الأَبَد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "أرسل الموقع الرسمي ورابط تنزيل أحدث نسخة مباشرة إلى العائلة والأصدقاء.",
                            style = MaterialTheme.typography.bodySmall,
                            color = noorColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = ::shareApplication,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_share_app_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = noorColors.goldPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("مشاركة رابط التطبيق والتنزيل", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { openExternalUrl(NOOR_WEBSITE_URL) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_official_website_button"),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, noorColors.glassBorder)
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("فتح الموقع الرسمي")
                        }
                    }
                }

                item {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "عن التطبيق",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            LuminousPillBadge(text = "صدقة جارية")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "نُور الأَبَد",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldPrimary
                        )
                        Text(
                            text = "المطوّر: anasgdxj",
                            style = MaterialTheme.typography.bodyMedium,
                            color = noorColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "تابع قنوات المطوّر الرسمية لمعرفة التحديثات والإضافات الجديدة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = noorColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { openExternalUrl(DEVELOPER_INSTAGRAM_URL) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_dev_instagram_button"),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, noorColors.glassBorder)
                            ) {
                                Text("إنستغرام", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { openExternalUrl(DEVELOPER_YOUTUBE_URL) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_dev_youtube_button"),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, noorColors.glassBorder)
                            ) {
                                Text("يوتيوب", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { openExternalUrl(DEVELOPER_TELEGRAM_URL) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_dev_telegram_button"),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, noorColors.glassBorder)
                            ) {
                                Text("تيليغرام", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                item {
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(24.dp)
                    )
                }
            }
        }
    }
}
