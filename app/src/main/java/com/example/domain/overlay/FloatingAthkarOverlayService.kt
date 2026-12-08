package com.example.domain.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.local.AthkarOverlayStylesCatalog
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.PreferencesManager
import com.example.domain.model.AthkarOverlayStyle
import com.example.domain.model.DhikrPreset
import com.example.domain.model.OverlayAnimationType
import com.example.domain.model.OverlayPosition
import com.example.domain.notifications.NoorNotificationHelper
import com.example.ui.components.AthkarOverlayRenderer
import com.example.ui.theme.NoorAlAbadTheme
import com.example.ui.theme.NoorLightingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class OverlayServiceState(
    val visible: Boolean = false,
    val style: AthkarOverlayStyle = AthkarOverlayStylesCatalog.byId(1),
    val dhikr: DhikrPreset = CuratedIslamicRepository.floatingOverlayDhikrPresets.first(),
    val opacity: Float = 0.92f,
    val fontSizeSp: Float = 15f,
    val autoDismissSeconds: Int = 6,
    val repeatIntervalSeconds: Int = 30,
    val hapticEnabled: Boolean = true,
    val lightingMode: NoorLightingMode = NoorLightingMode.SACRED_NIGHT,
    val expanded: Boolean = false,
    val tasbihCount: Int = 0,
    val autoDismissProgress: Float = 1f
)

class FloatingAthkarOverlayService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    companion object {
        const val ACTION_START_OVERLAY = "com.example.action.START_OVERLAY"
        const val ACTION_SHOW_DHIKR = "com.example.action.SHOW_DHIKR"
        const val ACTION_STOP_OVERLAY = "com.example.action.STOP_OVERLAY"
        const val EXTRA_STYLE_ID = "extra_style_id"

        private const val CHANNEL_ID = "noor_overlay_service"
        private const val NOTIFICATION_ID = 4401

        private val _isRunningFlow = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()

