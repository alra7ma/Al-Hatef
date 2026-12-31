package com.example.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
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
    val extension: String = "m4a",
    val isStarred: Boolean = false,
    val note: String = "",
    val direction: String = "",
    val qualityKey: String = "",
    val sourceLabel: String = "",
    val phoneNumber: String = "",
)

data class SavedRecordingResult(
    val displayName: String,
    val savedToExternalFolder: Boolean,
    val extension: String = "m4a",
    val usedFallback: Boolean = false,
)

/**
 * Facade for call recording capture (MediaRecorder multi-format + genuine AudioRecord WAV),
 * pause/resume, live amplitude polling, and delegation to [RecordingPlaybackController]
 * and [CallRecordingLibraryHelper].
 */
object SpeakerCallRecorder {
    private const val MIN_FREE_RECORDING_BYTES = 2L * 1024L * 1024L
    private val STAMP_FORMAT = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    }

    private var recorder: MediaRecorder? = null
    private var wavRecorder: WavAudioRecorder? = null
    private var activeFile: File? = null
    private var activeTargetFolderUri: String = ""
    private var activeMetaDraft = CallRecordingMeta()
    private var activeUsedFallback = false
    private var activeExtension = "m4a"
    private var pausedAtMs = 0L
    private var accumulatedPausedMs = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isRecordingPaused = MutableStateFlow(false)
    val isRecordingPaused: StateFlow<Boolean> = _isRecordingPaused.asStateFlow()

    private val _recordingStartedAtMs = MutableStateFlow(0L)
    val recordingStartedAtMs: StateFlow<Long> = _recordingStartedAtMs.asStateFlow()

    private val _activeSourceLabel = MutableStateFlow("")
    val activeSourceLabel: StateFlow<String> = _activeSourceLabel.asStateFlow()

    private val _activeFormatLabel = MutableStateFlow("")
    val activeFormatLabel: StateFlow<String> = _activeFormatLabel.asStateFlow()

    private val _lastError = MutableStateFlow("")
    val lastError: StateFlow<String> = _lastError.asStateFlow()

    val playingId: StateFlow<String?> get() = RecordingPlaybackController.playingId
    val isPlaybackPaused: StateFlow<Boolean> get() = RecordingPlaybackController.isPaused
    val playbackDurationMs: StateFlow<Int> get() = RecordingPlaybackController.playbackDurationMs
    val playbackSpeed: StateFlow<Float> get() = RecordingPlaybackController.playbackSpeed

    internal fun setLastError(msg: String) {
        _lastError.value = msg
    }

    fun clearLastError() {
        _lastError.value = ""
    }

    fun hasRecordPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    internal fun recordingSourceCandidates(preferred: String): List<Int> =
        RecordingMetadataCache.recordingSourceCandidates(preferred)

    internal fun sourceDisplayNameAr(source: Int): String =
        RecordingMetadataCache.sourceDisplayNameAr(source)

    fun pollLiveAmplitude(): Float {
        if (!_isRecording.value || _isRecordingPaused.value) return 0f
        wavRecorder?.let { return it.currentAmplitude }
        val r = recorder ?: return 0f
        return runCatching { (r.maxAmplitude / 22_000f).coerceIn(0f, 1f) }.getOrDefault(0f)
    }

    fun currentRecordingElapsedSec(): Long {
        if (!_isRecording.value || _recordingStartedAtMs.value <= 0L) return 0L
        val now = if (_isRecordingPaused.value && pausedAtMs > 0L) pausedAtMs else System.currentTimeMillis()
        val effectiveMs = (now - _recordingStartedAtMs.value - accumulatedPausedMs).coerceAtLeast(0L)
        return effectiveMs / 1000L
    }

    private fun uniqueOutputFile(dir: File, baseName: String, ext: String): File {
        val candidate = File(dir, "$baseName.$ext")
        if (!candidate.exists()) return candidate
        for (i in 1..99) {
            val numbered = File(dir, "${baseName}_$i.$ext")
            if (!numbered.exists()) return numbered
        }
        return File(dir, "${baseName}_${System.currentTimeMillis()}.$ext")
    }

    @Synchronized
    fun startRecording(
        context: Context,
        label: String = "مكالمة",
        preferredSource: String = "AUTO",
        targetFolderUri: String = "",
        preferredFormat: String = "M4A",
        preferredQuality: String = "HIGH",
        preferredChannels: Int = 1,
        filenamePattern: String = "NAME_DATE",
        phoneNumber: String = "",
        direction: String = "MANUAL",
    ): Boolean {
        if (_isRecording.value) return true
        stopPlayback()
        if (!hasRecordPermission(context)) {
            _lastError.value = "يلزم منح صلاحية الميكروفون للتسجيل"
            return false
        }
        val appCtx = context.applicationContext
        val dir = CallRecordingLibraryHelper.recordingsDir(appCtx)
        if (dir.usableSpace in 1L until MIN_FREE_RECORDING_BYTES) {
            _lastError.value = "مساحة التخزين غير كافية لبدء التسجيل"
            return false
        }
        val stamp = (STAMP_FORMAT.get() ?: SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)).format(Date())
        val baseName = CallRecordingPolicy.buildBaseFileName(filenamePattern, label, phoneNumber, stamp)
        val requestedFormat = RecordingFormat.fromKey(preferredFormat)

        var startedRecorder: MediaRecorder? = null
        var startedWav: WavAudioRecorder? = null
        var startedFile: File? = null
        var usedSource = MediaRecorder.AudioSource.MIC
        var usedProfile: RecordingProfile? = null
        var lastExceptionMsg = ""
        var usedFallback = false

        outer@ for ((srcIdx, source) in recordingSourceCandidates(preferredSource).withIndex()) {
            val profiles = RecordingFormatCatalog.candidateProfiles(preferredFormat, preferredQuality, preferredChannels, source)
            for ((profIdx, profile) in profiles.withIndex()) {
                val outFile = uniqueOutputFile(dir, baseName, profile.extension)
                if (profile.extension == "wav") {
                    val wav = WavAudioRecorder(outFile, source, profile.sampleRate, profile.channels)
                    val err = wav.start()
                    if (err == null) {
                        startedWav = wav; startedFile = outFile; usedSource = source; usedProfile = profile
                        usedFallback = srcIdx > 0 || profIdx > 0
                        break@outer
                    }
                    lastExceptionMsg = err
                    if (outFile.exists()) runCatching { outFile.delete() }
                } else {
                    val attempt = tryStartWithProfile(appCtx, outFile, source, profile)
                    if (attempt.first != null) {
                        startedRecorder = attempt.first; startedFile = outFile; usedSource = source; usedProfile = profile
                        usedFallback = srcIdx > 0 || profIdx > 0 || !profile.formatKey.equals(requestedFormat.key, ignoreCase = true)
                        break@outer
                    }
                    lastExceptionMsg = attempt.second
                    if (outFile.exists()) runCatching { outFile.delete() }
                }
            }
        }

        val createdFile = startedFile
        val chosenProfile = usedProfile
        if ((startedRecorder == null && startedWav == null) || createdFile == null || chosenProfile == null) {
            _lastError.value = if (lastExceptionMsg.contains("Security", ignoreCase = true)) {
                "النظام منع الوصول لمصدر صوت المكالمة"
            } else {
                "تعذر تشغيل مسجّل الصوت على هذا الجهاز — جرّب تفعيل مكبر الصوت أو تغيير المصدر أو الصيغة"
            }
            return false
        }

        recorder = startedRecorder
        wavRecorder = startedWav
        activeFile = createdFile
        activeTargetFolderUri = targetFolderUri
        activeUsedFallback = usedFallback
        activeExtension = chosenProfile.extension
        val sourceAr = sourceDisplayNameAr(usedSource)
        val qAr = RecordingQuality.fromKey(chosenProfile.qualityKey).labelAr
        activeMetaDraft = CallRecordingMeta(
            direction = direction,
            qualityKey = chosenProfile.qualityKey,
            sourceLabel = sourceAr,
            phoneNumber = phoneNumber,
        )
        pausedAtMs = 0L
        accumulatedPausedMs = 0L
        _isRecordingPaused.value = false
        _lastError.value = ""
        _activeSourceLabel.value = "$sourceAr (${chosenProfile.extension.uppercase(Locale.US)})"
        _activeFormatLabel.value = "${CallRecordingPolicy.formatBadgeForExtension(chosenProfile.extension)} • $qAr"
        _recordingStartedAtMs.value = System.currentTimeMillis()
        _isRecording.value = true
        return true
    }

    @Synchronized
    fun togglePauseRecording(): Boolean {
        if (!_isRecording.value) return false
        val targetPause = !_isRecordingPaused.value
        val wav = wavRecorder
        val ok = if (wav != null) {
            wav.setPaused(targetPause)
        } else {
            val r = recorder ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching { if (targetPause) r.pause() else r.resume(); true }.getOrDefault(false)
            } else false
        }
        if (ok) {
            if (targetPause) pausedAtMs = System.currentTimeMillis()
            else if (pausedAtMs > 0L) {
                accumulatedPausedMs += (System.currentTimeMillis() - pausedAtMs).coerceAtLeast(0L)
                pausedAtMs = 0L
            }
            _isRecordingPaused.value = targetPause
        }
        return ok
    }

    private fun tryStartWithProfile(
        appCtx: Context,
        outFile: File,
        audioSource: Int,
        profile: RecordingProfile,
    ): Pair<MediaRecorder?, String> {
        var r: MediaRecorder? = null
        return runCatching {
            val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(appCtx)
            else @Suppress("DEPRECATION") MediaRecorder()
            r = instance
            instance.apply {
                setAudioSource(audioSource)
                setOutputFormat(profile.outputFormat)
                setAudioEncoder(profile.encoder)
                runCatching { setAudioChannels(profile.channels.coerceIn(1, 2)) }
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
        val r = recorder
        val wav = wavRecorder
        if (r == null && wav == null) return null
        val file = activeFile
        val targetFolder = activeTargetFolderUri
        val metaDraft = activeMetaDraft
        val usedFallback = activeUsedFallback
        val ext = activeExtension
        recorder = null; wavRecorder = null; activeFile = null; activeTargetFolderUri = ""
        activeMetaDraft = CallRecordingMeta(); activeUsedFallback = false
        pausedAtMs = 0L; accumulatedPausedMs = 0L
        _isRecording.value = false; _isRecordingPaused.value = false
        _recordingStartedAtMs.value = 0L; _activeSourceLabel.value = ""; _activeFormatLabel.value = ""

        val ok = if (wav != null) {
            runCatching { wav.stop() }.getOrDefault(false)
        } else {
            val stopped = runCatching { r?.stop(); true }.getOrDefault(false)
            runCatching { r?.reset() }
            runCatching { r?.release() }
            stopped
        }

        if (!ok || file == null || !file.exists() || file.length() < 64L) {
            if (file != null && file.exists()) runCatching { file.delete() }
            _lastError.value = "التسجيل قصير جداً أو لم يلتقط صوتاً"
            return null
        }

        val appCtx = context?.applicationContext
        val displayName = file.nameWithoutExtension.replace('_', ' ')
        if (appCtx != null && targetFolder.isNotBlank()) {
            val copiedUri = SafFolderHelper.copyFileToFolder(
                context = appCtx,
                treeUriString = targetFolder,
                fileName = file.name,
                mimeType = CallRecordingPolicy.mimeTypeForFileName(file.name),
                sourceFile = file,
            )
            if (copiedUri != null) {
                CallRecordingMetaStore.update(appCtx, "uri:$copiedUri") { metaDraft }
                runCatching { file.delete() }
                _lastError.value = ""
                return SavedRecordingResult(displayName, savedToExternalFolder = true, extension = ext, usedFallback = usedFallback)
            }
            CallRecordingMetaStore.update(appCtx, "file:${file.absolutePath}") { metaDraft }
            _lastError.value = "تعذر الحفظ في المجلد الخارجي — حُفظ التسجيل داخل التطبيق"
            return SavedRecordingResult(displayName, savedToExternalFolder = false, extension = ext, usedFallback = usedFallback)
        }
        if (appCtx != null) CallRecordingMetaStore.update(appCtx, "file:${file.absolutePath}") { metaDraft }
        _lastError.value = ""
        return SavedRecordingResult(displayName, savedToExternalFolder = false, extension = ext, usedFallback = usedFallback)
    }

    fun listRecordings(context: Context, externalFolderUri: String = ""): List<CallRecordingItem> =
        CallRecordingLibraryHelper.listRecordings(context, externalFolderUri, includeDuration = true)

    fun togglePlayback(context: Context, item: CallRecordingItem): Boolean =
        RecordingPlaybackController.togglePlayback(context, item)

    fun pauseOrResumePlayback(): Boolean = RecordingPlaybackController.pauseOrResumePlayback()
    fun currentPlaybackPositionMs(): Int = RecordingPlaybackController.currentPlaybackPositionMs()
    fun seekTo(positionMs: Int) = RecordingPlaybackController.seekTo(positionMs)
    fun skipByMs(deltaMs: Int): Int = RecordingPlaybackController.skipByMs(deltaMs)
    fun setPlaybackSpeed(speed: Float) = RecordingPlaybackController.setPlaybackSpeed(speed)
    fun stopPlayback() = RecordingPlaybackController.stopPlayback()

    fun toggleStarred(context: Context, item: CallRecordingItem): Boolean {
        val next = !CallRecordingMetaStore.isStarred(context, item.id)
        CallRecordingMetaStore.update(context, item.id) { it.copy(starred = next) }
        return next
    }

    fun updateTitleAndNote(context: Context, item: CallRecordingItem, newTitle: String, newNote: String) {
        CallRecordingMetaStore.update(context, item.id) { it.copy(customTitle = newTitle.trim(), note = newNote.trim()) }
    }

    fun pruneOldRecordings(context: Context, folderUri: String, retentionDays: Int, nowMs: Long = System.currentTimeMillis()): Int =
        CallRecordingLibraryHelper.pruneOldRecordings(context, folderUri, retentionDays, nowMs)

    internal fun filterRecordings(
        items: List<CallRecordingItem>,
        query: String,
        dateFilter: String,
        nowMs: Long = System.currentTimeMillis(),
        formatFilter: String = "ALL",
        starredOnly: Boolean = false,
        sortOrder: RecordingSortOrder = RecordingSortOrder.NEWEST,
    ): List<CallRecordingItem> = CallRecordingLibraryHelper.filterRecordings(items, query, dateFilter, nowMs, formatFilter, starredOnly, sortOrder)

    @Synchronized
    fun deleteRecording(context: Context, item: CallRecordingItem): Boolean {
        if (playingId.value == item.id) stopPlayback()
        val ok = when {
            item.file != null -> runCatching { item.file.delete() }.getOrDefault(false)
            item.contentUri != null -> SafFolderHelper.deleteDocument(context, item.contentUri)
            else -> false
        }
        if (ok) CallRecordingMetaStore.remove(context, item.id)
        return ok
    }

    fun deleteRecordings(context: Context, items: Collection<CallRecordingItem>): Int =
        items.count { deleteRecording(context, it) }

    fun shareRecording(context: Context, item: CallRecordingItem): Boolean =
        CallRecordingLibraryHelper.shareRecording(context, item)

    fun shareRecordings(context: Context, items: Collection<CallRecordingItem>): Boolean =
        CallRecordingLibraryHelper.shareRecordings(context, items)
}
