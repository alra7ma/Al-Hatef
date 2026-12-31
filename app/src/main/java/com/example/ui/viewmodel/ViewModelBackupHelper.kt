package com.example.ui.viewmodel

import com.example.data.local.AlHatefDao
import com.example.data.local.ContactMetaEntity
import com.example.data.local.LocalContactEntity
import com.example.data.local.ReminderEntity
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.data.prefs.PreferencesManager
import com.example.util.ArabicPhoneUtils
import com.example.util.BackupCryptoUtils
import com.example.util.suspendRunCatching
import com.example.util.JsonBackupFullExtras
import com.example.util.VcfCsvBackupUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ViewModelBackupHelper(
    private val scope: CoroutineScope,
    private val dao: AlHatefDao,
    private val prefs: PreferencesManager,
    private val onMessage: (String) -> Unit,
    private val onScheduleReminder: (ReminderEntity) -> Unit = {},
    private val onCancelReminder: (Long) -> Unit = {},
    private val isDecoyMode: () -> Boolean = { false },
) {
    private fun deniedInDecoy(): Boolean {
        if (isDecoyMode()) {
            onMessage("غير متاح في هذا الوضع")
            return true
        }
        return false
    }

    fun mergeDuplicateGroup(group: List<ContactEntry>, localContacts: List<LocalContactEntity>) {
        if (deniedInDecoy() || group.size < 2) return
        scope.launch {
            suspendRunCatching {
                withContext(Dispatchers.IO) {
                    val primary = group.first()
                    val key = ArabicPhoneUtils.digitsOnly(primary.primaryNumber).takeLast(9)
                    if (key.isEmpty()) return@withContext false
                    val mergedNote = group.mapNotNull { it.notes.takeIf(String::isNotBlank) }.distinct().joinToString(" | ")
                    val mergedEmail = group.firstOrNull { it.email.isNotBlank() }?.email.orEmpty()
                    val mergedTag = group.firstOrNull { it.customTag.isNotBlank() }?.customTag.orEmpty()
                    val mergedOrg = group.firstOrNull { it.organization.isNotBlank() }?.organization.orEmpty()
                    val mergedJob = group.firstOrNull { it.jobTitle.isNotBlank() }?.jobTitle.orEmpty()
                    val mergedAddr = group.firstOrNull { it.address.isNotBlank() }?.address.orEmpty()
                    val mergedBday = group.firstOrNull { it.birthday.isNotBlank() }?.birthday.orEmpty()
                    val prev = dao.getContactMeta(key) ?: ContactMetaEntity(normalizedNumber = key)
                    dao.upsertContactMeta(
                        prev.copy(
                            notes = mergedNote.ifBlank { prev.notes },
                            customTag = mergedTag.ifBlank { prev.customTag },
                            company = mergedOrg.ifBlank { prev.company },
                            jobTitle = mergedJob.ifBlank { prev.jobTitle },
                            birthday = mergedBday.ifBlank { prev.birthday },
                            updatedAt = System.currentTimeMillis(),
                        )
                    )
                    group.drop(1).filter { it.isLocalOnly }.forEach { extra ->
                        dao.deleteLocalContact(-extra.id)
                    }
                    if (primary.isLocalOnly) {
                        val existingLocal = localContacts.firstOrNull { it.id == -primary.id }
                        if (existingLocal != null) {
                            dao.upsertLocalContact(
                                existingLocal.copy(
                                    email = mergedEmail.ifBlank { existingLocal.email },
                                    organization = mergedOrg.ifBlank { existingLocal.organization },
                                    jobTitle = mergedJob.ifBlank { existingLocal.jobTitle },
                                    address = mergedAddr.ifBlank { existingLocal.address },
                                    birthday = mergedBday.ifBlank { existingLocal.birthday },
                                    notes = mergedNote.ifBlank { existingLocal.notes },
                                    tag = mergedTag.ifBlank { existingLocal.tag },
                                )
                            )
                        }
                    }
                    true
                }
            }
                .onSuccess { merged -> if (merged) onMessage("تم دمج بيانات ${group.size} جهات اتصال بنجاح") }
                .onFailure { onMessage("تعذر دمج جهات الاتصال المكررة") }
        }
    }

    private suspend fun insertUniqueLocalContacts(parsed: List<LocalContactEntity>): Int {
        val existingKeys = dao.dumpLocalContacts()
            .map { ArabicPhoneUtils.digitsOnly(it.phoneNumber).takeLast(9) }
            .filter { it.length >= 7 }
            .toMutableSet()
        var added = 0
        for (c in parsed) {
            val key = ArabicPhoneUtils.digitsOnly(c.phoneNumber).takeLast(9)
            if (c.phoneNumber.isNotBlank() && (key.length < 7 || existingKeys.add(key))) {
                dao.upsertLocalContact(c)
                added++
            }
        }
        return added
    }

    fun importContactsCsv(content: String) {
        if (deniedInDecoy()) return
        scope.launch {
            suspendRunCatching {
                withContext(Dispatchers.IO) {
                    insertUniqueLocalContacts(VcfCsvBackupUtils.parseContactsCsv(content))
                }
            }
                .onSuccess { added -> onMessage("تم استيراد $added عميل جديد من CSV") }
                .onFailure { onMessage("تعذر استيراد ملف CSV: تأكد من تنسيق الملف") }
        }
    }

    suspend fun buildJsonBackup(
        password: String,
        contacts: List<ContactEntry> = emptyList(),
        callLogs: List<CallLogEntry> = emptyList(),
    ): String {
        if (deniedInDecoy()) return ""
        return withContext(Dispatchers.IO) {
            val raw = JsonBackupFullExtras.exportCompleteBackup(
                dao = dao,
                prefs = prefs,
                contacts = contacts,
                callLogs = callLogs,
                includePinHashes = password.isNotBlank(),
            )
            if (password.isNotBlank()) BackupCryptoUtils.encrypt(raw, password) else raw
        }
    }

    fun restoreJsonBackup(rawContent: String, password: String, existingSystemKeys: Set<String> = emptySet()) {
        if (deniedInDecoy()) return
        scope.launch {
            suspendRunCatching {
                withContext(Dispatchers.IO) {
                    val json = if (BackupCryptoUtils.isEncrypted(rawContent)) {
                        require(password.isNotBlank()) { "هذا الملف مشفّر — أدخل كلمة المرور أولاً" }
                        BackupCryptoUtils.decrypt(rawContent, password)
                    } else rawContent
                    JsonBackupFullExtras.importCompleteBackup(dao, prefs, json, onScheduleReminder, existingSystemKeys)
                }
            }
                .onSuccess { onMessage("تمت استعادة النسخة الشاملة ($it عنصر وإعداد) بنجاح") }
                .onFailure { onMessage(it.message ?: "فشل استعادة النسخة: تأكد من الملف وكلمة المرور") }
        }
    }

    fun buildVcfExport(contacts: List<ContactEntry>): String =
        if (deniedInDecoy()) "" else VcfCsvBackupUtils.buildVcfAll(contacts)

    fun importVcf(content: String) {
        if (deniedInDecoy()) return
        scope.launch {
            suspendRunCatching {
                withContext(Dispatchers.IO) {
                    insertUniqueLocalContacts(VcfCsvBackupUtils.parseVcf(content))
                }
            }
                .onSuccess { added -> onMessage("تم استيراد $added جهة اتصال جديدة") }
                .onFailure { onMessage("تعذر استيراد ملف VCF: تأكد من سلامة الملف") }
        }
    }

    fun buildCsvExport(logs: List<CallLogEntry>): String =
        if (deniedInDecoy()) "" else VcfCsvBackupUtils.buildCallLogCsv(logs)

    fun resetSettingsOnly() {
        if (deniedInDecoy()) return
        scope.launch {
            prefs.resetDefaultsKeepingOnboarding()
            onMessage("تمت إعادة ضبط الإعدادات للوضع الافتراضي")
        }
    }

    fun clearLocalExtras() {
        if (deniedInDecoy()) return
        scope.launch {
            suspendRunCatching {
                withContext(Dispatchers.IO) {
                    dao.dumpReminders().forEach { onCancelReminder(it.id) }
                    dao.clearBlockedRules()
                    dao.clearBlockedEvents()
                    dao.clearContactMeta()
                    dao.clearCallNotes()
                    dao.clearReminders()
                    dao.clearSpeedDial()
                    dao.clearCampaignItems()
                    dao.clearLocalContacts()
                    dao.clearCustomGroups()
                    dao.clearCallScripts()
                }
            }
                .onSuccess { onMessage("تم مسح البيانات المحلية بنجاح") }
                .onFailure { onMessage("تعذر مسح بعض البيانات المحلية") }
        }
    }
}

