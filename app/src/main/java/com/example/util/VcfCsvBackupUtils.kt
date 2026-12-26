package com.example.util

import com.example.data.local.AlHatefDao
import com.example.data.local.BlockedRuleEntity
import com.example.data.local.CallNoteEntity
import com.example.data.local.ContactMetaEntity
import com.example.data.local.LocalContactEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SpeedDialEntity
import com.example.data.local.UssdCodeEntity
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import org.json.JSONArray
import org.json.JSONObject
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
                    com.example.data.model.CallDirection.INCOMING -> "واردة"
                    com.example.data.model.CallDirection.OUTGOING -> "صادرة"
                    com.example.data.model.CallDirection.MISSED -> "فائتة"
                    com.example.data.model.CallDirection.REJECTED -> "مرفوضة"
                    com.example.data.model.CallDirection.BLOCKED -> "محظورة"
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

    suspend fun exportJsonBackup(dao: AlHatefDao): String {
        val root = JSONObject()
        root.put("app", "الهاتف")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("blockedRules", JSONArray().apply {
            dao.dumpBlockedRules().forEach {
                put(JSONObject().apply {
                    put("pattern", it.pattern)
                    put("ruleType", it.ruleType)
                    put("category", it.category)
                    put("reason", it.reason)
                    put("isWhitelist", it.isWhitelist)
                    put("isEnabled", it.isEnabled)
                })
            }
        })
        root.put("contactMeta", JSONArray().apply {
            dao.dumpContactMeta().forEach {
                put(JSONObject().apply {
                    put("normalizedNumber", it.normalizedNumber)
                    put("customTag", it.customTag)
                    put("notes", it.notes)
                    put("preferredSim", it.preferredSim)
                    put("crmStage", it.crmStage)
                    put("dealValue", it.dealValue)
                    put("rating", it.rating)
                    put("company", it.company)
                    put("jobTitle", it.jobTitle)
                    put("birthday", it.birthday)
                    put("isArchived", it.isArchived)
                    put("isVaulted", it.isVaulted)
                    put("isEmergencyAllowed", it.isEmergencyAllowed)
                    put("isLocked", it.isLocked)
                    put("periodicContactDays", it.periodicContactDays)
                })
            }
        })
        root.put("callNotes", JSONArray().apply {
            dao.dumpCallNotes().forEach {
                put(JSONObject().apply {
                    put("normalizedNumber", it.normalizedNumber)
                    put("outcome", it.outcome)
                    put("note", it.note)
                    put("createdAt", it.createdAt)
                })
            }
        })
        root.put("reminders", JSONArray().apply {
            dao.dumpReminders().forEach {
                put(JSONObject().apply {
                    put("contactName", it.contactName)
                    put("phoneNumber", it.phoneNumber)
                    put("title", it.title)
                    put("dueAt", it.dueAt)
                    put("isDone", it.isDone)
                    put("priority", it.priority)
                })
            }
        })
        root.put("speedDial", JSONArray().apply {
            dao.dumpSpeedDial().forEach {
                put(JSONObject().apply {
                    put("slotKey", it.slotKey)
                    put("page", it.page)
                    put("slot", it.slot)
                    put("label", it.label)
                    put("phoneNumber", it.phoneNumber)
                })
            }
        })
        root.put("localContacts", JSONArray().apply {
            dao.dumpLocalContacts().forEach {
                put(JSONObject().apply {
                    put("displayName", it.displayName)
                    put("phoneNumber", it.phoneNumber)
                    put("secondaryNumber", it.secondaryNumber)
                    put("email", it.email)
                    put("organization", it.organization)
                    put("jobTitle", it.jobTitle)
                    put("address", it.address)
                    put("birthday", it.birthday)
                    put("notes", it.notes)
                    put("tag", it.tag)
                    put("isStarred", it.isStarred)
                    put("expiresAt", it.expiresAt)
                })
            }
        })
        root.put("quickReplies", JSONArray().apply {
            dao.dumpQuickReplies().forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("body", it.body)
                    put("category", it.category)
                    put("language", it.language)
                    put("isDefault", it.isDefault)
                })
            }
        })
        root.put("ussdCodes", JSONArray().apply {
            dao.dumpUssdCodes().forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("code", it.code)
                    put("carrier", it.carrier)
                    put("description", it.description)
                })
            }
        })
        root.put("automationRules", JSONArray().apply {
            dao.dumpAutomationRules().forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("triggerType", it.triggerType)
                    put("triggerValue", it.triggerValue)
                    put("actionType", it.actionType)
                    put("actionValue", it.actionValue)
                    put("isEnabled", it.isEnabled)
                })
            }
        })
        root.put("campaignItems", JSONArray().apply {
            dao.dumpCampaignItems().forEach {
                put(JSONObject().apply {
                    put("contactName", it.contactName)
                    put("phoneNumber", it.phoneNumber)
                    put("status", it.status)
                    put("note", it.note)
                })
            }
        })
        root.put("customGroups", JSONArray().apply {
            dao.dumpCustomGroups().forEach {
                put(JSONObject().apply {
                    put("name", it.name)
                    put("colorHex", it.colorHex)
                    put("preferredSim", it.preferredSim)
                })
            }
        })
        root.put("callScripts", JSONArray().apply {
            dao.dumpCallScripts().forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("body", it.body)
                    put("category", it.category)
                })
            }
        })
        return root.toString(2)
    }

    suspend fun importJsonBackup(dao: AlHatefDao, json: String): Int {
        val root = JSONObject(json)
        if (root.optString("app") != "الهاتف" && !root.has("blockedRules")) {
            throw IllegalArgumentException("ملف النسخة الاحتياطية غير صالح")
        }
        var count = 0
        val existingRules = dao.dumpBlockedRules().map { "${it.pattern.trim()}|${it.ruleType}|${it.isWhitelist}" }.toMutableSet()
        root.optJSONArray("blockedRules")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val pattern = o.optString("pattern").trim()
                val ruleType = o.optString("ruleType", "EXACT")
                val isWhitelist = o.optBoolean("isWhitelist", false)
                if (pattern.isBlank() || !existingRules.add("$pattern|$ruleType|$isWhitelist")) continue
                dao.upsertBlockedRule(
                    BlockedRuleEntity(
                        pattern = pattern,
                        ruleType = ruleType,
                        category = o.optString("category", "مزعج"),
                        reason = o.optString("reason", ""),
                        isWhitelist = isWhitelist,
                        isEnabled = o.optBoolean("isEnabled", true),
                    )
                )
                count++
            }
        }
        root.optJSONArray("contactMeta")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val norm = o.optString("normalizedNumber").trim()
                if (norm.isBlank()) continue
                dao.upsertContactMeta(
                    ContactMetaEntity(
                        normalizedNumber = norm,
                        customTag = o.optString("customTag", ""),
                        notes = o.optString("notes", ""),
                        preferredSim = o.optInt("preferredSim", 0),
                        crmStage = o.optString("crmStage", "NONE"),
                        dealValue = o.optString("dealValue", ""),
                        rating = o.optInt("rating", 0),
                        company = o.optString("company", ""),
                        jobTitle = o.optString("jobTitle", ""),
                        birthday = o.optString("birthday", ""),
                        isArchived = o.optBoolean("isArchived", false),
                        isVaulted = o.optBoolean("isVaulted", false),
                        isEmergencyAllowed = o.optBoolean("isEmergencyAllowed", false),
                        isLocked = o.optBoolean("isLocked", false),
                        periodicContactDays = o.optInt("periodicContactDays", 0),
                    )
                )
                count++
            }
        }
        val existingGroups = dao.dumpCustomGroups().map { it.name.trim() }.toMutableSet()
        root.optJSONArray("customGroups")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name").trim()
                if (name.isBlank() || !existingGroups.add(name)) continue
                dao.upsertCustomGroup(
                    com.example.data.local.CustomGroupEntity(
                        name = name,
                        colorHex = o.optString("colorHex", "#EE8164"),
                        preferredSim = o.optInt("preferredSim", 0),
                    )
                )
                count++
            }
        }
        val existingScripts = dao.dumpCallScripts().map { "${it.title.trim()}|${it.body.trim()}" }.toMutableSet()
        root.optJSONArray("callScripts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                val body = o.optString("body").trim()
                if (title.isBlank() || body.isBlank() || !existingScripts.add("$title|$body")) continue
                dao.upsertCallScript(
                    com.example.data.local.CallScriptEntity(
                        title = title,
                        body = body,
                        category = o.optString("category", "مبيعات"),
                    )
                )
                count++
            }
        }
        root.optJSONArray("callNotes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val norm = o.optString("normalizedNumber")
                val note = o.optString("note", "")
                if (norm.isBlank() || note.isBlank()) continue
                dao.insertCallNote(
                    CallNoteEntity(
                        normalizedNumber = norm,
                        outcome = o.optString("outcome", "ناجحة"),
                        note = note,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    )
                )
                count++
            }
        }
        root.optJSONArray("reminders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                dao.upsertReminder(
                    ReminderEntity(
                        contactName = o.optString("contactName", ""),
                        phoneNumber = o.optString("phoneNumber", ""),
                        title = o.optString("title", ""),
                        dueAt = o.optLong("dueAt", System.currentTimeMillis()),
                        isDone = o.optBoolean("isDone", false),
                        priority = o.optString("priority", "عادي"),
                    )
                )
                count++
            }
        }
        root.optJSONArray("speedDial")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val slotKey = o.optString("slotKey")
                if (slotKey.isBlank()) continue
                dao.upsertSpeedDial(
                    SpeedDialEntity(
                        slotKey = slotKey,
                        page = o.optInt("page", 1),
                        slot = o.optInt("slot", 0),
                        label = o.optString("label", ""),
                        phoneNumber = o.optString("phoneNumber", ""),
                    )
                )
                count++
            }
        }
        val existingLocals = dao.dumpLocalContacts().map { ArabicPhoneUtils.digitsOnly(it.phoneNumber).takeLast(9) }.toMutableSet()
        root.optJSONArray("localContacts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val phone = o.optString("phoneNumber")
                val phoneKey = ArabicPhoneUtils.digitsOnly(phone).takeLast(9)
                if (phone.isBlank() || (phoneKey.length >= 7 && !existingLocals.add(phoneKey))) continue
                dao.upsertLocalContact(
                    LocalContactEntity(
                        displayName = o.optString("displayName", phone),
                        phoneNumber = phone,
                        secondaryNumber = o.optString("secondaryNumber", ""),
                        email = o.optString("email", ""),
                        organization = o.optString("organization", ""),
                        jobTitle = o.optString("jobTitle", ""),
                        address = o.optString("address", ""),
                        birthday = o.optString("birthday", ""),
                        notes = o.optString("notes", ""),
                        tag = o.optString("tag", ""),
                        isStarred = o.optBoolean("isStarred", false),
                        expiresAt = o.optLong("expiresAt", 0L),
                    )
                )
                count++
            }
        }
        val existingReplies = dao.dumpQuickReplies().map { "${it.title.trim()}|${it.body.trim()}" }.toMutableSet()
        root.optJSONArray("quickReplies")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "قالب").trim()
                val body = o.optString("body").trim()
                if (body.isBlank() || !existingReplies.add("$title|$body")) continue
                dao.upsertQuickReply(
                    QuickReplyEntity(
                        title = title,
                        body = body,
                        category = o.optString("category", "عام"),
                        language = o.optString("language", "ar"),
                        isDefault = o.optBoolean("isDefault", false),
                    )
                )
                count++
            }
        }
        val existingUssd = dao.dumpUssdCodes().map { it.code.trim() }.toMutableSet()
        root.optJSONArray("ussdCodes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val code = o.optString("code").trim()
                if (code.isBlank() || !existingUssd.add(code)) continue
                dao.upsertUssdCode(
                    UssdCodeEntity(
                        title = o.optString("title", code),
                        code = code,
                        carrier = o.optString("carrier", "عام"),
                        description = o.optString("description", ""),
                    )
                )
                count++
            }
        }
        val existingAuto = dao.dumpAutomationRules().map { "${it.title.trim()}|${it.triggerValue.trim()}" }.toMutableSet()
        root.optJSONArray("automationRules")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                val triggerValue = o.optString("triggerValue", "").trim()
                if (title.isBlank() || !existingAuto.add("$title|$triggerValue")) continue
                dao.upsertAutomationRule(
                    com.example.data.local.AutomationRuleEntity(
                        title = title,
                        triggerType = o.optString("triggerType", "TIME_WINDOW"),
                        triggerValue = triggerValue,
                        actionType = o.optString("actionType", "SILENCE"),
                        actionValue = o.optString("actionValue", ""),
                        isEnabled = o.optBoolean("isEnabled", false),
                    )
                )
                count++
            }
        }
        val existingCampaign = dao.dumpCampaignItems().map { ArabicPhoneUtils.digitsOnly(it.phoneNumber).takeLast(9) }.toMutableSet()
        root.optJSONArray("campaignItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val phone = o.optString("phoneNumber")
                val phoneKey = ArabicPhoneUtils.digitsOnly(phone).takeLast(9)
                if (phone.isBlank() || (phoneKey.length >= 7 && !existingCampaign.add(phoneKey))) continue
                dao.upsertCampaignItem(
                    com.example.data.local.CampaignItemEntity(
                        contactName = o.optString("contactName", phone),
                        phoneNumber = phone,
                        status = o.optString("status", "بانتظار الاتصال"),
                        note = o.optString("note", ""),
                    )
                )
                count++
            }
        }
        return count
    }
}
