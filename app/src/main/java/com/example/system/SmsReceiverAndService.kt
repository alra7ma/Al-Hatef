package com.example.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SmsThreadSummary(
    val threadId: Long,
    val address: String,
    val lastBody: String,
    val lastDate: Long,
    val messageCount: Int,
    val unreadCount: Int,
    val isOutgoingLast: Boolean,
)

data class SmsMessageItem(
    val id: Long,
    val address: String,
    val body: String,
    val date: Long,
    val isOutgoing: Boolean,
    val read: Boolean,
)

object SmsEvents {
    private val _refresh = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val refresh = _refresh.asSharedFlow()
    fun notifyChanged() { _refresh.tryEmit(Unit) }
}

class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent).orEmpty()
        if (messages.isEmpty()) return

        val grouped = LinkedHashMap<String, StringBuilder>()
        var timestamp = System.currentTimeMillis()
        for (msg in messages) {
            if (msg == null) continue
            val addr = msg.displayOriginatingAddress ?: msg.originatingAddress ?: continue
            grouped.getOrPut(addr) { StringBuilder() }.append(msg.displayMessageBody.orEmpty())
            if (msg.timestampMillis > 0) timestamp = msg.timestampMillis
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                grouped.forEach { (address, bodyBuilder) ->
                    val body = bodyBuilder.toString()
                    runCatching {
                        val values = ContentValues().apply {
                            put(Telephony.Sms.ADDRESS, address)
                            put(Telephony.Sms.BODY, body)
                            put(Telephony.Sms.DATE, timestamp)
                            put(Telephony.Sms.READ, 0)
                            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                        }
                        appContext.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
                    }
                    showIncomingSmsNotification(appContext, address, body)
                }
                SmsEvents.notifyChanged()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showIncomingSmsNotification(context: Context, address: String, body: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "الرسائل النصية SMS", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "إشعارات الرسائل النصية الواردة"
            }
            nm.createNotificationChannel(ch)
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, "MESSAGES")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pi = PendingIntent.getActivity(
            context,
            address.hashCode() and 0x7FFFFFFF,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(address)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm.notify((address.hashCode() and 0x7FFF) + 7000, notif) }
    }

    companion object {
        const val CHANNEL_ID = "alhatef_sms_channel"
    }
}

class WapPushDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
        // Required receiver component for Android ROLE_SMS eligibility.
    }
}

