package com.example.system

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.ReminderEntity

object CallReminderScheduler {
    const val CHANNEL_ID = "alhatef_call_reminders"
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_CONTACT_NAME = "reminder_contact_name"
    const val EXTRA_PHONE_NUMBER = "reminder_phone_number"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_PRIORITY = "reminder_priority"
    const val EXTRA_REPEAT_RULE = "reminder_repeat_rule"
    const val EXTRA_PREFERRED_SIM = "reminder_preferred_sim"

    fun nextOccurrenceMillis(dueAt: Long, repeatRule: String, now: Long = System.currentTimeMillis()): Long? {
        val field = when (repeatRule.uppercase()) {
            "DAILY" -> java.util.Calendar.DAY_OF_YEAR
            "WEEKLY" -> java.util.Calendar.WEEK_OF_YEAR
            "MONTHLY" -> java.util.Calendar.MONTH
            else -> return null
        }
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = dueAt }
        var guard = 0
        while (cal.timeInMillis <= now + 5_000L && guard < 366) {
            cal.add(field, 1)
            guard++
        }
        return cal.timeInMillis
    }

    fun repeatLabelAr(repeatRule: String): String = when (repeatRule.uppercase()) {
        "DAILY" -> "يومياً"
        "WEEKLY" -> "أسبوعياً"
        "MONTHLY" -> "شهرياً"
        else -> "مرة واحدة"
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تذكيرات الاتصال",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "إشعارات تنبهك لمواعيد معاودة الاتصال بأرقام محددة"
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun schedule(context: Context, reminder: ReminderEntity) {
        if (reminder.isDone || reminder.id <= 0L) return
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = reminder.dueAt.coerceAtLeast(System.currentTimeMillis() + 3_000L)
        val pendingIntent = buildPendingIntent(context, reminder)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true
        runCatching {
            if (canExact) {
                // Guarded above by AlarmManager.canScheduleExactAlarms() on API 31+.
                @SuppressLint("MissingPermission")
                fun scheduleExact() = alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                scheduleExact()
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }.onFailure {
            runCatching { alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent) }
        }
    }

    fun reminderReqCode(reminderId: Long, mask: Int = 0): Int =
        ((reminderId xor (reminderId ushr 32)).toInt() and 0x1FFFFFFF) or mask

    fun cancel(context: Context, reminderId: Long) {
        if (reminderId <= 0L) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, CallReminderReceiver::class.java).apply {
            action = CallReminderReceiver.ACTION_FIRE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminderReqCode(reminderId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildPendingIntent(context: Context, reminder: ReminderEntity): PendingIntent {
        val intent = Intent(context, CallReminderReceiver::class.java).apply {
            action = CallReminderReceiver.ACTION_FIRE_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_CONTACT_NAME, reminder.contactName)
            putExtra(EXTRA_PHONE_NUMBER, reminder.phoneNumber)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_PRIORITY, reminder.priority)
            putExtra(EXTRA_REPEAT_RULE, reminder.repeatRule)
            putExtra(EXTRA_PREFERRED_SIM, reminder.preferredSim)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderReqCode(reminder.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
