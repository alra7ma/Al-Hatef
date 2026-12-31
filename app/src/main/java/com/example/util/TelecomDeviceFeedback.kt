package com.example.util

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.delay
import java.util.Locale

internal class TelecomDeviceFeedback(private val context: Context) {

    private var toneGenerator: ToneGenerator? = null
    private val ttsLock = Any()
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingTtsText: String? = null
    private var pendingTtsRate = 1.0f
    private var pendingTtsPitch = 1.0f
    private var cachedTorchCameraId: String? = null
    private var torchLookedUp = false
    private var cachedVibrator: Vibrator? = null
    private var vibratorLookedUp = false

    fun playDtmfTone(symbol: Char, enabled: Boolean) {
        if (!enabled) return
        val tone = when (symbol) {
            '0' -> ToneGenerator.TONE_DTMF_0
            '1' -> ToneGenerator.TONE_DTMF_1
            '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3
            '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5
            '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7
            '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        runCatching {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, 55)
            }
            toneGenerator?.startTone(tone, 80)
        }
    }

    fun vibrateTap(enabled: Boolean, strong: Boolean = false) {
        if (!enabled) return
        runCatching {
            if (!vibratorLookedUp) {
                vibratorLookedUp = true
                cachedVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
            }
            val vib = cachedVibrator ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ms = if (strong) 45L else 18L
                vib.vibrate(VibrationEffect.createOneShot(ms, if (strong) VibrationEffect.DEFAULT_AMPLITUDE else 95))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(if (strong) 45L else 18L)
            }
        }
    }

    private fun resolveTorchCameraId(cm: CameraManager): String? {
        if (!torchLookedUp) {
            val found = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            cachedTorchCameraId = found
            torchLookedUp = true
        }
        return cachedTorchCameraId
    }

    suspend fun blinkFlash(times: Int = 3) {
        val cm = context.getSystemService(CameraManager::class.java) ?: return
        val camId = runCatching { resolveTorchCameraId(cm) }.getOrNull() ?: return
        try {
            repeat(times) {
                runCatching { cm.setTorchMode(camId, true) }
                delay(180)
                runCatching { cm.setTorchMode(camId, false) }
                delay(180)
            }
        } finally {
            runCatching { cm.setTorchMode(camId, false) }
        }
    }

    fun setTorch(on: Boolean): Boolean = runCatching {
        val cm = context.getSystemService(CameraManager::class.java) ?: return false
        val camId = resolveTorchCameraId(cm) ?: return false
        cm.setTorchMode(camId, on)
        true
    }.getOrDefault(false)

    fun speakArabic(
        text: String,
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
    ) = synchronized(ttsLock) {
        val safeRate = speechRate.coerceIn(0.5f, 2.0f)
        val safePitch = pitch.coerceIn(0.5f, 2.0f)
        if (tts == null) {
            pendingTtsText = text
            pendingTtsRate = safeRate
            pendingTtsPitch = safePitch
            tts = TextToSpeech(context.applicationContext) { status ->
                synchronized(ttsLock) {
                    ttsReady = status == TextToSpeech.SUCCESS
                    if (ttsReady) {
                        runCatching { tts?.language = Locale.forLanguageTag("ar") }
                        val queued = pendingTtsText
                        pendingTtsText = null
                        val r = pendingTtsRate
                        val p = pendingTtsPitch
                        if (!queued.isNullOrBlank()) {
                            runCatching {
                                tts?.setSpeechRate(r)
                                tts?.setPitch(p)
                            }
                            tts?.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "alhatef_announce")
                        }
                    } else {
                        pendingTtsText = null
                        runCatching { tts?.shutdown() }
                        tts = null
                    }
                }
            }
        } else if (ttsReady) {
            runCatching {
                tts?.setSpeechRate(safeRate)
                tts?.setPitch(safePitch)
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "alhatef_announce")
        } else {
            pendingTtsText = text
            pendingTtsRate = safeRate
            pendingTtsPitch = safePitch
        }
    }

    fun stopSpeaking() = synchronized(ttsLock) {
        pendingTtsText = null
        runCatching { tts?.stop() }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        synchronized(ttsLock) {
            pendingTtsText = null
            ttsReady = false
            runCatching { tts?.shutdown() }
            tts = null
        }
    }
}
