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
        subtitleAr = "يبدأ التسجيل تلقائياً لجميع المكالمات الواردة والصادرة عند الرد",
    ),
    ONLY_LISTED(
        key = "ONLY_LISTED",
        labelAr = "أرقام معينة فقط",
        subtitleAr = "يسجّل تلقائياً للأرقام المضافة في قائمة التسجيل فقط",
    ),
    ALL_EXCEPT(
        key = "ALL_EXCEPT",
        labelAr = "الكل ما عدا أرقام معينة",
        subtitleAr = "يسجّل تلقائياً جميع المكالمات باستثناء الأرقام المستثناة",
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
        ),
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.THREE_GPP,
            encoder = MediaRecorder.AudioEncoder.AMR_NB,
            sampleRate = 8_000,
            bitRate = 12_200,
            extension = "3gp",
            mimeType = "audio/3gpp",
        ),
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.MPEG_4,
            encoder = MediaRecorder.AudioEncoder.AAC,
            sampleRate = 44_100,
            bitRate = 96_000,
            extension = "m4a",
            mimeType = "audio/mp4",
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
        ),
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.MPEG_4,
            encoder = MediaRecorder.AudioEncoder.AAC,
            sampleRate = 16_000,
            bitRate = 64_000,
            extension = "m4a",
            mimeType = "audio/mp4",
        ),
        RecordingProfile(
            outputFormat = MediaRecorder.OutputFormat.THREE_GPP,
            encoder = MediaRecorder.AudioEncoder.AMR_NB,
            sampleRate = 8_000,
            bitRate = 12_200,
            extension = "3gp",
            mimeType = "audio/3gpp",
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

    fun addNumber(raw: String, number: String): String {
        val clean = number.trim()
        if (ArabicPhoneUtils.digitsOnly(clean).isEmpty()) return raw
        val existing = parseNumberList(raw)
        if (existing.any { ArabicPhoneUtils.numbersMatch(it, clean) }) return serializeNumberList(existing)
        return serializeNumberList(existing + clean)
    }

    fun removeNumber(raw: String, number: String): String {
        val filtered = parseNumberList(raw).filterNot { ArabicPhoneUtils.numbersMatch(it, number) }
        return serializeNumberList(filtered)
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
}
