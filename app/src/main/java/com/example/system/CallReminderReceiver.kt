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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class CallReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_FIRE_REMINDER -> showNotification(context, intent)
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

        val label = contactName.ifBlank { phoneNumber }.ifBlank { title }
        val bodyText = listOf(title, phoneNumber).filter { it.isNotBlank() }.joinToString(" • ")

        val builder = NotificationCompat.Builder(context, CallReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phone)
            .setContentTitle("تذكير بالاتصال: $label")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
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

        context.getSystemService(NotificationManager::class.java)?.notify(CallReminderScheduler.reminderReqCode(reminderId), builder.build())
    }

    private fun reschedulePending(context: Context) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_500L) {
                    val dao = AlHatefDatabase.getInstance(context).dao()
                    val now = System.currentTimeMillis()
                    dao.dumpReminders().filter { !it.isDone && it.dueAt > now }.forEach {
                        CallReminderScheduler.schedule(context, it)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.example.ACTION_FIRE_CALL_REMINDER"
    }
}
