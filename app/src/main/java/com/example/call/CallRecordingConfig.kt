package com.example.call

import android.media.MediaRecorder
import java.util.Locale
import kotlin.math.roundToInt

enum class RecordingFormat(
    val key: String,
    val labelAr: String,
    val shortBadge: String,
    val extension: String,
    val mimeType: String,
    val descriptionAr: String,
    val usesAudioRecordWav: Boolean = false,
) {
    M4A(
        key = "M4A",
        labelAr = "M4A (AAC)",
        shortBadge = "M4A",
        extension = "m4a",
        mimeType = "audio/mp4",
        descriptionAr = "أفضل توازن بين النقاء والحجم — يعمل على جميع الأجهزة",
    ),
    WAV(
        key = "WAV",
        labelAr = "WAV (خام PCM)",
        shortBadge = "WAV",
        extension = "wav",
        mimeType = "audio/wav",
        descriptionAr = "جودة استوديو بدون ضغط أو فقدان (حجم أكبر)",
        usesAudioRecordWav = true,
    ),
    AAC(
        key = "AAC",
        labelAr = "AAC (ADTS)",
        shortBadge = "AAC",
        extension = "aac",
        mimeType = "audio/aac",
        descriptionAr = "مضغوط عالي الوضوح ومناسب للمشاركة السريعة",
    ),
    AMR_WB(
        key = "AMR_WB",
        labelAr = "AMR-WB (صوت عريض)",
        shortBadge = "AMR+",
        extension = "amr",
        mimeType = "audio/amr-wb",
        descriptionAr = "مخصص للصوت البشري بوضوح ممتاز وحجم صغير جداً",
    ),
    AMR_NB(
        key = "AMR_NB",
        labelAr = "AMR-NB (اقتصادي)",
        shortBadge = "AMR",
        extension = "amr",
        mimeType = "audio/amr",
        descriptionAr = "أصغر حجم ممكن — مثالي للتخزين الطويل",
    ),
    THREE_GP(
        key = "THREE_GP",
        labelAr = "3GP (متوافق)",
        shortBadge = "3GP",
        extension = "3gp",
        mimeType = "audio/3gpp",
        descriptionAr = "توافق أقصى مع الهواتف القديمة وتطبيقات المراسلة",
    );

    companion object {
        val VALID_KEYS: Set<String> = entries.map { it.key }.toSet()

        fun fromKey(key: String): RecordingFormat =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: M4A
    }
}

enum class RecordingQuality(
    val key: String,
    val labelAr: String,
    val subtitleAr: String,
) {
    LOW(
        key = "LOW",
        labelAr = "اقتصادية",
        subtitleAr = "حجم ملف صغير جداً",
    ),
    MEDIUM(
        key = "MEDIUM",
        labelAr = "متوازنة",
        subtitleAr = "مناسبة للاستخدام اليومي",
    ),
    HIGH(
        key = "HIGH",
        labelAr = "عالية",
        subtitleAr = "وضوح ممتاز للصوتين",
    ),
    ULTRA(
        key = "ULTRA",
        labelAr = "فائقة",
        subtitleAr = "أعلى نقاء متاح على الجهاز",
    );

    companion object {
        val VALID_KEYS: Set<String> = entries.map { it.key }.toSet()

        fun fromKey(key: String): RecordingQuality =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: HIGH
    }
}

enum class RecordingFilenamePattern(
    val key: String,
    val labelAr: String,
    val exampleAr: String,
) {
    NAME_DATE(
        key = "NAME_DATE",
        labelAr = "الاسم ثم التاريخ",
        exampleAr = "أحمد_20261231_1420",
    ),
    DATE_NAME(
        key = "DATE_NAME",
        labelAr = "التاريخ ثم الاسم",
        exampleAr = "20261231_1420_أحمد",
    ),
    NUMBER_DATE(
        key = "NUMBER_DATE",
        labelAr = "الرقم ثم التاريخ",
        exampleAr = "01001234567_20261231_1420",
    );

    companion object {
        val VALID_KEYS: Set<String> = entries.map { it.key }.toSet()

        fun fromKey(key: String): RecordingFilenamePattern =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NAME_DATE
    }
}

enum class RecordingSortOrder(
    val key: String,
    val labelAr: String,
) {
    NEWEST("NEWEST", "الأحدث"),
    OLDEST("OLDEST", "الأقدم"),
    LONGEST("LONGEST", "الأطول مدة"),
    LARGEST("LARGEST", "الأكبر حجماً"),
    NAME("NAME", "الاسم (أ-ي)");

    companion object {
        fun fromKey(key: String): RecordingSortOrder =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NEWEST
    }
}

data class RecordingEstimate(
    val sampleRateHz: Int,
    val bitRateBps: Int,
    val channels: Int,
    val mbPerMinute: Double,
    val labelAr: String,
)

internal object RecordingFormatCatalog {

