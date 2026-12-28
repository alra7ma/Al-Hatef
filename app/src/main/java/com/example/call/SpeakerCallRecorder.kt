package com.example.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CallRecordingItem(
    val file: File,
    val displayName: String,
    val timestampMs: Long,
    val durationSec: Long,
    val sizeKb: Long,
)

object SpeakerCallRecorder {
    private const val DIR_NAME = "call_recordings"
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var player: MediaPlayer? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingStartedAtMs = MutableStateFlow(0L)
    val recordingStartedAtMs: StateFlow<Long> = _recordingStartedAtMs.asStateFlow()

    private val _playingPath = MutableStateFlow<String?>(null)
    val playingPath: StateFlow<String?> = _playingPath.asStateFlow()

    fun hasRecordPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun recordingsDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    @Synchronized
    fun startRecording(context: Context, label: String = "مكالمة"): Boolean {
        if (_isRecording.value) return true
        if (!hasRecordPermission(context)) return false
        val appCtx = context.applicationContext
        val safeLabel = label.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(24).ifBlank { "call" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(recordingsDir(appCtx), "${safeLabel}_$stamp.m4a")

        val created = runCatching {
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appCtx)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            r
        }.getOrNull() ?: run {
            if (outFile.exists()) runCatching { outFile.delete() }
            return false
        }

        recorder = created
        activeFile = outFile
        _recordingStartedAtMs.value = System.currentTimeMillis()
        _isRecording.value = true
        return true
    }

    @Synchronized
    fun stopRecording(): File? {
        val r = recorder ?: return null
        val file = activeFile
        recorder = null
        activeFile = null
        _isRecording.value = false
        _recordingStartedAtMs.value = 0L
        val ok = runCatching {
            r.stop()
            true
        }.getOrDefault(false)
        runCatching { r.reset() }
        runCatching { r.release() }
        if ((!ok || file == null || !file.exists() || file.length() < 128L)) {
            if (file != null && file.exists()) runCatching { file.delete() }
            return null
        }
        return file
    }

    fun listRecordings(context: Context): List<CallRecordingItem> {
        val dir = recordingsDir(context)
        val files = dir.listFiles { f -> f.isFile && f.extension.equals("m4a", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?: return emptyList()
        return files.map { f ->
            val durSec = readDurationSec(f)
            CallRecordingItem(
                file = f,
                displayName = f.nameWithoutExtension.replace('_', ' '),
                timestampMs = f.lastModified(),
                durationSec = durSec,
                sizeKb = (f.length() / 1024L).coerceAtLeast(1L),
            )
        }
    }

    private fun readDurationSec(file: File): Long = runCatching {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(file.absolutePath)
            val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            ms / 1000L
        } finally {
            runCatching { mmr.release() }
        }
    }.getOrDefault(0L)

    @Synchronized
    fun togglePlayback(file: File) {
        if (_playingPath.value == file.absolutePath) {
            stopPlayback()
            return
        }
        stopPlayback()
        val mp = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener { stopPlayback() }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    true
                }
                prepare()
                start()
            }
        }.getOrNull() ?: return
        player = mp
        _playingPath.value = file.absolutePath
    }

    @Synchronized
    fun stopPlayback() {
        val p = player
        player = null
        _playingPath.value = null
        runCatching { p?.stop() }
        runCatching { p?.release() }
    }

    @Synchronized
    fun deleteRecording(file: File): Boolean {
        if (_playingPath.value == file.absolutePath) stopPlayback()
        return runCatching { file.delete() }.getOrDefault(false)
    }
}
