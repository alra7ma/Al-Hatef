package com.example.util

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

internal object ArabicFormatUtils {

    private fun fmtLocal(pattern: String, locale: Locale): ThreadLocal<SimpleDateFormat> =
        object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue() = SimpleDateFormat(pattern, locale)
        }

    private val DATE_FORMAT_SHORT = fmtLocal("dd/MM/yyyy", Locale.US)
    private val DATE_FORMAT_DAY_HEADER = fmtLocal("EEEE dd/MM/yyyy", Locale.forLanguageTag("ar"))
    private val DATE_FORMAT_TIME = fmtLocal("hh:mm a", Locale.US)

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
        return if (h > 0) String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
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
        val cal = Calendar.getInstance()
        val todayYear = cal.get(Calendar.YEAR)
        val todayDay = cal.get(Calendar.DAY_OF_YEAR)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yestYear = cal.get(Calendar.YEAR)
        val yestDay = cal.get(Calendar.DAY_OF_YEAR)
        cal.timeInMillis = timestamp
        val targetYear = cal.get(Calendar.YEAR)
        val targetDay = cal.get(Calendar.DAY_OF_YEAR)
        return when {
            todayYear == targetYear && todayDay == targetDay -> "اليوم"
            yestYear == targetYear && yestDay == targetDay -> "أمس"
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

    fun sha256(input: String): String {
        val hex = "0123456789abcdef"
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = hex[v ushr 4]
            out[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(out)
    }

    fun normalizeSortLetter(name: String): String {
        val first = name.trim().firstOrNull() ?: return "#"
        return when {
            first == 'أ' || first == 'إ' || first == 'آ' || first == 'ٱ' || first == 'ا' -> "أ"
            first in 'ب'..'ي' -> first.toString()
            first.isLetter() -> first.uppercaseChar().toString()
            else -> "#"
        }
    }

    val ARABIC_ALPHABET = listOf(
        "أ", "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر", "ز", "س", "ش",
        "ص", "ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ك", "ل", "م", "ن", "ه", "و", "ي", "#",
    )
}
