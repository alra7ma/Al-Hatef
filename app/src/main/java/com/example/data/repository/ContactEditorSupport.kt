package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import java.io.ByteArrayOutputStream

internal object ContactEditorSupport {

    private val exactReadOnlyAccountTypes = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.viber.voip",
        "com.facebook.orca",
        "com.snapchat.android",
        "com.imo.android.imoim",
        "im.thebot.messenger",
        "org.thoughtcrime.securesms",
        "com.skype.raider",
        "com.google.android.apps.tachyon",
        "com.linkedin.android",
        "com.twitter.android",
        "com.android.sim",
        "com.android.usim",
        "com.android.sdn",
        "vnd.sec.contact.sim",
        "vnd.sec.contact.sim2",
        "com.mediatek.sim",
        "com.qualcomm.sim",
        "com.vivo.sim",
    )

    private val simAccountTokenRegex = Regex("(^|[._-])(sim|sim1|sim2|usim|sdn|adn)([._-]|$)")

    fun isReadOnlyAccountType(accountType: String?): Boolean {
        val normalized = accountType?.trim()?.lowercase().orEmpty()
        if (normalized.isEmpty()) return false
        return normalized in exactReadOnlyAccountTypes || simAccountTokenRegex.containsMatchIn(normalized)
    }

    fun looksReadOnlyError(error: Throwable): Boolean {
        val msg = error.message?.lowercase().orEmpty()
        return msg.contains("read-only") ||
            msg.contains("read only") ||
            msg.contains("readonly") ||
            msg.contains("cannot modify") ||
            msg.contains("not allowed to edit") ||
            msg.contains("write restricted")
    }

    fun decodeScaledJpegBytes(context: Context, uri: Uri, maxDim: Int = 512): ByteArray? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return@runCatching null
        val scale = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
        val finalBmp = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true,
            ).also { if (it !== decoded) decoded.recycle() }
        } else decoded
        try {
            ByteArrayOutputStream().use { out ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
                out.toByteArray()
            }
        } finally {
            finalBmp.recycle()
        }
    }.getOrNull()

    fun upsertOptionalField(
        ops: MutableList<android.content.ContentProviderOperation>,
        rawId: Long,
        existingId: Long?,
        mimeType: String,
        shouldKeep: Boolean,
        values: Map<String, Any>,
    ) {
        if (!shouldKeep) {
            if (existingId != null) {
                ops += android.content.ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                    .withSelection("${ContactsContract.Data._ID} = ?", arrayOf(existingId.toString()))
                    .build()
            }
            return
        }
        val builder = if (existingId != null) {
            android.content.ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                .withSelection("${ContactsContract.Data._ID} = ?", arrayOf(existingId.toString()))
        } else {
            android.content.ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                .withValue(ContactsContract.Data.MIMETYPE, mimeType)
        }
        values.forEach { (k, v) -> builder.withValue(k, v) }
        ops += builder.build()
    }

    fun buildSystemEditContactIntent(context: Context, contactId: Long): Intent? {
        if (contactId <= 0L) return null
        val contentUri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
        val lookupUri = runCatching {
            ContactsContract.Contacts.getLookupUri(context.contentResolver, contentUri)
        }.getOrNull() ?: contentUri
        return Intent(Intent.ACTION_EDIT, lookupUri).apply {
            setDataAndType(lookupUri, ContactsContract.Contacts.CONTENT_ITEM_TYPE)
            putExtra("finishActivityOnSaveCompleted", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
