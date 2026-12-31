package com.example.call

import android.media.MediaRecorder
import com.example.util.ArabicPhoneUtils

enum class AutoRecordMode(
    val key: String,
    val labelAr: String,
    val subtitleAr: String,
) {
    OFF(
        key = "OFF",
        labelAr = "يدوي فقط (إيقاف التلقائي)",
        subtitleAr = "يسجّل فقط عند الضغط على زر التسجيل أثناء المكالمة",
    ),
    ALL(
        key = "ALL",
        labelAr = "كل الأرقام تلقائياً",
        subtitleAr = "يبدأ التسجيل تلقائياً لجميع المكالمات حسب الاتجاه المحدد",
    ),
    ONLY_LISTED(
        key = "ONLY_LISTED",
        labelAr = "جهات اتصال محددة فقط",
        subtitleAr = "يسجّل تلقائياً للأرقام المضافة في قائمة «التسجيل فقط» دون غيرها",
    ),
    ALL_EXCEPT(
        key = "ALL_EXCEPT",
        labelAr = "الكل ما عدا المستثنين",
        subtitleAr = "يسجّل تلقائياً جميع المكالمات باستثناء قائمة «المستثنين من التسجيل»",
    );

    companion object {
        fun fromKey(key: String): AutoRecordMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OFF
    }
}

internal data class RecordingProfile(
    val outputFormat: Int,
    val encoder: Int,
    val sampleRate: Int,
    val bitRate: Int,
    val extension: String,
    val mimeType: String,
    val channels: Int = 1,
    val formatKey: String = "M4A",
    val qualityKey: String = "MEDIUM",
)

