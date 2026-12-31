package com.example.util

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.widget.Toast
import androidx.core.net.toUri

object SystemSettingsHelper {
    fun getRingtoneTitle(context: Context, uriStr: String): String {
        val uri = uriStr.takeIf { it.isNotBlank() }?.let { runCatching { it.toUri() }.getOrNull() }
            ?: runCatching { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE) }.getOrNull()
        if (uri == null) return "نغمة النظام الافتراضية"
        return runCatching {
            RingtoneManager.getRingtone(context, uri)?.getTitle(context)?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: "نغمة مخصصة"
    }

    fun canWriteSystemSettings(context: Context): Boolean =
        runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

    fun openWriteSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${context.packageName}".toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "تعذر فتح إعدادات تعديل النظام", Toast.LENGTH_SHORT).show() }
    }

    fun setSystemRingtone(context: Context, uri: Uri): Boolean {
        if (!canWriteSystemSettings(context)) return false
        return runCatching {
            RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, uri)
            true
        }.getOrDefault(false)
    }

    fun setSimSystemRingtone(context: Context, simSlot: Int, uri: Uri): Boolean {
        if (!canWriteSystemSettings(context)) return false
        return when (simSlot) {
            1 -> setSystemRingtone(context, uri)
            2 -> runCatching {
                Settings.System.putString(context.contentResolver, "ringtone_2", uri.toString())
            }.getOrDefault(false)
            else -> setSystemRingtone(context, uri)
        }
    }

    fun openNotificationChannelSettings(context: Context, channelId: String) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra("app_package", context.packageName)
                putExtra("app_uid", context.applicationInfo.uid)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    fun isPackageInstalled(context: Context, pkg: String): Boolean =
        runCatching {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)

    fun vibrateWithStrength(context: Context, strength: Int, forceOverride: Boolean = false) {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vib.hasVibrator()) return
            val ms = when (strength.coerceIn(0, 2)) {
                0 -> if (forceOverride) 16L else 12L
                2 -> if (forceOverride) 48L else 40L
                else -> if (forceOverride) 28L else 22L
            }
            val amp = when (strength.coerceIn(0, 2)) {
                0 -> 70
                2 -> 255
                else -> 150
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(ms)
            }
        }
    }

    fun vibrateStrongRingPulse(context: Context) {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vib.hasVibrator()) return
            val pattern = longArrayOf(0L, 450L, 250L, 450L, 250L, 450L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amps = intArrayOf(0, 255, 0, 255, 0, 255)
                vib.vibrate(VibrationEffect.createWaveform(pattern, amps, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, -1)
            }
        }
    }
}
