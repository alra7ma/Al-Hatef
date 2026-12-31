package com.example.call

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import com.example.data.model.AppSettings

data class AnnouncePrefixOption(val labelAr: String, val value: String)

object CallerAnnouncementHelper {
    val prefixOptions: List<AnnouncePrefixOption> = listOf(
        AnnouncePrefixOption("مكالمة واردة من", "مكالمة واردة من"),
        AnnouncePrefixOption("اتصال من", "اتصال من"),
        AnnouncePrefixOption("المتصل هو", "المتصل هو"),
        AnnouncePrefixOption("الاسم فقط", ""),
    )

    val delayOptionsSec: List<Int> = listOf(0, 1, 2, 3, 5)
    val repeatIntervalOptionsSec: List<Int> = listOf(2, 3, 4, 5)

    fun isHeadsetConnected(context: Context): Boolean = runCatching {
        val am = context.getSystemService(AudioManager::class.java) ?: return false
        am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { d ->
            when (d.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                -> true
                else -> false
            }
        }
    }.getOrDefault(false)

    fun shouldAnnounceNow(context: Context, settings: AppSettings): Boolean {
        if (!settings.announceCallerEnabled) return false
        if (settings.announceRespectSilent) {
            val ringer = runCatching {
                context.getSystemService(AudioManager::class.java)?.ringerMode
            }.getOrNull()
            if (ringer != null && ringer != AudioManager.RINGER_MODE_NORMAL) return false
        }
        if (settings.announceHeadsetOnly && !isHeadsetConnected(context)) {
            return false
        }
        return true
    }

    fun buildAnnouncementPhrase(
        settings: AppSettings,
        callerName: String,
        simSlot: Int,
        isSavedContact: Boolean,
    ): String? {
        if (!settings.announceUnknownCallers && !isSavedContact) return null
        val simSuffix = if (settings.announceSpeakSimName && simSlot in 1..2) {
            val label = if (simSlot == 1) {
                settings.sim1Label.ifBlank { "الشريحة 1" }
            } else {
                settings.sim2Label.ifBlank { "الشريحة 2" }
            }
            " على $label"
        } else {
            ""
        }
        if (settings.hideCallerOnLockscreen) {
            return "مكالمة واردة$simSuffix"
        }
        val cleanName = callerName.trim()
        if (cleanName.isBlank()) return "مكالمة واردة$simSuffix"
        val prefix = settings.announcePrefix.trim()
        return if (prefix.isEmpty()) {
            "$cleanName$simSuffix"
        } else {
            "$prefix $cleanName$simSuffix"
        }
    }

    fun formatPreviewPhrase(settings: AppSettings): String {
        val sampleName = "أحمد محمد"
        return buildAnnouncementPhrase(
            settings = settings,
            callerName = sampleName,
            simSlot = 1,
            isSavedContact = true,
        ) ?: "مكالمة واردة من $sampleName"
    }

    fun speechRateLabel(rate: Float): String = when {
        rate < 0.85f -> "بطيء"
        rate < 1.08f -> "عادي"
        rate < 1.25f -> "سريع"
        else -> "سريع جداً"
    }

    fun pitchLabel(pitch: Float): String = when {
        pitch < 0.92f -> "عميق"
        pitch < 1.12f -> "طبيعي"
        else -> "حاد"
    }
}
