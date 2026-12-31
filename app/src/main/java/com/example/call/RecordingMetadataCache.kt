package com.example.call

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight in-memory duration cache keyed by recording id + lastModified + sizeBytes
 * so refreshing recordings lists never re-runs MediaMetadataRetriever IPC on unchanged files.
 */
internal object RecordingMetadataCache {
    private data class CacheKey(val id: String, val timestampMs: Long, val sizeBytes: Long)

    private const val MAX_ENTRIES = 512
    private val cache = ConcurrentHashMap<CacheKey, Long>()

    fun recordingSourceCandidates(preferred: String): List<Int> = when (preferred) {
        "VOICE_CALL" -> listOf(
            MediaRecorder.AudioSource.VOICE_CALL,
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.CAMCORDER,
            MediaRecorder.AudioSource.MIC,
        )
        "VOICE_COMMUNICATION" -> listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.CAMCORDER,
            MediaRecorder.AudioSource.MIC,
        )
        "VOICE_RECOGNITION" -> listOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.CAMCORDER,
            MediaRecorder.AudioSource.MIC,
        )
        "MIC" -> listOf(
            MediaRecorder.AudioSource.MIC,
            MediaRecorder.AudioSource.CAMCORDER,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
        )
        else -> listOf(
            MediaRecorder.AudioSource.VOICE_CALL,
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.CAMCORDER,
            MediaRecorder.AudioSource.MIC,
        )
    }

    fun sourceDisplayNameAr(source: Int): String = when (source) {
        MediaRecorder.AudioSource.VOICE_CALL -> "خط المكالمة (النظام)"
        MediaRecorder.AudioSource.VOICE_COMMUNICATION -> "اتصال صوتي (مكبر/خط)"
        MediaRecorder.AudioSource.VOICE_RECOGNITION -> "تعرف صوتي (ميكروفون)"
        MediaRecorder.AudioSource.CAMCORDER -> "ميكروفون الكاميرا"
        else -> "الميكروفون"
    }

    fun durationSec(context: Context, id: String, file: File?, uri: Uri?, timestampMs: Long, sizeBytes: Long): Long {
        val key = CacheKey(id, timestampMs, sizeBytes)
        cache[key]?.let { return it }
        val computed = readDurationSec(context, file, uri)
        if (cache.size >= MAX_ENTRIES) {
            cache.keys.take(MAX_ENTRIES / 4).forEach { cache.remove(it) }
        }
        cache[key] = computed
        return computed
    }

    fun clear() = cache.clear()

    private fun readDurationSec(context: Context, file: File?, uri: Uri?): Long = runCatching {
        val mmr = MediaMetadataRetriever()
        try {
            if (file != null) mmr.setDataSource(file.absolutePath)
            else if (uri != null) mmr.setDataSource(context, uri)
            else return 0L
            val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            ms / 1000L
        } finally {
            runCatching { mmr.release() }
        }
    }.getOrDefault(0L)
}
