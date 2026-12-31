package com.example.call

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Handles audio playback for recorded calls with true Pause/Resume,
 * skip forward/back, speed control (0.5x..2.0x), and proper AudioFocus handling.
 */
internal object RecordingPlaybackController {
    private val playbackHandler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var playbackAudioManager: AudioManager? = null
    private var playbackFocusRequest: AudioFocusRequest? = null
    private var playbackFocusListener: AudioManager.OnAudioFocusChangeListener? = null

    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _playbackDurationMs = MutableStateFlow(0)
    val playbackDurationMs: StateFlow<Int> = _playbackDurationMs.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    @Synchronized
    fun togglePlayback(context: Context, item: CallRecordingItem): Boolean {
        if (_playingId.value == item.id) {
            return pauseOrResumePlayback()
        }
        if (item.file == null && item.contentUri == null) return false
        stopPlayback()
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(AudioManager::class.java)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val focusGranted = requestPlaybackAudioFocus(am, audioAttrs)
        if (!focusGranted) return false
        var createdPlayer: MediaPlayer? = null
        val mp = try {
            val instance = MediaPlayer()
            createdPlayer = instance
            instance.setAudioAttributes(audioAttrs)
            if (item.file != null) instance.setDataSource(item.file.absolutePath)
            else instance.setDataSource(appCtx, requireNotNull(item.contentUri))
            instance.setOnCompletionListener { stopPlayback() }
            instance.setOnErrorListener { _, _, _ ->
                stopPlayback()
                true
            }
            instance.prepare()
            applySpeed(instance, _playbackSpeed.value)
            instance.start()
            instance
        } catch (_: Throwable) {
            runCatching { createdPlayer?.release() }
            abandonPlaybackAudioFocus()
            return false
        }
        player = mp
        _playbackDurationMs.value = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(0)
        _isPaused.value = false
        _playingId.value = item.id
        return true
    }

    @Synchronized
    fun pauseOrResumePlayback(): Boolean {
        val p = player ?: return false
        return if (_isPaused.value) {
            val ok = runCatching {
                applySpeed(p, _playbackSpeed.value)
                p.start()
                true
            }.getOrDefault(false)
            if (ok) _isPaused.value = false
            ok
        } else {
            val ok = runCatching {
                p.pause()
                true
            }.getOrDefault(false)
            if (ok) _isPaused.value = true
            ok
        }
    }

    @Synchronized
    fun currentPlaybackPositionMs(): Int =
        runCatching { player?.currentPosition ?: 0 }.getOrDefault(0).coerceAtLeast(0)

    @Synchronized
    fun seekTo(positionMs: Int) {
        val p = player ?: return
        val max = runCatching { p.duration }.getOrDefault(0).coerceAtLeast(0)
        runCatching { p.seekTo(positionMs.coerceIn(0, max)) }
    }

    @Synchronized
    fun skipByMs(deltaMs: Int): Int {
        val p = player ?: return 0
        val max = runCatching { p.duration }.getOrDefault(0).coerceAtLeast(0)
        val current = runCatching { p.currentPosition }.getOrDefault(0).coerceAtLeast(0)
        val target = (current + deltaMs).coerceIn(0, max)
        runCatching { p.seekTo(target) }
        return target
    }

    @Synchronized
    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.0f)
        _playbackSpeed.value = safe
        val p = player ?: return
        if (!_isPaused.value) {
            applySpeed(p, safe)
        }
    }

    @Synchronized
    fun stopPlayback() {
        val p = player
        player = null
        _playingId.value = null
        _isPaused.value = false
        _playbackDurationMs.value = 0
        runCatching { p?.stop() }
        runCatching { p?.release() }
        abandonPlaybackAudioFocus()
    }

    private fun requestPlaybackAudioFocus(am: AudioManager?, attrs: AudioAttributes): Boolean {
        if (am == null) return true
        val listener = AudioManager.OnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_LOSS -> playbackHandler.post { stopPlayback() }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> playbackHandler.post {
                    if (!_isPaused.value) pauseOrResumePlayback()
                }
            }
        }
        val req = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(listener, playbackHandler)
                .build()
        } else null
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && req != null) {
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        if (granted) {
            playbackAudioManager = am
            playbackFocusRequest = req
            playbackFocusListener = listener
        }
        return granted
    }

    private fun abandonPlaybackAudioFocus() {
        val am = playbackAudioManager
        val req = playbackFocusRequest
        val lst = playbackFocusListener
        playbackAudioManager = null
        playbackFocusRequest = null
        playbackFocusListener = null
        if (am == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && req != null) {
            runCatching { am.abandonAudioFocusRequest(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(lst) }
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.0f)
        runCatching {
            val params = mp.playbackParams
            params.speed = safe
            mp.playbackParams = params
        }
    }
}
