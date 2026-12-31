package com.example.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.telecom.Call
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.data.model.AppSettings
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Resolves the SIM slot (1 or 2, or 0 if unknown) associated with a Telecom [Call].
 */
fun resolveSimSlotFromCall(context: Context, call: Call): Int {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
        return 0
    }
    return runCatching {
        val handle = call.details?.accountHandle ?: return 0
        val handleId = handle.id.orEmpty()
        val subMgr = context.getSystemService(SubscriptionManager::class.java)
        val subs = subMgr?.activeSubscriptionInfoList.orEmpty()
        val matched = subs.firstOrNull { info ->
            val subIdStr = info.subscriptionId.takeIf { it >= 0 }?.toString()
            val iccId = info.iccId.orEmpty()
            (subIdStr != null && handleId == subIdStr) ||
                (iccId.isNotBlank() && handleId.contains(iccId))
        }
        if (matched != null) {
            return (matched.simSlotIndex + 1).coerceIn(1, 2)
        }
        val tm = context.getSystemService(TelecomManager::class.java)
        val idx = tm?.callCapablePhoneAccounts?.indexOfFirst { it == handle } ?: -1
        if (idx in 0..1) idx + 1 else 0
    }.getOrDefault(0)
}

/**
 * Selects the ringtone URI for an incoming call in priority order:
 * contact-specific -> SIM-specific -> general app custom ringtone.
 */
fun resolveIncomingRingtoneUri(
    perContactUri: String,
    simSlot: Int,
    settings: AppSettings,
): String = when {
    perContactUri.isNotBlank() -> perContactUri
    simSlot == 1 && settings.sim1RingtoneUri.isNotBlank() -> settings.sim1RingtoneUri
    simSlot == 2 && settings.sim2RingtoneUri.isNotBlank() -> settings.sim2RingtoneUri
    else -> settings.customRingtoneUri
}

/**
 * Plays per-SIM/per-contact custom ringtones during incoming calls (temporarily muting the default
 * system ring stream only when replacing it so the user never hears overlapping ringtones) and
 * provides in-app ringtone previews.
 */
object SimRingtonePlayer {
    private val lock = Any()
    private val playGeneration = AtomicInteger(0)
    @Volatile private var mediaPlayer: MediaPlayer? = null
    @Volatile private var mediaPlayerReleased: AtomicBoolean? = null
    @Volatile private var fallbackRingtone: Ringtone? = null
    @Volatile private var weMutedRingStream: Boolean = false
    @Volatile private var activePreviewKey: String = ""

    fun isPreviewing(key: String): Boolean = activePreviewKey == key && (mediaPlayer != null || fallbackRingtone != null)

    fun startIncoming(context: Context, uriStr: String) {
        val appCtx = context.applicationContext
        stop(appCtx)
        if (uriStr.isBlank()) return
        val am = appCtx.getSystemService(AudioManager::class.java) ?: return
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val ringVol = am.getStreamVolume(AudioManager.STREAM_RING)
        if (ringVol <= 0) return
        val maxRingVol = am.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
        val volFraction = (ringVol.toFloat() / maxRingVol.toFloat()).coerceIn(0.1f, 1f)

        val uri = runCatching { uriStr.toUri() }.getOrNull() ?: return
        val gen = playGeneration.incrementAndGet()
        val mutedOk = runCatching {
            am.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
            true
        }.getOrDefault(false)
        if (!mutedOk) return
        synchronized(lock) {
            if (playGeneration.get() != gen) {
                runCatching { am.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0) }
                return
            }
            weMutedRingStream = true
        }

