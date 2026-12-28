package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.call.evalSimpleExpression
import com.example.data.local.AlHatefDatabase
import com.example.data.local.CallLogFlagEntity
import com.example.data.local.CallNoteEntity
import com.example.data.local.CampaignItemEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.ContactMetaEntity
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.data.model.PhoneNumberItem
import com.example.data.prefs.PreferencesManager
import com.example.data.repository.PhoneRepository
import com.example.system.CallReminderScheduler
import com.example.system.clampPreviewScale
import com.example.ui.viewmodel.enrichCallLogs
import com.example.ui.viewmodel.matchKeypadContacts
import com.example.util.ArabicPhoneUtils
import com.example.util.JsonBackupCodec
import com.example.util.JsonBackupFullExtras
import com.example.util.SettingsJsonCodec
import com.example.util.TelecomHelper
import com.example.util.VcfCsvBackupUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlHatefAuditFixesTest {

    @Test
    fun `normalizeSortLetter maps all Arabic alef variants and letters accurately`() {
        assertEquals("أ", ArabicPhoneUtils.normalizeSortLetter("أحمد"))
        assertEquals("أ", ArabicPhoneUtils.normalizeSortLetter("إبراهيم"))
        assertEquals("أ", ArabicPhoneUtils.normalizeSortLetter("آمنة"))
        assertEquals("أ", ArabicPhoneUtils.normalizeSortLetter("ٱسم"))
        assertEquals("أ", ArabicPhoneUtils.normalizeSortLetter("امل"))
        assertEquals("ب", ArabicPhoneUtils.normalizeSortLetter("باسم"))
        assertEquals("ي", ArabicPhoneUtils.normalizeSortLetter("يوسف"))
        assertEquals("A", ArabicPhoneUtils.normalizeSortLetter("ahmed"))
        assertEquals("#", ArabicPhoneUtils.normalizeSortLetter("123"))
    }

    @Test
    fun `formatDayHeader handles today yesterday and older dates`() {
        val now = Calendar.getInstance()
        assertEquals("اليوم", ArabicPhoneUtils.formatDayHeader(now.timeInMillis))
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        assertEquals("أمس", ArabicPhoneUtils.formatDayHeader(yesterday.timeInMillis))
        val older = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -5) }
        val olderLabel = ArabicPhoneUtils.formatDayHeader(older.timeInMillis)
        assertNotEquals("اليوم", olderLabel)
        assertNotEquals("أمس", olderLabel)
    }

    @Test
    fun `time range validation rejects malformed tokens strictly`() {
        assertTrue(ArabicPhoneUtils.isValidTimeRange("09:00-17:30"))
        assertFalse(ArabicPhoneUtils.isValidTimeRange("09:abc-17:xyz"))
        assertFalse(ArabicPhoneUtils.isValidTimeRange("09:30:99-17:00"))
        assertFalse(ArabicPhoneUtils.isCurrentTimeInRange("09:abc-17:xyz", 10, 0))
        assertTrue(ArabicPhoneUtils.isCurrentTimeInRange("22:00-06:00", 23, 15))
    }

    @Test
    fun `initialsOf handles surrogate pair emoji safely`() {
        val initials = ArabicPhoneUtils.initialsOf("😊 علي")
        assertTrue(initials.isNotBlank())
        assertFalse(initials.any { it.isLowSurrogate() && initials.none(Char::isHighSurrogate) })
    }

    @Test
    fun `phone detection supports Persian digits`() {
        val persian = "۰۹۱۲۳۴۵۶۷۸۹"
        assertNotNull(ArabicPhoneUtils.looksLikePhoneNumber(persian))
        val found = ArabicPhoneUtils.extractAllPhoneNumbers("رقم التواصل: $persian")
        assertTrue(found.any { it.contains("09123456789") })
    }

    @Test
    fun `evalSimpleExpression handles precedence unary errors and large numbers safely`() {
        assertEquals("14", evalSimpleExpression("2+3×4"))
        assertEquals("-2", evalSimpleExpression("-5+3"))
        assertEquals("خطأ", evalSimpleExpression("5**3"))
        assertEquals("خطأ", evalSimpleExpression("5..2"))
        assertEquals("خطأ", evalSimpleExpression("1÷0"))
        val huge = evalSimpleExpression("99999999999999999999×2")
        assertNotEquals("خطأ", huge)
        assertNotEquals(Long.MAX_VALUE.toString(), huge)
    }

    @Test
    fun `vcf round trips job title address birthday and strips newlines`() {
        val contact = ContactEntry(
            id = 1L,
            displayName = "أحمد\r\nعلي",
            primaryNumber = "01012345678",
            organization = "شركة النور",
            jobTitle = "مهندس برمجيات",
            address = "القاهرة، مصر",
            birthday = "1995-04-12",
            notes = "سطر1\nسطر2",
        )
        val vcf = VcfCsvBackupUtils.buildVCard(contact)
        assertFalse(vcf.contains("FN:أحمد\n"))
        assertTrue(vcf.contains("BDAY:1995-04-12"))
        val parsed = VcfCsvBackupUtils.parseVcf(vcf)
        assertEquals(1, parsed.size)
        assertEquals("مهندس برمجيات", parsed[0].jobTitle)
        assertEquals("القاهرة، مصر", parsed[0].address)
        assertEquals("1995-04-12", parsed[0].birthday)
    }

    @Test
    fun `json backup deduplicates reminders and preserves campaign fields`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AlHatefDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val future = System.currentTimeMillis() + 3_600_000L
            dao.upsertReminder(
                ReminderEntity(contactName = "سالم", phoneNumber = "01011112222", title = "اتصال", dueAt = future),
            )
            dao.upsertCampaignItem(
                CampaignItemEntity(contactName = "مها", phoneNumber = "01033334444", campaignName = "حملة رمضان", attempts = 3),
            )
            val json = JsonBackupCodec.exportJsonBackup(dao)
            val restoredCallbacks = mutableListOf<ReminderEntity>()
            JsonBackupCodec.importJsonBackup(dao, json) { restoredCallbacks.add(it) }
            JsonBackupCodec.importJsonBackup(dao, json) { restoredCallbacks.add(it) }
            assertEquals(1, dao.observeReminders().first().size)
            val camp = dao.observeCampaignItems().first()
            assertEquals(1, camp.size)
            assertEquals("حملة رمضان", camp[0].campaignName)
            assertEquals(3, camp[0].attempts)
        } finally {
            db.close()
        }
    }

    @Test
    fun `settings codec clamps extreme and NaN numbers while preserving prayer mode zero`() {
        val base = AppSettings()
        val raw = JSONObject().apply {
            put("fontScale", "NaN")
            put("keypadButtonHeightDp", 999)
            put("intlRatePerMin", "Infinity")
            put("prayerModeDurationMin", 0)
            put("businessStartHour", -5)
        }
        val decoded = SettingsJsonCodec.decode(raw, base)
        assertEquals(base.fontScale, decoded.fontScale, 0.001f)
        assertEquals(96, decoded.keypadButtonHeightDp)
        assertEquals(base.intlRatePerMin, decoded.intlRatePerMin, 0.001)
        assertEquals(0, decoded.prayerModeDurationMin)
        assertEquals(0, decoded.businessStartHour)

        val clampedPrayer = SettingsJsonCodec.decode(JSONObject().put("prayerModeDurationMin", 999), base)
        assertEquals(240, clampedPrayer.prayerModeDurationMin)
    }

    @Test
    fun `enrichCallLogs never attaches blank number notes to hidden calls`() {
        val hiddenLog = CallLogEntry(
            id = 42L,
            number = "",
            cachedName = null,
            direction = CallDirection.INCOMING,
            timestamp = System.currentTimeMillis(),
            durationSec = 10,
            simSlot = 1,
        )
        val blankNote = CallNoteEntity(id = 1L, normalizedNumber = "", note = "ملاحظة خاطئة")
        val result = enrichCallLogs(listOf(hiddenLog), emptyList(), emptyList(), listOf(blankNote), isDecoy = false)
        assertEquals(1, result.size)
        assertEquals("", result[0].note)
    }

    @Test
    fun `assisted dialing ignores blank input and country rule accepts missing plus`() {
        assertEquals("", ArabicPhoneUtils.applyAssistedDialing("", "+20"))
        assertEquals("+201012345678", ArabicPhoneUtils.applyAssistedDialing("01012345678", "+20"))
        assertTrue(ArabicPhoneUtils.evaluateRuleMatch("20", "COUNTRY", "+201012345678"))
        assertTrue(ArabicPhoneUtils.evaluateRuleMatch("00966", "COUNTRY", "+966501234567"))
        assertFalse(ArabicPhoneUtils.evaluateRuleMatch("", "COUNTRY", "+201012345678"))
    }

    @Test
    fun `business hours and automation rules silence only when explicitly configured`() {
        assertFalse(ArabicPhoneUtils.isOutsideBusinessHours(enabled = true, startHour = 9, endHour = 9))
        assertFalse(ArabicPhoneUtils.doesRuleSilenceCall("TIME_WINDOW", "00:00-23:59", "USE_SIM2", isFamilyOrEmergency = false))
        assertFalse(ArabicPhoneUtils.doesRuleSilenceCall("TIME_WINDOW", "00:00-23:59", "SILENCE_EXCEPT_FAMILY", isFamilyOrEmergency = true))
        assertTrue(ArabicPhoneUtils.doesRuleSilenceCall("TIME_WINDOW", "00:00-23:59", "SILENCE_EXCEPT_FAMILY", isFamilyOrEmergency = false))
        assertTrue(ArabicPhoneUtils.doesRuleSilenceCall("TIME_RANGE", "00:00-23:59", "SILENCE", isFamilyOrEmergency = true))
    }

    @Test
    fun `computeStats clamps negative duration and mergeWithMeta prefers newest updatedAt`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AlHatefDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repo = PhoneRepository(context, db.dao(), TelecomHelper(context))
            val stats = repo.computeStats(
                listOf(
                    CallLogEntry(1L, "01011111111", "أحمد", CallDirection.INCOMING, System.currentTimeMillis(), -120L, 1),
                    CallLogEntry(2L, "01011111111", "أحمد", CallDirection.OUTGOING, System.currentTimeMillis(), 45L, 2),
                ),
                "+20",
            )
            assertEquals(45L, stats.totalDurationSec)
            assertEquals(0L, stats.sim1DurationSec)
            assertEquals(45L, stats.sim2DurationSec)

            val contact = ContactEntry(id = 1L, displayName = "أحمد", primaryNumber = "01012345678")
            val merged = repo.mergeWithMeta(
                listOf(contact),
                emptyList(),
                listOf(
                    ContactMetaEntity(normalizedNumber = "01012345678", customTag = "قديم", updatedAt = 100L),
                    ContactMetaEntity(normalizedNumber = "201012345678", customTag = "حديث", updatedAt = 500L),
                ),
            )
            assertEquals("حديث", merged.first().customTag)
        } finally {
            db.close()
        }
    }

    @Test
    fun `backup deduplicates call notes and blocked events without timestamp while keeping multi campaign contacts`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AlHatefDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.dao()
            val prefs = PreferencesManager(context)
            val json = """
                {
                  "app": "الهاتف",
                  "version": 3,
                  "callNotes": [
                    {"normalizedNumber": "+201012345678", "note": "متابعة عرض السعر"}
                  ],
                  "campaignItems": [
                    {"campaignName": "حملة 1", "contactName": "علي", "phoneNumber": "01099998888"},
                    {"campaignName": "حملة 2", "contactName": "علي", "phoneNumber": "01099998888"}
                  ],
                  "blockedEvents": [
                    {"number": "01077776666", "reason": "تسويق", "timestamp": 0}
                  ]
                }
            """.trimIndent()
            JsonBackupFullExtras.importCompleteBackup(dao, prefs, json)
            JsonBackupFullExtras.importCompleteBackup(dao, prefs, json)
            assertEquals(1, dao.dumpCallNotes().size)
            assertEquals(2, dao.dumpCampaignItems().size)
            assertEquals(1, dao.dumpBlockedEvents().size)
            assertTrue(dao.dumpBlockedEvents().first().timestamp > 0L)
        } finally {
            db.close()
        }
    }

    @Test
    fun `reminder request codes stay disjoint even past id 10000`() {
        val alarmA = CallReminderScheduler.reminderReqCode(10_005L)
        val openB = CallReminderScheduler.reminderReqCode(5L, 0x20000000)
        val callC = CallReminderScheduler.reminderReqCode(5L, 0x40000000)
        assertNotEquals(alarmA, openB)
        assertNotEquals(alarmA, callC)
        assertNotEquals(openB, callC)
        assertTrue(alarmA >= 0 && openB >= 0 && callC >= 0)
    }

    @Test
    fun `settings codec preserves favoritePagesCount up to 10`() {
        val base = AppSettings()
        assertEquals(8, SettingsJsonCodec.decode(JSONObject().put("favoritePagesCount", 8), base).favoritePagesCount)
        assertEquals(10, SettingsJsonCodec.decode(JSONObject().put("favoritePagesCount", 10), base).favoritePagesCount)
        assertEquals(10, SettingsJsonCodec.decode(JSONObject().put("favoritePagesCount", 25), base).favoritePagesCount)
        assertEquals(1, SettingsJsonCodec.decode(JSONObject().put("favoritePagesCount", 0), base).favoritePagesCount)
    }

    @Test
    fun `json backup defaults missing campaign status to PENDING`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AlHatefDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.dao()
            val json = """
                {
                  "app": "الهاتف",
                  "version": 2,
                  "campaignItems": [
                    {"campaignName": "متابعة العملاء", "contactName": "طارق", "phoneNumber": "01055554444"}
                  ]
                }
            """.trimIndent()
            JsonBackupCodec.importJsonBackup(dao, json)
            val items = dao.dumpCampaignItems()
            assertEquals(1, items.size)
            assertEquals("PENDING", items.first().status)
        } finally {
            db.close()
        }
    }

    @Test
    fun `evalSimpleExpression preserves small decimals and normalizes negative zero`() {
        assertEquals("0.001", evalSimpleExpression("1÷1000"))
        assertEquals("0", evalSimpleExpression("-0"))
    }

    @Test
    fun `matchKeypadContacts finds contacts by secondary number`() {
        val contact = ContactEntry(
            id = 99L,
            displayName = "خالد",
            primaryNumber = "01011111111",
            numbers = listOf(
                PhoneNumberItem("01011111111", "شخصي", true),
                PhoneNumberItem("01298765432", "عمل", false),
            ),
        )
        val matched = matchKeypadContacts("987654", listOf(contact))
        assertEquals(1, matched.size)
        assertEquals(99L, matched.first().id)
    }

    @Test
    fun `vcf parser supports charset params folded lines escapes quoted printable and org semicolons`() {
        val vcf = listOf(
            "BEGIN:VCARD",
            "VERSION:3.0",
            "FN;CHARSET=UTF-8;ENCODING=QUOTED-PRINTABLE:=D8=B9=D9=84=D9=8A",
            "TEL;TYPE=CELL:+201022223333",
            "ORG:شركة النور;قسم",
            "  التقنية",
            "NOTE:سطر1\\nسطر2\\, فاصلة\\; منقوطة",
            "END:VCARD",
        ).joinToString("\r\n")
        val parsed = VcfCsvBackupUtils.parseVcf(vcf)
        assertEquals(1, parsed.size)
        assertEquals("علي", parsed[0].displayName)
        assertEquals("شركة النور - قسم التقنية", parsed[0].organization)
        assertEquals("سطر1\nسطر2, فاصلة; منقوطة", parsed[0].notes)
    }

    @Test
    fun `csv parsing preserves quoted commas and export neutralizes formulas without breaking plus numbers`() {
        val csv = """
            الاسم,الرقم,الشركة,ملاحظة,وسم
            "أحمد, علي",01033334444,"شركة النور, القاهرة",ملاحظة,عمل
        """.trimIndent()
        val contacts = VcfCsvBackupUtils.parseContactsCsv(csv)
        assertEquals(1, contacts.size)
        assertEquals("أحمد, علي", contacts[0].displayName)
        assertEquals("شركة النور, القاهرة", contacts[0].organization)

        val exported = VcfCsvBackupUtils.buildCallLogCsv(
            listOf(
                CallLogEntry(
                    id = 1L,
                    number = "+201012345678,99",
                    cachedName = "=cmd|'/C calc'!A0",
                    direction = CallDirection.OUTGOING,
                    timestamp = System.currentTimeMillis(),
                    durationSec = 12,
                    simSlot = 1,
                    note = "@alert",
                )
            )
        )
        val row = exported.lineSequence().drop(1).first { it.isNotBlank() }
        val cols = VcfCsvBackupUtils.parseCsvRow(row)
        assertTrue(cols[0].startsWith("'="))
        assertEquals("+201012345678;99", cols[1])
        assertTrue(cols[6].startsWith("'@"))
    }

    @Test
    fun `arabic utils handle normalized home code empty queries and blank whatsapp urls`() {
        assertFalse(ArabicPhoneUtils.isInternationalNumber("+201012345678", "20"))
        assertFalse(ArabicPhoneUtils.isInternationalNumber("+966501234567", " 00966 "))
        assertTrue(ArabicPhoneUtils.isInternationalNumber("+966501234567", "20"))
        assertFalse(ArabicPhoneUtils.matchesQuery("أحمد", "", "ًٌَُـ"))
        assertEquals("", ArabicPhoneUtils.buildWhatsAppUrl("   "))
        assertEquals(0.92f, clampPreviewScale(Float.NaN), 0.001f)
        assertEquals(0.92f, clampPreviewScale(Float.POSITIVE_INFINITY), 0.001f)
    }

    @Test
    fun `enrichCallLogs keeps hidden id flags separate from numeric phone flags`() {
        val id = 1234567L
        val hidden = CallLogEntry(id, "", null, CallDirection.INCOMING, 1000L, 5, 1)
        val real = CallLogEntry(id + 1, "1234567", "سالم", CallDirection.INCOMING, 2000L, 12, 1)
        val flags = listOf(CallLogFlagEntity(callKey = "id_$id", isPinned = true))
        val out = enrichCallLogs(listOf(hidden, real), emptyList(), flags, emptyList(), isDecoy = false)
        assertTrue(out[0].isPinned)
        assertFalse(out[1].isPinned)
    }

    @Test
    fun `settings codec enforces pin hash invariant and aligned clamps`() {
        val raw = JSONObject().apply {
            put("pinEnabled", true)
            put("appPinHash", "")
            put("decoyPinHash", "abc")
            put("fontScale", 1.8)
            put("autoRedialIntervalSec", 120)
        }
        val decoded = SettingsJsonCodec.decode(raw, AppSettings())
        assertFalse(decoded.pinEnabled)
        assertEquals("", decoded.decoyPinHash)
        assertEquals(1.4f, decoded.fontScale, 0.001f)
        assertEquals(60, decoded.autoRedialIntervalSec)
        assertEquals(5, SettingsJsonCodec.decode(JSONObject().put("autoRedialIntervalSec", 1), AppSettings()).autoRedialIntervalSec)
    }

    @Test
    fun `backup skips blank reminders blank speed dial resets invalid status and avoids system duplicates`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AlHatefDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.dao()
            val prefs = PreferencesManager(context)
            val json = """
                {
                  "app": "الهاتف",
                  "version": 3,
                  "reminders": [
                    {"phoneNumber": " ", "title": " "},
                    {"phoneNumber": "01012345678", "title": "اتصال مهم"}
                  ],
                  "speedDial": [
                    {"slotKey": "1_1", "page": 1, "slot": 1, "phoneNumber": ""},
                    {"slotKey": "1_2", "page": 1, "slot": 2, "phoneNumber": "01099990000"}
                  ],
                  "campaignItems": [
                    {"campaignName": "أ", "phoneNumber": " 010 555 6666 ", "status": "BOGUS"}
                  ],
                  "systemContactsSnapshot": [
                    {"displayName": "موجود", "primaryNumber": "+201011112222"},
                    {"displayName": "جديد", "primaryNumber": "+201033334444"}
                  ]
                }
            """.trimIndent()
            JsonBackupFullExtras.importCompleteBackup(dao, prefs, json, existingSystemKeys = setOf("011112222"))
            assertEquals(1, dao.dumpReminders().size)
            assertEquals(1, dao.dumpSpeedDial().size)
            assertEquals("PENDING", dao.dumpCampaignItems().single().status)
            assertEquals(listOf("جديد"), dao.dumpLocalContacts().map { it.displayName })
        } finally {
            db.close()
        }
    }

    @Test
    fun `quiet and business hours exempt family and emergency while unwired settings round trip`() {
        val now = 1_700_000_000_000L
        assertTrue(com.example.call.shouldSilenceIncomingCall(now + 60_000L, now, false, 9, 17, false, false))
        assertFalse(com.example.call.shouldSilenceIncomingCall(now + 60_000L, now, true, 9, 17, false, true))
        assertTrue(com.example.call.shouldSilenceIncomingCall(0L, now, false, 9, 17, true, false))
        val s = AppSettings(disconnectVibrate = false, autoSpeakerOnMove = true, autoRedialAttempts = 4, lockScreenPrivacyBlur = true)
        val decoded = SettingsJsonCodec.decode(SettingsJsonCodec.encode(s), AppSettings())
        assertFalse(decoded.disconnectVibrate)
        assertTrue(decoded.autoSpeakerOnMove)
        assertEquals(4, decoded.autoRedialAttempts)
        assertTrue(decoded.lockScreenPrivacyBlur)
    }
}