    fun profileFor(
        format: RecordingFormat,
        quality: RecordingQuality,
        channels: Int,
    ): RecordingProfile {
        val ch = if (format.supportsStereo()) channels.coerceIn(1, 2) else 1
        val chBoost = if (ch == 2) 2 else 1
        return when (format) {
            RecordingFormat.M4A -> when (quality) {
                RecordingQuality.LOW -> RecordingProfile(MediaRecorder.OutputFormat.MPEG_4, MediaRecorder.AudioEncoder.AAC, 16_000, 32_000 * chBoost, "m4a", "audio/mp4", ch, format.key, quality.key)
                RecordingQuality.MEDIUM -> RecordingProfile(MediaRecorder.OutputFormat.MPEG_4, MediaRecorder.AudioEncoder.AAC, 24_000, 64_000 * chBoost, "m4a", "audio/mp4", ch, format.key, quality.key)
                RecordingQuality.HIGH -> RecordingProfile(MediaRecorder.OutputFormat.MPEG_4, MediaRecorder.AudioEncoder.AAC, 44_100, 128_000 * chBoost, "m4a", "audio/mp4", ch, format.key, quality.key)
                RecordingQuality.ULTRA -> RecordingProfile(MediaRecorder.OutputFormat.MPEG_4, MediaRecorder.AudioEncoder.AAC, 48_000, 192_000 * chBoost, "m4a", "audio/mp4", ch, format.key, quality.key)
            }
            RecordingFormat.AAC -> when (quality) {
                RecordingQuality.LOW -> RecordingProfile(MediaRecorder.OutputFormat.AAC_ADTS, MediaRecorder.AudioEncoder.AAC, 16_000, 32_000 * chBoost, "aac", "audio/aac", ch, format.key, quality.key)
                RecordingQuality.MEDIUM -> RecordingProfile(MediaRecorder.OutputFormat.AAC_ADTS, MediaRecorder.AudioEncoder.AAC, 24_000, 64_000 * chBoost, "aac", "audio/aac", ch, format.key, quality.key)
                RecordingQuality.HIGH -> RecordingProfile(MediaRecorder.OutputFormat.AAC_ADTS, MediaRecorder.AudioEncoder.AAC, 44_100, 128_000 * chBoost, "aac", "audio/aac", ch, format.key, quality.key)
                RecordingQuality.ULTRA -> RecordingProfile(MediaRecorder.OutputFormat.AAC_ADTS, MediaRecorder.AudioEncoder.AAC, 48_000, 192_000 * chBoost, "aac", "audio/aac", ch, format.key, quality.key)
            }
            RecordingFormat.WAV -> when (quality) {
                RecordingQuality.LOW -> RecordingProfile(0, 0, 8_000, 8_000 * 16 * ch, "wav", "audio/wav", ch, format.key, quality.key)
                RecordingQuality.MEDIUM -> RecordingProfile(0, 0, 16_000, 16_000 * 16 * ch, "wav", "audio/wav", ch, format.key, quality.key)
                RecordingQuality.HIGH -> RecordingProfile(0, 0, 44_100, 44_100 * 16 * ch, "wav", "audio/wav", ch, format.key, quality.key)
                RecordingQuality.ULTRA -> RecordingProfile(0, 0, 48_000, 48_000 * 16 * ch, "wav", "audio/wav", ch, format.key, quality.key)
            }
            RecordingFormat.AMR_WB -> when (quality) {
                RecordingQuality.LOW -> RecordingProfile(MediaRecorder.OutputFormat.AMR_WB, MediaRecorder.AudioEncoder.AMR_WB, 16_000, 12_650, "amr", "audio/amr-wb", 1, format.key, quality.key)
                RecordingQuality.MEDIUM -> RecordingProfile(MediaRecorder.OutputFormat.AMR_WB, MediaRecorder.AudioEncoder.AMR_WB, 16_000, 15_850, "amr", "audio/amr-wb", 1, format.key, quality.key)
                RecordingQuality.HIGH -> RecordingProfile(MediaRecorder.OutputFormat.AMR_WB, MediaRecorder.AudioEncoder.AMR_WB, 16_000, 19_850, "amr", "audio/amr-wb", 1, format.key, quality.key)
                RecordingQuality.ULTRA -> RecordingProfile(MediaRecorder.OutputFormat.AMR_WB, MediaRecorder.AudioEncoder.AMR_WB, 16_000, 23_850, "amr", "audio/amr-wb", 1, format.key, quality.key)
            }
            RecordingFormat.AMR_NB -> when (quality) {
                RecordingQuality.LOW -> RecordingProfile(MediaRecorder.OutputFormat.AMR_NB, MediaRecorder.AudioEncoder.AMR_NB, 8_000, 4_750, "amr", "audio/amr", 1, format.key, quality.key)
                RecordingQuality.MEDIUM -> RecordingProfile(MediaRecorder.OutputFormat.AMR_NB, MediaRecorder.AudioEncoder.AMR_NB, 8_000, 7_400, "amr", "audio/amr", 1, format.key, quality.key)
                RecordingQuality.HIGH -> RecordingProfile(MediaRecorder.OutputFormat.AMR_NB, MediaRecorder.AudioEncoder.AMR_NB, 8_000, 10_200, "amr", "audio/amr", 1, format.key, quality.key)
                RecordingQuality.ULTRA -> RecordingProfile(MediaRecorder.OutputFormat.AMR_NB, MediaRecorder.AudioEncoder.AMR_NB, 8_000, 12_200, "amr", "audio/amr", 1, format.key, quality.key)
            }
            RecordingFormat.THREE_GP -> when (quality) {
                RecordingQuality.LOW -> RecordingProfile(MediaRecorder.OutputFormat.THREE_GPP, MediaRecorder.AudioEncoder.AMR_NB, 8_000, 7_950, "3gp", "audio/3gpp", 1, format.key, quality.key)
                RecordingQuality.MEDIUM -> RecordingProfile(MediaRecorder.OutputFormat.THREE_GPP, MediaRecorder.AudioEncoder.AMR_NB, 8_000, 12_200, "3gp", "audio/3gpp", 1, format.key, quality.key)
                RecordingQuality.HIGH -> RecordingProfile(MediaRecorder.OutputFormat.THREE_GPP, MediaRecorder.AudioEncoder.AMR_WB, 16_000, 15_850, "3gp", "audio/3gpp", 1, format.key, quality.key)
                RecordingQuality.ULTRA -> RecordingProfile(MediaRecorder.OutputFormat.THREE_GPP, MediaRecorder.AudioEncoder.AMR_WB, 16_000, 23_850, "3gp", "audio/3gpp", 1, format.key, quality.key)
            }
        }
    }

