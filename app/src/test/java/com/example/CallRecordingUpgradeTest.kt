package com.example

import android.content.Context
import android.media.MediaRecorder
import androidx.test.core.app.ApplicationProvider
import com.example.call.CallRecordingItem
import com.example.call.CallRecordingMetaStore
import com.example.call.CallRecordingPolicy
import com.example.call.RecordingFilenamePattern
import com.example.call.RecordingFormat
import com.example.call.RecordingFormatCatalog
import com.example.call.RecordingQuality
import com.example.call.RecordingSortOrder
import com.example.call.SpeakerCallRecorder
import com.example.data.model.AppSettings
import com.example.util.SettingsJsonExtras
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class CallRecordingUpgradeTest {

    @Before
    fun setUp() {
        CallRecordingMetaStore.clearForTests()
    }

    @Test
    fun formatCatalog_supportsAllFormatsQualitiesAndFallbackChain() {
        RecordingFormat.entries.forEach { fmt ->
            RecordingQuality.entries.forEach { q ->
                val estMono = RecordingFormatCatalog.estimate(fmt.key, q.key, 1)
                assertTrue("${fmt.key}/${q.key} sampleRate", estMono.sampleRateHz >= 8_000)
                assertTrue("${fmt.key}/${q.key} bitRate", estMono.bitRateBps > 0)
                assertTrue("${fmt.key}/${q.key} mbPerMin", estMono.mbPerMinute > 0.0)
                val chain = RecordingFormatCatalog.candidateProfiles(
                    formatKey = fmt.key,
                    qualityKey = q.key,
                    channels = 2,
                    source = MediaRecorder.AudioSource.MIC,
                )
                assertTrue("${fmt.key}/${q.key} chain non-empty", chain.isNotEmpty())
                assertEquals(fmt.extension, chain.first().extension)
            }
        }
        val wavMono = RecordingFormatCatalog.estimate("WAV", "HIGH", 1)
        val wavStereo = RecordingFormatCatalog.estimate("WAV", "HIGH", 2)
        assertEquals(wavMono.bitRateBps * 2, wavStereo.bitRateBps)
    }

    @Test
    fun settingsJsonExtras_roundTripsAndSanitizesNewRecordingFields() {
        val original = AppSettings(
            callRecordingFormat = "WAV",
            callRecordingQuality = "ULTRA",
            callRecordingChannels = 2,
            callRecordingDelaySec = 2,
            autoRecordIncoming = false,
            autoRecordOutgoing = true,
            recordingFilenamePattern = "DATE_NAME",
        )
        val obj = JSONObject()
        SettingsJsonExtras.encodeInto(obj, original)
        val decoded = SettingsJsonExtras.decodeFrom(obj, AppSettings())

        assertEquals("WAV", decoded.callRecordingFormat)
        assertEquals("ULTRA", decoded.callRecordingQuality)
        assertEquals(2, decoded.callRecordingChannels)
        assertEquals(2, decoded.callRecordingDelaySec)
        assertFalse(decoded.autoRecordIncoming)
        assertTrue(decoded.autoRecordOutgoing)
        assertEquals("DATE_NAME", decoded.recordingFilenamePattern)

        val bad = JSONObject().apply {
            put("callRecordingFormat", "EXE")
            put("callRecordingQuality", "INSANE")
            put("callRecordingChannels", 99)
            put("callRecordingDelaySec", -5)
            put("recordingFilenamePattern", "HACK")
        }
        val safe = SettingsJsonExtras.decodeFrom(bad, AppSettings())
        assertEquals("M4A", safe.callRecordingFormat)
        assertEquals("HIGH", safe.callRecordingQuality)
        assertEquals(2, safe.callRecordingChannels)
        assertEquals(0, safe.callRecordingDelaySec)
        assertEquals("NAME_DATE", safe.recordingFilenamePattern)
    }

    @Test
    fun batchSelection_preventsIncludeExcludeConflictsAndMovesCleanly() {
        val initialInclude = "01000000001\n01000000002"
        val initialExclude = "01000000003\n01000000004"

        // Multi-selecting 001 and 003 into INCLUDE automatically removes 003 from EXCLUDE
        val (nextInc, nextExc) = CallRecordingPolicy.applyBatchSelection(
            targetRaw = initialInclude,
            oppositeRaw = initialExclude,
            selectedNumbers = listOf("01000000001", "01000000003", "+201000000003"),
            addMode = false,
        )
        assertEquals(listOf("01000000001", "01000000003"), CallRecordingPolicy.parseNumberList(nextInc))
        assertEquals(listOf("01000000004"), CallRecordingPolicy.parseNumberList(nextExc))

        // Move 001 from INCLUDE to EXCLUDE
        val (afterMoveInc, afterMoveExc) = CallRecordingPolicy.moveNumberBetweenLists(nextInc, nextExc, "01000000001")
        assertFalse(CallRecordingPolicy.isNumberInList(afterMoveInc, "01000000001"))
        assertTrue(CallRecordingPolicy.isNumberInList(afterMoveExc, "01000000001"))
    }

    @Test
    fun shouldAutoRecordForCall_respectsDirectionAndLists() {
        val include = "01011112222"
        val exclude = "01099998888"

        assertTrue(
            CallRecordingPolicy.shouldAutoRecordForCall(
                number = "+201011112222",
                isIncoming = true,
                modeKey = "ONLY_LISTED",
                includeRaw = include,
                excludeRaw = exclude,
                recordIncoming = true,
                recordOutgoing = false,
            ),
        )
        assertFalse(
            CallRecordingPolicy.shouldAutoRecordForCall(
                number = "+201011112222",
                isIncoming = false,
                modeKey = "ONLY_LISTED",
                includeRaw = include,
                excludeRaw = exclude,
                recordIncoming = true,
                recordOutgoing = false,
            ),
        )
        assertFalse(
            CallRecordingPolicy.shouldAutoRecordForCall(
                number = "01099998888",
                isIncoming = true,
                modeKey = "ALL_EXCEPT",
                includeRaw = include,
                excludeRaw = exclude,
                recordIncoming = true,
                recordOutgoing = true,
            ),
        )
        assertTrue(
            CallRecordingPolicy.shouldAutoRecordForCall(
                number = "01055556666",
                isIncoming = true,
                modeKey = "ALL_EXCEPT",
                includeRaw = include,
                excludeRaw = exclude,
                recordIncoming = true,
                recordOutgoing = true,
            ),
        )
    }

    @Test
    fun buildBaseFileName_formatsAllPatterns() {
        assertEquals(
            "أحمد_20261231_140000",
            CallRecordingPolicy.buildBaseFileName(RecordingFilenamePattern.NAME_DATE.key, "أحمد", "010123", "20261231_140000"),
        )
        assertEquals(
            "20261231_140000_أحمد",
            CallRecordingPolicy.buildBaseFileName(RecordingFilenamePattern.DATE_NAME.key, "أحمد", "010123", "20261231_140000"),
        )
        assertEquals(
            "010123_20261231_140000",
            CallRecordingPolicy.buildBaseFileName(RecordingFilenamePattern.NUMBER_DATE.key, "أحمد", "010123", "20261231_140000"),
        )
    }

    @Test
    fun filterAndSortRecordings_supportsFormatStarredArabicSearchAndSorting() {
        val now = 1_700_000_000_000L
        val items = listOf(
            CallRecordingItem("1", displayName = "أحمد عميل", timestampMs = now - 10_000L, durationSec = 120, sizeKb = 500, extension = "wav", isStarred = true),
            CallRecordingItem("2", displayName = "محمود مورد", timestampMs = now - 5_000L, durationSec = 30, sizeKb = 90, extension = "m4a", isStarred = false),
            CallRecordingItem("3", displayName = "إبراهيم", timestampMs = now - 60_000L, durationSec = 240, sizeKb = 900, extension = "3gp", isStarred = false, note = "اتفاق السعر"),
        )

        // Arabic normalization: "احمد" matches "أحمد"
        assertEquals(listOf("1"), SpeakerCallRecorder.filterRecordings(items, "احمد", "ALL", now).map { it.id })
        // Note search
        assertEquals(listOf("3"), SpeakerCallRecorder.filterRecordings(items, "السعر", "ALL", now).map { it.id })
        // Format filter
        assertEquals(listOf("1"), SpeakerCallRecorder.filterRecordings(items, "", "ALL", now, formatFilter = "WAV").map { it.id })
        // Starred only
        assertEquals(listOf("1"), SpeakerCallRecorder.filterRecordings(items, "", "ALL", now, starredOnly = true).map { it.id })
        // Sort orders
        assertEquals(listOf("2", "1", "3"), SpeakerCallRecorder.filterRecordings(items, "", "ALL", now, sortOrder = RecordingSortOrder.NEWEST).map { it.id })
        assertEquals(listOf("3", "1", "2"), SpeakerCallRecorder.filterRecordings(items, "", "ALL", now, sortOrder = RecordingSortOrder.OLDEST).map { it.id })
        assertEquals(listOf("3", "1", "2"), SpeakerCallRecorder.filterRecordings(items, "", "ALL", now, sortOrder = RecordingSortOrder.LONGEST).map { it.id })
        assertEquals(listOf("3", "1", "2"), SpeakerCallRecorder.filterRecordings(items, "", "ALL", now, sortOrder = RecordingSortOrder.LARGEST).map { it.id })
    }

    @Test
    fun pruneOldRecordings_protectsStarredRecordings() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(ctx.filesDir, "call_recordings").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val now = 300 * 86_400_000L

        val oldNormal = File(dir, "old_normal.m4a").apply {
            writeBytes(ByteArray(256))
            setLastModified(now - 45 * 86_400_000L)
        }
        val oldStarred = File(dir, "old_starred.wav").apply {
            writeBytes(ByteArray(256))
            setLastModified(now - 45 * 86_400_000L)
        }
        CallRecordingMetaStore.update(ctx, "file:${oldStarred.absolutePath}") { it.copy(starred = true) }

        val removed = SpeakerCallRecorder.pruneOldRecordings(ctx, "", retentionDays = 30, nowMs = now)
        assertEquals(1, removed)
        assertFalse(oldNormal.exists())
        assertTrue(oldStarred.exists())

        oldStarred.delete()
        CallRecordingMetaStore.clearForTests()
    }

    @Test
    fun formatSizeLabel_displaysKbBelowMbAndMbAbove() {
        assertEquals("1 KB", com.example.call.CallRecordingLibraryHelper.formatSizeLabel(0))
        assertEquals("512 KB", com.example.call.CallRecordingLibraryHelper.formatSizeLabel(512))
        assertEquals("1.0 MB", com.example.call.CallRecordingLibraryHelper.formatSizeLabel(1024))
        assertEquals("2.5 MB", com.example.call.CallRecordingLibraryHelper.formatSizeLabel(2560))
    }
}
