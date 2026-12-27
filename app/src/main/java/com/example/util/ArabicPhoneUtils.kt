package com.example.util

import com.example.data.model.CountryCodeEntry
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object ArabicPhoneUtils {

    private val TASHKEEL_REGEX = Regex("[\u064B-\u065F\u0670\u0640]")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val PHONE_REGEX = Regex("(\\+?[0-9٠-٩][0-9٠-٩\\s\\-()]{5,18}[0-9٠-٩])")

    private val DATE_FORMAT_SHORT = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    }
    private val DATE_FORMAT_DAY_HEADER = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("EEEE dd/MM/yyyy", Locale.forLanguageTag("ar"))
    }
    private val DATE_FORMAT_TIME = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("hh:mm a", Locale.US)
    }

    private fun mapEasternDigit(ch: Char): Char = when (ch) {
        '٠', '۰' -> '0'
        '١', '۱' -> '1'
        '٢', '۲' -> '2'
        '٣', '۳' -> '3'
        '٤', '۴' -> '4'
        '٥', '۵' -> '5'
        '٦', '۶' -> '6'
        '٧', '۷' -> '7'
        '٨', '۸' -> '8'
        '٩', '۹' -> '9'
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

    fun cleanDialInput(raw: String, convertEastern: Boolean = true): String {
        val converted = if (convertEastern) convertEasternDigits(raw) else raw
        return converted.filter { it.isDigit() || it in charArrayOf('+', '*', '#', ',', ';') }
    }

    fun normalizeNumberForMatch(raw: String): String {
        val cleaned = convertEasternDigits(raw).filter { it.isDigit() || it == '+' }
        return if (cleaned.startsWith("00")) "+${cleaned.drop(2)}" else cleaned
    }

    fun digitsOnly(raw: String): String = convertEasternDigits(raw).filter { it.isDigit() }

    fun numbersMatch(a: String, b: String): Boolean {
        val na = digitsOnly(a)
        val nb = digitsOnly(b)
        if (na.isEmpty() || nb.isEmpty()) return false
        if (na == nb) return true
        val minSuffix = minOf(na.length, nb.length, 9)
        return minSuffix >= 7 && na.endsWith(nb.takeLast(minSuffix)) && nb.endsWith(na.takeLast(minSuffix))
    }

    fun formatLtr(text: String): String = "\u2066$text\u2069"

    fun normalizeArabicText(text: String): String = text
        .lowercase(Locale.ROOT)
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ٱ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .replace('ئ', 'ي')
        .replace('ؤ', 'و')
        .replace(TASHKEEL_REGEX, "") // strip tashkeel & tatweel
        .trim()

    fun charToT9Digit(ch: Char): Char? {
        // Exact classic Nokia 1110 / 1280 Arabic keypad layout
        return when (ch.lowercaseChar()) {
            in 'a'..'c', 'ا', 'أ', 'إ', 'آ', 'ٱ', 'ء', 'ب', 'ت', 'ث', 'ة' -> '2'
            in 'd'..'f', 'ج', 'چ', 'ح', 'خ' -> '3'
            in 'g'..'i', 'د', 'ذ', 'ر', 'ز' -> '4'
            in 'j'..'l', 'س', 'ش', 'ص' -> '5'
            in 'm'..'o', 'ض', 'ط', 'ظ' -> '6'
            in 'p'..'s', 'ع', 'غ', 'ف', 'پ', 'ڤ' -> '7'
            in 't'..'v', 'ق', 'ك', 'ل', 'گ' -> '8'
            in 'w'..'z', 'م', 'ن', 'ه', 'و', 'ؤ', 'ي', 'ى', 'ئ' -> '9'
            in '0'..'9' -> ch
            else -> null
        }
    }

    fun toT9(text: String): String = buildString {
        val cleaned = text.lowercase(Locale.ROOT).replace(TASHKEEL_REGEX, "")
        for (ch in cleaned) {
            charToT9Digit(ch)?.let { append(it) }
        }
    }

    fun initialsOf(name: String): String {
        val parts = name.trim().split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "؟"
            parts.size == 1 -> parts[0].take(1)
            else -> "${parts[0].first()}${parts[1].first()}"
        }
    }

    fun matchesQuery(query: String, name: String, number: String, extraText: String = ""): Boolean {
        val cleanQ = query.trim()
        if (cleanQ.isEmpty()) return true
        val westernQ = convertEasternDigits(cleanQ)
        val normQ = normalizeArabicText(westernQ)
        val normName = normalizeArabicText(name)
        val normExtra = normalizeArabicText(extraText)
        val qDigits = digitsOnly(westernQ)

        if (normName.contains(normQ)) return true
        if (normExtra.contains(normQ)) return true
        if (qDigits.isNotEmpty() && digitsOnly(number).contains(qDigits)) return true

        // Match initials (e.g. "ا ع" for "أحمد علي")
        val initials = normName.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }.joinToString("") { it.take(1) }
        val qNoSpaces = normQ.replace(" ", "")
        if (qNoSpaces.length in 2..4 && initials.contains(qNoSpaces)) return true

        // Arabic + English T9 matching (allows spaces/dashes/parens in typed digits)
        val isT9DigitQuery = qDigits.isNotEmpty() && westernQ.all { it.isDigit() || it.isWhitespace() || it in "-()." }
        if (isT9DigitQuery) {
            if (toT9(name).contains(qDigits) || toT9(normName).contains(qDigits)) return true
            if (extraText.isNotBlank() && (toT9(extraText).contains(qDigits) || toT9(normExtra).contains(qDigits))) return true
            val nameWordInitialsT9 = normName.split(WHITESPACE_REGEX)
                .filter { it.isNotEmpty() }
                .mapNotNull { charToT9Digit(it.first()) }
                .joinToString("")
            if (qDigits.length in 2..6 && nameWordInitialsT9.contains(qDigits)) return true
        }
        // Fuzzy match for minor Arabic/English spelling typos
        if (qNoSpaces.length >= 3 && fuzzyMatches(cleanQ, name)) return true
        return false
    }

    fun isInternationalNumber(raw: String, homeCode: String = "+20"): Boolean {
        val norm = normalizeNumberForMatch(raw)
        if (!norm.startsWith("+")) return false
        return !norm.startsWith(homeCode)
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
        if (norm.startsWith("+")) return norm
        return when {
            norm.startsWith("0") && norm.length >= 9 -> "$homeCode${norm.drop(1)}"
            else -> "$homeCode$norm"
        }
    }

    fun fuzzyMatches(query: String, target: String): Boolean {
        val q = normalizeArabicText(query)
        val t = normalizeArabicText(target)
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

    fun isValidTimeRange(range: String): Boolean {
        val parts = convertEasternDigits(range).trim().split("-")
        if (parts.size != 2) return false
        fun isValidToken(token: String): Boolean {
            val hm = token.trim().split(":")
            val h = hm.getOrNull(0)?.toIntOrNull() ?: return false
            val m = hm.getOrNull(1)?.toIntOrNull() ?: 0
            return h in 0..23 && m in 0..59
        }
        return isValidToken(parts[0]) && isValidToken(parts[1])
    }

    fun isCurrentTimeInRange(range: String, nowHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY), nowMinute: Int = Calendar.getInstance().get(Calendar.MINUTE)): Boolean {
        val parts = convertEasternDigits(range).trim().split("-")
        if (parts.size != 2) return false
        fun toMin(token: String): Int? {
            val hm = token.trim().split(":")
            val h = hm.getOrNull(0)?.toIntOrNull() ?: return null
            val m = hm.getOrNull(1)?.toIntOrNull() ?: 0
            if (h !in 0..23 || m !in 0..59) return null
            return h * 60 + m
        }
        val start = toMin(parts[0]) ?: return false
        val end = toMin(parts[1]) ?: return false
        val cur = nowHour * 60 + nowMinute
        return if (start <= end) cur in start..end else cur >= start || cur <= end
    }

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
            "COUNTRY" -> pNorm.isNotEmpty() && normalized.startsWith(pNorm)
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

    fun formatLocalTimeForOffset(offsetHours: Double): Pair<String, Boolean> {
        val totalMinutes = (offsetHours * 60).toInt()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.add(Calendar.MINUTE, totalMinutes)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val amPm = if (hour < 12) "ص" else "م"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val isNight = hour >= 23 || hour < 7
        return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm) to isNight
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0) return "0 ث"
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return when {
            h > 0 -> "${h} س ${m} د"
            m > 0 && s > 0 -> "${m} د ${s} ث"
            m > 0 -> "${m} د"
            else -> "${s} ث"
        }
    }

    fun formatTimerClock(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun formatRelativeTime(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = abs(now - timestamp)
        val min = diff / 60_000L
        val hr = diff / 3_600_000L
        val day = diff / 86_400_000L
        return when {
            min < 1 -> "الآن"
            min < 60 -> "منذ $min د"
            hr < 24 -> "منذ $hr س"
            day == 1L -> "أمس"
            day < 7 -> "منذ $day أيام"
            else -> DATE_FORMAT_SHORT.get()?.format(Date(timestamp)).orEmpty()
        }
    }

    fun formatDayHeader(timestamp: Long): String {
        val today = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timestamp }
        return when {
            today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> "اليوم"
            today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) - 1 == target.get(Calendar.DAY_OF_YEAR) -> "أمس"
            else -> DATE_FORMAT_DAY_HEADER.get()?.format(Date(timestamp)).orEmpty()
        }
    }

    fun formatExactTime(timestamp: Long): String {
        val formatted = DATE_FORMAT_TIME.get()?.format(Date(timestamp)).orEmpty()
        return formatted.replace("AM", "ص").replace("PM", "م")
    }

    fun formatDateTime(timestamp: Long): String {
        val date = DATE_FORMAT_SHORT.get()?.format(Date(timestamp)).orEmpty()
        return "$date • ${formatExactTime(timestamp)}"
    }

    fun greetingByHour(): String = ""

    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun normalizeSortLetter(name: String): String {
        val first = name.trim().firstOrNull() ?: return "#"
        return when {
            first in 'أ'..'آ' || first == 'ا' -> "أ"
            first in 'ا'..'ي' -> first.toString()
            first.isLetter() -> first.uppercaseChar().toString()
            else -> "#"
        }
    }

    val ARABIC_ALPHABET = listOf(
        "أ", "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر", "ز", "س", "ش",
        "ص", "ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ك", "ل", "م", "ن", "ه", "و", "ي", "#"
    )

    val WORLD_COUNTRIES: List<CountryCodeEntry> = listOf(
        CountryCodeEntry("+20", "مصر", "🇪🇬", 2.0, "123 / 122 / 180", "فودافون • أورنج • إي آند • WE"),
        CountryCodeEntry("+966", "السعودية", "🇸🇦", 3.0, "997 / 999 / 998", "STC • موبايلي • زين"),
        CountryCodeEntry("+971", "الإمارات", "🇦🇪", 4.0, "998 / 999 / 997", "e& • du"),
        CountryCodeEntry("+965", "الكويت", "🇰🇼", 3.0, "112", "Zain • Ooredoo • stc"),
        CountryCodeEntry("+974", "قطر", "🇶🇦", 3.0, "999", "Ooredoo • Vodafone"),
        CountryCodeEntry("+973", "البحرين", "🇧🇭", 3.0, "999", "Batelco • Zain • stc"),
        CountryCodeEntry("+968", "عُمان", "🇴🇲", 4.0, "9999", "Omantel • Ooredoo"),
        CountryCodeEntry("+962", "الأردن", "🇯🇴", 3.0, "911", "Zain • Orange • Umniah"),
        CountryCodeEntry("+961", "لبنان", "🇱🇧", 2.0, "112 / 140", "Alfa • touch"),
        CountryCodeEntry("+964", "العراق", "🇮🇶", 3.0, "104 / 122", "Zain • Asiacell • Korek"),
        CountryCodeEntry("+963", "سوريا", "🇸🇾", 3.0, "112 / 110", "Syriatel • MTN"),
        CountryCodeEntry("+970", "فلسطين", "🇵🇸", 2.0, "100 / 101", "Jawwal • Ooredoo"),
        CountryCodeEntry("+967", "اليمن", "🇾🇪", 3.0, "199", "Yemen Mobile • YOU"),
        CountryCodeEntry("+212", "المغرب", "🇲🇦", 1.0, "19 / 15", "Maroc Telecom • Orange • inwi"),
        CountryCodeEntry("+213", "الجزائر", "🇩🇿", 1.0, "17 / 14", "Mobilis • Djezzy • Ooredoo"),
        CountryCodeEntry("+216", "تونس", "🇹🇳", 1.0, "197 / 190", "Ooredoo • Orange • Tunisie Telecom"),
        CountryCodeEntry("+218", "ليبيا", "🇱🇾", 2.0, "191", "Libyana • Almadar"),
        CountryCodeEntry("+249", "السودان", "🇸🇩", 2.0, "999", "Zain • Sudani • MTN"),
        CountryCodeEntry("+222", "موريتانيا", "🇲🇷", 0.0, "117", "Mauritel • Chinguitel"),
        CountryCodeEntry("+252", "الصومال", "🇸🇴", 3.0, "888", "Hormuud"),
        CountryCodeEntry("+253", "جيبوتي", "🇩🇯", 3.0, "17", "Djibouti Telecom"),
        CountryCodeEntry("+269", "جزر القمر", "🇰🇲", 3.0, "17", "Comores Telecom"),
        CountryCodeEntry("+90", "تركيا", "🇹🇷", 3.0, "112", "Turkcell • Vodafone • TT"),
        CountryCodeEntry("+44", "بريطانيا", "🇬🇧", 0.0, "999 / 112", "EE • Vodafone • O2"),
        CountryCodeEntry("+1", "أمريكا / كندا", "🇺🇸", -5.0, "911", "AT&T • Verizon • T-Mobile"),
        CountryCodeEntry("+49", "ألمانيا", "🇩🇪", 1.0, "112", "Telekom • Vodafone • O2"),
        CountryCodeEntry("+33", "فرنسا", "🇫🇷", 1.0, "112 / 15", "Orange • SFR • Free"),
        CountryCodeEntry("+39", "إيطاليا", "🇮🇹", 1.0, "112", "TIM • Vodafone • WindTre"),
        CountryCodeEntry("+34", "إسبانيا", "🇪🇸", 1.0, "112", "Movistar • Orange • Vodafone"),
        CountryCodeEntry("+31", "هولندا", "🇳🇱", 1.0, "112", "KPN • Vodafone"),
        CountryCodeEntry("+41", "سويسرا", "🇨🇭", 1.0, "112 / 144", "Swisscom • Sunrise"),
        CountryCodeEntry("+46", "السويد", "🇸🇪", 1.0, "112", "Telia • Tele2"),
        CountryCodeEntry("+7", "روسيا", "🇷🇺", 3.0, "112", "MTS • MegaFon"),
        CountryCodeEntry("+91", "الهند", "🇮🇳", 5.5, "112", "Jio • Airtel"),
        CountryCodeEntry("+92", "باكستان", "🇵🇰", 5.0, "15 / 1122", "Jazz • Telenor"),
        CountryCodeEntry("+60", "ماليزيا", "🇲🇾", 8.0, "999", "Maxis • CelcomDigi"),
        CountryCodeEntry("+62", "إندونيسيا", "🇮🇩", 7.0, "112", "Telkomsel • Indosat"),
        CountryCodeEntry("+86", "الصين", "🇨🇳", 8.0, "110 / 120", "China Mobile • Unicom"),
        CountryCodeEntry("+81", "اليابان", "🇯🇵", 9.0, "110 / 119", "NTT Docomo • SoftBank"),
        CountryCodeEntry("+82", "كوريا الجنوبية", "🇰🇷", 9.0, "112 / 119", "SKT • KT"),
        CountryCodeEntry("+61", "أستراليا", "🇦🇺", 10.0, "000", "Telstra • Optus"),
        CountryCodeEntry("+27", "جنوب أفريقيا", "🇿🇦", 2.0, "10111", "Vodacom • MTN"),
        CountryCodeEntry("+234", "نيجيريا", "🇳🇬", 1.0, "112", "MTN • Airtel"),
        CountryCodeEntry("+55", "البرازيل", "🇧🇷", -3.0, "190 / 192", "Vivo • Claro"),
    )

    private val WORLD_COUNTRIES_BY_PREFIX_DESC: List<CountryCodeEntry> by lazy {
        WORLD_COUNTRIES.sortedByDescending { it.code.length }
    }

    val PRESET_TAGS = listOf("عائلة", "عمل", "أصدقاء", "توصيل", "بنك", "خدمة", "عميل", "مورد", "طوارئ")
}
