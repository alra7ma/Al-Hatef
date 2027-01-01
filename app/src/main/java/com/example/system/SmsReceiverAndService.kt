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
import com.example.util.goAsyncBounded
import com.example.util.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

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
        val appContext = context.applicationContext
        goAsyncBounded {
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
        }
    }

    private suspend fun showIncomingSmsNotification(context: Context, address: String, body: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "الرسائل النصية SMS", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "إشعارات الرسائل النصية الواردة"
                enableVibration(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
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
        val prefsSnap = suspendRunCatching {
            (context.applicationContext as? com.example.AlHatefApp)?.preferences?.current()
        }.getOrNull()
        val useChatStyle = prefsSnap?.smsChatBubbleNotifs ?: false
        val hideContent = prefsSnap?.sms?.hideNotificationContent ?: false
        val displayTitle = ArabicPhoneUtils.formatLtr(address)
        val visibleBody = if (hideContent) "رسالة نصية جديدة" else body
        val style = if (!hideContent && useChatStyle) {
            val sender = androidx.core.app.Person.Builder().setName(address).build()
            val me = androidx.core.app.Person.Builder().setName("أنت").build()
            NotificationCompat.MessagingStyle(me).addMessage(body, System.currentTimeMillis(), sender)
        } else {
            NotificationCompat.BigTextStyle().bigText(visibleBody)
        }
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phone)
            .setContentTitle(displayTitle)
            .setContentText(visibleBody)
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(
                if (hideContent) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC,
            )
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm.notify((address.hashCode() and 0x0FFFFFFF) + 10_000, notif) }
    }

    companion object {
        const val CHANNEL_ID = "alhatef_sms_channel"
        const val EXTRA_SMS_ADDRESS = "com.example.EXTRA_SMS_ADDRESS"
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

    internal fun loadSubToSlotMap(context: Context): Map<Int, Int> {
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
        suspendRunCatching {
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
                val ctx = currentCoroutineContext()
                while (cursor.moveToNext() && count < MAX_CONVERSATION_SCAN) {
                    if ((count and 255) == 0) ctx.ensureActive()
                    count++
                    val addr = cursor.getString(addrCol).orEmpty().trim()
                    if (addr.isBlank()) continue
                    val normKey = smsAddressKey(addr)
                    val subId = if (subCol >= 0) cursor.getInt(subCol) else -1
                    val msgType = cursor.getInt(typeCol)
                    val item = SmsMessageItem(
                        id = cursor.getLong(idCol),
                        address = addr,
                        body = cursor.getString(bodyCol).orEmpty(),
                        date = cursor.getLong(dateCol),
                        isOutgoing = msgType != Telephony.Sms.MESSAGE_TYPE_INBOX,
                        read = cursor.getInt(readCol) == 1,
                        simSlot = subMap[subId] ?: 0,
                        messageType = msgType,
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
                isLastFailed = latest.isFailed,
            )
        }.sortedByDescending { it.lastDate }
    }

    suspend fun loadMessagesForAddress(context: Context, address: String): List<SmsMessageItem> =
        withContext(Dispatchers.IO) {
            if (!hasReadSms(context)) return@withContext emptyList()
            val subMap = loadSubToSlotMap(context)
            val targetKey = smsAddressKey(address)
            val result = mutableListOf<SmsMessageItem>()
            val unreadIds = mutableListOf<String>()
            suspendRunCatching {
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
                    val ctx = currentCoroutineContext()
                    while (cursor.moveToNext() && result.size < MAX_THREAD_MESSAGES && scanned < MAX_THREAD_SCAN) {
                        if ((scanned and 255) == 0) ctx.ensureActive()
                        scanned++
                        val rowAddr = cursor.getString(addrCol).orEmpty().trim()
                        val rowKey = smsAddressKey(rowAddr)
                        if (rowKey == targetKey) {
                            val id = cursor.getLong(idCol)
                            val msgType = cursor.getInt(typeCol)
                            val isOutgoing = msgType != Telephony.Sms.MESSAGE_TYPE_INBOX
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
                                messageType = msgType,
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
            val targetKeys = addresses.map { smsAddressKey(it) }.toSet()
            val ids = ArrayList<Long>()
            suspendRunCatching {
                val proj = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS)
                context.contentResolver.query(Telephony.Sms.CONTENT_URI, proj, null, null, null)?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(Telephony.Sms._ID)
                    val addrCol = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    val ctx = currentCoroutineContext()
                    var scanned = 0
                    while (c.moveToNext()) {
                        if ((scanned and 255) == 0) ctx.ensureActive()
                        scanned++
                        val rowAddr = c.getString(addrCol).orEmpty().trim()
                        val rowKey = smsAddressKey(rowAddr)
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
        val targetKey = smsAddressKey(address)
        var latestInId: Long? = null
        suspendRunCatching {
            val proj = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.TYPE)
            context.contentResolver.query(Telephony.Sms.CONTENT_URI, proj, null, null, "${Telephony.Sms.DATE} DESC")?.use { c ->
                val idCol = c.getColumnIndexOrThrow(Telephony.Sms._ID)
                val addrCol = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val typeCol = c.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val ctx = currentCoroutineContext()
                var scanned = 0
                while (c.moveToNext()) {
                    if ((scanned and 255) == 0) ctx.ensureActive()
                    scanned++
                    val rowAddr = c.getString(addrCol).orEmpty().trim()
                    val rowKey = smsAddressKey(rowAddr)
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

    private const val MAX_CONVERSATION_SCAN = 5_000
    private const val MAX_THREAD_MESSAGES = 2_000
    private const val MAX_THREAD_SCAN = 25_000
    private val sentRequestCounter = AtomicInteger(30_000)

    private fun buildSentPendingIntent(
        context: Context,
        uriString: String,
        address: String,
        body: String,
        isLastPart: Boolean,
    ): PendingIntent {
        val intent = Intent(context, SmsSentStatusReceiver::class.java).apply {
            action = SmsSentStatusReceiver.ACTION_SMS_SENT_STATUS
            putExtra(SmsSentStatusReceiver.EXTRA_SMS_URI, uriString)
            putExtra(SmsSentStatusReceiver.EXTRA_SMS_ADDRESS, address)
            putExtra(SmsSentStatusReceiver.EXTRA_SMS_BODY, body)
            putExtra(SmsSentStatusReceiver.EXTRA_IS_LAST_PART, isLastPart)
        }
        val reqCode = (sentRequestCounter.incrementAndGet() and 0x3FFFFFFF)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun sendSmsDirect(context: Context, address: String, body: String, simSlot: Int): Boolean {
        if (!ArabicPhoneUtils.isSmsReplyableAddress(address)) return false
        val cleanAddress = ArabicPhoneUtils.cleanDialInput(address)
        if (cleanAddress.isBlank() || body.isBlank() || !hasSendSms(context)) return false
        val appCtx = context.applicationContext
        val manager = resolveSmsManager(appCtx, simSlot) ?: return false
        val insertedUri = runCatching {
            val resolvedSubId = resolveSubscriptionId(appCtx, simSlot)
            val cv = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, cleanAddress)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, System.currentTimeMillis())
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
                if (resolvedSubId >= 0) put(Telephony.Sms.SUBSCRIPTION_ID, resolvedSubId)
            }
            appCtx.contentResolver.insert(Telephony.Sms.CONTENT_URI, cv)
        }.getOrNull()
        val uriString = insertedUri?.toString().orEmpty()

        return runCatching {
            val parts = manager.divideMessage(body)
            if (parts.size > 1) {
                val sentIntents = ArrayList<PendingIntent>(parts.size)
                for (idx in parts.indices) {
                    sentIntents.add(buildSentPendingIntent(appCtx, uriString, cleanAddress, body, isLastPart = idx == parts.lastIndex))
                }
                manager.sendMultipartTextMessage(cleanAddress, null, parts, sentIntents, null)
            } else {
                val sentPi = buildSentPendingIntent(appCtx, uriString, cleanAddress, body, isLastPart = true)
                manager.sendTextMessage(cleanAddress, null, body, sentPi, null)
            }
            SmsEvents.notifyChanged()
            true
        }.getOrElse {
            if (insertedUri != null) {
                runCatching {
                    val cv = ContentValues().apply { put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_FAILED) }
                    appCtx.contentResolver.update(insertedUri, cv, null, null)
                }
                SmsEvents.notifyChanged()
            }
            false
        }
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
