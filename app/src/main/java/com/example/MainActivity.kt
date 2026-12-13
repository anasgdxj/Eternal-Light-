package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.icons.NoorIcons
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.analytics.NoorTelemetry
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.CuratedQuranData
import com.example.data.update.UpdateCheckResult
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.DhikrCategory
import com.example.domain.notifications.NoorNotificationHelper
import com.example.domain.shortcuts.NoorShortcuts
import com.example.ui.components.DeveloperDuaFloatingCard
import com.example.ui.components.DeveloperDuaPreferences
import com.example.ui.components.FloatingLuminousOrbDock
import com.example.ui.components.GlobalMiniRecitationPlayer
import com.example.ui.components.LocalNoorHazeState
import com.example.ui.components.LivingRealmCanvas
import com.example.ui.components.LuminousRealmDestination
import com.example.ui.components.RemindersBottomSheet
import com.example.ui.screens.AnasqorPlusScreen
import com.example.ui.screens.AppSettingsScreen
import com.example.ui.screens.DhikrSphereScreen
import com.example.ui.screens.FloatingAthkarScreen
import com.example.ui.screens.JournalWirdScreen
import com.example.ui.screens.KnowledgeHubScreen
import com.example.ui.screens.MorningEveningAdhkarScreen
import com.example.ui.screens.PrayerQiblaScreen
import com.example.ui.screens.QuranSanctuaryScreen
import com.example.ui.screens.SanctuaryIntentRoute
import com.example.ui.screens.SplashAndPortalScreen
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.NoorAlAbadTheme
import com.example.ui.viewmodel.NoorViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private const val ROUTE_PORTAL = "portal"
private const val ROUTE_QURAN = "quran"
private const val ROUTE_QURAN_RESUME = "quran_resume"
private const val ROUTE_QURAN_JUZ = "quran_juz"
private const val ROUTE_QURAN_FAVORITES = "quran_favorites"
private const val ROUTE_QURAN_RECITATIONS = "quran_recitations"
private const val ROUTE_PRAYER = "prayer"
private const val ROUTE_DHIKR = "dhikr"
private const val ROUTE_ADHKAR = "adhkar"
private const val ROUTE_ADHKAR_MORNING = "adhkar_morning"
private const val ROUTE_ADHKAR_EVENING = "adhkar_evening"
private const val ROUTE_ADHKAR_PRAYER = "adhkar_prayer"
private const val ROUTE_ADHKAR_SLEEP = "adhkar_sleep"
private const val ROUTE_ADHKAR_DUA = "adhkar_dua"
private const val ROUTE_KNOWLEDGE = "knowledge"
private const val ROUTE_JOURNAL = "journal"
private const val ROUTE_FLOATING_ATHKAR = "floating_athkar"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ANASQOR_PLUS = "anasqor_plus"

class MainActivity : ComponentActivity() {
    private var noorViewModel: NoorViewModel? = null
    private var pendingNotificationTarget by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NoorTelemetry.initialize(applicationContext)
        NoorShortcuts.syncDynamicShortcuts(applicationContext)
        pendingNotificationTarget = intent?.getStringExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE)
        intent?.removeExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE)

        setContent {
            val viewModel: NoorViewModel = viewModel()
            noorViewModel = viewModel
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            NoorAlAbadTheme(
                lightingMode = prefs.lightingMode,
                uiFontId = prefs.uiFontId,
                uiTextScale = prefs.uiTextScale,
                appLanguage = prefs.appLanguage
            ) {
                NoorAppShell(
                    viewModel = viewModel,
                    pendingNotificationTarget = pendingNotificationTarget,
                    onConsumeNotificationTarget = { pendingNotificationTarget = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = intent.getStringExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingNotificationTarget = route
            intent.removeExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE)
        }
    }

    override fun onStart() {
        super.onStart()
        NoorTelemetry.refreshHeartbeat()
        noorViewModel?.refreshMembershipOnForeground()
    }

    override fun onStop() {
        noorViewModel?.stopAudioForBackground()
        super.onStop()
    }
}

