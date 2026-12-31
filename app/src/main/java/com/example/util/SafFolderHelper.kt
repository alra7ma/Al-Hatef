package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File

data class SafAudioEntry(
    val uri: Uri,
    val displayName: String,
    val lastModifiedMs: Long,
    val sizeBytes: Long,
)

/**
 * Zero-dependency Storage Access Framework (SAF) folder helper backed directly by
 * [DocumentsContract]. Supports user-chosen folders for call recordings and backups
 * without requesting broad storage permissions.
 */
object SafFolderHelper {

    fun takePersistableFolderPermission(context: Context, treeUri: Uri): Boolean {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        return runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
            true
        }.getOrDefault(false)
    }

    fun hasPersistedPermission(context: Context, uriString: String): Boolean {
        if (uriString.isBlank()) return false
        val target = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return runCatching {
            context.contentResolver.persistedUriPermissions.any {
                it.uri == target && it.isReadPermission && it.isWritePermission
            }
        }.getOrDefault(false)
    }

    fun folderDisplayName(uriString: String): String {
        if (uriString.isBlank()) return "المجلد الافتراضي داخل التطبيق"
        val decoded = runCatching { Uri.decode(uriString) }.getOrDefault(uriString)
        val treePart = decoded.substringAfter("/tree/", decoded).substringBefore("?")
        if (treePart.startsWith("primary:")) {
            val rel = treePart.removePrefix("primary:").trim('/')
            return if (rel.isBlank()) "الذاكرة الداخلية" else "الذاكرة الداخلية / $rel"
        }
        val colonIdx = treePart.indexOf(':')
        if (colonIdx > 0) {
            val vol = treePart.substring(0, colonIdx)
            val rel = treePart.substring(colonIdx + 1).trim('/')
            return if (rel.isBlank()) "بطاقة تخزين ($vol)" else "$vol / $rel"
        }
        return treePart.substringAfterLast('/').ifBlank { "مجلد مختار" }
    }

    fun saveTextToFolder(
        context: Context,
        treeUriString: String,
        fileName: String,
        mimeType: String,
        content: String,
    ): Uri? {
        if (fileName.isBlank() || !hasPersistedPermission(context, treeUriString)) return null
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return null
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val created = DocumentsContract.createDocument(context.contentResolver, parentUri, mimeType, fileName)
                ?: return null
            try {
                val out = context.contentResolver.openOutputStream(created, "w")
                    ?: error("تعذر فتح مجرى الكتابة")
                out.use {
                    it.write(content.toByteArray(Charsets.UTF_8))
                    it.flush()
                }
                created
            } catch (t: Throwable) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, created) }
                throw t
            }
        }.getOrNull()
    }

    fun copyFileToFolder(
        context: Context,
        treeUriString: String,
        fileName: String,
        mimeType: String,
        sourceFile: File,
    ): Uri? {
        if (fileName.isBlank() || !sourceFile.exists() || !sourceFile.canRead() || !hasPersistedPermission(context, treeUriString)) return null
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return null
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val created = DocumentsContract.createDocument(context.contentResolver, parentUri, mimeType, fileName)
                ?: return null
            try {
                val out = context.contentResolver.openOutputStream(created, "w")
                    ?: error("تعذر فتح مجرى النسخ")
                out.use { stream ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(stream)
                    }
                    stream.flush()
                }
                created
            } catch (t: Throwable) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, created) }
                throw t
            }
        }.getOrNull()
    }

    fun listAudioFiles(context: Context, treeUriString: String): List<SafAudioEntry> {
        if (!hasPersistedPermission(context, treeUriString)) return emptyList()
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return emptyList()
        val result = ArrayList<SafAudioEntry>()
        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                val idCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val modCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val sizeCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val mimeCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (c.moveToNext()) {
                    val childId = if (idCol >= 0) c.getString(idCol).orEmpty() else continue
                    val name = if (nameCol >= 0) c.getString(nameCol).orEmpty() else continue
                    val mime = if (mimeCol >= 0) c.getString(mimeCol).orEmpty() else ""
                    val isAudio = mime.startsWith("audio/", ignoreCase = true) ||
                        name.endsWith(".m4a", ignoreCase = true) ||
                        name.endsWith(".mp4", ignoreCase = true) ||
                        name.endsWith(".aac", ignoreCase = true) ||
                        name.endsWith(".amr", ignoreCase = true) ||
                        name.endsWith(".3gp", ignoreCase = true) ||
                        name.endsWith(".wav", ignoreCase = true)
                    if (!isAudio) continue
                    val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    val modified = if (modCol >= 0) c.getLong(modCol) else 0L
                    val size = if (sizeCol >= 0) c.getLong(sizeCol) else 0L
                    result.add(SafAudioEntry(itemUri, name, modified, size))
                }
            }
        }
        return result.sortedByDescending { it.lastModifiedMs }
    }

    fun deleteDocument(context: Context, docUri: Uri): Boolean = runCatching {
        DocumentsContract.deleteDocument(context.contentResolver, docUri)
    }.getOrDefault(false)
}
