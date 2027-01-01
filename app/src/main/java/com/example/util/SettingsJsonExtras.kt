package com.example.util

import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.data.model.CallFilter
import com.example.data.model.SwipeAction
import org.json.JSONObject

internal object SettingsJsonExtras {
    fun encodeInto(o: JSONObject, s: AppSettings) {
        o.put("answerStyle", s.answerStyle.name)
        o.put("answerStyleConfirmed", s.answerStyleConfirmed)
        o.put("answerBarSize", s.answerBarSize)
        o.put("answerGreenHandle", s.answerGreenHandle)
        o.put("answerHuaweiStyle", s.answerHuaweiStyle)
        o.put("answerDottedRingTrack", s.answerDottedRingTrack)
        o.put("answerGoldHandle", s.answerGoldHandle)
        o.put("answerEmptyCircle", s.answerEmptyCircle)
        o.put("answerCircleMustReachBtn", s.answerCircleMustReachBtn)
        o.put("answerLongerCircleDrag", s.answerLongerCircleDrag)
        o.put("answerShowSilenceBtn", s.answerShowSilenceBtn)
        o.put("answerHideMsgBtn", s.answerHideMsgBtn)
        o.put("answerShowRemindBtn", s.answerShowRemindBtn)
        o.put("answerSwapButtons", s.answerSwapButtons)
        o.put("answerShowLabels", s.answerShowLabels)
        o.put("answerButtonCornerDp", s.answerButtonCornerDp)
        o.put("answerTrackOpacityPct", s.answerTrackOpacityPct)
        o.put("answerHandleSizeDp", s.answerHandleSizeDp)
        o.put("pocketModeEnabled", s.pocketModeEnabled)
        o.put("volumeKeySilence", s.volumeKeySilence)
        o.put("strongRingVibration", s.strongRingVibration)
        o.put("incomingCallAnimation", s.incomingCallAnimation)
        o.put("showIncomingTopLabel", s.showIncomingTopLabel)
        o.put("hideVibrationTip", s.hideVibrationTip)
        o.put("customRingtoneUri", s.customRingtoneUri)
        o.put("sim1RingtoneUri", s.sim1RingtoneUri)
        o.put("sim2RingtoneUri", s.sim2RingtoneUri)
        o.put("inCallPhotoSize", s.inCallPhotoSize)
        o.put("inCallGlassBorder", s.inCallGlassBorder)
        o.put("inCallEndInButtonRow", s.inCallEndInButtonRow)
        o.put("inCallHideContactsBtn", s.inCallHideContactsBtn)
        o.put("inCallReorderButtons", s.inCallReorderButtons)
        o.put("inCallButtonOrderCsv", s.inCallButtonOrderCsv)
        o.put("inCallShowNavButtons", s.inCallShowNavButtons)
        o.put("inCallBubbleEnabled", s.inCallBubbleEnabled)
        o.put("inCallProximityScreenOff", s.inCallProximityScreenOff)
        o.put("inCallPortraitLock", s.inCallPortraitLock)
        o.put("inCallButtonsPosition", s.inCallButtonsPosition)
        o.put("inCallShowNumberUnderName", s.inCallShowNumberUnderName)
        o.put("showActiveTopLabel", s.showActiveTopLabel)
        o.put("inCallEndScreenDurationSec", s.inCallEndScreenDurationSec)
        o.put("inCallPostCallButtons", s.inCallPostCallButtons)
        o.put("inCallHideAvatarOverPhoto", s.inCallHideAvatarOverPhoto)
        o.put("inCallDarkScrimBehindButtons", s.inCallDarkScrimBehindButtons)
        o.put("recentsShowCarrierName", s.recentsShowCarrierName)
        o.put("recentsLastNameFirst", s.recentsLastNameFirst)
        o.put("recentsShowCallCount", s.recentsShowCallCount)
        o.put("recentsShowDuration", s.recentsShowDuration)
        o.put("recentsShowTimeForOlder", s.recentsShowTimeForOlder)
        o.put("recentsLighterNames", s.recentsLighterNames)
        o.put("recentsShowSimBadge", s.recentsShowSimBadge)
        o.put("missedCallReminder60Min", s.missedCallReminder60Min)
        o.put("confirmSwipeDelete", s.confirmSwipeDelete)
        o.put("swipeCallBackEnabled", s.swipeCallBackEnabled)
        o.put("groupCallsByPerson", s.groupCallsByPerson)
        o.put("keypadShowPasteButton", s.keypadShowPasteButton)
        o.put("keypadShowSpeedDialLabels", s.keypadShowSpeedDialLabels)
        o.put("inCallDialpadTones", s.inCallDialpadTones)
        o.put("keypadForceVibrate", s.keypadForceVibrate)
        o.put("keypadCallButtonMode", s.keypadCallButtonMode)
        o.put("callButtonIcon", s.callButtonIcon)
        o.put("keypadVibrationStrength", s.keypadVibrationStrength)
        o.put("recentsShowKeypadFab", s.recentsShowKeypadFab)
        o.put("recentsKeepKeypadOpen", s.recentsKeepKeypadOpen)
        o.put("smsShowSimPickerPerMsg", s.smsShowSimPickerPerMsg)
        o.put("smsChatBubbleNotifs", s.smsChatBubbleNotifs)
        o.put("smsShowSimBadges", s.sms.showSimBadges)
        o.put("smsShowSearchBar", s.sms.showSearchBar)
        o.put("smsShowPinnedRow", s.sms.showPinnedRow)
        o.put("smsShowArchiveChip", s.sms.showArchiveChip)
        o.put("smsShowSenderPrefix", s.sms.showSenderPrefix)
        o.put("smsPreviewLines", s.sms.previewLines.coerceIn(1, 3))
        o.put("smsShowDayHeaders", s.sms.showDayHeaders)
        o.put("smsShowStarButtons", s.sms.showStarButtons)
        o.put("smsShowCharCounter", s.sms.showCharCounter)
        o.put("smsHideNotificationContent", s.sms.hideNotificationContent)
        o.put("smsSignatureEnabled", s.sms.signatureEnabled)
        o.put("smsSignatureText", s.sms.signatureText)
        o.put("smsDefaultMode", s.sms.defaultMode)
        o.put("keypadDualSimCallButtons", s.keypadDualSimCallButtons)
        o.put("otherAppsWhatsAppEnabled", s.otherAppsWhatsAppEnabled)
        o.put("otherAppsWhatsAppBizEnabled", s.otherAppsWhatsAppBizEnabled)
        o.put("otherAppsTelegramEnabled", s.otherAppsTelegramEnabled)
        o.put("inCallIncomingBgStyle", s.inCallIncomingBgStyle)
        o.put("inCallIncomingBgUri", s.inCallIncomingBgUri)
        o.put("inCallOutgoingBgStyle", s.inCallOutgoingBgStyle)
        o.put("inCallOutgoingBgUri", s.inCallOutgoingBgUri)
        o.put("contactsTapAction", s.contactsTapAction)
        o.put("contactsSwipeRightAction", s.contactsSwipeRightAction.name)
        o.put("contactsSwipeLeftAction", s.contactsSwipeLeftAction.name)
        o.put("recentsTapAction", s.recentsTapAction)
        o.put("recentsHiddenFiltersCsv", s.recentsHiddenFiltersCsv)
        o.put("recentsShowCountHeader", s.recentsShowCountHeader)
        o.put("recentsShowSearchBar", s.recentsShowSearchBar)
        o.put("recentsShowSearchIcon", s.recentsShowSearchIcon)
        o.put("recentsShowSearchHint", s.recentsShowSearchHint)
        o.put("recentsShowSearchClear", s.recentsShowSearchClear)
        o.put("contactsShowFilterBar", s.contactsShowFilterBar)
        o.put("contactsHiddenFilterTagsCsv", s.contactsHiddenFilterTagsCsv)
        o.put("contactsShowExportVcfChip", s.contactsShowExportVcfChip)
        o.put("contactsShowCountHeader", s.contactsShowCountHeader)
        o.put("contactsShowSearchBar", s.contactsShowSearchBar)
        o.put("contactsShowSearchIcon", s.contactsShowSearchIcon)
        o.put("contactsShowSearchHint", s.contactsShowSearchHint)
        o.put("contactsShowSearchClear", s.contactsShowSearchClear)
        o.put("contactsShowLetterIndex", s.contactsShowLetterIndex)
        o.put("recordingsFolderUri", s.recordingsFolderUri)
        o.put("backupsFolderUri", s.backupsFolderUri)
        o.put("callRecordingSource", s.callRecordingSource)
        o.put("callRecordingFormat", s.callRecordingFormat)
        o.put("callRecordingQuality", s.callRecordingQuality)
        o.put("callRecordingChannels", s.callRecordingChannels)
        o.put("callRecordingDelaySec", s.callRecordingDelaySec)
        o.put("autoRecordIncoming", s.autoRecordIncoming)
        o.put("autoRecordOutgoing", s.autoRecordOutgoing)
        o.put("recordingFilenamePattern", s.recordingFilenamePattern)
        o.put("autoSpeakerOnRecord", s.autoSpeakerOnRecord)
        o.put("autoCallRecordMode", s.autoCallRecordMode)
        o.put("autoRecordIncludeCsv", s.autoRecordIncludeCsv)
        o.put("autoRecordExcludeCsv", s.autoRecordExcludeCsv)
        o.put("autoBackupIntervalDays", s.autoBackupIntervalDays)
        o.put("lastAutoBackupMs", s.lastAutoBackupMs)
        o.put("announceDelaySec", s.announceDelaySec)
        o.put("announceRepeatIntervalSec", s.announceRepeatIntervalSec)
        o.put("announcePrefix", s.announcePrefix)
        o.put("announceSpeechRate", s.announceSpeechRate.toDouble())
        o.put("announcePitch", s.announcePitch.toDouble())
        o.put("announceUnknownCallers", s.announceUnknownCallers)
        o.put("announceRespectSilent", s.announceRespectSilent)
        o.put("announceHeadsetOnly", s.announceHeadsetOnly)
        o.put("announceSpeakSimName", s.announceSpeakSimName)
        o.put("announceSpeakTagOrOrg", s.announceSpeakTagOrOrg)
        o.put("announceNeverListCsv", s.announceNeverListCsv)
        o.put("announceAlwaysVipListCsv", s.announceAlwaysVipListCsv)
        o.put("recordingsRetentionDays", s.recordingsRetentionDays)
    }

