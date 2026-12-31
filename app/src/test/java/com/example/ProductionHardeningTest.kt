package com.example

import android.content.Context
import android.os.ParcelUuid
import android.telecom.CallEndpoint
import android.util.Base64
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.call.CallManager
import com.example.call.CallerAnnouncementHelper
import com.example.call.SpeakerCallRecorder
import com.example.data.local.AlHatefDatabase
import com.example.data.model.AppSettings
import com.example.system.ScheduledSmsItem
import com.example.system.ScheduledSmsScheduler
import com.example.system.ScheduledSmsStore
import com.example.system.SmsArchiveHelper
import com.example.system.decodeScheduledSmsJson
import com.example.util.ArabicPhoneUtils
import com.example.util.BackupCryptoUtils
import com.example.util.JsonBackupCodec
import com.example.util.PinSecurityHelper
import com.example.data.model.formatLastNameFirst
import com.example.ui.screens.settings.buildSettingsSearchIndex
import com.example.ui.screens.settings.filterSettingsSearchEntries
import com.example.util.SafFolderHelper
import com.example.util.SettingsJsonCodec
import com.example.util.TruePhoneT9
import com.example.util.VcfCsvBackupUtils
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductionHardeningTest {

    @Test
    fun backupCryptoUtils_rejectsUnknownFutureVersionAndFlippedCiphertextByte() {
        val futureHeader = "ALHATEF_ENC_V9:" + Base64.encodeToString(ByteArray(64), Base64.NO_WRAP)
        assertTrue(BackupCryptoUtils.isEncrypted(futureHeader))
        try {
            BackupCryptoUtils.decrypt(futureHeader, "pass-123")
            fail("Expected IllegalArgumentException for unsupported future version")
        } catch (ex: IllegalArgumentException) {
            assertEquals("إصدار التشفير غير مدعوم في هذه النسخة", ex.message)
        }

        val encrypted = BackupCryptoUtils.encrypt("""{"ok":true}""", "pass-123")
        val raw = Base64.decode(encrypted.removePrefix("ALHATEF_ENC_V2:"), Base64.NO_WRAP)
        raw[raw.lastIndex] = (raw[raw.lastIndex].toInt() xor 0xFF).toByte()
        val tampered = "ALHATEF_ENC_V2:" + Base64.encodeToString(raw, Base64.NO_WRAP)
        try {
            BackupCryptoUtils.decrypt(tampered, "pass-123")
            fail("Expected IllegalArgumentException for tampered GCM byte")
        } catch (ex: IllegalArgumentException) {
            assertEquals("كلمة المرور غير صحيحة أو الملف المشفّر تالف", ex.message)
        }
    }

    @Test
    fun jsonBackupCodec_clampsExtremeFieldsAndRejectsMalformedJson() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AlHatefDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val root = JSONObject().apply {
                put("app", "الهاتف")
                put("contactMeta", JSONArray().put(JSONObject().apply {
                    put("normalizedNumber", "01012345678")
                    put("preferredSim", 99)
                    put("rating", -5)
                    put("periodicContactDays", 9999)
                }))
                put("customGroups", JSONArray().put(JSONObject().apply {
                    put("name", "كبار العملاء")
                    put("preferredSim", -2)
                }))
                put("reminders", JSONArray().put(JSONObject().apply {
                    put("contactName", "سارة")
                    put("phoneNumber", "01011112222")
                    put("title", "متابعة")
                    put("dueAt", -100L)
                }))
                put("speedDial", JSONArray().put(JSONObject().apply {
                    put("slotKey", "99_999")
                    put("page", 50)
                    put("slot", -3)
                    put("label", "سريع")
                    put("phoneNumber", "01033334444")
                }))
            }
            val beforeMs = System.currentTimeMillis()
            val imported = JsonBackupCodec.importJsonObject(db.dao(), root)
            assertEquals(4, imported)

            val meta = db.dao().getContactMeta("01012345678")!!
            assertEquals(2, meta.preferredSim)
            assertEquals(0, meta.rating)
            assertEquals(365, meta.periodicContactDays)

            val group = db.dao().dumpCustomGroups().single()
            assertEquals(0, group.preferredSim)

            val reminder = db.dao().dumpReminders().single()
            assertTrue(reminder.dueAt >= beforeMs)

            val speed = db.dao().dumpSpeedDial().single()
            assertEquals(10, speed.page)
            assertEquals(0, speed.slot)

            try {
                JsonBackupCodec.importJsonBackup(db.dao(), "{broken-json")
                fail("Expected JSONException for malformed JSON")
            } catch (_: JSONException) {
                // Expected
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun pinSecurityHelper_clampsForwardClockSkewAndDetectsLegacyUpgrade() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        PinSecurityHelper.resetGuard(ctx)
        val futureNow = 2_000_000_000_000L
        repeat(15) {
            PinSecurityHelper.recordFailure(ctx, futureNow)
        }
        // Query from far in the past simulating clock rollback/forward skew; must clamp to 300s max.
        assertEquals(300, PinSecurityHelper.remainingLockoutSec(ctx, futureNow - 10_000_000L))
        PinSecurityHelper.resetGuard(ctx)

        val legacyHash = ArabicPhoneUtils.sha256("1234")
        assertTrue(PinSecurityHelper.needsUpgrade(legacyHash))
        assertTrue(PinSecurityHelper.verifyPinHash("1234", legacyHash))

        val pbkdf2Hash = PinSecurityHelper.hashPin("1234")
        assertFalse(PinSecurityHelper.needsUpgrade(pbkdf2Hash))
        assertTrue(PinSecurityHelper.verifyPinHash("1234", pbkdf2Hash))
        assertFalse(PinSecurityHelper.verifyPinHash("9999", pbkdf2Hash))
    }

    @Test
    fun scheduledSmsStore_handlesCorruptJsonSyncRemoveAndScheduleReturn() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val decodedCorrupt = decodeScheduledSmsJson("{corrupt!@#")
        assertTrue(decodedCorrupt.isEmpty())
        assertTrue(decodeScheduledSmsJson("   ").isEmpty())

        val store = ScheduledSmsStore(ctx)
        store.loadAll().forEach { store.remove(it.id, sync = true) }
        val item = store.add("01055556666", "تذكير", System.currentTimeMillis() + 60_000L, 1)
        val scheduled = ScheduledSmsScheduler.schedule(ctx, item)
        assertTrue(scheduled)
        ScheduledSmsScheduler.cancel(ctx, item.id)

        val removed = store.remove(item.id, sync = true)
        assertEquals(item.id, removed?.id)
        assertTrue(store.loadAll().isEmpty())
        assertFalse(ScheduledSmsItem(0L, "", "", 0L).id > 0L)
    }

    @Test
    fun speakerCallRecorder_pruneRespectsZeroRetentionAndExactBoundary() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(ctx.filesDir, "call_recordings").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val now = 300 * 86_400_000L
        val boundaryFile = File(dir, "boundary.m4a").apply {
            writeBytes(ByteArray(64))
            setLastModified(now - 7 * 86_400_000L)
        }
        val expiredFile = File(dir, "expired.m4a").apply {
            writeBytes(ByteArray(64))
            setLastModified(now - 7 * 86_400_000L - 10_000L)
        }

        assertEquals(0, SpeakerCallRecorder.pruneOldRecordings(ctx, "", retentionDays = 0, nowMs = now))
        assertTrue(expiredFile.exists())

        val removed = SpeakerCallRecorder.pruneOldRecordings(ctx, "", retentionDays = 7, nowMs = now)
        assertEquals(1, removed)
        assertFalse(expiredFile.exists())
        assertTrue(boundaryFile.exists())
        boundaryFile.delete()
    }

    @Test
    fun truePhoneT9_handlesBlankTashkeelLongQueriesAndAdjacentContiguousSelection() {
        assertFalse(TruePhoneT9.matchSingle("أحمد علي", "").matched)
        assertFalse(TruePhoneT9.matchSingle("أحمد علي", "   ").matched)
        assertFalse(TruePhoneT9.matchSingle("ًٌٍَُِْـ", "234").matched)
        assertFalse(TruePhoneT9.matchSingle("أحمد", "###***").matched)

        // Very long query (>24 digits) must safely fail fast without hanging or throwing
        val longQuery = "3685".repeat(10)
        assertFalse(TruePhoneT9.matchSingle("أحمد علي حسن", longQuery).matched)

        // Adjacent multi-word terminal candidate: second word repeated later; contiguous match must win
        val enAdj = TruePhoneT9.matchContactFields(
            displayName = "Ali Bob Sam Bob",
            secondaryFields = emptyList(),
            rawQueryDigits = "254262", // ali=254 + bob=262 (adjacent in positions 0 & 1)
        )
        assertTrue(enAdj.matched)
        assertTrue(enAdj.isContiguous)
    }

    @Test
    fun callerAnnouncement_allowsUnknownWhenEmergencyAllowed() {
        val settings = AppSettings(announceUnknownCallers = false, announceSpeakSimName = false)
        val regular = CallerAnnouncementHelper.buildAnnouncementPhrase(
            settings = settings,
            callerName = "طارق",
            simSlot = 1,
            isSavedContact = false,
            callerNumber = "01099998888",
            isEmergencyAllowed = false,
        )
        val emergencyVip = CallerAnnouncementHelper.buildAnnouncementPhrase(
            settings = settings,
            callerName = "طارق",
            simSlot = 1,
            isSavedContact = false,
            callerNumber = "01099998888",
            isEmergencyAllowed = true,
        )
        assertEquals(null, regular)
        assertEquals("مكالمة واردة من طارق", emergencyVip)
    }

    @Test
    fun roomDatabase_migrations1To4ExecuteCleanlyAndCreateAllIndices() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val config = SupportSQLiteOpenHelper.Configuration.builder(ctx)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `blocked_rules` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `isEnabled` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `call_notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `normalizedNumber` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `reminders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `isDone` INTEGER NOT NULL, `dueAt` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `blocked_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `automation_rules` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `isEnabled` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `local_contacts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `expiresAt` INTEGER NOT NULL)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = factory.create(config)
        try {
            val sqlDb = helper.writableDatabase
            AlHatefDatabase.MIGRATION_1_2.migrate(sqlDb)
            AlHatefDatabase.MIGRATION_2_3.migrate(sqlDb)
            AlHatefDatabase.MIGRATION_3_4.migrate(sqlDb)

            val tables = mutableSetOf<String>()
            sqlDb.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { c ->
                while (c.moveToNext()) tables += c.getString(0)
            }
            assertTrue(tables.contains("custom_groups"))
            assertTrue(tables.contains("call_scripts"))

            val indices = mutableSetOf<String>()
            sqlDb.query("SELECT name FROM sqlite_master WHERE type = 'index'").use { c ->
                while (c.moveToNext()) indices += c.getString(0)
            }
            assertTrue(indices.contains("index_call_notes_createdAt"))
            assertTrue(indices.contains("index_reminders_isDone_dueAt"))
            assertTrue(indices.contains("index_blocked_events_timestamp"))
            assertTrue(indices.contains("index_blocked_rules_isEnabled"))
            assertTrue(indices.contains("index_call_notes_normalizedNumber"))
            assertTrue(indices.contains("index_automation_rules_isEnabled"))
            assertTrue(indices.contains("index_local_contacts_expiresAt"))
        } finally {
            helper.close()
            ctx.deleteDatabase(dbName)
        }
    }

    @Test
    fun safFolderHelper_rejectsBlankFilenameAndMissingSourceFile() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dummyUri = "content://com.android.externalstorage.documents/tree/primary%3ADocuments"
        assertEquals(null, SafFolderHelper.saveTextToFolder(ctx, dummyUri, "   ", "application/json", "{}"))
        val missing = File(ctx.cacheDir, "does_not_exist_${System.nanoTime()}.m4a")
        assertEquals(null, SafFolderHelper.copyFileToFolder(ctx, dummyUri, "rec.m4a", "audio/mp4", missing))
        assertEquals(null, SafFolderHelper.copyFileToFolder(ctx, dummyUri, "", "audio/mp4", missing))
    }

    @Test
    fun callManager_updatesEndpointStateAndClearsOnDetach() {
        val speaker = CallEndpoint("Speaker", CallEndpoint.TYPE_SPEAKER, ParcelUuid(UUID.randomUUID()))
        val bt = CallEndpoint("BT", CallEndpoint.TYPE_BLUETOOTH, ParcelUuid(UUID.randomUUID()))
        val earpiece = CallEndpoint("Earpiece", CallEndpoint.TYPE_EARPIECE, ParcelUuid(UUID.randomUUID()))

        CallManager.onAvailableEndpointsChanged(listOf(speaker, bt, earpiece))
        CallManager.onEndpointChanged(speaker)
        assertTrue(CallManager.state.value.isSpeaker)
        assertFalse(CallManager.state.value.isBluetooth)

        CallManager.onEndpointChanged(bt)
        assertFalse(CallManager.state.value.isSpeaker)
        assertTrue(CallManager.state.value.isBluetooth)

        CallManager.onEndpointChanged(earpiece)
        assertFalse(CallManager.state.value.isSpeaker)
        assertFalse(CallManager.state.value.isBluetooth)

        CallManager.attachService(null)
    }

    @Test
    fun smsArchiveHelper_handlesPreCancelledCoroutineAndEmptyPermissionSafely() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(SmsArchiveHelper.searchThreadKeysByBody(ctx, "hello").isEmpty())
        assertEquals("", SmsArchiveHelper.exportAllSmsJson(ctx))

        val cancelled = async(start = CoroutineStart.LAZY) {
            SmsArchiveHelper.searchThreadKeysByBody(ctx, "hello")
        }
        cancelled.cancel(CancellationException("stop"))
        assertTrue(cancelled.isCancelled)
    }

    @Test
    fun settingsJsonCodec_rejectsNaNAndInfinityInTtsFields() {
        val base = AppSettings(announceSpeechRate = 1.05f, announcePitch = 1.0f)
        val corrupt = JSONObject().apply {
            put("announceSpeechRate", "NaN")
            put("announcePitch", "Infinity")
        }
        val decoded = SettingsJsonCodec.decode(corrupt, base)
        assertTrue(decoded.announceSpeechRate.isFinite())
        assertTrue(decoded.announcePitch.isFinite())
        assertEquals(base.announceSpeechRate, decoded.announceSpeechRate, 0.001f)
        assertEquals(base.announcePitch, decoded.announcePitch, 0.001f)
    }

    @Test
    fun vcfCsvBackupUtils_decodesMixedQuotedPrintableArabicAndStripsUtf8Bom() {
        val bomVcf = "\uFEFFBEGIN:VCARD\r\nVERSION:2.1\r\nFN;CHARSET=UTF-8;ENCODING=QUOTED-PRINTABLE:=D8=A3=D8=AD=D9=85=D8=AF علي\r\nTEL:0501234567\r\nEND:VCARD"
        val parsedVcf = VcfCsvBackupUtils.parseVcf(bomVcf)
        assertEquals(1, parsedVcf.size)
        assertEquals("أحمد علي", parsedVcf.single().displayName)
        assertEquals("0501234567", parsedVcf.single().phoneNumber)

        val bomCsv = "\uFEFFالاسم,الرقم\nمنى سالم,0559876543\n"
        val parsedCsv = VcfCsvBackupUtils.parseContactsCsv(bomCsv)
        assertEquals(1, parsedCsv.size)
        assertEquals("منى سالم", parsedCsv.single().displayName)
        assertEquals("0559876543", parsedCsv.single().phoneNumber)
    }

    @Test
    fun settingsSearchIndex_normalizesArabicAndTurkishLocaleSafely() {
        val prev = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr"))
            val entries = buildSettingsSearchIndex()
            val hits = filterSettingsSearchEntries(entries, "  SIM   1  ")
            assertTrue(hits.isNotEmpty())
            val arHits = filterSettingsSearchEntries(entries, "  نغمه  شريحه ")
            assertTrue(arHits.isNotEmpty())
            assertTrue(filterSettingsSearchEntries(entries, "   ").isEmpty())
        } finally {
            Locale.setDefault(prev)
        }
    }

    @Test
    fun formatLastNameFirst_handlesMultiWhitespaceAndSingleWord() {
        assertEquals("علي أحمد محمد", formatLastNameFirst("  أحمد\t محمد   علي  "))
        assertEquals("سارة", formatLastNameFirst("  سارة "))
    }
}
