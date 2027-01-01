package com.example.system

import android.content.Context
import android.provider.Telephony
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.data.prefs.smsThreadKey
import com.example.util.ArabicPhoneUtils
import com.example.util.suspendRunCatching
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray

enum class SmsSearchScope(val labelAr: String) {
    ALL("الكل"),
    THREADS("المحادثات"),
    MESSAGES("الرسائل"),
    UNREAD("غير مقروءة"),
    STARRED("المميّزة"),
    OTP_CODES("الأكواد"),
    LINKS("الروابط"),
}

data class SmsBodySearchHit(
    val messageId: Long,
    val threadKey: String,
    val address: String,
    val body: String,
    val date: Long,
    val isOutgoing: Boolean,
    val simSlot: Int,
)

data class SmsDeepSearchResult(
    val matchedThreadKeys: Set<String> = emptySet(),
    val matchCountByThread: Map<String, Int> = emptyMap(),
    val messageHits: List<SmsBodySearchHit> = emptyList(),
    val totalScanned: Int = 0,
)

object SmsSearchEngine {
    private const val MAX_DEEP_SCAN = 15_000
    private const val MAX_MESSAGE_HITS = 120
    private val OTP_KEYWORD_REGEX = Regex(
        """(otp|code|verify|verification|pin|passcode|password|رمز|كود|تحقق|تفعيل|تأكيد|سري|الدخول|مصادقة)""",
        RegexOption.IGNORE_CASE,
    )
    private val OTP_DIGITS_REGEX = Regex("""\b\d{4,8}\b""")
    private val LINK_REGEX = Regex(
        """(https?://\S+|www\.\S+|\b[a-z0-9-]+\.(com|net|org|io|me|app|eg|sa|ae|gov|ly|co)\b)""",
        RegexOption.IGNORE_CASE,
    )