class HeadlessSmsSendService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val rawPart = intent?.data?.schemeSpecificPart?.substringBefore("?").orEmpty()
        val decoded = android.net.Uri.decode(rawPart)
        val body = intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        if (decoded.isNotBlank() && body.isNotBlank()) {
            val recipients = decoded.split(';', ',').map { it.trim() }.filter { it.isNotBlank() }
            val appCtx = applicationContext
            serviceScope.launch {
                try {
                    recipients.forEach { recipient ->
                        SmsRepository.sendSmsDirect(appCtx, recipient, body, simSlot = 0)
                    }
                } finally {
                    stopSelf(startId)
                }
            }
        } else {
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

object SmsRepository {
    fun hasReadSms(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun hasSendSms(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    suspend fun loadConversations(context: Context): List<SmsThreadSummary> = withContext(Dispatchers.IO) {
        if (!hasReadSms(context)) return@withContext emptyList()
        val byKey = LinkedHashMap<String, MutableList<SmsMessageItem>>()
        val threadIds = HashMap<String, Long>()
        runCatching {
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.THREAD_ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE,
                Telephony.Sms.READ,
            )
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                val threadCol = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
                val addrCol = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyCol = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateCol = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val typeCol = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val readCol = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
                var count = 0
                while (cursor.moveToNext() && count < 1000) {
                    count++
                    val addr = cursor.getString(addrCol).orEmpty().trim()
                    if (addr.isBlank()) continue
                    val normKey = ArabicPhoneUtils.digitsOnly(addr).takeLast(9).ifBlank { addr }
                    val item = SmsMessageItem(
                        id = cursor.getLong(idCol),
                        address = addr,
                        body = cursor.getString(bodyCol).orEmpty(),
                        date = cursor.getLong(dateCol),
                        isOutgoing = cursor.getInt(typeCol) != Telephony.Sms.MESSAGE_TYPE_INBOX,
                        read = cursor.getInt(readCol) == 1,
                    )
                    threadIds.putIfAbsent(normKey, cursor.getLong(threadCol))
                    byKey.getOrPut(normKey) { mutableListOf() }.add(item)
                }
            }
        }
        byKey.entries.map { (key, list) ->
            val latest = list.first()
            SmsThreadSummary(
                threadId = threadIds[key] ?: 0L,
                address = latest.address,
                lastBody = latest.body,
                lastDate = latest.date,
                messageCount = list.size,
                unreadCount = list.count { !it.read && !it.isOutgoing },
                isOutgoingLast = latest.isOutgoing,
            )
        }.sortedByDescending { it.lastDate }
    }

    suspend fun loadMessagesForAddress(context: Context, address: String): List<SmsMessageItem> =
        withContext(Dispatchers.IO) {
            if (!hasReadSms(context)) return@withContext emptyList()
            val targetKey = ArabicPhoneUtils.digitsOnly(address).takeLast(9).ifBlank { address.trim() }
            val result = mutableListOf<SmsMessageItem>()
            val unreadIds = mutableListOf<String>()
            runCatching {
                val projection = arrayOf(
                    Telephony.Sms._ID,
                    Telephony.Sms.ADDRESS,
                    Telephony.Sms.BODY,
                    Telephony.Sms.DATE,
                    Telephony.Sms.TYPE,
                    Telephony.Sms.READ,
                )
                context.contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${Telephony.Sms.DATE} DESC",
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                    val addrCol = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    val bodyCol = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                    val dateCol = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                    val typeCol = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                    val readCol = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
                    while (cursor.moveToNext() && result.size < MAX_THREAD_MESSAGES) {
                        val rowAddr = cursor.getString(addrCol).orEmpty().trim()
                        val rowKey = ArabicPhoneUtils.digitsOnly(rowAddr).takeLast(9).ifBlank { rowAddr }
                        if (rowKey == targetKey) {
                            val id = cursor.getLong(idCol)
                            val isOutgoing = cursor.getInt(typeCol) != Telephony.Sms.MESSAGE_TYPE_INBOX
                            val isRead = cursor.getInt(readCol) == 1
                            if (!isOutgoing && !isRead) unreadIds.add(id.toString())
                            result += SmsMessageItem(
                                id = id,
                                address = rowAddr,
                                body = cursor.getString(bodyCol).orEmpty(),
                                date = cursor.getLong(dateCol),
                                isOutgoing = isOutgoing,
                                read = isRead,
                            )
                        }
                    }
                }
            }
            result.reverse()
            // Mark matched unread incoming messages read accurately across number formats
            if (unreadIds.isNotEmpty()) {
                runCatching {
                    val cv = ContentValues().apply { put(Telephony.Sms.READ, 1) }
                    unreadIds.chunked(100).forEach { batch ->
                        val placeholders = batch.joinToString(",") { "?" }
                        context.contentResolver.update(
                            Telephony.Sms.Inbox.CONTENT_URI,
                            cv,
                            "${Telephony.Sms._ID} IN ($placeholders)",
                            batch.toTypedArray(),
                        )
                    }
                }
            }
            result
        }

    private const val MAX_THREAD_MESSAGES = 1000

    fun sendSmsDirect(context: Context, address: String, body: String, simSlot: Int): Boolean {
        if (address.isBlank() || body.isBlank() || !hasSendSms(context)) return false
        return runCatching {
            val manager = resolveSmsManager(context, simSlot)
            val parts = manager.divideMessage(body)
            if (parts.size > 1) {
                manager.sendMultipartTextMessage(address, null, parts, null, null)
            } else {
                manager.sendTextMessage(address, null, body, null, null)
            }
            // Save into Sent folder if default SMS app
            runCatching {
                val cv = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, address)
                    put(Telephony.Sms.BODY, body)
                    put(Telephony.Sms.DATE, System.currentTimeMillis())
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                }
                context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, cv)
            }
            SmsEvents.notifyChanged()
            true
        }.getOrDefault(false)
    }

    private fun resolveSmsManager(context: Context, simSlot: Int): SmsManager {
        val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
        if (simSlot in 1..2 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        ) {
            val subMgr = context.getSystemService(SubscriptionManager::class.java)
            val info = runCatching { subMgr?.activeSubscriptionInfoList }.getOrNull()
                ?.firstOrNull { it.simSlotIndex + 1 == simSlot }
            if (info != null) {
                return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    base.createForSubscriptionId(info.subscriptionId)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getSmsManagerForSubscriptionId(info.subscriptionId)
                }
            }
        }
        return base
    }
}
