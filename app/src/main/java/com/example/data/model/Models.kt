package com.example.data.model

enum class AppThemeMode(val labelAr: String) {
    SALMON_LIGHT("سيموني فاتح"),
    SALMON_DARK("سيموني داكن"),
    AMOLED("أسود AMOLED"),
    SYSTEM("حسب النظام"),
    EMERALD("زمردي هادئ"),
    OCEAN("بحري أنيق"),
    ROYAL_GOLD("ليلي ذهبي"),
    DYNAMIC("ألوان النظام الديناميكية"),
}

enum class AppTab(val labelAr: String) {
    FAVORITES("المفضلة"),
    RECENTS("السجل"),
    CONTACTS("الأسماء"),
    KEYPAD("الاتصال"),
    MESSAGES("الرسائل"),
    TOOLS("الأدوات"),
    SETTINGS("الإعدادات"),
}

enum class KeypadLettersMode(val labelAr: String) {
    ARABIC("عربية"),
    ENGLISH("إنجليزية"),
    BOTH("الاثنين"),
    NONE("إخفاء"),
}

enum class KeypadStyle(val labelAr: String) {
    CIRCLE("دائري"),
    ROUNDED("مربع ناعم"),
    MINIMAL("بسيط مسطح"),
}

enum class SwipeAction(val labelAr: String) {
    CALL("اتصال"),
    SMS("رسالة"),
    WHATSAPP("واتساب"),
    COPY("نسخ الرقم"),
    BLOCK("حظر"),
    NONE("إيقاف"),
}

enum class CallFilter(val labelAr: String) {
    ALL("الكل"),
    MISSED("الفائتة"),
    INCOMING("الواردة"),
    OUTGOING("الصادرة"),
    UNSAVED("غير مسجلة"),
    BLOCKED("المحظورة"),
    INTERNATIONAL("دولية"),
    PINNED("المثبتة"),
    STARRED("المميزة"),
}

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    BLOCKED,
}

enum class CrmStage(val labelAr: String) {
    NONE("عادي"),
    NEW_LEAD("عميل جديد"),
    FOLLOW_UP("قيد المتابعة"),
    NEGOTIATING("مفاوضات"),
    CLOSED_WON("تم الاتفاق"),
    POSTPONED("مؤجل"),
}

enum class BlockRuleType(val labelAr: String) {
    EXACT("رقم محدد"),
    PREFIX("بادئة / يبدأ بـ"),
    CONTAINS("يحتوي على"),
    ENDS_WITH("ينتهي بـ"),
    COUNTRY("مفتاح دولة"),
}

enum class ToolsDestination {
    HUB,
    BLOCKLIST,
    ANALYTICS,
    AUTOMATION,
    TEMPLATES_USSD,
    CRM_QUEUE,
    TRAVEL_WORLD,
    PRIVACY_VAULT,
    SMART_MODES,
    APPEARANCE,
    DIAGNOSTICS_BACKUP,
    DUPLICATES_CLEANER,
    EMERGENCY_CARD,
    MY_CARD_QR,
    CALL_PREVIEW,
    GROUPS_SCRIPTS,
    DRIVER_PANEL,
    NUMBER_TOOLS,
    NOTES_HUB,
    FEATURE_CATALOG,
    CALLER_ANNOUNCEMENT,
    CALL_RECORDINGS,
}

data class PhoneNumberItem(
    val number: String,
    val typeLabel: String = "موبايل",
    val isPrimary: Boolean = false,
)

data class ContactEntry(
    val id: Long,
    val displayName: String,
    val primaryNumber: String,
    val numbers: List<PhoneNumberItem> = emptyList(),
    val photoUri: String? = null,
    val isStarred: Boolean = false,
    val email: String = "",
    val organization: String = "",
    val jobTitle: String = "",
    val address: String = "",
    val birthday: String = "",
    val notes: String = "",
    val accountName: String = "",
    val isLocalOnly: Boolean = false,
    val customTag: String = "",
    val preferredSim: Int = 0, // 0 = ask/default, 1 = SIM1, 2 = SIM2
    val crmStage: CrmStage = CrmStage.NONE,
    val dealValue: String = "",
    val rating: Int = 0,
    val isArchived: Boolean = false,
    val isVaulted: Boolean = false,
    val isEmergencyAllowed: Boolean = false,
    val isLocked: Boolean = false,
    val periodicDays: Int = 0,
)

