package com.example.blurshield.overlay

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.blurshield.data.BlurShieldPreferencesDataStore
import com.example.blurshield.engine.ContentDetectionEngine
import com.example.blurshield.engine.OnDeviceFaceAndSceneDetectionEngine
import com.example.blurshield.engine.ScreenCaptureManager
import com.example.blurshield.model.BlurShieldServiceStatus
import com.example.blurshield.model.BlurShieldSettings
import com.example.blurshield.model.DetectionResult
import com.example.domain.notifications.NoorNotificationHelper
import com.example.ui.theme.NoorLightingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BlurShieldLiveSnapshot(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val status: BlurShieldServiceStatus = BlurShieldServiceStatus.INACTIVE,
    val activeRegionsCount: Int = 0,
    val lastInferenceMs: Long = 0L
)

/**
 * Foreground Service orchestrating on-device screen analysis ([ScreenCaptureManager]),
 * local AI/CV detection ([ContentDetectionEngine]), and floating blur rendering ([OverlayBlurController]).
 *
 * Android 14+ Compliance:
 * - Declares `android:foregroundServiceType="mediaProjection"` in AndroidManifest.xml.
 * - Starts foreground ONLY after user grants MediaProjection consent ([resultCode] + [data]).
 * - Calls [startForeground] BEFORE obtaining [android.media.projection.MediaProjection].
 */
class BlurShieldForegroundService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    companion object {
        const val ACTION_START_SHIELD = "com.example.blurshield.action.START"
        const val ACTION_STOP_SHIELD = "com.example.blurshield.action.STOP"
        const val ACTION_TOGGLE_PAUSE = "com.example.blurshield.action.TOGGLE_PAUSE"
        const val ACTION_TEMP_PEEK = "com.example.blurshield.action.TEMP_PEEK"

        const val EXTRA_PROJECTION_RESULT_CODE = "extra_projection_result_code"
        const val EXTRA_PROJECTION_DATA_INTENT = "extra_projection_data_intent"

        private const val CHANNEL_ID = "noor_blur_shield_service"
        private const val NOTIFICATION_ID = 4480

        private val _liveState = MutableStateFlow(BlurShieldLiveSnapshot())
        val liveState: StateFlow<BlurShieldLiveSnapshot> = _liveState.asStateFlow()

