package com.example.util

import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.AppThemeMode
import com.example.data.model.KeypadLettersMode
import com.example.data.model.KeypadStyle
import com.example.data.model.SwipeAction
import org.json.JSONObject

internal object SettingsJsonCodec {
    fun encode(s: AppSettings): JSONObject = JSONObject().apply {
        put("onboardingDone", s.onboardingDone)
        put("themeMode", s.themeMode.name)
        put("fontScale", s.fontScale.toDouble())
        put("highContrast", s.highContrast)
        put("elderlyMode", s.elderlyMode)
        put("driverMode", s.driverMode)
        put("oneHandedMode", s.oneHandedMode)
        put("oneHandedRight", s.oneHandedRight)
        put("compactDensity", s.compactDensity)
        put("keypadStyle", s.keypadStyle.name)
        put("startTab", s.startTab.name)
        put("showAvatars", s.showAvatars)
        put("showNumbersInList", s.showNumbersInList)
        put("groupCallLog", s.groupCallLog)
        put("showContactGrid", s.showContactGrid)
        put("contactGridColumns", s.contactGridColumns)
        put("keypadSound", s.keypadSound)
        put("keypadVibrate", s.keypadVibrate)
        put("connectVibrate", s.connectVibrate)
        put("disconnectVibrate", s.disconnectVibrate)
        put("clipboardAutoDetect", s.clipboardAutoDetect)
        put("convertEasternDigits", s.convertEasternDigits)
        put("swipeRightAction", s.swipeRightAction.name)
        put("swipeLeftAction", s.swipeLeftAction.name)
        put("sim1Label", s.sim1Label)
        put("sim2Label", s.sim2Label)
        put("defaultSim", s.defaultSim)
        put("defaultSmsSim", s.defaultSmsSim)
        put("tabOrderCsv", s.tabOrderCsv)
        put("hiddenTabsCsv", s.hiddenTabsCsv)
        put("customTagsCsv", s.customTagsCsv)
        put("keypadLettersMode", s.keypadLettersMode.name)
        put("keypadButtonHeightDp", s.keypadButtonHeightDp)
        put("keypadDigitSizeSp", s.keypadDigitSizeSp)
        put("keypadLetterSizeSp", s.keypadLetterSizeSp)
        put("keypadRowSpacingDp", s.keypadRowSpacingDp)
        put("keypadCornerRadiusDp", s.keypadCornerRadiusDp)
        put("dialNumberSizeSp", s.dialNumberSizeSp)
        put("callButtonHeightDp", s.callButtonHeightDp)
        put("callButtonWidthPercent", s.callButtonWidthPercent.toDouble())
        put("keypadShowCopyButton", s.keypadShowCopyButton)
        put("keypadShowCarrierBadge", s.keypadShowCarrierBadge)
        put("keypadShowUssdButton", s.keypadShowUssdButton)
        put("avatarSizeDp", s.avatarSizeDp)
        put("listRowPaddingDp", s.listRowPaddingDp)
        put("cardCornerRadiusDp", s.cardCornerRadiusDp)
        put("inCallAvatarSizeDp", s.inCallAvatarSizeDp)
        put("inCallNameSizeSp", s.inCallNameSizeSp)
        put("inCallNumberSizeSp", s.inCallNumberSizeSp)
        put("inCallButtonSizeDp", s.inCallButtonSizeDp)
        put("inCallEndButtonSizeDp", s.inCallEndButtonSizeDp)
        put("inCallShowCountryBadge", s.inCallShowCountryBadge)
        put("inCallShowTimer", s.inCallShowTimer)
        put("inCallShowCalcButton", s.inCallShowCalcButton)
        put("inCallShowScriptButton", s.inCallShowScriptButton)
        put("inCallShowTorchButton", s.inCallShowTorchButton)
        put("inCallShowNoteButton", s.inCallShowNoteButton)
        put("inCallBgStyle", s.inCallBgStyle)
        put("sim1QuotaMin", s.sim1QuotaMin)
        put("sim2QuotaMin", s.sim2QuotaMin)
        put("simRenewDay", s.simRenewDay)
        put("flashAlertEnabled", s.flashAlertEnabled)
        put("announceCallerEnabled", s.announceCallerEnabled)
        put("announceRepeatCount", s.announceRepeatCount)
        put("flipToSilence", s.flipToSilence)
        put("autoSpeakerOnMove", s.autoSpeakerOnMove)
        put("confirmBeforeCall", s.confirmBeforeCall)
        put("confirmInternational", s.confirmInternational)
        put("callTimerAlertMin", s.callTimerAlertMin)
        put("autoRedialAttempts", s.autoRedialAttempts)
        put("autoRedialIntervalSec", s.autoRedialIntervalSec)
        put("blockHiddenNumbers", s.blockHiddenNumbers)
        put("blockUnknownNumbers", s.blockUnknownNumbers)
        put("blockInternational", s.blockInternational)
        put("repeatCallerBypass", s.repeatCallerBypass)
        put("silentBlockReject", s.silentBlockReject)
        put("travelMode", s.travelMode)
        put("homeCountryCode", s.homeCountryCode)
        put("hideCallerOnLockscreen", s.hideCallerOnLockscreen)
        put("lockScreenPrivacyBlur", s.lockScreenPrivacyBlur)
        put("pinEnabled", s.pinEnabled)
        put("appPinHash", s.appPinHash)
        put("decoyPinHash", s.decoyPinHash)
        put("lockRecentsOnly", s.lockRecentsOnly)
        put("businessHoursEnabled", s.businessHoursEnabled)
        put("businessStartHour", s.businessStartHour)
        put("businessEndHour", s.businessEndHour)
        put("showPostCallSummary", s.showPostCallSummary)
        put("voicemailSim1", s.voicemailSim1)
        put("voicemailSim2", s.voicemailSim2)
        put("userProfileMode", s.userProfileMode)
        put("myCardName", s.myCardName)
        put("myCardPhone", s.myCardPhone)
        put("myCardEmail", s.myCardEmail)
        put("myCardOrg", s.myCardOrg)
        put("intlRatePerMin", s.intlRatePerMin)
        put("lastCallNumber", s.lastCallNumber)
        put("favoritePagesCount", s.favoritePagesCount)
        put("favoritePageNamesCsv", s.favoritePageNamesCsv)
        put("contactsShowNumber", s.contactsShowNumber)
        put("simButtonsSwapped", s.simButtonsSwapped)
        put("simButtonsAlign", s.simButtonsAlign)
        put("sim1ColorHex", s.sim1ColorHex)
        put("sim2ColorHex", s.sim2ColorHex)
        put("sim1IconName", s.sim1IconName)
        put("sim2IconName", s.sim2IconName)
        put("prayerModeOnHashLongPress", s.prayerModeOnHashLongPress)
        put("prayerModeDurationMin", s.prayerModeDurationMin)
    }