    fun decodeFrom(o: JSONObject, base: AppSettings): AppSettings {
        val rawAnswerStyle = o.optString("answerStyle")
        val migratedEmptyCircle = rawAnswerStyle == "EMPTY_CIRCLE"
        val resolvedAnswerStyle = if (migratedEmptyCircle) {
            AnswerStyle.CIRCLE_DRAG
        } else {
            runCatching { AnswerStyle.valueOf(rawAnswerStyle) }.getOrDefault(base.answerStyle)
        }
        return base.copy(
            answerStyle = resolvedAnswerStyle,
            answerStyleConfirmed = o.optBoolean("answerStyleConfirmed", base.answerStyleConfirmed),
            answerBarSize = o.optString("answerBarSize", base.answerBarSize).takeIf { it in setOf("NORMAL", "LARGE") } ?: "NORMAL",
            answerGreenHandle = o.optBoolean("answerGreenHandle", base.answerGreenHandle),
            answerHuaweiStyle = o.optBoolean("answerHuaweiStyle", base.answerHuaweiStyle),
            answerDottedRingTrack = o.optBoolean("answerDottedRingTrack", base.answerDottedRingTrack),
            answerGoldHandle = o.optBoolean("answerGoldHandle", base.answerGoldHandle),
            answerEmptyCircle = if (o.has("answerEmptyCircle")) {
                o.optBoolean("answerEmptyCircle", base.answerEmptyCircle)
            } else if (migratedEmptyCircle) {
                true
            } else {
                base.answerEmptyCircle
            },
            answerCircleMustReachBtn = o.optBoolean("answerCircleMustReachBtn", base.answerCircleMustReachBtn),
            answerLongerCircleDrag = o.optBoolean("answerLongerCircleDrag", base.answerLongerCircleDrag),
        answerShowSilenceBtn = o.optBoolean("answerShowSilenceBtn", base.answerShowSilenceBtn),
        answerHideMsgBtn = o.optBoolean("answerHideMsgBtn", base.answerHideMsgBtn),
        answerShowRemindBtn = o.optBoolean("answerShowRemindBtn", base.answerShowRemindBtn),
        answerSwapButtons = o.optBoolean("answerSwapButtons", base.answerSwapButtons),
        answerShowLabels = o.optBoolean("answerShowLabels", base.answerShowLabels),
        answerButtonCornerDp = o.optInt("answerButtonCornerDp", base.answerButtonCornerDp).coerceIn(10, 42),
        answerTrackOpacityPct = o.optInt("answerTrackOpacityPct", base.answerTrackOpacityPct).coerceIn(10, 60),
        answerHandleSizeDp = o.optInt("answerHandleSizeDp", base.answerHandleSizeDp).coerceIn(52, 92),
        pocketModeEnabled = o.optBoolean("pocketModeEnabled", base.pocketModeEnabled),
        volumeKeySilence = o.optBoolean("volumeKeySilence", base.volumeKeySilence),
        strongRingVibration = o.optBoolean("strongRingVibration", base.strongRingVibration),
        incomingCallAnimation = o.optBoolean("incomingCallAnimation", base.incomingCallAnimation),
        showIncomingTopLabel = o.optBoolean("showIncomingTopLabel", base.showIncomingTopLabel),
        hideVibrationTip = o.optBoolean("hideVibrationTip", base.hideVibrationTip),
        customRingtoneUri = o.optString("customRingtoneUri", base.customRingtoneUri),
        sim1RingtoneUri = o.optString("sim1RingtoneUri", base.sim1RingtoneUri),
        sim2RingtoneUri = o.optString("sim2RingtoneUri", base.sim2RingtoneUri),
        inCallPhotoSize = o.optString("inCallPhotoSize", base.inCallPhotoSize).takeIf { it in setOf("NORMAL", "LARGE", "XLARGE") } ?: "NORMAL",
        inCallGlassBorder = o.optBoolean("inCallGlassBorder", base.inCallGlassBorder),
        inCallEndInButtonRow = o.optBoolean("inCallEndInButtonRow", base.inCallEndInButtonRow),
        inCallHideContactsBtn = o.optBoolean("inCallHideContactsBtn", base.inCallHideContactsBtn),
        inCallReorderButtons = o.optBoolean("inCallReorderButtons", base.inCallReorderButtons),
        inCallButtonOrderCsv = o.optString("inCallButtonOrderCsv", base.inCallButtonOrderCsv),
        inCallShowNavButtons = o.optBoolean("inCallShowNavButtons", base.inCallShowNavButtons),
        inCallBubbleEnabled = o.optBoolean("inCallBubbleEnabled", base.inCallBubbleEnabled),
        inCallProximityScreenOff = o.optBoolean("inCallProximityScreenOff", base.inCallProximityScreenOff),
        inCallPortraitLock = o.optBoolean("inCallPortraitLock", base.inCallPortraitLock),
        inCallButtonsPosition = o.optString("inCallButtonsPosition", base.inCallButtonsPosition).takeIf { it in setOf("DEFAULT", "LOWER", "BOTTOM") } ?: "DEFAULT",
        inCallShowNumberUnderName = o.optBoolean("inCallShowNumberUnderName", base.inCallShowNumberUnderName),
        showActiveTopLabel = o.optBoolean("showActiveTopLabel", base.showActiveTopLabel),
        inCallEndScreenDurationSec = o.optInt("inCallEndScreenDurationSec", base.inCallEndScreenDurationSec).takeIf { it in setOf(-1, 1, 3, 5) } ?: 1,
        inCallPostCallButtons = o.optBoolean("inCallPostCallButtons", base.inCallPostCallButtons),
        inCallHideAvatarOverPhoto = o.optBoolean("inCallHideAvatarOverPhoto", base.inCallHideAvatarOverPhoto),
        inCallDarkScrimBehindButtons = o.optBoolean("inCallDarkScrimBehindButtons", base.inCallDarkScrimBehindButtons),
        recentsShowCarrierName = o.optBoolean("recentsShowCarrierName", base.recentsShowCarrierName),
        recentsLastNameFirst = o.optBoolean("recentsLastNameFirst", base.recentsLastNameFirst),
        recentsShowCallCount = o.optBoolean("recentsShowCallCount", base.recentsShowCallCount),
        recentsShowDuration = o.optBoolean("recentsShowDuration", base.recentsShowDuration),
        recentsShowTimeForOlder = o.optBoolean("recentsShowTimeForOlder", base.recentsShowTimeForOlder),
        recentsLighterNames = o.optBoolean("recentsLighterNames", base.recentsLighterNames),
        recentsShowSimBadge = o.optBoolean("recentsShowSimBadge", base.recentsShowSimBadge),
        missedCallReminder60Min = o.optBoolean("missedCallReminder60Min", base.missedCallReminder60Min),
        confirmSwipeDelete = o.optBoolean("confirmSwipeDelete", base.confirmSwipeDelete),
        swipeCallBackEnabled = o.optBoolean("swipeCallBackEnabled", base.swipeCallBackEnabled),
        groupCallsByPerson = o.optBoolean("groupCallsByPerson", base.groupCallsByPerson),
        keypadShowPasteButton = o.optBoolean("keypadShowPasteButton", base.keypadShowPasteButton),
        keypadShowSpeedDialLabels = o.optBoolean("keypadShowSpeedDialLabels", base.keypadShowSpeedDialLabels),
        inCallDialpadTones = o.optBoolean("inCallDialpadTones", base.inCallDialpadTones),
        keypadForceVibrate = o.optBoolean("keypadForceVibrate", base.keypadForceVibrate),
        keypadCallButtonMode = o.optString("keypadCallButtonMode", base.keypadCallButtonMode).takeIf { it in setOf("TAP", "SWIPE") } ?: "TAP",
        callButtonIcon = o.optString("callButtonIcon", base.callButtonIcon).takeIf { it in setOf("PHONE", "PHONE_IN_TALK", "CALL_MADE", "HEADSET_MIC", "WIFI_CALLING") } ?: "PHONE",
        keypadVibrationStrength = o.optInt("keypadVibrationStrength", base.keypadVibrationStrength).coerceIn(0, 2),
        recentsShowKeypadFab = o.optBoolean("recentsShowKeypadFab", base.recentsShowKeypadFab),
        recentsKeepKeypadOpen = o.optBoolean("recentsKeepKeypadOpen", base.recentsKeepKeypadOpen),
        smsShowSimPickerPerMsg = o.optBoolean("smsShowSimPickerPerMsg", base.smsShowSimPickerPerMsg),
        smsChatBubbleNotifs = o.optBoolean("smsChatBubbleNotifs", base.smsChatBubbleNotifs),
        sms = com.example.data.model.SmsSettings(
            showSimBadges = o.optBoolean("smsShowSimBadges", base.sms.showSimBadges),
            showSearchBar = o.optBoolean("smsShowSearchBar", base.sms.showSearchBar),
            showPinnedRow = o.optBoolean("smsShowPinnedRow", base.sms.showPinnedRow),
            showArchiveChip = o.optBoolean("smsShowArchiveChip", base.sms.showArchiveChip),
            showSenderPrefix = o.optBoolean("smsShowSenderPrefix", base.sms.showSenderPrefix),
            previewLines = o.optInt("smsPreviewLines", base.sms.previewLines).coerceIn(1, 3),
            showDayHeaders = o.optBoolean("smsShowDayHeaders", base.sms.showDayHeaders),
            showStarButtons = o.optBoolean("smsShowStarButtons", base.sms.showStarButtons),
            showCharCounter = o.optBoolean("smsShowCharCounter", base.sms.showCharCounter),
            hideNotificationContent = o.optBoolean("smsHideNotificationContent", base.sms.hideNotificationContent),
            signatureEnabled = o.optBoolean("smsSignatureEnabled", base.sms.signatureEnabled),
            signatureText = o.optString("smsSignatureText", base.sms.signatureText),
            defaultMode = o.optString("smsDefaultMode", base.sms.defaultMode).takeIf { it in setOf("AUTO", "INBOX", "QUICK", "COMPOSE", "TEMPLATES") } ?: "AUTO",
        ),
        keypadDualSimCallButtons = o.optBoolean("keypadDualSimCallButtons", base.keypadDualSimCallButtons),
        otherAppsWhatsAppEnabled = o.optBoolean("otherAppsWhatsAppEnabled", base.otherAppsWhatsAppEnabled),
        otherAppsWhatsAppBizEnabled = o.optBoolean("otherAppsWhatsAppBizEnabled", base.otherAppsWhatsAppBizEnabled),
        otherAppsTelegramEnabled = o.optBoolean("otherAppsTelegramEnabled", base.otherAppsTelegramEnabled),
        inCallIncomingBgStyle = o.optString("inCallIncomingBgStyle", base.inCallIncomingBgStyle),
        inCallIncomingBgUri = o.optString("inCallIncomingBgUri", base.inCallIncomingBgUri),
        inCallOutgoingBgStyle = o.optString("inCallOutgoingBgStyle", base.inCallOutgoingBgStyle),
        inCallOutgoingBgUri = o.optString("inCallOutgoingBgUri", base.inCallOutgoingBgUri),
        contactsTapAction = o.optString("contactsTapAction", base.contactsTapAction).takeIf { it in setOf("DETAILS", "CALL") } ?: "DETAILS",
        contactsSwipeRightAction = runCatching { SwipeAction.valueOf(o.optString("contactsSwipeRightAction")) }.getOrDefault(base.contactsSwipeRightAction),
        contactsSwipeLeftAction = runCatching { SwipeAction.valueOf(o.optString("contactsSwipeLeftAction")) }.getOrDefault(base.contactsSwipeLeftAction),
        recentsTapAction = o.optString("recentsTapAction", base.recentsTapAction).takeIf { it in setOf("DETAILS", "CALL") } ?: "DETAILS",
        recentsHiddenFiltersCsv = o.optString("recentsHiddenFiltersCsv", base.recentsHiddenFiltersCsv)
            .split(",")
            .mapNotNull { raw -> runCatching { CallFilter.valueOf(raw.trim()) }.getOrNull() }
            .filter { it !in AppSettings.FIXED_RECENTS_FILTERS }
            .distinct()
            .joinToString(",") { it.name },
        recentsShowCountHeader = o.optBoolean("recentsShowCountHeader", base.recentsShowCountHeader),
        recentsShowSearchBar = o.optBoolean("recentsShowSearchBar", base.recentsShowSearchBar),
        recentsShowSearchIcon = o.optBoolean("recentsShowSearchIcon", base.recentsShowSearchIcon),
        recentsShowSearchHint = o.optBoolean("recentsShowSearchHint", base.recentsShowSearchHint),
        recentsShowSearchClear = o.optBoolean("recentsShowSearchClear", base.recentsShowSearchClear),
        contactsShowFilterBar = o.optBoolean("contactsShowFilterBar", base.contactsShowFilterBar),
        contactsHiddenFilterTagsCsv = o.optString("contactsHiddenFilterTagsCsv", base.contactsHiddenFilterTagsCsv),
        contactsShowExportVcfChip = o.optBoolean("contactsShowExportVcfChip", base.contactsShowExportVcfChip),
        contactsShowCountHeader = o.optBoolean("contactsShowCountHeader", base.contactsShowCountHeader),
        contactsShowSearchBar = o.optBoolean("contactsShowSearchBar", base.contactsShowSearchBar),
        contactsShowSearchIcon = o.optBoolean("contactsShowSearchIcon", base.contactsShowSearchIcon),
        contactsShowSearchHint = o.optBoolean("contactsShowSearchHint", base.contactsShowSearchHint),
        contactsShowSearchClear = o.optBoolean("contactsShowSearchClear", base.contactsShowSearchClear),
        contactsShowLetterIndex = o.optBoolean("contactsShowLetterIndex", base.contactsShowLetterIndex),
        recordingsFolderUri = o.optString("recordingsFolderUri", base.recordingsFolderUri),
        backupsFolderUri = o.optString("backupsFolderUri", base.backupsFolderUri),
        callRecordingSource = o.optString("callRecordingSource", base.callRecordingSource)
            .takeIf { it in setOf("AUTO", "VOICE_CALL", "VOICE_COMMUNICATION", "VOICE_RECOGNITION", "MIC") } ?: "AUTO",
        callRecordingFormat = o.optString("callRecordingFormat", base.callRecordingFormat)
            .takeIf { it in com.example.call.RecordingFormat.VALID_KEYS } ?: "M4A",
        callRecordingQuality = o.optString("callRecordingQuality", base.callRecordingQuality)
            .takeIf { it in com.example.call.RecordingQuality.VALID_KEYS } ?: "HIGH",
        callRecordingChannels = o.optInt("callRecordingChannels", base.callRecordingChannels).coerceIn(1, 2),
        callRecordingDelaySec = o.optInt("callRecordingDelaySec", base.callRecordingDelaySec).coerceIn(0, 3),
        autoRecordIncoming = o.optBoolean("autoRecordIncoming", base.autoRecordIncoming),
        autoRecordOutgoing = o.optBoolean("autoRecordOutgoing", base.autoRecordOutgoing),
        recordingFilenamePattern = o.optString("recordingFilenamePattern", base.recordingFilenamePattern)
            .takeIf { it in com.example.call.RecordingFilenamePattern.VALID_KEYS } ?: "NAME_DATE",
        autoSpeakerOnRecord = o.optBoolean("autoSpeakerOnRecord", base.autoSpeakerOnRecord),
        autoCallRecordMode = o.optString("autoCallRecordMode", base.autoCallRecordMode)
            .takeIf { it in setOf("OFF", "ALL", "ONLY_LISTED", "ALL_EXCEPT") } ?: "OFF",
        autoRecordIncludeCsv = o.optString("autoRecordIncludeCsv", base.autoRecordIncludeCsv),
        autoRecordExcludeCsv = o.optString("autoRecordExcludeCsv", base.autoRecordExcludeCsv),
        autoBackupIntervalDays = o.optInt("autoBackupIntervalDays", base.autoBackupIntervalDays)
            .takeIf { it in setOf(0, 1, 7, 30) } ?: 0,
        lastAutoBackupMs = o.optLong("lastAutoBackupMs", base.lastAutoBackupMs).coerceAtLeast(0L),
        announceDelaySec = o.optInt("announceDelaySec", base.announceDelaySec).coerceIn(0, 5),
        announceRepeatIntervalSec = o.optInt("announceRepeatIntervalSec", base.announceRepeatIntervalSec).coerceIn(2, 6),
        announcePrefix = o.optString("announcePrefix", base.announcePrefix),
        announceSpeechRate = o.optDouble("announceSpeechRate", base.announceSpeechRate.toDouble())
            .toFloat().takeIf { it.isFinite() }?.coerceIn(0.7f, 1.4f) ?: base.announceSpeechRate,
        announcePitch = o.optDouble("announcePitch", base.announcePitch.toDouble())
            .toFloat().takeIf { it.isFinite() }?.coerceIn(0.8f, 1.3f) ?: base.announcePitch,
        announceUnknownCallers = o.optBoolean("announceUnknownCallers", base.announceUnknownCallers),
        announceRespectSilent = o.optBoolean("announceRespectSilent", base.announceRespectSilent),
        announceHeadsetOnly = o.optBoolean("announceHeadsetOnly", base.announceHeadsetOnly),
        announceSpeakSimName = o.optBoolean("announceSpeakSimName", base.announceSpeakSimName),
        announceSpeakTagOrOrg = o.optBoolean("announceSpeakTagOrOrg", base.announceSpeakTagOrOrg),
        announceNeverListCsv = o.optString("announceNeverListCsv", base.announceNeverListCsv),
        announceAlwaysVipListCsv = o.optString("announceAlwaysVipListCsv", base.announceAlwaysVipListCsv),
            recordingsRetentionDays = o.optInt("recordingsRetentionDays", base.recordingsRetentionDays)
                .takeIf { it in setOf(0, 7, 30, 90) } ?: 0,
        )
    }
}
