package com.example.system

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.call.InCallActivity
import com.example.util.ArabicPhoneUtils

class FakeCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE_FAKE_CALL) return
        val name = intent.getStringExtra(EXTRA_FAKE_NAME).orEmpty().ifBlank { "مكالمة واردة" }
        val phone = intent.getStringExtra(EXTRA_FAKE_PHONE).orEmpty()

        val callIntent = Intent(context, InCallActivity::class.java).apply {
            putExtra(EXTRA_FAKE_CALL, true)
            putExtra(EXTRA_FAKE_NAME, name)
            putExtra(EXTRA_FAKE_PHONE, phone)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
        }

        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(CHANNEL_ID, "مكالمة وهمية مجدولة", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيه المكالمة الوهمية المجدولة"
                    enableVibration(true)
                }
                nm.createNotificationChannel(ch)
            }
            val pi = PendingIntent.getActivity(
                context,
                FAKE_NOTIF_ID,
                callIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_phone)
                .setContentTitle(name)
                .setContentText(if (phone.isNotBlank()) "مكالمة واردة • ${ArabicPhoneUtils.formatLtr(phone)}" else "مكالمة واردة")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setFullScreenIntent(pi, true)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            runCatching { nm.notify(FAKE_NOTIF_ID, notif) }
        }
        runCatching { context.startActivity(callIntent) }
    }

    companion object {
        const val ACTION_FIRE_FAKE_CALL = "com.example.ACTION_FIRE_FAKE_CALL"
        const val EXTRA_FAKE_CALL = "com.example.EXTRA_FAKE_CALL"
        const val EXTRA_FAKE_NAME = "com.example.EXTRA_FAKE_NAME"
        const val EXTRA_FAKE_PHONE = "com.example.EXTRA_FAKE_PHONE"
        const val CHANNEL_ID = "alhatef_fake_call_channel"
        const val FAKE_NOTIF_ID = 6610

        fun schedule(context: Context, name: String, phone: String, delaySeconds: Int) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val safeDelayMs = delaySeconds.coerceIn(5, 600) * 1000L
            val intent = Intent(context, FakeCallReceiver::class.java).apply {
                action = ACTION_FIRE_FAKE_CALL
                putExtra(EXTRA_FAKE_NAME, name.trim())
                putExtra(EXTRA_FAKE_PHONE, phone.trim())
            }
            val pi = PendingIntent.getBroadcast(
                context,
                FAKE_NOTIF_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val triggerAt = SystemClock.elapsedRealtime() + safeDelayMs
            runCatching {
                val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
                if (canExact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                }
            }.onFailure {
                runCatching { am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi) }
            }
        }

        fun cancel(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, FakeCallReceiver::class.java).apply { action = ACTION_FIRE_FAKE_CALL }
            val pi = PendingIntent.getBroadcast(
                context,
                FAKE_NOTIF_ID,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            ) ?: return
            am.cancel(pi)
            context.getSystemService(NotificationManager::class.java)?.cancel(FAKE_NOTIF_ID)
        }
    }
}
