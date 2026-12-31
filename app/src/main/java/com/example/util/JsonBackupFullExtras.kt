package com.example.util

import com.example.data.local.AlHatefDao
import com.example.data.local.BlockedEventEntity
import com.example.data.local.CallLogFlagEntity
import com.example.data.local.EmergencyCardEntity
import com.example.data.local.LocalContactEntity
import com.example.data.model.AppSettings
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.data.prefs.PreferencesManager
import org.json.JSONArray
import org.json.JSONObject

internal object JsonBackupFullExtras {

    suspend fun exportCompleteBackup(
        dao: AlHatefDao,
        prefs: PreferencesManager,
        contacts: List<ContactEntry>,
        callLogs: List<CallLogEntry>,
        includePinHashes: Boolean = true,
    ): String {
        val root = JsonBackupCodec.exportJsonObject(dao)
        root.put("version", 3)
        root.put("settings", SettingsJsonCodec.encode(prefs.current(), includePinHashes = includePinHashes))

        val flagsArr = JSONArray()
        dao.dumpCallLogFlags().forEach { f ->
            flagsArr.put(
                JSONObject().apply {
                    put("callKey", f.callKey)
                    put("isPinned", f.isPinned)
                    put("isStarred", f.isStarred)
                    put("callbackDone", f.callbackDone)
                }
            )
        }
        root.put("callLogFlags", flagsArr)

        val blockedEventsArr = JSONArray()
        dao.dumpBlockedEvents().forEach { ev ->
            blockedEventsArr.put(
                JSONObject().apply {
                    put("number", ev.number)
                    put("reason", ev.reason)
                    put("timestamp", ev.timestamp)
                }
            )
        }
        root.put("blockedEvents", blockedEventsArr)

        dao.dumpEmergencyCard()?.let { card ->
            root.put(
                "emergencyCard",
                JSONObject().apply {
                    put("fullName", card.fullName)
                    put("bloodType", card.bloodType)
                    put("allergies", card.allergies)
                    put("conditions", card.conditions)
                    put("medications", card.medications)
                    put("contact1Name", card.contact1Name)
                    put("contact1Phone", card.contact1Phone)
                    put("contact2Name", card.contact2Name)
                    put("contact2Phone", card.contact2Phone)
                }
            )
        }

        val logsArr = JSONArray()
        callLogs.forEach { log ->
            logsArr.put(
                JSONObject().apply {
                    put("number", log.number)
                    put("cachedName", log.cachedName.orEmpty())
                    put("direction", log.direction.name)
                    put("timestamp", log.timestamp)
                    put("durationSec", log.durationSec)
                    put("simSlot", log.simSlot)
                    put("note", log.note)
                }
            )
        }
        root.put("callLogsSnapshot", logsArr)

        val contactsArr = JSONArray()
        contacts.filter { !it.isLocalOnly }.forEach { c ->
            contactsArr.put(
                JSONObject().apply {
                    put("displayName", c.displayName)
                    put("primaryNumber", c.primaryNumber)
                    put("email", c.email)
                    put("organization", c.organization)
                    put("jobTitle", c.jobTitle)
                    put("address", c.address)
                    put("birthday", c.birthday)
                    put("notes", c.notes)
                    put("tag", c.customTag)
                    put("isStarred", c.isStarred)
                }
            )
        }
        root.put("systemContactsSnapshot", contactsArr)

        return if (callLogs.size > 2000) root.toString() else root.toString(2)
    }

    suspend fun importCompleteBackup(
        dao: AlHatefDao,
        prefs: PreferencesManager,
        json: String,
        onReminderRestored: ((com.example.data.local.ReminderEntity) -> Unit)? = null,
        existingSystemKeys: Set<String> = emptySet(),
    ): Int {
        val root = JSONObject(json)
        var count = JsonBackupCodec.importJsonObject(dao, root, onReminderRestored)

        root.optJSONObject("settings")?.let { sObj ->
            prefs.update { cur -> SettingsJsonCodec.decode(sObj, cur) }
            count++
        }

        root.optJSONArray("callLogFlags")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("callKey").trim()
                if (key.isNotBlank()) {
                    dao.upsertCallLogFlag(
                        CallLogFlagEntity(
                            callKey = key,
                            isPinned = o.optBoolean("isPinned", false),
                            isStarred = o.optBoolean("isStarred", false),
                            callbackDone = o.optBoolean("callbackDone", false),
                        )
                    )
                    count++
                }
            }
        }

        root.optJSONArray("blockedEvents")?.let { arr ->
            val existingRows = dao.dumpBlockedEvents()
            val existingWithTs = existingRows.map { "${it.number}|${it.timestamp}" }.toMutableSet()
            val existingNoTs = existingRows.map { "${it.number}|${it.reason}" }.toMutableSet()
            val now = System.currentTimeMillis()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val num = o.optString("number")
                val reason = o.optString("reason", "")
                val ts = o.optLong("timestamp", 0L)
                val finalTs = if (ts > 0L) ts else now
                val isNew = if (ts > 0L) existingWithTs.add("$num|$finalTs") else existingNoTs.add("$num|$reason")
                if (num.isNotBlank() && isNew) {
                    if (ts > 0L) existingNoTs.add("$num|$reason") else existingWithTs.add("$num|$finalTs")
                    dao.insertBlockedEvent(
                        BlockedEventEntity(
                            number = num,
                            reason = reason,
                            timestamp = finalTs,
                        )
                    )
                    count++
                }
            }
        }

        root.optJSONObject("emergencyCard")?.let { o ->
            dao.upsertEmergencyCard(
                EmergencyCardEntity(
                    id = 1,
                    fullName = o.optString("fullName", ""),
                    bloodType = o.optString("bloodType", ""),
                    allergies = o.optString("allergies", ""),
                    conditions = o.optString("conditions", ""),
                    medications = o.optString("medications", ""),
                    contact1Name = o.optString("contact1Name", ""),
                    contact1Phone = o.optString("contact1Phone", ""),
                    contact2Name = o.optString("contact2Name", ""),
                    contact2Phone = o.optString("contact2Phone", ""),
                )
            )
            count++
        }

        // Restore system contacts snapshot into local_contacts ONLY if not already present (zero duplicates)
        root.optJSONArray("systemContactsSnapshot")?.let { arr ->
            val existingKeys = (dao.dumpLocalContacts().map { ArabicPhoneUtils.digitsOnly(it.phoneNumber).takeLast(9) } + existingSystemKeys).toMutableSet()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val phone = o.optString("primaryNumber")
                val key = ArabicPhoneUtils.digitsOnly(phone).takeLast(9)
                if (phone.isNotBlank() && key.length >= 7 && existingKeys.add(key)) {
                    dao.upsertLocalContact(
                        LocalContactEntity(
                            displayName = o.optString("displayName", phone),
                            phoneNumber = phone,
                            email = o.optString("email", ""),
                            organization = o.optString("organization", ""),
                            jobTitle = o.optString("jobTitle", ""),
                            address = o.optString("address", ""),
                            birthday = o.optString("birthday", ""),
                            notes = o.optString("notes", ""),
                            tag = o.optString("tag", ""),
                            isStarred = o.optBoolean("isStarred", false),
                        )
                    )
                    count++
                }
            }
        }

        return count
    }
}
