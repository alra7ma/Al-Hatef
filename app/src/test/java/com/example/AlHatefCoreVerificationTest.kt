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
    fun `arabic and english T9 follow exact Nokia 1110 and 1280 layout`() {
        // Nokia 1110 / 1280 Arabic mapping:
        // 2: أ ب ت ث | 3: ج ح خ | 4: د ذ ر ز | 5: س ش ص | 6: ض ط ظ | 7: ع غ ف | 8: ق ك ل | 9: م ن ه و ي
        assertEquals("5242", ArabicPhoneUtils.toT9("سارة"))
        assertEquals("2", ArabicPhoneUtils.toT9("ء"))
        assertEquals("2222", ArabicPhoneUtils.toT9("أبتث"))
        assertEquals("333", ArabicPhoneUtils.toT9("جحخ"))
        assertEquals("4444", ArabicPhoneUtils.toT9("دذرز"))
        assertEquals("555", ArabicPhoneUtils.toT9("سشص"))
        assertEquals("666", ArabicPhoneUtils.toT9("ضطظ"))
        assertEquals("777", ArabicPhoneUtils.toT9("عغف"))
        assertEquals("888", ArabicPhoneUtils.toT9("قكل"))
        assertEquals("99999", ArabicPhoneUtils.toT9("منهوي"))

        assertTrue(ArabicPhoneUtils.matchesQuery("5249", "سارة محمود", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("27", "أحمد علي", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("254", "Ali Hassan", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("6662", "Mona", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("52-42", "سارة محمود", "01012345678"))
        assertTrue(ArabicPhoneUtils.matchesQuery("24 4", "بدر سعيد", "01012345678"))
    }

    @Test
    fun `T9 search ranks contact with highest call count first`() {
        val infrequent = ContactEntry(id = 1L, displayName = "سارة أحمد", primaryNumber = "01011111111", isStarred = true)
        val frequent = ContactEntry(id = 2L, displayName = "سارة محمود", primaryNumber = "01022222222", isStarred = false)
        val logs = List(15) {
            CallLogEntry(id = it.toLong(), number = "01022222222", cachedName = null, direction = CallDirection.INCOMING, timestamp = 1700000000000L + it, durationSec = 30L, simSlot = 1)
        } + listOf(
            CallLogEntry(id = 99L, number = "01011111111", cachedName = null, direction = CallDirection.INCOMING, timestamp = 1700000000000L, durationSec = 30L, simSlot = 1)
        )
        val counts = com.example.ui.viewmodel.buildCallCountsBySuffix(logs)
        val ranked = com.example.ui.viewmodel.matchKeypadContacts("5242", listOf(infrequent, frequent), counts)
        assertEquals(2L, ranked.first().id)
        assertEquals(1L, ranked[1].id)
    }

    @Test
    fun `favorites pages default to 2 and support up to 10 renamed pages`() {
        val defaults = AppSettings()
        assertEquals(listOf("صفحة 1", "صفحة 2"), defaults.favoritePageNames())

        val expanded = defaults.copy(
            favoritePagesCount = 12,
            favoritePageNamesCsv = "العائلة,العمل,العملاء,الطوارئ",
        )
        assertEquals(10, expanded.favoritePageNames().size)
        assertEquals("العائلة", expanded.favoritePageNames()[0])
        assertEquals("الطوارئ", expanded.favoritePageNames()[3])
        assertEquals("صفحة 10", expanded.favoritePageNames()[9])
    }

    @Test
    fun `settings JSON codec round-trips all key customizations`() {
        val custom = AppSettings(
            favoritePagesCount = 5,
            favoritePageNamesCsv = "العائلة,العمل,أصدقاء,توصيل,طوارئ",
            contactsShowNumber = false,
            simButtonsSwapped = true,
            simButtonsAlign = "LEFT",
            sim1ColorHex = "#E53935",
            sim2ColorHex = "#8E24AA",
            sim1IconName = "WORK",
            sim2IconName = "HOME",
            prayerModeOnHashLongPress = true,
            prayerModeDurationMin = 0,
        )
        val json = com.example.util.SettingsJsonCodec.encode(custom)
        val decoded = com.example.util.SettingsJsonCodec.decode(json, AppSettings())
        assertEquals(5, decoded.favoritePagesCount)
        assertEquals("العائلة,العمل,أصدقاء,توصيل,طوارئ", decoded.favoritePageNamesCsv)
        assertFalse(decoded.contactsShowNumber)
        assertTrue(decoded.simButtonsSwapped)
        assertEquals("LEFT", decoded.simButtonsAlign)
        assertEquals("#E53935", decoded.sim1ColorHex)
        assertEquals("#8E24AA", decoded.sim2ColorHex)
        assertEquals("WORK", decoded.sim1IconName)
        assertEquals("HOME", decoded.sim2IconName)
        assertEquals(0, decoded.prayerModeDurationMin)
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

    @Test
    fun `call log cap is 100000 and enrichment handles hidden and large logs cleanly`() {
        assertEquals(100_000, com.example.data.repository.PhoneRepository.MAX_CALL_LOG_ENTRIES)

        val contacts = listOf(
            ContactEntry(id = 1L, displayName = "أحمد علي", primaryNumber = "01012345678"),
            ContactEntry(id = 2L, displayName = "الطوارئ", primaryNumber = "122"),
        )
        val logs = List(10_000) { idx ->
            CallLogEntry(
                id = idx.toLong(),
                number = when {
                    idx % 5 == 0 -> "رقم مخفي"
                    idx % 7 == 0 -> "122"
                    else -> "+201012345678"
                },
                cachedName = null,
                direction = if (idx % 3 == 0) CallDirection.MISSED else CallDirection.INCOMING,
                timestamp = 1700000000000L + idx * 1000L,
                durationSec = 45L,
                simSlot = if (idx % 2 == 0) 1 else 2,
            )
        }
        val enriched = com.example.ui.viewmodel.enrichCallLogs(logs, contacts, emptyList(), emptyList(), isDecoy = false)
        assertEquals(10_000, enriched.size)
        assertFalse(enriched[0].isSaved) // hidden number
        assertTrue(enriched[1].isSaved)  // +201012345678 matched
        assertEquals("أحمد علي", enriched[1].cachedName)
        assertEquals("الطوارئ", enriched[7].cachedName)

        val counts = com.example.ui.viewmodel.buildCallCountsBySuffix(enriched)
        assertTrue((counts["1012345678".takeLast(9)] ?: 0) > 6000)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.repository.PhoneRepository(
            context = context,
            dao = Room.inMemoryDatabaseBuilder(context, AlHatefDatabase::class.java).build().also { it.close() }.dao(),
            telecomHelper = com.example.util.TelecomHelper(context),
        )
        val stats = repo.computeStats(enriched, "+20")
        assertEquals(10_000, stats.totalCalls)
        assertEquals(450_000L, stats.totalDurationSec)
    }

    @Test
    fun `optimized ArabicPhoneUtils single-pass helpers preserve exact behavior`() {
        assertEquals("01022360003", ArabicPhoneUtils.digitsOnly("01022360003"))
        assertEquals("01022360003", ArabicPhoneUtils.digitsOnly("٠١٠-٢٢٣٦ ٠٠٠٣"))
        assertEquals("+201022360003", ArabicPhoneUtils.normalizeNumberForMatch("0020 102-236-0003"))
        assertEquals("*868*1#", ArabicPhoneUtils.cleanDialInput("*٨٦٨*١#"))
        assertEquals("احمد علي", ArabicPhoneUtils.normalizeArabicText("  أَحْمَدُـ عَلِيّ  "))
        assertTrue(ArabicPhoneUtils.numbersMatch("+201022360003", "01022360003"))
        assertFalse(ArabicPhoneUtils.numbersMatch("122", "123"))
        assertEquals("2394", ArabicPhoneUtils.toT9("أحمد"))
        assertEquals("27", ArabicPhoneUtils.wordInitialsT9("أحمد علي"))
        assertTrue(ArabicPhoneUtils.matchesQuery("2394", "أَحْمَدُ قُطب", "01022360003"))
        assertTrue(ArabicPhoneUtils.matchesQuery("احمد قطب", "أَحْمَدُ قُطب", "01022360003"))
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            ArabicPhoneUtils.sha256(""),
        )
        assertEquals("اليوم", ArabicPhoneUtils.formatDayHeader(System.currentTimeMillis()))
        val ranked = com.example.ui.viewmodel.matchKeypadContacts(
            query = "2394",
            contacts = listOf(
                ContactEntry(id = 1L, displayName = "أحمد قليل", primaryNumber = "01011111111"),
                ContactEntry(id = 2L, displayName = "أحمد كثير", primaryNumber = "01022222222"),
            ),
            callCounts = mapOf("011111111" to 2, "022222222" to 25),
        )
        assertEquals(2L, ranked.first().id)
    }

    @Test
    fun `floating preview overlay permission intent and zoom bounds are valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = com.example.system.FloatingPreviewOverlay.createOverlayPermissionIntent(context)
        assertEquals(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, intent.action)
        assertEquals("package:${context.packageName}", intent.dataString)
        assertEquals(com.example.system.MIN_PREVIEW_SCALE, com.example.system.clampPreviewScale(0.1f), 0.0001f)
        assertEquals(com.example.system.MAX_PREVIEW_SCALE, com.example.system.clampPreviewScale(4.0f), 0.0001f)
        assertEquals(1.0f, com.example.system.clampPreviewScale(1.0f), 0.0001f)
        assertEquals(3, com.example.system.FloatingPreviewMode.entries.size)
    }

    @Test
    fun `backup crypto writes V2, decrypts legacy V1, and rejects blank password or bad Base64`() {
        val plain = """{"app":"الهاتف","v":"test"}"""
        val pass = "Strong#Pass2026"
        val encV2 = BackupCryptoUtils.encrypt(plain, pass)
        assertTrue(encV2.startsWith("ALHATEF_ENC_V2:"))

        var blankRejected = false
        try { BackupCryptoUtils.decrypt(encV2, "   ") } catch (_: IllegalArgumentException) { blankRejected = true }
        assertTrue(blankRejected)

        var badB64Rejected = false
        try { BackupCryptoUtils.decrypt("ALHATEF_ENC_V2:!!!not-base64!!!", pass) } catch (_: IllegalArgumentException) { badB64Rejected = true }
        assertTrue(badB64Rejected)

        // Construct a genuine legacy V1 payload (10,000 PBKDF2 iterations)
        val salt = ByteArray(16) { (it + 1).toByte() }
        val iv = ByteArray(12) { (it + 21).toByte() }
        val spec = javax.crypto.spec.PBEKeySpec(pass.toCharArray(), salt, 10_000, 256)
        val key = javax.crypto.spec.SecretKeySpec(javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES")
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding").apply { init(javax.crypto.Cipher.ENCRYPT_MODE, key, javax.crypto.spec.GCMParameterSpec(128, iv)) }
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val packed = ByteArray(salt.size + iv.size + ct.size)
        System.arraycopy(salt, 0, packed, 0, salt.size)
        System.arraycopy(iv, 0, packed, salt.size, iv.size)
        System.arraycopy(ct, 0, packed, salt.size + iv.size, ct.size)
        val legacyV1 = "ALHATEF_ENC_V1:" + android.util.Base64.encodeToString(packed, android.util.Base64.NO_WRAP)
        assertTrue(BackupCryptoUtils.isEncrypted(legacyV1))
        assertEquals(plain, BackupCryptoUtils.decrypt(legacyV1, pass))
    }

    @Test
    fun `pruneOldBlockedEvents retains only the newest 500 events`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AlHatefDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.dao()
            for (i in 1..520) {
                dao.insertBlockedEvent(com.example.data.local.BlockedEventEntity(number = "0100000$i", reason = "حظر", timestamp = i.toLong()))
            }
            dao.pruneOldBlockedEvents()
            val remaining = dao.dumpBlockedEvents()
            assertEquals(500, remaining.size)
            assertEquals(520L, remaining.first().timestamp)
            assertEquals(21L, remaining.last().timestamp)
        } finally {
            db.close()
        }
    }
}
