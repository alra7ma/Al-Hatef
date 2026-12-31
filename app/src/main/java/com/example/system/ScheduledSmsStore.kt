package com.example.system

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

data class ScheduledSmsItem(
    val id: Long,
    val address: String,
    val body: String,
    val scheduledAtMs: Long,
    val simSlot: Int = 0,
)

internal fun encodeScheduledSmsJson(items: List<ScheduledSmsItem>): String {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("id", item.id)
                put("address", item.address)
                put("body", item.body)
                put("scheduledAtMs", item.scheduledAtMs)
                put("simSlot", item.simSlot)
            },
        )
    }
    return arr.toString()
}

internal fun decodeScheduledSmsJson(raw: String?): List<ScheduledSmsItem> {
    if (raw.isNullOrBlank()) return emptyList()
    val out = ArrayList<ScheduledSmsItem>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val address = o.optString("address", "").trim()
            val body = o.optString("body", "")
            val atMs = o.optLong("scheduledAtMs", 0L)
            if (address.isBlank() || body.isBlank() || atMs <= 0L) continue
            out.add(
                ScheduledSmsItem(
                    id = o.optLong("id", System.currentTimeMillis() + i),
                    address = address,
                    body = body,
                    scheduledAtMs = atMs,
                    simSlot = o.optInt("simSlot", 0).coerceIn(0, 2),
                ),
            )
        }
    }
    return out.sortedBy { it.scheduledAtMs }
}

class ScheduledSmsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAll(): List<ScheduledSmsItem> =
        decodeScheduledSmsJson(prefs.getString(KEY_ITEMS, null))

    fun saveAll(items: List<ScheduledSmsItem>, sync: Boolean = false) {
        val editor = prefs.edit().putString(KEY_ITEMS, encodeScheduledSmsJson(items.sortedBy { it.scheduledAtMs }))
        if (sync) editor.commit() else editor.apply()
    }

    fun add(address: String, body: String, scheduledAtMs: Long, simSlot: Int): ScheduledSmsItem {
        val current = loadAll()
        val maxExistingId = current.maxOfOrNull { it.id } ?: 0L
        val nextId = maxOf(System.currentTimeMillis(), maxExistingId + 1L)
        val item = ScheduledSmsItem(
            id = nextId,
            address = address.trim(),
            body = body.trim(),
            scheduledAtMs = scheduledAtMs,
            simSlot = simSlot.coerceIn(0, 2),
        )
        saveAll(current + item)
        return item
    }

    fun findById(id: Long): ScheduledSmsItem? = loadAll().firstOrNull { it.id == id }

    fun remove(id: Long, sync: Boolean = false): ScheduledSmsItem? {
        val all = loadAll()
        val found = all.firstOrNull { it.id == id } ?: return null
        saveAll(all.filterNot { it.id == id }, sync = sync)
        return found
    }

    companion object {
        private const val PREFS_NAME = "alhatef_scheduled_sms"
        private const val KEY_ITEMS = "items_json"
    }
}

object ScheduledSmsScheduler {
    const val ACTION_SEND_SCHEDULED_SMS = "com.example.ACTION_SEND_SCHEDULED_SMS"
    const val EXTRA_ID = "extra_scheduled_sms_id"

    fun schedule(context: Context, item: ScheduledSmsItem): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        val pi = pendingIntentFor(context, item.id)
        val triggerAt = item.scheduledAtMs.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
            true
        }.getOrDefault(false)
    }

    fun cancel(context: Context, id: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching { am.cancel(pendingIntentFor(context, id)) }
    }

    fun rescheduleAll(context: Context) {
        ScheduledSmsStore(context).loadAll().forEach { schedule(context, it) }
    }

    private fun pendingIntentFor(context: Context, id: Long): PendingIntent {
        val intent = Intent(context, ScheduledSmsReceiver::class.java).apply {
            action = ACTION_SEND_SCHEDULED_SMS
            putExtra(EXTRA_ID, id)
        }
        val reqCode = ((id xor (id ushr 32)).toInt() and 0x7FFFFFFF).coerceAtLeast(1)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class ScheduledSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        withTimeoutOrNull(8_500L) {
                            ScheduledSmsScheduler.rescheduleAll(appCtx)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
            ScheduledSmsScheduler.ACTION_SEND_SCHEDULED_SMS -> {
                val id = intent.getLongExtra(ScheduledSmsScheduler.EXTRA_ID, -1L)
                if (id <= 0L) return
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        withTimeoutOrNull(8_500L) {
                            val store = ScheduledSmsStore(appCtx)
                            val item = store.findById(id) ?: return@withTimeoutOrNull
                            val sent = if (SmsRepository.hasSendSms(appCtx)) {
                                SmsRepository.sendSmsDirect(appCtx, item.address, item.body, item.simSlot)
                            } else false
                            if (sent) {
                                store.remove(id, sync = true)
                            }
                            postResultNotification(appCtx, item, sent)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private fun postResultNotification(context: Context, item: ScheduledSmsItem, sent: Boolean) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "الرسائل المجدولة", NotificationManager.IMPORTANCE_HIGH),
            )
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, "MESSAGES")
            putExtra(SmsDeliverReceiver.EXTRA_SMS_ADDRESS, item.address)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val notifId = ((item.id and 0x0FFFFFFFL).toInt() + 9200)
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = if (sent) "تم تسليم الرسالة المجدولة للشبكة: ${item.address}" else "لم تُرسل الرسالة المجدولة — محفوظة للمحاولة: ${item.address}"
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phone)
            .setContentTitle(title)
            .setContentText(item.body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm.notify(notifId, notif) }
    }

    companion object {
        private const val CHANNEL_ID = "alhatef_scheduled_sms_channel"
    }
}
