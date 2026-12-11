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
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.backup.BackupRestoreSummary
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateUiState
import com.example.domain.engine.AmbientSoundState
import com.example.domain.icons.AppIconSwitchManager
import com.example.domain.icons.NoorAppIconStyle
import com.example.ui.components.DeveloperDuaPreferences
import com.example.ui.components.DeveloperDuaSettingsSection
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.components.SettingsAppIconCard
import com.example.ui.components.SettingsAppearanceAndFontsCard
import com.example.ui.components.SettingsBackupCard
import com.example.ui.components.SettingsReadingAndDhikrCard
import com.example.ui.components.SettingsUpdateCard
import com.example.ui.components.SettingsTelemetryCard
import com.example.ui.components.LanguageSettingsCard
import com.example.R
import com.example.ui.icons.NoorIcons
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import kotlinx.coroutines.launch
import java.io.File

private const val NOOR_WEBSITE_URL = "https://noor-alabad.pages.dev/"
private const val NOOR_PRIVACY_URL = "https://noor-alabad.pages.dev/privacy"
private const val NOOR_DOWNLOAD_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk"
private const val DEVELOPER_INSTAGRAM_URL = "https://www.instagram.com/anasgdxj/"
private const val DEVELOPER_YOUTUBE_URL = "https://www.youtube.com/@anasgdxj"
private const val DEVELOPER_TELEGRAM_URL = "https://t.me/Lightforever0"