internal object CallRecordingPolicy {
    private val VOICE_PROFILES = listOf(
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.MPEG_4,
            encoder = MediaRecorder.AudioEncoder.AAC,
            sampleRate = 16_000,
            bitRate = 64_000,
            extension = "m4a",
            mimeType = "audio/mp4",
            channels = 1,
            formatKey = "M4A",
            qualityKey = "MEDIUM",
        ),
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.THREE_GPP,
            encoder = MediaRecorder.AudioEncoder.AMR_NB,
            sampleRate = 8_000,
            bitRate = 12_200,
            extension = "3gp",
            mimeType = "audio/3gpp",
            channels = 1,
            formatKey = "THREE_GP",
            qualityKey = "MEDIUM",
        ),
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.MPEG_4,
            encoder = MediaRecorder.AudioEncoder.AAC,
            sampleRate = 44_100,
            bitRate = 96_000,
            extension = "m4a",
            mimeType = "audio/mp4",
            channels = 1,
            formatKey = "M4A",
            qualityKey = "HIGH",
        ),
    )

    private val MIC_PROFILES = listOf(
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.MPEG_4,
            encoder = MediaRecorder.AudioEncoder.AAC,
            sampleRate = 44_100,
            bitRate = 96_000,
            extension = "m4a",
            mimeType = "audio/mp4",
            channels = 1,
            formatKey = "M4A",
            qualityKey = "HIGH",
        ),
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.MPEG_4,
            encoder = MediaRecorder.AudioEncoder.AAC,
            sampleRate = 16_000,
            bitRate = 64_000,
            extension = "m4a",
            mimeType = "audio/mp4",
            channels = 1,
            formatKey = "M4A",
            qualityKey = "MEDIUM",
        ),
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.THREE_GPP,
            encoder = MediaRecorder.AudioEncoder.AMR_NB,
            sampleRate = 8_000,
            bitRate = 12_200,
            extension = "3gp",
            mimeType = "audio/3gpp",
            channels = 1,
            formatKey = "THREE_GP",
            qualityKey = "MEDIUM",
        ),
    )

    val SUPPORTED_EXTENSIONS = setOf("m4a", "mp4", "3gp", "amr", "aac", "wav")

    fun profilesForSource(source: Int): List<RecordingProfile> = when (source) {
        MediaRecorder.AudioSource.MIC,
        MediaRecorder.AudioSource.CAMCORDER -> MIC_PROFILES
        else -> VOICE_PROFILES
    }

    fun mimeTypeForFileName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "3gp" -> "audio/3gpp"
        "amr" -> "audio/amr"
        "aac" -> "audio/aac"
        "wav" -> "audio/wav"
        else -> "audio/mp4"
    }

    fun formatBadgeForExtension(ext: String): String = when (ext.lowercase()) {
        "m4a", "mp4" -> "M4A"
        "wav" -> "WAV"
        "aac" -> "AAC"
        "amr" -> "AMR"
        "3gp" -> "3GP"
        else -> ext.uppercase().ifBlank { "AUDIO" }
    }

    fun parseNumberList(raw: String): List<String> = raw
        .split('\n', ',', ';')
        .map { it.trim() }
        .filter { ArabicPhoneUtils.digitsOnly(it).isNotEmpty() }
        .distinctBy { ArabicPhoneUtils.digitsOnly(it).takeLast(9) }

    fun serializeNumberList(items: List<String>): String = items
        .map { it.trim() }
        .filter { ArabicPhoneUtils.digitsOnly(it).isNotEmpty() }
        .distinctBy { ArabicPhoneUtils.digitsOnly(it).takeLast(9) }
        .joinToString("\n")

    fun isNumberInList(raw: String, number: String): Boolean {
        val clean = number.trim()
        if (ArabicPhoneUtils.digitsOnly(clean).isEmpty()) return false
        return parseNumberList(raw).any { ArabicPhoneUtils.numbersMatch(it, clean) }
    }

    fun addNumber(raw: String, number: String): String {
        val clean = number.trim()
        if (ArabicPhoneUtils.digitsOnly(clean).isEmpty()) return raw
        val existing = parseNumberList(raw)
        if (existing.any { ArabicPhoneUtils.numbersMatch(it, clean) }) return serializeNumberList(existing)
        return serializeNumberList(existing + clean)
    }

    fun addNumbers(raw: String, numbers: Collection<String>): String {
        var current = parseNumberList(raw)
        numbers.forEach { n ->
            val clean = n.trim()
            if (ArabicPhoneUtils.digitsOnly(clean).isNotEmpty() &&
                current.none { ArabicPhoneUtils.numbersMatch(it, clean) }
            ) {
                current = current + clean
            }
        }
        return serializeNumberList(current)
    }

    fun removeNumber(raw: String, number: String): String {
        val filtered = parseNumberList(raw).filterNot { ArabicPhoneUtils.numbersMatch(it, number) }
        return serializeNumberList(filtered)
    }

    fun removeNumbers(raw: String, numbers: Collection<String>): String {
        val valid = numbers.map { it.trim() }.filter { ArabicPhoneUtils.digitsOnly(it).isNotEmpty() }
        if (valid.isEmpty()) return raw
        val filtered = parseNumberList(raw).filterNot { existing ->
            valid.any { ArabicPhoneUtils.numbersMatch(existing, it) }
        }
        return serializeNumberList(filtered)
    }

    /**
     * Atomically updates the target list (include or exclude) while removing any
     * overlapping numbers from the opposite list so a contact is never both
     * "record only" and "never record" at the same time.
     */
    fun applyBatchSelection(
        targetRaw: String,
        oppositeRaw: String,
        selectedNumbers: Collection<String>,
        addMode: Boolean = false,
    ): Pair<String, String> {
        val cleanSelected = selectedNumbers
            .map { it.trim() }
            .filter { ArabicPhoneUtils.digitsOnly(it).isNotEmpty() }
            .distinctBy { ArabicPhoneUtils.digitsOnly(it).takeLast(9) }
        val nextTarget = if (addMode) {
            addNumbers(targetRaw, cleanSelected)
        } else {
            serializeNumberList(cleanSelected)
        }
        val nextOpposite = removeNumbers(oppositeRaw, cleanSelected)
        return nextTarget to nextOpposite
    }

    fun moveNumberBetweenLists(
        sourceRaw: String,
        destinationRaw: String,
        number: String,
    ): Pair<String, String> {
        return removeNumber(sourceRaw, number) to addNumber(destinationRaw, number)
    }

    fun shouldAutoRecord(
        number: String,
        modeKey: String,
        includeRaw: String,
        excludeRaw: String,
    ): Boolean {
        val mode = AutoRecordMode.fromKey(modeKey)
        val cleanNum = number.trim()
        val hasDigits = ArabicPhoneUtils.digitsOnly(cleanNum).isNotEmpty()
        return when (mode) {
            AutoRecordMode.OFF -> false
            AutoRecordMode.ALL -> true
            AutoRecordMode.ONLY_LISTED -> hasDigits && parseNumberList(includeRaw).any {
                ArabicPhoneUtils.numbersMatch(it, cleanNum)
            }
            AutoRecordMode.ALL_EXCEPT -> !hasDigits || parseNumberList(excludeRaw).none {
                ArabicPhoneUtils.numbersMatch(it, cleanNum)
            }
        }
    }

    fun shouldAutoRecordForCall(
        number: String,
        isIncoming: Boolean,
        modeKey: String,
        includeRaw: String,
        excludeRaw: String,
        recordIncoming: Boolean = true,
        recordOutgoing: Boolean = true,
    ): Boolean {
        if (isIncoming && !recordIncoming) return false
        if (!isIncoming && !recordOutgoing) return false
        return shouldAutoRecord(number, modeKey, includeRaw, excludeRaw)
    }

    fun buildBaseFileName(
        patternKey: String,
        label: String,
        phoneNumber: String,
        stamp: String,
    ): String {
        val safeRegex = Regex("[^\\p{L}\\p{N}_-]")
        val safeLabel = label.replace(safeRegex, "_").trim('_').take(24).ifBlank { "call" }
        val safeNumber = ArabicPhoneUtils.digitsOnly(phoneNumber).take(18).ifBlank { safeLabel }
        return when (RecordingFilenamePattern.fromKey(patternKey)) {
            RecordingFilenamePattern.DATE_NAME -> "${stamp}_$safeLabel"
            RecordingFilenamePattern.NUMBER_DATE -> "${safeNumber}_$stamp"
            RecordingFilenamePattern.NAME_DATE -> "${safeLabel}_$stamp"
        }
    }
}
