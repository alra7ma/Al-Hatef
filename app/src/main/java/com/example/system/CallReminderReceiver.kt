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
import com.example.MainActivity
import com.example.R
import com.example.data.local.AlHatefDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CallReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_FIRE_REMINDER -> showNotification(context, intent)
            Intent.ACTION_BOOT_COMPLETED -> reschedulePending(context)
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

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            action = Intent.ACTION_DIAL
            data = Uri.parse("tel:${Uri.encode(phoneNumber)}")
            putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, "KEYPAD")
        }
        val openPending = PendingIntent.getActivity(
            context,
            reminderId.toInt() + 10000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val callIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val callPending = PendingIntent.getActivity(
            context,
            reminderId.toInt() + 20000,
            callIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val label = contactName.ifBlank { phoneNumber }
        val bodyText = listOf(title, phoneNumber).filter { it.isNotBlank() }.joinToString(" • ")

        val notification = NotificationCompat.Builder(context, CallReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("تذكير بالاتصال: $label")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_call, "اتصال الآن", callPending)
            .build()

        context.getSystemService(NotificationManager::class.java)?.notify(reminderId.toInt(), notification)
    }

    private fun reschedulePending(context: Context) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = AlHatefDatabase.getInstance(context).dao()
                val now = System.currentTimeMillis()
                dao.dumpReminders().filter { !it.isDone && it.dueAt > now }.forEach {
                    CallReminderScheduler.schedule(context, it)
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
