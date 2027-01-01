package com.example.data.repository

import android.Manifest
import android.content.ContentProviderOperation
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.data.model.ContactEntry
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

    private const val TAG = "ContactEditorHelper"

    @Volatile
    var lastFailureReasonAr: String = ""
        private set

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

    fun isReadOnlyAccountType(accountType: String?): Boolean =
        ContactEditorSupport.isReadOnlyAccountType(accountType)

    fun normalizePhoneDrafts(rawPhones: List<EditablePhoneItem>): List<EditablePhoneItem> {
        val result = mutableListOf<EditablePhoneItem>()
        for (item in rawPhones) {
            val cleaned = ArabicPhoneUtils.cleanDialInput(item.number)
            if (cleaned.isBlank()) continue
            if (result.none { ArabicPhoneUtils.numbersMatch(it.number, cleaned) }) {
                result += item.copy(number = cleaned, labelAr = phoneTypeLabelAr(item.type))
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
            displayName = contact.displayName, phones = phones, email = contact.email,
            organization = contact.organization, jobTitle = contact.jobTitle, address = contact.address,
            birthday = contact.birthday, notes = contact.notes, tag = contact.customTag, photoUri = contact.photoUri,
        )
    }

    private data class RawAccountCandidate(
        val rawContactId: Long,
        val accountType: String?,
        val accountName: String?,
        val isReadOnly: Boolean,
    )

    private sealed interface RawQueryOutcome {
        data class Ok(val items: List<RawAccountCandidate>) : RawQueryOutcome
        data object PermissionDenied : RawQueryOutcome
        data class Error(val cause: Throwable) : RawQueryOutcome
    }

    private fun queryRawContacts(context: Context, contactId: Long): RawQueryOutcome {
        val list = mutableListOf<RawAccountCandidate>()
        val projection = arrayOf(
            ContactsContract.RawContacts._ID,
            ContactsContract.RawContacts.ACCOUNT_TYPE,
            ContactsContract.RawContacts.ACCOUNT_NAME,
            ContactsContract.RawContacts.RAW_CONTACT_IS_READ_ONLY,
        )
        return try {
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
            RawQueryOutcome.Ok(list)
        } catch (_: SecurityException) {
            RawQueryOutcome.PermissionDenied
        } catch (e: Exception) {
            Log.w(TAG, "queryRawContacts failed: ${e.javaClass.simpleName}")
            RawQueryOutcome.Error(e)
        }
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
        val rawCandidates = when (val q = queryRawContacts(context, fallback.id)) {
            is RawQueryOutcome.Ok -> q.items
            else -> emptyList()
        }
        val writable = pickWritableRawContact(rawCandidates)
        val isReadOnly = rawCandidates.isNotEmpty() && writable == null
        val accName = (writable ?: rawCandidates.firstOrNull())?.accountName.orEmpty()

        // Prefer rows belonging to the writable raw contact to avoid polluting with read-only social accounts.
        val primaryRawId = writable?.rawContactId
        var displayName = ""
        val writablePhones = mutableListOf<EditablePhoneItem>()
        val fallbackPhones = mutableListOf<EditablePhoneItem>()
        var email = ""
        var org = ""
        var title = ""
        var address = ""
        var birthday = ""
        var note = ""

        runCatching {
            val projection = arrayOf(
                ContactsContract.Data.RAW_CONTACT_ID,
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
                val rawCol = cursor.getColumnIndex(ContactsContract.Data.RAW_CONTACT_ID)
                val mimeCol = cursor.getColumnIndexOrThrow(ContactsContract.Data.MIMETYPE)
                val d1Col = cursor.getColumnIndex(ContactsContract.Data.DATA1)
                val d2Col = cursor.getColumnIndex(ContactsContract.Data.DATA2)
                val d4Col = cursor.getColumnIndex(ContactsContract.Data.DATA4)
                while (cursor.moveToNext()) {
                    val rowRawId = if (rawCol >= 0) cursor.getLong(rawCol) else -1L
                    val isPreferredRaw = primaryRawId == null || rowRawId == primaryRawId
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val d1 = if (d1Col >= 0) cursor.getString(d1Col).orEmpty() else ""
                    val d2 = if (d2Col >= 0) cursor.getInt(d2Col) else 0
                    val d4 = if (d4Col >= 0) cursor.getString(d4Col).orEmpty() else ""
                    when (mime) {
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE ->
                            if (d1.isNotBlank() && (isPreferredRaw || displayName.isBlank())) displayName = d1
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                            val clean = ArabicPhoneUtils.cleanDialInput(d1)
                            if (clean.isNotBlank()) {
                                val target = if (isPreferredRaw) writablePhones else fallbackPhones
                                if (target.none { ArabicPhoneUtils.numbersMatch(it.number, clean) }) {
                                    target += EditablePhoneItem(clean, d2, phoneTypeLabelAr(d2))
                                }
                            }
                        }
                        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE ->
                            if (d1.isNotBlank() && (isPreferredRaw || email.isBlank())) email = d1
                        ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE -> {
                            if (d1.isNotBlank() && (isPreferredRaw || org.isBlank())) org = d1
                            if (d4.isNotBlank() && (isPreferredRaw || title.isBlank())) title = d4
                        }
                        ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE ->
                            if (d1.isNotBlank() && (isPreferredRaw || address.isBlank())) address = d1
                        ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE ->
                            if (d2 == ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY && d1.isNotBlank() && (isPreferredRaw || birthday.isBlank())) birthday = d1
                        ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE ->
                            if (d1.isNotBlank() && (isPreferredRaw || note.isBlank())) note = d1
                    }
                }
            }
        }

        val resolvedPhones = when {
            writablePhones.isNotEmpty() -> writablePhones
            fallbackPhones.isNotEmpty() -> fallbackPhones
            else -> base.phones
        }
        LoadedSystemContactDetails(
            draft = base.copy(
                displayName = displayName.ifBlank { base.displayName },
                phones = resolvedPhones,
                email = email.ifBlank { base.email },
                organization = org.ifBlank { base.organization },
                jobTitle = title.ifBlank { base.jobTitle },
                address = address.ifBlank { base.address },
                birthday = birthday.ifBlank { base.birthday },
                notes = note.ifBlank { base.notes },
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
        lastFailureReasonAr = ""
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext ContactEditResult.PermissionMissing
        }
        val cleanName = draft.displayName.trim()
        val cleanPhones = normalizePhoneDrafts(draft.phones)
        if (cleanName.isBlank() || cleanPhones.isEmpty()) {
            return@withContext ContactEditResult.InvalidInput
        }
        val rawCandidates = when (val q = queryRawContacts(context, contactId)) {
            is RawQueryOutcome.PermissionDenied -> return@withContext ContactEditResult.PermissionMissing
            is RawQueryOutcome.Error -> {
                lastFailureReasonAr = "تعذر قراءة حساب جهة الاتصال (${q.cause.javaClass.simpleName})"
                return@withContext ContactEditResult.Failed
            }
            is RawQueryOutcome.Ok -> q.items
        }
        val raw = pickWritableRawContact(rawCandidates)
            ?: return@withContext if (rawCandidates.isNotEmpty()) {
                ContactEditResult.ReadOnlyAccount
            } else {
                lastFailureReasonAr = "لم يتم العثور على سجل قابل للتعديل لجهة الاتصال"
                ContactEditResult.Failed
            }
        val rawId = raw.rawContactId

        val existingIds = mutableMapOf<String, Long>()
        val readOnlyMimes = mutableSetOf<String>()
        var birthdayRowId: Long? = null
        var hasReadOnlyPhone = false
        try {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.Data._ID,
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.Data.DATA2,
                    ContactsContract.Data.IS_READ_ONLY,
                ),
                "${ContactsContract.Data.RAW_CONTACT_ID} = ?",
                arrayOf(rawId.toString()),
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(ContactsContract.Data._ID)
                val mimeCol = cursor.getColumnIndexOrThrow(ContactsContract.Data.MIMETYPE)
                val d2Col = cursor.getColumnIndex(ContactsContract.Data.DATA2)
                val roCol = cursor.getColumnIndex(ContactsContract.Data.IS_READ_ONLY)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val d2 = if (d2Col >= 0) cursor.getInt(d2Col) else 0
                    val rowRo = if (roCol >= 0) cursor.getInt(roCol) == 1 else false
                    if (rowRo) {
                        if (mime == ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE) hasReadOnlyPhone = true
                        else readOnlyMimes += mime
                        continue
                    }
                    if (mime == ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE) {
                        if (d2 == ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY && birthdayRowId == null) birthdayRowId = id
                    } else existingIds.putIfAbsent(mime, id)
                }
            }
        } catch (_: SecurityException) {
            return@withContext ContactEditResult.PermissionMissing
        } catch (e: Exception) {
            Log.w(TAG, "query data failed: ${e.javaClass.simpleName}")
            lastFailureReasonAr = "تعذر قراءة بيانات جهة الاتصال (${e.javaClass.simpleName})"
            return@withContext ContactEditResult.Failed
        }

        val fullOps = buildEditOps(rawId, cleanName, cleanPhones, draft, existingIds, readOnlyMimes, birthdayRowId, hasReadOnlyPhone, clearSplitName = true, includeSuperPrimary = true)
        val firstAttempt = runCatching { context.contentResolver.applyBatch(ContactsContract.AUTHORITY, fullOps) }
        val batchResult = if (firstAttempt.isSuccess) {
            ContactEditResult.Success
        } else {
            val firstErr = firstAttempt.exceptionOrNull()!!
            Log.w(TAG, "Primary batch failed: ${firstErr.javaClass.simpleName}: ${firstErr.message}")
            if (firstErr is SecurityException) return@withContext ContactEditResult.PermissionMissing
            if (ContactEditorSupport.looksReadOnlyError(firstErr)) return@withContext ContactEditResult.ReadOnlyAccount

            // Fallback retry: drop explicit null clears on split name and IS_SUPER_PRIMARY for strict OEM providers.
            val compatOps = buildEditOps(rawId, cleanName, cleanPhones, draft, existingIds, readOnlyMimes, birthdayRowId, hasReadOnlyPhone, clearSplitName = false, includeSuperPrimary = false)
            val secondAttempt = runCatching { context.contentResolver.applyBatch(ContactsContract.AUTHORITY, compatOps) }
            if (secondAttempt.isSuccess) {
                ContactEditResult.Success
            } else {
                val secondErr = secondAttempt.exceptionOrNull()!!
                Log.w(TAG, "Fallback batch failed: ${secondErr.javaClass.simpleName}: ${secondErr.message}")
                if (secondErr is SecurityException) ContactEditResult.PermissionMissing
                else if (ContactEditorSupport.looksReadOnlyError(secondErr)) ContactEditResult.ReadOnlyAccount
                else {
                    lastFailureReasonAr = "رفض النظام حفظ التعديل (${secondErr.javaClass.simpleName}) — جرّب فتحها في تطبيق جهات اتصال الهاتف"
                    ContactEditResult.Failed
                }
            }
        }

        // Photo is updated in a separate batch so any photo issue never blocks saving text/phone fields.
        if (batchResult is ContactEditResult.Success && draft.photoChanged &&
            ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE !in readOnlyMimes
        ) {
            applyPhotoUpdate(context, rawId, existingIds[ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE], draft.photoUri)
        }
        batchResult
    }

    private fun buildEditOps(
        rawId: Long,
        cleanName: String,
        cleanPhones: List<EditablePhoneItem>,
        draft: ContactEditDraft,
        existingIds: Map<String, Long>,
        readOnlyMimes: Set<String>,
        birthdayRowId: Long?,
        hasReadOnlyPhone: Boolean,
        clearSplitName: Boolean,
        includeSuperPrimary: Boolean,
    ): ArrayList<ContentProviderOperation> {
        val ops = arrayListOf<ContentProviderOperation>()
        val rawIdStr = rawId.toString()

        val nameMime = ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
        if (nameMime !in readOnlyMimes) {
            val nameRow = existingIds[nameMime]
            ops += if (nameRow != null) {
                val b = ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                    .withSelection("${ContactsContract.Data._ID} = ?", arrayOf(nameRow.toString()))
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, cleanName)
                if (clearSplitName) {
                    b.withValue(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, null)
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.MIDDLE_NAME, null)
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, null)
                }
                b.build()
            } else {
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                    .withValue(ContactsContract.Data.MIMETYPE, nameMime)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, cleanName)
                    .build()
            }
        }

        if (!hasReadOnlyPhone) {
            val phoneMime = ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
            ops += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                .withSelection(
                    "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                    arrayOf(rawIdStr, phoneMime),
                )
                .build()
            cleanPhones.forEachIndexed { idx, phone ->
                val b = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                    .withValue(ContactsContract.Data.MIMETYPE, phoneMime)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone.number)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, phone.type)
                if (includeSuperPrimary) {
                    b.withValue(ContactsContract.Data.IS_PRIMARY, if (idx == 0) 1 else 0)
                        .withValue(ContactsContract.Data.IS_SUPER_PRIMARY, if (idx == 0) 1 else 0)
                }
                ops += b.build()
            }
        }

        if (ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE !in readOnlyMimes) {
            ContactEditorSupport.upsertOptionalField(ops, rawId, existingIds[ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE], ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE, draft.email.trim().isNotBlank(), mapOf(ContactsContract.CommonDataKinds.Email.ADDRESS to draft.email.trim()))
        }
        val hasOrg = draft.organization.trim().isNotBlank() || draft.jobTitle.trim().isNotBlank()
        if (ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE !in readOnlyMimes) {
            ContactEditorSupport.upsertOptionalField(ops, rawId, existingIds[ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE], ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE, hasOrg, mapOf(ContactsContract.CommonDataKinds.Organization.COMPANY to draft.organization.trim(), ContactsContract.CommonDataKinds.Organization.TITLE to draft.jobTitle.trim()))
        }
        if (ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE !in readOnlyMimes) {
            ContactEditorSupport.upsertOptionalField(ops, rawId, existingIds[ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE], ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE, draft.address.trim().isNotBlank(), mapOf(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS to draft.address.trim()))
        }
        if (ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE !in readOnlyMimes) {
            ContactEditorSupport.upsertOptionalField(ops, rawId, birthdayRowId, ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE, draft.birthday.trim().isNotBlank(), mapOf(ContactsContract.CommonDataKinds.Event.START_DATE to draft.birthday.trim(), ContactsContract.CommonDataKinds.Event.TYPE to ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY))
        }
        if (ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE !in readOnlyMimes) {
            ContactEditorSupport.upsertOptionalField(ops, rawId, existingIds[ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE], ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE, draft.notes.trim().isNotBlank(), mapOf(ContactsContract.CommonDataKinds.Note.NOTE to draft.notes.trim()))
        }
        return ops
    }

    private fun applyPhotoUpdate(context: Context, rawId: Long, existingPhotoRowId: Long?, rawPhotoUri: String?) {
        val photoMime = ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE
        val photoOps = arrayListOf<ContentProviderOperation>()
        val photoUri = rawPhotoUri?.takeIf { it.isNotBlank() }
        if (photoUri == null) {
            photoOps += ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                .withSelection("${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?", arrayOf(rawId.toString(), photoMime))
                .build()
        } else {
            val bytes = ContactEditorSupport.decodeScaledJpegBytes(context, photoUri.toUri()) ?: return
            ContactEditorSupport.upsertOptionalField(photoOps, rawId, existingPhotoRowId, photoMime, true, mapOf(ContactsContract.CommonDataKinds.Photo.PHOTO to bytes))
        }
        runCatching { context.contentResolver.applyBatch(ContactsContract.AUTHORITY, photoOps) }
            .onFailure { Log.w(TAG, "Photo batch failed: ${it.javaClass.simpleName}") }
    }

    fun buildSystemEditContactIntent(context: Context, contactId: Long): Intent? =
        ContactEditorSupport.buildSystemEditContactIntent(context, contactId)
}
