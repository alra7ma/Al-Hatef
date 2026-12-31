package com.example.system

import android.content.Context
import android.provider.Telephony
import com.example.data.prefs.smsThreadKey
import com.example.util.ArabicPhoneUtils
import com.example.util.suspendRunCatching
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object SmsArchiveHelper {
    private const val MAX_SEARCH_SCAN = 6_000
    private const val MAX_BACKUP_SCAN = 10_000

    /**
     * Searches SMS message bodies off the main thread and returns normalized thread keys
     * matching [rawQuery].
     */
    suspend fun searchThreadKeysByBody(context: Context, rawQuery: String): Set<String> =
        withContext(Dispatchers.IO) {
            val normQ = ArabicPhoneUtils.normalizeArabicText(rawQuery.trim().lowercase(Locale.ROOT))
            if (normQ.length < 2 || !SmsRepository.hasReadSms(context)) return@withContext emptySet()
            val matches = HashSet<String>()
            suspendRunCatching {
                val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY)
                context.contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${Telephony.Sms.DATE} DESC",
                )?.use { cursor ->
                    val addrCol = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    val bodyCol = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                    var scanned = 0
                    while (cursor.moveToNext() && scanned < MAX_SEARCH_SCAN) {
                        if ((scanned and 255) == 0) coroutineContext.ensureActive()
                        scanned++
                        val body = cursor.getString(bodyCol).orEmpty()
                        if (body.isBlank()) continue
                        val normBody = ArabicPhoneUtils.normalizeArabicText(body.lowercase(Locale.ROOT))
                        if (normBody.contains(normQ)) {
                            val addr = cursor.getString(addrCol).orEmpty().trim()
                            if (addr.isNotBlank()) matches.add(smsThreadKey(addr))
                        }
                    }
                }
            }
            matches
        }

    /**
     * Exports SMS messages into a clean JSON backup document.
     */
    suspend fun exportAllSmsJson(context: Context): String = withContext(Dispatchers.IO) {
        if (!SmsRepository.hasReadSms(context)) return@withContext ""
        val messagesArr = JSONArray()
        suspendRunCatching {
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE,
                Telephony.Sms.READ,
                Telephony.Sms.SUBSCRIPTION_ID,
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
                val subCol = cursor.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID)
                var count = 0
                while (cursor.moveToNext() && count < MAX_BACKUP_SCAN) {
                    if ((count and 255) == 0) coroutineContext.ensureActive()
                    count++
                    messagesArr.put(
                        JSONObject().apply {
                            put("id", cursor.getLong(idCol))
                            put("address", cursor.getString(addrCol).orEmpty())
                            put("body", cursor.getString(bodyCol).orEmpty())
                            put("date", cursor.getLong(dateCol))
                            put("type", cursor.getInt(typeCol))
                            put("read", cursor.getInt(readCol) == 1)
                            put("subscriptionId", if (subCol >= 0) cursor.getInt(subCol) else -1)
                        },
                    )
                }
            }
        }
        JSONObject().apply {
            put("app", "AlHatef")
            put("kind", "sms_backup")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("count", messagesArr.length())
            put("messages", messagesArr)
        }.toString(2)
    }
}
