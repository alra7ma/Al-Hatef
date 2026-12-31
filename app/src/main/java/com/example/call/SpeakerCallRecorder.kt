package com.example.call

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.util.SafFolderHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CallRecordingItem(
    val id: String,
    val file: File? = null,
    val contentUri: Uri? = null,
    val displayName: String,
    val timestampMs: Long,
    val durationSec: Long,
    val sizeKb: Long,
    val isExternalFolder: Boolean = false,
)

data class SavedRecordingResult(
    val displayName: String,
    val savedToExternalFolder: Boolean,
)

object SpeakerCallRecorder {
    private const val DIR_NAME = "call_recordings"
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var activeTargetFolderUri: String = ""
    private var player: MediaPlayer? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingStartedAtMs = MutableStateFlow(0L)
    val recordingStartedAtMs: StateFlow<Long> = _recordingStartedAtMs.asStateFlow()

    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    private val _activeSourceLabel = MutableStateFlow("")
    val activeSourceLabel: StateFlow<String> = _activeSourceLabel.asStateFlow()

    fun hasRecordPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /**
     * Ordered list of legitimate Android [MediaRecorder.AudioSource] candidates.
     * In AUTO mode, VOICE_CALL is attempted only via the standard public MediaRecorder API
     * (succeeds only on devices/ROMs where the system permits it), then cleanly falls back
     * to VOICE_COMMUNICATION -> VOICE_RECOGNITION -> MIC.
     */
    internal fun recordingSourceCandidates(preferred: String): List<Int> = when (preferred) {
        "VOICE_COMMUNICATION" -> listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        "VOICE_RECOGNITION" -> listOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        "MIC" -> listOf(MediaRecorder.AudioSource.MIC)
        else -> listOf(
            MediaRecorder.AudioSource.VOICE_CALL,
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
    }

    internal fun sourceDisplayNameAr(source: Int): String = when (source) {
        MediaRecorder.AudioSource.VOICE_CALL -> "خط المكالمة (النظام)"
        MediaRecorder.AudioSource.VOICE_COMMUNICATION -> "اتصال صوتي (VoIP/مكبر)"
        MediaRecorder.AudioSource.VOICE_RECOGNITION -> "تعرف صوتي (ميكروفون)"
        else -> "الميكروفون"
    }

    private fun recordingsDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    @Synchronized
    fun startRecording(
        context: Context,
        label: String = "مكالمة",
        preferredSource: String = "AUTO",
        targetFolderUri: String = "",
    ): Boolean {
        if (_isRecording.value) return true
        if (!hasRecordPermission(context)) return false
        val appCtx = context.applicationContext
        val safeLabel = label.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(24).ifBlank { "call" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(recordingsDir(appCtx), "${safeLabel}_$stamp.m4a")

        var startedRecorder: MediaRecorder? = null
        var usedSource = MediaRecorder.AudioSource.MIC
        for (source in recordingSourceCandidates(preferredSource)) {
            val attempt = tryStartWithSource(appCtx, outFile, source)
            if (attempt != null) {
                startedRecorder = attempt
                usedSource = source
                break
            }
            if (outFile.exists()) runCatching { outFile.delete() }
        }

        val created = startedRecorder ?: return false
        recorder = created
        activeFile = outFile
        activeTargetFolderUri = targetFolderUri
        _activeSourceLabel.value = sourceDisplayNameAr(usedSource)
        _recordingStartedAtMs.value = System.currentTimeMillis()
        _isRecording.value = true
        return true
    }

    private fun tryStartWithSource(appCtx: Context, outFile: File, audioSource: Int): MediaRecorder? {
        var r: MediaRecorder? = null
        return runCatching {
            val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appCtx)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r = instance
            instance.apply {
                setAudioSource(audioSource)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            r
        }.getOrElse {
            runCatching { r?.reset() }
            runCatching { r?.release() }
            null
        }
    }

    @Synchronized
    fun stopRecording(context: Context? = null): SavedRecordingResult? {
        val r = recorder ?: return null
        val file = activeFile
        val targetFolder = activeTargetFolderUri
        recorder = null
        activeFile = null
        activeTargetFolderUri = ""
        _isRecording.value = false
        _recordingStartedAtMs.value = 0L
        _activeSourceLabel.value = ""
        val ok = runCatching {
            r.stop()
            true
        }.getOrDefault(false)
        runCatching { r.reset() }
        runCatching { r.release() }
        if (!ok || file == null || !file.exists() || file.length() < 128L) {
            if (file != null && file.exists()) runCatching { file.delete() }
            return null
        }

        val appCtx = context?.applicationContext
        if (appCtx != null && targetFolder.isNotBlank()) {
            val copiedUri = SafFolderHelper.copyFileToFolder(
                context = appCtx,
                treeUriString = targetFolder,
                fileName = file.name,
                mimeType = "audio/mp4",
                sourceFile = file,
            )
            if (copiedUri != null) {
                val displayName = file.nameWithoutExtension.replace('_', ' ')
                runCatching { file.delete() }
                return SavedRecordingResult(displayName = displayName, savedToExternalFolder = true)
            }
        }
        return SavedRecordingResult(
            displayName = file.nameWithoutExtension.replace('_', ' '),
            savedToExternalFolder = false,
        )
    }

    fun listRecordings(context: Context, externalFolderUri: String = ""): List<CallRecordingItem> {
        val internalItems = recordingsDir(context)
            .listFiles { f -> f.isFile && f.extension.equals("m4a", ignoreCase = true) }
            .orEmpty()
            .map { f ->
                CallRecordingItem(
                    id = "file:${f.absolutePath}",
                    file = f,
                    contentUri = null,
                    displayName = f.nameWithoutExtension.replace('_', ' '),
                    timestampMs = f.lastModified(),
                    durationSec = readDurationSec(context, file = f, uri = null),
                    sizeKb = (f.length() / 1024L).coerceAtLeast(1L),
                    isExternalFolder = false,
                )
            }

        val externalItems = if (externalFolderUri.isNotBlank()) {
            SafFolderHelper.listAudioFiles(context, externalFolderUri).map { entry ->
                CallRecordingItem(
                    id = "uri:${entry.uri}",
                    file = null,
                    contentUri = entry.uri,
                    displayName = entry.displayName.substringBeforeLast('.').replace('_', ' '),
                    timestampMs = entry.lastModifiedMs,
                    durationSec = readDurationSec(context, file = null, uri = entry.uri),
                    sizeKb = (entry.sizeBytes / 1024L).coerceAtLeast(1L),
                    isExternalFolder = true,
                )
            }
        } else emptyList()

        return (internalItems + externalItems).sortedByDescending { it.timestampMs }
    }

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

    @Synchronized
    fun togglePlayback(context: Context, item: CallRecordingItem) {
        if (_playingId.value == item.id) {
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
                when {
                    item.file != null -> setDataSource(item.file.absolutePath)
                    item.contentUri != null -> setDataSource(context, item.contentUri)
                    else -> return
                }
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
        _playingId.value = item.id
    }

    @Synchronized
    fun stopPlayback() {
        val p = player
        player = null
        _playingId.value = null
        runCatching { p?.stop() }
        runCatching { p?.release() }
    }

    @Synchronized
    fun deleteRecording(context: Context, item: CallRecordingItem): Boolean {
        if (_playingId.value == item.id) stopPlayback()
        return when {
            item.file != null -> runCatching { item.file.delete() }.getOrDefault(false)
            item.contentUri != null -> SafFolderHelper.deleteDocument(context, item.contentUri)
            else -> false
        }
    }

    fun shareRecording(context: Context, item: CallRecordingItem): Boolean {
        val uri = item.contentUri ?: item.file?.takeIf { it.exists() }?.let { file ->
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        } ?: return false
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة التسجيل").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
}
