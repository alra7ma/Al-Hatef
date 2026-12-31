package com.example.data.repository

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.data.model.ContactEntry
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class EditablePhoneItem(
    val number: String,
    val type: Int = ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
    val labelAr: String = "موبايل",
)

data class ContactEditDraft(
    val displayName: String,
    val phones: List<EditablePhoneItem>,
    val email: String = "",
    val organization: String = "",
    val jobTitle: String = "",
    val address: String = "",
    val birthday: String = "",
    val notes: String = "",
    val tag: String = "",
    val photoUri: String? = null,
    val photoChanged: Boolean = false,
)

data class LoadedSystemContactDetails(
    val draft: ContactEditDraft,
    val accountName: String = "",
    val isReadOnly: Boolean = false,
)

sealed interface ContactEditResult {
    data object Success : ContactEditResult
    data object PermissionMissing : ContactEditResult
    data object ReadOnlyAccount : ContactEditResult
    data object InvalidInput : ContactEditResult
    data object Failed : ContactEditResult
}

object ContactEditorHelper {

    private val readOnlyAccountTypes = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.viber.voip",
        "com.facebook.orca",
    )

    private val phoneTypeOrder = listOf(
        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
        ContactsContract.CommonDataKinds.Phone.TYPE_HOME,
        ContactsContract.CommonDataKinds.Phone.TYPE_WORK,
        ContactsContract.CommonDataKinds.Phone.TYPE_OTHER,
    )

    fun phoneTypeLabelAr(type: Int): String = when (type) {
        ContactsContract.CommonDataKinds.Phone.TYPE_HOME -> "منزل"
        ContactsContract.CommonDataKinds.Phone.TYPE_WORK -> "عمل"
        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE -> "موبايل"
        else -> "أخرى"
    }

    fun phoneTypeFromLabelAr(label: String): Int = when (label.trim()) {
        "منزل" -> ContactsContract.CommonDataKinds.Phone.TYPE_HOME
        "عمل" -> ContactsContract.CommonDataKinds.Phone.TYPE_WORK
        "أخرى", "بديل" -> ContactsContract.CommonDataKinds.Phone.TYPE_OTHER
        else -> ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
    }

    fun nextPhoneType(current: Int): Int {
        val idx = phoneTypeOrder.indexOf(current)
        return if (idx == -1) phoneTypeOrder.first() else phoneTypeOrder[(idx + 1) % phoneTypeOrder.size]
    }

    fun isReadOnlyAccountType(accountType: String?): Boolean {
        val normalized = accountType?.trim()?.lowercase().orEmpty()
        return normalized.isNotEmpty() && normalized in readOnlyAccountTypes
    }

    fun normalizePhoneDrafts(rawPhones: List<EditablePhoneItem>): List<EditablePhoneItem> {
        val result = mutableListOf<EditablePhoneItem>()
        for (item in rawPhones) {
            val cleaned = ArabicPhoneUtils.cleanDialInput(item.number)
            if (cleaned.isBlank()) continue
            if (result.none { ArabicPhoneUtils.numbersMatch(it.number, cleaned) }) {
                result += item.copy(
                    number = cleaned,
                    labelAr = phoneTypeLabelAr(item.type),
                )
            }
        }
        return result
    }

    fun draftFromContactEntry(contact: ContactEntry): ContactEditDraft {
        val phones = if (contact.numbers.isNotEmpty()) {
            contact.numbers.map {
                val type = phoneTypeFromLabelAr(it.typeLabel)
                EditablePhoneItem(it.number, type, phoneTypeLabelAr(type))
            }
        } else {
            listOf(EditablePhoneItem(contact.primaryNumber))
        }
        return ContactEditDraft(
            displayName = contact.displayName,
            phones = phones,
            email = contact.email,
            organization = contact.organization,
            jobTitle = contact.jobTitle,
            address = contact.address,
            birthday = contact.birthday,
            notes = contact.notes,
            tag = contact.customTag,
            photoUri = contact.photoUri,
        )
    }

    private data class RawAccountCandidate(
        val rawContactId: Long,
        val accountType: String?,
        val accountName: String?,
        val isReadOnly: Boolean,
    )

    private fun queryRawContacts(context: Context, contactId: Long): List<RawAccountCandidate> {
        val list = mutableListOf<RawAccountCandidate>()
        val projection = arrayOf(
            ContactsContract.RawContacts._ID,
            ContactsContract.RawContacts.ACCOUNT_TYPE,
            ContactsContract.RawContacts.ACCOUNT_NAME,
            ContactsContract.RawContacts.RAW_CONTACT_IS_READ_ONLY,
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.RawContacts.CONTENT_URI,
                projection,
                "${ContactsContract.RawContacts.CONTACT_ID} = ? AND ${ContactsContract.RawContacts.DELETED} = 0",
                arrayOf(contactId.toString()),
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(ContactsContract.RawContacts._ID)
                val typeCol = cursor.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_TYPE)
                val nameCol = cursor.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_NAME)
                val roCol = cursor.getColumnIndex(ContactsContract.RawContacts.RAW_CONTACT_IS_READ_ONLY)
                while (cursor.moveToNext()) {
                    val accType = if (typeCol >= 0) cursor.getString(typeCol) else null
                    val accName = if (nameCol >= 0) cursor.getString(nameCol) else null
                    val roFlag = if (roCol >= 0) cursor.getInt(roCol) == 1 else false
                    list += RawAccountCandidate(
                        rawContactId = cursor.getLong(idCol),
                        accountType = accType,
                        accountName = accName,
                        isReadOnly = roFlag || isReadOnlyAccountType(accType),
                    )
                }
            }
        }
        return list
    }

    private fun pickWritableRawContact(candidates: List<RawAccountCandidate>): RawAccountCandidate? =
        candidates.firstOrNull { !it.isReadOnly && it.accountType.isNullOrBlank() }
            ?: candidates.firstOrNull { !it.isReadOnly }

    suspend fun loadSystemContactDetails(
        context: Context,
        fallback: ContactEntry,
    ): LoadedSystemContactDetails = withContext(Dispatchers.IO) {
        val base = draftFromContactEntry(fallback)
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext LoadedSystemContactDetails(base)
        }
        val rawCandidates = queryRawContacts(context, fallback.id)
        val writable = pickWritableRawContact(rawCandidates)
        val isReadOnly = rawCandidates.isNotEmpty() && writable == null
        val accName = (writable ?: rawCandidates.firstOrNull())?.accountName.orEmpty()

        var displayName = base.displayName
        val loadedPhones = mutableListOf<EditablePhoneItem>()
        var email = base.email
        var org = base.organization
        var title = base.jobTitle
        var address = base.address
        var birthday = base.birthday
        var note = base.notes

        runCatching {
            val projection = arrayOf(
                ContactsContract.Data.MIMETYPE,
                ContactsContract.Data.DATA1,
                ContactsContract.Data.DATA2,
                ContactsContract.Data.DATA4,
            )
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                "${ContactsContract.Data.CONTACT_ID} = ?",
                arrayOf(fallback.id.toString()),
                null,
            )?.use { cursor ->
                val mimeCol = cursor.getColumnIndexOrThrow(ContactsContract.Data.MIMETYPE)
                val d1Col = cursor.getColumnIndex(ContactsContract.Data.DATA1)
                val d2Col = cursor.getColumnIndex(ContactsContract.Data.DATA2)
                val d4Col = cursor.getColumnIndex(ContactsContract.Data.DATA4)
                while (cursor.moveToNext()) {
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val d1 = if (d1Col >= 0) cursor.getString(d1Col).orEmpty() else ""
                    val d2 = if (d2Col >= 0) cursor.getInt(d2Col) else 0
                    val d4 = if (d4Col >= 0) cursor.getString(d4Col).orEmpty() else ""
                    when (mime) {
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE ->
                            if (d1.isNotBlank()) displayName = d1
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                            val clean = ArabicPhoneUtils.cleanDialInput(d1)
                            if (clean.isNotBlank() && loadedPhones.none { ArabicPhoneUtils.numbersMatch(it.number, clean) }) {
                                loadedPhones += EditablePhoneItem(clean, d2, phoneTypeLabelAr(d2))
                            }
                        }
                        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE ->
                            if (d1.isNotBlank() && email.isBlank()) email = d1
                        ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE -> {
                            if (d1.isNotBlank() && org.isBlank()) org = d1
                            if (d4.isNotBlank() && title.isBlank()) title = d4
                        }
                        ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE ->
                            if (d1.isNotBlank() && address.isBlank()) address = d1
                        ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE ->
                            if (d2 == ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY && d1.isNotBlank() && birthday.isBlank()) {
                                birthday = d1
                            }
                        ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE ->
                            if (d1.isNotBlank() && note.isBlank()) note = d1
                    }
                }
            }
        }

        LoadedSystemContactDetails(
            draft = base.copy(
                displayName = displayName,
                phones = loadedPhones.ifEmpty { base.phones },
                email = email,
                organization = org,
                jobTitle = title,
                address = address,
                birthday = birthday,
                notes = note,
            ),
            accountName = accName,
            isReadOnly = isReadOnly,
        )
    }

    suspend fun updateSystemContact(
        context: Context,
        contactId: Long,
        draft: ContactEditDraft,
    ): ContactEditResult = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext ContactEditResult.PermissionMissing
        }
        val cleanName = draft.displayName.trim()
        val cleanPhones = normalizePhoneDrafts(draft.phones)
        if (cleanName.isBlank() || cleanPhones.isEmpty()) {
            return@withContext ContactEditResult.InvalidInput
        }
        val rawCandidates = queryRawContacts(context, contactId)
        val raw = pickWritableRawContact(rawCandidates)
            ?: return@withContext if (rawCandidates.isNotEmpty()) ContactEditResult.ReadOnlyAccount else ContactEditResult.Failed
        val rawId = raw.rawContactId

        val existingIds = mutableMapOf<String, Long>()
        var birthdayRowId: Long? = null
        try {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data._ID, ContactsContract.Data.MIMETYPE, ContactsContract.Data.DATA2),
                "${ContactsContract.Data.RAW_CONTACT_ID} = ?",
                arrayOf(rawId.toString()),
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(ContactsContract.Data._ID)
                val mimeCol = cursor.getColumnIndexOrThrow(ContactsContract.Data.MIMETYPE)
                val d2Col = cursor.getColumnIndex(ContactsContract.Data.DATA2)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val d2 = if (d2Col >= 0) cursor.getInt(d2Col) else 0
                    if (mime == ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE) {
                        if (d2 == ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY && birthdayRowId == null) birthdayRowId = id
                    } else existingIds.putIfAbsent(mime, id)
                }
            }
        } catch (_: SecurityException) { return@withContext ContactEditResult.PermissionMissing }
        catch (_: Exception) { return@withContext ContactEditResult.Failed }

        val ops = arrayListOf<ContentProviderOperation>()
        val rawIdStr = rawId.toString()

        // 1. Display name (clear split fields so the edited full name always takes effect)
        val nameMime = ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
        val nameRow = existingIds[nameMime]
        ops += if (nameRow != null) {
            ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                .withSelection("${ContactsContract.Data._ID} = ?", arrayOf(nameRow.toString()))
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, cleanName)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, null)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.MIDDLE_NAME, null)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, null)
                .build()
        } else {
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                .withValue(ContactsContract.Data.MIMETYPE, nameMime)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, cleanName)
                .build()
        }

        // 2. Replace phone rows cleanly so add/edit/remove/reorder all stick
        val phoneMime = ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
        ops += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
            .withSelection(
                "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(rawIdStr, phoneMime),
            )
            .build()
        cleanPhones.forEachIndexed { idx, phone ->
            ops += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                .withValue(ContactsContract.Data.MIMETYPE, phoneMime)
                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone.number)
                .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, phone.type)
                .withValue(ContactsContract.Data.IS_PRIMARY, if (idx == 0) 1 else 0)
                .withValue(ContactsContract.Data.IS_SUPER_PRIMARY, if (idx == 0) 1 else 0)
                .build()
        }

        // 3. Single-row optional fields
        upsertOptionalField(
            ops, rawId, existingIds[ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE],
            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
            draft.email.trim().isNotBlank(),
            mapOf(ContactsContract.CommonDataKinds.Email.ADDRESS to draft.email.trim()),
        )
        val hasOrg = draft.organization.trim().isNotBlank() || draft.jobTitle.trim().isNotBlank()
        upsertOptionalField(
            ops, rawId, existingIds[ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE],
            ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
            hasOrg,
            mapOf(
                ContactsContract.CommonDataKinds.Organization.COMPANY to draft.organization.trim(),
                ContactsContract.CommonDataKinds.Organization.TITLE to draft.jobTitle.trim(),
            ),
        )
        upsertOptionalField(
            ops, rawId, existingIds[ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE],
            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
            draft.address.trim().isNotBlank(),
            mapOf(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS to draft.address.trim()),
        )
        upsertOptionalField(
            ops, rawId, birthdayRowId,
            ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
            draft.birthday.trim().isNotBlank(),
            mapOf(
                ContactsContract.CommonDataKinds.Event.START_DATE to draft.birthday.trim(),
                ContactsContract.CommonDataKinds.Event.TYPE to ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY,
            ),
        )
        upsertOptionalField(
            ops, rawId, existingIds[ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE],
            ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE,
            draft.notes.trim().isNotBlank(),
            mapOf(ContactsContract.CommonDataKinds.Note.NOTE to draft.notes.trim()),
        )

        // 4. Photo (only touched if user picked or removed a photo)
        if (draft.photoChanged) {
            val photoMime = ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE
            val photoUri = draft.photoUri?.takeIf { it.isNotBlank() }
            if (photoUri == null) {
                ops += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                        arrayOf(rawIdStr, photoMime),
                    )
                    .build()
            } else {
                val bytes = decodeScaledJpegBytes(context, photoUri.toUri())
                if (bytes != null) {
                    upsertOptionalField(
                        ops, rawId, existingIds[photoMime], photoMime, true,
                        mapOf(ContactsContract.CommonDataKinds.Photo.PHOTO to bytes),
                    )
                }
            }
        }

        return@withContext try {
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            ContactEditResult.Success
        } catch (_: SecurityException) {
            ContactEditResult.PermissionMissing
        } catch (_: Exception) {
            ContactEditResult.Failed
        }
    }

    private fun upsertOptionalField(
        ops: MutableList<ContentProviderOperation>,
        rawId: Long,
        existingId: Long?,
        mimeType: String,
        shouldKeep: Boolean,
        values: Map<String, Any>,
    ) {
        if (!shouldKeep) {
            if (existingId != null) {
                ops += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                    .withSelection("${ContactsContract.Data._ID} = ?", arrayOf(existingId.toString()))
                    .build()
            }
            return
        }
        val builder = if (existingId != null) {
            ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                .withSelection("${ContactsContract.Data._ID} = ?", arrayOf(existingId.toString()))
        } else {
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                .withValue(ContactsContract.Data.MIMETYPE, mimeType)
        }
        values.forEach { (k, v) -> builder.withValue(k, v) }
        ops += builder.build()
    }

    private fun decodeScaledJpegBytes(context: Context, uri: Uri, maxDim: Int = 512): ByteArray? = runCatching {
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
