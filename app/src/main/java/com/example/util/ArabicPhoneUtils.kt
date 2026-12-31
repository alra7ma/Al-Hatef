package com.example.util

import com.example.data.model.CountryCodeEntry
import java.util.Calendar

object ArabicPhoneUtils {

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val PHONE_REGEX = Regex("(\\+?[0-9٠-٩۰-۹][0-9٠-٩۰-۹\\s\\-()]{5,18}[0-9٠-٩۰-۹])")

    private fun mapEasternDigit(ch: Char): Char = when (ch) {
        in '٠'..'٩' -> ('0' + (ch - '٠'))
        in '۰'..'۹' -> ('0' + (ch - '۰'))
        else -> ch
    }

    fun convertEasternDigits(input: String): String {
        var needsConversion = false
        for (i in input.indices) {
            if (mapEasternDigit(input[i]) != input[i]) {
                needsConversion = true
                break
            }
        }
        if (!needsConversion) return input
        return buildString(input.length) {
            for (ch in input) append(mapEasternDigit(ch))
        }
    }

    private fun isTashkeelOrTatweel(ch: Char): Boolean =
        ch in '\u064B'..'\u065F' || ch == '\u0670' || ch == '\u0640'

    private fun isDialChar(ch: Char): Boolean =
        ch in '0'..'9' || ch == '+' || ch == '*' || ch == '#' || ch == ',' || ch == ';'

    fun cleanDialInput(raw: String, convertEastern: Boolean = true): String {
        if (raw.isEmpty()) return raw
        var clean = true
        for (i in raw.indices) {
            val mapped = if (convertEastern) mapEasternDigit(raw[i]) else raw[i]
            if (mapped != raw[i] || !isDialChar(mapped)) {
                clean = false
                break
            }
        }
        if (clean) return raw
        return buildString(raw.length) {
            for (i in raw.indices) {
                val mapped = if (convertEastern) mapEasternDigit(raw[i]) else raw[i]
                if (isDialChar(mapped)) append(mapped)
            }
        }
    }

    fun normalizeNumberForMatch(raw: String): String {
        if (raw.isEmpty()) return raw
        val cleaned = buildString(raw.length) {
            for (i in raw.indices) {
                val ch = mapEasternDigit(raw[i])
                if (ch in '0'..'9' || ch == '+') append(ch)
            }
        }
        return if (cleaned.startsWith("00")) "+${cleaned.substring(2)}" else cleaned
    }

    fun digitsOnly(raw: String): String {
        if (raw.isEmpty()) return raw
        var allAsciiDigits = true
        for (i in raw.indices) {
            val ch = raw[i]
            if (ch !in '0'..'9') {
                allAsciiDigits = false
                break
            }
        }
        if (allAsciiDigits) return raw
        return buildString(raw.length) {
            for (i in raw.indices) {
                val ch = mapEasternDigit(raw[i])
                if (ch in '0'..'9') append(ch)
            }
        }
    }

    fun numbersMatch(a: String, b: String): Boolean {
        val na = digitsOnly(a)
        val nb = digitsOnly(b)
        if (na.isEmpty() || nb.isEmpty()) return false
        if (na == nb) return true
        val minSuffix = minOf(na.length, nb.length, 9)
        return minSuffix >= 7 && na.regionMatches(na.length - minSuffix, nb, nb.length - minSuffix, minSuffix)
    }

