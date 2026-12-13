package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.backup.BackupRestoreSummary
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateUiState
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.SmartHapticEngine
import com.example.domain.icons.AppIconSwitchManager
import com.example.membership.MembershipCachePolicy
import com.example.membership.MembershipEffectiveStatus
import com.example.membership.MembershipUiState
import com.example.ui.components.DeveloperDuaPreferences
import com.example.ui.components.DeveloperDuaSettingsSection
import com.example.ui.components.EditorialSegmentedControl
import com.example.ui.components.GroupedHairlineDivider
import com.example.ui.components.GroupedSectionHeader
import com.example.ui.components.GroupedSettingRow
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.GroupedSwitchRow
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SettingsBackupRows
import com.example.ui.components.SettingsFontAndIconDrawer
import com.example.ui.components.SettingsMushafFontRows
import com.example.ui.components.SettingsUpdateRows
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AnasqorLargeTitleHeader
import com.example.ui.theme.AnasqorStickyCollapsedBar
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.NoorUiFont
import com.example.ui.theme.rememberIsHeaderCollapsed
import com.example.ui.theme.resolveIsSacredNight
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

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
    appLanguage: AppLanguage = AppLanguage.AR,
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    uiTextScale: Float = 1.0f,
    onSelectUiTextScale: (Float) -> Unit = {},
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
        Result.failure(IllegalStateException("Unsupported"))
    },
    membershipState: MembershipUiState = MembershipUiState(),
    onOpenAnasqorPlus: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var appearanceAdvancedExpanded by rememberSaveable { mutableStateOf(false) }
    var bottomAdvancedExpanded by rememberSaveable { mutableStateOf(false) }

    var requiresInstallPermission by remember { mutableStateOf(false) }
    var installLaunchFailed by remember { mutableStateOf(false) }
    var pendingInstallApk by remember { mutableStateOf<File?>(null) }

    var isBackupBusy by remember { mutableStateOf(false) }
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
                isBackupBusy = true
                runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error(strings.backupExportError)
                }.onSuccess {
                    backupIsError = false
                    backupFeedback = strings.backupExportSuccess
                }.onFailure {
                    backupIsError = true
                    backupFeedback = strings.backupExportError
                }
                isBackupBusy = false
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBackupBusy = true
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error(strings.backupImportErrorFallback)
                    onImportBackupJson(raw).getOrThrow()
                }.onSuccess { summary ->
                    backupIsError = false
                    backupFeedback = if (appLanguage == AppLanguage.AR) {
                        "تمت الاستعادة بنجاح: ${summary.restoredJournalEntries} خاطرة، ${summary.mergedBookmarkedAyahs} آية محفوظة، و${summary.mergedCompletedJuz} جزء ختمة."
                    } else {
                        "Restored ${summary.restoredJournalEntries} reflections, ${summary.mergedBookmarkedAyahs} bookmarks, and ${summary.mergedCompletedJuz} Khatmah parts."
                    }
                }.onFailure { err ->
                    backupIsError = true
                    backupFeedback = err.message ?: strings.backupImportErrorFallback
                }
                isBackupBusy = false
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
            pendingInstallApk?.let { apk -> launchApkInstaller(apk) }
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

    DisposableEffect(lifecycleOwner, pendingInstallApk) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && requiresInstallPermission) {
                val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    context.packageManager.canRequestPackageInstalls()
                if (granted) {
                    requiresInstallPermission = false
                    pendingInstallApk?.let { apk ->
                        if (apk.exists()) launchApkInstaller(apk)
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
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    fun shareApplication() {
        val shareText = buildString {
            appendLine("${strings.appName} — ${strings.appTagline}")
            appendLine()
            appendLine("${strings.officialWebsiteTitle}: $NOOR_WEBSITE_URL")
            appendLine("APK: $NOOR_DOWNLOAD_URL")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, strings.appName)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching { context.startActivity(Intent.createChooser(sendIntent, strings.shareAppTitle)) }
    }

    val textScalePresets = listOf(0.90f, 1.0f, 1.10f, 1.20f)
    val textScaleLabels = listOf(
        strings.textSizeSmall,
        strings.textSizeDefault,
        strings.textSizeLarge,
        strings.textSizeExtraLarge
    )
    val selectedScaleIndex = textScalePresets.indices.minByOrNull { idx ->
        abs(textScalePresets[idx] - uiTextScale)
    } ?: 1

    val listState = rememberLazyListState()
    val isHeaderCollapsed = rememberIsHeaderCollapsed(listState, thresholdPx = 64)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "settings_large_title", contentType = "large_title") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                SmartHapticEngine.triggerUiTick(context)
                                onNavigateBack()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = noorColors.goldPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    AnasqorLargeTitleHeader(
                        title = strings.settingsTitle,
                        subtitle = strings.settingsSubtitle,
                        isCollapsed = isHeaderCollapsed
                    )
                }
            }

            // 0. ANASQOR PLUS Membership Entry
            item {
                    val badgeText = when (membershipState.effectiveStatus) {
                        MembershipEffectiveStatus.ACTIVE -> strings.plusStatusActiveBadge
                        MembershipEffectiveStatus.EXPIRED -> strings.plusStatusExpiredBadge
                        MembershipEffectiveStatus.REVOKED -> strings.plusStatusRevokedBadge
                        MembershipEffectiveStatus.DISABLED -> strings.plusStatusDisabledBadge
                        MembershipEffectiveStatus.FREE -> strings.plusStatusFreeBadge
                    }
                    val subtitle = if (membershipState.isSignedIn) {
                        "${membershipState.email} • ${if (appLanguage == AppLanguage.AR) membershipState.planNameAr else membershipState.planNameEn}"
                    } else if (membershipState.isPlusActive) {
                        strings.plusSettingsSubtitleActive
                    } else {
                        strings.plusSettingsSubtitleFree
                    }
                    GroupedSettingsCard {
                        GroupedSettingRow(
                            title = strings.plusSettingsTitle,
                            subtitle = subtitle,
                            icon = Icons.Rounded.WorkspacePremium,
                            showChevron = true,
                            onClick = onOpenAnasqorPlus,
                            modifier = Modifier.testTag("settings_open_plus_row"),
                            trailingContent = {
                                LuminousPillBadge(
                                    text = badgeText,
                                    containerColor = if (membershipState.isPlusActive) {
                                        noorColors.goldPrimary.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (membershipState.isPlusActive) {
                                        noorColors.goldPrimary
                                    } else {
                                        noorColors.textSecondary
                                    }
                                )
                            }
                        )
                    }
                }

                // 1. Language (Strict Bilingual Segmented Control ONLY: العربية | English)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSectionHeader(title = strings.sectionLanguage)
                        GroupedSettingsCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = strings.languageDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.textSecondary
                                )
                                EditorialSegmentedControl(
                                    options = listOf(AppLanguage.AR.displayLabel, AppLanguage.EN.displayLabel),
                                    selectedIndex = if (appLanguage == AppLanguage.AR) 0 else 1,
                                    onSelect = { index ->
                                        onSelectAppLanguage(if (index == 0) AppLanguage.AR else AppLanguage.EN)
                                    },
                                    testTagPrefix = "settings_language_segmented"
                                )
                            }
                        }
                    }
                }

                // 2. Appearance (Dark Mode, Text Size, Primary Font, + Collapsible Advanced row)
                item {
                    val isDarkEffective = resolveIsSacredNight(lightingMode)
                    val activeFont = NoorUiFont.fromId(selectedFontId)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSectionHeader(title = strings.sectionAppearance)
                        GroupedSettingsCard {
                            GroupedSwitchRow(
                                title = strings.darkModeTitle,
                                subtitle = when (lightingMode) {
                                    NoorLightingMode.SACRED_NIGHT -> strings.darkModeSubtitleDark
                                    NoorLightingMode.MORNING_LIGHT -> strings.darkModeSubtitleLight
                                    NoorLightingMode.AUTO_TIME -> strings.darkModeSubtitleAuto
                                },
                                checked = isDarkEffective,
                                onCheckedChange = { dark ->
                                    onSelectLightingMode(
                                        if (dark) NoorLightingMode.SACRED_NIGHT else NoorLightingMode.MORNING_LIGHT
                                    )
                                },
                                icon = Icons.Rounded.DarkMode,
                                switchTestTag = "settings_dark_mode_switch"
                            )
                            GroupedHairlineDivider()
                            GroupedSwitchRow(
                                title = strings.followTimeOfDayTitle,
                                checked = lightingMode == NoorLightingMode.AUTO_TIME,
                                onCheckedChange = { auto ->
                                    onSelectLightingMode(
                                        if (auto) NoorLightingMode.AUTO_TIME
                                        else if (isDarkEffective) NoorLightingMode.SACRED_NIGHT
                                        else NoorLightingMode.MORNING_LIGHT
                                    )
                                },
                                icon = Icons.Rounded.Brightness4,
                                switchTestTag = "settings_auto_time_switch"
                            )
                            GroupedHairlineDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = strings.textSizeTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = noorColors.textPrimary
                                )
                                EditorialSegmentedControl(
                                    options = textScaleLabels,
                                    selectedIndex = selectedScaleIndex,
                                    onSelect = { idx -> onSelectUiTextScale(textScalePresets[idx]) },
                                    testTagPrefix = "settings_text_scale"
                                )
                            }
                            GroupedHairlineDivider()
                            GroupedSettingRow(
                                title = strings.primaryFontTitle,
                                valueText = strings.fontLabel(activeFont),
                                icon = Icons.Rounded.FontDownload,
                                accentValue = activeFont == NoorUiFont.IBM_PLEX,
                                onClick = { onSelectFont(NoorUiFont.IBM_PLEX.id) }
                            )
                            GroupedHairlineDivider()
                            GroupedSettingRow(
                                title = strings.appearanceAdvancedRow,
                                icon = Icons.Rounded.Tune,
                                onClick = { appearanceAdvancedExpanded = !appearanceAdvancedExpanded },
                                modifier = Modifier.testTag("settings_appearance_advanced_toggle"),
                                trailingContent = {
                                    Icon(
                                        imageVector = if (appearanceAdvancedExpanded) {
                                            Icons.Rounded.ExpandLess
                                        } else {
                                            Icons.Rounded.ExpandMore
                                        },
                                        contentDescription = null,
                                        tint = noorColors.textSecondary
                                    )
                                }
                            )
                            AnimatedVisibility(visible = appearanceAdvancedExpanded) {
                                Column {
                                    GroupedHairlineDivider()
                                    SettingsFontAndIconDrawer(
                                        selectedFontId = selectedFontId,
                                        onSelectFont = onSelectFont,
                                        activeIconStyle = activeIconStyle,
                                        onSelectIconStyle = { style ->
                                            if (!MembershipCachePolicy.isAppIconAllowed(style, membershipState.isPlusActive)) {
                                                onOpenAnasqorPlus()
                                            } else if (AppIconSwitchManager.applyStyle(context, style)) {
                                                activeIconStyle = style
                                                iconSwitchFeedback = "${strings.appIconChangedPrefix} «${strings.iconTitle(style)}»"
                                            }
                                        },
                                        iconFeedback = iconSwitchFeedback,
                                        isPlusActive = membershipState.isPlusActive,
                                        onRequirePlus = onOpenAnasqorPlus
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Reading and Dhikr
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSectionHeader(title = strings.sectionReadingDhikr)
                        GroupedSettingsCard {
                            GroupedSwitchRow(
                                title = strings.connectedMushafTitle,
                                subtitle = strings.connectedMushafSubtitle,
                                checked = continuousMushafMode,
                                onCheckedChange = { onToggleContinuousMushaf() },
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                switchTestTag = "settings_continuous_mushaf_switch"
                            )
                            GroupedHairlineDivider()
                            GroupedSwitchRow(
                                title = strings.mushafPaperModeTitle,
                                subtitle = strings.mushafPaperModeSubtitle,
                                checked = quranSepiaMode,
                                onCheckedChange = { onToggleQuranSepia() },
                                icon = Icons.Rounded.AutoStories,
                                switchTestTag = "settings_quran_sepia_switch"
                            )
                            GroupedHairlineDivider()
                            GroupedSwitchRow(
                                title = strings.tasbihHapticsTitle,
                                subtitle = strings.tasbihHapticsSubtitle,
                                checked = smartHapticsEnabled,
                                onCheckedChange = onSetSmartHapticsEnabled,
                                icon = Icons.Rounded.Vibration,
                                switchTestTag = "settings_smart_haptics_switch"
                            )
                        }
                    }
                }

                // 4. Notifications and Sound
                item {
                    val isSoundOn = !ambientSoundState.isMuted
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSectionHeader(title = strings.sectionNotificationsSound)
                        GroupedSettingsCard {
                            GroupedSettingRow(
                                title = strings.remindersRowTitle,
                                valueText = if (activeRemindersCount > 0) {
                                    "$activeRemindersCount ${strings.remindersRowActiveFormat}"
                                } else {
                                    strings.remindersRowNone
                                },
                                accentValue = activeRemindersCount > 0,
                                icon = Icons.Rounded.NotificationsNone,
                                showChevron = true,
                                onClick = onOpenReminders,
                                modifier = Modifier.testTag("settings_open_reminders_row")
                            )
                            GroupedHairlineDivider()
                            GroupedSwitchRow(
                                title = strings.quietAmbientTitle,
                                subtitle = if (isSoundOn) {
                                    "${strings.quietAmbientSubtitleOn} • ${strings.soundscapeTitle(ambientSoundState.soundscape)}"
                                } else {
                                    strings.quietAmbientSubtitleOff
                                },
                                checked = isSoundOn,
                                onCheckedChange = { onToggleAmbientMute() },
                                icon = if (isSoundOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                switchTestTag = "settings_ambient_mute_switch"
                            )
                            AnimatedVisibility(visible = isSoundOn) {
                                Column {
                                    GroupedHairlineDivider()
                                    GroupedSettingRow(
                                        title = strings.cycleAmbientButton,
                                        valueText = strings.soundscapeTitle(ambientSoundState.soundscape),
                                        accentValue = true,
                                        showChevron = true,
                                        onClick = onCycleAmbientSoundscape,
                                        modifier = Modifier.testTag("settings_ambient_cycle_row")
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. About (Version & Build, Privacy Policy, Share App [Primary Gold], Official Website, Developer)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSectionHeader(title = strings.sectionAbout)
                        GroupedSettingsCard {
                            GroupedSettingRow(
                                title = strings.versionBuildTitle,
                                valueText = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                icon = Icons.Rounded.Info
                            )
                            GroupedHairlineDivider()
                            GroupedSettingRow(
                                title = strings.privacyPolicyTitle,
                                icon = Icons.Rounded.PrivacyTip,
                                showChevron = true,
                                onClick = { openExternalUrl(NOOR_PRIVACY_URL) },
                                modifier = Modifier.testTag("settings_privacy_policy_button")
                            )
                            GroupedHairlineDivider()
                            GroupedSettingRow(
                                title = strings.officialWebsiteTitle,
                                icon = Icons.Rounded.Language,
                                showChevron = true,
                                onClick = { openExternalUrl(NOOR_WEBSITE_URL) },
                                modifier = Modifier.testTag("settings_official_website_button")
                            )
                            GroupedHairlineDivider()
                            GroupedSettingRow(
                                title = strings.developerTitle,
                                valueText = strings.developerName
                            )
                            GroupedHairlineDivider()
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
                            GroupedHairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { openExternalUrl(DEVELOPER_INSTAGRAM_URL) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.75.dp, noorColors.glassBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_dev_instagram_button")
                                ) {
                                    Text(strings.channelInstagram, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { openExternalUrl(DEVELOPER_YOUTUBE_URL) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.75.dp, noorColors.glassBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_dev_youtube_button")
                                ) {
                                    Text(strings.channelYoutube, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { openExternalUrl(DEVELOPER_TELEGRAM_URL) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.75.dp, noorColors.glassBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_dev_telegram_button")
                                ) {
                                    Text(strings.channelTelegram, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            GroupedHairlineDivider()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Button(
                                    onClick = ::shareApplication,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = noorColors.goldPrimary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_share_app_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.shareAppTitle, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 6. Advanced (Collapsed at bottom by default: Backup & Restore, Mushaf font size, Updates, Telemetry)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSettingsCard {
                            GroupedSettingRow(
                                title = strings.sectionAdvanced,
                                subtitle = strings.advancedSummaryHint,
                                icon = Icons.Rounded.Tune,
                                onClick = { bottomAdvancedExpanded = !bottomAdvancedExpanded },
                                modifier = Modifier.testTag("settings_advanced_toggle"),
                                trailingContent = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (updateState.checkResult is com.example.data.update.UpdateCheckResult.Available) {
                                            LuminousPillBadge(text = strings.updateBadgeAvailable)
                                        }
                                        Icon(
                                            imageVector = if (bottomAdvancedExpanded) {
                                                Icons.Rounded.ExpandLess
                                            } else {
                                                Icons.Rounded.ExpandMore
                                            },
                                            contentDescription = null,
                                            tint = noorColors.textSecondary
                                        )
                                    }
                                }
                            )
                            AnimatedVisibility(visible = bottomAdvancedExpanded) {
                                Column {
                                    GroupedHairlineDivider()
                                    SettingsBackupRows(
                                        isBusy = isBackupBusy,
                                        backupFeedback = backupFeedback,
                                        backupIsError = backupIsError,
                                        onExportBackup = {
                                            exportBackupLauncher.launch("noor-al-abad-backup.json")
                                        },
                                        onImportBackup = {
                                            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                                        }
                                    )
                                    GroupedHairlineDivider()
                                    SettingsMushafFontRows(
                                        quranFontSizeSp = quranFontSizeSp,
                                        onAdjustQuranFontSize = onAdjustQuranFontSize
                                    )
                                    GroupedHairlineDivider()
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
                                    GroupedHairlineDivider()
                                    GroupedSwitchRow(
                                        title = strings.telemetryTitle,
                                        subtitle = strings.telemetrySubtitle,
                                        checked = telemetryEnabled,
                                        onCheckedChange = onSetTelemetryEnabled,
                                        switchTestTag = "settings_telemetry_switch"
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(16.dp)
                    )
                }
        }

        AnasqorStickyCollapsedBar(
            title = strings.settingsTitle,
            visible = isHeaderCollapsed,
            modifier = Modifier.align(Alignment.TopCenter),
            leadingContent = {
                IconButton(
                    onClick = {
                        SmartHapticEngine.triggerUiTick(context)
                        onNavigateBack()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = noorColors.goldPrimary
                    )
                }
            }
        )
    }
}
