package com.example

import android.content.Context
import android.util.Base64
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.call.CallRecordingItem
import com.example.call.SpeakerCallRecorder
import com.example.data.local.AlHatefDatabase
import com.example.system.ScheduledSmsStore
import com.example.util.BackupCryptoUtils
import com.example.util.PinSecurityHelper
import com.example.util.TruePhoneT9
import com.example.util.suspendRunCatching
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeepHardeningTest {

    @Test
    fun suspendRunCatching_rethrowsCancellationExceptionAndCapturesNormalFailure() = runBlocking {
        var rethrown = false
        try {
            suspendRunCatching<Unit> { throw CancellationException("cancelled") }
        } catch (_: CancellationException) {
            rethrown = true
        }
        assertTrue(rethrown)

        val failure = suspendRunCatching<Int> { error("boom") }
        assertTrue(failure.isFailure)
        assertEquals("boom", failure.exceptionOrNull()?.message)
    }

    @Test
    fun backupCryptoUtils_roundTripsV2AndDecryptsLegacyV1() {
        val secret = "سري-2026!"
        val payload = """{"contacts":["أحمد"],"notes":"ملاحظة"}"""
        val encryptedV2 = BackupCryptoUtils.encrypt(payload, secret)
        assertTrue(encryptedV2.startsWith("ALHATEF_ENC_V2:"))
        assertEquals(payload, BackupCryptoUtils.decrypt(encryptedV2, secret))

        // Build legacy V1 payload with 10,000 PBKDF2 iterations.
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val spec = PBEKeySpec(secret.toCharArray(), salt, 10_000, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))
        val combined = salt + iv + ct
        val legacyV1 = "ALHATEF_ENC_V1:" + Base64.encodeToString(combined, Base64.NO_WRAP)

        assertTrue(BackupCryptoUtils.isEncrypted(legacyV1))
        assertEquals(payload, BackupCryptoUtils.decrypt(legacyV1, secret))
    }

    @Test
    fun backupCryptoUtils_rejectsWrongPasswordBlankCorruptAndTruncatedPayloadsWithArabicError() {
        val encrypted = BackupCryptoUtils.encrypt("{\"ok\":true}", "pass-1")
        try {
            BackupCryptoUtils.decrypt(encrypted, "wrong-pass")
            fail("Expected IllegalArgumentException for wrong password")
        } catch (ex: IllegalArgumentException) {
            assertEquals("كلمة المرور غير صحيحة أو الملف المشفّر تالف", ex.message)
        }

        val corruptCases = listOf(
            "ALHATEF_ENC_V2:",
            "ALHATEF_ENC_V2:!!!not-base64!!!",
            "ALHATEF_ENC_V2:" + Base64.encodeToString(ByteArray(16 + 12 + 15), Base64.NO_WRAP),
        )
        for (bad in corruptCases) {
            try {
                BackupCryptoUtils.decrypt(bad, "pass-1")
                fail("Expected IllegalArgumentException for $bad")
            } catch (ex: IllegalArgumentException) {
                assertEquals("ملف مشفّر تالف", ex.message)
            }
        }
    }

    @Test
    fun pinSecurityHelper_concurrentRecordFailureNeverLosesIncrements() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        PinSecurityHelper.resetGuard(ctx)
        val threads = 6
        val perThread = 3
        val pool = Executors.newFixedThreadPool(threads)
        val startGate = CountDownLatch(1)
        val doneGate = CountDownLatch(threads)
        val now = 1_700_000_000_000L

        repeat(threads) {
            pool.execute {
                try {
                    startGate.await(5, TimeUnit.SECONDS)
                    repeat(perThread) {
                        PinSecurityHelper.recordFailure(ctx, now)
                    }
                } finally {
                    doneGate.countDown()
                }
            }
        }
        startGate.countDown()
        assertTrue(doneGate.await(10, TimeUnit.SECONDS))
        pool.shutdownNow()

        assertEquals(300, PinSecurityHelper.remainingLockoutSec(ctx, now))
        PinSecurityHelper.resetGuard(ctx)
        assertEquals(0, PinSecurityHelper.remainingLockoutSec(ctx, now))
    }

    @Test
    fun scheduledSmsStore_keepsFailedItemAndRemovesOnlyTargetedId() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val store = ScheduledSmsStore(ctx)
        store.loadAll().forEach { store.remove(it.id) }

        val first = store.add("01000000001", "أولى", 5_000L, 1)
        val second = store.add("01000000002", "ثانية", 6_000L, 2)
        assertTrue(second.id > first.id)

        store.remove(first.id)

        assertNull(store.findById(first.id))
        assertNotNull(store.findById(second.id))
        assertEquals("ثانية", store.findById(second.id)?.body)
        store.remove(second.id)
    }

    @Test
    fun filterRecordings_handlesDateBoundariesAndCaseInsensitiveSearch() {
        val now = 100 * 86_400_000L
        val items = listOf(
            CallRecordingItem(id = "1", displayName = "Ahmed Call", timestampMs = now - 3_600_000L, durationSec = 10, sizeKb = 50),
            CallRecordingItem(id = "2", displayName = "عميل قديم", timestampMs = now - 3 * 86_400_000L, durationSec = 20, sizeKb = 80),
            CallRecordingItem(id = "3", displayName = "أرشيف", timestampMs = now - 10 * 86_400_000L, durationSec = 30, sizeKb = 100),
        )
        assertEquals(listOf("1"), SpeakerCallRecorder.filterRecordings(items, "", "TODAY", now).map { it.id })
        assertEquals(listOf("1", "2"), SpeakerCallRecorder.filterRecordings(items, "", "WEEK", now).map { it.id })
        assertEquals(listOf("1"), SpeakerCallRecorder.filterRecordings(items, "ahmed", "ALL", now).map { it.id })
    }

    @Test
    fun roomDatabaseV3_createsHotQueryIndexes() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AlHatefDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val indexNames = mutableSetOf<String>()
            db.openHelper.writableDatabase
                .query("SELECT name FROM sqlite_master WHERE type = 'index'")
                .use { c ->
                    while (c.moveToNext()) {
                        indexNames += c.getString(0)
                    }
                }
            assertTrue(indexNames.contains("index_call_notes_createdAt"))
            assertTrue(indexNames.contains("index_reminders_isDone_dueAt"))
            assertTrue(indexNames.contains("index_blocked_events_timestamp"))
        } finally {
            db.close()
        }
    }

    @Test
    fun truePhoneT9_handlesTashkeelBidiOptionalAlTaMarbutaAndEasternDigits() {
        // Tashkeel + tatweel + invisible BiDi mark inside "المهندس" should match without "ال"
        val nameWithInvisibles = "\u2067الـمُهَ\u200Cنْدِس\u2069"
        val withoutAl = TruePhoneT9.matchSingle(nameWithInvisibles, "87754") // م=8 ه=7 ن=7 د=5 س=4
        assertTrue(withoutAl.matched)
        assertTrue(withoutAl.indices.isNotEmpty())

        // Cross-field jump: secondary field word first, then primary name word
        val cross = TruePhoneT9.matchContactFields(
            displayName = "أحمد",
            secondaryFields = listOf("محاسب"),
            rawQueryDigits = "863423685", // محاسب=86342 + أحمد=3685
        )
        assertTrue(cross.matched)
        assertEquals("محاسب", cross.matchedSecondary)

        // Eastern Arabic digits in text match Western query digits
        val eastern = TruePhoneT9.matchSingle("فرع ٢٣", "23")
        assertTrue(eastern.matched)

        // ة accepts both 2 and 7
        assertTrue(TruePhoneT9.matchSingle("فاطمة", "83982").matched)
        assertTrue(TruePhoneT9.matchSingle("فاطمة", "83987").matched)
    }

    @Test
    fun speakerCallRecorder_pruneOldRecordingsDeletesOnlyExpiredFiles() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(ctx.filesDir, "call_recordings").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val now = 200 * 86_400_000L
        val oldFile = File(dir, "old_call.m4a").apply {
            writeBytes(ByteArray(128))
            setLastModified(now - 40 * 86_400_000L)
        }
        val freshFile = File(dir, "fresh_call.m4a").apply {
            writeBytes(ByteArray(128))
            setLastModified(now - 5 * 86_400_000L)
        }

        val removed = SpeakerCallRecorder.pruneOldRecordings(ctx, "", retentionDays = 30, nowMs = now)
        assertEquals(1, removed)
        assertTrue(!oldFile.exists())
        assertTrue(freshFile.exists())
        freshFile.delete()
    }
}