    fun decode(o: JSONObject, base: AppSettings): AppSettings = base.copy(
        onboardingDone = o.optBoolean("onboardingDone", base.onboardingDone),
        themeMode = runCatching { AppThemeMode.valueOf(o.optString("themeMode")) }.getOrDefault(base.themeMode),
        fontScale = o.optDouble("fontScale", base.fontScale.toDouble()).toFloat(),
        highContrast = o.optBoolean("highContrast", base.highContrast),
        elderlyMode = o.optBoolean("elderlyMode", base.elderlyMode),
        driverMode = o.optBoolean("driverMode", base.driverMode),
        oneHandedMode = o.optBoolean("oneHandedMode", base.oneHandedMode),
        oneHandedRight = o.optBoolean("oneHandedRight", base.oneHandedRight),
        compactDensity = o.optBoolean("compactDensity", base.compactDensity),
        keypadStyle = runCatching { KeypadStyle.valueOf(o.optString("keypadStyle")) }.getOrDefault(base.keypadStyle),
        startTab = runCatching { AppTab.valueOf(o.optString("startTab")) }.getOrDefault(base.startTab),
        showAvatars = o.optBoolean("showAvatars", base.showAvatars),
        showNumbersInList = o.optBoolean("showNumbersInList", base.showNumbersInList),
        groupCallLog = o.optBoolean("groupCallLog", base.groupCallLog),
        showContactGrid = o.optBoolean("showContactGrid", base.showContactGrid),
        contactGridColumns = o.optInt("contactGridColumns", base.contactGridColumns),
        keypadSound = o.optBoolean("keypadSound", base.keypadSound),
        keypadVibrate = o.optBoolean("keypadVibrate", base.keypadVibrate),
        connectVibrate = o.optBoolean("connectVibrate", base.connectVibrate),
        disconnectVibrate = o.optBoolean("disconnectVibrate", base.disconnectVibrate),
        clipboardAutoDetect = o.optBoolean("clipboardAutoDetect", base.clipboardAutoDetect),
        convertEasternDigits = o.optBoolean("convertEasternDigits", base.convertEasternDigits),
        swipeRightAction = runCatching { SwipeAction.valueOf(o.optString("swipeRightAction")) }.getOrDefault(base.swipeRightAction),
        swipeLeftAction = runCatching { SwipeAction.valueOf(o.optString("swipeLeftAction")) }.getOrDefault(base.swipeLeftAction),
        sim1Label = o.optString("sim1Label", base.sim1Label),
        sim2Label = o.optString("sim2Label", base.sim2Label),
        defaultSim = o.optInt("defaultSim", base.defaultSim),
        defaultSmsSim = o.optInt("defaultSmsSim", base.defaultSmsSim),
        tabOrderCsv = o.optString("tabOrderCsv", base.tabOrderCsv),
        hiddenTabsCsv = o.optString("hiddenTabsCsv", base.hiddenTabsCsv),
        customTagsCsv = o.optString("customTagsCsv", base.customTagsCsv),
        keypadLettersMode = runCatching { KeypadLettersMode.valueOf(o.optString("keypadLettersMode")) }.getOrDefault(base.keypadLettersMode),
        keypadButtonHeightDp = o.optInt("keypadButtonHeightDp", base.keypadButtonHeightDp),
        keypadDigitSizeSp = o.optInt("keypadDigitSizeSp", base.keypadDigitSizeSp),
        keypadLetterSizeSp = o.optInt("keypadLetterSizeSp", base.keypadLetterSizeSp),
        keypadRowSpacingDp = o.optInt("keypadRowSpacingDp", base.keypadRowSpacingDp),
        keypadCornerRadiusDp = o.optInt("keypadCornerRadiusDp", base.keypadCornerRadiusDp),
        dialNumberSizeSp = o.optInt("dialNumberSizeSp", base.dialNumberSizeSp),
        callButtonHeightDp = o.optInt("callButtonHeightDp", base.callButtonHeightDp),
        callButtonWidthPercent = o.optDouble("callButtonWidthPercent", base.callButtonWidthPercent.toDouble()).toFloat(),
        keypadShowCopyButton = o.optBoolean("keypadShowCopyButton", base.keypadShowCopyButton),
        keypadShowCarrierBadge = o.optBoolean("keypadShowCarrierBadge", base.keypadShowCarrierBadge),
        keypadShowUssdButton = o.optBoolean("keypadShowUssdButton", base.keypadShowUssdButton),
        avatarSizeDp = o.optInt("avatarSizeDp", base.avatarSizeDp),
        listRowPaddingDp = o.optInt("listRowPaddingDp", base.listRowPaddingDp),
        cardCornerRadiusDp = o.optInt("cardCornerRadiusDp", base.cardCornerRadiusDp),
        inCallAvatarSizeDp = o.optInt("inCallAvatarSizeDp", base.inCallAvatarSizeDp),
        inCallNameSizeSp = o.optInt("inCallNameSizeSp", base.inCallNameSizeSp),
        inCallNumberSizeSp = o.optInt("inCallNumberSizeSp", base.inCallNumberSizeSp),
        inCallButtonSizeDp = o.optInt("inCallButtonSizeDp", base.inCallButtonSizeDp),
        inCallEndButtonSizeDp = o.optInt("inCallEndButtonSizeDp", base.inCallEndButtonSizeDp),
        inCallShowCountryBadge = o.optBoolean("inCallShowCountryBadge", base.inCallShowCountryBadge),
        inCallShowTimer = o.optBoolean("inCallShowTimer", base.inCallShowTimer),
        inCallShowCalcButton = o.optBoolean("inCallShowCalcButton", base.inCallShowCalcButton),
        inCallShowScriptButton = o.optBoolean("inCallShowScriptButton", base.inCallShowScriptButton),
        inCallShowTorchButton = o.optBoolean("inCallShowTorchButton", base.inCallShowTorchButton),
        inCallShowNoteButton = o.optBoolean("inCallShowNoteButton", base.inCallShowNoteButton),
        inCallBgStyle = o.optString("inCallBgStyle", base.inCallBgStyle),
        sim1QuotaMin = o.optInt("sim1QuotaMin", base.sim1QuotaMin),
        sim2QuotaMin = o.optInt("sim2QuotaMin", base.sim2QuotaMin),
        simRenewDay = o.optInt("simRenewDay", base.simRenewDay),
        flashAlertEnabled = o.optBoolean("flashAlertEnabled", base.flashAlertEnabled),
        announceCallerEnabled = o.optBoolean("announceCallerEnabled", base.announceCallerEnabled),
        announceRepeatCount = o.optInt("announceRepeatCount", base.announceRepeatCount),
        flipToSilence = o.optBoolean("flipToSilence", base.flipToSilence),
        autoSpeakerOnMove = o.optBoolean("autoSpeakerOnMove", base.autoSpeakerOnMove),
        confirmBeforeCall = o.optBoolean("confirmBeforeCall", base.confirmBeforeCall),
        confirmInternational = o.optBoolean("confirmInternational", base.confirmInternational),
        callTimerAlertMin = o.optInt("callTimerAlertMin", base.callTimerAlertMin),
        autoRedialAttempts = o.optInt("autoRedialAttempts", base.autoRedialAttempts),
        autoRedialIntervalSec = o.optInt("autoRedialIntervalSec", base.autoRedialIntervalSec),
        blockHiddenNumbers = o.optBoolean("blockHiddenNumbers", base.blockHiddenNumbers),
        blockUnknownNumbers = o.optBoolean("blockUnknownNumbers", base.blockUnknownNumbers),
        blockInternational = o.optBoolean("blockInternational", base.blockInternational),
        repeatCallerBypass = o.optBoolean("repeatCallerBypass", base.repeatCallerBypass),
        silentBlockReject = o.optBoolean("silentBlockReject", base.silentBlockReject),
        travelMode = o.optBoolean("travelMode", base.travelMode),
        homeCountryCode = o.optString("homeCountryCode", base.homeCountryCode),
        hideCallerOnLockscreen = o.optBoolean("hideCallerOnLockscreen", base.hideCallerOnLockscreen),
        lockScreenPrivacyBlur = o.optBoolean("lockScreenPrivacyBlur", base.lockScreenPrivacyBlur),
        pinEnabled = o.optBoolean("pinEnabled", base.pinEnabled),
        appPinHash = o.optString("appPinHash", base.appPinHash),
        decoyPinHash = o.optString("decoyPinHash", base.decoyPinHash),
        lockRecentsOnly = o.optBoolean("lockRecentsOnly", base.lockRecentsOnly),
        businessHoursEnabled = o.optBoolean("businessHoursEnabled", base.businessHoursEnabled),
        businessStartHour = o.optInt("businessStartHour", base.businessStartHour),
        businessEndHour = o.optInt("businessEndHour", base.businessEndHour),
        showPostCallSummary = o.optBoolean("showPostCallSummary", base.showPostCallSummary),
        voicemailSim1 = o.optString("voicemailSim1", base.voicemailSim1),
        voicemailSim2 = o.optString("voicemailSim2", base.voicemailSim2),
        userProfileMode = o.optString("userProfileMode", base.userProfileMode),
        myCardName = o.optString("myCardName", base.myCardName),
        myCardPhone = o.optString("myCardPhone", base.myCardPhone),
        myCardEmail = o.optString("myCardEmail", base.myCardEmail),
        myCardOrg = o.optString("myCardOrg", base.myCardOrg),
        intlRatePerMin = o.optDouble("intlRatePerMin", base.intlRatePerMin),
        lastCallNumber = o.optString("lastCallNumber", base.lastCallNumber),
        favoritePagesCount = o.optInt("favoritePagesCount", base.favoritePagesCount),
        favoritePageNamesCsv = o.optString("favoritePageNamesCsv", base.favoritePageNamesCsv),
        contactsShowNumber = o.optBoolean("contactsShowNumber", base.contactsShowNumber),
        simButtonsSwapped = o.optBoolean("simButtonsSwapped", base.simButtonsSwapped),
        simButtonsAlign = o.optString("simButtonsAlign", base.simButtonsAlign),
        sim1ColorHex = o.optString("sim1ColorHex", base.sim1ColorHex),
        sim2ColorHex = o.optString("sim2ColorHex", base.sim2ColorHex),
        sim1IconName = o.optString("sim1IconName", base.sim1IconName),
        sim2IconName = o.optString("sim2IconName", base.sim2IconName),
        prayerModeOnHashLongPress = o.optBoolean("prayerModeOnHashLongPress", base.prayerModeOnHashLongPress),
        prayerModeDurationMin = o.optInt("prayerModeDurationMin", base.prayerModeDurationMin),
    )
}