    fun RecordingFormat.supportsStereo(): Boolean =
        this == RecordingFormat.M4A || this == RecordingFormat.AAC || this == RecordingFormat.WAV

    fun estimate(formatKey: String, qualityKey: String, channels: Int): RecordingEstimate {
        val format = RecordingFormat.fromKey(formatKey)
        val quality = RecordingQuality.fromKey(qualityKey)
        val p = profileFor(format, quality, channels)
        val bytesPerMin = (p.bitRate / 8.0) * 60.0
        val mbPerMin = bytesPerMin / (1024.0 * 1024.0)
        val khz = if (p.sampleRate % 1000 == 0) {
            "${p.sampleRate / 1000} kHz"
        } else {
            String.format(Locale.US, "%.1f kHz", p.sampleRate / 1000.0)
        }
        val kbps = (p.bitRate / 1000.0).roundToInt()
        val sizeStr = if (mbPerMin < 1.0) {
            "${(mbPerMin * 1024.0).roundToInt()} KB/د"
        } else {
            String.format(Locale.US, "%.1f MB/د", mbPerMin)
        }
        return RecordingEstimate(
            sampleRateHz = p.sampleRate,
            bitRateBps = p.bitRate,
            channels = p.channels,
            mbPerMinute = mbPerMin,
            labelAr = "$khz • $kbps kbps • ~$sizeStr",
        )
    }

    fun candidateProfiles(
        formatKey: String,
        qualityKey: String,
        channels: Int,
        source: Int,
    ): List<RecordingProfile> {
        val chosenFormat = RecordingFormat.fromKey(formatKey)
        val chosenQuality = RecordingQuality.fromKey(qualityKey)
        val out = mutableListOf<RecordingProfile>()

        // 1) Exact chosen format + quality + channel
        out.add(profileFor(chosenFormat, chosenQuality, channels))
        // 2) If stereo was chosen, also try mono for devices that only support mono input
        if (channels > 1 && chosenFormat.supportsStereo()) {
            out.add(profileFor(chosenFormat, chosenQuality, 1))
        }
        // 3) Step down quality within the same format if codec rejects high sample rate/bitrate
        val fallbackQualities = listOf(RecordingQuality.MEDIUM, RecordingQuality.LOW)
        fallbackQualities.filter { it != chosenQuality }.forEach { q ->
            out.add(profileFor(chosenFormat, q, 1))
        }
        // 4) Format-specific container fallbacks (e.g., AMR_WB raw -> 3GP container)
        if (chosenFormat == RecordingFormat.AMR_WB) {
            out.add(RecordingProfile(MediaRecorder.OutputFormat.THREE_GPP, MediaRecorder.AudioEncoder.AMR_WB, 16_000, 15_850, "3gp", "audio/3gpp", 1, "THREE_GP", chosenQuality.key))
        }
        // 5) Final guaranteed universal fallbacks from existing policy
        out.addAll(CallRecordingPolicy.profilesForSource(source))

        return out.distinctBy { Triple(it.extension, it.sampleRate, Triple(it.encoder, it.bitRate, it.channels)) }
    }
}