data class CallLogEntry(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val direction: CallDirection,
    val timestamp: Long,
    val durationSec: Long,
    val simSlot: Int, // 0 unknown, 1 SIM1, 2 SIM2
    val count: Int = 1,
    val isPinned: Boolean = false,
    val isStarred: Boolean = false,
    val callbackDone: Boolean = false,
    val isSaved: Boolean = false,
    val note: String = "",
    val countryName: String = "",
    val countryFlag: String = "",
    val photoUri: String? = null,
)

data class SimInfo(
    val slot: Int, // 1 or 2
    val displayName: String,
    val carrierName: String,
    val number: String = "",
    val subscriptionId: Int = -1,
)

data class CountryCodeEntry(
    val code: String,
    val nameAr: String,
    val flag: String,
    val utcOffsetHours: Double,
    val emergencyNumber: String,
    val carrierHint: String = "",
)

data class CallStats(
    val totalCalls: Int = 0,
    val incomingCalls: Int = 0,
    val outgoingCalls: Int = 0,
    val missedCalls: Int = 0,
    val blockedCalls: Int = 0,
    val totalDurationSec: Long = 0,
    val sim1DurationSec: Long = 0,
    val sim2DurationSec: Long = 0,
    val internationalCalls: Int = 0,
    val weeklyCounts: List<Int> = List(7) { 0 },
    val hourlyCounts: List<Int> = List(24) { 0 },
    val topContacts: List<Pair<String, Pair<Int, Long>>> = emptyList(), // name/num -> (count, sec)
    val prevMonthDurationSec: Long = 0,
    val answeredRatePercent: Int = 0,
)

