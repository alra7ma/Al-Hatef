package com.example

import android.media.MediaRecorder
import com.example.call.SpeakerCallRecorder
import com.example.data.model.AppSettings
import com.example.system.ScheduledSmsItem
import com.example.system.decodeScheduledSmsJson
import com.example.system.encodeScheduledSmsJson
import com.example.util.SafFolderHelper
import com.example.util.SettingsJsonExtras
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class AlHatefStorageAndScheduleTest {

    @Test
    fun settingsJsonExtras_roundTripsStorageRecordingAndAutoBackupFields() {
        val original = AppSettings(
            recordingsFolderUri = "content://com.android.externalstorage.documents/tree/primary%3ARecordings%2FAlHatef",
            backupsFolderUri = "content://com.android.externalstorage.documents/tree/primary%3ABackups%2FAlHatef",
            callRecordingSource = "VOICE_COMMUNICATION",
            autoSpeakerOnRecord = false,
            autoBackupIntervalDays = 7,
            lastAutoBackupMs = 1_760_000_000_000L,
        )
        val obj = JSONObject()
        SettingsJsonExtras.encodeInto(obj, original)
        val decoded = SettingsJsonExtras.decodeFrom(obj, AppSettings())

        assertEquals(original.recordingsFolderUri, decoded.recordingsFolderUri)
        assertEquals(original.backupsFolderUri, decoded.backupsFolderUri)
        assertEquals("VOICE_COMMUNICATION", decoded.callRecordingSource)
        assertFalse(decoded.autoSpeakerOnRecord)
        assertEquals(7, decoded.autoBackupIntervalDays)
        assertEquals(1_760_000_000_000L, decoded.lastAutoBackupMs)
    }

    @Test
    fun settingsJsonExtras_sanitizesInvalidRecordingSourceAndBackupInterval() {
        val obj = JSONObject().apply {
            put("callRecordingSource", "INVALID_HACK")
            put("autoBackupIntervalDays", 99)
            put("lastAutoBackupMs", -500L)
        }
        val decoded = SettingsJsonExtras.decodeFrom(obj, AppSettings())
        assertEquals("AUTO", decoded.callRecordingSource)
        assertEquals(0, decoded.autoBackupIntervalDays)
        assertEquals(0L, decoded.lastAutoBackupMs)
    }

    @Test
    fun safFolderHelper_formatsHumanReadableLabels() {
        assertEquals("المجلد الافتراضي داخل التطبيق", SafFolderHelper.folderDisplayName(""))
        assertEquals(
            "الذاكرة الداخلية / Recordings/AlHatef",
            SafFolderHelper.folderDisplayName("content://com.android.externalstorage.documents/tree/primary%3ARecordings%2FAlHatef"),
        )
        assertEquals(
            "الذاكرة الداخلية",
            SafFolderHelper.folderDisplayName("content://com.android.externalstorage.documents/tree/primary%3A"),
        )
        assertEquals(
            "1234-ABCD / Backups",
            SafFolderHelper.folderDisplayName("content://com.android.externalstorage.documents/tree/1234-ABCD%3ABackups"),
        )
    }

    @Test
    fun speakerCallRecorder_ordersLegitimateSourceCandidatesCorrectly() {
        assertEquals(
            listOf(
                MediaRecorder.AudioSource.VOICE_CALL,
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                MediaRecorder.AudioSource.CAMCORDER,
                MediaRecorder.AudioSource.MIC,
            ),
            SpeakerCallRecorder.recordingSourceCandidates("AUTO"),
        )
        assertEquals(
            listOf(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                MediaRecorder.AudioSource.CAMCORDER,
                MediaRecorder.AudioSource.MIC,
            ),
            SpeakerCallRecorder.recordingSourceCandidates("VOICE_COMMUNICATION"),
        )
        assertEquals(
            listOf(
                MediaRecorder.AudioSource.MIC,
                MediaRecorder.AudioSource.CAMCORDER,
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
            ),
            SpeakerCallRecorder.recordingSourceCandidates("MIC"),
        )
    }

    @Test
    fun scheduledSmsJson_roundTripsSortedAndSkipsInvalidEntries() {
        val later = ScheduledSmsItem(id = 2L, address = "01000000002", body = "لاحقاً", scheduledAtMs = 2000L, simSlot = 2)
        val sooner = ScheduledSmsItem(id = 1L, address = "01000000001", body = "قريباً", scheduledAtMs = 1000L, simSlot = 1)
        val encoded = encodeScheduledSmsJson(listOf(later, sooner))
        val decoded = decodeScheduledSmsJson(encoded)

        assertEquals(2, decoded.size)
        assertEquals(1L, decoded[0].id)
        assertEquals(2L, decoded[1].id)
        assertTrue(decoded[0].simSlot == 1)
        assertTrue(decoded[1].body == "لاحقاً")
        assertTrue(decodeScheduledSmsJson("").isEmpty())
    }

    @Test
    fun t9_skipsInvisibleBidiMarksAndSupportsHamzaAlPrefix() {
        val withInvisible = "إسلام \u200Fص\u200Cق\u200Dر"
        val res1 = com.example.util.TruePhoneT9.matchContactFields(withInvisible, emptyList(), "485")
        assertTrue(res1.matched)

        val withHamzaAl = "أحمد ألسكراب"
        val res2 = com.example.util.TruePhoneT9.matchContactFields(withHamzaAl, emptyList(), "485")
        assertTrue(res2.matched)
    }

    @Test
    fun matchKeypadItems_keepsWordTwoNameMatchesAboveMidNumberSubstringsPast100() {
        val filler = (1..130).map { i ->
            com.example.data.model.ContactEntry(
                id = i.toLong(),
                displayName = "جهة $i",
                primaryNumber = "01099485${i.toString().padStart(3, '0')}",
            )
        }
        val target = com.example.data.model.ContactEntry(
            id = 999L,
            displayName = "إسلام صقر",
            primaryNumber = "01001234567",
        )
        val results = com.example.ui.viewmodel.matchKeypadItems("485", filler + target)
        assertTrue(results.size <= 300)
        assertEquals(999L, results.first().contact.id)
    }
}
