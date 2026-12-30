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
import java.util.concurrent.atomic.AtomicInteger

data class SmsThreadSummary(
    val threadId: Long,
    val address: String,
    val lastBody: String,
    val lastDate: Long,
    val messageCount: Int,
    val unreadCount: Int,
    val isOutgoingLast: Boolean,
    val lastSimSlot: Int = 0,
)

data class SmsMessageItem(
    val id: Long,
    val address: String,
    val body: String,
    val date: Long,
    val isOutgoing: Boolean,
    val read: Boolean,
    val simSlot: Int = 0,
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

        val grouped = LinkedHashMap<String, Pair<StringBuilder, Long>>()
        val fallbackTs = System.currentTimeMillis()
        for (msg in messages) {
            if (msg == null) continue
            val addr = msg.displayOriginatingAddress ?: msg.originatingAddress ?: continue
            val msgTs = if (msg.timestampMillis > 0) msg.timestampMillis else fallbackTs
            val existing = grouped[addr]
            if (existing == null) {
                grouped[addr] = StringBuilder(msg.displayMessageBody.orEmpty()) to msgTs
            } else {
                existing.first.append(msg.displayMessageBody.orEmpty())
                grouped[addr] = existing.first to maxOf(existing.second, msgTs)
            }
        }
        val subId = intent.getIntExtra("subscription", -1)
            .takeIf { it >= 0 } ?: intent.getIntExtra("android.telephony.extra.SUBSCRIPTION_INDEX", -1)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                grouped.forEach { (address, entry) ->
                    val body = entry.first.toString()
                    val msgTimestamp = entry.second
                    runCatching {
                        val values = ContentValues().apply {
                            put(Telephony.Sms.ADDRESS, address)
                            put(Telephony.Sms.BODY, body)
                            put(Telephony.Sms.DATE, msgTimestamp)
                            put(Telephony.Sms.READ, 0)
                            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                            if (subId >= 0) put(Telephony.Sms.SUBSCRIPTION_ID, subId)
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

    private suspend fun showIncomingSmsNotification(context: Context, address: String, body: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "الرسائل النصية SMS", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "إشعارات الرسائل النصية الواردة"
            }
            nm.createNotificationChannel(ch)
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, "MESSAGES")
            putExtra(EXTRA_SMS_ADDRESS, address)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pi = PendingIntent.getActivity(
            context,
            address.hashCode() and 0x7FFFFFFF,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val useChatStyle = runCatching {
            (context.applicationContext as? com.example.AlHatefApp)?.preferences?.current()?.smsChatBubbleNotifs
        }.getOrNull() ?: false
        val style = if (useChatStyle) {
            val sender = androidx.core.app.Person.Builder().setName(address).build()
            val me = androidx.core.app.Person.Builder().setName("أنت").build()
            NotificationCompat.MessagingStyle(me).addMessage(body, System.currentTimeMillis(), sender)
        } else {
            NotificationCompat.BigTextStyle().bigText(body)
        }
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phone)
            .setContentTitle(address)
            .setContentText(body)
            .setStyle(style)
            .setCategory(if (useChatStyle) NotificationCompat.CATEGORY_MESSAGE else null)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm.notify((address.hashCode() and 0x7FFF) + 7000, notif) }
    }

    companion object {
        const val CHANNEL_ID = "alhatef_sms_channel"
        const val EXTRA_SMS_ADDRESS = "com.example.EXTRA_SMS_ADDRESS"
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
    private val activeTasks = AtomicInteger(0)
    @Volatile private var lastStartId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        val fullPart = intent?.data?.schemeSpecificPart.orEmpty()
        val rawPart = fullPart.substringBefore("?")
        val queryPart = fullPart.substringAfter("?", "")
        val decoded = android.net.Uri.decode(rawPart)
        val body = intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty().ifBlank {
            queryPart.split('&')
                .firstOrNull { it.startsWith("body=") }
                ?.substringAfter("body=")
                ?.let { android.net.Uri.decode(it) }
                .orEmpty()
        }
        if (decoded.isNotBlank() && body.isNotBlank()) {
            val recipients = decoded.split(';', ',').map { it.trim() }.filter { it.isNotBlank() }
            val appCtx = applicationContext
            activeTasks.incrementAndGet()
            serviceScope.launch {
                try {
                    recipients.forEach { recipient ->
                        SmsRepository.sendSmsDirect(appCtx, recipient, body, simSlot = 0)
                    }
                } finally {
                    if (activeTasks.decrementAndGet() == 0) {
                        stopSelf(lastStartId)
                    }
                }
            }
        } else if (activeTasks.get() == 0) {
            stopSelf(lastStartId)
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

    private fun loadSubToSlotMap(context: Context): Map<Int, Int> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return emptyMap()
        }
        val subMgr = context.getSystemService(SubscriptionManager::class.java) ?: return emptyMap()
        return runCatching {
            subMgr.activeSubscriptionInfoList.orEmpty().associate { it.subscriptionId to (it.simSlotIndex + 1) }
        }.getOrDefault(emptyMap())
    }

    suspend fun loadConversations(context: Context): List<SmsThreadSummary> = withContext(Dispatchers.IO) {
        if (!hasReadSms(context)) return@withContext emptyList()
        val subMap = loadSubToSlotMap(context)
        val byKey = LinkedHashMap<String, MutableList<SmsMessageItem>>()
        val threadIds = HashMap<String, Long>()
        runCatching {
            val projection = arrayOf(
                Telephony.Sms._ID, Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.READ,
                Telephony.Sms.SUBSCRIPTION_ID,
            )
            context.contentResolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, "${Telephony.Sms.DATE} DESC")?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                val threadCol = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
                val addrCol = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyCol = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateCol = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val typeCol = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val readCol = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
                val subCol = cursor.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID)
                var count = 0
                while (cursor.moveToNext() && count < 1000) {
                    count++
                    val addr = cursor.getString(addrCol).orEmpty().trim()
                    if (addr.isBlank()) continue
                    val normKey = ArabicPhoneUtils.digitsOnly(addr).takeLast(9).ifBlank { addr }
                    val subId = if (subCol >= 0) cursor.getInt(subCol) else -1
                    val item = SmsMessageItem(
                        id = cursor.getLong(idCol),
                        address = addr,
                        body = cursor.getString(bodyCol).orEmpty(),
                        date = cursor.getLong(dateCol),
                        isOutgoing = cursor.getInt(typeCol) != Telephony.Sms.MESSAGE_TYPE_INBOX,
                        read = cursor.getInt(readCol) == 1,
                        simSlot = subMap[subId] ?: 0,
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
                lastSimSlot = latest.simSlot,
            )
        }.sortedByDescending { it.lastDate }
    }

    suspend fun loadMessagesForAddress(context: Context, address: String): List<SmsMessageItem> =
        withContext(Dispatchers.IO) {
            if (!hasReadSms(context)) return@withContext emptyList()
            val subMap = loadSubToSlotMap(context)
            val targetKey = ArabicPhoneUtils.digitsOnly(address).takeLast(9).ifBlank { address.trim() }
            val result = mutableListOf<SmsMessageItem>()
            val unreadIds = mutableListOf<String>()
            runCatching {
                val projection = arrayOf(
                    Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
                    Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.READ, Telephony.Sms.SUBSCRIPTION_ID,
                )
                context.contentResolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, "${Telephony.Sms.DATE} DESC")?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                    val addrCol = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    val bodyCol = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                    val dateCol = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                    val typeCol = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                    val readCol = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
                    val subCol = cursor.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID)
                    var scanned = 0
                    while (cursor.moveToNext() && result.size < MAX_THREAD_MESSAGES && scanned < MAX_THREAD_SCAN) {
                        scanned++
                        val rowAddr = cursor.getString(addrCol).orEmpty().trim()
                        val rowKey = ArabicPhoneUtils.digitsOnly(rowAddr).takeLast(9).ifBlank { rowAddr }
                        if (rowKey == targetKey) {
                            val id = cursor.getLong(idCol)
                            val isOutgoing = cursor.getInt(typeCol) != Telephony.Sms.MESSAGE_TYPE_INBOX
                            val isRead = cursor.getInt(readCol) == 1
                            val subId = if (subCol >= 0) cursor.getInt(subCol) else -1
                            if (!isOutgoing && !isRead) unreadIds.add(id.toString())
                            result += SmsMessageItem(
                                id = id,
                                address = rowAddr,
                                body = cursor.getString(bodyCol).orEmpty(),
                                date = cursor.getLong(dateCol),
                                isOutgoing = isOutgoing,
                                read = isRead,
                                simSlot = subMap[subId] ?: 0,
                            )
                        }
                    }
                }
            }
            result.sortWith(compareBy<SmsMessageItem> { it.date }.thenBy { it.id })
            if (unreadIds.isNotEmpty()) {
                runCatching {
                    val cv = ContentValues().apply { put(Telephony.Sms.READ, 1) }
                    unreadIds.chunked(100).forEach { batch ->
                        val placeholders = batch.joinToString(",") { "?" }
                        context.contentResolver.update(Telephony.Sms.Inbox.CONTENT_URI, cv, "${Telephony.Sms._ID} IN ($placeholders)", batch.toTypedArray())
                    }
                }
            }
            result
        }

    suspend fun loadMessageIdsForAddresses(context: Context, addresses: Collection<String>): List<Long> =
        withContext(Dispatchers.IO) {
            if (!hasReadSms(context) || addresses.isEmpty()) return@withContext emptyList()
            val targetKeys = addresses.map { ArabicPhoneUtils.digitsOnly(it).takeLast(9).ifBlank { it.trim() } }.toSet()
            val ids = ArrayList<Long>()
            runCatching {
                val proj = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS)
                context.contentResolver.query(Telephony.Sms.CONTENT_URI, proj, null, null, null)?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(Telephony.Sms._ID)
                    val addrCol = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    while (c.moveToNext()) {
                        val rowAddr = c.getString(addrCol).orEmpty().trim()
                        val rowKey = ArabicPhoneUtils.digitsOnly(rowAddr).takeLast(9).ifBlank { rowAddr }
                        if (rowKey in targetKeys) ids.add(c.getLong(idCol))
                    }
                }
            }
            ids
        }

    suspend fun deleteMessages(context: Context, ids: Collection<Long>): Int = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext 0
        var deleted = 0
        runCatching {
            ids.map { it.toString() }.chunked(100).forEach { batch ->
                val ph = batch.joinToString(",") { "?" }
                deleted += context.contentResolver.delete(Telephony.Sms.CONTENT_URI, "${Telephony.Sms._ID} IN ($ph)", batch.toTypedArray())
            }
        }
        if (deleted > 0) SmsEvents.notifyChanged()
        deleted
    }

    suspend fun markThreadUnread(context: Context, address: String): Boolean = withContext(Dispatchers.IO) {
        val targetKey = ArabicPhoneUtils.digitsOnly(address).takeLast(9).ifBlank { address.trim() }
        var latestInId: Long? = null
        runCatching {
            val proj = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.TYPE)
            context.contentResolver.query(Telephony.Sms.CONTENT_URI, proj, null, null, "${Telephony.Sms.DATE} DESC")?.use { c ->
                val idCol = c.getColumnIndexOrThrow(Telephony.Sms._ID)
                val addrCol = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val typeCol = c.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                while (c.moveToNext()) {
                    val rowAddr = c.getString(addrCol).orEmpty().trim()
                    val rowKey = ArabicPhoneUtils.digitsOnly(rowAddr).takeLast(9).ifBlank { rowAddr }
                    if (rowKey == targetKey && c.getInt(typeCol) == Telephony.Sms.MESSAGE_TYPE_INBOX) {
                        latestInId = c.getLong(idCol)
                        break
                    }
                }
            }
            latestInId?.let { id ->
                val cv = ContentValues().apply { put(Telephony.Sms.READ, 0) }
                val updated = context.contentResolver.update(Telephony.Sms.Inbox.CONTENT_URI, cv, "${Telephony.Sms._ID} = ?", arrayOf(id.toString()))
                if (updated > 0) SmsEvents.notifyChanged()
                updated > 0
            } ?: false
        }.getOrDefault(false)
    }

    private const val MAX_THREAD_MESSAGES = 1000
    private const val MAX_THREAD_SCAN = 15_000

    fun sendSmsDirect(context: Context, address: String, body: String, simSlot: Int): Boolean {
        val cleanAddress = ArabicPhoneUtils.cleanDialInput(address).ifBlank { address.trim() }
        if (cleanAddress.isBlank() || body.isBlank() || !hasSendSms(context)) return false
        return runCatching {
            val manager = resolveSmsManager(context, simSlot) ?: return false
            val parts = manager.divideMessage(body)
            if (parts.size > 1) {
                manager.sendMultipartTextMessage(cleanAddress, null, parts, null, null)
            } else {
                manager.sendTextMessage(cleanAddress, null, body, null, null)
            }
            // Save into Sent folder if default SMS app
            runCatching {
                val resolvedSubId = resolveSubscriptionId(context, simSlot)
                val cv = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, cleanAddress)
                    put(Telephony.Sms.BODY, body)
                    put(Telephony.Sms.DATE, System.currentTimeMillis())
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                    if (resolvedSubId >= 0) put(Telephony.Sms.SUBSCRIPTION_ID, resolvedSubId)
                }
                context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, cv)
            }
            SmsEvents.notifyChanged()
            true
        }.getOrDefault(false)
    }

    private fun resolveSubscriptionId(context: Context, simSlot: Int): Int {
        if (simSlot !in 1..2 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED
        ) return -1
        val subMgr = context.getSystemService(SubscriptionManager::class.java) ?: return -1
        return runCatching { subMgr.activeSubscriptionInfoList }.getOrNull()
            ?.firstOrNull { it.simSlotIndex + 1 == simSlot }?.subscriptionId ?: -1
    }

    private fun resolveSmsManager(context: Context, simSlot: Int): SmsManager? {
        val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        } ?: return null
        val subId = resolveSubscriptionId(context, simSlot)
        if (subId >= 0) {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                base.createForSubscriptionId(subId)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getSmsManagerForSubscriptionId(subId)
            }
        }
        return base
    }
}