@Composable
fun AppSettingsScreen(
    selectedFontId: String,
    onSelectFont: (String) -> Unit,
    onNavigateBack: () -> Unit,
    selectedLanguageTag: String = "system",
    onSelectLanguage: (String) -> Unit = {},
    updateState: AppUpdateUiState = AppUpdateUiState(),
    onCheckUpdates: () -> Unit = {},
    onDownloadUpdate: () -> Unit = {},
    lightingMode: NoorLightingMode = NoorLightingMode.SACRED_NIGHT,
    onSelectLightingMode: (NoorLightingMode) -> Unit = {},
    quranFontSizeSp: Float = 24f,
    onAdjustQuranFontSize: (Float) -> Unit = {},
    continuousMushafMode: Boolean = false,
    onToggleContinuousMushaf: () -> Unit = {},
    quranSepiaMode: Boolean = false,
    onToggleQuranSepia: () -> Unit = {},
    smartHapticsEnabled: Boolean = true,
    onSetSmartHapticsEnabled: (Boolean) -> Unit = {},
    ambientSoundState: AmbientSoundState = AmbientSoundState(),
    onToggleAmbientMute: () -> Unit = {},
    onCycleAmbientSoundscape: () -> Unit = {},
    activeRemindersCount: Int = 0,
    onOpenReminders: () -> Unit = {},
    telemetryEnabled: Boolean = false,
    onSetTelemetryEnabled: (Boolean) -> Unit = {},
    onExportBackupJson: suspend () -> String = { "" },
    onImportBackupJson: suspend (String) -> Result<BackupRestoreSummary> = {
        Result.failure(IllegalStateException("غير مدعوم"))
    }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val noorColors = LocalNoorColors.current
    val scope = rememberCoroutineScope()

    var requiresInstallPermission by remember { mutableStateOf(false) }
    var installLaunchFailed by remember { mutableStateOf(false) }
    var pendingInstallApk by remember { mutableStateOf<File?>(null) }
    var backupFeedback by remember { mutableStateOf<String?>(null) }
    var backupIsError by remember { mutableStateOf(false) }
    var developerDuaBannerEnabled by remember {
        mutableStateOf(DeveloperDuaPreferences.isBannerEnabled(context))
    }
    var developerDuaAmeenCount by remember {
        mutableStateOf(DeveloperDuaPreferences.getAmeenCount(context))
    }
    var activeIconStyle by remember {
        mutableStateOf(AppIconSwitchManager.currentActiveStyle(context))
    }
    var iconSwitchFeedback by remember { mutableStateOf<String?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("تعذر فتح ملف التصدير")
                }.onSuccess {
                    backupIsError = false
                    backupFeedback = "تم حفظ النسخة الاحتياطية بنجاح."
                }.onFailure {
                    backupIsError = true
                    backupFeedback = "تعذر تصدير النسخة الاحتياطية."
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("تعذر قراءة الملف")
                    onImportBackupJson(raw).getOrThrow()
                }.onSuccess { summary ->
                    backupIsError = false
                    backupFeedback = "تمت الاستعادة بنجاح: ${summary.restoredJournalEntries} خاطرة، ${summary.mergedBookmarkedAyahs} آية محفوظة، و${summary.mergedCompletedJuz} جزء ختمة."
                }.onFailure { err ->
                    backupIsError = true
                    backupFeedback = err.message ?: "تعذر استعادة الملف المختار."
                }
            }
        }
    }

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
                            contentDescription = stringResource(R.string.settings_back),
                            tint = noorColors.goldPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    shape = CircleShape,
                    color = noorColors.goldPrimary.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = NoorIcons.IslamicRosetteSettings,
                            contentDescription = null,
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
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
                    LanguageSettingsCard(
                        selectedLanguageTag = selectedLanguageTag,
                        onSelectLanguage = onSelectLanguage
                    )
                }

                item {
                    SettingsUpdateCard(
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

                item {
                    SettingsAppearanceAndFontsCard(
                        lightingMode = lightingMode,
                        onSelectLightingMode = onSelectLightingMode,
                        selectedFontId = selectedFontId,
                        onSelectFont = onSelectFont
                    )
                }

                item {
                    SettingsAppIconCard(
                        activeIconStyle = activeIconStyle,
                        onSelectIconStyle = { style ->
                            if (AppIconSwitchManager.applyStyle(context, style)) {
                                activeIconStyle = style
                                iconSwitchFeedback = "تم تغيير أيقونة التطبيق إلى «${style.titleArabic}». قد يستغرق مشغّل النظام ثواني لتحديث الرمز."
                            }
                        },
                        iconFeedback = iconSwitchFeedback
                    )
                }

                item {
                    SettingsReadingAndDhikrCard(
                        quranFontSizeSp = quranFontSizeSp,
                        onAdjustQuranFontSize = onAdjustQuranFontSize,
                        continuousMushafMode = continuousMushafMode,
                        onToggleContinuousMushaf = onToggleContinuousMushaf,
                        quranSepiaMode = quranSepiaMode,
                        onToggleQuranSepia = onToggleQuranSepia,
                        smartHapticsEnabled = smartHapticsEnabled,
                        onSetSmartHapticsEnabled = onSetSmartHapticsEnabled,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = onToggleAmbientMute,
                        onCycleAmbientSoundscape = onCycleAmbientSoundscape,
                        activeRemindersCount = activeRemindersCount,
                        onOpenReminders = onOpenReminders
                    )
                }

                item {
                    SettingsBackupCard(
                        onExportBackup = {
                            exportBackupLauncher.launch("noor-al-abad-backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        backupFeedback = backupFeedback,
                        backupIsError = backupIsError
                    )
                }

                item {
                    SettingsTelemetryCard(
                        enabled = telemetryEnabled,
                        onEnabledChange = onSetTelemetryEnabled
                    )
                }

                item {
                    NoorPlusAccountSection()
                }

                item {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.settings_share_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.settings_share_desc),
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
                            Text(stringResource(R.string.settings_share_download), fontWeight = FontWeight.Bold)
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
                            Text(stringResource(R.string.settings_open_website))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { openExternalUrl(NOOR_PRIVACY_URL) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_privacy_policy_button"),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, noorColors.glassBorder)
                        ) {
                            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_privacy))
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
                                text = stringResource(R.string.settings_about),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            LuminousPillBadge(text = stringResource(R.string.settings_ongoing_charity))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "نُور الأَبَد",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_developer),
                            style = MaterialTheme.typography.bodyMedium,
                            color = noorColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        DeveloperDuaSettingsSection(
                            bannerEnabled = developerDuaBannerEnabled,
                            ameenCount = developerDuaAmeenCount,
                            onToggleBannerEnabled = { enabled ->
                                developerDuaBannerEnabled = enabled
                                DeveloperDuaPreferences.setBannerEnabled(context, enabled)
                            },
                            onSayAmeen = {
                                developerDuaAmeenCount = DeveloperDuaPreferences.recordAmeen(context)
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.settings_follow_developer),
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
                                Text(stringResource(R.string.settings_instagram), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                Text(stringResource(R.string.settings_youtube), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                Text(stringResource(R.string.settings_telegram), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
