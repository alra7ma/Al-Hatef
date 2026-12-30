package com.example

import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.data.prefs.SmsQuickSlot
import com.example.data.prefs.decodeQuickSlotsJson
import com.example.data.prefs.encodeQuickSlotsJson
import com.example.data.prefs.planStarredDeletion
import com.example.data.prefs.smsThreadKey
import com.example.ui.components.CALL_BUTTON_ICON_KEYS
import com.example.ui.viewmodel.matchKeypadItems
import com.example.util.ArabicPhoneUtils
import com.example.util.SettingsJsonCodec
import com.example.util.TruePhoneT9
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class AlHatefBatchExtrasTest {

    @Test
    fun starredDeletionPlanSeparatesStarredAndRegular() {
        val plan = planStarredDeletion(selectedIds = listOf(1L, 2L, 3L, 4L), starredIds = setOf(2L, 4L, 9L))
        assertTrue(plan.containsStarred)
        assertEquals(2, plan.starredCount)
        assertEquals(listOf(1L, 3L), plan.nonStarredIds)

        val noStar = planStarredDeletion(selectedIds = listOf(1L, 3L), starredIds = setOf(2L))
        assertFalse(noStar.containsStarred)
        assertEquals(0, noStar.starredCount)
        assertEquals(listOf(1L, 3L), noStar.nonStarredIds)
    }

    @Test
    fun quickSlotsJsonRoundTripsSixSlots() {
        val input = List(6) { i ->
            if (i == 0) SmsQuickSlot(i, "أمي", "01012345678", "/files/a.jpg")
            else if (i == 5) SmsQuickSlot(i, "العمل", "+201200000001", "")
            else SmsQuickSlot(i)
        }
        val decoded = decodeQuickSlotsJson(encodeQuickSlotsJson(input))
        assertEquals(6, decoded.size)
        assertEquals("أمي", decoded[0].name)
        assertEquals("01012345678", decoded[0].phone)
        assertEquals("/files/a.jpg", decoded[0].photoUri)
        assertEquals("العمل", decoded[5].name)
        assertEquals("+201200000001", decoded[5].phone)
    }

    @Test
    fun smsThreadKeyNormalizesEgyptianPrefix() {
        assertEquals(smsThreadKey("+201012345678"), smsThreadKey("01012345678"))
        assertEquals(smsThreadKey("010 1234 5678"), smsThreadKey("201012345678"))
    }

    @Test
    fun callButtonIconWhitelistHasFiveAndRoundTrips() {
        assertEquals(5, CALL_BUTTON_ICON_KEYS.size)
        val original = AppSettings(callButtonIcon = "HEADSET_MIC")
        val json = SettingsJsonCodec.encode(original)
        val parsed = SettingsJsonCodec.decode(json, AppSettings())
        assertEquals("HEADSET_MIC", parsed.callButtonIcon)
        json.put("callButtonIcon", "UNKNOWN_ICON")
        val bad = SettingsJsonCodec.decode(json, AppSettings())
        assertEquals("PHONE", bad.callButtonIcon)
    }

    @Test
    fun t9MatchesPersianVariantsAlefWaslaAndMoreThanFifteenContacts() {
        assertEquals('8', ArabicPhoneUtils.charToT9Digit('ک'))
        assertEquals('7', ArabicPhoneUtils.charToT9Digit('ی'))
        assertTrue(TruePhoneT9.matchContactFields("ٱلقاهرة", emptyList(), ArabicPhoneUtils.toT9("قاهر")).matched)

        val contacts = (1..25).map { idx ->
            ContactEntry(
                id = idx.toLong(),
                displayName = "أحمد $idx",
                primaryNumber = "01000000${idx.toString().padStart(2, '0')}",
            )
        }
        val matches = matchKeypadItems(ArabicPhoneUtils.toT9("أحمد"), contacts, emptyMap())
        assertEquals(25, matches.size)
    }
}
