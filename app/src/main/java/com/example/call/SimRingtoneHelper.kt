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
 * Plays per-SIM custom ringtones during incoming calls (temporarily muting the default system
 * ring stream only when replacing it so the user never hears overlapping ringtones) and provides
 * in-app ringtone previews.
 */
object SimRingtonePlayer {
    @Volatile private var mediaPlayer: MediaPlayer? = null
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
        val mutedOk = runCatching {
            am.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
            true
        }.getOrDefault(false)
        if (!mutedOk) return
        weMutedRingStream = true

        val started = runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(appCtx, uri)
                isLooping = true
                setVolume(volFraction, volFraction)
                prepare()
                start()
            }
            mediaPlayer = mp
            activePreviewKey = "incoming"
            true
        }.getOrDefault(false)

        if (!started) {
            restoreRingStream(appCtx)
        }
    }

    fun togglePreview(context: Context, key: String, uriStr: String) {
        val appCtx = context.applicationContext
        if (activePreviewKey == key && (mediaPlayer != null || fallbackRingtone != null)) {
            stop(appCtx)
            return
        }
        stop(appCtx)
        val uri = uriStr.takeIf { it.isNotBlank() }?.let { runCatching { it.toUri() }.getOrNull() }
            ?: runCatching { RingtoneManager.getActualDefaultRingtoneUri(appCtx, RingtoneManager.TYPE_RINGTONE) }.getOrNull()
            ?: return
        runCatching {
            val rt = RingtoneManager.getRingtone(appCtx, uri) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) rt.isLooping = false
            rt.play()
            fallbackRingtone = rt
            activePreviewKey = key
        }
    }

    fun stop(context: Context? = null) {
        activePreviewKey = ""
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        val rt = fallbackRingtone
        fallbackRingtone = null
        if (rt != null) {
            runCatching { rt.stop() }
        }
        if (context != null) {
            restoreRingStream(context.applicationContext)
        } else {
            weMutedRingStream = false
        }
    }

    private fun restoreRingStream(appCtx: Context) {
        if (!weMutedRingStream) return
        weMutedRingStream = false
        runCatching {
            appCtx.getSystemService(AudioManager::class.java)
                ?.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0)
        }
    }
}
