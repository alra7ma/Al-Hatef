package com.example

import com.example.call.CALL_BG_PRESETS
import com.example.call.resolveActiveCallBg
import com.example.call.resolveCallBgColors
import com.example.call.resolveIncomingRingtoneUri
import com.example.data.model.AnswerStyle
import com.example.data.model.AnswerStyleGroup
import com.example.data.model.AppSettings
import com.example.data.model.CallFilter
import com.example.data.model.InCallActionKey
import com.example.data.model.SwipeAction
import com.example.data.model.formatLastNameFirst
import com.example.data.model.hasBuiltInReject
import com.example.data.model.parseInCallButtonOrder
import com.example.data.model.settingsGroup
import com.example.data.model.supportsHandleColor
import com.example.data.model.visibleContactsFilterTags
import com.example.data.model.visibleRecentsFilters
import com.example.util.ArabicPhoneUtils
import com.example.util.SettingsJsonCodec
import com.example.util.SettingsJsonExtras
import org.json.JSONObject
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
            answerStyle = AnswerStyle.CIRCLE_DRAG,
            answerStyleConfirmed = true,
            answerBarSize = "LARGE",
            answerGreenHandle = true,
            answerHuaweiStyle = true,
            answerDottedRingTrack = true,
            answerGoldHandle = true,
            answerEmptyCircle = true,
            answerCircleMustReachBtn = true,
            answerLongerCircleDrag = true,
            answerShowSilenceBtn = true,
            answerHideMsgBtn = true,
            answerShowRemindBtn = false,
            answerSwapButtons = true,
            answerShowLabels = false,
            answerButtonCornerDp = 26,
            answerTrackOpacityPct = 42,
            answerHandleSizeDp = 72,
            keypadShowSpeedDialLabels = true,
            pocketModeEnabled = true,
            volumeKeySilence = false,
            strongRingVibration = true,
            incomingCallAnimation = false,
            showIncomingTopLabel = false,
            hideVibrationTip = true,
            customRingtoneUri = "content://media/internal/audio/media/42",
            sim1RingtoneUri = "content://media/internal/audio/media/101",
            sim2RingtoneUri = "content://media/internal/audio/media/202",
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
            showActiveTopLabel = false,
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
            inCallIncomingBgStyle = "CUSTOM_IMAGE",
            inCallIncomingBgUri = "content://media/picker/0/incoming.jpg",
            inCallOutgoingBgStyle = "OCEAN_DARK",
            inCallOutgoingBgUri = "content://media/picker/0/outgoing.jpg",
            contactsTapAction = "CALL",
            contactsSwipeRightAction = SwipeAction.SMS,
            contactsSwipeLeftAction = SwipeAction.BLOCK,
            recentsTapAction = "CALL",
            recentsHiddenFiltersCsv = "UNSAVED,INTERNATIONAL",
            recentsShowCountHeader = false,
            recentsShowSearchBar = false,
            recentsShowSearchIcon = false,
            recentsShowSearchHint = false,
            recentsShowSearchClear = false,
            contactsShowFilterBar = false,
            contactsHiddenFilterTagsCsv = "بنك,عميل",
            contactsShowExportVcfChip = false,
            contactsShowCountHeader = false,
            contactsShowSearchBar = false,
            contactsShowSearchIcon = false,
            contactsShowSearchHint = false,
            contactsShowSearchClear = false,
            contactsShowLetterIndex = false,
            myCardPhotoUri = "file:///data/user/0/com.example/files/my_card_photo_123.jpg",
        )

        val encoded = SettingsJsonCodec.encode(original)
        val decoded = SettingsJsonCodec.decode(encoded, AppSettings())

        assertEquals(AnswerStyle.CIRCLE_DRAG, decoded.answerStyle)
        assertTrue(decoded.answerStyleConfirmed)
        assertEquals("LARGE", decoded.answerBarSize)
        assertTrue(decoded.answerGreenHandle)
        assertTrue(decoded.answerHuaweiStyle)
        assertTrue(decoded.answerDottedRingTrack)
        assertTrue(decoded.answerGoldHandle)
        assertTrue(decoded.answerEmptyCircle)
        assertTrue(decoded.answerCircleMustReachBtn)
        assertTrue(decoded.answerLongerCircleDrag)
        assertTrue(decoded.answerShowSilenceBtn)
        assertTrue(decoded.answerHideMsgBtn)
        assertFalse(decoded.answerShowRemindBtn)
        assertTrue(decoded.answerSwapButtons)
        assertFalse(decoded.answerShowLabels)
        assertEquals(26, decoded.answerButtonCornerDp)
        assertEquals(42, decoded.answerTrackOpacityPct)
        assertEquals(72, decoded.answerHandleSizeDp)
        assertTrue(decoded.keypadShowSpeedDialLabels)
        assertTrue(decoded.pocketModeEnabled)
        assertFalse(decoded.volumeKeySilence)
        assertTrue(decoded.strongRingVibration)
        assertFalse(decoded.incomingCallAnimation)
        assertFalse(decoded.showIncomingTopLabel)
        assertTrue(decoded.hideVibrationTip)
        assertEquals("content://media/internal/audio/media/42", decoded.customRingtoneUri)
        assertEquals("content://media/internal/audio/media/101", decoded.sim1RingtoneUri)
        assertEquals("content://media/internal/audio/media/202", decoded.sim2RingtoneUri)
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
        assertFalse(decoded.showActiveTopLabel)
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
        assertEquals("CUSTOM_IMAGE", decoded.inCallIncomingBgStyle)
        assertEquals("content://media/picker/0/incoming.jpg", decoded.inCallIncomingBgUri)
        assertEquals("OCEAN_DARK", decoded.inCallOutgoingBgStyle)
        assertEquals("content://media/picker/0/outgoing.jpg", decoded.inCallOutgoingBgUri)
        assertEquals("CALL", decoded.contactsTapAction)
        assertEquals(SwipeAction.SMS, decoded.contactsSwipeRightAction)
        assertEquals(SwipeAction.BLOCK, decoded.contactsSwipeLeftAction)
        assertEquals("CALL", decoded.recentsTapAction)
        assertEquals("UNSAVED,INTERNATIONAL", decoded.recentsHiddenFiltersCsv)
        assertFalse(decoded.recentsShowCountHeader)
        assertFalse(decoded.recentsShowSearchBar)
        assertFalse(decoded.recentsShowSearchIcon)
        assertFalse(decoded.recentsShowSearchHint)
        assertFalse(decoded.recentsShowSearchClear)
        assertFalse(decoded.contactsShowFilterBar)
        assertEquals("بنك,عميل", decoded.contactsHiddenFilterTagsCsv)
        assertFalse(decoded.contactsShowExportVcfChip)
        assertFalse(decoded.contactsShowCountHeader)
        assertFalse(decoded.contactsShowSearchBar)
        assertFalse(decoded.contactsShowSearchIcon)
        assertFalse(decoded.contactsShowSearchHint)
        assertFalse(decoded.contactsShowSearchClear)
        assertFalse(decoded.contactsShowLetterIndex)
        assertEquals("file:///data/user/0/com.example/files/my_card_photo_123.jpg", decoded.myCardPhotoUri)
    }

    @Test
    fun settingsJsonExtras_handlesInvalidValuesSafely() {
        val obj = JSONObject()
            .put("answerStyle", "UNKNOWN_STYLE")
            .put("keypadVibrationStrength", 99)
            .put("inCallEndScreenDurationSec", 999)
            .put("contactsTapAction", "INVALID")
            .put("contactsSwipeRightAction", "INVALID")
            .put("contactsSwipeLeftAction", "INVALID")
            .put("recentsTapAction", "INVALID")
            .put("answerButtonCornerDp", 999)
            .put("answerTrackOpacityPct", -10)
            .put("answerHandleSizeDp", 5)
        val decoded = SettingsJsonExtras.decodeFrom(obj, AppSettings())
        assertEquals(AnswerStyle.SLIDE, decoded.answerStyle)
        assertTrue(decoded.keypadVibrationStrength in 0..2)
        assertTrue(decoded.inCallEndScreenDurationSec in setOf(-1, 1, 3, 5))
        assertEquals("DETAILS", decoded.contactsTapAction)
        assertEquals(SwipeAction.CALL, decoded.contactsSwipeRightAction)
        assertEquals(SwipeAction.WHATSAPP, decoded.contactsSwipeLeftAction)
        assertEquals("DETAILS", decoded.recentsTapAction)
        assertTrue(decoded.answerButtonCornerDp in 10..42)
        assertTrue(decoded.answerTrackOpacityPct in 10..60)
        assertTrue(decoded.answerHandleSizeDp in 52..92)
    }

    @Test
    fun filterBarVisibility_keepsFourCoreRecentsFiltersFixedAndHidesContactsBar() {
        val raw = JSONObject().put("recentsHiddenFiltersCsv", "ALL,MISSED,INCOMING,OUTGOING,UNSAVED,PINNED,BAD")
        val decoded = SettingsJsonExtras.decodeFrom(raw, AppSettings())
        val visibleRecents = decoded.visibleRecentsFilters()
        assertTrue(visibleRecents.containsAll(listOf(CallFilter.ALL, CallFilter.MISSED, CallFilter.INCOMING, CallFilter.OUTGOING)))
        assertFalse(visibleRecents.contains(CallFilter.UNSAVED))
        assertFalse(visibleRecents.contains(CallFilter.PINNED))
        assertEquals("UNSAVED,PINNED", decoded.recentsHiddenFiltersCsv)

        val partialContacts = AppSettings(
            customTagsCsv = "عائلة,عمل,أصدقاء,توصيل",
            contactsShowFilterBar = true,
            contactsHiddenFilterTagsCsv = "عمل,توصيل",
        )
        assertEquals(listOf("عائلة", "أصدقاء"), partialContacts.visibleContactsFilterTags())
        assertTrue(partialContacts.copy(contactsShowFilterBar = false).visibleContactsFilterTags().isEmpty())
    }

    @Test
    fun answerStyleHelpers_identifyBuiltInRejectAndSettingsGroups() {
        assertFalse(AnswerStyle.SLIDE.hasBuiltInReject())
        assertFalse(AnswerStyle.IPHONE_STYLE.hasBuiltInReject())
        AnswerStyle.entries.filter { it != AnswerStyle.SLIDE && it != AnswerStyle.IPHONE_STYLE }.forEach { style ->
            assertTrue("Expected built-in reject for $style", style.hasBuiltInReject())
        }
        assertEquals(8, AnswerStyle.entries.size)
        assertEquals(
            listOf(
                AnswerStyle.CIRCLE_BUTTONS,
                AnswerStyle.BIG_BUTTONS,
                AnswerStyle.CIRCLE_DRAG,
                AnswerStyle.DUAL_TRACKS,
                AnswerStyle.CENTER_TRACKS,
                AnswerStyle.OPPO_STYLE,
                AnswerStyle.IPHONE_STYLE,
                AnswerStyle.SLIDE,
            ),
            AnswerStyle.entries,
        )
        assertEquals(AnswerStyleGroup.SINGLE_SLIDER, AnswerStyle.SLIDE.settingsGroup())
        assertEquals(AnswerStyleGroup.DUAL_SLIDERS, AnswerStyle.DUAL_TRACKS.settingsGroup())
        assertEquals(AnswerStyleGroup.DUAL_SLIDERS, AnswerStyle.CENTER_TRACKS.settingsGroup())
        assertEquals(AnswerStyleGroup.CIRCLE_DRAG, AnswerStyle.CIRCLE_DRAG.settingsGroup())
        assertEquals(AnswerStyleGroup.OPPO_VERTICAL, AnswerStyle.OPPO_STYLE.settingsGroup())
        assertEquals(AnswerStyleGroup.IPHONE_SLIDER, AnswerStyle.IPHONE_STYLE.settingsGroup())
        assertEquals(AnswerStyleGroup.ROUND_BUTTONS, AnswerStyle.CIRCLE_BUTTONS.settingsGroup())
        assertEquals(AnswerStyleGroup.BIG_BUTTONS, AnswerStyle.BIG_BUTTONS.settingsGroup())
        assertTrue(AnswerStyle.SLIDE.supportsHandleColor())
        assertTrue(AnswerStyle.CIRCLE_DRAG.supportsHandleColor())
        assertTrue(AnswerStyle.IPHONE_STYLE.supportsHandleColor())
        assertFalse(AnswerStyle.OPPO_STYLE.supportsHandleColor())
        assertFalse(AnswerStyle.CIRCLE_BUTTONS.supportsHandleColor())
        assertFalse(AnswerStyle.BIG_BUTTONS.supportsHandleColor())

        val legacyObj = JSONObject().put("answerStyle", "EMPTY_CIRCLE")
        val migrated = SettingsJsonExtras.decodeFrom(legacyObj, AppSettings())
        assertEquals(AnswerStyle.CIRCLE_DRAG, migrated.answerStyle)
        assertTrue(migrated.answerEmptyCircle)

        val legacyOverride = JSONObject()
            .put("answerStyle", "EMPTY_CIRCLE")
            .put("answerEmptyCircle", false)
        val migratedOverride = SettingsJsonExtras.decodeFrom(legacyOverride, AppSettings())
        assertEquals(AnswerStyle.CIRCLE_DRAG, migratedOverride.answerStyle)
        assertFalse(migratedOverride.answerEmptyCircle)
    }

    @Test
    fun callBackgroundHelpers_resolveIncomingActiveAndOutgoingSeparately() {
        val settings = AppSettings(
            inCallBgStyle = "WARM_DARK",
            inCallIncomingBgStyle = "CUSTOM_IMAGE",
            inCallIncomingBgUri = "content://in/img.jpg",
            inCallActiveBgStyle = "OCEAN_DARK",
            inCallActiveBgUri = "",
            inCallOutgoingBgStyle = "EMERALD_DARK",
            inCallOutgoingBgUri = "content://out/img.jpg",
        )
        assertEquals("CUSTOM_IMAGE" to "content://in/img.jpg", resolveActiveCallBg(true, settings))
        assertEquals("OCEAN_DARK" to "", resolveActiveCallBg(true, settings, isActive = true))
        assertEquals("EMERALD_DARK" to "", resolveActiveCallBg(false, settings))
        val fallbackActive = settings.copy(inCallActiveBgStyle = "")
        assertEquals("CUSTOM_IMAGE" to "content://in/img.jpg", resolveActiveCallBg(true, fallbackActive, isActive = true))
        assertEquals("EMERALD_DARK" to "", resolveActiveCallBg(false, fallbackActive, isActive = true))
        assertEquals(resolveCallBgColors("WARM_DARK"), resolveCallBgColors("CUSTOM_IMAGE", "WARM_DARK"))
        assertTrue(CALL_BG_PRESETS.size >= 6)
        assertEquals(8, AnswerStyle.entries.size)
    }

    @Test
    fun simRingtoneResolution_followsContactThenSimThenDefault() {
        val settings = AppSettings(
            customRingtoneUri = "content://default",
            sim1RingtoneUri = "content://sim1",
            sim2RingtoneUri = "content://sim2",
        )
        assertEquals("content://contact", resolveIncomingRingtoneUri("content://contact", 1, settings))
        assertEquals("content://sim1", resolveIncomingRingtoneUri("", 1, settings))
        assertEquals("content://sim2", resolveIncomingRingtoneUri("", 2, settings))
        assertEquals("content://default", resolveIncomingRingtoneUri("", 0, settings))
        assertEquals("content://default", resolveIncomingRingtoneUri("", 2, settings.copy(sim2RingtoneUri = "")))
    }

    @Test
    fun smsSenderValidation_distinguishesNumbersFromAlphanumericSenders() {
        assertFalse(ArabicPhoneUtils.isDialableAddress("VF-Cash"))
        assertFalse(ArabicPhoneUtils.isSmsReplyableAddress("VF-Cash"))
        assertFalse(ArabicPhoneUtils.isDialableAddress("Vodafone"))
        assertFalse(ArabicPhoneUtils.isSmsReplyableAddress("رقم مخفي"))
        assertFalse(ArabicPhoneUtils.isDialableAddress(""))
        assertTrue(ArabicPhoneUtils.isDialableAddress("01028504731"))
        assertTrue(ArabicPhoneUtils.isSmsReplyableAddress("01028504731"))
        assertTrue(ArabicPhoneUtils.isDialableAddress("+20 10 2850 4731"))
        assertTrue(ArabicPhoneUtils.isSmsReplyableAddress("+20 10 2850 4731"))
        assertTrue(ArabicPhoneUtils.isDialableAddress("888"))
        assertTrue(ArabicPhoneUtils.isSmsReplyableAddress("888"))
        assertTrue(ArabicPhoneUtils.isDialableAddress("*365*90#"))
        assertFalse(ArabicPhoneUtils.isSmsReplyableAddress("*365*90#"))
    }

    @Test
    fun contactEditorHelper_normalizesPhonesAndDetectsReadOnlyAccounts() {
        val raw = listOf(
            com.example.data.repository.EditablePhoneItem("  010 2850 4731  ", 2, "موبايل"),
            com.example.data.repository.EditablePhoneItem("", 2, "موبايل"),
            com.example.data.repository.EditablePhoneItem("+201028504731", 1, "منزل"),
            com.example.data.repository.EditablePhoneItem("011 2233 4455", 3, "عمل"),
        )
        val normalized = com.example.data.repository.ContactEditorHelper.normalizePhoneDrafts(raw)
        assertEquals(2, normalized.size)
        assertEquals("01028504731", normalized[0].number)
        assertEquals("موبايل", normalized[0].labelAr)
        assertEquals("01122334455", normalized[1].number)
        assertEquals("عمل", normalized[1].labelAr)

        assertTrue(com.example.data.repository.ContactEditorHelper.isReadOnlyAccountType("com.whatsapp"))
        assertTrue(com.example.data.repository.ContactEditorHelper.isReadOnlyAccountType("org.telegram.messenger"))
        assertFalse(com.example.data.repository.ContactEditorHelper.isReadOnlyAccountType("com.google"))
        assertFalse(com.example.data.repository.ContactEditorHelper.isReadOnlyAccountType(null))
    }

    @Test
    fun flipToSilence_requiresAlmostCompleteFlipAndRejectsShakes() {
        val isFlipped = com.example.call.InCallActivity::isAlmostFaceDownFlip
        assertFalse(isFlipped(0f, 0f, 9.81f))     // face-up (0%)
        assertFalse(isFlipped(0f, 9.81f, 0f))     // upright (50%)
        assertFalse(isFlipped(0f, 6.94f, -6.94f)) // 135° (75%)
        assertFalse(isFlipped(0f, 5.70f, -8.00f)) // old threshold (~80%)
        assertTrue(isFlipped(0f, 4.45f, -8.75f))  // ~153° (85%)
        assertTrue(isFlipped(0f, 0f, -9.81f))     // face-down (100%)
        assertFalse(isFlipped(0f, 0f, -20.0f))    // hard shake spike
    }

    @Test
    fun tabShortcuts_useDedicatedIconsForNonKeypadTabs() {
        assertEquals(R.drawable.ic_shortcut_messages, com.example.system.TabShortcutHelper.iconResForTab(com.example.data.model.AppTab.MESSAGES))
        assertEquals(R.mipmap.ic_launcher_round, com.example.system.TabShortcutHelper.iconResForTab(com.example.data.model.AppTab.KEYPAD))
        com.example.data.model.AppTab.entries
            .filter { it != com.example.data.model.AppTab.KEYPAD }
            .forEach { tab ->
                assertNotEquals(
                    "Tab $tab should use its own icon instead of the phone launcher icon",
                    R.mipmap.ic_launcher_round,
                    com.example.system.TabShortcutHelper.iconResForTab(tab),
                )
            }
    }

    @Test
    fun postCallSummaryAndDefaultSim_defaultsAndSearchIndex() {
        val defaults = AppSettings()
        assertFalse(defaults.showPostCallSummary)
        assertEquals(0, defaults.defaultSim)

        val encodedOff = SettingsJsonCodec.encode(defaults)
        assertFalse(SettingsJsonCodec.decode(encodedOff, AppSettings()).showPostCallSummary)

        val encodedOn = SettingsJsonCodec.encode(defaults.copy(showPostCallSummary = true, defaultSim = 2))
        val decodedOn = SettingsJsonCodec.decode(encodedOn, AppSettings())
        assertTrue(decodedOn.showPostCallSummary)
        assertEquals(2, decodedOn.defaultSim)
    }
}

