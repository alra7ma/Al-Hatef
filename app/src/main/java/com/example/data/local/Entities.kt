package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "blocked_rules",
    indices = [Index(value = ["isEnabled"])],
)
data class BlockedRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val ruleType: String = "EXACT", // EXACT, PREFIX, CONTAINS, ENDS_WITH, COUNTRY
    val category: String = "مزعج",
    val reason: String = "",
    val isWhitelist: Boolean = false,
    val isEnabled: Boolean = true,
    val hitCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "contact_meta")
data class ContactMetaEntity(
    @PrimaryKey val normalizedNumber: String,
    val customTag: String = "",
    val notes: String = "",
    val preferredSim: Int = 0,
    val crmStage: String = "NONE",
    val dealValue: String = "",
    val rating: Int = 0,
    val company: String = "",
    val jobTitle: String = "",
    val birthday: String = "",
    val isArchived: Boolean = false,
    val isVaulted: Boolean = false,
    val isEmergencyAllowed: Boolean = false,
    val isLocked: Boolean = false,
    val periodicContactDays: Int = 0,
    val lastContactedOverride: Long = 0,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "call_notes",
    indices = [Index(value = ["createdAt"]), Index(value = ["normalizedNumber"])],
)
data class CallNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedNumber: String,
    val callLogId: Long = -1,
    val outcome: String = "ناجحة",
    val note: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "reminders",
    indices = [Index(value = ["isDone", "dueAt"])],
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactName: String,
    val phoneNumber: String,
    val title: String,
    val dueAt: Long,
    val isDone: Boolean = false,
    val priority: String = "عادي",
    val repeatRule: String = "NONE", // NONE, DAILY, WEEKLY, MONTHLY
    val preferredSim: Int = 0, // 0 = default, 1 = SIM 1, 2 = SIM 2
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "speed_dial")
data class SpeedDialEntity(
    @PrimaryKey val slotKey: String, // e.g., "1_1" = page 1, slot 1
    val page: Int = 1,
    val slot: Int,
    val label: String,
    val phoneNumber: String,
)

@Entity(tableName = "quick_replies")
data class QuickReplyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String = "عام",
    val language: String = "ar",
    val isDefault: Boolean = false,
)

@Entity(tableName = "ussd_codes")
data class UssdCodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val code: String,
    val carrier: String = "عام",
    val description: String = "",
)

@Entity(
    tableName = "automation_rules",
    indices = [Index(value = ["isEnabled"])],
)
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val triggerType: String, // TIME_RANGE, GROUP, BATTERY_LOW, BLUETOOTH, MISSED_REPEAT, INTERNATIONAL
    val triggerValue: String,
    val actionType: String, // SILENCE, USE_SIM2, FLASH_VIP, AUTO_SPEAKER, ANNOUNCE, AUTO_REPLY, REMIND
    val actionValue: String,
    val isEnabled: Boolean = true,
    val lastTriggeredAt: Long = 0,
)

@Entity(tableName = "call_log_flags")
data class CallLogFlagEntity(
    @PrimaryKey val callKey: String,
    val isPinned: Boolean = false,
    val isStarred: Boolean = false,
    val callbackDone: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "campaign_items")
data class CampaignItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val campaignName: String = "حملة المتابعة",
    val contactName: String,
    val phoneNumber: String,
    val status: String = "PENDING", // PENDING, ANSWERED, NO_ANSWER, BUSY, DONE
    val attempts: Int = 0,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "emergency_card")
data class EmergencyCardEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "",
    val bloodType: String = "",
    val allergies: String = "",
    val medications: String = "",
    val conditions: String = "",
    val contact1Name: String = "",
    val contact1Phone: String = "",
    val contact2Name: String = "",
    val contact2Phone: String = "",
)

@Entity(
    tableName = "local_contacts",
    indices = [Index(value = ["expiresAt"])],
)
data class LocalContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val phoneNumber: String,
    val secondaryNumber: String = "",
    val email: String = "",
    val organization: String = "",
    val jobTitle: String = "",
    val address: String = "",
    val birthday: String = "",
    val notes: String = "",
    val tag: String = "",
    val photoUri: String? = null,
    val isStarred: Boolean = false,
    val expiresAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "blocked_events",
    indices = [Index(value = ["timestamp"])],
)
data class BlockedEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_groups")
data class CustomGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String = "#EE8164",
    val preferredSim: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "call_scripts")
data class CallScriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String = "مبيعات",
    val createdAt: Long = System.currentTimeMillis(),
)