        fun start(context: Context, resultCode: Int, projectionDataIntent: Intent) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, BlurShieldForegroundService::class.java).apply {
                action = ACTION_START_SHIELD
                putExtra(EXTRA_PROJECTION_RESULT_CODE, resultCode)
                putExtra(EXTRA_PROJECTION_DATA_INTENT, projectionDataIntent)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val stopIntent = Intent(context, BlurShieldForegroundService::class.java).apply {
                action = ACTION_STOP_SHIELD
            }
            runCatching { context.stopService(stopIntent) }
        }
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var prefsDataStore: BlurShieldPreferencesDataStore
    private val detectionEngine: ContentDetectionEngine = OnDeviceFaceAndSceneDetectionEngine()
    private var captureManager: ScreenCaptureManager? = null
    private var overlayController: OverlayBlurController? = null

    @Volatile
    private var currentSettings: BlurShieldSettings = BlurShieldSettings()

    @Volatile
    private var isPaused: Boolean = false

    @Volatile
    private var isPeeking: Boolean = false

    private var latestDetection = DetectionResult()

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        prefsDataStore = BlurShieldPreferencesDataStore(applicationContext)
        ensureNotificationChannel()

        overlayController = OverlayBlurController(
            context = this,
            scope = serviceScope,
            lifecycleOwner = this,
            viewModelStoreOwner = this,
            savedStateRegistryOwner = this,
            onPeekStateChanged = { peeking ->
                isPeeking = peeking
                syncLiveSnapshot()
            }
        )

        captureManager = ScreenCaptureManager(
            context = this,
            onFrameAvailable = { bitmap ->
                if (!isPaused && !isPeeking) {
                    val snapshotSettings = currentSettings
                    serviceScope.launch {
                        val result = detectionEngine.analyzeFrame(
                            frame = bitmap,
                            mode = snapshotSettings.protectionMode
                        )
                        latestDetection = result
                        overlayController?.updateDetection(
                            result = result,
                            mode = snapshotSettings.protectionMode,
                            blurIntensity = snapshotSettings.blurIntensity,
                            holdToPeekEnabled = snapshotSettings.holdToPeekEnabled,
                            isPaused = isPaused,
                            lightingMode = NoorLightingMode.SACRED_NIGHT
                        )
                        syncLiveSnapshot()
                    }
                }
            },
            onProjectionStopped = {
                serviceScope.launch { stopShieldAndSelf() }
            }
        )

        serviceScope.launch {
            detectionEngine.initialize()
        }

        serviceScope.launch {
            prefsDataStore.settingsFlow.collect { updated ->
                currentSettings = updated
                captureManager?.frameIntervalMs = updated.frameIntervalMs
                overlayController?.updateDetection(
                    result = latestDetection,
                    mode = updated.protectionMode,
                    blurIntensity = updated.blurIntensity,
                    holdToPeekEnabled = updated.holdToPeekEnabled,
                    isPaused = isPaused,
                    lightingMode = NoorLightingMode.SACRED_NIGHT
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SHIELD -> {
                stopShieldAndSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                isPaused = !isPaused
                overlayController?.updateDetection(
                    result = if (isPaused) DetectionResult() else latestDetection,
                    mode = currentSettings.protectionMode,
                    blurIntensity = currentSettings.blurIntensity,
                    holdToPeekEnabled = currentSettings.holdToPeekEnabled,
                    isPaused = isPaused,
                    lightingMode = NoorLightingMode.SACRED_NIGHT
                )
                refreshNotification()
                syncLiveSnapshot()
            }
            ACTION_TEMP_PEEK -> {
                overlayController?.triggerTimedPeek(3500L)
            }
            ACTION_START_SHIELD -> {
                val resultCode = intent.getIntExtra(EXTRA_PROJECTION_RESULT_CODE, Activity.RESULT_CANCELED)
                val projectionIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA_INTENT)
                }

                if (!Settings.canDrawOverlays(this) || resultCode != Activity.RESULT_OK || projectionIntent == null) {
                    stopShieldAndSelf()
                    return START_NOT_STICKY
                }

                // Mandatory Android 14+ order: call startForeground(mediaProjection) BEFORE getMediaProjection()
                startForegroundWithProjectionType()
                if (overlayController?.attach() != true) {
                    stopShieldAndSelf()
                    return START_NOT_STICKY
                }

                captureManager?.frameIntervalMs = currentSettings.frameIntervalMs
                val started = captureManager?.start(resultCode, projectionIntent) ?: false
                if (!started) {
                    stopShieldAndSelf()
                    return START_NOT_STICKY
                }

                isPaused = false
                syncLiveSnapshot(isRunning = true)
                BlurTileService.requestTileSync(this)
            }
            else -> {
                if (!_liveState.value.isRunning) {
                    stopShieldAndSelf()
                    return START_NOT_STICKY
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithProjectionType() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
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
                    getString(R.string.blur_shield_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.blur_shield_channel_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun refreshNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE, "blur_shield")
        }
        val openPending = PendingIntent.getActivity(
            this,
            4481,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, BlurShieldForegroundService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val pausePending = PendingIntent.getService(
            this,
            4482,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, BlurShieldForegroundService::class.java).apply {
            action = ACTION_STOP_SHIELD
        }
        val stopPending = PendingIntent.getService(
            this,
            4483,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isPaused) {
            getString(R.string.blur_shield_notif_paused_title)
        } else {
            getString(R.string.blur_shield_notif_active_title)
        }
        val body = if (isPaused) {
            getString(R.string.blur_shield_notif_paused_body)
        } else {
            getString(R.string.blur_shield_notif_active_body, currentSettings.protectionMode.titleArabic)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_noor)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, if (isPaused) "استئناف" else "إيقاف مؤقت", pausePending)
            .addAction(0, "إيقاف الدرع", stopPending)
            .build()
    }

    private fun syncLiveSnapshot(isRunning: Boolean = _liveState.value.isRunning) {
        val status = when {
            !isRunning -> BlurShieldServiceStatus.INACTIVE
            isPeeking -> BlurShieldServiceStatus.PEEKING_TEMPORARILY
            !isPaused && latestDetection.hasProtectedContent -> BlurShieldServiceStatus.ACTIVE_SHIELDING
            else -> BlurShieldServiceStatus.ACTIVE_MONITORING
        }
        _liveState.update {
            BlurShieldLiveSnapshot(
                isRunning = isRunning,
                isPaused = isPaused,
                status = status,
                activeRegionsCount = if (isPaused) 0 else latestDetection.regions.size,
                lastInferenceMs = latestDetection.inferenceTimeMs
            )
        }
    }

    private fun stopShieldAndSelf() {
        captureManager?.stop()
        overlayController?.detach()
        _liveState.value = BlurShieldLiveSnapshot()
        BlurTileService.requestTileSync(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        captureManager?.stop()
        overlayController?.detach()
        detectionEngine.release()
        _liveState.value = BlurShieldLiveSnapshot()
        BlurTileService.requestTileSync(this)

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
    }
}
