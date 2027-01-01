package com.example.util

import com.example.data.local.AlHatefDao
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BlockedRuleEntity
import com.example.data.local.CallNoteEntity
import com.example.data.local.CallScriptEntity
import com.example.data.local.CampaignItemEntity
import com.example.data.local.ContactMetaEntity
import com.example.data.local.CustomGroupEntity
import com.example.data.local.LocalContactEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SpeedDialEntity
import com.example.data.local.UssdCodeEntity
import org.json.JSONArray
import org.json.JSONObject

internal object JsonBackupCodec {

    suspend fun exportJsonBackup(dao: AlHatefDao): String = exportJsonObject(dao).toString(2)

    suspend fun exportJsonObject(dao: AlHatefDao): JSONObject {
        val root = JSONObject()
        root.put("app", "الهاتف")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("blockedRules", dao.dumpBlockedRules().toJsonArray {
            put("pattern", it.pattern)
            put("ruleType", it.ruleType)
            put("category", it.category)
            put("reason", it.reason)
            put("isWhitelist", it.isWhitelist)
            put("isEnabled", it.isEnabled)
        })
        root.put("contactMeta", dao.dumpContactMeta().toJsonArray {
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
        root.put("callNotes", dao.dumpCallNotes().toJsonArray {
            put("normalizedNumber", it.normalizedNumber)
            put("outcome", it.outcome)
            put("note", it.note)
            put("createdAt", it.createdAt)
        })
        root.put("reminders", dao.dumpReminders().toJsonArray {
            put("contactName", it.contactName)
            put("phoneNumber", it.phoneNumber)
            put("title", it.title)
            put("dueAt", it.dueAt)
            put("isDone", it.isDone)
            put("priority", it.priority)
            put("repeatRule", it.repeatRule)
            put("preferredSim", it.preferredSim)
        })
        root.put("speedDial", dao.dumpSpeedDial().toJsonArray {
            put("slotKey", it.slotKey)
            put("page", it.page)
            put("slot", it.slot)
            put("label", it.label)
            put("phoneNumber", it.phoneNumber)
        })
        root.put("localContacts", dao.dumpLocalContacts().toJsonArray {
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
        root.put("quickReplies", dao.dumpQuickReplies().toJsonArray {
            put("title", it.title)
            put("body", it.body)
            put("category", it.category)
            put("language", it.language)
            put("isDefault", it.isDefault)
        })
        root.put("ussdCodes", dao.dumpUssdCodes().toJsonArray {
            put("title", it.title)
            put("code", it.code)
            put("carrier", it.carrier)
            put("description", it.description)
        })
        root.put("automationRules", dao.dumpAutomationRules().toJsonArray {
            put("title", it.title)
            put("triggerType", it.triggerType)
            put("triggerValue", it.triggerValue)
            put("actionType", it.actionType)
            put("actionValue", it.actionValue)
            put("isEnabled", it.isEnabled)
        })
        root.put("campaignItems", dao.dumpCampaignItems().toJsonArray {
            put("campaignName", it.campaignName)
            put("contactName", it.contactName)
            put("phoneNumber", it.phoneNumber)
            put("status", it.status)
            put("note", it.note)
            put("attempts", it.attempts)
        })
        root.put("customGroups", dao.dumpCustomGroups().toJsonArray {
            put("name", it.name)
            put("colorHex", it.colorHex)
            put("preferredSim", it.preferredSim)
        })
        root.put("callScripts", dao.dumpCallScripts().toJsonArray {
            put("title", it.title)
            put("body", it.body)
            put("category", it.category)
        })
        return root
    }

    suspend fun importJsonBackup(
        dao: AlHatefDao,
        json: String,
        onReminderRestored: ((ReminderEntity) -> Unit)? = null,
    ): Int = importJsonObject(dao, JSONObject(json), onReminderRestored)

    suspend fun importJsonObject(
        dao: AlHatefDao,
        root: JSONObject,
        onReminderRestored: ((ReminderEntity) -> Unit)? = null,
    ): Int {
        if (root.optString("app") != "الهاتف" && !root.has("blockedRules")) {
            throw IllegalArgumentException("ملف النسخة الاحتياطية غير صالح")
        }
        var count = 0
        count += importBlockedRules(dao, root.optJSONArray("blockedRules"))
        count += importContactMeta(dao, root.optJSONArray("contactMeta"))
        count += importCustomGroups(dao, root.optJSONArray("customGroups"))
        count += importCallScripts(dao, root.optJSONArray("callScripts"))
        count += importCallNotes(dao, root.optJSONArray("callNotes"))
        count += importReminders(dao, root.optJSONArray("reminders"), onReminderRestored)
        count += importSpeedDial(dao, root.optJSONArray("speedDial"))
        count += importLocalContacts(dao, root.optJSONArray("localContacts"))
        count += importQuickReplies(dao, root.optJSONArray("quickReplies"))
        count += importUssdCodes(dao, root.optJSONArray("ussdCodes"))
        count += importAutomationRules(dao, root.optJSONArray("automationRules"))
        count += importCampaignItems(dao, root.optJSONArray("campaignItems"))
        return count
    }

    private inline fun <T> List<T>.toJsonArray(fill: JSONObject.(T) -> Unit): JSONArray =
        JSONArray().apply { forEach { item -> put(JSONObject().apply { fill(item) }) } }

    private inline fun JSONArray?.forEachObject(block: (JSONObject) -> Unit) {
        if (this == null) return
        for (i in 0 until length()) optJSONObject(i)?.let(block)
    }

    private suspend fun importBlockedRules(dao: AlHatefDao, arr: JSONArray?): Int {
        val existing = dao.dumpBlockedRules().map { "${it.pattern.trim()}|${it.ruleType}|${it.isWhitelist}" }.toMutableSet()
        var count = 0
        arr.forEachObject { o ->
            val pattern = o.optString("pattern").trim()
            val ruleType = o.optString("ruleType", "EXACT")
            val isWhitelist = o.optBoolean("isWhitelist", false)
            if (pattern.isNotBlank() && existing.add("$pattern|$ruleType|$isWhitelist")) {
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
        return count
    }

    private suspend fun importContactMeta(dao: AlHatefDao, arr: JSONArray?): Int {
        var count = 0
        arr.forEachObject { o ->
            val norm = o.optString("normalizedNumber").trim()
            if (norm.isNotBlank()) {
                dao.upsertContactMeta(
                    ContactMetaEntity(
                        normalizedNumber = norm,
                        customTag = o.optString("customTag", ""),
                        notes = o.optString("notes", ""),
                        preferredSim = o.optInt("preferredSim", 0).coerceIn(0, 2),
                        crmStage = o.optString("crmStage", "NONE"),
                        dealValue = o.optString("dealValue", ""),
                        rating = o.optInt("rating", 0).coerceIn(0, 5),
                        company = o.optString("company", ""),
                        jobTitle = o.optString("jobTitle", ""),
                        birthday = o.optString("birthday", ""),
                        isArchived = o.optBoolean("isArchived", false),
                        isVaulted = o.optBoolean("isVaulted", false),
                        isEmergencyAllowed = o.optBoolean("isEmergencyAllowed", false),
                        isLocked = o.optBoolean("isLocked", false),
                        periodicContactDays = o.optInt("periodicContactDays", 0).coerceIn(0, 365),
                    )
                )
                count++
            }
        }
        return count
    }

    private suspend fun importCustomGroups(dao: AlHatefDao, arr: JSONArray?): Int {
        val existing = dao.dumpCustomGroups().map { it.name.trim() }.toMutableSet()
        var count = 0
        arr.forEachObject { o ->
            val name = o.optString("name").trim()
            if (name.isNotBlank() && existing.add(name)) {
                dao.upsertCustomGroup(
                    CustomGroupEntity(
                        name = name,
                        colorHex = o.optString("colorHex", "#EE8164"),
                        preferredSim = o.optInt("preferredSim", 0).coerceIn(0, 2),
                    )
                )
                count++
            }
        }
        return count
    }

    private suspend fun importCallScripts(dao: AlHatefDao, arr: JSONArray?): Int {
        val existing = dao.dumpCallScripts().map { "${it.title.trim()}|${it.body.trim()}" }.toMutableSet()
        var count = 0
        arr.forEachObject { o ->
            val title = o.optString("title").trim()
            val body = o.optString("body").trim()
            if (title.isNotBlank() && body.isNotBlank() && existing.add("$title|$body")) {
                dao.upsertCallScript(
                    CallScriptEntity(title = title, body = body, category = o.optString("category", "مبيعات"))
                )
                count++
            }
        }
        return count
    }

    private suspend fun importCallNotes(dao: AlHatefDao, arr: JSONArray?): Int {
        val existingNotes = dao.dumpCallNotes()
        val existingWithTs = existingNotes.map { "${it.normalizedNumber.trim()}|${it.note.trim()}|${it.createdAt}" }.toMutableSet()
        val existingText = existingNotes.map { "${it.normalizedNumber.trim()}|${it.note.trim()}" }.toMutableSet()
        val now = System.currentTimeMillis()
        var count = 0
        arr.forEachObject { o ->
            val norm = o.optString("normalizedNumber").trim()
            val note = o.optString("note", "").trim()
            val hasTs = o.has("createdAt") && o.optLong("createdAt", 0L) > 0L
            val createdAt = if (hasTs) o.optLong("createdAt", now) else now
            val isNew = if (hasTs) existingWithTs.add("$norm|$note|$createdAt") else existingText.add("$norm|$note")
            if (norm.isNotBlank() && note.isNotBlank() && isNew) {
                if (hasTs) existingText.add("$norm|$note")
                dao.insertCallNote(
                    CallNoteEntity(
                        normalizedNumber = norm,
                        outcome = o.optString("outcome", "ناجحة"),
                        note = note,
                        createdAt = createdAt,
                    )
                )
                count++
            }
        }
        return count
    }

    private suspend fun importReminders(
        dao: AlHatefDao,
        arr: JSONArray?,
        onReminderRestored: ((ReminderEntity) -> Unit)? = null,
    ): Int {
        val existing = dao.dumpReminders().map { "${it.phoneNumber.trim()}|${it.title.trim()}|${it.dueAt}" }.toMutableSet()
        val now = System.currentTimeMillis()
        var count = 0
        arr.forEachObject { o ->
            val phone = o.optString("phoneNumber", "").trim()
            val title = o.optString("title", "").trim()
            val rawDueAt = o.optLong("dueAt", now)
            val dueAt = if (rawDueAt > 0L) rawDueAt else now
            if ((phone.isNotBlank() || title.isNotBlank()) && existing.add("$phone|$title|$dueAt")) {
                val entity = ReminderEntity(
                    contactName = o.optString("contactName", ""),
                    phoneNumber = phone,
                    title = title,
                    dueAt = dueAt,
                    isDone = o.optBoolean("isDone", false),
                    priority = o.optString("priority", "عادي"),
                    repeatRule = o.optString("repeatRule", "NONE"),
                    preferredSim = o.optInt("preferredSim", 0).coerceIn(0, 2),
                )
                val newId = dao.upsertReminder(entity)
                if (!entity.isDone && entity.dueAt > now) {
                    onReminderRestored?.invoke(entity.copy(id = newId))
                }
                count++
            }
        }
        return count
    }

    private suspend fun importSpeedDial(dao: AlHatefDao, arr: JSONArray?): Int {
        var count = 0
        arr.forEachObject { o ->
            val slotKey = o.optString("slotKey").trim()
            val phone = o.optString("phoneNumber", "").trim()
            if (slotKey.isNotBlank() && phone.isNotBlank()) {
                dao.upsertSpeedDial(
                    SpeedDialEntity(
                        slotKey = slotKey,
                        page = o.optInt("page", 1).coerceIn(1, 10),
                        slot = o.optInt("slot", 0).coerceIn(0, 99),
                        label = o.optString("label", ""),
                        phoneNumber = phone,
                    )
                )
                count++
            }
        }
        return count
    }

    private suspend fun importLocalContacts(dao: AlHatefDao, arr: JSONArray?): Int {
        val existing = dao.dumpLocalContacts().map { ArabicPhoneUtils.digitsOnly(it.phoneNumber).takeLast(9) }.toMutableSet()
        var count = 0
        arr.forEachObject { o ->
            val phone = o.optString("phoneNumber")
            val phoneKey = ArabicPhoneUtils.digitsOnly(phone).takeLast(9)
            if (phone.isNotBlank() && (phoneKey.length < 7 || existing.add(phoneKey))) {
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
        return count
    }

    private suspend fun importQuickReplies(dao: AlHatefDao, arr: JSONArray?): Int {
        val existing = dao.dumpQuickReplies().map { "${it.title.trim()}|${it.body.trim()}" }.toMutableSet()
        var count = 0
        arr.forEachObject { o ->
            val title = o.optString("title", "قالب").trim()
            val body = o.optString("body").trim()
            if (body.isNotBlank() && existing.add("$title|$body")) {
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
        return count
    }

    private suspend fun importUssdCodes(dao: AlHatefDao, arr: JSONArray?): Int {
        val existing = dao.dumpUssdCodes().map { it.code.trim() }.toMutableSet()
        var count = 0
        arr.forEachObject { o ->
            val code = o.optString("code").trim()
            if (code.isNotBlank() && existing.add(code)) {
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
        return count
    }

    private suspend fun importAutomationRules(dao: AlHatefDao, arr: JSONArray?): Int {
        val existing = dao.dumpAutomationRules().map { "${it.title.trim()}|${it.triggerValue.trim()}" }.toMutableSet()
        var count = 0
        arr.forEachObject { o ->
            val title = o.optString("title").trim()
            val triggerValue = o.optString("triggerValue", "").trim()
            if (title.isNotBlank() && existing.add("$title|$triggerValue")) {
                dao.upsertAutomationRule(
                    AutomationRuleEntity(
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
        return count
    }

    private suspend fun importCampaignItems(dao: AlHatefDao, arr: JSONArray?): Int {
        val existing = dao.dumpCampaignItems()
            .map { "${it.campaignName.trim()}|${ArabicPhoneUtils.digitsOnly(it.phoneNumber).takeLast(9)}" }
            .toMutableSet()
        var count = 0
        arr.forEachObject { o ->
            val campaignName = o.optString("campaignName", "حملة المتابعة").trim().ifBlank { "حملة المتابعة" }
            val rawPhone = o.optString("phoneNumber")
            val phone = ArabicPhoneUtils.cleanDialInput(rawPhone).ifBlank { rawPhone.trim() }
            val phoneKey = ArabicPhoneUtils.digitsOnly(phone).takeLast(9)
            val rawStatus = o.optString("status", "PENDING").trim()
            val validStatus = if (rawStatus in setOf("PENDING", "NO_ANSWER", "BUSY", "ANSWERED", "SKIPPED")) rawStatus else "PENDING"
            if (phone.isNotBlank() && (phoneKey.length < 7 || existing.add("$campaignName|$phoneKey"))) {
                dao.upsertCampaignItem(
                    CampaignItemEntity(
                        campaignName = campaignName,
                        contactName = o.optString("contactName", phone),
                        phoneNumber = phone,
                        status = validStatus,
                        note = o.optString("note", ""),
                        attempts = o.optInt("attempts", 0).coerceAtLeast(0),
                    )
                )
                count++
            }
        }
        return count
    }
}
