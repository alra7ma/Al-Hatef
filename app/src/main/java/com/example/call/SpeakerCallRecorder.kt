package com.example.call

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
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
    private var playbackAudioManager: AudioManager? = null
    private var playbackFocusRequest: AudioFocusRequest? = null
    private var playbackFocusListener: AudioManager.OnAudioFocusChangeListener? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingStartedAtMs = MutableStateFlow(0L)
    val recordingStartedAtMs: StateFlow<Long> = _recordingStartedAtMs.asStateFlow()

    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    private val _playbackDurationMs = MutableStateFlow(0)
    val playbackDurationMs: StateFlow<Int> = _playbackDurationMs.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _activeSourceLabel = MutableStateFlow("")
    val activeSourceLabel: StateFlow<String> = _activeSourceLabel.asStateFlow()

    private val _lastError = MutableStateFlow("")
    val lastError: StateFlow<String> = _lastError.asStateFlow()

    internal fun setLastError(msg: String) {
        _lastError.value = msg
    }

    fun hasRecordPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /**
     * Ordered list of legitimate Android [MediaRecorder.AudioSource] candidates.
     * In AUTO mode, VOICE_CALL is attempted via the standard public MediaRecorder API
     * (succeeds on devices/ROMs where the system permits it), then cleanly falls back
     * to VOICE_COMMUNICATION -> VOICE_RECOGNITION -> CAMCORDER -> MIC.
     */
    internal fun recordingSourceCandidates(preferred: String): List<Int> = when (preferred) {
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

    internal fun sourceDisplayNameAr(source: Int): String = when (source) {
        MediaRecorder.AudioSource.VOICE_CALL -> "خط المكالمة (النظام)"
        MediaRecorder.AudioSource.VOICE_COMMUNICATION -> "اتصال صوتي (مكبر/خط)"
        MediaRecorder.AudioSource.VOICE_RECOGNITION -> "تعرف صوتي (ميكروفون)"
        MediaRecorder.AudioSource.CAMCORDER -> "ميكروفون الكاميرا"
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
        if (!hasRecordPermission(context)) {
            _lastError.value = "يلزم منح صلاحية الميكروفون للتسجيل"
            return false
        }
        val appCtx = context.applicationContext
        val dir = recordingsDir(appCtx)
        val safeLabel = label.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(24).ifBlank { "call" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

        var startedRecorder: MediaRecorder? = null
        var startedFile: File? = null
        var usedSource = MediaRecorder.AudioSource.MIC
        var usedExt = "m4a"
        var lastExceptionMsg = ""

        outer@ for (source in recordingSourceCandidates(preferredSource)) {
            for (profile in CallRecordingPolicy.profilesForSource(source)) {
                val outFile = File(dir, "${safeLabel}_$stamp.${profile.extension}")
                val attempt = tryStartWithProfile(appCtx, outFile, source, profile)
                if (attempt.first != null) {
                    startedRecorder = attempt.first
                    startedFile = outFile
                    usedSource = source
                    usedExt = profile.extension
                    break@outer
                }
                lastExceptionMsg = attempt.second
                if (outFile.exists()) runCatching { outFile.delete() }
            }
        }

        val created = startedRecorder
        val createdFile = startedFile
        if (created == null || createdFile == null) {
            _lastError.value = if (lastExceptionMsg.contains("Security", ignoreCase = true)) {
                "النظام منع الوصول لمصدر صوت المكالمة"
            } else {
                "تعذر تشغيل مسجّل الصوت على هذا الجهاز — جرّب تفعيل مكبر الصوت أو تغيير المصدر"
            }
            return false
        }

        recorder = created
        activeFile = createdFile
        activeTargetFolderUri = targetFolderUri
        _lastError.value = ""
        _activeSourceLabel.value = "${sourceDisplayNameAr(usedSource)} (${usedExt.uppercase(Locale.US)})"
        _recordingStartedAtMs.value = System.currentTimeMillis()
        _isRecording.value = true
        return true
    }

    private fun tryStartWithProfile(
        appCtx: Context,
        outFile: File,
        audioSource: Int,
        profile: RecordingProfile,
    ): Pair<MediaRecorder?, String> {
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
                setOutputFormat(profile.outputFormat)
                setAudioEncoder(profile.encoder)
                runCatching { setAudioChannels(1) }
                runCatching { setAudioEncodingBitRate(profile.bitRate) }
                runCatching { setAudioSamplingRate(profile.sampleRate) }
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            Pair<MediaRecorder?, String>(r, "")
        }.getOrElse { ex ->
            runCatching { r?.reset() }
            runCatching { r?.release() }
            Pair(null, ex.javaClass.simpleName + ": " + ex.message.orEmpty())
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
        if (!ok || file == null || !file.exists() || file.length() < 64L) {
            if (file != null && file.exists()) runCatching { file.delete() }
            _lastError.value = "التسجيل قصير جداً أو لم يلتقط صوتاً"
            return null
        }

        val appCtx = context?.applicationContext
        if (appCtx != null && targetFolder.isNotBlank()) {
            val copiedUri = SafFolderHelper.copyFileToFolder(
                context = appCtx,
                treeUriString = targetFolder,
                fileName = file.name,
                mimeType = CallRecordingPolicy.mimeTypeForFileName(file.name),
                sourceFile = file,
            )
            if (copiedUri != null) {
                val displayName = file.nameWithoutExtension.replace('_', ' ')
                runCatching { file.delete() }
                _lastError.value = ""
                return SavedRecordingResult(displayName = displayName, savedToExternalFolder = true)
            }
        }
        _lastError.value = ""
        return SavedRecordingResult(
            displayName = file.nameWithoutExtension.replace('_', ' '),
            savedToExternalFolder = false,
        )
    }

    fun listRecordings(context: Context, externalFolderUri: String = ""): List<CallRecordingItem> {
        val internalItems = recordingsDir(context)
            .listFiles { f -> f.isFile && f.extension.lowercase(Locale.US) in CallRecordingPolicy.SUPPORTED_EXTENSIONS }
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
    fun togglePlayback(context: Context, item: CallRecordingItem): Boolean {
        if (_playingId.value == item.id) {
            stopPlayback()
            return true
        }
        if (item.file == null && item.contentUri == null) return false
        stopPlayback()
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(AudioManager::class.java)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val focusGranted = requestPlaybackAudioFocus(am, audioAttrs)
        if (!focusGranted) return false
        var createdPlayer: MediaPlayer? = null
        val mp = try {
            val instance = MediaPlayer()
            createdPlayer = instance
            instance.setAudioAttributes(audioAttrs)
            if (item.file != null) instance.setDataSource(item.file.absolutePath)
            else instance.setDataSource(appCtx, requireNotNull(item.contentUri))
            instance.setOnCompletionListener { stopPlayback() }
            instance.setOnErrorListener { _, _, _ ->
                stopPlayback()
                true
            }
            instance.prepare()
            applySpeed(instance, _playbackSpeed.value)
            instance.start()
            instance
        } catch (_: Throwable) {
            runCatching { createdPlayer?.release() }
            abandonPlaybackAudioFocus()
            return false
        }
        player = mp
        _playbackDurationMs.value = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(0)
        _playingId.value = item.id
        return true
    }

    private fun requestPlaybackAudioFocus(am: AudioManager?, attrs: AudioAttributes): Boolean {
        if (am == null) return true
        val listener = AudioManager.OnAudioFocusChangeListener { change ->
            if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                stopPlayback()
            }
        }
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(listener)
                .build()
            playbackFocusRequest = req
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        playbackAudioManager = am
        playbackFocusListener = listener
        if (!granted) abandonPlaybackAudioFocus()
        return granted
    }

    private fun abandonPlaybackAudioFocus() {
        val am = playbackAudioManager; val req = playbackFocusRequest; val lst = playbackFocusListener
        playbackAudioManager = null; playbackFocusRequest = null; playbackFocusListener = null
        if (am == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && req != null) {
            runCatching { am.abandonAudioFocusRequest(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(lst) }
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.0f)
        runCatching {
            val params = mp.playbackParams
            params.speed = safe
            mp.playbackParams = params
        }
    }

    @Synchronized
    fun currentPlaybackPositionMs(): Int = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0).coerceAtLeast(0)

    @Synchronized
    fun seekTo(positionMs: Int) {
        val p = player ?: return
        val max = runCatching { p.duration }.getOrDefault(0).coerceAtLeast(0)
        runCatching { p.seekTo(positionMs.coerceIn(0, max)) }
    }

    @Synchronized
    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.0f)
        _playbackSpeed.value = safe
        val p = player ?: return
        applySpeed(p, safe)
    }

    @Synchronized
    fun stopPlayback() {
        val p = player
        player = null
        _playingId.value = null
        _playbackDurationMs.value = 0
        runCatching { p?.stop() }
        runCatching { p?.release() }
        abandonPlaybackAudioFocus()
    }

    fun pruneOldRecordings(
        context: Context,
        folderUri: String,
        retentionDays: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        if (retentionDays <= 0) return 0
        val cutoffMs = nowMs - retentionDays * 86_400_000L
        val all = listRecordings(context, folderUri)
        var removed = 0
        all.filter { it.timestampMs in 1 until cutoffMs }.forEach { item ->
            if (deleteRecording(context, item)) removed++
        }
        return removed
    }

    internal fun filterRecordings(
        items: List<CallRecordingItem>,
        query: String,
        dateFilter: String,
        nowMs: Long = System.currentTimeMillis(),
    ): List<CallRecordingItem> {
        val minTime = when (dateFilter) {
            "TODAY" -> nowMs - 86_400_000L
            "WEEK" -> nowMs - 7 * 86_400_000L
            else -> 0L
        }
        val cleanQ = query.trim().lowercase()
        return items.filter { item ->
            val timeOk = minTime == 0L || item.timestampMs >= minTime
            val qOk = cleanQ.isEmpty() || item.displayName.lowercase().contains(cleanQ)
            timeOk && qOk
        }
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
        val mime = item.file?.name?.let { CallRecordingPolicy.mimeTypeForFileName(it) }
            ?: CallRecordingPolicy.mimeTypeForFileName(item.contentUri?.toString().orEmpty())
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة التسجيل").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
}
