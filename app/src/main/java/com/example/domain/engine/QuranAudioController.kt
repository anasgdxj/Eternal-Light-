package com.example.domain.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.RecitationRepeatMode
import com.example.domain.model.RecitationState
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class QuranAudioController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var fallbackJob: Job? = null

    private val _state = MutableStateFlow(RecitationState())
    val state: StateFlow<RecitationState> = _state.asStateFlow()

    private var activeSurah: Surah? = null
    private var activeReciter: Reciter? = null
    private var currentSpeed: Float = 1.0f
    private var currentRepeatMode: RecitationRepeatMode = RecitationRepeatMode.NONE

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        currentSpeed = clamped
        _state.value = _state.value.copy(playbackSpeed = clamped)
        val mp = mediaPlayer
        if (mp != null && _state.value.status == AudioPlaybackStatus.PLAYING) {
            try {
                mp.playbackParams = mp.playbackParams.setSpeed(clamped)
            } catch (_: Exception) {
            }
        }
    }

    fun cycleRepeatMode(): RecitationRepeatMode {
        val next = when (currentRepeatMode) {
            RecitationRepeatMode.NONE -> RecitationRepeatMode.REPEAT_AYAH
            RecitationRepeatMode.REPEAT_AYAH -> RecitationRepeatMode.REPEAT_SURAH
            RecitationRepeatMode.REPEAT_SURAH -> RecitationRepeatMode.NONE
        }
        currentRepeatMode = next
        _state.value = _state.value.copy(repeatMode = next)
        return next
    }

    fun playAyah(surah: Surah, ayahNumber: Int, reciter: Reciter) {
        val clampedAyah = ayahNumber.coerceIn(1, surah.ayahCount)
        activeSurah = surah
        activeReciter = reciter
        stopInternal(resetIdle = false)

        _state.value = RecitationState(
            surahId = surah.id,
            ayahNumber = clampedAyah,
            status = AudioPlaybackStatus.LOADING,
            reciter = reciter,
            progressFraction = 0f,
            playbackSpeed = currentSpeed,
            repeatMode = currentRepeatMode,
            durationMs = 0,
            positionMs = 0,
            statusMessage = "جارٍ تهيئة تلاوة ${reciter.nameArabic}"
        )

        if (!isNetworkAvailable()) {
            startCalmOfflineFallback(surah, clampedAyah, reciter)
            return
        }

        val url = reciter.ayahAudioUrl(surah.id, clampedAyah)
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { mp ->
                    try {
                        mp.playbackParams = mp.playbackParams.setSpeed(currentSpeed)
                    } catch (_: Exception) {
                    }
                    mp.start()
                    _state.value = _state.value.copy(
                        status = AudioPlaybackStatus.PLAYING,
                        durationMs = mp.duration.coerceAtLeast(0),
                        positionMs = 0,
                        statusMessage = "يتلو الآن: ${surah.nameArabic} - آية $clampedAyah"
                    )
                    startProgressTracking()
                }
                setOnCompletionListener {
                    handleAyahCompleted(surah, clampedAyah, reciter)
                }
                setOnErrorListener { _, _, _ ->
                    startCalmOfflineFallback(surah, clampedAyah, reciter)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            startCalmOfflineFallback(surah, clampedAyah, reciter)
        }
    }

    fun playNextAyah(surah: Surah, reciter: Reciter) {
        val current = _state.value
        val nextAyah = if (current.surahId == surah.id && current.status != AudioPlaybackStatus.IDLE) {
            if (current.ayahNumber < surah.ayahCount) current.ayahNumber + 1 else 1
        } else {
            1
        }
        playAyah(surah, nextAyah, reciter)
    }

    fun playPreviousAyah(surah: Surah, reciter: Reciter) {
        val current = _state.value
        val prevAyah = if (current.surahId == surah.id && current.status != AudioPlaybackStatus.IDLE) {
            if (current.ayahNumber > 1) current.ayahNumber - 1 else surah.ayahCount
        } else {
            1
        }
        playAyah(surah, prevAyah, reciter)
    }

    fun seekToFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val status = _state.value.status
        val mp = mediaPlayer
        if (mp != null && (status == AudioPlaybackStatus.PLAYING || status == AudioPlaybackStatus.PAUSED)) {
            try {
                val dur = mp.duration.coerceAtLeast(1)
                val targetMs = (dur * clamped).toInt()
                mp.seekTo(targetMs)
                _state.value = _state.value.copy(
                    progressFraction = clamped,
                    positionMs = targetMs,
                    durationMs = dur
                )
            } catch (_: Exception) {
            }
        } else if (status == AudioPlaybackStatus.OFFLINE_FALLBACK) {
            val dur = _state.value.durationMs.coerceAtLeast(1)
            _state.value = _state.value.copy(
                progressFraction = clamped,
                positionMs = (dur * clamped).toInt()
            )
        }
    }

    fun togglePlayPause(surah: Surah, currentAyah: Int, reciter: Reciter) {
        val current = _state.value
        when {
            current.status == AudioPlaybackStatus.PLAYING && current.surahId == surah.id -> {
                mediaPlayer?.pause()
                progressJob?.cancel()
                _state.value = current.copy(
                    status = AudioPlaybackStatus.PAUSED,
                    statusMessage = "تلاوة متوقفة مؤقتاً"
                )
            }
            current.status == AudioPlaybackStatus.PAUSED && current.surahId == surah.id -> {
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        mp.playbackParams = mp.playbackParams.setSpeed(currentSpeed)
                    } catch (_: Exception) {
                    }
                    mp.start()
                    _state.value = current.copy(
                        status = AudioPlaybackStatus.PLAYING,
                        statusMessage = "يتلو الآن: ${surah.nameArabic} - آية ${current.ayahNumber}"
                    )
                    startProgressTracking()
                } else {
                    playAyah(surah, current.ayahNumber, reciter)
                }
            }
            current.status == AudioPlaybackStatus.OFFLINE_FALLBACK && current.surahId == surah.id -> {
                stop()
            }
            else -> {
                playAyah(surah, currentAyah, reciter)
            }
        }
    }

    fun stop() {
        stopInternal(resetIdle = true)
    }

    private fun stopInternal(resetIdle: Boolean) {
        progressJob?.cancel()
        fallbackJob?.cancel()
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        if (resetIdle) {
            _state.value = _state.value.copy(
                status = AudioPlaybackStatus.IDLE,
                progressFraction = 0f,
                durationMs = 0,
                positionMs = 0,
                statusMessage = null
            )
        }
    }

    private fun startProgressTracking() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (true) {
                val mp = mediaPlayer ?: break
                if (mp.isPlaying) {
                    val dur = mp.duration.coerceAtLeast(1)
                    val pos = mp.currentPosition.coerceIn(0, dur)
                    _state.value = _state.value.copy(
                        progressFraction = pos.toFloat() / dur.toFloat(),
                        durationMs = dur,
                        positionMs = pos
                    )
                }
                delay(180L)
            }
        }
    }

    private fun handleAyahCompleted(surah: Surah, currentAyah: Int, reciter: Reciter) {
        when (currentRepeatMode) {
            RecitationRepeatMode.REPEAT_AYAH -> playAyah(surah, currentAyah, reciter)
            RecitationRepeatMode.REPEAT_SURAH -> {
                val next = if (currentAyah < surah.ayahCount) currentAyah + 1 else 1
                playAyah(surah, next, reciter)
            }
            RecitationRepeatMode.NONE -> {
                if (currentAyah < surah.ayahCount) {
                    playAyah(surah, currentAyah + 1, reciter)
                } else {
                    stopInternal(resetIdle = true)
                }
            }
        }
    }

    private fun startCalmOfflineFallback(surah: Surah, ayahNumber: Int, reciter: Reciter) {
        stopInternal(resetIdle = false)
        _state.value = RecitationState(
            surahId = surah.id,
            ayahNumber = ayahNumber,
            status = AudioPlaybackStatus.OFFLINE_FALLBACK,
            reciter = reciter,
            progressFraction = 0f,
            playbackSpeed = currentSpeed,
            repeatMode = currentRepeatMode,
            durationMs = 6000,
            positionMs = 0,
            statusMessage = "وضع القراءة الهادئة (لا يتوفر اتصال بالصوت حالياً)"
        )
        fallbackJob = scope.launch(Dispatchers.Main) {
            val steps = 40
            for (i in 1..steps) {
                val stepDelay = (150f / currentSpeed).toLong().coerceIn(75L, 250L)
                delay(stepDelay)
                _state.value = _state.value.copy(
                    progressFraction = i.toFloat() / steps.toFloat(),
                    positionMs = ((6000f * i) / steps).toInt()
                )
            }
            when (currentRepeatMode) {
                RecitationRepeatMode.REPEAT_AYAH -> startCalmOfflineFallback(surah, ayahNumber, reciter)
                RecitationRepeatMode.REPEAT_SURAH -> {
                    val next = if (ayahNumber < surah.ayahCount) ayahNumber + 1 else 1
                    startCalmOfflineFallback(surah, next, reciter)
                }
                RecitationRepeatMode.NONE -> {
                    if (ayahNumber < surah.ayahCount) {
                        startCalmOfflineFallback(surah, ayahNumber + 1, reciter)
                    } else {
                        stop()
                    }
                }
            }
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun release() {
        stopInternal(resetIdle = true)
    }
}
