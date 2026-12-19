package com.example.blurshield.overlay

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.R
import com.example.blurshield.model.BlurShieldServiceStatus
import com.example.domain.notifications.NoorNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Quick Settings Tile for instant one-tap control of Smart Blur Shield from Android's shade.
 * - Live syncs with [BlurShieldForegroundService.liveState] while listening.
 * - Tapping while active stops the ForegroundService immediately (with lock-screen support).
 * - Tapping while inactive opens the Smart Blur Shield hub cleanly so Android's mandatory
 *   MediaProjection & Draw-Over-Apps user consents are granted securely.
 */
class BlurTileService : TileService() {

    private var tileScope: CoroutineScope? = null
    private var liveObserverJob: Job? = null

    companion object {
        fun requestTileSync(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, BlurTileService::class.java)
                )
            }
        }
    }

    override fun onTileAdded() {
        super.onTileAdded()
        updateTile(BlurShieldForegroundService.liveState.value)
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTile(BlurShieldForegroundService.liveState.value)
        liveObserverJob?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        tileScope = scope
        liveObserverJob = scope.launch {
            BlurShieldForegroundService.liveState.collect { snapshot ->
                updateTile(snapshot)
            }
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        liveObserverJob?.cancel()
        liveObserverJob = null
        tileScope?.cancel()
        tileScope = null
    }

    override fun onTileRemoved() {
        super.onTileRemoved()
        onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val action = {
            val isActive = BlurShieldForegroundService.liveState.value.isRunning
            if (isActive) {
                BlurShieldForegroundService.stop(this)
                updateTile(BlurShieldLiveSnapshot())
            } else {
                openBlurShieldHub()
            }
        }

        if (isLocked) {
            unlockAndRun(action)
        } else {
            action()
        }
    }

    private fun openBlurShieldHub() {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE, "blur_shield")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                this,
                4490,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launchIntent)
        }
    }

    private fun updateTile(snapshot: BlurShieldLiveSnapshot) {
        val tile = qsTile ?: return
        val active = snapshot.isRunning
        tile.label = getString(R.string.blur_shield_tile_label)
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE

        val subtitleText = when {
            !active -> getString(R.string.blur_shield_tile_subtitle_off)
            snapshot.isPaused -> getString(R.string.blur_shield_tile_subtitle_paused)
            snapshot.status == BlurShieldServiceStatus.PEEKING_TEMPORARILY -> {
                getString(R.string.blur_shield_tile_subtitle_peeking)
            }
            snapshot.status == BlurShieldServiceStatus.ACTIVE_SHIELDING && snapshot.activeRegionsCount > 0 -> {
                getString(R.string.blur_shield_tile_subtitle_shielding, snapshot.activeRegionsCount)
            }
            else -> getString(R.string.blur_shield_tile_subtitle_on)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitleText
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tile.stateDescription = subtitleText
            tile.contentDescription = if (active) {
                getString(R.string.blur_shield_tile_desc_active)
            } else {
                getString(R.string.blur_shield_tile_desc_inactive)
            }
        }
        tile.updateTile()
    }
}