    fun normalizeDigitsToAscii(raw: String): String {
        if (raw.isEmpty()) return raw
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '٠'..'٩' -> sb.append(((ch - '٠') + '0'.code).toChar())
                in '۰'..'۹' -> sb.append(((ch - '۰') + '0'.code).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeForSearch(raw: String): String =
        ArabicPhoneUtils.normalizeArabicText(normalizeDigitsToAscii(raw.trim().lowercase(Locale.ROOT)))

    fun matchesOtp(body: String): Boolean {
        val norm = normalizeDigitsToAscii(body)
        return OTP_KEYWORD_REGEX.containsMatchIn(norm) && OTP_DIGITS_REGEX.containsMatchIn(norm)
    }

    fun matchesLink(body: String): Boolean = LINK_REGEX.containsMatchIn(body)

    fun tokenize(rawQuery: String): List<String> =
        normalizeForSearch(rawQuery)
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }

    suspend fun deepSearch(
        context: Context,
        rawQuery: String,
        scope: SmsSearchScope,
        starredIds: Set<Long>,
    ): SmsDeepSearchResult = withContext(Dispatchers.IO) {
        if (!SmsRepository.hasReadSms(context)) return@withContext SmsDeepSearchResult()
        val tokens = tokenize(rawQuery)
        val requiresBodyScan =
            tokens.isNotEmpty() || scope == SmsSearchScope.STARRED || scope == SmsSearchScope.OTP_CODES || scope == SmsSearchScope.LINKS
        if (!requiresBodyScan) return@withContext SmsDeepSearchResult()

        val subMap = SmsRepository.loadSubToSlotMap(context)
        val matchedThreads = HashSet<String>()
        val countByThread = HashMap<String, Int>()
        val hits = ArrayList<SmsBodySearchHit>(64)
        var scanned = 0

        suspendRunCatching {
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE,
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
                val subCol = cursor.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID)

                val ctx = currentCoroutineContext()
                while (cursor.moveToNext() && scanned < MAX_DEEP_SCAN) {
                    if ((scanned and 255) == 0) ctx.ensureActive()
                    scanned++
                    val id = cursor.getLong(idCol)
                    if (scope == SmsSearchScope.STARRED && id !in starredIds) continue
                    val body = cursor.getString(bodyCol).orEmpty()
                    if (body.isBlank()) continue
                    if (scope == SmsSearchScope.OTP_CODES && !matchesOtp(body)) continue
                    if (scope == SmsSearchScope.LINKS && !matchesLink(body)) continue
                    if (tokens.isNotEmpty()) {
                        val normBody = normalizeForSearch(body)
                        if (!tokens.all { it in normBody }) continue
                    }
                    val addr = cursor.getString(addrCol).orEmpty().trim()
                    if (addr.isBlank()) continue
                    val key = smsThreadKey(addr)
                    matchedThreads.add(key)
                    countByThread[key] = (countByThread[key] ?: 0) + 1
                    if (hits.size < MAX_MESSAGE_HITS) {
                        val type = cursor.getInt(typeCol)
                        val isOut = type == Telephony.Sms.MESSAGE_TYPE_SENT ||
                            type == Telephony.Sms.MESSAGE_TYPE_OUTBOX ||
                            type == Telephony.Sms.MESSAGE_TYPE_QUEUED ||
                            type == Telephony.Sms.MESSAGE_TYPE_FAILED
                        val subId = if (subCol >= 0) cursor.getInt(subCol) else -1
                        hits.add(
                            SmsBodySearchHit(
                                messageId = id,
                                threadKey = key,
                                address = addr,
                                body = body,
                                date = cursor.getLong(dateCol),
                                isOutgoing = isOut,
                                simSlot = subMap[subId] ?: 0,
                            ),
                        )
                    }
                }
            }
        }
        SmsDeepSearchResult(
            matchedThreadKeys = matchedThreads,
            matchCountByThread = countByThread,
            messageHits = hits,
            totalScanned = scanned,
        )
    }

    /**
     * Highlights matching tokens (Arabic- & digit-normalized) directly inside [text],
     * optionally windowing long message bodies around the first match.
     */
    fun buildHighlightedSnippet(
        text: String,
        rawQuery: String,
        highlightBg: Color,
        highlightFg: Color,
        maxChars: Int = 0,
    ): AnnotatedString {
        if (text.isEmpty()) return AnnotatedString("")
        val tokens = tokenize(rawQuery).sortedByDescending { it.length }
        if (tokens.isEmpty()) {
            val shown = if (maxChars in 1 until text.length) "${text.take(maxChars)}…" else text
            return AnnotatedString(shown)
        }
        // Build index-preserving normalized string map
        val normChars = StringBuilder(text.length)
        val rawIndices = ArrayList<Int>(text.length)
        for (i in text.indices) {
            val ch = text[i]
            val ascii = when (ch) {
                in '٠'..'٩' -> ((ch - '٠') + '0'.code).toChar()
                in '۰'..'۹' -> ((ch - '۰') + '0'.code).toChar()
                else -> ch
            }
            val normPart = ArabicPhoneUtils.normalizeArabicText(ascii.lowercaseChar().toString())
            for (nc in normPart) {
                normChars.append(nc)
                rawIndices.add(i)
            }
        }
        val norm = normChars.toString()
        val rawRanges = ArrayList<IntRange>()
        for (tok in tokens) {
            var from = 0
            while (from < norm.length) {
                val found = norm.indexOf(tok, from)
                if (found < 0) break
                val startRaw = rawIndices[found]
                val endNormIdx = (found + tok.length - 1).coerceAtMost(rawIndices.lastIndex)
                val endRaw = rawIndices[endNormIdx] + 1
                rawRanges.add(startRaw until endRaw)
                from = found + tok.length
            }
        }
        if (rawRanges.isEmpty()) {
            val shown = if (maxChars in 1 until text.length) "${text.take(maxChars)}…" else text
            return AnnotatedString(shown)
        }
        val firstStart = rawRanges.minOf { it.first }
        val windowStart = if (maxChars > 0 && text.length > maxChars) (firstStart - 30).coerceAtLeast(0) else 0
        val windowEnd = if (maxChars > 0 && text.length > maxChars) (windowStart + maxChars).coerceAtMost(text.length) else text.length
        val prefix = if (windowStart > 0) "…" else ""
        val suffix = if (windowEnd < text.length) "…" else ""
        val display = prefix + text.substring(windowStart, windowEnd) + suffix
        val offset = prefix.length - windowStart

        return buildAnnotatedString {
            append(display)
            for (r in rawRanges) {
                val s = (r.first + offset).coerceIn(0, display.length)
                val e = (r.last + 1 + offset).coerceIn(0, display.length)
                if (s < e) {
                    addStyle(
                        SpanStyle(
                            background = highlightBg,
                            color = highlightFg,
                            fontWeight = FontWeight.Bold,
                        ),
                        s,
                        e,
                    )
                }
            }
        }
    }
}

class SmsSearchHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<String> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotBlank()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun add(rawQuery: String): List<String> {
        val q = rawQuery.trim()
        if (q.length < 2) return load()
        val next = (listOf(q) + load().filterNot { it.equals(q, ignoreCase = true) }).take(MAX_ITEMS)
        persist(next)
        return next
    }

    fun remove(query: String): List<String> {
        val next = load().filterNot { it == query }
        persist(next)
        return next
    }

    fun clear(): List<String> {
        persist(emptyList())
        return emptyList()
    }

    private fun persist(items: List<String>) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "alhatef_sms_search_history"
        private const val KEY_HISTORY = "queries_json"
        private const val MAX_ITEMS = 8
    }
}
