package com.example.domain.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.RecitationState
import com.example.domain.notifications.NoorNotificationHelper

internal interface QuranRecitationTransport {
    fun onTransportTogglePlayPause()
    fun onTransportNextAyah()
    fun onTransportPreviousAyah()
    fun onTransportStop()
    fun onTransportPauseForFocusLoss()
}

internal object QuranRecitationBridge {
    @Volatile
    var transport: QuranRecitationTransport? = null

    @Volatile
    var latestState: RecitationState = RecitationState()

    @Volatile
    var latestSurahNameArabic: String = "القرآن الكريم"
}

/**
 * Foreground MediaPlayback Service backed by Android platform MediaSession and MediaStyle
 * notification so Quran recitation continues seamlessly on lock-screen and background.
 */
class QuranRecitationService : Service() {

    private var mediaSession: MediaSession? = null
    private var noisyReceiverRegistered = false

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                QuranRecitationBridge.transport?.onTransportPauseForFocusLoss()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        val session = MediaSession(this, "ANASQOR_QURAN_RECITATION").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    QuranRecitationBridge.transport?.onTransportTogglePlayPause()
                }

                override fun onPause() {
                    QuranRecitationBridge.transport?.onTransportTogglePlayPause()
                }

                override fun onSkipToNext() {
                    QuranRecitationBridge.transport?.onTransportNextAyah()
                }

                override fun onSkipToPrevious() {
                    QuranRecitationBridge.transport?.onTransportPreviousAyah()
                }

                override fun onStop() {
                    QuranRecitationBridge.transport?.onTransportStop()
                }
            })
            isActive = true
        }
        mediaSession = session

        if (!noisyReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> QuranRecitationBridge.transport?.onTransportTogglePlayPause()
            ACTION_NEXT -> QuranRecitationBridge.transport?.onTransportNextAyah()
            ACTION_PREV -> QuranRecitationBridge.transport?.onTransportPreviousAyah()
            ACTION_STOP -> {
                QuranRecitationBridge.transport?.onTransportStop()
                stopSelfAndClearForeground()
                return START_NOT_STICKY
            }
            else -> updateMediaNotificationAndSession()
        }
        return START_NOT_STICKY
    }

    private fun updateMediaNotificationAndSession() {
        val state = QuranRecitationBridge.latestState
        if (state.status == AudioPlaybackStatus.IDLE || state.status == AudioPlaybackStatus.ERROR) {
            stopSelfAndClearForeground()
            return
        }

        val isPlaying = state.status == AudioPlaybackStatus.PLAYING || state.status == AudioPlaybackStatus.LOADING
        val surahName = QuranRecitationBridge.latestSurahNameArabic.ifBlank { "القرآن الكريم" }
        val reciterName = state.reciter?.nameArabic ?: "تلاوة قرآنية"
        val title = "$surahName • الآية ${state.ayahNumber}"

        val session = mediaSession
        if (session != null) {
            val pbState = PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackState.ACTION_STOP
                )
                .setState(
                    if (state.status == AudioPlaybackStatus.PLAYING) {
                        PlaybackState.STATE_PLAYING
                    } else if (state.status == AudioPlaybackStatus.LOADING) {
                        PlaybackState.STATE_BUFFERING
                    } else {
                        PlaybackState.STATE_PAUSED
                    },
                    state.positionMs.toLong(),
                    state.playbackSpeed
                )
                .build()
            session.setPlaybackState(pbState)
            session.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, reciterName)
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, "Noor Al-Abad • نُور الأَبَد")
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, state.durationMs.toLong())
                    .build()
            )
            session.isActive = true
        }

        val notification = buildMediaNotification(
            title = title,
            subtitle = reciterName,
            isPlaying = isPlaying,
            token = session?.sessionToken
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun buildMediaNotification(
        title: String,
        subtitle: String,
        isPlaying: Boolean,
        token: MediaSession.Token?
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(NoorNotificationHelper.EXTRA_TARGET_ROUTE, "quran")
        }
        val contentPending = PendingIntent.getActivity(
            this,
            301,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = servicePendingIntent(ACTION_PREV, 302)
        val togglePending = servicePendingIntent(ACTION_TOGGLE_PLAY_PAUSE, 303)
        val nextPending = servicePendingIntent(ACTION_NEXT, 304)
        val stopPending = servicePendingIntent(ACTION_STOP, 305)

        val toggleIcon = if (isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val toggleLabel = if (isPlaying) "إيقاف مؤقت" else "تشغيل"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_brand)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(contentPending)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(android.R.drawable.ic_media_previous, "السابق", prevPending)
            .addAction(toggleIcon, toggleLabel, togglePending)
            .addAction(android.R.drawable.ic_media_next, "التالي", nextPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", stopPending)

        val platformNotification = builder.build()
        if (token != null) {
            val mediaStyle = Notification.MediaStyle()
                .setMediaSession(token)
                .setShowActionsInCompactView(0, 1, 2)
            return Notification.Builder.recoverBuilder(this, platformNotification)
                .setStyle(mediaStyle)
                .build()
        }
        return platformNotification
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, QuranRecitationService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تلاوة القرآن الكريم",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "أدوات التحكم بالتلاوة القرآنية في الخلفية وشاشة القفل"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun stopSelfAndClearForeground() {
        runCatching {
            mediaSession?.isActive = false
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (noisyReceiverRegistered) {
            runCatching { unregisterReceiver(becomingNoisyReceiver) }
            noisyReceiverRegistered = false
        }
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "anasqor_recitation_channel"
        private const val NOTIFICATION_ID = 4409

        const val ACTION_SYNC = "com.example.noor.RECITATION_SYNC"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.noor.RECITATION_TOGGLE"
        const val ACTION_NEXT = "com.example.noor.RECITATION_NEXT"
        const val ACTION_PREV = "com.example.noor.RECITATION_PREV"
        const val ACTION_STOP = "com.example.noor.RECITATION_STOP"

        fun syncPlayback(context: Context) {
            val status = QuranRecitationBridge.latestState.status
            if (status == AudioPlaybackStatus.IDLE || status == AudioPlaybackStatus.ERROR) {
                stopService(context)
                return
            }
            val intent = Intent(context, QuranRecitationService::class.java).setAction(ACTION_SYNC)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stopService(context: Context) {
            runCatching {
                context.stopService(Intent(context, QuranRecitationService::class.java))
            }
        }
    }
}
