package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AlHatefDatabase
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.CallScriptEntity
import com.example.data.local.CustomGroupEntity
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.CallDirection
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.util.ArabicPhoneUtils
import com.example.util.BackupCryptoUtils
import com.example.util.VcfCsvBackupUtils
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlHatefCoreVerificationTest {

    @Test
    fun `app name is Arabic AlHatef`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("الهاتف", context.getString(R.string.app_name))
    }

    @Test
    fun `eastern digits and dial cleaning work accurately`() {
        assertEquals("01012345678", ArabicPhoneUtils.convertEasternDigits("٠١٠١٢٣٤٥٦٧٨"))
        assertEquals("0559876543", ArabicPhoneUtils.convertEasternDigits("۰۵۵۹۸۷۶۵۴۳"))
        assertEquals("*100#,2;9", ArabicPhoneUtils.cleanDialInput("*١٠٠# , 2 ; 9 abc"))
        assertEquals("+201012345678", ArabicPhoneUtils.togglePlusAnd00("00201012345678"))
        assertEquals("00201012345678", ArabicPhoneUtils.togglePlusAnd00("+201012345678"))
    }

    @Test
    fun `number matching handles local and international formats`() {
        assertTrue(ArabicPhoneUtils.numbersMatch("+201012345678", "01012345678"))
        assertTrue(ArabicPhoneUtils.numbersMatch("00966501234567", "+966 50 123 4567"))
        assertFalse(ArabicPhoneUtils.numbersMatch("01012345678", "01299999999"))
        assertFalse(ArabicPhoneUtils.numbersMatch("", "01012345678"))
    }

    @Test
    fun `arabic normalization, T9, and fuzzy search match correctly`() {
        assertEquals("احمد اسامه", ArabicPhoneUtils.normalizeArabicText("أَحْمَدُ أُسَامَة"))
        assertTrue(ArabicPhoneUtils.matchesQuery("احمد", "أحمد علي", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("ممد", "محمد حسن", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery(ArabicPhoneUtils.toT9("سارة"), "سارة محمود", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("اع", "أحمد علي", "01012345678"))
        assertFalse(ArabicPhoneUtils.matchesQuery("خالد", "مريم سعيد", "01012345678"))
    }

    @Test
    fun `time range validation and midnight crossing work accurately`() {
        assertTrue(ArabicPhoneUtils.isValidTimeRange("23:00-07:00"))
        assertTrue(ArabicPhoneUtils.isValidTimeRange("09:00-17:30"))
        assertFalse(ArabicPhoneUtils.isValidTimeRange("25:00-07:00"))
        assertFalse(ArabicPhoneUtils.isValidTimeRange("invalid"))
        assertFalse(ArabicPhoneUtils.isValidTimeRange("10:60-12:00"))

        assertTrue(ArabicPhoneUtils.isCurrentTimeInRange("23:00-07:00", 23, 30))
        assertTrue(ArabicPhoneUtils.isCurrentTimeInRange("23:00-07:00", 2, 15))
        assertFalse(ArabicPhoneUtils.isCurrentTimeInRange("23:00-07:00", 14, 0))
        assertTrue(ArabicPhoneUtils.isCurrentTimeInRange("09:00-17:00", 9, 0))
        assertTrue(ArabicPhoneUtils.isCurrentTimeInRange("09:00-17:00", 17, 0))
        assertFalse(ArabicPhoneUtils.isCurrentTimeInRange("09:00-17:00", 17, 1))
    }

    @Test
    fun `blocking rule evaluation supports all rule types`() {
        assertTrue(ArabicPhoneUtils.evaluateRuleMatch("01012345678", "EXACT", "+201012345678"))
        assertTrue(ArabicPhoneUtils.evaluateRuleMatch("+234", "COUNTRY", "0023480123456"))
        assertTrue(ArabicPhoneUtils.evaluateRuleMatch("0155", "PREFIX", "01551234567"))
        assertTrue(ArabicPhoneUtils.evaluateRuleMatch("9988", "CONTAINS", "01099887766"))
        assertTrue(ArabicPhoneUtils.evaluateRuleMatch("4321", "ENDS_WITH", "01012344321"))
        assertFalse(ArabicPhoneUtils.evaluateRuleMatch("011", "PREFIX", "01012345678"))
    }

    @Test
    fun `whatsapp url, extraction, masking, and country flags are valid`() {
        assertEquals("https://wa.me/201012345678", ArabicPhoneUtils.buildWhatsAppUrl("01012345678"))
        assertEquals("https://wa.me/966501234567", ArabicPhoneUtils.buildWhatsAppUrl("0501234567"))
        assertTrue(ArabicPhoneUtils.buildWhatsAppUrl("01012345678", "مرحبا").contains("?text="))

        val extracted = ArabicPhoneUtils.extractAllPhoneNumbers("اتصل على 01012345678 أو +966501234567 شكراً")
        assertEquals(2, extracted.size)
        assertTrue(ArabicPhoneUtils.maskPhoneNumber("01012345678").contains("•••"))

        val somalia = ArabicPhoneUtils.WORLD_COUNTRIES.first { it.code == "+252" }
        assertEquals("🇸🇴", somalia.flag)
        assertTrue(ArabicPhoneUtils.WORLD_COUNTRIES.all { it.nameAr.isNotBlank() && it.code.startsWith("+") })
        assertEquals("فودافون مصر", ArabicPhoneUtils.detectCarrierHint("01012345678"))
        assertEquals("STC السعودية", ArabicPhoneUtils.detectCarrierHint("0501234567"))
    }

    @Test
    fun `AES-256-GCM backup encryption round-trips and rejects wrong password`() {
        val sampleJson = """{"app":"الهاتف","note":"ملاحظة سرية جداً"}"""
        val pass = "AlHatef@2026"
        val enc1 = BackupCryptoUtils.encrypt(sampleJson, pass)
        val enc2 = BackupCryptoUtils.encrypt(sampleJson, pass)

        assertTrue(BackupCryptoUtils.isEncrypted(enc1))
        assertNotEquals("Each encryption must use a fresh salt/IV", enc1, enc2)
        assertEquals(sampleJson, BackupCryptoUtils.decrypt(enc1, pass))
        assertEquals(sampleJson, BackupCryptoUtils.encrypt(sampleJson, ""))

        var failed = false
        try {
            BackupCryptoUtils.decrypt(enc1, "WrongPassword")
        } catch (_: Exception) {
            failed = true
        }
        assertTrue("Wrong password must throw instead of returning corrupted data", failed)
    }

    @Test
    fun `VCF and CSV parsers round-trip and preserve headerless first contact`() {
        val contact = ContactEntry(
            id = 1L,
            displayName = "أحمد علي",
            primaryNumber = "+201012345678",
            email = "ahmed@example.com",
            organization = "شركة النور",
            notes = "عميل مهم",
        )
        val vcf = VcfCsvBackupUtils.buildVCard(contact)
        val parsedVcf = VcfCsvBackupUtils.parseVcf(vcf)
        assertEquals(1, parsedVcf.size)
        assertEquals("أحمد علي", parsedVcf[0].displayName)
        assertEquals("+201012345678", parsedVcf[0].phoneNumber)

        val csvWithHeader = "الاسم,الرقم,الشركة\nسارة,01012345678,الأمل\nمنى,01234567890,السلام"
        assertEquals(2, VcfCsvBackupUtils.parseContactsCsv(csvWithHeader).size)

        val csvWithoutHeader = "سارة,01012345678,الأمل\nمنى,01234567890,السلام"
        val parsedNoHeader = VcfCsvBackupUtils.parseContactsCsv(csvWithoutHeader)
        assertEquals(2, parsedNoHeader.size)
        assertEquals("سارة", parsedNoHeader[0].displayName)

        val csvLog = VcfCsvBackupUtils.buildCallLogCsv(
            listOf(
                CallLogEntry(
                    id = 1L,
                    number = "01012345678",
                    cachedName = "أحمد, علي",
                    direction = CallDirection.INCOMING,
                    timestamp = 1700000000000L,
                    durationSec = 95L,
                    simSlot = 1,
                )
            )
        )
        assertTrue(csvLog.contains("واردة"))
        assertTrue(csvLog.contains("01012345678"))
    }

    @Test
    fun `Room database supports enabled automation rules, groups, and scripts`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AlHatefDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            dao.upsertAutomationRule(
                AutomationRuleEntity(
                    title = "هدوء النوم",
                    triggerType = "TIME_WINDOW",
                    triggerValue = "23:00-07:00",
                    actionType = "SILENCE",
                    actionValue = "كتم الرنين",
                    isEnabled = true,
                )
            )
            dao.upsertAutomationRule(
                AutomationRuleEntity(
                    title = "قاعدة متوقفة",
                    triggerType = "TIME_WINDOW",
                    triggerValue = "12:00-13:00",
                    actionType = "SILENCE",
                    actionValue = "كتم الرنين",
                    isEnabled = false,
                )
            )
            val enabledRules = dao.getEnabledAutomationRules()
            assertEquals(1, enabledRules.size)
            assertEquals("هدوء النوم", enabledRules[0].title)

            dao.upsertCustomGroup(CustomGroupEntity(name = "العمل", colorHex = "#EE8164", preferredSim = 1))
            dao.upsertCallScript(CallScriptEntity(title = "تحية", body = "أهلاً بحضرتك", category = "عام"))
            assertEquals(1, dao.dumpCustomGroups().size)
            assertEquals(1, dao.dumpCallScripts().size)

            // Full encrypted JSON backup/restore round-trip across tables
            dao.upsertQuickReply(com.example.data.local.QuickReplyEntity(title = "رد", body = "سأتصل لاحقاً"))
            dao.upsertUssdCode(com.example.data.local.UssdCodeEntity(title = "رصيد", code = "*868*1#", carrier = "فودافون"))
            dao.upsertCampaignItem(com.example.data.local.CampaignItemEntity(contactName = "عميل", phoneNumber = "01012345678"))
            dao.upsertLocalContact(
                com.example.data.local.LocalContactEntity(
                    displayName = "مؤقت",
                    phoneNumber = "01234567890",
                    birthday = "1995-05-05",
                    expiresAt = 1800000000000L,
                )
            )
            val json = VcfCsvBackupUtils.exportJsonBackup(dao)
            val encrypted = BackupCryptoUtils.encrypt(json, "TestPass#1")
            val db2 = Room.inMemoryDatabaseBuilder(context, AlHatefDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val restoredCount = VcfCsvBackupUtils.importJsonBackup(
                    db2.dao(),
                    BackupCryptoUtils.decrypt(encrypted, "TestPass#1"),
                )
                assertTrue("Expected all exported rows restored", restoredCount >= 8)
                assertEquals(1, db2.dao().dumpQuickReplies().size)
                assertEquals(1, db2.dao().dumpUssdCodes().size)
                assertEquals(2, db2.dao().dumpAutomationRules().size)
                assertEquals(1, db2.dao().dumpCampaignItems().size)
                assertEquals(1, db2.dao().dumpCustomGroups().size)
                assertEquals(1, db2.dao().dumpCallScripts().size)
                val restoredLocal = db2.dao().dumpLocalContacts().single()
                assertEquals("1995-05-05", restoredLocal.birthday)
                assertEquals(1800000000000L, restoredLocal.expiresAt)

                // Restoring the exact same backup a second time must not duplicate entries
                val secondPass = VcfCsvBackupUtils.importJsonBackup(
                    db2.dao(),
                    BackupCryptoUtils.decrypt(encrypted, "TestPass#1"),
                )
                assertEquals(0, secondPass)
                assertEquals(1, db2.dao().dumpQuickReplies().size)
                assertEquals(1, db2.dao().dumpUssdCodes().size)
                assertEquals(2, db2.dao().dumpAutomationRules().size)
                assertEquals(1, db2.dao().dumpCampaignItems().size)
                assertEquals(1, db2.dao().dumpCustomGroups().size)
                assertEquals(1, db2.dao().dumpCallScripts().size)
                assertEquals(1, db2.dao().dumpLocalContacts().size)
            } finally {
                db2.close()
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `arabic and english T9 handle hamza, word initials, and spaced digits`() {
        assertEquals("4242", ArabicPhoneUtils.toT9("سارة"))
        assertEquals("2", ArabicPhoneUtils.toT9("ء"))
        assertTrue(ArabicPhoneUtils.matchesQuery("4248", "سارة محمود", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("26", "أحمد علي", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("254", "Ali Hassan", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("6662", "Mona", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("42-42", "سارة محمود", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("23 4", "بدر سعيد", "01012345678"))
    }

    @Test
    fun `tabs configuration supports 7 tabs including Messages and Settings without hiding Settings`() {
        val defaults = AppSettings()
        assertEquals(7, defaults.orderedTabs().size)
        assertTrue(AppTab.MESSAGES in defaults.visibleTabs())
        assertTrue(AppTab.SETTINGS in defaults.visibleTabs())

        val customized = defaults.copy(
            tabOrderCsv = "SETTINGS,MESSAGES,KEYPAD",
            hiddenTabsCsv = "SETTINGS,FAVORITES",
        )
        assertTrue(AppTab.SETTINGS in customized.visibleTabs())
        assertFalse(AppTab.FAVORITES in customized.visibleTabs())
        assertEquals(AppTab.SETTINGS, customized.orderedTabs().first())
        assertEquals(AppTab.MESSAGES, customized.orderedTabs()[1])

        assertTrue(defaults.customTags().isNotEmpty())
        assertFalse(CallFilter.entries.any { it.name == "NEEDS_CALLBACK" })
    }
}