        val mp = MediaPlayer()
        val releasedFlag = AtomicBoolean(false)
        val failAndCleanup = {
            detachIfCurrent(gen, mp)
            releaseOnce(mp, releasedFlag)
            restoreRingStreamIfGeneration(appCtx, gen)
        }

        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setDataSource(appCtx, uri)
            mp.isLooping = true
            mp.setVolume(volFraction, volFraction)
            mp.setOnPreparedListener { preparedMp ->
                val started = synchronized(lock) {
                    if (playGeneration.get() != gen || mediaPlayer !== preparedMp || releasedFlag.get()) {
                        false
                    } else {
                        runCatching {
                            preparedMp.start()
                            true
                        }.getOrDefault(false)
                    }
                }
                if (!started) {
                    detachIfCurrent(gen, preparedMp)
                    releaseOnce(preparedMp, releasedFlag)
                    restoreRingStreamIfGeneration(appCtx, gen)
                }
            }
            mp.setOnErrorListener { errorMp, _, _ ->
                detachIfCurrent(gen, errorMp)
                releaseOnce(errorMp, releasedFlag)
                restoreRingStreamIfGeneration(appCtx, gen)
                true
            }
            val registered = synchronized(lock) {
                if (playGeneration.get() != gen) {
                    false
                } else {
                    mediaPlayer = mp
                    mediaPlayerReleased = releasedFlag
                    activePreviewKey = "incoming"
                    true
                }
            }
            if (!registered) {
                releaseOnce(mp, releasedFlag)
                restoreRingStreamIfGeneration(appCtx, gen)
                return
            }
            mp.prepareAsync()
        } catch (_: Throwable) {
            failAndCleanup()
        }
    }

    fun togglePreview(context: Context, key: String, uriStr: String) {
        val appCtx = context.applicationContext
        if (activePreviewKey == key && (mediaPlayer != null || fallbackRingtone != null)) {
            stop(appCtx)
            return
        }
        stop(appCtx)
        val gen = playGeneration.incrementAndGet()
        val uri = uriStr.takeIf { it.isNotBlank() }?.let { runCatching { it.toUri() }.getOrNull() }
            ?: runCatching { RingtoneManager.getActualDefaultRingtoneUri(appCtx, RingtoneManager.TYPE_RINGTONE) }.getOrNull()
            ?: return
        runCatching {
            val rt = RingtoneManager.getRingtone(appCtx, uri) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) rt.isLooping = false
            synchronized(lock) {
                if (playGeneration.get() != gen) return
                rt.play()
                fallbackRingtone = rt
                activePreviewKey = key
            }
        }
    }

    fun stop(context: Context? = null) {
        val mp: MediaPlayer?
        val mpReleased: AtomicBoolean?
        val rt: Ringtone?
        synchronized(lock) {
            playGeneration.incrementAndGet()
            activePreviewKey = ""
            mp = mediaPlayer
            mpReleased = mediaPlayerReleased
            mediaPlayer = null
            mediaPlayerReleased = null
            rt = fallbackRingtone
            fallbackRingtone = null
        }
        if (mp != null) {
            if (mpReleased == null || mpReleased.compareAndSet(false, true)) {
                runCatching { if (mp.isPlaying) mp.stop() }
                runCatching { mp.release() }
            }
        }
        if (rt != null) {
            runCatching { rt.stop() }
        }
        if (context != null) {
            restoreRingStream(context.applicationContext)
        } else {
            synchronized(lock) { weMutedRingStream = false }
        }
    }

    private fun detachIfCurrent(gen: Int, target: MediaPlayer) {
        synchronized(lock) {
            if (playGeneration.get() == gen && mediaPlayer === target) {
                mediaPlayer = null
                mediaPlayerReleased = null
                activePreviewKey = ""
            }
        }
    }

    private fun releaseOnce(mp: MediaPlayer, releasedFlag: AtomicBoolean) {
        if (releasedFlag.compareAndSet(false, true)) {
            runCatching { mp.release() }
        }
    }

    private fun restoreRingStreamIfGeneration(appCtx: Context, gen: Int) {
        val shouldUnmute = synchronized(lock) {
            if (playGeneration.get() != gen) {
                false
            } else {
                val cur = weMutedRingStream
                weMutedRingStream = false
                cur
            }
        }
        if (!shouldUnmute) return
        runCatching {
            appCtx.getSystemService(AudioManager::class.java)
                ?.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0)
        }
    }

    private fun restoreRingStream(appCtx: Context) {
        val shouldUnmute = synchronized(lock) {
            val cur = weMutedRingStream
            weMutedRingStream = false
            cur
        }
        if (!shouldUnmute) return
        runCatching {
            appCtx.getSystemService(AudioManager::class.java)
                ?.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0)
        }
    }
}