        fun startOrTrigger(context: Context, styleId: Int? = null) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingAthkarOverlayService::class.java).apply {
                action = ACTION_SHOW_DHIKR
                if (styleId != null) putExtra(EXTRA_STYLE_ID, styleId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            if (!_isRunningFlow.value) return
            context.stopService(Intent(context, FloatingAthkarOverlayService::class.java))
        }
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefsManager: PreferencesManager
    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var autoDismissJob: Job? = null
    private var repeatJob: Job? = null
    private var dhikrCursor = 0

    private val uiState = MutableStateFlow(OverlayServiceState())

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        prefsManager = PreferencesManager(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager

        _isRunningFlow.value = true
        ensureNotificationChannel()
        startForegroundSafely()
        attachOverlayWindow()
        observeSettings()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != ACTION_STOP_OVERLAY && !Settings.canDrawOverlays(this)) {
            hideAndStopService()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP_OVERLAY -> {
                hideAndStopService()
                return START_NOT_STICKY
            }
            ACTION_START_OVERLAY, ACTION_SHOW_DHIKR, null -> {
                val explicitStyleId = intent?.getIntExtra(EXTRA_STYLE_ID, -1)?.takeIf { it in 1..30 }
                triggerOverlayDisplay(explicitStyleId)
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateWindowPosition(uiState.value.style)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundSafely() {
        val notification = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.overlay_service_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.overlay_service_channel_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE, "floating_athkar")
        }
        val openPending = PendingIntent.getActivity(
            this,
            4402,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showNextIntent = Intent(this, FloatingAthkarOverlayService::class.java).apply {
            action = ACTION_SHOW_DHIKR
        }
        val showNextPending = PendingIntent.getService(
            this,
            4403,
            showNextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FloatingAthkarOverlayService::class.java).apply {
            action = ACTION_STOP_OVERLAY
        }
        val stopPending = PendingIntent.getService(
            this,
            4404,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_noor)
            .setContentTitle(getString(R.string.overlay_service_notif_title))
            .setLargeIcon(NoorNotificationHelper.createBrandLargeIcon(this))
            .setColor(0xFFD8AD55.toInt())
            .setSubText(getString(R.string.app_name))
            .setContentText(getString(R.string.overlay_service_notif_body))
            .setStyle(NotificationCompat.BigTextStyle().bigText(getString(R.string.overlay_service_notif_body)))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, "ذكر جديد", showNextPending)
            .addAction(0, "إيقاف", stopPending)
            .build()
    }

    private fun observeSettings() {
        serviceScope.launch {
            prefsManager.overlaySettingsFlow.collect { settings ->
                val resolvedStyle = AthkarOverlayStylesCatalog.byId(settings.selectedStyleId)
                val styleChanged = resolvedStyle.id != uiState.value.style.id
                uiState.update {
                    it.copy(
                        style = resolvedStyle,
                        opacity = settings.opacity,
                        fontSizeSp = settings.fontSizeSp,
                        autoDismissSeconds = settings.autoDismissSeconds,
                        repeatIntervalSeconds = settings.repeatIntervalSeconds,
                        hapticEnabled = settings.hapticEnabled
                    )
                }
                if (styleChanged) {
                    updateWindowPosition(resolvedStyle)
                }
            }
        }
        serviceScope.launch {
            prefsManager.preferencesFlow.collect { prefs ->
                uiState.update { it.copy(lightingMode = prefs.lightingMode) }
            }
        }
    }

    private fun triggerOverlayDisplay(explicitStyleId: Int?) {
        repeatJob?.cancel()
        serviceScope.launch {
            val settings = prefsManager.overlaySettingsFlow.first()
            val styleId = explicitStyleId ?: settings.selectedStyleId
            val style = AthkarOverlayStylesCatalog.byId(styleId)
            val presets = CuratedIslamicRepository.floatingOverlayDhikrPresets
            val nextDhikr = presets[dhikrCursor % presets.size]
            dhikrCursor++

            uiState.update {
                it.copy(
                    visible = true,
                    style = style,
                    dhikr = nextDhikr,
                    opacity = settings.opacity,
                    fontSizeSp = settings.fontSizeSp,
                    autoDismissSeconds = settings.autoDismissSeconds,
                    repeatIntervalSeconds = settings.repeatIntervalSeconds,
                    hapticEnabled = settings.hapticEnabled,
                    expanded = false,
                    autoDismissProgress = 1f
                )
            }
            updateWindowPosition(style)
            restartAutoDismissTimer()
        }
    }

    private fun restartAutoDismissTimer() {
        autoDismissJob?.cancel()
        autoDismissJob = serviceScope.launch {
            val totalSeconds = uiState.value.autoDismissSeconds.coerceIn(4, 12)
            val stepMs = 50L
            val totalSteps = (totalSeconds * 1000L / stepMs).toInt().coerceAtLeast(1)
            var currentStep = totalSteps

            while (currentStep > 0 && uiState.value.visible) {
                if (!uiState.value.expanded) {
                    currentStep--
                    uiState.update {
                        it.copy(autoDismissProgress = currentStep.toFloat() / totalSteps.toFloat())
                    }
                }
                delay(stepMs)
            }

            if (uiState.value.visible) {
                if (uiState.value.expanded) {
                    uiState.update { it.copy(expanded = false) }
                    delay(260L)
                }
                uiState.update { it.copy(visible = false, autoDismissProgress = 0f) }
                scheduleNextOverlay()
            }
        }
    }

    private fun scheduleNextOverlay() {
        repeatJob?.cancel()
        val repeatDelayMs = uiState.value.repeatIntervalSeconds.coerceIn(15, 120) * 1000L
        repeatJob = serviceScope.launch {
            delay(repeatDelayMs)
            if (_isRunningFlow.value && !uiState.value.visible && Settings.canDrawOverlays(this@FloatingAthkarOverlayService)) {
                triggerOverlayDisplay(null)
            }
        }
    }

    private fun attachOverlayWindow() {
        if (overlayView != null || !Settings.canDrawOverlays(this)) return

        val wm = windowManager ?: return
        val params = createBaseLayoutParams()
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingAthkarOverlayService)
            setViewTreeViewModelStoreOwner(this@FloatingAthkarOverlayService)
            setViewTreeSavedStateRegistryOwner(this@FloatingAthkarOverlayService)
            setContent {
                val state by uiState.collectAsStateWithLifecycle()
                NoorAlAbadTheme(lightingMode = state.lightingMode) {
                    val isMagnetic = state.style.animationType == OverlayAnimationType.MAGNETIC_EDGE_PILL ||
                        state.style.animationType == OverlayAnimationType.MAGNETIC_CHAT_HEAD

                    AnimatedVisibility(
                        visible = state.visible,
                        enter = fadeIn() + scaleIn(initialScale = 0.9f),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f)
                    ) {
                        val dragModifier = if (isMagnetic && !state.expanded) {
                            Modifier.pointerInput(state.style.id) {
                                detectDragGestures(
                                    onDragEnd = { snapMagneticWindowToNearestEdge() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragWindowBy(dragAmount.x, dragAmount.y)
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .then(dragModifier)
                        ) {
                            AthkarOverlayRenderer(
                                style = state.style,
                                dhikrText = state.dhikr.textArabic,
                                dhikrSource = state.dhikr.sourceArabic,
                                opacity = state.opacity,
                                fontSizeSp = state.fontSizeSp,
                                expanded = state.expanded,
                                tasbihCount = state.tasbihCount,
                                autoDismissProgress = state.autoDismissProgress,
                                hapticEnabled = state.hapticEnabled,
                                isPreviewMode = false,
                                onToggleExpand = {
                                    uiState.update { it.copy(expanded = !it.expanded) }
                                },
                                onIncrementTasbih = {
                                    uiState.update { it.copy(tasbihCount = it.tasbihCount + 1) }
                                    serviceScope.launch {
                                        prefsManager.updateDhikrState(incrementLifetimeBy = 1)
                                    }
                                    restartAutoDismissTimer()
                                },
                                onDismiss = {
                                    autoDismissJob?.cancel()
                                    uiState.update { it.copy(visible = false, expanded = false, autoDismissProgress = 0f) }
                                    scheduleNextOverlay()
                                }
                            )
                        }
                    }
                }
            }
        }

        overlayView = composeView
        try {
            wm.addView(composeView, params)
            updateWindowPosition(uiState.value.style)
        } catch (_: SecurityException) {
            hideAndStopService()
        } catch (_: WindowManager.BadTokenException) {
            hideAndStopService()
        }
    }

    private fun createBaseLayoutParams(): WindowManager.LayoutParams {
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = dpToPx(14)
        }
    }

    private fun updateWindowPosition(style: AthkarOverlayStyle) {
        val params = layoutParams ?: return
        val wm = windowManager ?: return
        val view = overlayView ?: return

        val effectivePosition = if (style.animationType == OverlayAnimationType.ADAPTIVE_SMART_MODE) {
            val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            if (isLandscape) OverlayPosition.SIDE_EDGE else OverlayPosition.TOP_CENTER
        } else {
            style.position
        }

        when (effectivePosition) {
            OverlayPosition.TOP_CENTER -> {
                params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                params.x = 0
                params.y = if (style.animationType == OverlayAnimationType.TOP_NOTCH_DROP) {
                    dpToPx(6)
                } else {
                    dpToPx(38)
                }
            }
            OverlayPosition.SIDE_EDGE -> {
                params.gravity = Gravity.END or Gravity.CENTER_VERTICAL
                params.x = dpToPx(4)
                params.y = 0
            }
            OverlayPosition.BOTTOM_SMART -> {
                params.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                params.x = 0
                params.y = dpToPx(84)
            }
        }

        if (view.isAttachedToWindow) {
            try {
                wm.updateViewLayout(view, params)
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    private fun dragWindowBy(dx: Float, dy: Float) {
        val params = layoutParams ?: return
        val wm = windowManager ?: return
        val view = overlayView ?: return

        // Gravity.END puts +x from right edge toward center; invert dx when anchored on END
        val isEndAnchored = (params.gravity and Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.END
        params.x += if (isEndAnchored) -dx.roundToInt() else dx.roundToInt()
        params.y += dy.roundToInt()

        if (view.isAttachedToWindow) {
            try {
                wm.updateViewLayout(view, params)
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    private fun snapMagneticWindowToNearestEdge() {
        val params = layoutParams ?: return
        val wm = windowManager ?: return
        val view = overlayView ?: return

        params.x = dpToPx(6)
        if (view.isAttachedToWindow) {
            try {
                wm.updateViewLayout(view, params)
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).roundToInt()
    }

    private fun hideAndStopService() {
        autoDismissJob?.cancel()
        repeatJob?.cancel()
        uiState.update { it.copy(visible = false) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        _isRunningFlow.value = false
        autoDismissJob?.cancel()
        repeatJob?.cancel()
        uiState.update { it.copy(visible = false) }
        overlayView?.let { view ->
            if (view.isAttachedToWindow) {
                try {
                    windowManager?.removeViewImmediate(view)
                } catch (_: IllegalArgumentException) {
                }
            }
        }
        overlayView = null
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
    }
}
