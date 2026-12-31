package com.example.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.AlHatefApp
import com.example.util.ArabicPhoneUtils
import com.example.util.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ResolvedCallerInfo(
    val name: String = "",
    val photoUri: String? = null,
)

suspend fun resolveCallerInfo(
    context: Context,
    app: AlHatefApp?,
    rawNumber: String,
): ResolvedCallerInfo = withContext(Dispatchers.IO) {
    val cleaned = rawNumber.trim()
    val digits = ArabicPhoneUtils.digitsOnly(cleaned)
    if (digits.isEmpty()) return@withContext ResolvedCallerInfo()

    val hasContacts = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS,
    ) == PackageManager.PERMISSION_GRANTED

    if (hasContacts) {
        val candidates = buildList {
            add(cleaned)
            val normalized = ArabicPhoneUtils.normalizeNumberForMatch(cleaned)
            if (normalized.isNotBlank() && normalized != cleaned) add(normalized)
            if (digits != cleaned && digits != normalized) add(digits)
        }
        for (candidate in candidates) {
            val found = queryPhoneLookup(context, candidate)
            if (found.name.isNotBlank()) return@withContext found
        }
    }

    if (app != null) {
        val lookupSuffix = digits.takeLast(minOf(digits.length, 7))
        val localMatch = suspendRunCatching {
            app.database.dao().findLocalContactsBySuffix(lookupSuffix).firstOrNull { lc ->
                ArabicPhoneUtils.numbersMatch(lc.phoneNumber, cleaned) ||
                    (lc.secondaryNumber.isNotBlank() && ArabicPhoneUtils.numbersMatch(lc.secondaryNumber, cleaned))
            }
        }.getOrNull()
        if (localMatch != null && localMatch.displayName.isNotBlank()) {
            return@withContext ResolvedCallerInfo(
                name = localMatch.displayName.trim(),
                photoUri = localMatch.photoUri?.takeIf { it.isNotBlank() },
            )
        }
    }

    ResolvedCallerInfo()
}

private fun queryPhoneLookup(context: Context, phoneNumber: String): ResolvedCallerInfo = runCatching {
    val uri = Uri.withAppendedPath(
        ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
        Uri.encode(phoneNumber),
    )
    val projection = arrayOf(
        ContactsContract.PhoneLookup.DISPLAY_NAME,
        ContactsContract.PhoneLookup.PHOTO_URI,
        ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI,
    )
    context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
            val photoIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_URI)
            val thumbIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI)
            val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
            val photo = (if (photoIdx >= 0) cursor.getString(photoIdx) else null)?.takeIf { it.isNotBlank() }
                ?: (if (thumbIdx >= 0) cursor.getString(thumbIdx) else null)?.takeIf { it.isNotBlank() }
            if (name.isNotBlank()) return@runCatching ResolvedCallerInfo(name = name, photoUri = photo)
        }
    }
    ResolvedCallerInfo()
}.getOrDefault(ResolvedCallerInfo())