@Composable
private fun NoorAppShell(
    viewModel: NoorViewModel,
    pendingNotificationTarget: String?,
    onConsumeNotificationTarget: () -> Unit
) {
    val navController = rememberNavController()
    val dockHazeState = rememberHazeState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_PORTAL

    var splashCompleted by rememberSaveable { mutableStateOf(false) }
    var showRemindersSheet by rememberSaveable { mutableStateOf(false) }
    var showDeveloperDua by rememberSaveable { mutableStateOf(false) }

    var prayerInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var dhikrInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var adhkarInitialCategory by rememberSaveable { mutableStateOf(DhikrCategory.MORNING) }
    var quranInitialFilterKey by rememberSaveable { mutableStateOf<String?>(null) }
    var knowledgeInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var journalInitialTab by rememberSaveable { mutableIntStateOf(0) }

    val strings = LocalAppStrings.current
    val realmDestinations = remember(strings) {
        listOf(
            LuminousRealmDestination(ROUTE_PORTAL, strings.navPortal, NoorIcons.PortalMihrab),
            LuminousRealmDestination(ROUTE_QURAN, strings.navQuran, NoorIcons.MushafOpen),
            LuminousRealmDestination(ROUTE_DHIKR, strings.navDhikr, NoorIcons.TasbihRosary),
            LuminousRealmDestination(ROUTE_PRAYER, strings.navPrayer, NoorIcons.QiblaCompass),
            LuminousRealmDestination(ROUTE_KNOWLEDGE, strings.navKnowledge, NoorIcons.KnowledgeLantern),
            LuminousRealmDestination(ROUTE_JOURNAL, strings.navJournal, NoorIcons.JournalQuill)
        )
    }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()
    val overlaySettings by viewModel.overlaySettings.collectAsStateWithLifecycle()
    val membershipUiState by viewModel.membershipUiState.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val prayerSchedule by viewModel.prayerSchedule.collectAsStateWithLifecycle()
    val recitationState by viewModel.recitationState.collectAsStateWithLifecycle()
    val sleepTimerRemainingSeconds by viewModel.sleepTimerRemainingSeconds.collectAsStateWithLifecycle()
    val quranAudioDownloadState by viewModel.quranAudioDownloadState.collectAsStateWithLifecycle()
    val ambientSoundState by viewModel.ambientSoundState.collectAsStateWithLifecycle()
    val compassAzimuth by viewModel.compassAzimuth.collectAsStateWithLifecycle()
    val locationFeedback by viewModel.locationFeedback.collectAsStateWithLifecycle()
    val selectedSurahId by viewModel.selectedSurahId.collectAsStateWithLifecycle()
    val quranSurahs by viewModel.quranSurahs.collectAsStateWithLifecycle()
    val isQuranLoading by viewModel.isQuranLoading.collectAsStateWithLifecycle()
    val quranLoadError by viewModel.quranLoadError.collectAsStateWithLifecycle()
    val isTafsirLoading by viewModel.isTafsirLoading.collectAsStateWithLifecycle()
    val tafsirLoadError by viewModel.tafsirLoadError.collectAsStateWithLifecycle()
    val requestedAyahScroll by viewModel.requestedAyahScroll.collectAsStateWithLifecycle()
    val quranSearchQuery by viewModel.quranSearchQuery.collectAsStateWithLifecycle()
    val knowledgeCategory by viewModel.knowledgeCategory.collectAsStateWithLifecycle()
    val knowledgeSearchQuery by viewModel.knowledgeSearchQuery.collectAsStateWithLifecycle()
    val showOnlyBookmarked by viewModel.showOnlyBookmarkedKnowledge.collectAsStateWithLifecycle()
    val bookmarkedIds by viewModel.bookmarkedKnowledgeIds.collectAsStateWithLifecycle()
    val completedWirdIds by viewModel.completedWirdIds.collectAsStateWithLifecycle()
    val activeWirdDays by viewModel.activeWirdDaysCount.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? android.app.Activity

    LaunchedEffect(currentRoute) {
        NoorTelemetry.logFeatureOpened(currentRoute)
    }

    LaunchedEffect(prefs.telemetryEnabled) {
        NoorTelemetry.setCollectionEnabled(prefs.telemetryEnabled)
    }

    LaunchedEffect(splashCompleted, currentRoute) {
        if (!splashCompleted || currentRoute != ROUTE_PORTAL) {
            showDeveloperDua = false
            return@LaunchedEffect
        }
        if (!DeveloperDuaPreferences.shouldAutoShowToday(context)) {
            return@LaunchedEffect
        }
        delay(10_000L)
        if (splashCompleted && currentRoute == ROUTE_PORTAL && DeveloperDuaPreferences.shouldAutoShowToday(context)) {
            showDeveloperDua = true
            DeveloperDuaPreferences.markShownToday(context)
        }
    }
    fun navigateToRoute(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingNotificationTarget) {
        val targetRoute = pendingNotificationTarget ?: return@LaunchedEffect
        val validRoutes = realmDestinations.map { it.route } +
            listOf(
                ROUTE_SETTINGS,
                ROUTE_ANASQOR_PLUS,
                ROUTE_FLOATING_ATHKAR,
                ROUTE_QURAN_RESUME,
                ROUTE_QURAN_JUZ,
                ROUTE_QURAN_FAVORITES,
                ROUTE_QURAN_RECITATIONS,
                ROUTE_ADHKAR,
                ROUTE_ADHKAR_MORNING,
                ROUTE_ADHKAR_EVENING,
                ROUTE_ADHKAR_PRAYER,
                ROUTE_ADHKAR_SLEEP,
                ROUTE_ADHKAR_DUA
            )
        if (validRoutes.contains(targetRoute)) {
            splashCompleted = true
            when (targetRoute) {
                ROUTE_QURAN_RESUME -> {
                    viewModel.openSurah(prefs.lastReadSurahId, prefs.lastReadAyahNumber)
                    navigateToRoute(ROUTE_QURAN)
                }
                ROUTE_QURAN_JUZ -> {
                    viewModel.closeSurahReader()
                    quranInitialFilterKey = "by_juz"
                    navigateToRoute(ROUTE_QURAN)
                }
                ROUTE_QURAN_FAVORITES -> {
                    viewModel.closeSurahReader()
                    quranInitialFilterKey = "favorites"
                    navigateToRoute(ROUTE_QURAN)
                }
                ROUTE_QURAN_RECITATIONS -> {
                    viewModel.closeSurahReader()
                    quranInitialFilterKey = "recitations"
                    navigateToRoute(ROUTE_QURAN)
                }
                ROUTE_ADHKAR_MORNING -> {
                    adhkarInitialCategory = DhikrCategory.MORNING
                    navController.navigate(ROUTE_ADHKAR) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                }
                ROUTE_ADHKAR_EVENING -> {
                    adhkarInitialCategory = DhikrCategory.EVENING
                    navController.navigate(ROUTE_ADHKAR) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                }
                ROUTE_ADHKAR_PRAYER -> {
                    adhkarInitialCategory = DhikrCategory.PRAYER
                    navController.navigate(ROUTE_ADHKAR) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                }
                ROUTE_ADHKAR_SLEEP -> {
                    adhkarInitialCategory = DhikrCategory.SLEEP
                    navController.navigate(ROUTE_ADHKAR) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                }
                ROUTE_ADHKAR_DUA -> {
                    adhkarInitialCategory = DhikrCategory.DUA
                    navController.navigate(ROUTE_ADHKAR) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                }
                else -> navigateToRoute(targetRoute)
            }
        }
        onConsumeNotificationTarget()
    }

    fun handlePortalIntent(intent: SanctuaryIntentRoute) {
        when (intent) {
            SanctuaryIntentRoute.QURAN -> navigateToRoute(ROUTE_QURAN)
            SanctuaryIntentRoute.PRAYER -> {
                prayerInitialTab = 0
                navigateToRoute(ROUTE_PRAYER)
            }
            SanctuaryIntentRoute.LUNAR -> {
                prayerInitialTab = 1
                navigateToRoute(ROUTE_PRAYER)
            }
            SanctuaryIntentRoute.DHIKR -> {
                dhikrInitialTab = 0
                navigateToRoute(ROUTE_DHIKR)
            }
            SanctuaryIntentRoute.ADHKAR -> {
                dhikrInitialTab = 1
                navigateToRoute(ROUTE_DHIKR)
            }
            SanctuaryIntentRoute.FLOATING_ATHKAR -> {
                dhikrInitialTab = 2
                navigateToRoute(ROUTE_DHIKR)
            }
            SanctuaryIntentRoute.MIHRAB -> {
                dhikrInitialTab = 3
                navigateToRoute(ROUTE_DHIKR)
            }
            SanctuaryIntentRoute.KNOWLEDGE -> {
                knowledgeInitialTab = 0
                navigateToRoute(ROUTE_KNOWLEDGE)
            }
            SanctuaryIntentRoute.ASMA -> {
                knowledgeInitialTab = 1
                navigateToRoute(ROUTE_KNOWLEDGE)
            }
            SanctuaryIntentRoute.JOURNAL -> {
                journalInitialTab = 0
                navigateToRoute(ROUTE_JOURNAL)
            }
            SanctuaryIntentRoute.KHATMAH -> {
                journalInitialTab = 1
                navigateToRoute(ROUTE_JOURNAL)
            }
        }
    }

    val layoutDir = LocalLayoutDirection.current
    val pushSign = if (layoutDir == LayoutDirection.Rtl) -1 else 1

    LivingRealmCanvas(modifier = Modifier.fillMaxSize(), hazeState = dockHazeState) {
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalNoorHazeState provides dockHazeState) {
                NavHost(
                modifier = Modifier.fillMaxSize().hazeSource(dockHazeState, zIndex = 1f),
                navController = navController,
                startDestination = ROUTE_PORTAL,
                enterTransition = {
                    slideInHorizontally(tween(280)) { fullWidth -> (fullWidth / 5) * pushSign } +
                        fadeIn(tween(240))
                },
                exitTransition = {
                    slideOutHorizontally(tween(220)) { fullWidth -> -(fullWidth / 10) * pushSign } +
                        fadeOut(tween(180))
                },
                popEnterTransition = {
                    slideInHorizontally(tween(260)) { fullWidth -> -(fullWidth / 6) * pushSign } +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(260)) +
                        fadeIn(tween(220))
                },
                popExitTransition = {
                    slideOutHorizontally(tween(240)) { fullWidth -> (fullWidth / 4) * pushSign } +
                        scaleOut(targetScale = 0.92f, animationSpec = tween(240)) +
                        fadeOut(tween(200))
                }
            ) {
                composable(ROUTE_PORTAL) {
                    SplashAndPortalScreen(
                        showSplashInitially = !splashCompleted,
                        onSplashDismissed = {
                            splashCompleted = true
                            viewModel.activateAmbientFromEntryGesture()
                        },
                        lightingMode = prefs.lightingMode,
                        onCycleLightingMode = viewModel::cycleLightingMode,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = viewModel::toggleAmbientMute,
                        onCycleAmbientSoundscape = viewModel::cycleAmbientSoundscape,
                        prayerSchedule = prayerSchedule,
                        surahs = quranSurahs,
                        lastReadSurahId = prefs.lastReadSurahId,
                        lastReadAyahNumber = prefs.lastReadAyahNumber,
                        completedWirdCount = completedWirdIds.size,
                        totalWirdCount = CuratedIslamicRepository.dailyWirdTemplates.size,
                        dhikrCurrentCount = prefs.dhikrCurrentCount,
                        dhikrTargetCount = prefs.dhikrTargetCount,
                        dhikrLifetimeCount = prefs.dhikrLifetimeCount,
                        activeWirdDays = activeWirdDays,
                        khatmahCompletedCount = prefs.completedKhatmahJuz.size,
                        activeRemindersCount = reminderSettings.activeCount,
                        hasAvailableUpdate = appUpdateState.checkResult is UpdateCheckResult.Available,
                        onOpenReminders = { showRemindersSheet = true },
                        onOpenSettings = { navigateToRoute(ROUTE_SETTINGS) },
                        onSelectIntent = ::handlePortalIntent,
                        onContinueLastRead = { surahId ->
                            viewModel.openSurah(surahId, prefs.lastReadAyahNumber)
                            navigateToRoute(ROUTE_QURAN)
                        },
                        onOpenQuickSearchSurah = { surahId, ayahNum ->
                            viewModel.openSurah(surahId, ayahNum)
                            navigateToRoute(ROUTE_QURAN)
                        },
                        onOpenQuickSearchDhikr = { preset ->
                            viewModel.selectDhikrPreset(preset)
                            dhikrInitialTab = 0
                            navigateToRoute(ROUTE_DHIKR)
                        },
                        onOpenQuickSearchKnowledge = { query ->
                            viewModel.setKnowledgeSearch(query)
                            knowledgeInitialTab = 0
                            navigateToRoute(ROUTE_KNOWLEDGE)
                        }
                    )
                }

                composable(ROUTE_SETTINGS) {
                    AppSettingsScreen(
                        appLanguage = prefs.appLanguage,
                        onSelectAppLanguage = viewModel::setAppLanguage,
                        uiTextScale = prefs.uiTextScale,
                        onSelectUiTextScale = viewModel::setUiTextScale,
                        selectedFontId = prefs.uiFontId,
                        onSelectFont = viewModel::selectUiFont,
                        onNavigateBack = { navController.popBackStack() },
                        updateState = appUpdateState,
                        onCheckUpdates = { viewModel.checkForAppUpdates(silent = false) },
                        onDownloadUpdate = viewModel::downloadVerifiedAppUpdate,
                        lightingMode = prefs.lightingMode,
                        onSelectLightingMode = viewModel::setLightingMode,
                        quranFontSizeSp = prefs.quranFontSizeSp,
                        onAdjustQuranFontSize = viewModel::adjustQuranFontSize,
                        continuousMushafMode = prefs.quranContinuousMushafMode,
                        onToggleContinuousMushaf = viewModel::toggleQuranReadingMode,
                        quranSepiaMode = prefs.quranSepiaMode,
                        onToggleQuranSepia = viewModel::toggleQuranSepiaMode,
                        smartHapticsEnabled = prefs.smartHapticsEnabled,
                        onSetSmartHapticsEnabled = viewModel::setSmartHapticsEnabled,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = viewModel::toggleAmbientMute,
                        onCycleAmbientSoundscape = viewModel::cycleAmbientSoundscape,
                        activeRemindersCount = reminderSettings.activeCount,
                        onOpenReminders = { showRemindersSheet = true },
                        telemetryEnabled = prefs.telemetryEnabled,
                        onSetTelemetryEnabled = viewModel::setTelemetryEnabled,
                        onExportBackupJson = viewModel::exportBackupJson,
                        onImportBackupJson = viewModel::importBackupJson,
                        membershipState = membershipUiState,
                        onOpenAnasqorPlus = { navigateToRoute(ROUTE_ANASQOR_PLUS) }
                    )
                }

                composable(ROUTE_ANASQOR_PLUS) {
                    AnasqorPlusScreen(
                        state = membershipUiState,
                        onNavigateBack = { navController.popBackStack() },
                        onRefreshStatus = viewModel::refreshMembershipStatus,
                        onSignIn = viewModel::signInMember,
                        onSignUp = viewModel::signUpMember,
                        onSendPasswordReset = viewModel::sendMemberPasswordReset,
                        onSignOut = viewModel::signOutMember,
                        onUploadCloudProgress = viewModel::uploadCloudProgress,
                        onRestoreCloudProgress = viewModel::restoreCloudProgress,
                        onRequestPlanCheckout = viewModel::requestMembershipCheckout,
                        onClearFeedback = viewModel::clearMembershipFeedback
                    )
                }

                composable(ROUTE_QURAN) {
                    QuranSanctuaryScreen(
                        selectedSurahId = selectedSurahId,
                        surahs = quranSurahs,
                        isQuranLoading = isQuranLoading,
                        quranLoadError = quranLoadError,
                        isTafsirLoading = isTafsirLoading,
                        tafsirLoadError = tafsirLoadError,
                        requestedAyahScroll = requestedAyahScroll,
                        onConsumeRequestedAyahScroll = viewModel::consumeRequestedAyahScroll,
                        onRetryTafsir = viewModel::retryTafsir,
                        searchQuery = quranSearchQuery,
                        lastReadSurahId = prefs.lastReadSurahId,
                        lastReadAyahNumber = prefs.lastReadAyahNumber,
                        quranFontSizeSp = prefs.quranFontSizeSp,
                        continuousMushafMode = prefs.quranContinuousMushafMode,
                        quranSepiaMode = prefs.quranSepiaMode,
                        bookmarkedAyahKeys = prefs.bookmarkedAyahKeys,
                        favoriteSurahIds = prefs.favoriteSurahIds,
                        selectedReciterId = prefs.selectedReciterId,
                        favoriteReciterIds = prefs.favoriteReciterIds,
                        playbackSpeed = prefs.quranPlaybackSpeed,
                        recitationState = recitationState,
                        quranAudioDownloadState = quranAudioDownloadState,
                        lightingMode = prefs.lightingMode,
                        ambientSoundState = ambientSoundState,
                        onCycleLightingMode = viewModel::cycleLightingMode,
                        onToggleAmbientMute = viewModel::toggleAmbientMute,
                        onToggleReadingMode = viewModel::toggleQuranReadingMode,
                        onToggleQuranSepia = viewModel::toggleQuranSepiaMode,
                        onToggleBookmarkAyah = viewModel::toggleBookmarkedAyah,
                        onToggleFavoriteSurah = viewModel::toggleFavoriteSurah,
                        onSaveAyahReflection = viewModel::saveAyahReflectionToJournal,
                        onMarkAyahRead = viewModel::markAyahRead,
                        onSearchChange = viewModel::updateQuranSearch,
                        onOpenSurah = viewModel::openSurah,
                        onCloseSurah = viewModel::closeSurahReader,
                        onAdjustFontSize = viewModel::adjustQuranFontSize,
                        onSelectReciter = viewModel::selectReciter,
                        onToggleFavoriteReciter = viewModel::toggleFavoriteReciter,
                        onSetPlaybackSpeed = viewModel::setQuranPlaybackSpeed,
                        onCycleRepeatMode = viewModel::cycleQuranRepeatMode,
                        onUpdateHifzLoop = viewModel::updateQuranHifzLoop,
                        onPlayNextAyah = viewModel::playNextAyah,
                        onPlayPreviousAyah = viewModel::playPreviousAyah,
                        onSeekRecitation = viewModel::seekRecitation,
                        onPlayOrToggleAyah = viewModel::playOrToggleAyah,
                        onStopRecitation = viewModel::stopRecitation,
                        onRefreshQuranAudioDownload = viewModel::refreshQuranAudioDownload,
                        onDownloadQuranSurahAudio = viewModel::downloadQuranSurahAudio,
                        onCancelQuranSurahAudioDownload = viewModel::cancelQuranSurahAudioDownload,
                        onDeleteQuranSurahAudio = viewModel::deleteQuranSurahAudio,
                        initialFilterKey = quranInitialFilterKey,
                        onConsumeInitialFilterKey = { quranInitialFilterKey = null }
                    )
                }

                composable(ROUTE_PRAYER) {
                    PrayerQiblaScreen(
                        schedule = prayerSchedule,
                        activeMethod = prefs.calculationMethod,
                        compassAzimuth = compassAzimuth,
                        hasCompassHardware = viewModel.hasCompassHardware,
                        locationFeedback = locationFeedback,
                        activeRemindersCount = reminderSettings.activeCount,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = viewModel::toggleAmbientMute,
                        onOpenReminders = { showRemindersSheet = true },
                        onStartCompass = viewModel::startCompass,
                        onStopCompass = viewModel::stopCompass,
                        onFetchLocation = viewModel::fetchCoarseLocation,
                        onLocationDenied = viewModel::setLocationDeniedFeedback,
                        onSelectCity = viewModel::selectCity,
                        onSelectMethod = viewModel::selectCalculationMethod,
                        hasSunnahFastingReminder = reminderSettings.customPushReminders.any {
                            it.id == "sunnah_fasting_evening" && it.enabled
                        },
                        onScheduleSunnahFastingReminder = viewModel::scheduleSunnahFastingReminder,
                        initialTab = prayerInitialTab
                    )
                }

                composable(ROUTE_DHIKR) {
                    DhikrSphereScreen(
                        selectedDhikrId = prefs.selectedDhikrId,
                        currentCount = prefs.dhikrCurrentCount,
                        targetCount = prefs.dhikrTargetCount,
                        lifetimeCount = prefs.dhikrLifetimeCount,
                        activeRemindersCount = reminderSettings.activeCount,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = viewModel::toggleAmbientMute,
                        onCycleAmbientSoundscape = viewModel::cycleAmbientSoundscape,
                        onAutoMuteWhenTimerEnds = {
                            if (!ambientSoundState.isMuted) {
                                viewModel.toggleAmbientMute()
                            }
                        },
                        onOpenReminders = { showRemindersSheet = true },
                        onTapDhikr = viewModel::incrementDhikr,
                        onReset = viewModel::resetDhikrCount,
                        onSelectPreset = viewModel::selectDhikrPreset,
                        onSelectTarget = viewModel::setDhikrTarget,
                        overlaySettings = overlaySettings,
                        onSelectOverlayStyle = viewModel::selectOverlayStyle,
                        onSetOverlayOpacity = viewModel::setOverlayOpacity,
                        onSetOverlayFontSize = viewModel::setOverlayFontSize,
                        onSetOverlayDuration = viewModel::setOverlayDuration,
                        onSetOverlayRepeatInterval = viewModel::setOverlayRepeatInterval,
                        onSetOverlayHaptic = viewModel::setOverlayHaptic,
                        onLaunchLiveOverlay = viewModel::launchLiveOverlayTest,
                        onStopLiveOverlay = viewModel::stopLiveOverlay,
                        initialTab = dhikrInitialTab,
                        smartHapticsEnabled = prefs.smartHapticsEnabled,
                        isPlusActive = membershipUiState.isPlusActive,
                        onOpenPlusUpgrade = { navigateToRoute(ROUTE_ANASQOR_PLUS) }
                    )
                }

                composable(ROUTE_ADHKAR) {
                    MorningEveningAdhkarScreen(
                        showHeader = true,
                        initialCategory = adhkarInitialCategory,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_FLOATING_ATHKAR) {
                    FloatingAthkarScreen(
                        settings = overlaySettings,
                        onSelectStyle = viewModel::selectOverlayStyle,
                        onSetOpacity = viewModel::setOverlayOpacity,
                        onSetFontSize = viewModel::setOverlayFontSize,
                        onSetDuration = viewModel::setOverlayDuration,
                        onSetRepeatInterval = viewModel::setOverlayRepeatInterval,
                        onSetHaptic = viewModel::setOverlayHaptic,
                        onLaunchLiveOverlay = viewModel::launchLiveOverlayTest,
                        onStopLiveOverlay = viewModel::stopLiveOverlay,
                        onNavigateBack = { navController.popBackStack() },
                        showHeader = true,
                        isPlusActive = membershipUiState.isPlusActive,
                        onOpenPlusUpgrade = { navigateToRoute(ROUTE_ANASQOR_PLUS) }
                    )
                }

                composable(ROUTE_KNOWLEDGE) {
                    KnowledgeHubScreen(
                        selectedCategory = knowledgeCategory,
                        searchQuery = knowledgeSearchQuery,
                        showOnlyBookmarked = showOnlyBookmarked,
                        bookmarkedIds = bookmarkedIds,
                        favoriteAsmaIds = prefs.favoriteAsmaIds,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = viewModel::toggleAmbientMute,
                        onSelectCategory = viewModel::setKnowledgeCategory,
                        onSearchChange = viewModel::setKnowledgeSearch,
                        onToggleBookmarkedFilter = viewModel::toggleBookmarkedFilter,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onToggleFavoriteAsma = viewModel::toggleFavoriteAsma,
                        initialTab = knowledgeInitialTab
                    )
                }

                composable(ROUTE_JOURNAL) {
                    JournalWirdScreen(
                        completedWirdIds = completedWirdIds,
                        activeDaysCount = activeWirdDays,
                        journalEntries = journalEntries,
                        khatmahTargetDays = prefs.khatmahTargetDays,
                        completedKhatmahJuz = prefs.completedKhatmahJuz,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = viewModel::toggleAmbientMute,
                        onToggleWirdHabit = viewModel::toggleWirdHabit,
                        onAddJournalReflection = viewModel::addJournalReflection,
                        onDeleteJournalEntry = viewModel::deleteJournalEntry,
                        onSelectKhatmahTargetDays = viewModel::selectKhatmahTargetDays,
                        onToggleKhatmahJuz = viewModel::toggleKhatmahJuz,
                        onResetKhatmah = viewModel::resetKhatmahProgress,
                        onOpenQuranSurah = { surahId ->
                            viewModel.openSurah(surahId, 1)
                            navigateToRoute(ROUTE_QURAN)
                        },
                        initialTab = journalInitialTab
                    )
                }
                }
            }

            AnimatedVisibility(
                visible = showDeveloperDua && currentRoute == ROUTE_PORTAL,
                enter = fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 2 },
                exit = fadeOut(tween(260)) + slideOutVertically(tween(260)) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 98.dp)
            ) {
                DeveloperDuaFloatingCard(
                    message = DeveloperDuaPreferences.messageForToday(),
                    onAmeenClick = {
                        DeveloperDuaPreferences.recordAmeen(context)
                        showDeveloperDua = false
                    },
                    onDismissForToday = {
                        DeveloperDuaPreferences.dismissForToday(context)
                        showDeveloperDua = false
                    }
                )
            }

            // Global Apple Music-style Mini Recitation Player + 4-Tab Capsule Dock
            val showFloatingDock = splashCompleted && currentRoute != ROUTE_SETTINGS && currentRoute != ROUTE_ANASQOR_PLUS
            val showGlobalMiniPlayer = splashCompleted &&
                recitationState.status != AudioPlaybackStatus.IDLE &&
                recitationState.status != AudioPlaybackStatus.ERROR &&
                !(currentRoute == ROUTE_QURAN && selectedSurahId != null) &&
                currentRoute != ROUTE_ANASQOR_PLUS
            val activePlayerSurah = remember(recitationState.surahId, quranSurahs) {
                quranSurahs.firstOrNull { it.id == recitationState.surahId }
            }
            val activePlayerReciter = remember(prefs.selectedReciterId) {
                CuratedQuranData.reciters.firstOrNull { it.id == prefs.selectedReciterId }
                    ?: CuratedQuranData.reciters.first()
            }

            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlobalMiniRecitationPlayer(
                    visible = showGlobalMiniPlayer,
                    recitationState = recitationState,
                    activeSurah = activePlayerSurah,
                    activeReciter = activePlayerReciter,
                    sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                    onTogglePlayPause = viewModel::playOrToggleAyah,
                    onNextAyah = viewModel::playNextAyah,
                    onPreviousAyah = viewModel::playPreviousAyah,
                    onSeekFraction = viewModel::seekRecitation,
                    onSetSpeed = viewModel::setQuranPlaybackSpeed,
                    onCycleRepeatMode = viewModel::cycleQuranRepeatMode,
                    onSelectSleepTimerMinutes = viewModel::setRecitationSleepTimerMinutes,
                    onOpenInQuran = { surahId, ayahNum ->
                        viewModel.openSurah(surahId, ayahNum)
                        navigateToRoute(ROUTE_QURAN)
                    },
                    onStop = viewModel::stopRecitation,
                    modifier = if (!showFloatingDock) Modifier.navigationBarsPadding().padding(bottom = 10.dp) else Modifier
                )

                if (showFloatingDock) {
                    FloatingLuminousOrbDock(
                        hazeState = dockHazeState,
                        destinations = realmDestinations,
                        currentRoute = when (currentRoute) {
                            ROUTE_FLOATING_ATHKAR, ROUTE_ADHKAR -> ROUTE_DHIKR
                            else -> currentRoute
                        },
                        onNavigateRoute = { route -> navigateToRoute(route) }
                    )
                }
            }

            if (showRemindersSheet) {
                RemindersBottomSheet(
                    reminderSettings = reminderSettings,
                    cityNameArabic = strings.cityName(prayerSchedule.city),
                    prayerSchedule = prayerSchedule,
                    onDismiss = { showRemindersSheet = false },
                    onSetCustomReminder = viewModel::setCustomReminder,
                    onToggleAutoPrayer = viewModel::toggleAutoPrayerReminder,
                    onSelectPrayerOffset = viewModel::setPrayerReminderOffset,
                    onSendTestNotification = { viewModel.sendTestReminderNotification() },
                    onUpsertCustomPushReminder = viewModel::upsertCustomPushReminder,
                    onToggleCustomPushReminder = viewModel::toggleCustomPushReminder,
                    onDeleteCustomPushReminder = viewModel::deleteCustomPushReminder,
                    onExactAlarmPermissionGranted = viewModel::rescheduleRemindersOnPermissionChange,
                    isPlusActive = membershipUiState.isPlusActive,
                    maxCustomReminders = membershipUiState.entitlements.maxCustomReminders,
                    onOpenPlusUpgrade = { navigateToRoute(ROUTE_ANASQOR_PLUS) }
                )
            }
        }
    }
}