    /**
     * Returns true only when [raw] represents a dialable phone number, short code, or USSD code.
     * Alphanumeric SMS sender IDs (such as "VF-Cash" or "Vodafone") return false.
     */
    fun isDialableAddress(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.any { it.isLetter() }) return false
        return digitsOnly(trimmed).isNotEmpty() && cleanDialInput(trimmed).isNotEmpty()
    }

    /**
     * Returns true when [raw] can receive an SMS reply (numeric phone numbers and short codes).
     * Rejects alphanumeric sender IDs (e.g. "VF-Cash") and USSD codes (e.g. "*365*90#").
     */
    fun isSmsReplyableAddress(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.any { it.isLetter() || it == '*' || it == '#' || it == ',' || it == ';' }) return false
        return digitsOnly(trimmed).length >= 3
    }

    fun formatLtr(text: String): String = "\u2066$text\u2069"

    private fun normalizeArabicChar(ch: Char): Char = when (ch) {
        'أ', 'إ', 'آ', 'ٱ' -> 'ا'
        'ة' -> 'ه'
        'ى', 'ئ' -> 'ي'
        'ؤ' -> 'و'
        in 'A'..'Z' -> ch + 32
        else -> if (ch.isUpperCase()) ch.lowercaseChar() else ch
    }

    fun normalizeArabicText(text: String): String {
        if (text.isEmpty()) return text
        var start = 0
        var end = text.length
        while (start < end && text[start].isWhitespace()) start++
        while (end > start && text[end - 1].isWhitespace()) end--
        if (start == end) return ""
        return buildString(end - start) {
            for (i in start until end) {
                val ch = text[i]
                if (!isTashkeelOrTatweel(ch)) append(normalizeArabicChar(ch))
            }
        }
    }

    fun charToT9Digit(ch: Char): Char? {
        // True Phone Arabic T9 keypad distribution:
        // 2: ب ت ة ث | 3: ا أ آ إ ؤ ئ ء | 4: س ش ص ض | 5: د ذ ر ز | 6: ج ح خ | 7: ن ه و ي ى | 8: ف ق ك ل م | 9: ط ظ ع غ
        return when (ch.lowercaseChar()) {
            in 'a'..'c', 'ب', 'ت', 'ة', 'ث', 'پ' -> '2'
            in 'd'..'f', 'ا', 'أ', 'آ', 'إ', 'ٱ', 'ؤ', 'ئ', 'ء' -> '3'
            in 'g'..'i', 'س', 'ش', 'ص', 'ض' -> '4'
            in 'j'..'l', 'د', 'ذ', 'ر', 'ز' -> '5'
            in 'm'..'o', 'ج', 'چ', 'ح', 'خ' -> '6'
            in 'p'..'s', 'ن', 'ه', 'و', 'ي', 'ى', 'ی' -> '7'
            in 't'..'v', 'ف', 'ڤ', 'ق', 'ك', 'ک', 'گ', 'ل', 'م' -> '8'
            in 'w'..'z', 'ط', 'ظ', 'ع', 'غ' -> '9'
            in '0'..'9' -> ch
            else -> null
        }
    }

    fun toT9(text: String): String {
        if (text.isEmpty()) return text
        return buildString(text.length) {
            for (i in text.indices) {
                val ch = text[i]
                if (!isTashkeelOrTatweel(ch)) {
                    charToT9Digit(ch)?.let { append(it) }
                }
            }
        }
    }

    fun wordInitialsT9(text: String): String {
        if (text.isEmpty()) return ""
        return buildString(8) {
            var inWord = false
            for (i in text.indices) {
                val ch = text[i]
                if (ch.isWhitespace()) {
                    inWord = false
                } else if (!inWord && !isTashkeelOrTatweel(ch)) {
                    inWord = true
                    charToT9Digit(ch)?.let { append(it) }
                }
            }
        }
    }

    fun initialsOf(name: String): String {
        val parts = name.trim().split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        fun firstCp(s: String) = String(Character.toChars(s.codePointAt(0)))
        return when {
            parts.isEmpty() -> "؟"
            parts.size == 1 -> firstCp(parts[0])
            else -> "${firstCp(parts[0])}${firstCp(parts[1])}"
        }
    }

    fun matchesQuery(query: String, name: String, number: String, extraText: String = ""): Boolean {
        val cleanQ = query.trim()
        if (cleanQ.isEmpty()) return true
        val westernQ = convertEasternDigits(cleanQ)
        val normQ = normalizeArabicText(westernQ)
        if (normQ.isEmpty()) return false
        val normName = normalizeArabicText(name)
        if (normName.contains(normQ)) return true

        val normExtra = if (extraText.isNotBlank()) normalizeArabicText(extraText) else ""
        if (normExtra.isNotEmpty() && normExtra.contains(normQ)) return true

        val qDigits = digitsOnly(westernQ)
        if (qDigits.isNotEmpty() && digitsOnly(number).contains(qDigits)) return true

        // Match initials (e.g. "ا ع" for "أحمد علي") without regex split allocation
        val qNoSpaces = if (normQ.indexOf(' ') >= 0) normQ.replace(" ", "") else normQ
        if (qNoSpaces.length in 2..4) {
            val initials = buildString(8) {
                var inWord = false
                for (i in normName.indices) {
                    val ch = normName[i]
                    if (ch.isWhitespace()) inWord = false
                    else if (!inWord) { inWord = true; append(ch) }
                }
            }
            if (initials.contains(qNoSpaces)) return true
        }

        // True Phone-style Arabic + English T9 matching (allows spaces/dashes/parens & word jumps)
        val isT9DigitQuery = qDigits.isNotEmpty() && westernQ.all { it in '0'..'9' || it.isWhitespace() || it in "-()." }
        if (isT9DigitQuery) {
            val extras = if (extraText.isNotBlank()) listOf(extraText) else emptyList()
            if (TruePhoneT9.matchContactFields(name, extras, qDigits).matched) return true
            if (qDigits.length in 2..6 && wordInitialsT9(normName).contains(qDigits)) return true
        }
        // Fuzzy match for minor Arabic/English spelling typos (reusing already normalized strings)
        if (qNoSpaces.length >= 3 && fuzzyMatchesNormalized(normQ, normName)) return true
        return false
    }

    fun isInternationalNumber(raw: String, homeCode: String = "+20"): Boolean {
        val norm = normalizeNumberForMatch(raw)
        if (!norm.startsWith("+")) return false
        val normHome = normalizeNumberForMatch(homeCode).let {
            when {
                it.startsWith("+") -> it
                it.isNotEmpty() -> "+$it"
                else -> "+20"
            }
        }
        return !norm.startsWith(normHome)
    }

    fun togglePlusAnd00(raw: String): String {
        val trimmed = convertEasternDigits(raw).trim()
        return when {
            trimmed.startsWith("+") -> "00${trimmed.drop(1)}"
            trimmed.startsWith("00") -> "+${trimmed.drop(2)}"
            else -> trimmed
        }
    }

    fun looksLikePhoneNumber(text: String): String? {
        val match = PHONE_REGEX.find(text) ?: return null
        val cleaned = cleanDialInput(match.value)
        return if (digitsOnly(cleaned).length in 6..16) cleaned else null
    }

    fun extractAllPhoneNumbers(text: String): List<String> {
        return PHONE_REGEX
            .findAll(text)
            .map { cleanDialInput(it.value) }
            .filter { digitsOnly(it).length in 6..16 }
            .distinct()
            .toList()
    }

    fun applyAssistedDialing(raw: String, homeCode: String): String {
        val norm = normalizeNumberForMatch(raw)
        if (norm.isBlank()) return ""
        if (norm.startsWith("+")) return norm
        return if (norm.startsWith("0") && norm.length >= 9) "$homeCode${norm.drop(1)}" else "$homeCode$norm"
    }

    private fun fuzzyMatchesNormalized(q: String, t: String): Boolean {
        if (q.length < 3 || t.isEmpty()) return false
        var qi = 0
        var ti = 0
        var misses = 0
        while (qi < q.length && ti < t.length) {
            if (q[qi] == t[ti]) {
                qi++
                ti++
            } else {
                misses++
                ti++
                if (misses > 3) return false
            }
        }
        return qi >= q.length - 1
    }

    fun fuzzyMatches(query: String, target: String): Boolean =
        fuzzyMatchesNormalized(normalizeArabicText(query), normalizeArabicText(target))

    private fun parseTimeTokenMin(token: String): Int? {
        val hm = token.trim().split(":")
        if (hm.size !in 1..2) return null
        val h = hm[0].toIntOrNull() ?: return null
        val m = if (hm.size == 2) hm[1].toIntOrNull() ?: return null else 0
        return if (h in 0..23 && m in 0..59) h * 60 + m else null
    }

    fun isValidTimeRange(range: String): Boolean {
        val parts = convertEasternDigits(range).trim().split("-")
        return parts.size == 2 && parseTimeTokenMin(parts[0]) != null && parseTimeTokenMin(parts[1]) != null
    }

    fun isCurrentTimeInRange(range: String, nowHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY), nowMinute: Int = Calendar.getInstance().get(Calendar.MINUTE)): Boolean {
        val parts = convertEasternDigits(range).trim().split("-")
        if (parts.size != 2) return false
        val start = parseTimeTokenMin(parts[0]) ?: return false
        val end = parseTimeTokenMin(parts[1]) ?: return false
        val cur = nowHour * 60 + nowMinute
        return if (start <= end) cur in start..end else cur >= start || cur <= end
    }

    fun isOutsideBusinessHours(enabled: Boolean, startHour: Int, endHour: Int): Boolean =
        enabled && startHour != endHour &&
            !isCurrentTimeInRange("${startHour.toString().padStart(2, '0')}:00-${endHour.toString().padStart(2, '0')}:00")

    fun doesRuleSilenceCall(triggerType: String, triggerValue: String, actionType: String, isFamilyOrEmergency: Boolean): Boolean =
        (triggerType == "TIME_WINDOW" || triggerType == "TIME_RANGE") &&
            actionType.startsWith("SILENCE") &&
            !(actionType == "SILENCE_EXCEPT_FAMILY" && isFamilyOrEmergency) &&
            isCurrentTimeInRange(triggerValue)

    fun evaluateRuleMatch(pattern: String, ruleType: String, rawNumber: String): Boolean {
        val pNorm = normalizeNumberForMatch(pattern)
        val pDigits = digitsOnly(pattern)
        val normalized = normalizeNumberForMatch(rawNumber)
        val digits = digitsOnly(rawNumber)
        return when (ruleType) {
            "EXACT" -> numbersMatch(pNorm, normalized)
            "PREFIX" -> (pNorm.isNotEmpty() && normalized.startsWith(pNorm)) || (pDigits.isNotEmpty() && digits.startsWith(pDigits))
            "CONTAINS" -> pDigits.isNotEmpty() && digits.contains(pDigits)
            "ENDS_WITH" -> pDigits.isNotEmpty() && digits.endsWith(pDigits)
            "COUNTRY" -> (if (pNorm.startsWith("+")) pNorm else pDigits.removePrefix("00").let { if (it.isNotEmpty()) "+$it" else "" })
                .let { it.isNotEmpty() && normalized.startsWith(it) }
            else -> false
        }
    }

    fun maskPhoneNumber(raw: String): String {
        val clean = cleanDialInput(raw)
        if (clean.length <= 4) return clean
        val prefix = clean.take(3)
        val suffix = clean.takeLast(4)
        return "$prefix ••• ••• $suffix"
    }

    fun buildWhatsAppUrl(raw: String, message: String = ""): String {
        val d = digitsOnly(raw).let {
            when {
                it.startsWith("00") -> it.drop(2)
                it.startsWith("01") && it.length == 11 -> "2$it"
                it.startsWith("05") && it.length == 10 -> "966${it.drop(1)}"
                else -> it
            }
        }
        if (d.isBlank()) return ""
        return if (message.isNotBlank()) "https://wa.me/$d?text=${android.net.Uri.encode(message)}" else "https://wa.me/$d"
    }

    fun detectCountry(raw: String): CountryCodeEntry? {
        val norm = normalizeNumberForMatch(raw)
        val candidate = when {
            norm.startsWith("+") -> norm
            norm.startsWith("010") || norm.startsWith("011") || norm.startsWith("012") || norm.startsWith("015") -> "+20${norm.drop(1)}"
            norm.startsWith("05") && norm.length == 10 -> "+966${norm.drop(1)}"
            else -> return null
        }
        return WORLD_COUNTRIES_BY_PREFIX_DESC.firstOrNull { candidate.startsWith(it.code) }
    }

    fun detectCarrierHint(raw: String): String {
        val d = digitsOnly(raw)
        return when {
            d.startsWith("010") || d.startsWith("2010") -> "فودافون مصر"
            d.startsWith("011") || d.startsWith("2011") -> "إي آند / اتصالات مصر"
            d.startsWith("012") || d.startsWith("2012") -> "أورنج مصر"
            d.startsWith("015") || d.startsWith("2015") -> "WE مصر"
            d.startsWith("050") || d.startsWith("053") || d.startsWith("055") || d.startsWith("96650") || d.startsWith("96655") -> "STC السعودية"
            d.startsWith("054") || d.startsWith("056") || d.startsWith("96654") || d.startsWith("96656") -> "موبايلي"
            d.startsWith("058") || d.startsWith("059") || d.startsWith("96658") || d.startsWith("96659") -> "زين السعودية"
            d.startsWith("97150") || d.startsWith("97154") || d.startsWith("97156") -> "اتصالات الإمارات"
            d.startsWith("97152") || d.startsWith("97155") || d.startsWith("97158") -> "du الإمارات"
            else -> ""
        }
    }

    fun formatLocalTimeForOffset(offsetHours: Double): Pair<String, Boolean> =
        ArabicFormatUtils.formatLocalTimeForOffset(offsetHours)

    fun formatDuration(seconds: Long): String = ArabicFormatUtils.formatDuration(seconds)

    fun formatTimerClock(seconds: Long): String = ArabicFormatUtils.formatTimerClock(seconds)

    fun formatRelativeTime(timestamp: Long): String = ArabicFormatUtils.formatRelativeTime(timestamp)

    fun formatDayHeader(timestamp: Long): String = ArabicFormatUtils.formatDayHeader(timestamp)

    fun formatExactTime(timestamp: Long): String = ArabicFormatUtils.formatExactTime(timestamp)

    fun formatDateTime(timestamp: Long): String = ArabicFormatUtils.formatDateTime(timestamp)

    fun sha256(input: String): String = ArabicFormatUtils.sha256(input)

    fun normalizeSortLetter(name: String): String = ArabicFormatUtils.normalizeSortLetter(name)

    val ARABIC_ALPHABET: List<String> = ArabicFormatUtils.ARABIC_ALPHABET

    val WORLD_COUNTRIES: List<CountryCodeEntry> = WORLD_COUNTRIES_DATA
    private val WORLD_COUNTRIES_BY_PREFIX_DESC: List<CountryCodeEntry> get() = WORLD_COUNTRIES_BY_PREFIX_DESC_DATA
    val PRESET_TAGS = listOf("عائلة", "عمل", "أصدقاء", "توصيل", "بنك", "خدمة", "عميل", "مورد", "طوارئ")
}
