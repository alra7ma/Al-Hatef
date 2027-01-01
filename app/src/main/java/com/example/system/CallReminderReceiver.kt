package com.example.system

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.MainActivity
import com.example.R
import com.example.data.local.AlHatefDatabase
import com.example.util.ArabicPhoneUtils
import com.example.util.goAsyncBounded
import com.example.util.suspendRunCatching

class CallReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_FIRE_REMINDER -> {
                showNotification(context, intent)
                rescheduleIfRepeating(context, intent)
            }
            ACTION_SNOOZE_REMINDER -> handleSnooze(context, intent)
            Intent.ACTION_BOOT_COMPLETED -> {
                PrayerModeHelper.rescheduleIfActive(context)
                reschedulePending(context)
            }
        }
    }

    private fun showNotification(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val reminderId = intent.getLongExtra(CallReminderScheduler.EXTRA_REMINDER_ID, 1L)
        val contactName = intent.getStringExtra(CallReminderScheduler.EXTRA_CONTACT_NAME).orEmpty()
        val phoneNumber = intent.getStringExtra(CallReminderScheduler.EXTRA_PHONE_NUMBER).orEmpty()
        val title = intent.getStringExtra(CallReminderScheduler.EXTRA_TITLE).orEmpty()
        val priority = intent.getStringExtra(CallReminderScheduler.EXTRA_PRIORITY).orEmpty().ifBlank { "عادي" }
        val repeatRule = intent.getStringExtra(CallReminderScheduler.EXTRA_REPEAT_RULE).orEmpty().ifBlank { "NONE" }
        val preferredSim = intent.getIntExtra(CallReminderScheduler.EXTRA_PREFERRED_SIM, 0)

        CallReminderScheduler.ensureChannel(context)

        val hasPhone = phoneNumber.isNotBlank()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (hasPhone) {
                action = Intent.ACTION_DIAL
                data = "tel:${Uri.encode(phoneNumber)}".toUri()
                putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, "KEYPAD")
            } else {
                putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, "TOOLS")
            }
        }
        val openPending = PendingIntent.getActivity(
            context,
            CallReminderScheduler.reminderReqCode(reminderId, 0x20000000),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val formattedPhone = if (hasPhone) ArabicPhoneUtils.formatLtr(phoneNumber) else ""
        val label = contactName.ifBlank { formattedPhone }.ifBlank { title }
        val priorityPrefix = when (priority) {
            "عاجل" -> "عاجل • "
            "مهم" -> "مهم • "
            else -> ""
        }
        val repeatBadge = if (repeatRule != "NONE") "تكرار: ${CallReminderScheduler.repeatLabelAr(repeatRule)}" else ""
        val simBadge = if (preferredSim in 1..2) "شريحة $preferredSim" else ""
        val bodyText = listOf(title, formattedPhone, repeatBadge, simBadge)
            .filter { it.isNotBlank() }
            .joinToString(" • ")

        val builder = NotificationCompat.Builder(context, CallReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phone)
            .setContentTitle("${priorityPrefix}تذكير بالاتصال: $label")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(if (priority == "عاجل") NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)

        if (hasPhone) {
            val callIntent = Intent(Intent.ACTION_DIAL, "tel:${Uri.encode(phoneNumber)}".toUri()).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val callPending = PendingIntent.getActivity(
                context,
                CallReminderScheduler.reminderReqCode(reminderId, 0x40000000),
                callIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(android.R.drawable.ic_menu_call, "اتصال الآن", callPending)
        }

        val snoozeIntent = Intent(context, CallReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE_REMINDER
            putExtra(CallReminderScheduler.EXTRA_REMINDER_ID, reminderId)
            putExtra(CallReminderScheduler.EXTRA_CONTACT_NAME, contactName)
            putExtra(CallReminderScheduler.EXTRA_PHONE_NUMBER, phoneNumber)
            putExtra(CallReminderScheduler.EXTRA_TITLE, title)
            putExtra(CallReminderScheduler.EXTRA_PRIORITY, priority)
            putExtra(CallReminderScheduler.EXTRA_REPEAT_RULE, repeatRule)
            putExtra(CallReminderScheduler.EXTRA_PREFERRED_SIM, preferredSim)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            CallReminderScheduler.reminderReqCode(reminderId, 0x60000000),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        builder.addAction(android.R.drawable.ic_lock_idle_alarm, "تأجيل ١٥ د", snoozePending)

        runCatching {
            context.getSystemService(NotificationManager::class.java)?.notify(CallReminderScheduler.reminderReqCode(reminderId), builder.build())
        }
    }

    private fun handleSnooze(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(CallReminderScheduler.EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return
        context.getSystemService(NotificationManager::class.java)?.cancel(CallReminderScheduler.reminderReqCode(reminderId))
        val nextDue = System.currentTimeMillis() + 15 * 60_000L
        goAsyncBounded {
            suspendRunCatching {
                val dao = AlHatefDatabase.getInstance(context).dao()
                val existing = dao.getReminderById(reminderId)
                if (existing != null) {
                    dao.rescheduleReminderDueAt(reminderId, nextDue)
                    CallReminderScheduler.schedule(context, existing.copy(dueAt = nextDue, isDone = false))
                }
            }
        }
    }

    private fun rescheduleIfRepeating(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(CallReminderScheduler.EXTRA_REMINDER_ID, -1L)
        val repeatRule = intent.getStringExtra(CallReminderScheduler.EXTRA_REPEAT_RULE).orEmpty()
        if (reminderId <= 0L || repeatRule.isBlank() || repeatRule == "NONE") return
        goAsyncBounded {
            suspendRunCatching {
                val dao = AlHatefDatabase.getInstance(context).dao()
                val existing = dao.getReminderById(reminderId) ?: return@suspendRunCatching
                if (existing.isDone) return@suspendRunCatching
                val nextDue = CallReminderScheduler.nextOccurrenceMillis(existing.dueAt, existing.repeatRule) ?: return@suspendRunCatching
                dao.rescheduleReminderDueAt(reminderId, nextDue)
                CallReminderScheduler.schedule(context, existing.copy(dueAt = nextDue, isDone = false))
            }
        }
    }

    private fun reschedulePending(context: Context) {
        goAsyncBounded {
            suspendRunCatching {
                val dao = AlHatefDatabase.getInstance(context).dao()
                val now = System.currentTimeMillis()
                dao.getPendingReminders(now).forEach {
                    CallReminderScheduler.schedule(context, it)
                }
            }
        }
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.example.ACTION_FIRE_CALL_REMINDER"
        const val ACTION_SNOOZE_REMINDER = "com.example.ACTION_SNOOZE_CALL_REMINDER"
    }
}
