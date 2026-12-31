package com.example

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import com.example.call.CallRecordingItem
import com.example.call.CallerAnnouncementHelper
import com.example.call.SpeakerCallRecorder
import com.example.data.model.AppSettings
import com.example.util.ArabicPhoneUtils
import com.example.util.SettingsJsonExtras
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class CallerAnnouncementAndToolsFlowTest {

    @Test
    fun announcementPhrase_respectsNeverListVipAndTag() {
        val base = AppSettings(
            announceCallerEnabled = true,
            announcePrefix = "اتصال من",
            announceUnknownCallers = false,
            announceSpeakTagOrOrg = true,
            announceSpeakSimName = true,
            sim1Label = "فودافون",
            announceNeverListCsv = "01011112222",
            announceAlwaysVipListCsv = "01099998888",
        )

        // Never list always suppresses announcement even for saved contacts
        assertNull(
            CallerAnnouncementHelper.buildAnnouncementPhrase(
                settings = base,
                callerName = "أحمد",
                simSlot = 1,
                isSavedContact = true,
                callerNumber = "+201011112222",
                contactTag = "عمل",
            ),
        )

        // VIP overrides announceUnknownCallers = false
        assertEquals(
            "اتصال من 01099998888 على فودافون",
            CallerAnnouncementHelper.buildAnnouncementPhrase(
                settings = base,
                callerName = "01099998888",
                simSlot = 1,
                isSavedContact = false,
                callerNumber = "01099998888",
            ),
        )

        // Tag reading speaks the first tag cleanly
        assertEquals(
            "مكالمة عمل من خالد على فودافون",
            CallerAnnouncementHelper.buildAnnouncementPhrase(
                settings = base,
                callerName = "خالد",
                simSlot = 1,
                isSavedContact = true,
                callerNumber = "01233334444",
                contactTag = "عمل, مهم",
            ),
        )
    }

    @Test
    fun shouldAnnounceNow_gatesSilentAndNeverButAllowsVip() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val am = ctx.getSystemService(AudioManager::class.java)
        am.ringerMode = AudioManager.RINGER_MODE_VIBRATE

        val settings = AppSettings(
            announceCallerEnabled = true,
            announceRespectSilent = true,
            announceHeadsetOnly = true,
            announceNeverListCsv = "01055556666",
            announceAlwaysVipListCsv = "01077778888",
        )

        assertFalse(CallerAnnouncementHelper.shouldAnnounceNow(ctx, settings.copy(announceCallerEnabled = false), "01077778888"))
        assertFalse(CallerAnnouncementHelper.shouldAnnounceNow(ctx, settings, "01055556666"))
        assertFalse(CallerAnnouncementHelper.shouldAnnounceNow(ctx, settings, "01012345678"))
        assertTrue(CallerAnnouncementHelper.shouldAnnounceNow(ctx, settings, "01077778888"))
        assertTrue(CallerAnnouncementHelper.shouldAnnounceNow(ctx, settings, "01012345678", isEmergencyAllowed = true))
    }

    @Test
    fun settingsJsonExtras_roundTripsAnnouncementAndRetentionFieldsAndSanitizesInvalid() {
        val original = AppSettings(
            announceDelaySec = 3,
            announceRepeatIntervalSec = 4,
            announcePrefix = "المتصل هو",
            announceSpeechRate = 1.25f,
            announcePitch = 0.9f,
            announceUnknownCallers = false,
            announceRespectSilent = false,
            announceHeadsetOnly = true,
            announceSpeakSimName = true,
            announceSpeakTagOrOrg = true,
            announceNeverListCsv = "01011112222,01033334444",
            announceAlwaysVipListCsv = "01099998888",
            recordingsRetentionDays = 30,
        )
        val obj = JSONObject()
        SettingsJsonExtras.encodeInto(obj, original)
        val decoded = SettingsJsonExtras.decodeFrom(obj, AppSettings())

        assertEquals(3, decoded.announceDelaySec)
        assertEquals(4, decoded.announceRepeatIntervalSec)
        assertEquals("المتصل هو", decoded.announcePrefix)
        assertEquals(1.25f, decoded.announceSpeechRate, 0.01f)
        assertEquals(0.9f, decoded.announcePitch, 0.01f)
        assertFalse(decoded.announceUnknownCallers)
        assertFalse(decoded.announceRespectSilent)
        assertTrue(decoded.announceHeadsetOnly)
        assertTrue(decoded.announceSpeakSimName)
        assertTrue(decoded.announceSpeakTagOrOrg)
        assertEquals("01011112222,01033334444", decoded.announceNeverListCsv)
        assertEquals("01099998888", decoded.announceAlwaysVipListCsv)
        assertEquals(30, decoded.recordingsRetentionDays)

        // Invalid retention days sanitize back to 0 (keep forever)
        obj.put("recordingsRetentionDays", 45)
        assertEquals(0, SettingsJsonExtras.decodeFrom(obj, AppSettings()).recordingsRetentionDays)
    }

    @Test
    fun recordingsFilter_andPruneOldRecordings_workCorrectly() {
        val now = 1_700_000_000_000L
        val items = listOf(
            CallRecordingItem("1", displayName = "أحمد عميل", timestampMs = now - 3_600_000L, durationSec = 40, sizeKb = 120),
            CallRecordingItem("2", displayName = "محمد مورد", timestampMs = now - 3 * 86_400_000L, durationSec = 90, sizeKb = 240),
            CallRecordingItem("3", displayName = "أحمد قديم", timestampMs = now - 40 * 86_400_000L, durationSec = 15, sizeKb = 60),
        )

        assertEquals(3, SpeakerCallRecorder.filterRecordings(items, "", "ALL", now).size)
        assertEquals(listOf("1"), SpeakerCallRecorder.filterRecordings(items, "", "TODAY", now).map { it.id })
        assertEquals(listOf("1", "2"), SpeakerCallRecorder.filterRecordings(items, "", "WEEK", now).map { it.id })
        assertEquals(listOf("1", "3"), SpeakerCallRecorder.filterRecordings(items, "أحمد", "ALL", now).map { it.id })

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val recDir = File(ctx.filesDir, "call_recordings").apply { mkdirs() }
        val oldFile = File(recDir, "old_call.m4a").apply {
            writeBytes(ByteArray(128))
            setLastModified(now - 35 * 86_400_000L)
        }
        val newFile = File(recDir, "new_call.m4a").apply {
            writeBytes(ByteArray(128))
            setLastModified(now - 2 * 86_400_000L)
        }

        // retentionDays = 0 is a no-op
        assertEquals(0, SpeakerCallRecorder.pruneOldRecordings(ctx, "", retentionDays = 0, nowMs = now))
        assertTrue(oldFile.exists())
        assertTrue(newFile.exists())

        // retentionDays = 30 removes only the 35-day-old file
        val removed = SpeakerCallRecorder.pruneOldRecordings(ctx, "", retentionDays = 30, nowMs = now)
        assertEquals(1, removed)
        assertFalse(oldFile.exists())
        assertTrue(newFile.exists())
        newFile.delete()
    }

    @Test
    fun arabicFormatFacade_preservesBehaviorAfterSplit() {
        assertEquals("0 ث", ArabicPhoneUtils.formatDuration(0))
        assertEquals("2 د 5 ث", ArabicPhoneUtils.formatDuration(125))
        assertEquals("01:02:03", ArabicPhoneUtils.formatTimerClock(3723))
        assertEquals("أ", ArabicPhoneUtils.normalizeSortLetter("إبراهيم"))
        assertEquals(64, ArabicPhoneUtils.sha256("1234").length)
    }
}
