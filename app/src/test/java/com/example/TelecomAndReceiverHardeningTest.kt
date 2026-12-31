package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.call.SimRingtonePlayer
import com.example.call.resolveIncomingRingtoneUri
import com.example.data.local.AlHatefDatabase
import com.example.data.local.LocalContactEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SpeedDialEntity
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntry
import com.example.data.prefs.ContactRingtoneStore
import com.example.system.SmsArchiveHelper
import com.example.system.SmsRepository
import com.example.ui.viewmodel.ViewModelRecordsHelper
import com.example.util.TelecomHelper
import com.example.util.goAsyncBounded
import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.Telephony
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.robolectric.shadows.ShadowContentResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TelecomAndReceiverHardeningTest {

    @Test
    fun dao_findLocalContactsBySuffix_matchesFormattedSecondaryArabicDigitsAndExcludesOthers() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AlHatefDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            dao.upsertLocalContact(
                LocalContactEntity(
                    displayName = "Primary Formatted",
                    phoneNumber = "+20 100-123-4567",
                ),
            )
            dao.upsertLocalContact(
                LocalContactEntity(
                    displayName = "Secondary Match",
                    phoneNumber = "01100001111",
                    secondaryNumber = "(010) 999 8877",
                ),
            )
            dao.upsertLocalContact(
                LocalContactEntity(
                    displayName = "Arabic Indic",
                    phoneNumber = "٠١٢٣٤٥٦٧٨٩",
                ),
            )
            dao.upsertLocalContact(
                LocalContactEntity(
                    displayName = "Persian Digits",
                    phoneNumber = "۰۹۱۲۳۴۵۶۷۸",
                ),
            )
            dao.upsertLocalContact(
                LocalContactEntity(
                    displayName = "Unrelated",
                    phoneNumber = "+20 155 555 0000",
                ),
            )

            val primaryHits = dao.findLocalContactsBySuffix("1234567").map { it.displayName }
            assertTrue(primaryHits.contains("Primary Formatted"))
            assertTrue(primaryHits.contains("Arabic Indic"))
            assertTrue(primaryHits.contains("Persian Digits"))
            assertFalse(primaryHits.contains("Unrelated"))
            assertFalse(primaryHits.contains("Secondary Match"))

            val secondaryHits = dao.findLocalContactsBySuffix("9998877").map { it.displayName }
            assertTrue(secondaryHits.contains("Secondary Match"))
            assertFalse(secondaryHits.contains("Unrelated"))
        } finally {
            db.close()
        }
    }

    @Test
    fun dao_getPendingReminders_filtersDoneAndPastRemindersOrderedByDueAt() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AlHatefDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val now = 1_000_000L
            dao.upsertReminder(ReminderEntity(contactName = "Done", phoneNumber = "1", title = "t1", dueAt = now + 5_000L, isDone = true))
            dao.upsertReminder(ReminderEntity(contactName = "Past", phoneNumber = "2", title = "t2", dueAt = now - 5_000L, isDone = false))
            dao.upsertReminder(ReminderEntity(contactName = "Later", phoneNumber = "3", title = "t3", dueAt = now + 20_000L, isDone = false))
            dao.upsertReminder(ReminderEntity(contactName = "Soon", phoneNumber = "4", title = "t4", dueAt = now + 5_000L, isDone = false))

            val pending = dao.getPendingReminders(now)
            assertEquals(listOf("Soon", "Later"), pending.map { it.contactName })
        } finally {
            db.close()
        }
    }

    @Test
    fun resolveIncomingRingtoneUri_prioritizesContactThenSimThenCustom() {
        val settings = AppSettings(
            customRingtoneUri = "content://custom",
            sim1RingtoneUri = "content://sim1",
            sim2RingtoneUri = "content://sim2",
        )
        assertEquals("content://contact", resolveIncomingRingtoneUri("content://contact", 1, settings))
        assertEquals("content://sim1", resolveIncomingRingtoneUri("", 1, settings))
        assertEquals("content://sim2", resolveIncomingRingtoneUri("", 2, settings))
        assertEquals("content://custom", resolveIncomingRingtoneUri("", 0, settings))
        assertEquals("content://custom", resolveIncomingRingtoneUri("", 2, settings.copy(sim2RingtoneUri = "")))
    }

    @Test
    fun simRingtonePlayer_handlesBlankUriAndStopSafely() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        SimRingtonePlayer.startIncoming(ctx, "")
        assertFalse(SimRingtonePlayer.isPreviewing("incoming"))
        SimRingtonePlayer.stop(ctx)
        assertFalse(SimRingtonePlayer.isPreviewing("incoming"))
        SimRingtonePlayer.stop(null)
    }

    @Test
    fun contactRingtoneStore_persistsAndClearsNormalizedKey() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ContactRingtoneStore.setRingtoneUri(ctx, "+20 100-123-4567", "content://tone/42")
        assertEquals("content://tone/42", ContactRingtoneStore.getRingtoneUri(ctx, "01001234567"))
        ContactRingtoneStore.setRingtoneUri(ctx, "01001234567", "")
        assertEquals("", ContactRingtoneStore.getRingtoneUri(ctx, "+20 100-123-4567"))
    }

    @Test
    fun broadcastReceiver_goAsyncBounded_runsOffMainThreadAndEnforcesTimeout() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val ranOffMain = AtomicBoolean(false)
        val completed = CountDownLatch(1)
        val action = "com.example.test.GO_ASYNC_BOUNDED_${System.nanoTime()}"
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                goAsyncBounded(timeoutMs = 150L) {
                    ranOffMain.set(Looper.myLooper() != Looper.getMainLooper())
                    try {
                        delay(5_000L)
                    } finally {
                        completed.countDown()
                    }
                }
            }
        }
        ContextCompat.registerReceiver(
            ctx,
            receiver,
            IntentFilter(action),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        try {
            ctx.sendBroadcast(Intent(action).setPackage(ctx.packageName))
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertTrue(completed.await(2, TimeUnit.SECONDS))
            assertTrue(ranOffMain.get())
        } finally {
            ctx.unregisterReceiver(receiver)
        }
    }

    @Test
    fun smsArchiveHelper_and_smsRepository_rethrowCancellationDuringCursorScan() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val app = ctx as Application
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_SMS)
        lateinit var activeJob: Job
        val fakeProvider = object : ContentProvider() {
            override fun onCreate(): Boolean = true
            override fun query(
                uri: Uri,
                projection: Array<out String>?,
                selection: String?,
                selectionArgs: Array<out String>?,
                sortOrder: String?,
            ): Cursor {
                val cols = projection ?: arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY)
                return object : MatrixCursor(cols) {
                    override fun getCount(): Int = 1
                    override fun onMove(oldPosition: Int, newPosition: Int): Boolean {
                        activeJob.cancel(CancellationException("cancel-mid-cursor"))
                        return true
                    }
                    override fun getString(column: Int): String = "hello"
                    override fun getLong(column: Int): Long = 1L
                    override fun getInt(column: Int): Int = 1
                }
            }
            override fun getType(uri: Uri): String? = null
            override fun insert(uri: Uri, values: ContentValues?): Uri? = null
            override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
            override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
        }
        ShadowContentResolver.registerProviderInternal(Telephony.Sms.CONTENT_URI.authority, fakeProvider)

        var archiveCancelled = false
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            activeJob = Job()
            try {
                runBlocking(activeJob) { SmsArchiveHelper.searchThreadKeysByBody(ctx, "hello") }
            } catch (_: CancellationException) {
                archiveCancelled = true
            }
            assertTrue("Expected SmsArchiveHelper cancellation to propagate", archiveCancelled)

            var repoCancelled = false
            activeJob = Job()
            try {
                runBlocking(activeJob) { SmsRepository.loadConversations(ctx) }
            } catch (_: CancellationException) {
                repoCancelled = true
            }
            assertTrue("Expected SmsRepository cancellation to propagate", repoCancelled)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun smsArchiveHelper_searchHandlesTurkishLocaleSafely() = runBlocking {
        val prev = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr"))
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            Shadows.shadowOf(ctx as Application).grantPermissions(Manifest.permission.READ_SMS)
            val provider = object : ContentProvider() {
                override fun onCreate(): Boolean = true
                override fun query(
                    uri: Uri,
                    projection: Array<out String>?,
                    selection: String?,
                    selectionArgs: Array<out String>?,
                    sortOrder: String?,
                ): Cursor = MatrixCursor(arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY)).apply {
                    addRow(arrayOf("+201001234567", "SIM Invoice 123"))
                }
                override fun getType(uri: Uri): String? = null
                override fun insert(uri: Uri, values: ContentValues?): Uri? = null
                override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
                override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
            }
            ShadowContentResolver.registerProviderInternal(Telephony.Sms.CONTENT_URI.authority, provider)
            val hits = SmsArchiveHelper.searchThreadKeysByBody(ctx, "INVOICE")
            assertTrue(hits.isNotEmpty())
        } finally {
            Locale.setDefault(prev)
        }
    }

    @Test
    fun viewModelRecordsHelper_markAllMissedDoneAndDeleteSpeedDialPage() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AlHatefDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val doneSignal = CountDownLatch(1)
        val helperScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val dao = db.dao()
            dao.upsertSpeedDial(SpeedDialEntity("1_1", page = 1, slot = 1, label = "A", phoneNumber = "111"))
            dao.upsertSpeedDial(SpeedDialEntity("2_1", page = 2, slot = 1, label = "B", phoneNumber = "222"))
            dao.upsertSpeedDial(SpeedDialEntity("3_2", page = 3, slot = 2, label = "C", phoneNumber = "333"))

            val repo = com.example.data.repository.PhoneRepository(ctx, dao, TelecomHelper(ctx))
            val helper = ViewModelRecordsHelper(
                scope = helperScope,
                dao = dao,
                repo = repo,
                telecom = TelecomHelper(ctx),
                onMessage = { doneSignal.countDown() },
                onRefresh = {},
                onClearSelectedContact = {},
                onFilterRawLogs = {},
                onClearRawLogs = {},
                onScheduleReminder = {},
                onCancelReminder = {},
            )

            helper.deleteSpeedDialPage(2)
            delay(200L)
            val remaining = dao.dumpSpeedDial().sortedBy { it.slotKey }
            assertEquals(listOf("1_1", "2_2"), remaining.map { it.slotKey })
            assertEquals(listOf("A", "C"), remaining.map { it.label })

            val logs = listOf(
                CallLogEntry(id = 1, number = "+201001234567", cachedName = "X", direction = CallDirection.MISSED, timestamp = 1L, durationSec = 0L, simSlot = 0),
                CallLogEntry(id = 2, number = "01001234567", cachedName = "X", direction = CallDirection.MISSED, timestamp = 2L, durationSec = 0L, simSlot = 0),
                CallLogEntry(id = 3, number = "01100001111", cachedName = "Y", direction = CallDirection.INCOMING, timestamp = 3L, durationSec = 10L, simSlot = 0),
            )
            helper.markAllMissedDone(logs)
            assertTrue(doneSignal.await(2, TimeUnit.SECONDS))
            val flagged = dao.dumpCallLogFlags()
            assertEquals(1, flagged.size)
            assertTrue(flagged.single().callbackDone)
        } finally {
            helperScope.cancel()
            db.close()
        }
    }

    @Test
    fun smsMessageItem_exposesFailedAndPendingFlags() {
        val base = com.example.system.SmsMessageItem(
            id = 1L,
            address = "+201001234567",
            body = "مرحباً",
            date = 1000L,
            isOutgoing = true,
            read = true,
            simSlot = 1,
        )
        assertFalse(base.isFailed)
        assertFalse(base.isPending)

        val failed = base.copy(messageType = com.example.system.SmsMessageItem.TYPE_FAILED)
        assertTrue(failed.isFailed)
        assertFalse(failed.isPending)

        val outbox = base.copy(messageType = com.example.system.SmsMessageItem.TYPE_OUTBOX)
        assertFalse(outbox.isFailed)
        assertTrue(outbox.isPending)

        val queued = base.copy(messageType = com.example.system.SmsMessageItem.TYPE_QUEUED)
        assertTrue(queued.isPending)

        val sent = base.copy(messageType = com.example.system.SmsMessageItem.TYPE_SENT)
        assertFalse(sent.isFailed)
        assertFalse(sent.isPending)

        val thread = com.example.system.SmsThreadSummary(
            threadId = 7L,
            address = "+201001234567",
            lastBody = "مرحباً",
            lastDate = 1000L,
            messageCount = 1,
            unreadCount = 0,
            isOutgoingLast = true,
            lastSimSlot = 1,
            isLastFailed = failed.isFailed,
        )
        assertTrue(thread.isLastFailed)
    }

    @Test
    fun settingsJsonCodec_roundTripsSimButtonsAlign() {
        listOf("RIGHT", "CENTER", "LEFT").forEach { align ->
            val original = AppSettings(simButtonsAlign = align)
            val json = com.example.util.SettingsJsonCodec.encode(original)
            val restored = com.example.util.SettingsJsonCodec.decode(json, AppSettings())
            assertEquals(align, restored.simButtonsAlign)
        }
    }
}
