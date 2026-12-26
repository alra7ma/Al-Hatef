package com.example.util

import com.example.data.local.AlHatefDao
import com.example.data.local.LocalContactEntity
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object VcfCsvBackupUtils {

    fun buildVCard(contact: ContactEntry): String = buildString {
        appendLine("BEGIN:VCARD")
        appendLine("VERSION:3.0")
        appendLine("FN:${contact.displayName}")
        val phones = if (contact.numbers.isNotEmpty()) contact.numbers.map { it.number } else listOf(contact.primaryNumber)
        phones.filter { it.isNotBlank() }.forEach { num ->
            appendLine("TEL;TYPE=CELL:$num")
        }
        if (contact.email.isNotBlank()) appendLine("EMAIL:${contact.email}")
        if (contact.organization.isNotBlank()) appendLine("ORG:${contact.organization}")
        if (contact.jobTitle.isNotBlank()) appendLine("TITLE:${contact.jobTitle}")
        if (contact.address.isNotBlank()) appendLine("ADR:;;${contact.address};;;;")
        if (contact.notes.isNotBlank()) appendLine("NOTE:${contact.notes.replace("\n", " ")}")
        appendLine("END:VCARD")
    }

    fun buildVcfAll(contacts: List<ContactEntry>): String =
        contacts.joinToString("\n") { buildVCard(it) }

    fun parseVcf(content: String): List<LocalContactEntity> {
        val result = mutableListOf<LocalContactEntity>()
        val cards = content.split("BEGIN:VCARD", ignoreCase = true)
        for (card in cards) {
            if (!card.contains("END:VCARD", ignoreCase = true)) continue
            var name = ""
            val phones = mutableListOf<String>()
            var email = ""
            var org = ""
            var note = ""
            card.lineSequence().forEach { line ->
                val l = line.trim()
                when {
                    l.startsWith("FN:", ignoreCase = true) -> name = l.substringAfter(":")
                    l.startsWith("TEL", ignoreCase = true) && l.contains(":") -> phones += l.substringAfter(":")
                    l.startsWith("EMAIL", ignoreCase = true) && l.contains(":") -> email = l.substringAfter(":")
                    l.startsWith("ORG", ignoreCase = true) && l.contains(":") -> org = l.substringAfter(":")
                    l.startsWith("NOTE", ignoreCase = true) && l.contains(":") -> note = l.substringAfter(":")
                }
            }
            if (phones.isNotEmpty()) {
                result += LocalContactEntity(
                    displayName = name.ifBlank { phones.first() },
                    phoneNumber = ArabicPhoneUtils.cleanDialInput(phones.first()),
                    secondaryNumber = phones.getOrNull(1)?.let { ArabicPhoneUtils.cleanDialInput(it) }.orEmpty(),
                    email = email,
                    organization = org,
                    notes = note,
                )
            }
        }
        return result
    }

    fun buildCallLogCsv(logs: List<CallLogEntry>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("الاسم,الرقم,النوع,التاريخ,المدة_ثانية,الشريحة,ملاحظة")
            logs.forEach { log ->
                val safeName = (log.cachedName ?: "").replace(",", " ")
                val safeNote = log.note.replace(",", " ").replace("\n", " ")
                val type = when (log.direction) {
                    CallDirection.INCOMING -> "واردة"
                    CallDirection.OUTGOING -> "صادرة"
                    CallDirection.MISSED -> "فائتة"
                    CallDirection.REJECTED -> "مرفوضة"
                    CallDirection.BLOCKED -> "محظورة"
                }
                appendLine("$safeName,${log.number},$type,${sdf.format(Date(log.timestamp))},${log.durationSec},${log.simSlot},$safeNote")
            }
        }
    }

    fun parseContactsCsv(content: String): List<LocalContactEntity> {
        val result = mutableListOf<LocalContactEntity>()
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
        val dataLines = if (lines.isNotEmpty()) {
            val firstPhone = ArabicPhoneUtils.cleanDialInput(
                lines.first().split(",").getOrNull(1).orEmpty().trim().trim('"')
            )
            if (ArabicPhoneUtils.digitsOnly(firstPhone).length >= 6) lines else lines.drop(1)
        } else emptyList()
        dataLines.forEach { raw ->
            val cols = raw.split(",").map { it.trim().trim('"') }
            val name = cols.getOrNull(0).orEmpty()
            val phone = ArabicPhoneUtils.cleanDialInput(cols.getOrNull(1).orEmpty())
            if (ArabicPhoneUtils.digitsOnly(phone).length >= 6) {
                result += LocalContactEntity(
                    displayName = name.ifBlank { phone },
                    phoneNumber = phone,
                    organization = cols.getOrNull(2).orEmpty(),
                    notes = cols.getOrNull(3).orEmpty(),
                    tag = cols.getOrNull(4).orEmpty(),
                )
            }
        }
        return result
    }

    suspend fun exportJsonBackup(dao: AlHatefDao): String = JsonBackupCodec.exportJsonBackup(dao)

    suspend fun importJsonBackup(dao: AlHatefDao, json: String): Int = JsonBackupCodec.importJsonBackup(dao, json)
}
