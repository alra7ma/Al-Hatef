package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AlHatefDao {
    // Blocked Rules
    @Query("SELECT * FROM blocked_rules ORDER BY createdAt DESC")
    fun observeBlockedRules(): Flow<List<BlockedRuleEntity>>

    @Query("SELECT * FROM blocked_rules WHERE isEnabled = 1")
    suspend fun getEnabledBlockedRules(): List<BlockedRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedRule(rule: BlockedRuleEntity): Long

    @Query("DELETE FROM blocked_rules WHERE id = :id")
    suspend fun deleteBlockedRule(id: Long)

    @Query("UPDATE blocked_rules SET hitCount = hitCount + 1 WHERE id = :id")
    suspend fun incrementBlockHit(id: Long)

    // Blocked Events Log
    @Query("SELECT * FROM blocked_events ORDER BY timestamp DESC LIMIT 200")
    fun observeBlockedEvents(): Flow<List<BlockedEventEntity>>

    @Insert
    suspend fun insertBlockedEvent(event: BlockedEventEntity)

    @Query("DELETE FROM blocked_events")
    suspend fun clearBlockedEvents()

    @Query("DELETE FROM blocked_events WHERE id NOT IN (SELECT id FROM blocked_events ORDER BY timestamp DESC LIMIT 500)")
    suspend fun pruneOldBlockedEvents()

    // Contact Meta
    @Query("SELECT * FROM contact_meta")
    fun observeAllContactMeta(): Flow<List<ContactMetaEntity>>

    @Query("SELECT * FROM contact_meta WHERE normalizedNumber = :num LIMIT 1")
    suspend fun getContactMeta(num: String): ContactMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContactMeta(meta: ContactMetaEntity)

    @Query("UPDATE contact_meta SET customTag = :newTag WHERE customTag = :oldTag")
    suspend fun renameTagInMeta(oldTag: String, newTag: String)

    @Query("UPDATE contact_meta SET customTag = '' WHERE customTag = :oldTag")
    suspend fun clearTagInMeta(oldTag: String)

    // Call Notes
    @Query("SELECT * FROM call_notes ORDER BY createdAt DESC")
    fun observeAllCallNotes(): Flow<List<CallNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallNote(note: CallNoteEntity): Long

    @Query("DELETE FROM call_notes WHERE id = :id")
    suspend fun deleteCallNote(id: Long)

    // Reminders
    @Query("SELECT * FROM reminders ORDER BY isDone ASC, dueAt ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE isDone = 0 AND dueAt > :now ORDER BY dueAt ASC")
    suspend fun getPendingReminders(now: Long): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity): Long

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: Long): ReminderEntity?

    @Query("UPDATE reminders SET dueAt = :dueAt, isDone = 0 WHERE id = :id")
    suspend fun rescheduleReminderDueAt(id: Long, dueAt: Long)

    @Query("UPDATE reminders SET isDone = :done WHERE id = :id")
    suspend fun setReminderDone(id: Long, done: Boolean)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: Long)

    // Speed Dial
    @Query("SELECT * FROM speed_dial ORDER BY page ASC, slot ASC")
    fun observeSpeedDial(): Flow<List<SpeedDialEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSpeedDial(entry: SpeedDialEntity)

    @Query("DELETE FROM speed_dial WHERE slotKey = :slotKey")
    suspend fun deleteSpeedDial(slotKey: String)

    // Quick Replies
    @Query("SELECT * FROM quick_replies ORDER BY isDefault DESC, id ASC")
    fun observeQuickReplies(): Flow<List<QuickReplyEntity>>

    @Query("SELECT COUNT(*) FROM quick_replies")
    suspend fun countQuickReplies(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuickReply(reply: QuickReplyEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuickReplies(replies: List<QuickReplyEntity>)

    @Query("DELETE FROM quick_replies WHERE id = :id")
    suspend fun deleteQuickReply(id: Long)

    // USSD Codes
    @Query("SELECT * FROM ussd_codes ORDER BY carrier ASC, id ASC")
    fun observeUssdCodes(): Flow<List<UssdCodeEntity>>

    @Query("SELECT COUNT(*) FROM ussd_codes")
    suspend fun countUssdCodes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUssdCode(code: UssdCodeEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUssdCodes(codes: List<UssdCodeEntity>)

    @Query("DELETE FROM ussd_codes WHERE id = :id")
    suspend fun deleteUssdCode(id: Long)

    // Automation Rules
    @Query("SELECT * FROM automation_rules ORDER BY id DESC")
    fun observeAutomationRules(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules WHERE isEnabled = 1")
    suspend fun getEnabledAutomationRules(): List<AutomationRuleEntity>

    @Query("SELECT COUNT(*) FROM automation_rules")
    suspend fun countAutomationRules(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAutomationRule(rule: AutomationRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAutomationRules(rules: List<AutomationRuleEntity>)

    @Query("UPDATE automation_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setAutomationRuleEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteAutomationRule(id: Long)

    // Call Log Flags
    @Query("SELECT * FROM call_log_flags")
    fun observeCallLogFlags(): Flow<List<CallLogFlagEntity>>

    @Query("SELECT * FROM call_log_flags WHERE callKey = :key LIMIT 1")
    suspend fun getCallLogFlag(key: String): CallLogFlagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCallLogFlag(flag: CallLogFlagEntity)

    // Campaign / Call Queue
    @Query("SELECT * FROM campaign_items ORDER BY CASE status WHEN 'PENDING' THEN 0 WHEN 'NO_ANSWER' THEN 1 WHEN 'BUSY' THEN 2 WHEN 'ANSWERED' THEN 3 ELSE 4 END, updatedAt DESC")
    fun observeCampaignItems(): Flow<List<CampaignItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCampaignItem(item: CampaignItemEntity): Long

    @Query("DELETE FROM campaign_items WHERE id = :id")
    suspend fun deleteCampaignItem(id: Long)

    // Emergency Card
    @Query("SELECT * FROM emergency_card WHERE id = 1 LIMIT 1")
    fun observeEmergencyCard(): Flow<EmergencyCardEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmergencyCard(card: EmergencyCardEntity)

    // Local Contacts
    @Query("SELECT * FROM local_contacts ORDER BY isStarred DESC, displayName ASC")
    fun observeLocalContacts(): Flow<List<LocalContactEntity>>

    @Query("SELECT * FROM local_contacts WHERE id = :id LIMIT 1")
    suspend fun getLocalContactById(id: Long): LocalContactEntity?

    @Query(
        """
        SELECT * FROM local_contacts
        WHERE REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(phoneNumber, ' ', ''), '-', ''), '(', ''), ')', ''), '+', ''), '.', ''), '/', '') LIKE '%' || :suffix
           OR (secondaryNumber != '' AND REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(secondaryNumber, ' ', ''), '-', ''), '(', ''), ')', ''), '+', ''), '.', ''), '/', '') LIKE '%' || :suffix)
           OR phoneNumber GLOB '*[٠-٩۰-۹]*'
           OR (secondaryNumber != '' AND secondaryNumber GLOB '*[٠-٩۰-۹]*')
        """
    )
    suspend fun findLocalContactsBySuffix(suffix: String): List<LocalContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalContact(contact: LocalContactEntity): Long

    @Query("DELETE FROM local_contacts WHERE id = :id")
    suspend fun deleteLocalContact(id: Long)

    @Query("DELETE FROM local_contacts WHERE expiresAt > 0 AND expiresAt < :now")
    suspend fun purgeExpiredLocalContacts(now: Long)

    @Query("UPDATE local_contacts SET tag = :newTag WHERE tag = :oldTag")
    suspend fun renameTagInLocal(oldTag: String, newTag: String)

    @Query("UPDATE local_contacts SET tag = '' WHERE tag = :oldTag")
    suspend fun clearTagInLocal(oldTag: String)

    // Custom Groups
    @Query("SELECT * FROM custom_groups ORDER BY name ASC")
    fun observeCustomGroups(): Flow<List<CustomGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomGroup(group: CustomGroupEntity): Long

    @Query("DELETE FROM custom_groups WHERE id = :id")
    suspend fun deleteCustomGroup(id: Long)

    // Call Scripts
    @Query("SELECT * FROM call_scripts ORDER BY id DESC")
    fun observeCallScripts(): Flow<List<CallScriptEntity>>

    @Query("SELECT COUNT(*) FROM call_scripts")
    suspend fun countCallScripts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCallScript(script: CallScriptEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCallScripts(scripts: List<CallScriptEntity>)

    @Query("DELETE FROM call_scripts WHERE id = :id")
    suspend fun deleteCallScript(id: Long)

    // Full snapshot export / clear
    @Query("SELECT * FROM blocked_rules") suspend fun dumpBlockedRules(): List<BlockedRuleEntity>
    @Query("SELECT * FROM contact_meta") suspend fun dumpContactMeta(): List<ContactMetaEntity>
    @Query("SELECT * FROM call_notes") suspend fun dumpCallNotes(): List<CallNoteEntity>
    @Query("SELECT * FROM reminders") suspend fun dumpReminders(): List<ReminderEntity>
    @Query("SELECT * FROM speed_dial") suspend fun dumpSpeedDial(): List<SpeedDialEntity>
    @Query("SELECT * FROM quick_replies") suspend fun dumpQuickReplies(): List<QuickReplyEntity>
    @Query("SELECT * FROM ussd_codes") suspend fun dumpUssdCodes(): List<UssdCodeEntity>
    @Query("SELECT * FROM automation_rules") suspend fun dumpAutomationRules(): List<AutomationRuleEntity>
    @Query("SELECT * FROM campaign_items") suspend fun dumpCampaignItems(): List<CampaignItemEntity>
    @Query("SELECT * FROM local_contacts") suspend fun dumpLocalContacts(): List<LocalContactEntity>
    @Query("SELECT * FROM custom_groups") suspend fun dumpCustomGroups(): List<CustomGroupEntity>
    @Query("SELECT * FROM call_scripts") suspend fun dumpCallScripts(): List<CallScriptEntity>
    @Query("SELECT * FROM blocked_events ORDER BY timestamp DESC") suspend fun dumpBlockedEvents(): List<BlockedEventEntity>
    @Query("SELECT * FROM call_log_flags") suspend fun dumpCallLogFlags(): List<CallLogFlagEntity>
    @Query("SELECT * FROM emergency_card WHERE id = 1 LIMIT 1") suspend fun dumpEmergencyCard(): EmergencyCardEntity?

    @Query("DELETE FROM blocked_rules") suspend fun clearBlockedRules()
    @Query("DELETE FROM contact_meta") suspend fun clearContactMeta()
    @Query("DELETE FROM call_notes") suspend fun clearCallNotes()
    @Query("DELETE FROM reminders") suspend fun clearReminders()
    @Query("DELETE FROM speed_dial") suspend fun clearSpeedDial()
    @Query("DELETE FROM campaign_items") suspend fun clearCampaignItems()
    @Query("DELETE FROM local_contacts") suspend fun clearLocalContacts()
    @Query("DELETE FROM custom_groups") suspend fun clearCustomGroups()
    @Query("DELETE FROM call_scripts") suspend fun clearCallScripts()
}
