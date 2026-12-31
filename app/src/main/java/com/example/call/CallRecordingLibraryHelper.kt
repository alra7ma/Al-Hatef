package com.example.call

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.util.ArabicPhoneUtils
import com.example.util.SafFolderHelper
import java.io.File
import java.util.Locale

/**
 * Handles listing, filtering, sorting, pruning, formatting sizes, deleting,
 * and sharing call recordings across internal storage and SAF external folders.
 */
internal object CallRecordingLibraryHelper {
    private const val DIR_NAME = "call_recordings"

    fun recordingsDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    fun formatSizeLabel(sizeKb: Long): String {
        val safe = sizeKb.coerceAtLeast(1L)
        return if (safe >= 1024L) {
            String.format(Locale.US, "%.1f MB", safe / 1024.0)
        } else {
            "$safe KB"
        }
    }

    fun listRecordings(
        context: Context,
        externalFolderUri: String,
        includeDuration: Boolean,
    ): List<CallRecordingItem> {
        val dir = recordingsDir(context)
        val internalFiles = dir
            .listFiles { f -> f.isFile && f.extension.lowercase(Locale.US) in CallRecordingPolicy.SUPPORTED_EXTENSIONS }
            .orEmpty()
        val validInternalIds = internalFiles.map { "file:${it.absolutePath}" }.toSet()
        CallRecordingMetaStore.pruneMissingInternalIds(context, validInternalIds)

        val internalItems = internalFiles.map { f ->
            val id = "file:${f.absolutePath}"
            val modified = f.lastModified()
            val sizeBytes = f.length()
            val meta = CallRecordingMetaStore.get(context, id)
            val dur = if (includeDuration) RecordingMetadataCache.durationSec(context, id, f, null, modified, sizeBytes) else 0L
            val fallbackName = f.nameWithoutExtension.replace('_', ' ')
            CallRecordingItem(
                id = id,
                file = f,
                contentUri = null,
                displayName = meta.customTitle.ifBlank { fallbackName },
                timestampMs = modified,
                durationSec = dur,
                sizeKb = (sizeBytes / 1024L).coerceAtLeast(1L),
                isExternalFolder = false,
                extension = f.extension.lowercase(Locale.US),
                isStarred = meta.starred,
                note = meta.note,
                direction = meta.direction,
                qualityKey = meta.qualityKey,
                sourceLabel = meta.sourceLabel,
                phoneNumber = meta.phoneNumber,
            )
        }

        val externalItems = if (externalFolderUri.isNotBlank()) {
            SafFolderHelper.listAudioFiles(context, externalFolderUri).map { entry ->
                val id = "uri:${entry.uri}"
                val meta = CallRecordingMetaStore.get(context, id)
                val dur = if (includeDuration) RecordingMetadataCache.durationSec(context, id, null, entry.uri, entry.lastModifiedMs, entry.sizeBytes) else 0L
                val ext = entry.displayName.substringAfterLast('.', "m4a").lowercase(Locale.US)
                val fallbackName = entry.displayName.substringBeforeLast('.').replace('_', ' ')
                CallRecordingItem(
                    id = id,
                    file = null,
                    contentUri = entry.uri,
                    displayName = meta.customTitle.ifBlank { fallbackName },
                    timestampMs = entry.lastModifiedMs,
                    durationSec = dur,
                    sizeKb = (entry.sizeBytes / 1024L).coerceAtLeast(1L),
                    isExternalFolder = true,
                    extension = ext,
                    isStarred = meta.starred,
                    note = meta.note,
                    direction = meta.direction,
                    qualityKey = meta.qualityKey,
                    sourceLabel = meta.sourceLabel,
                    phoneNumber = meta.phoneNumber,
                )
            }
        } else emptyList()

        return (internalItems + externalItems).sortedByDescending { it.timestampMs }
    }

    fun filterRecordings(
        items: List<CallRecordingItem>,
        query: String,
        dateFilter: String,
        nowMs: Long = System.currentTimeMillis(),
        formatFilter: String = "ALL",
        starredOnly: Boolean = false,
        sortOrder: RecordingSortOrder = RecordingSortOrder.NEWEST,
    ): List<CallRecordingItem> {
        val minTime = when (dateFilter) {
            "TODAY" -> nowMs - 86_400_000L
            "WEEK" -> nowMs - 7 * 86_400_000L
            "MONTH" -> nowMs - 30 * 86_400_000L
            else -> 0L
        }
        val cleanQ = query.trim()
        val fmtKey = formatFilter.uppercase(Locale.US)
        val filtered = items.filter { item ->
            val timeOk = minTime == 0L || item.timestampMs >= minTime
            val starOk = !starredOnly || item.isStarred
            val fmtOk = fmtKey == "ALL" || CallRecordingPolicy.formatBadgeForExtension(item.extension).equals(fmtKey, ignoreCase = true)
            val extra = "${item.note} ${item.extension} ${item.sourceLabel}"
            val qOk = cleanQ.isEmpty() ||
                item.displayName.lowercase().contains(cleanQ.lowercase()) ||
                ArabicPhoneUtils.matchesQuery(cleanQ, item.displayName, item.phoneNumber, extra)
            timeOk && starOk && fmtOk && qOk
        }
        return when (sortOrder) {
            RecordingSortOrder.NEWEST -> filtered.sortedByDescending { it.timestampMs }
            RecordingSortOrder.OLDEST -> filtered.sortedBy { it.timestampMs }
            RecordingSortOrder.LONGEST -> filtered.sortedByDescending { it.durationSec }
            RecordingSortOrder.LARGEST -> filtered.sortedByDescending { it.sizeKb }
            RecordingSortOrder.NAME -> filtered.sortedBy { it.displayName.lowercase() }
        }
    }

    fun pruneOldRecordings(
        context: Context,
        folderUri: String,
        retentionDays: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        if (retentionDays <= 0) return 0
        val cutoffMs = nowMs - retentionDays * 86_400_000L
        val all = listRecordings(context, folderUri, includeDuration = false)
        var removed = 0
        // Starred / pinned recordings are strictly protected from automatic expiration
        all.filter { !it.isStarred && it.timestampMs in 1 until cutoffMs }.forEach { item ->
            if (SpeakerCallRecorder.deleteRecording(context, item)) removed++
        }
        return removed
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

    fun shareRecordings(context: Context, items: Collection<CallRecordingItem>): Boolean {
        val uris = ArrayList<Uri>()
        items.forEach { item ->
            val u = item.contentUri ?: item.file?.takeIf { it.exists() }?.let { file ->
                runCatching { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file) }.getOrNull()
            }
            if (u != null) uris.add(u)
        }
        if (uris.isEmpty()) return false
        if (uris.size == 1) return shareRecording(context, items.first())
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة ${uris.size} تسجيلات").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
}
