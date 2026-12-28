package com.example.system

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import com.example.MainActivity
import com.example.R

const val ACTION_RESTORE_PRAYER_MODE = "com.example.ACTION_RESTORE_PRAYER_MODE"

object PrayerModeHelper {
    private const val PREFS_NAME = "alhatef_prayer_mode"
    private const val KEY_PREV_RINGER = "prev_ringer"
    private const val KEY_END_MILLIS = "end_millis"
    private const val CHANNEL_ID = "alhatef_prayer_mode"
    private const val NOTIF_ID = 5509
    private const val REQ_RESTORE = 5510

    fun hasDndAccess(context: Context): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        return nm.isNotificationPolicyAccessGranted
    }

    fun openDndAccessSettings(context: Context) {
        runCatching {
            val i = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(i)
        }
    }

    fun isActive(context: Context): Boolean {
        val end = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong(KEY_END_MILLIS, 0L)
        return end > System.currentTimeMillis()
    }

    fun remainingMinutes(context: Context): Int {
        val end = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong(KEY_END_MILLIS, 0L)
        val diff = end - System.currentTimeMillis()
        return if (diff <= 0L) 0 else ((diff + 59_999L) / 60_000L).toInt()
    }

    fun activate(context: Context, durationMinutes: Int): Boolean {
        val am = context.getSystemService(AudioManager::class.java) ?: return false
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!nm.isNotificationPolicyAccessGranted) {
            openDndAccessSettings(context)
            return false
        }
        val clamped = durationMinutes.coerceIn(5, 240)
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevMode = if (isActive(context)) {
            sp.getInt(KEY_PREV_RINGER, AudioManager.RINGER_MODE_NORMAL)
        } else {
            am.ringerMode
        }
        val endMillis = System.currentTimeMillis() + clamped * 60_000L

        val silenced = runCatching {
            am.ringerMode = AudioManager.RINGER_MODE_SILENT
            true
        }.getOrDefault(false)
        if (!silenced) {
            if (!isActive(context)) sp.edit { remove(KEY_END_MILLIS) }
            return false
        }

        sp.edit {
            putInt(KEY_PREV_RINGER, prevMode)
            putLong(KEY_END_MILLIS, endMillis)
        }
        scheduleRestoreAlarm(context, endMillis)
        showOngoingNotification(context, clamped)
        return true
    }

    fun rescheduleIfActive(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val endMillis = sp.getLong(KEY_END_MILLIS, 0L)
        if (endMillis <= 0L) return
        val remaining = endMillis - System.currentTimeMillis()
        if (remaining <= 0L) {
            restoreNow(context)
        } else {
            scheduleRestoreAlarm(context, endMillis)
            showOngoingNotification(context, ((remaining + 59_999L) / 60_000L).toInt())
        }
    }

    fun restoreNow(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevMode = sp.getInt(KEY_PREV_RINGER, AudioManager.RINGER_MODE_NORMAL)
        sp.edit { remove(KEY_END_MILLIS) }

        val am = context.getSystemService(AudioManager::class.java)
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm?.isNotificationPolicyAccessGranted == true) {
            runCatching { am?.ringerMode = prevMode }
        }
        val alarm = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_RESTORE,
            Intent(context, PrayerModeRestoreReceiver::class.java).setAction(ACTION_RESTORE_PRAYER_MODE),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarm?.cancel(pi)
            pi.cancel()
        }
        nm?.cancel(NOTIF_ID)
    }

    @SuppressLint("MissingPermission")
    private fun scheduleRestoreAlarm(context: Context, triggerAtMillis: Long) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_RESTORE,
            Intent(context, PrayerModeRestoreReceiver::class.java).setAction(ACTION_RESTORE_PRAYER_MODE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()
        runCatching {
            if (canExact) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }.onFailure {
            runCatching { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi) }
                .onFailure { runCatching { alarm.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi) } }
        }
    }

    private fun showOngoingNotification(context: Context, durationMinutes: Int) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "وضع الصلاة (صامت مؤقت)", NotificationManager.IMPORTANCE_LOW).apply {
                description = "إشعار استعادة الصوت بعد انتهاء مدة الصامت المؤقت"
            }
            nm.createNotificationChannel(ch)
        }
        val restoreIntent = PendingIntent.getBroadcast(
            context,
            REQ_RESTORE + 1,
            Intent(context, PrayerModeRestoreReceiver::class.java).setAction(ACTION_RESTORE_PRAYER_MODE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val openIntent = PendingIntent.getActivity(
            context,
            REQ_RESTORE + 2,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phone)
            .setContentTitle("وضع الصلاة مفعّل (صامت مؤقت)")
            .setContentText("سيعود الصوت تلقائياً بعد $durationMinutes دقيقة")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .addAction(0, "إلغاء وإعادة الصوت الآن", restoreIntent)
            .build()
        runCatching { nm.notify(NOTIF_ID, notif) }
    }
}

class PrayerModeRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_RESTORE_PRAYER_MODE) {
            PrayerModeHelper.restoreNow(context)
        }
    }
}
