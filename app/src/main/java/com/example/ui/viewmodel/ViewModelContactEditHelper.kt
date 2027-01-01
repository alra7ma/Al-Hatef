package com.example.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.ContentUris
import android.content.ContentValues
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.data.local.AlHatefDao
import com.example.data.local.ContactMetaEntity
import com.example.data.model.ContactEntry
import com.example.data.model.PhoneNumberItem
import com.example.data.repository.ContactEditDraft
import com.example.data.repository.ContactEditResult
import com.example.data.repository.ContactEditorHelper
import com.example.data.repository.LoadedSystemContactDetails
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ViewModelContactEditHelper(
    private val app: Application,
    private val scope: CoroutineScope,
    private val dao: AlHatefDao,
    private val onMessage: (String) -> Unit,
    private val onRefresh: () -> Unit,
    private val onContactUpdated: (ContactEntry) -> Unit,
) {
    suspend fun loadEditDetails(contact: ContactEntry): LoadedSystemContactDetails =
        if (contact.isLocalOnly) {
            LoadedSystemContactDetails(
                draft = ContactEditorHelper.draftFromContactEntry(contact),
                isReadOnly = false,
            )
        } else {
            ContactEditorHelper.loadSystemContactDetails(app, contact)
        }

    fun setContactStarred(contact: ContactEntry, starred: Boolean) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                if (contact.isLocalOnly || contact.id < 0L) {
                    val existing = dao.getLocalContactById(-contact.id)
                    if (existing == null) {
                        ContactEditResult.Failed
                    } else {
                        dao.upsertLocalContact(existing.copy(isStarred = starred))
                        ContactEditResult.Success
                    }
                } else {
                    if (ContextCompat.checkSelfPermission(app, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                        ContactEditResult.PermissionMissing
                    } else {
                        runCatching {
                            val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id)
                            val values = ContentValues().apply {
                                put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
                            }
                            val updatedRows = app.contentResolver.update(uri, values, null, null)
                            if (updatedRows > 0) ContactEditResult.Success else ContactEditResult.Failed
                        }.getOrDefault(ContactEditResult.Failed)
                    }
                }
            }
            when (result) {
                ContactEditResult.Success -> {
                    onContactUpdated(contact.copy(isStarred = starred))
                    onRefresh()
                    onMessage(if (starred) "تمت إضافة «${contact.displayName}» إلى المفضلة" else "تمت إزالة «${contact.displayName}» من المفضلة")
                }
                ContactEditResult.PermissionMissing -> onMessage("يرجى منح صلاحية تعديل جهات الاتصال")
                else -> onMessage("تعذر تحديث المفضلة")
            }
        }
    }

    fun updateContact(
        contact: ContactEntry,
        draft: ContactEditDraft,
        onResult: (ContactEditResult) -> Unit = {},
    ) {
        val cleanName = draft.displayName.trim()
        val cleanPhones = ContactEditorHelper.normalizePhoneDrafts(draft.phones)
        if (cleanName.isBlank() || cleanPhones.isEmpty()) {
            onMessage("الاسم ورقم الهاتف مطلوبان")
            onResult(ContactEditResult.InvalidInput)
            return
        }
        val cleanDraft = draft.copy(
            displayName = cleanName,
            phones = cleanPhones,
            email = draft.email.trim(),
            organization = draft.organization.trim(),
            jobTitle = draft.jobTitle.trim(),
            address = draft.address.trim(),
            birthday = draft.birthday.trim(),
            notes = draft.notes.trim(),
            tag = draft.tag.trim(),
        )
        scope.launch {
            val result = if (contact.isLocalOnly) {
                withContext(Dispatchers.IO) {
                    val existing = dao.getLocalContactById(-contact.id)
                    if (existing == null) {
                        ContactEditResult.Failed
                    } else {
                        dao.upsertLocalContact(
                            existing.copy(
                                displayName = cleanDraft.displayName,
                                phoneNumber = cleanPhones.first().number,
                                secondaryNumber = cleanPhones.getOrNull(1)?.number.orEmpty(),
                                email = cleanDraft.email,
                                organization = cleanDraft.organization,
                                jobTitle = cleanDraft.jobTitle,
                                address = cleanDraft.address,
                                birthday = cleanDraft.birthday,
                                notes = cleanDraft.notes,
                                tag = cleanDraft.tag,
                                photoUri = if (cleanDraft.photoChanged) cleanDraft.photoUri else existing.photoUri,
                            )
                        )
                        ContactEditResult.Success
                    }
                }
            } else {
                ContactEditorHelper.updateSystemContact(app, contact.id, cleanDraft)
            }

            if (result is ContactEditResult.Success) {
                withContext(Dispatchers.IO) {
                    syncContactMeta(contact.primaryNumber, cleanPhones.first().number, cleanDraft)
                }
                val updated = contact.copy(
                    displayName = cleanDraft.displayName,
                    primaryNumber = cleanPhones.first().number,
                    numbers = cleanPhones.mapIndexed { idx, p ->
                        PhoneNumberItem(p.number, p.labelAr, idx == 0)
                    },
                    photoUri = if (cleanDraft.photoChanged) cleanDraft.photoUri else contact.photoUri,
                    email = cleanDraft.email,
                    organization = cleanDraft.organization,
                    jobTitle = cleanDraft.jobTitle,
                    address = cleanDraft.address,
                    birthday = cleanDraft.birthday,
                    notes = cleanDraft.notes,
                    customTag = cleanDraft.tag,
                )
                onContactUpdated(updated)
                onRefresh()
                onMessage("تم تحديث جهة الاتصال")
            } else {
                // Save app-local metadata (tag, notes, company, job title, birthday) even if the system account is read-only or rejects the batch.
                val metaChanged = cleanDraft.tag != contact.customTag ||
                    cleanDraft.notes != contact.notes ||
                    cleanDraft.organization != contact.organization ||
                    cleanDraft.jobTitle != contact.jobTitle ||
                    cleanDraft.birthday != contact.birthday
                if (!contact.isLocalOnly && metaChanged &&
                    (result is ContactEditResult.ReadOnlyAccount || result is ContactEditResult.Failed)
                ) {
                    withContext(Dispatchers.IO) {
                        syncContactMeta(contact.primaryNumber, contact.primaryNumber, cleanDraft)
                    }
                    onContactUpdated(
                        contact.copy(
                            customTag = cleanDraft.tag,
                            notes = cleanDraft.notes,
                            organization = cleanDraft.organization,
                            jobTitle = cleanDraft.jobTitle,
                            birthday = cleanDraft.birthday,
                        )
                    )
                    onRefresh()
                }
                when (result) {
                    ContactEditResult.PermissionMissing -> onMessage("يرجى منح صلاحية تعديل جهات الاتصال")
                    ContactEditResult.ReadOnlyAccount -> onMessage(
                        if (metaChanged) "الحساب للقراءة فقط: تم حفظ الوسم والملاحظات داخل الهاتف فقط"
                        else "هذا الحساب للقراءة فقط، يمكنك التعديل من جهات اتصال الهاتف"
                    )
                    ContactEditResult.InvalidInput -> onMessage("الاسم ورقم الهاتف مطلوبان")
                    ContactEditResult.Failed -> {
                        val reason = ContactEditorHelper.lastFailureReasonAr.ifBlank { "تعذر حفظ التعديلات" }
                        onMessage(if (metaChanged) "$reason (تم حفظ الوسم والملاحظات محلياً)" else reason)
                    }
                    ContactEditResult.Success -> Unit
                }
            }
            onResult(result)
        }
    }

    private suspend fun syncContactMeta(
        oldPrimary: String,
        newPrimary: String,
        draft: ContactEditDraft,
    ) {
        val oldKey = ArabicPhoneUtils.digitsOnly(oldPrimary).takeLast(9)
        val newKey = ArabicPhoneUtils.digitsOnly(newPrimary).takeLast(9)
        if (newKey.isEmpty()) return
        val existingNew = dao.getContactMeta(newKey)
        val existingOld = if (oldKey.isNotEmpty() && oldKey != newKey) dao.getContactMeta(oldKey) else null
        val base = existingNew ?: existingOld ?: ContactMetaEntity(normalizedNumber = newKey)
        dao.upsertContactMeta(
            base.copy(
                normalizedNumber = newKey,
                customTag = draft.tag,
                notes = draft.notes,
                company = draft.organization,
                jobTitle = draft.jobTitle,
                birthday = draft.birthday,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }
}
