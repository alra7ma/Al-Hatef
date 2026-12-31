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

    private val CSV_DATE_FORMAT = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    }

    private fun sanitizeLine(value: String): String =
        value.replace("\r", " ").replace("\n", " ").trim()

    private fun escapeVCard(value: String): String =
        value.replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\n", "\\n")
            .trim()

    private fun unescapeVCard(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (val next = value[i + 1]) {
                    'n', 'N' -> sb.append('\n')
                    ',', ';', '\\' -> sb.append(next)
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString().trim()
    }

    private fun unfoldVcfLines(raw: String): List<String> {
        val out = mutableListOf<String>()
        raw.replace("\r\n", "\n").replace("\r", "\n").split("\n").forEach { line ->
            if ((line.startsWith(' ') || line.startsWith('\t')) && out.isNotEmpty()) {
                out[out.lastIndex] = out.last() + line.drop(1)
            } else {
                out += line
            }
        }
        return out
    }

    private fun decodeQuotedPrintable(input: String): String {
        val cleaned = input.replace("=\n", "")
        val bytes = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < cleaned.length) {
            if (cleaned[i] == '=' && i + 2 < cleaned.length) {
                val hex = cleaned.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    bytes.write(hex)
                    i += 3
                    continue
                }
            }
            val ch = cleaned[i]
            if (ch.code <= 0x7F) {
                bytes.write(ch.code)
            } else {
                bytes.write(ch.toString().toByteArray(Charsets.UTF_8))
            }
            i++
        }
        return bytes.toString("UTF-8")
    }

    internal fun parseCsvRow(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    out += cur.toString().trim()
                    cur.setLength(0)
                }
                else -> cur.append(c)
            }
            i++
        }
        out += cur.toString().trim()
        return out
    }

    private fun sanitizeCsvCell(value: String): String {
        val cleaned = sanitizeLine(value).replace(",", " ")
        return if (cleaned.isNotEmpty() && cleaned[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$cleaned"
        } else cleaned
    }

    fun buildVCard(contact: ContactEntry): String = buildString {
        appendLine("BEGIN:VCARD")
        appendLine("VERSION:3.0")
        appendLine("FN:${escapeVCard(contact.displayName)}")
        val phones = if (contact.numbers.isNotEmpty()) contact.numbers.map { it.number } else listOf(contact.primaryNumber)
        phones.filter { it.isNotBlank() }.forEach { num ->
            appendLine("TEL;TYPE=CELL:${sanitizeLine(num)}")
        }
        if (contact.email.isNotBlank()) appendLine("EMAIL:${sanitizeLine(contact.email)}")
        if (contact.organization.isNotBlank()) appendLine("ORG:${escapeVCard(contact.organization)}")
        if (contact.jobTitle.isNotBlank()) appendLine("TITLE:${escapeVCard(contact.jobTitle)}")
        if (contact.address.isNotBlank()) appendLine("ADR:;;${escapeVCard(contact.address)};;;;")
        if (contact.birthday.isNotBlank()) appendLine("BDAY:${sanitizeLine(contact.birthday)}")
        if (contact.notes.isNotBlank()) appendLine("NOTE:${escapeVCard(contact.notes)}")
        appendLine("END:VCARD")
    }

    fun buildVcfAll(contacts: List<ContactEntry>): String =
        contacts.joinToString("\n") { buildVCard(it) }

    fun parseVcf(content: String): List<LocalContactEntity> {
        val result = mutableListOf<LocalContactEntity>()
        val normalized = content.removePrefix("\uFEFF")
        val cards = normalized.split("BEGIN:VCARD", ignoreCase = true)
        for (card in cards) {
            if (!card.contains("END:VCARD", ignoreCase = true)) continue
            var name = ""
            val phones = mutableListOf<String>()
            var email = ""
            var org = ""
            var jobTitle = ""
            var address = ""
            var birthday = ""
            var note = ""
            unfoldVcfLines(card).forEach { rawLine ->
                val l = rawLine.trim()
                val colonIdx = l.indexOf(':')
                if (colonIdx <= 0) return@forEach
                val header = l.substring(0, colonIdx)
                val propName = header.substringBefore(';').uppercase(Locale.US)
                val isQp = header.contains("QUOTED-PRINTABLE", ignoreCase = true)
                val rawVal = l.substring(colonIdx + 1)
                val decoded = if (isQp) decodeQuotedPrintable(rawVal) else rawVal
                when (propName) {
                    "FN" -> name = unescapeVCard(decoded)
                    "TEL" -> if (decoded.isNotBlank()) phones += decoded.trim()
                    "EMAIL" -> email = decoded.trim()
                    "ORG" -> org = decoded.split(';').map { unescapeVCard(it) }.filter { it.isNotEmpty() }.joinToString(" - ")
                    "TITLE" -> jobTitle = unescapeVCard(decoded)
                    "ADR" -> address = decoded.split(';').map { unescapeVCard(it) }.filter { it.isNotEmpty() }.joinToString(", ")
                    "BDAY" -> birthday = decoded.trim()
                    "NOTE" -> note = unescapeVCard(decoded)
                }
            }
            if (phones.isNotEmpty()) {
                result += LocalContactEntity(
                    displayName = name.ifBlank { phones.first() },
                    phoneNumber = ArabicPhoneUtils.cleanDialInput(phones.first()),
                    secondaryNumber = phones.getOrNull(1)?.let { ArabicPhoneUtils.cleanDialInput(it) }.orEmpty(),
                    email = email,
                    organization = org,
                    jobTitle = jobTitle,
                    address = address,
                    birthday = birthday,
                    notes = note,
                )
            }
        }
        return result
    }

    fun buildCallLogCsv(logs: List<CallLogEntry>): String {
        val sdf = CSV_DATE_FORMAT.get() ?: SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("الاسم,الرقم,النوع,التاريخ,المدة_ثانية,الشريحة,ملاحظة")
            logs.forEach { log ->
                val safeName = sanitizeCsvCell(log.cachedName ?: "")
                val safeNumber = sanitizeLine(log.number).replace(",", ";")
                val safeNote = sanitizeCsvCell(log.note)
                val type = when (log.direction) {
                    CallDirection.INCOMING -> "واردة"
                    CallDirection.OUTGOING -> "صادرة"
                    CallDirection.MISSED -> "فائتة"
                    CallDirection.REJECTED -> "مرفوضة"
                    CallDirection.BLOCKED -> "محظورة"
                }
                appendLine("$safeName,$safeNumber,$type,${sdf.format(Date(log.timestamp))},${log.durationSec},${log.simSlot},$safeNote")
            }
        }
    }

    fun parseContactsCsv(content: String): List<LocalContactEntity> {
        val result = mutableListOf<LocalContactEntity>()
        val lines = content.removePrefix("\uFEFF").lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
        val dataLines = if (lines.isNotEmpty()) {
            val firstPhone = ArabicPhoneUtils.cleanDialInput(
                parseCsvRow(lines.first()).getOrNull(1).orEmpty()
            )
            if (ArabicPhoneUtils.digitsOnly(firstPhone).length >= 6) lines else lines.drop(1)
        } else emptyList()
        dataLines.forEach { raw ->
            val cols = parseCsvRow(raw)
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