data class AppSettings(
    val onboardingDone: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SALMON_LIGHT,
    val fontScale: Float = 1.0f,
    val highContrast: Boolean = false,
    val elderlyMode: Boolean = false,
    val driverMode: Boolean = false,
    val oneHandedMode: Boolean = false,
    val oneHandedRight: Boolean = true,
    val compactDensity: Boolean = false,
    val keypadStyle: KeypadStyle = KeypadStyle.CIRCLE,
    val startTab: AppTab = AppTab.KEYPAD,
    val showAvatars: Boolean = true,
    val showNumbersInList: Boolean = true,
    val groupCallLog: Boolean = true,
    val showContactGrid: Boolean = false,
    val contactGridColumns: Int = 2,
    val keypadSound: Boolean = true,
    val keypadVibrate: Boolean = true,
    val connectVibrate: Boolean = true,
    val disconnectVibrate: Boolean = true,
    val clipboardAutoDetect: Boolean = true,
    val convertEasternDigits: Boolean = true,
    val swipeRightAction: SwipeAction = SwipeAction.CALL,
    val swipeLeftAction: SwipeAction = SwipeAction.WHATSAPP,
    val sim1Label: String = "الشريحة 1",
    val sim2Label: String = "الشريحة 2",
    val defaultSim: Int = 0, // 0 = ask, 1 = SIM1, 2 = SIM2
    val defaultSmsSim: Int = 0, // 0 = ask/default, 1 = SIM1, 2 = SIM2
    val tabOrderCsv: String = DEFAULT_TAB_ORDER_CSV,
    val hiddenTabsCsv: String = "",
    val customTagsCsv: String = DEFAULT_CUSTOM_TAGS_CSV,
    val keypadLettersMode: KeypadLettersMode = KeypadLettersMode.ARABIC,
    val keypadButtonHeightDp: Int = 66,
    val keypadDigitSizeSp: Int = 26,
    val keypadLetterSizeSp: Int = 10,
    val keypadRowSpacingDp: Int = 8,
    val keypadCornerRadiusDp: Int = 28,
    val dialNumberSizeSp: Int = 34,
    val callButtonHeightDp: Int = 60,
    val callButtonWidthPercent: Float = 0.50f,
    val keypadShowCopyButton: Boolean = true,
    val keypadShowCarrierBadge: Boolean = true,
    val keypadShowUssdButton: Boolean = true,
    val avatarSizeDp: Int = 44,
    val listRowPaddingDp: Int = 11,
    val cardCornerRadiusDp: Int = 18,
    val inCallAvatarSizeDp: Int = 112,
    val inCallNameSizeSp: Int = 32,
    val inCallNumberSizeSp: Int = 17,
    val inCallButtonSizeDp: Int = 62,
    val inCallEndButtonSizeDp: Int = 76,
    val inCallShowCountryBadge: Boolean = true,
    val inCallShowTimer: Boolean = true,
    val inCallShowCalcButton: Boolean = true,
    val inCallShowScriptButton: Boolean = true,
    val inCallShowTorchButton: Boolean = true,
    val inCallShowNoteButton: Boolean = true,
    val inCallBgStyle: String = "WARM_DARK",
    val sim1QuotaMin: Int = 300,
    val sim2QuotaMin: Int = 200,
    val simRenewDay: Int = 1,
    val flashAlertEnabled: Boolean = false,
    val announceCallerEnabled: Boolean = false,
    val announceRepeatCount: Int = 1,
    val announceDelaySec: Int = 0,
    val announceRepeatIntervalSec: Int = 3,
    val announcePrefix: String = "مكالمة واردة من",
    val announceSpeechRate: Float = 1.0f,
    val announcePitch: Float = 1.0f,
    val announceUnknownCallers: Boolean = true,
    val announceRespectSilent: Boolean = true,
    val announceHeadsetOnly: Boolean = false,
    val announceSpeakSimName: Boolean = false,
    val announceSpeakTagOrOrg: Boolean = false,
    val announceNeverListCsv: String = "",
    val announceAlwaysVipListCsv: String = "",
    val flipToSilence: Boolean = true,
    val volumeKeySilence: Boolean = true,
    val autoSpeakerOnMove: Boolean = false,
    val confirmBeforeCall: Boolean = false,
    val confirmInternational: Boolean = true,
    val callTimerAlertMin: Int = 0,
    val autoRedialAttempts: Int = 0,
    val autoRedialIntervalSec: Int = 10,
    val blockHiddenNumbers: Boolean = false,
    val blockUnknownNumbers: Boolean = false,
    val blockInternational: Boolean = false,
    val silentBlockReject: Boolean = true,
    val travelMode: Boolean = false,
    val homeCountryCode: String = "+20",
    val hideCallerOnLockscreen: Boolean = false,
    val lockScreenPrivacyBlur: Boolean = false,
    val pinEnabled: Boolean = false,
    val appPinHash: String = "",
    val decoyPinHash: String = "",
    val lockRecentsOnly: Boolean = false,
    val businessHoursEnabled: Boolean = false,
    val businessStartHour: Int = 9,
    val businessEndHour: Int = 17,
    val focusQuietUntilMillis: Long = 0L,
    val showPostCallSummary: Boolean = false,
    val voicemailSim1: String = "",
    val voicemailSim2: String = "",
    val userProfileMode: String = "balanced", // simple, balanced, pro, business
    val myCardName: String = "",
    val myCardPhone: String = "",
    val myCardEmail: String = "",
    val myCardOrg: String = "",
    val myCardPhotoUri: String = "",
    val showMyCardInContacts: Boolean = true,
    val intlRatePerMin: Double = 5.0,
    val lastCallNumber: String = "",
    val favoritePagesCount: Int = 2,
    val favoritePageNamesCsv: String = "صفحة 1,صفحة 2",
    val contactsShowNumber: Boolean = true,
    val simButtonsSwapped: Boolean = false,
    val simButtonsAlign: String = "CENTER", // RIGHT, CENTER, LEFT
    val sim1ColorHex: String = "#1E88E5",
    val sim2ColorHex: String = "#00897B",
    val sim1IconName: String = "SIM",
    val sim2IconName: String = "SIM",
    val prayerModeOnHashLongPress: Boolean = true,
    val prayerModeDurationMin: Int = 30, // 0 = ask every time
    // Answering & Answer Style
    val answerStyle: AnswerStyle = AnswerStyle.SLIDE,
    val answerStyleConfirmed: Boolean = false,
    val answerBarSize: String = "NORMAL", // NORMAL, LARGE
    val answerGreenHandle: Boolean = false,
    val answerHuaweiStyle: Boolean = false,
    val answerDottedRingTrack: Boolean = false,
    val answerGoldHandle: Boolean = false,
    val answerEmptyCircle: Boolean = false,
    val answerCircleMustReachBtn: Boolean = false,
    val answerLongerCircleDrag: Boolean = false,
    val answerShowSilenceBtn: Boolean = false,
    val answerHideMsgBtn: Boolean = false,
    val answerShowRemindBtn: Boolean = true,
    val answerSwapButtons: Boolean = false,
    val answerShowLabels: Boolean = true,
    val answerButtonCornerDp: Int = 20,
    val answerTrackOpacityPct: Int = 26,
    val answerHandleSizeDp: Int = 64,
    val pocketModeEnabled: Boolean = false,
    // Ringtone & Vibration
    val strongRingVibration: Boolean = false,
    val incomingCallAnimation: Boolean = true,
    val showIncomingTopLabel: Boolean = true,
    val hideVibrationTip: Boolean = false,
    val customRingtoneUri: String = "",
    val sim1RingtoneUri: String = "",
    val sim2RingtoneUri: String = "",
    // Call Screen & Button Layout
    val inCallPhotoSize: String = "NORMAL", // NORMAL, LARGE, XLARGE
    val inCallGlassBorder: Boolean = false,
    val inCallEndInButtonRow: Boolean = false,
    val inCallHideContactsBtn: Boolean = false,
    val inCallReorderButtons: Boolean = false,
    val inCallButtonOrderCsv: String = DEFAULT_INCALL_BTN_ORDER_CSV,
    val inCallShowNavButtons: Boolean = false,
    val inCallBubbleEnabled: Boolean = true,
    val inCallProximityScreenOff: Boolean = true,
    val inCallPortraitLock: Boolean = true,
    val inCallButtonsPosition: String = "DEFAULT", // DEFAULT, LOWER, BOTTOM
    val inCallShowNumberUnderName: Boolean = true,
    val showActiveTopLabel: Boolean = true,
    val inCallEndScreenDurationSec: Int = 1, // 1, 3, 5, -1 (until tap)
    val inCallPostCallButtons: Boolean = true,
    val inCallHideAvatarOverPhoto: Boolean = false,
    val inCallDarkScrimBehindButtons: Boolean = true,
    // Recents & Calling
    val recentsShowCarrierName: Boolean = false,
    val recentsLastNameFirst: Boolean = false,
    val recentsShowCallCount: Boolean = true,
    val recentsShowDuration: Boolean = false,
    val recentsShowTimeForOlder: Boolean = false,
    val recentsLighterNames: Boolean = false,
    val recentsShowSimBadge: Boolean = true,
    val missedCallReminder60Min: Boolean = false,
    val confirmSwipeDelete: Boolean = false,
    val swipeCallBackEnabled: Boolean = true,
    val groupCallsByPerson: Boolean = false,
    // Keypad Extras
    val keypadShowPasteButton: Boolean = true,
    val keypadShowSpeedDialLabels: Boolean = false,
    val inCallDialpadTones: Boolean = true,
    val keypadForceVibrate: Boolean = false,
    val keypadCallButtonMode: String = "TAP", // TAP, SWIPE
    val callButtonIcon: String = "PHONE", // PHONE, PHONE_IN_TALK, CALL_MADE, HEADSET_MIC, WIFI_CALLING
    val keypadVibrationStrength: Int = 1, // 0=light, 1=medium, 2=strong
    val recentsShowKeypadFab: Boolean = false,
    val recentsKeepKeypadOpen: Boolean = false,
    // Tools & SIMs & Messages
    val smsShowSimPickerPerMsg: Boolean = true,
    val smsChatBubbleNotifs: Boolean = false,
    val keypadDualSimCallButtons: Boolean = false,
    // Other-app calling shortcuts
    val otherAppsWhatsAppEnabled: Boolean = true,
    val otherAppsWhatsAppBizEnabled: Boolean = true,
    val otherAppsTelegramEnabled: Boolean = true,
    // Separate incoming / active / outgoing call screen backgrounds
    val inCallIncomingBgStyle: String = "",
    val inCallIncomingBgUri: String = "",
    val inCallActiveBgStyle: String = "",
    val inCallActiveBgUri: String = "",
    val inCallOutgoingBgStyle: String = "",
    val inCallOutgoingBgUri: String = "",
    // Row tap actions (DETAILS or CALL)
    val contactsTapAction: String = "DETAILS",
    val contactsSwipeRightAction: SwipeAction = SwipeAction.CALL,
    val contactsSwipeLeftAction: SwipeAction = SwipeAction.WHATSAPP,
    val recentsTapAction: String = "DETAILS",
    // Top header count, search bar, and filter chip bars visibility
    val recentsHiddenFiltersCsv: String = "",
    val recentsShowCountHeader: Boolean = true,
    val recentsShowSearchBar: Boolean = true,
    val recentsShowSearchIcon: Boolean = true,
    val recentsShowSearchHint: Boolean = true,
    val recentsShowSearchClear: Boolean = true,
    val contactsShowFilterBar: Boolean = true,
    val contactsHiddenFilterTagsCsv: String = "",
    val contactsShowExportVcfChip: Boolean = true,
    val contactsShowCountHeader: Boolean = true,
    val contactsShowSearchBar: Boolean = true,
    val contactsShowSearchIcon: Boolean = true,
    val contactsShowSearchHint: Boolean = true,
    val contactsShowSearchClear: Boolean = true,
    val contactsShowLetterIndex: Boolean = true,
    // Configurable storage folders & call recording / auto-backup settings
    val recordingsFolderUri: String = "",
    val recordingsRetentionDays: Int = 0, // 0=keep forever, 7, 30, 90
    val backupsFolderUri: String = "",
    val callRecordingSource: String = "AUTO", // AUTO, VOICE_CALL, VOICE_COMMUNICATION, VOICE_RECOGNITION, MIC
    val callRecordingFormat: String = "M4A", // M4A, WAV, AAC, AMR_WB, AMR_NB, THREE_GP
    val callRecordingQuality: String = "HIGH", // LOW, MEDIUM, HIGH, ULTRA
    val callRecordingChannels: Int = 1, // 1=mono, 2=stereo
    val callRecordingDelaySec: Int = 0, // 0, 1, 2, 3 seconds after connect
    val autoRecordIncoming: Boolean = true,
    val autoRecordOutgoing: Boolean = true,
    val recordingFilenamePattern: String = "NAME_DATE", // NAME_DATE, DATE_NAME, NUMBER_DATE
    val autoSpeakerOnRecord: Boolean = true,
    val autoCallRecordMode: String = "OFF", // OFF, ALL, ONLY_LISTED, ALL_EXCEPT
    val autoRecordIncludeCsv: String = "",
    val autoRecordExcludeCsv: String = "",
    val autoBackupIntervalDays: Int = 0, // 0=off, 1=daily, 7=weekly, 30=monthly
    val lastAutoBackupMs: Long = 0L,
    val sms: SmsSettings = SmsSettings(),
) {
    fun orderedTabs(): List<AppTab> {
        val parsed = tabOrderCsv
            .split(",")
            .mapNotNull { raw -> runCatching { AppTab.valueOf(raw.trim()) }.getOrNull() }
            .distinct()
            .toMutableList()
        for (tab in AppTab.entries) {
            if (tab !in parsed) parsed.add(tab)
        }
        return parsed
    }

    fun hiddenTabs(): Set<AppTab> = hiddenTabsCsv
        .split(",")
        .mapNotNull { raw -> runCatching { AppTab.valueOf(raw.trim()) }.getOrNull() }
        .filter { it != AppTab.SETTINGS }
        .toSet()

    fun visibleTabs(): List<AppTab> {
        val hidden = hiddenTabs()
        return orderedTabs().filter { it !in hidden }.ifEmpty { listOf(AppTab.SETTINGS) }
    }

    fun customTags(): List<String> = customTagsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

    fun favoritePageNames(): List<String> {
        val count = favoritePagesCount.coerceIn(1, 10)
        val raw = favoritePageNamesCsv.split(",").map { it.trim() }
        return (1..count).map { idx ->
            raw.getOrNull(idx - 1)?.takeIf { it.isNotBlank() } ?: "صفحة $idx"
        }
    }

    companion object {
        const val DEFAULT_TAB_ORDER_CSV = "FAVORITES,RECENTS,CONTACTS,KEYPAD,MESSAGES,TOOLS,SETTINGS"
        const val DEFAULT_CUSTOM_TAGS_CSV = "عائلة,عمل,أصدقاء,توصيل,بنك,خدمة,عميل,مورد,طوارئ"
        val FIXED_RECENTS_FILTERS: Set<CallFilter> get() = com.example.data.model.FIXED_RECENTS_FILTERS
    }
}
