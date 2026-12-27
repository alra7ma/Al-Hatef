package com.example.ui.viewmodel

import com.example.data.local.AlHatefDao
import com.example.data.local.ContactMetaEntity
import com.example.data.local.LocalContactEntity
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.data.prefs.PreferencesManager
import com.example.util.ArabicPhoneUtils
import com.example.util.BackupCryptoUtils
import com.example.util.VcfCsvBackupUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class ViewModelBackupHelper(
    private val scope: CoroutineScope,
    private val dao: AlHatefDao,
    private val prefs: PreferencesManager,
    private val onMessage: (String) -> Unit,
) {
    fun mergeDuplicateGroup(group: List<ContactEntry>, localContacts: List<LocalContactEntity>) {
        if (group.size < 2) return
        scope.launch {
            val primary = group.first()
            val mergedNote = group.mapNotNull { it.notes.takeIf(String::isNotBlank) }.distinct().joinToString(" | ")
            val mergedEmail = group.firstOrNull { it.email.isNotBlank() }?.email.orEmpty()
            val mergedTag = group.firstOrNull { it.customTag.isNotBlank() }?.customTag.orEmpty()
            val mergedOrg = group.firstOrNull { it.organization.isNotBlank() }?.organization.orEmpty()
            val key = ArabicPhoneUtils.digitsOnly(primary.primaryNumber).takeLast(9)
            val prev = dao.getContactMeta(key) ?: ContactMetaEntity(normalizedNumber = key)
            dao.upsertContactMeta(
                prev.copy(
                    notes = mergedNote,
                    customTag = mergedTag,
                    company = mergedOrg,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            group.drop(1).filter { it.isLocalOnly }.forEach { extra ->
                dao.deleteLocalContact(-extra.id)
            }
            if (primary.isLocalOnly && mergedEmail.isNotBlank()) {
                val existingLocal = localContacts.firstOrNull { it.id == -primary.id }
                if (existingLocal != null) {
                    dao.upsertLocalContact(existingLocal.copy(email = mergedEmail, notes = mergedNote, tag = mergedTag))
                }
            }
            onMessage("تم دمج بيانات ${group.size} جهات اتصال بنجاح")
        }
    }

    fun importContactsCsv(content: String) {
        scope.launch {
            val parsed = VcfCsvBackupUtils.parseContactsCsv(content)
            parsed.forEach { dao.upsertLocalContact(it) }
            onMessage("تم استيراد ${parsed.size} عميل من CSV")
        }
    }

    suspend fun buildJsonBackup(
        password: String,
        contacts: List<ContactEntry> = emptyList(),
        callLogs: List<CallLogEntry> = emptyList(),
    ): String {
        val raw = com.example.util.JsonBackupFullExtras.exportCompleteBackup(dao, prefs, contacts, callLogs)
        return if (password.isNotBlank()) BackupCryptoUtils.encrypt(raw, password) else raw
    }

    fun restoreJsonBackup(rawContent: String, password: String) {
        scope.launch {
            runCatching {
                val json = if (BackupCryptoUtils.isEncrypted(rawContent)) {
                    require(password.isNotBlank()) { "هذا الملف مشفّر — أدخل كلمة المرور أولاً" }
                    BackupCryptoUtils.decrypt(rawContent, password)
                } else rawContent
                com.example.util.JsonBackupFullExtras.importCompleteBackup(dao, prefs, json)
            }
                .onSuccess { onMessage("تمت استعادة النسخة الشاملة ($it عنصر وإعداد) بنجاح") }
                .onFailure { onMessage(it.message ?: "فشل استعادة النسخة: تأكد من الملف وكلمة المرور") }
        }
    }

    fun buildVcfExport(contacts: List<ContactEntry>): String = VcfCsvBackupUtils.buildVcfAll(contacts)

    fun importVcf(content: String) {
        scope.launch {
            val parsed = VcfCsvBackupUtils.parseVcf(content)
            parsed.forEach { dao.upsertLocalContact(it) }
            onMessage("تم استيراد ${parsed.size} جهة اتصال")
        }
    }

    fun buildCsvExport(logs: List<CallLogEntry>): String = VcfCsvBackupUtils.buildCallLogCsv(logs)

    fun resetSettingsOnly() {
        scope.launch {
            prefs.resetDefaultsKeepingOnboarding()
            onMessage("تمت إعادة ضبط الإعدادات للوضع الافتراضي")
        }
    }

    fun clearLocalExtras() {
        scope.launch {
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
            onMessage("تم مسح البيانات المحلية بنجاح")
        }
    }
}
