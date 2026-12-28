package com.example

import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.data.model.InCallActionKey
import com.example.data.model.formatLastNameFirst
import com.example.data.model.parseInCallButtonOrder
import com.example.util.SettingsJsonCodec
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
@Config(sdk = [36])
class AlHatefSettingsRedesignTest {

    @Test
    fun parseInCallButtonOrder_fillsMissingAndDeduplicates() {
        val res = parseInCallButtonOrder("HOLD, MUTE, HOLD, INVALID_KEY")
        assertEquals(6, res.size)
        assertEquals(InCallActionKey.HOLD, res[0])
        assertEquals(InCallActionKey.MUTE, res[1])
        assertTrue(res.containsAll(InCallActionKey.entries))
    }

    @Test
    fun formatLastNameFirst_swapsMultiWordNames() {
        assertEquals("قطب أحمد", formatLastNameFirst("أحمد قطب"))
        assertEquals("محمد أحمد علي", formatLastNameFirst("أحمد علي محمد"))
        assertEquals("خالد", formatLastNameFirst("  خالد  "))
        assertEquals("", formatLastNameFirst("   "))
    }

    @Test
    fun settingsJsonExtras_roundTripsAllNewFields() {
        val original = AppSettings(
            answerStyle = AnswerStyle.SWIPE_UP_DOWN,
            answerBarSize = "LARGE",
            answerGreenHandle = true,
            answerHuaweiStyle = true,
            answerDottedRingTrack = true,
            answerGoldHandle = true,
            answerCircleMustReachBtn = true,
            answerLongerCircleDrag = true,
            answerShowSilenceBtn = true,
            answerHideMsgBtn = true,
            pocketModeEnabled = true,
            strongRingVibration = true,
            incomingCallAnimation = false,
            hideVibrationTip = true,
            customRingtoneUri = "content://media/internal/audio/media/42",
            inCallPhotoSize = "XLARGE",
            inCallGlassBorder = true,
            inCallEndInButtonRow = true,
            inCallHideContactsBtn = true,
            inCallReorderButtons = true,
            inCallButtonOrderCsv = "SPEAKER,MUTE,HOLD,ADD,KEYPAD,CONTACTS",
            inCallShowNavButtons = true,
            inCallBubbleEnabled = false,
            inCallProximityScreenOff = false,
            inCallPortraitLock = false,
            inCallButtonsPosition = "BOTTOM",
            inCallShowNumberUnderName = false,
            inCallEndScreenDurationSec = 5,
            inCallPostCallButtons = false,
            inCallHideAvatarOverPhoto = true,
            inCallDarkScrimBehindButtons = false,
            recentsShowCarrierName = true,
            recentsLastNameFirst = true,
            recentsShowCallCount = false,
            recentsShowDuration = true,
            recentsShowTimeForOlder = true,
            recentsLighterNames = true,
            recentsShowSimBadge = false,
            missedCallReminder60Min = true,
            confirmSwipeDelete = true,
            swipeCallBackEnabled = false,
            groupCallsByPerson = true,
            keypadShowPasteButton = false,
            inCallDialpadTones = false,
            keypadForceVibrate = true,
            keypadCallButtonMode = "SWIPE",
            keypadVibrationStrength = 2,
            recentsShowKeypadFab = true,
            recentsKeepKeypadOpen = true,
            smsShowSimPickerPerMsg = false,
            smsChatBubbleNotifs = true,
            keypadDualSimCallButtons = true,
            otherAppsWhatsAppEnabled = false,
            otherAppsWhatsAppBizEnabled = false,
            otherAppsTelegramEnabled = false,
        )

        val encoded = SettingsJsonCodec.encode(original)
        val decoded = SettingsJsonCodec.decode(encoded, AppSettings())

        assertEquals(AnswerStyle.SWIPE_UP_DOWN, decoded.answerStyle)
        assertEquals("LARGE", decoded.answerBarSize)
        assertTrue(decoded.answerGreenHandle)
        assertTrue(decoded.answerHuaweiStyle)
        assertTrue(decoded.answerDottedRingTrack)
        assertTrue(decoded.answerGoldHandle)
        assertTrue(decoded.answerCircleMustReachBtn)
        assertTrue(decoded.answerLongerCircleDrag)
        assertTrue(decoded.answerShowSilenceBtn)
        assertTrue(decoded.answerHideMsgBtn)
        assertTrue(decoded.pocketModeEnabled)
        assertTrue(decoded.strongRingVibration)
        assertFalse(decoded.incomingCallAnimation)
        assertTrue(decoded.hideVibrationTip)
        assertEquals("content://media/internal/audio/media/42", decoded.customRingtoneUri)
        assertEquals("XLARGE", decoded.inCallPhotoSize)
        assertTrue(decoded.inCallGlassBorder)
        assertTrue(decoded.inCallEndInButtonRow)
        assertTrue(decoded.inCallHideContactsBtn)
        assertTrue(decoded.inCallReorderButtons)
        assertEquals("SPEAKER,MUTE,HOLD,ADD,KEYPAD,CONTACTS", decoded.inCallButtonOrderCsv)
        assertTrue(decoded.inCallShowNavButtons)
        assertFalse(decoded.inCallBubbleEnabled)
        assertFalse(decoded.inCallProximityScreenOff)
        assertFalse(decoded.inCallPortraitLock)
        assertEquals("BOTTOM", decoded.inCallButtonsPosition)
        assertFalse(decoded.inCallShowNumberUnderName)
        assertEquals(5, decoded.inCallEndScreenDurationSec)
        assertFalse(decoded.inCallPostCallButtons)
        assertTrue(decoded.inCallHideAvatarOverPhoto)
        assertFalse(decoded.inCallDarkScrimBehindButtons)
        assertTrue(decoded.recentsShowCarrierName)
        assertTrue(decoded.recentsLastNameFirst)
        assertFalse(decoded.recentsShowCallCount)
        assertTrue(decoded.recentsShowDuration)
        assertTrue(decoded.recentsShowTimeForOlder)
        assertTrue(decoded.recentsLighterNames)
        assertFalse(decoded.recentsShowSimBadge)
        assertTrue(decoded.missedCallReminder60Min)
        assertTrue(decoded.confirmSwipeDelete)
        assertFalse(decoded.swipeCallBackEnabled)
        assertTrue(decoded.groupCallsByPerson)
        assertFalse(decoded.keypadShowPasteButton)
        assertFalse(decoded.inCallDialpadTones)
        assertTrue(decoded.keypadForceVibrate)
        assertEquals("SWIPE", decoded.keypadCallButtonMode)
        assertEquals(2, decoded.keypadVibrationStrength)
        assertTrue(decoded.recentsShowKeypadFab)
        assertTrue(decoded.recentsKeepKeypadOpen)
        assertFalse(decoded.smsShowSimPickerPerMsg)
        assertTrue(decoded.smsChatBubbleNotifs)
        assertTrue(decoded.keypadDualSimCallButtons)
        assertFalse(decoded.otherAppsWhatsAppEnabled)
        assertFalse(decoded.otherAppsWhatsAppBizEnabled)
        assertFalse(decoded.otherAppsTelegramEnabled)
    }

    @Test
    fun settingsJsonExtras_handlesInvalidValuesSafely() {
        val obj = JSONObject()
            .put("answerStyle", "UNKNOWN_STYLE")
            .put("keypadVibrationStrength", 99)
            .put("inCallEndScreenDurationSec", 999)
        val decoded = SettingsJsonExtras.decodeFrom(obj, AppSettings())
        assertEquals(AnswerStyle.SLIDE, decoded.answerStyle)
        assertTrue(decoded.keypadVibrationStrength in 0..2)
        assertTrue(decoded.inCallEndScreenDurationSec in setOf(-1, 1, 3, 5))
    }
}
