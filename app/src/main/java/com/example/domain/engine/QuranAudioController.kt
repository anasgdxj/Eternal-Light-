package com.example.domain.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.example.data.local.QuranAudioDownloadRepository
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.HifzLoopConfig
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class QuranAudioController(
    private val context: Context,
    private val scope: CoroutineScope
) : QuranRecitationTransport {
    private val audioDownloadRepository = QuranAudioDownloadRepository(context)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var playbackGeneration: Long = 0L

    private val _state = MutableStateFlow(RecitationState())
    val state: StateFlow<RecitationState> = _state

    private val _sleepTimerRemainingSeconds = MutableStateFlow<Int?>(null)
    val sleepTimerRemainingSeconds: StateFlow<Int?> = _sleepTimerRemainingSeconds

    private var currentSpeed: Float = 1.0f
    private var currentRepeatMode: RecitationRepeatMode = RecitationRepeatMode.NONE
    private var hifzConfig: HifzLoopConfig = HifzLoopConfig()
    private var activeSurah: Surah? = null
    private var activeReciter: Reciter? = null
    private var resolveNextSurah: ((Int) -> Surah?)? = null
    private var resolvePreviousSurah: ((Int) -> Surah?)? = null
    private var onPlaybackPositionChanged: ((Surah, Int) -> Unit)? = null

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> onTransportStop()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> onTransportPauseForFocusLoss()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { mediaPlayer?.setVolume(0.28f, 0.28f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
            }
        }
    }

    init {
        QuranRecitationBridge.transport = this
    }

    fun configureSurahNavigation(
        onResolveNextSurah: (Int) -> Surah?,
        onResolvePreviousSurah: (Int) -> Surah?,
        onPositionChanged: (Surah, Int) -> Unit
    ) {
        resolveNextSurah = onResolveNextSurah
        resolvePreviousSurah = onResolvePreviousSurah
        onPlaybackPositionChanged = onPositionChanged
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (minutes == null || minutes <= 0) {
            _sleepTimerRemainingSeconds.value = null
            return
        }
        var remainingSec = minutes * 60
        _sleepTimerRemainingSeconds.value = remainingSec
        sleepTimerJob = scope.launch(Dispatchers.Main) {
            while (isActive && remainingSec > 0) {
                delay(1000L)
                remainingSec--
                _sleepTimerRemainingSeconds.value = remainingSec
            }
            if (isActive && remainingSec <= 0) {
                _sleepTimerRemainingSeconds.value = null
                onTransportPauseForFocusLoss()
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        currentSpeed = clamped
        publishState(_state.value.copy(playbackSpeed = clamped), syncService = false)

        val player = mediaPlayer
        if (player != null &&
            (_state.value.status == AudioPlaybackStatus.PLAYING ||
                _state.value.status == AudioPlaybackStatus.PAUSED)
        ) {
            runCatching {
                player.playbackParams = player.playbackParams.setSpeed(clamped)
            }
        }
    }

    private fun applyPlaybackSpeedSafely(player: MediaPlayer, speed: Float) {
        if (abs(speed - 1.0f) <= 0.01f) return
        runCatching {
            player.playbackParams = player.playbackParams.setSpeed(speed)
        }
    }

    fun cycleRepeatMode(): RecitationRepeatMode {
        currentRepeatMode = when (currentRepeatMode) {
            RecitationRepeatMode.NONE -> RecitationRepeatMode.REPEAT_AYAH
            RecitationRepeatMode.REPEAT_AYAH -> RecitationRepeatMode.REPEAT_SURAH
            RecitationRepeatMode.REPEAT_SURAH -> RecitationRepeatMode.NONE
        }
        publishState(_state.value.copy(repeatMode = currentRepeatMode), syncService = false)
        return currentRepeatMode
    }

    fun updateHifzLoop(
        enabled: Boolean,
        startAyah: Int,
        endAyah: Int,
        repeatPerAyah: Int,
        maxAyahInSurah: Int
    ) {
        val safeMax = maxAyahInSurah.coerceAtLeast(1)
        val safeStart = startAyah.coerceIn(1, safeMax)
        val safeEnd = endAyah.coerceIn(safeStart, safeMax)
        val safeRepeat = repeatPerAyah.coerceIn(1, 10)
        hifzConfig = HifzLoopConfig(
            enabled = enabled,
            startAyah = safeStart,
            endAyah = safeEnd,
            repeatPerAyah = safeRepeat,
            currentRepeatIndex = 1
        )
        publishState(_state.value.copy(hifzLoop = hifzConfig), syncService = false)
    }

    fun playAyah(surah: Surah, ayahNumber: Int, reciter: Reciter, resetHifzRepeat: Boolean = true) {
        val clampedAyah = ayahNumber.coerceIn(1, surah.ayahCount)
        activeSurah = surah
        activeReciter = reciter

        if (resetHifzRepeat) {
            val safeStart = hifzConfig.startAyah.coerceIn(1, surah.ayahCount)
            val safeEnd = hifzConfig.endAyah.coerceIn(safeStart, surah.ayahCount)
            hifzConfig = hifzConfig.copy(
                startAyah = safeStart,
                endAyah = safeEnd,
                currentRepeatIndex = 1
            )
        }
        stopInternal(resetIdle = false)
        val requestGeneration = playbackGeneration

        publishState(
            RecitationState(
                surahId = surah.id,
                ayahNumber = clampedAyah,
                status = AudioPlaybackStatus.LOADING,
                reciter = reciter,
                progressFraction = 0f,
                playbackSpeed = currentSpeed,
                repeatMode = currentRepeatMode,
                durationMs = 0,
                positionMs = 0,
                statusMessage = "جارٍ تهيئة تلاوة ${reciter.nameArabic}",
                hifzLoop = hifzConfig
            ),
            syncService = true
        )

        val cachedAudioFile = audioDownloadRepository.findCachedAyahFile(
            reciter = reciter,
            surahId = surah.id,
            ayahNumber = clampedAyah
        )
        if (cachedAudioFile == null && !isNetworkAvailable()) {
            failPlayback(
                requestGeneration,
                "لا توجد نسخة محفوظة لهذه الآية ولا يتوفر اتصال إنترنت. نزّل السورة مسبقاً للاستماع دون اتصال."
            )
            return
        }

        requestAudioFocus()

        val player = try {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
            }
        } catch (_: Exception) {
            failPlayback(requestGeneration, "تعذر تهيئة مشغل الصوت على هذا الجهاز.")
            return
        }

        mediaPlayer = player
        player.setOnPreparedListener { preparedPlayer ->
            if (requestGeneration != playbackGeneration || mediaPlayer !== preparedPlayer) {
                runCatching { preparedPlayer.release() }
                return@setOnPreparedListener
            }

            try {
                applyPlaybackSpeedSafely(preparedPlayer, currentSpeed)
                preparedPlayer.start()
                publishState(
                    _state.value.copy(
                        status = AudioPlaybackStatus.PLAYING,
                        durationMs = preparedPlayer.duration.coerceAtLeast(0),
                        positionMs = 0,
                        progressFraction = 0f,
                        statusMessage = "يتلو الآن: ${surah.nameArabic} - آية $clampedAyah"
                    ),
                    syncService = true
                )
                onPlaybackPositionChanged?.invoke(surah, clampedAyah)
                startProgressTracking(requestGeneration)
            } catch (_: Exception) {
                failPlayback(
                    requestGeneration,
                    "تعذر بدء التلاوة. حاول تشغيل الآية مرة أخرى."
                )
            }
        }

        player.setOnCompletionListener { completedPlayer ->
            if (requestGeneration != playbackGeneration || mediaPlayer !== completedPlayer) {
                return@setOnCompletionListener
            }
            runCatching { completedPlayer.release() }
            mediaPlayer = null
            handleAyahCompleted(surah, clampedAyah, reciter, requestGeneration)
        }

        player.setOnErrorListener { failedPlayer, _, _ ->
            if (requestGeneration == playbackGeneration && mediaPlayer === failedPlayer) {
                failPlayback(
                    requestGeneration,
                    "تعذر تحميل ملف التلاوة من المصدر الصوتي. تحقق من الاتصال ثم أعد المحاولة."
                )
            } else {
                runCatching { failedPlayer.release() }
            }
            true
        }

        try {
            if (cachedAudioFile != null) {
                player.setDataSource(cachedAudioFile.absolutePath)
            } else {
                player.setDataSource(reciter.ayahAudioUrl(surah.id, clampedAyah))
            }
            player.prepareAsync()
        } catch (_: Exception) {
            failPlayback(
                requestGeneration,
                "تعذر الاتصال بمصدر التلاوة. تحقق من الإنترنت ثم أعد المحاولة."
            )
        }
    }

    fun playNextAyah(surah: Surah, reciter: Reciter) {
        val current = _state.value
        if (current.surahId == surah.id && current.status != AudioPlaybackStatus.IDLE) {
            if (current.ayahNumber < surah.ayahCount) {
                playAyah(surah, current.ayahNumber + 1, reciter)
            } else {
                val nextSurah = resolveNextSurah?.invoke(surah.id)
                if (nextSurah != null) {
                    playAyah(nextSurah, 1, reciter)
                } else {
                    playAyah(surah, 1, reciter)
                }
            }
        } else {
            playAyah(surah, 1, reciter)
        }
    }

    fun playPreviousAyah(surah: Surah, reciter: Reciter) {
        val current = _state.value
        if (current.surahId == surah.id && current.status != AudioPlaybackStatus.IDLE) {
            if (current.ayahNumber > 1) {
                playAyah(surah, current.ayahNumber - 1, reciter)
            } else {
                val prevSurah = resolvePreviousSurah?.invoke(surah.id)
                if (prevSurah != null) {
                    playAyah(prevSurah, prevSurah.ayahCount, reciter)
                } else {
                    playAyah(surah, surah.ayahCount, reciter)
                }
            }
        } else {
            playAyah(surah, 1, reciter)
        }
    }

    fun seekToFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val currentStatus = _state.value.status
        val player = mediaPlayer

        if (player != null &&
            (currentStatus == AudioPlaybackStatus.PLAYING ||
                currentStatus == AudioPlaybackStatus.PAUSED)
        ) {
            runCatching {
                val duration = player.duration.coerceAtLeast(1)
                val targetPosition = (duration * clamped).toInt()
                player.seekTo(targetPosition)
                publishState(
                    _state.value.copy(
                        progressFraction = clamped,
                        positionMs = targetPosition,
                        durationMs = duration
                    ),
                    syncService = false
                )
            }
        }
    }

    fun togglePlayPause(surah: Surah, currentAyah: Int, reciter: Reciter) {
        activeSurah = surah
        activeReciter = reciter
        val current = _state.value
        when {
            current.status == AudioPlaybackStatus.PLAYING && current.surahId == surah.id -> {
                pausePlaybackInternal()
            }

            current.status == AudioPlaybackStatus.PAUSED && current.surahId == surah.id -> {
                val player = mediaPlayer
                if (player == null) {
                    playAyah(surah, current.ayahNumber, reciter)
                    return
                }
                runCatching {
                    requestAudioFocus()
                    applyPlaybackSpeedSafely(player, currentSpeed)
                    player.start()
                    publishState(
                        current.copy(
                            status = AudioPlaybackStatus.PLAYING,
                            statusMessage = "يتلو الآن: ${surah.nameArabic} - آية ${current.ayahNumber}"
                        ),
                        syncService = true
                    )
                    startProgressTracking(playbackGeneration)
                }.onFailure {
                    failPlayback(playbackGeneration, "تعذر استئناف التلاوة. أعد تشغيل الآية.")
                }
            }

            current.status == AudioPlaybackStatus.ERROR && current.surahId == surah.id -> {
                playAyah(surah, current.ayahNumber, reciter)
            }

            current.status == AudioPlaybackStatus.LOADING && current.surahId == surah.id -> Unit

            else -> {
                val targetAyah = if (hifzConfig.enabled) {
                    hifzConfig.startAyah.coerceIn(1, surah.ayahCount)
                } else {
                    currentAyah
                }
                playAyah(surah, targetAyah, reciter)
            }
        }
    }

    private fun pausePlaybackInternal() {
        val current = _state.value
        val player = mediaPlayer ?: run {
            failPlayback(playbackGeneration, "فُقد اتصال مشغل الصوت. أعد تشغيل الآية.")
            return
        }
        runCatching {
            player.pause()
            progressJob?.cancel()
            publishState(
                current.copy(
                    status = AudioPlaybackStatus.PAUSED,
                    statusMessage = "التلاوة متوقفة مؤقتاً"
                ),
                syncService = true
            )
        }.onFailure {
            failPlayback(playbackGeneration, "تعذر إيقاف التلاوة مؤقتاً.")
        }
    }

    fun stop() {
        setSleepTimerMinutes(null)
        abandonAudioFocus()
        stopInternal(resetIdle = true)
    }

    override fun onTransportTogglePlayPause() {
        val surah = activeSurah ?: return
        val reciter = activeReciter ?: _state.value.reciter ?: return
        scope.launch(Dispatchers.Main) {
            togglePlayPause(surah, _state.value.ayahNumber, reciter)
        }
    }

    override fun onTransportNextAyah() {
        val surah = activeSurah ?: return
        val reciter = activeReciter ?: _state.value.reciter ?: return
        scope.launch(Dispatchers.Main) {
            playNextAyah(surah, reciter)
        }
    }

    override fun onTransportPreviousAyah() {
        val surah = activeSurah ?: return
        val reciter = activeReciter ?: _state.value.reciter ?: return
        scope.launch(Dispatchers.Main) {
            playPreviousAyah(surah, reciter)
        }
    }

    override fun onTransportStop() {
        scope.launch(Dispatchers.Main) {
            stop()
        }
    }

    override fun onTransportPauseForFocusLoss() {
        scope.launch(Dispatchers.Main) {
            if (_state.value.status == AudioPlaybackStatus.PLAYING) {
                pausePlaybackInternal()
            }
        }
    }

    private fun publishState(newState: RecitationState, syncService: Boolean) {
        _state.value = newState
        QuranRecitationBridge.latestState = newState
        QuranRecitationBridge.latestSurahNameArabic = activeSurah?.nameArabic ?: "القرآن الكريم"
        if (syncService) {
            QuranRecitationService.syncPlayback(context)
        }
    }

    private fun stopInternal(resetIdle: Boolean) {
        playbackGeneration += 1L
        progressJob?.cancel()
        progressJob = null
        releasePlayer()

        if (resetIdle) {
            hifzConfig = hifzConfig.copy(currentRepeatIndex = 1)
            publishState(
                _state.value.copy(
                    status = AudioPlaybackStatus.IDLE,
                    progressFraction = 0f,
                    durationMs = 0,
                    positionMs = 0,
                    statusMessage = null,
                    hifzLoop = hifzConfig
                ),
                syncService = true
            )
        }
    }

    private fun releasePlayer() {
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching { player.setOnPreparedListener(null) }
            runCatching { player.setOnCompletionListener(null) }
            runCatching { player.setOnErrorListener(null) }
            runCatching { player.stop() }
            runCatching { player.release() }
        }
    }

    private fun startProgressTracking(requestGeneration: Long) {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive && requestGeneration == playbackGeneration) {
                val player = mediaPlayer ?: break
                try {
                    if (player.isPlaying) {
                        val duration = player.duration.coerceAtLeast(1)
                        val position = player.currentPosition.coerceIn(0, duration)
                        val updated = _state.value.copy(
                            progressFraction = position.toFloat() / duration.toFloat(),
                            durationMs = duration,
                            positionMs = position
                        )
                        _state.value = updated
                        QuranRecitationBridge.latestState = updated
                    }
                } catch (_: Exception) {
                    failPlayback(
                        requestGeneration,
                        "انقطع مشغل الصوت. أعد تشغيل الآية للمتابعة."
                    )
                    break
                }
                delay(180L)
            }
        }
    }

    private fun nextHifzStep(surah: Surah, currentAyah: Int): Int? {
        if (!hifzConfig.enabled) return null
        val start = hifzConfig.startAyah.coerceIn(1, surah.ayahCount)
        val end = hifzConfig.endAyah.coerceIn(start, surah.ayahCount)
        return if (hifzConfig.currentRepeatIndex < hifzConfig.repeatPerAyah) {
            hifzConfig = hifzConfig.copy(currentRepeatIndex = hifzConfig.currentRepeatIndex + 1)
            currentAyah.coerceIn(start, end)
        } else {
            hifzConfig = hifzConfig.copy(currentRepeatIndex = 1)
            if (currentAyah in start until end) currentAyah + 1 else start
        }
    }

    private fun handleAyahCompleted(
        surah: Surah,
        currentAyah: Int,
        reciter: Reciter,
        completedGeneration: Long
    ) {
        if (completedGeneration != playbackGeneration) return
        val hifzNext = nextHifzStep(surah, currentAyah)
        if (hifzNext != null) {
            playAyah(surah, hifzNext, reciter, resetHifzRepeat = false)
            return
        }
        when (currentRepeatMode) {
            RecitationRepeatMode.REPEAT_AYAH -> playAyah(surah, currentAyah, reciter)
            RecitationRepeatMode.REPEAT_SURAH -> {
                val nextAyah = if (currentAyah < surah.ayahCount) currentAyah + 1 else 1
                playAyah(surah, nextAyah, reciter)
            }
            RecitationRepeatMode.NONE -> {
                if (currentAyah < surah.ayahCount) {
                    playAyah(surah, currentAyah + 1, reciter)
                } else {
                    val nextSurah = resolveNextSurah?.invoke(surah.id)
                    if (nextSurah != null) {
                        playAyah(nextSurah, 1, reciter)
                    } else {
                        stop()
                    }
                }
            }
        }
    }

    private fun failPlayback(requestGeneration: Long, message: String) {
        if (requestGeneration != playbackGeneration) return
        progressJob?.cancel()
        progressJob = null
        releasePlayer()
        abandonAudioFocus()
        publishState(
            _state.value.copy(
                status = AudioPlaybackStatus.ERROR,
                progressFraction = 0f,
                durationMs = 0,
                positionMs = 0,
                statusMessage = message
            ),
            syncService = true
        )
    }

    @Suppress("DEPRECATION")
    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                focusRequest = req
                manager.requestAudioFocus(req)
            } else {
                manager.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { manager.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                manager.abandonAudioFocus(audioFocusListener)
            }
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun release() {
        if (QuranRecitationBridge.transport === this) {
            QuranRecitationBridge.transport = null
        }
        stop()
    }
}
