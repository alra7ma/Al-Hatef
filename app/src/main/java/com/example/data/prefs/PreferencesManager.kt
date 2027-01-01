package com.example.data.prefs

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.AppThemeMode
import com.example.data.model.KeypadLettersMode
import com.example.data.model.KeypadStyle
import com.example.data.model.SwipeAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val Context.dataStore by preferencesDataStore(name = "alhatef_settings")

class PreferencesManager(private val context: Context) {

    object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val ELDERLY_MODE = booleanPreferencesKey("elderly_mode")
        val DRIVER_MODE = booleanPreferencesKey("driver_mode")
        val ONE_HANDED = booleanPreferencesKey("one_handed")
        val ONE_HANDED_RIGHT = booleanPreferencesKey("one_handed_right")
        val COMPACT_DENSITY = booleanPreferencesKey("compact_density")
        val KEYPAD_STYLE = stringPreferencesKey("keypad_style")
        val START_TAB = stringPreferencesKey("start_tab")
        val SHOW_AVATARS = booleanPreferencesKey("show_avatars")
        val SHOW_NUMBERS_LIST = booleanPreferencesKey("show_numbers_list")
        val GROUP_CALL_LOG = booleanPreferencesKey("group_call_log")
        val SHOW_CONTACT_GRID = booleanPreferencesKey("show_contact_grid")
        val CONTACT_GRID_COLS = intPreferencesKey("contact_grid_cols")
        val KEYPAD_SOUND = booleanPreferencesKey("keypad_sound")
        val KEYPAD_VIBRATE = booleanPreferencesKey("keypad_vibrate")
        val CONNECT_VIBRATE = booleanPreferencesKey("connect_vibrate")
        val DISCONNECT_VIBRATE = booleanPreferencesKey("disconnect_vibrate")
        val CLIPBOARD_DETECT = booleanPreferencesKey("clipboard_detect")
        val CONVERT_EASTERN = booleanPreferencesKey("convert_eastern")
        val SWIPE_RIGHT = stringPreferencesKey("swipe_right")
        val SWIPE_LEFT = stringPreferencesKey("swipe_left")
        val SIM1_LABEL = stringPreferencesKey("sim1_label")
        val SIM2_LABEL = stringPreferencesKey("sim2_label")
        val DEFAULT_SIM = intPreferencesKey("default_sim")
        val DEFAULT_SMS_SIM = intPreferencesKey("default_sms_sim")
        val TAB_ORDER_CSV = stringPreferencesKey("tab_order_csv")
        val HIDDEN_TABS_CSV = stringPreferencesKey("hidden_tabs_csv")
        val CUSTOM_TAGS_CSV = stringPreferencesKey("custom_tags_csv")
        val KEYPAD_LETTERS_MODE = stringPreferencesKey("keypad_letters_mode")
        val KEYPAD_BTN_HEIGHT = intPreferencesKey("keypad_btn_height")
        val KEYPAD_DIGIT_SIZE = intPreferencesKey("keypad_digit_size")
        val KEYPAD_LETTER_SIZE = intPreferencesKey("keypad_letter_size")
        val KEYPAD_ROW_SPACING = intPreferencesKey("keypad_row_spacing")
        val KEYPAD_CORNER_RADIUS = intPreferencesKey("keypad_corner_radius")
        val DIAL_NUMBER_SIZE = intPreferencesKey("dial_number_size")
        val CALL_BTN_HEIGHT = intPreferencesKey("call_btn_height")
        val CALL_BTN_WIDTH_PCT = floatPreferencesKey("call_btn_width_pct")
        val KEYPAD_SHOW_COPY = booleanPreferencesKey("keypad_show_copy")
        val KEYPAD_SHOW_CARRIER = booleanPreferencesKey("keypad_show_carrier")
        val KEYPAD_SHOW_USSD = booleanPreferencesKey("keypad_show_ussd")
        val AVATAR_SIZE_DP = intPreferencesKey("avatar_size_dp")
        val LIST_ROW_PADDING_DP = intPreferencesKey("list_row_padding_dp")
        val CARD_CORNER_RADIUS_DP = intPreferencesKey("card_corner_radius_dp")
        val INCALL_AVATAR_SIZE = intPreferencesKey("incall_avatar_size")
        val INCALL_NAME_SIZE = intPreferencesKey("incall_name_size")
        val INCALL_NUMBER_SIZE = intPreferencesKey("incall_number_size")
        val INCALL_BTN_SIZE = intPreferencesKey("incall_btn_size")
        val INCALL_END_BTN_SIZE = intPreferencesKey("incall_end_btn_size")
        val INCALL_SHOW_COUNTRY = booleanPreferencesKey("incall_show_country")
        val INCALL_SHOW_TIMER = booleanPreferencesKey("incall_show_timer")
        val INCALL_SHOW_CALC = booleanPreferencesKey("incall_show_calc")
        val INCALL_SHOW_SCRIPT = booleanPreferencesKey("incall_show_script")
        val INCALL_SHOW_TORCH = booleanPreferencesKey("incall_show_torch")
        val INCALL_SHOW_NOTE = booleanPreferencesKey("incall_show_note")
        val INCALL_BG_STYLE = stringPreferencesKey("incall_bg_style")
        val SIM1_QUOTA = intPreferencesKey("sim1_quota")
        val SIM2_QUOTA = intPreferencesKey("sim2_quota")
        val SIM_RENEW_DAY = intPreferencesKey("sim_renew_day")
        val FLASH_ALERT = booleanPreferencesKey("flash_alert")
        val ANNOUNCE_CALLER = booleanPreferencesKey("announce_caller")
        val ANNOUNCE_REPEAT = intPreferencesKey("announce_repeat")
        val FLIP_SILENCE = booleanPreferencesKey("flip_silence")
        val AUTO_SPEAKER = booleanPreferencesKey("auto_speaker")
        val CONFIRM_CALL = booleanPreferencesKey("confirm_call")
        val CONFIRM_INTL = booleanPreferencesKey("confirm_intl")
        val CALL_TIMER_MIN = intPreferencesKey("call_timer_min")
        val AUTO_REDIAL_ATTEMPTS = intPreferencesKey("auto_redial_attempts")
        val AUTO_REDIAL_INTERVAL = intPreferencesKey("auto_redial_interval")
        val BLOCK_HIDDEN = booleanPreferencesKey("block_hidden")
        val BLOCK_UNKNOWN = booleanPreferencesKey("block_unknown")
        val BLOCK_INTL = booleanPreferencesKey("block_intl")
        val SILENT_BLOCK = booleanPreferencesKey("silent_block")
        val TRAVEL_MODE = booleanPreferencesKey("travel_mode")
        val HOME_COUNTRY = stringPreferencesKey("home_country")
        val HIDE_LOCKSCREEN = booleanPreferencesKey("hide_lockscreen")
        val LOCKSCREEN_BLUR = booleanPreferencesKey("lockscreen_blur")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val APP_PIN_HASH = stringPreferencesKey("app_pin_hash")
        val DECOY_PIN_HASH = stringPreferencesKey("decoy_pin_hash")
        val LOCK_RECENTS_ONLY = booleanPreferencesKey("lock_recents_only")
        val BUSINESS_HOURS = booleanPreferencesKey("business_hours")
        val BUSINESS_START = intPreferencesKey("business_start")
        val BUSINESS_END = intPreferencesKey("business_end")
        val FOCUS_QUIET_UNTIL = longPreferencesKey("focus_quiet_until")
        val POST_CALL_SUMMARY = booleanPreferencesKey("post_call_summary")
        val VOICEMAIL_1 = stringPreferencesKey("voicemail_1")
        val VOICEMAIL_2 = stringPreferencesKey("voicemail_2")
        val USER_PROFILE_MODE = stringPreferencesKey("user_profile_mode")
        val MY_CARD_NAME = stringPreferencesKey("my_card_name")
        val MY_CARD_PHONE = stringPreferencesKey("my_card_phone")
        val MY_CARD_EMAIL = stringPreferencesKey("my_card_email")
        val MY_CARD_ORG = stringPreferencesKey("my_card_org")
        val MY_CARD_PHOTO_URI = stringPreferencesKey("my_card_photo_uri")
        val SHOW_MY_CARD_IN_CONTACTS = booleanPreferencesKey("show_my_card_in_contacts")
        val INTL_RATE = doublePreferencesKey("intl_rate")
        val LAST_CALL_NUMBER = stringPreferencesKey("last_call_number")
        val FAV_PAGES_COUNT = intPreferencesKey("fav_pages_count")
        val FAV_PAGE_NAMES_CSV = stringPreferencesKey("fav_page_names_csv")
        val CONTACTS_SHOW_NUMBER = booleanPreferencesKey("contacts_show_number")
        val SIM_BTNS_SWAPPED = booleanPreferencesKey("sim_btns_swapped")
        val SIM_BTNS_ALIGN = stringPreferencesKey("sim_btns_align")
        val SIM1_COLOR_HEX = stringPreferencesKey("sim1_color_hex")
        val SIM2_COLOR_HEX = stringPreferencesKey("sim2_color_hex")
        val SIM1_ICON_NAME = stringPreferencesKey("sim1_icon_name")
        val SIM2_ICON_NAME = stringPreferencesKey("sim2_icon_name")
        val PRAYER_ON_HASH = booleanPreferencesKey("prayer_on_hash")
        val PRAYER_DURATION_MIN = intPreferencesKey("prayer_duration_min")
    }

    private val fastPrefs = context.getSharedPreferences("alhatef_fast_boot", Context.MODE_PRIVATE)

    @Volatile
    private var cachedSettings: AppSettings? = null

    val settingsFlow: Flow<AppSettings> = context.dataStore.data
        .map { p -> p.toSettings() }
        .onEach { s ->
            cachedSettings = s
            syncFastPrefs(s)
        }

    suspend fun current(): AppSettings = cachedSettings ?: settingsFlow.first()

    fun fastStartTab(): AppTab {
        val raw = fastPrefs.getString("start_tab", null) ?: return AppTab.KEYPAD
        return runCatching { AppTab.valueOf(raw) }.getOrDefault(AppTab.KEYPAD)
    }

    fun fastOnboardingDone(): Boolean =
        fastPrefs.getBoolean("onboarding_done", false)

    fun fastShouldStartLocked(): Boolean =
        fastPrefs.getBoolean("pin_boot_lock", false)

    private fun syncFastPrefs(updated: AppSettings) {
        val bootLock = updated.pinEnabled && updated.appPinHash.isNotBlank() && !updated.lockRecentsOnly
        val needsUpdate =
            fastPrefs.getString("start_tab", null) != updated.startTab.name ||
                fastPrefs.getBoolean("pin_boot_lock", false) != bootLock ||
                fastPrefs.getBoolean("onboarding_done", false) != updated.onboardingDone
        if (needsUpdate) {
            fastPrefs.edit {
                putString("start_tab", updated.startTab.name)
                putBoolean("pin_boot_lock", bootLock)
                putBoolean("onboarding_done", updated.onboardingDone)
            }
        }
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        var committed: AppSettings? = null
        context.dataStore.edit { prefs ->
            val updated = transform(prefs.toSettings())
            committed = updated
            prefs[Keys.ONBOARDING_DONE] = updated.onboardingDone
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.FONT_SCALE] = updated.fontScale
            prefs[Keys.HIGH_CONTRAST] = updated.highContrast
            prefs[Keys.ELDERLY_MODE] = updated.elderlyMode
            prefs[Keys.DRIVER_MODE] = updated.driverMode
            prefs[Keys.ONE_HANDED] = updated.oneHandedMode
            prefs[Keys.ONE_HANDED_RIGHT] = updated.oneHandedRight
            prefs[Keys.COMPACT_DENSITY] = updated.compactDensity
            prefs[Keys.KEYPAD_STYLE] = updated.keypadStyle.name
            prefs[Keys.START_TAB] = updated.startTab.name
            prefs[Keys.SHOW_AVATARS] = updated.showAvatars
            prefs[Keys.SHOW_NUMBERS_LIST] = updated.showNumbersInList
            prefs[Keys.GROUP_CALL_LOG] = updated.groupCallLog
            prefs[Keys.SHOW_CONTACT_GRID] = updated.showContactGrid
            prefs[Keys.CONTACT_GRID_COLS] = updated.contactGridColumns
            prefs[Keys.KEYPAD_SOUND] = updated.keypadSound
            prefs[Keys.KEYPAD_VIBRATE] = updated.keypadVibrate
            prefs[Keys.CONNECT_VIBRATE] = updated.connectVibrate
            prefs[Keys.DISCONNECT_VIBRATE] = updated.disconnectVibrate
            prefs[Keys.CLIPBOARD_DETECT] = updated.clipboardAutoDetect
            prefs[Keys.CONVERT_EASTERN] = updated.convertEasternDigits
            prefs[Keys.SWIPE_RIGHT] = updated.swipeRightAction.name
            prefs[Keys.SWIPE_LEFT] = updated.swipeLeftAction.name
            prefs[Keys.SIM1_LABEL] = updated.sim1Label
            prefs[Keys.SIM2_LABEL] = updated.sim2Label
            prefs[Keys.DEFAULT_SIM] = updated.defaultSim
            prefs[Keys.DEFAULT_SMS_SIM] = updated.defaultSmsSim
            prefs[Keys.TAB_ORDER_CSV] = updated.tabOrderCsv
            prefs[Keys.HIDDEN_TABS_CSV] = updated.hiddenTabsCsv
            prefs[Keys.CUSTOM_TAGS_CSV] = updated.customTagsCsv
            prefs[Keys.KEYPAD_LETTERS_MODE] = updated.keypadLettersMode.name
            prefs[Keys.KEYPAD_BTN_HEIGHT] = updated.keypadButtonHeightDp
            prefs[Keys.KEYPAD_DIGIT_SIZE] = updated.keypadDigitSizeSp
            prefs[Keys.KEYPAD_LETTER_SIZE] = updated.keypadLetterSizeSp
            prefs[Keys.KEYPAD_ROW_SPACING] = updated.keypadRowSpacingDp
            prefs[Keys.KEYPAD_CORNER_RADIUS] = updated.keypadCornerRadiusDp
            prefs[Keys.DIAL_NUMBER_SIZE] = updated.dialNumberSizeSp
            prefs[Keys.CALL_BTN_HEIGHT] = updated.callButtonHeightDp
            prefs[Keys.CALL_BTN_WIDTH_PCT] = updated.callButtonWidthPercent
            prefs[Keys.KEYPAD_SHOW_COPY] = updated.keypadShowCopyButton
            prefs[Keys.KEYPAD_SHOW_CARRIER] = updated.keypadShowCarrierBadge
            prefs[Keys.KEYPAD_SHOW_USSD] = updated.keypadShowUssdButton
            prefs[Keys.AVATAR_SIZE_DP] = updated.avatarSizeDp
            prefs[Keys.LIST_ROW_PADDING_DP] = updated.listRowPaddingDp
            prefs[Keys.CARD_CORNER_RADIUS_DP] = updated.cardCornerRadiusDp
            prefs[Keys.INCALL_AVATAR_SIZE] = updated.inCallAvatarSizeDp
            prefs[Keys.INCALL_NAME_SIZE] = updated.inCallNameSizeSp
            prefs[Keys.INCALL_NUMBER_SIZE] = updated.inCallNumberSizeSp
            prefs[Keys.INCALL_BTN_SIZE] = updated.inCallButtonSizeDp
            prefs[Keys.INCALL_END_BTN_SIZE] = updated.inCallEndButtonSizeDp
            prefs[Keys.INCALL_SHOW_COUNTRY] = updated.inCallShowCountryBadge
            prefs[Keys.INCALL_SHOW_TIMER] = updated.inCallShowTimer
            prefs[Keys.INCALL_SHOW_CALC] = updated.inCallShowCalcButton
            prefs[Keys.INCALL_SHOW_SCRIPT] = updated.inCallShowScriptButton
            prefs[Keys.INCALL_SHOW_TORCH] = updated.inCallShowTorchButton
            prefs[Keys.INCALL_SHOW_NOTE] = updated.inCallShowNoteButton
            prefs[Keys.INCALL_BG_STYLE] = updated.inCallBgStyle
            prefs[Keys.SIM1_QUOTA] = updated.sim1QuotaMin
            prefs[Keys.SIM2_QUOTA] = updated.sim2QuotaMin
            prefs[Keys.SIM_RENEW_DAY] = updated.simRenewDay
            prefs[Keys.FLASH_ALERT] = updated.flashAlertEnabled
            prefs[Keys.ANNOUNCE_CALLER] = updated.announceCallerEnabled
            prefs[Keys.ANNOUNCE_REPEAT] = updated.announceRepeatCount
            prefs[Keys.FLIP_SILENCE] = updated.flipToSilence
            prefs[Keys.AUTO_SPEAKER] = updated.autoSpeakerOnMove
            prefs[Keys.CONFIRM_CALL] = updated.confirmBeforeCall
            prefs[Keys.CONFIRM_INTL] = updated.confirmInternational
            prefs[Keys.CALL_TIMER_MIN] = updated.callTimerAlertMin
            prefs[Keys.AUTO_REDIAL_ATTEMPTS] = updated.autoRedialAttempts
            prefs[Keys.AUTO_REDIAL_INTERVAL] = updated.autoRedialIntervalSec
            prefs[Keys.BLOCK_HIDDEN] = updated.blockHiddenNumbers
            prefs[Keys.BLOCK_UNKNOWN] = updated.blockUnknownNumbers
            prefs[Keys.BLOCK_INTL] = updated.blockInternational
            prefs[Keys.SILENT_BLOCK] = updated.silentBlockReject
            prefs[Keys.TRAVEL_MODE] = updated.travelMode
            prefs[Keys.HOME_COUNTRY] = updated.homeCountryCode
            prefs[Keys.HIDE_LOCKSCREEN] = updated.hideCallerOnLockscreen
            prefs[Keys.LOCKSCREEN_BLUR] = updated.lockScreenPrivacyBlur
            prefs[Keys.PIN_ENABLED] = updated.pinEnabled
            prefs[Keys.APP_PIN_HASH] = updated.appPinHash
            prefs[Keys.DECOY_PIN_HASH] = updated.decoyPinHash
            prefs[Keys.LOCK_RECENTS_ONLY] = updated.lockRecentsOnly
            prefs[Keys.BUSINESS_HOURS] = updated.businessHoursEnabled
            prefs[Keys.BUSINESS_START] = updated.businessStartHour
            prefs[Keys.BUSINESS_END] = updated.businessEndHour
            prefs[Keys.FOCUS_QUIET_UNTIL] = updated.focusQuietUntilMillis
            prefs[Keys.POST_CALL_SUMMARY] = updated.showPostCallSummary
            prefs[Keys.VOICEMAIL_1] = updated.voicemailSim1
            prefs[Keys.VOICEMAIL_2] = updated.voicemailSim2
            prefs[Keys.USER_PROFILE_MODE] = updated.userProfileMode
            prefs[Keys.MY_CARD_NAME] = updated.myCardName
            prefs[Keys.MY_CARD_PHONE] = updated.myCardPhone
            prefs[Keys.MY_CARD_EMAIL] = updated.myCardEmail
            prefs[Keys.MY_CARD_ORG] = updated.myCardOrg
            prefs[Keys.MY_CARD_PHOTO_URI] = updated.myCardPhotoUri
            prefs[Keys.SHOW_MY_CARD_IN_CONTACTS] = updated.showMyCardInContacts
            prefs[Keys.INTL_RATE] = updated.intlRatePerMin
            prefs[Keys.LAST_CALL_NUMBER] = updated.lastCallNumber
            prefs[Keys.FAV_PAGES_COUNT] = updated.favoritePagesCount
            prefs[Keys.FAV_PAGE_NAMES_CSV] = updated.favoritePageNamesCsv
            prefs[Keys.CONTACTS_SHOW_NUMBER] = updated.contactsShowNumber
            prefs[Keys.SIM_BTNS_SWAPPED] = updated.simButtonsSwapped
            prefs[Keys.SIM_BTNS_ALIGN] = updated.simButtonsAlign
            prefs[Keys.SIM1_COLOR_HEX] = updated.sim1ColorHex
            prefs[Keys.SIM2_COLOR_HEX] = updated.sim2ColorHex
            prefs[Keys.SIM1_ICON_NAME] = updated.sim1IconName
            prefs[Keys.SIM2_ICON_NAME] = updated.sim2IconName
            prefs[Keys.PRAYER_ON_HASH] = updated.prayerModeOnHashLongPress
            prefs[Keys.PRAYER_DURATION_MIN] = updated.prayerModeDurationMin
            prefs.writeSettingsExtras(updated)
        }
        committed?.let { updated ->
            cachedSettings = updated
            syncFastPrefs(updated)
        }
    }

    suspend fun resetDefaultsKeepingOnboarding() {
        var onboarded = true
        context.dataStore.edit { prefs ->
            onboarded = prefs[Keys.ONBOARDING_DONE] ?: true
            prefs.clear()
            prefs[Keys.ONBOARDING_DONE] = onboarded
        }
        fastPrefs.edit {
            clear()
            putBoolean("onboarding_done", onboarded)
        }
        cachedSettings = AppSettings(onboardingDone = onboarded)
    }

    private fun Preferences.toSettings(): AppSettings = applySettingsExtras(AppSettings(
        onboardingDone = this[Keys.ONBOARDING_DONE] ?: false,
        themeMode = runCatching { AppThemeMode.valueOf(this[Keys.THEME_MODE] ?: "") }.getOrDefault(AppThemeMode.SALMON_LIGHT),
        fontScale = (this[Keys.FONT_SCALE] ?: 1.0f).takeIf { it.isFinite() } ?: 1.0f,
        highContrast = this[Keys.HIGH_CONTRAST] ?: false,
        elderlyMode = this[Keys.ELDERLY_MODE] ?: false,
        driverMode = this[Keys.DRIVER_MODE] ?: false,
        oneHandedMode = this[Keys.ONE_HANDED] ?: false,
        oneHandedRight = this[Keys.ONE_HANDED_RIGHT] ?: true,
        compactDensity = this[Keys.COMPACT_DENSITY] ?: false,
        keypadStyle = runCatching { KeypadStyle.valueOf(this[Keys.KEYPAD_STYLE] ?: "") }.getOrDefault(KeypadStyle.CIRCLE),
        startTab = runCatching { AppTab.valueOf(this[Keys.START_TAB] ?: "") }.getOrDefault(AppTab.KEYPAD),
        showAvatars = this[Keys.SHOW_AVATARS] ?: true,
        showNumbersInList = this[Keys.SHOW_NUMBERS_LIST] ?: true,
        groupCallLog = this[Keys.GROUP_CALL_LOG] ?: true,
        showContactGrid = this[Keys.SHOW_CONTACT_GRID] ?: false,
        contactGridColumns = this[Keys.CONTACT_GRID_COLS] ?: 2,
        keypadSound = this[Keys.KEYPAD_SOUND] ?: true,
        keypadVibrate = this[Keys.KEYPAD_VIBRATE] ?: true,
        connectVibrate = this[Keys.CONNECT_VIBRATE] ?: true,
        disconnectVibrate = this[Keys.DISCONNECT_VIBRATE] ?: true,
        clipboardAutoDetect = this[Keys.CLIPBOARD_DETECT] ?: true,
        convertEasternDigits = this[Keys.CONVERT_EASTERN] ?: true,
        swipeRightAction = runCatching { SwipeAction.valueOf(this[Keys.SWIPE_RIGHT] ?: "") }.getOrDefault(SwipeAction.CALL),
        swipeLeftAction = runCatching { SwipeAction.valueOf(this[Keys.SWIPE_LEFT] ?: "") }.getOrDefault(SwipeAction.WHATSAPP),
        sim1Label = this[Keys.SIM1_LABEL] ?: "الشريحة 1",
        sim2Label = this[Keys.SIM2_LABEL] ?: "الشريحة 2",
        defaultSim = this[Keys.DEFAULT_SIM] ?: 0,
        defaultSmsSim = this[Keys.DEFAULT_SMS_SIM] ?: 0,
        tabOrderCsv = this[Keys.TAB_ORDER_CSV] ?: AppSettings.DEFAULT_TAB_ORDER_CSV,
        hiddenTabsCsv = this[Keys.HIDDEN_TABS_CSV] ?: "",
        customTagsCsv = this[Keys.CUSTOM_TAGS_CSV] ?: AppSettings.DEFAULT_CUSTOM_TAGS_CSV,
        keypadLettersMode = runCatching { KeypadLettersMode.valueOf(this[Keys.KEYPAD_LETTERS_MODE] ?: "") }.getOrDefault(KeypadLettersMode.ARABIC),
        keypadButtonHeightDp = this[Keys.KEYPAD_BTN_HEIGHT] ?: 66,
        keypadDigitSizeSp = this[Keys.KEYPAD_DIGIT_SIZE] ?: 26,
        keypadLetterSizeSp = this[Keys.KEYPAD_LETTER_SIZE] ?: 10,
        keypadRowSpacingDp = this[Keys.KEYPAD_ROW_SPACING] ?: 8,
        keypadCornerRadiusDp = this[Keys.KEYPAD_CORNER_RADIUS] ?: 28,
        dialNumberSizeSp = this[Keys.DIAL_NUMBER_SIZE] ?: 34,
        callButtonHeightDp = this[Keys.CALL_BTN_HEIGHT] ?: 60,
        callButtonWidthPercent = (this[Keys.CALL_BTN_WIDTH_PCT] ?: 0.50f).takeIf { it.isFinite() } ?: 0.50f,
        keypadShowCopyButton = this[Keys.KEYPAD_SHOW_COPY] ?: true,
        keypadShowCarrierBadge = this[Keys.KEYPAD_SHOW_CARRIER] ?: true,
        keypadShowUssdButton = this[Keys.KEYPAD_SHOW_USSD] ?: true,
        avatarSizeDp = this[Keys.AVATAR_SIZE_DP] ?: 44,
        listRowPaddingDp = this[Keys.LIST_ROW_PADDING_DP] ?: 11,
        cardCornerRadiusDp = this[Keys.CARD_CORNER_RADIUS_DP] ?: 18,
        inCallAvatarSizeDp = this[Keys.INCALL_AVATAR_SIZE] ?: 112,
        inCallNameSizeSp = this[Keys.INCALL_NAME_SIZE] ?: 32,
        inCallNumberSizeSp = this[Keys.INCALL_NUMBER_SIZE] ?: 17,
        inCallButtonSizeDp = this[Keys.INCALL_BTN_SIZE] ?: 62,
        inCallEndButtonSizeDp = this[Keys.INCALL_END_BTN_SIZE] ?: 76,
        inCallShowCountryBadge = this[Keys.INCALL_SHOW_COUNTRY] ?: true,
        inCallShowTimer = this[Keys.INCALL_SHOW_TIMER] ?: true,
        inCallShowCalcButton = this[Keys.INCALL_SHOW_CALC] ?: true,
        inCallShowScriptButton = this[Keys.INCALL_SHOW_SCRIPT] ?: true,
        inCallShowTorchButton = this[Keys.INCALL_SHOW_TORCH] ?: true,
        inCallShowNoteButton = this[Keys.INCALL_SHOW_NOTE] ?: true,
        inCallBgStyle = this[Keys.INCALL_BG_STYLE] ?: "WARM_DARK",
        sim1QuotaMin = this[Keys.SIM1_QUOTA] ?: 300,
        sim2QuotaMin = this[Keys.SIM2_QUOTA] ?: 200,
        simRenewDay = this[Keys.SIM_RENEW_DAY] ?: 1,
        flashAlertEnabled = this[Keys.FLASH_ALERT] ?: false,
        announceCallerEnabled = this[Keys.ANNOUNCE_CALLER] ?: false,
        announceRepeatCount = this[Keys.ANNOUNCE_REPEAT] ?: 1,
        flipToSilence = this[Keys.FLIP_SILENCE] ?: true,
        autoSpeakerOnMove = this[Keys.AUTO_SPEAKER] ?: false,
        confirmBeforeCall = this[Keys.CONFIRM_CALL] ?: false,
        confirmInternational = this[Keys.CONFIRM_INTL] ?: true,
        callTimerAlertMin = this[Keys.CALL_TIMER_MIN] ?: 0,
        autoRedialAttempts = this[Keys.AUTO_REDIAL_ATTEMPTS] ?: 0,
        autoRedialIntervalSec = this[Keys.AUTO_REDIAL_INTERVAL] ?: 10,
        blockHiddenNumbers = this[Keys.BLOCK_HIDDEN] ?: false,
        blockUnknownNumbers = this[Keys.BLOCK_UNKNOWN] ?: false,
        blockInternational = this[Keys.BLOCK_INTL] ?: false,
        silentBlockReject = this[Keys.SILENT_BLOCK] ?: true,
        travelMode = this[Keys.TRAVEL_MODE] ?: false,
        homeCountryCode = this[Keys.HOME_COUNTRY] ?: "+20",
        hideCallerOnLockscreen = this[Keys.HIDE_LOCKSCREEN] ?: false,
        lockScreenPrivacyBlur = this[Keys.LOCKSCREEN_BLUR] ?: false,
        pinEnabled = this[Keys.PIN_ENABLED] ?: false,
        appPinHash = this[Keys.APP_PIN_HASH] ?: "",
        decoyPinHash = this[Keys.DECOY_PIN_HASH] ?: "",
        lockRecentsOnly = this[Keys.LOCK_RECENTS_ONLY] ?: false,
        businessHoursEnabled = this[Keys.BUSINESS_HOURS] ?: false,
        businessStartHour = this[Keys.BUSINESS_START] ?: 9,
        businessEndHour = this[Keys.BUSINESS_END] ?: 17,
        focusQuietUntilMillis = this[Keys.FOCUS_QUIET_UNTIL] ?: 0L,
        showPostCallSummary = this[Keys.POST_CALL_SUMMARY] ?: false,
        voicemailSim1 = this[Keys.VOICEMAIL_1] ?: "",
        voicemailSim2 = this[Keys.VOICEMAIL_2] ?: "",
        userProfileMode = this[Keys.USER_PROFILE_MODE] ?: "balanced",
        myCardName = this[Keys.MY_CARD_NAME] ?: "",
        myCardPhone = this[Keys.MY_CARD_PHONE] ?: "",
        myCardEmail = this[Keys.MY_CARD_EMAIL] ?: "",
        myCardOrg = this[Keys.MY_CARD_ORG] ?: "",
        myCardPhotoUri = this[Keys.MY_CARD_PHOTO_URI] ?: "",
        showMyCardInContacts = this[Keys.SHOW_MY_CARD_IN_CONTACTS] ?: true,
        intlRatePerMin = this[Keys.INTL_RATE] ?: 5.0,
        lastCallNumber = this[Keys.LAST_CALL_NUMBER] ?: "",
        favoritePagesCount = this[Keys.FAV_PAGES_COUNT] ?: 2,
        favoritePageNamesCsv = this[Keys.FAV_PAGE_NAMES_CSV] ?: "صفحة 1,صفحة 2",
        contactsShowNumber = this[Keys.CONTACTS_SHOW_NUMBER] ?: true,
        simButtonsSwapped = this[Keys.SIM_BTNS_SWAPPED] ?: false,
        simButtonsAlign = this[Keys.SIM_BTNS_ALIGN] ?: "CENTER",
        sim1ColorHex = this[Keys.SIM1_COLOR_HEX] ?: "#1E88E5",
        sim2ColorHex = this[Keys.SIM2_COLOR_HEX] ?: "#00897B",
        sim1IconName = this[Keys.SIM1_ICON_NAME] ?: "SIM",
        sim2IconName = this[Keys.SIM2_ICON_NAME] ?: "SIM",
        prayerModeOnHashLongPress = this[Keys.PRAYER_ON_HASH] ?: true,
        prayerModeDurationMin = this[Keys.PRAYER_DURATION_MIN] ?: 30,
    ))
}
