package com.example.data.prefs

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.data.model.DEFAULT_INCALL_BTN_ORDER_CSV

internal object PreferencesExtraKeys {
    val ANSWER_STYLE = stringPreferencesKey("answer_style")
    val ANSWER_STYLE_CONFIRMED = booleanPreferencesKey("answer_style_confirmed")
    val ANSWER_BAR_SIZE = stringPreferencesKey("answer_bar_size")
    val ANSWER_GREEN_HANDLE = booleanPreferencesKey("answer_green_handle")
    val ANSWER_HUAWEI_STYLE = booleanPreferencesKey("answer_huawei_style")
    val ANSWER_DOTTED_RING_TRACK = booleanPreferencesKey("answer_dotted_ring_track")
    val ANSWER_GOLD_HANDLE = booleanPreferencesKey("answer_gold_handle")
    val ANSWER_EMPTY_CIRCLE = booleanPreferencesKey("answer_empty_circle")
    val ANSWER_CIRCLE_MUST_REACH = booleanPreferencesKey("answer_circle_must_reach")
    val ANSWER_LONGER_CIRCLE_DRAG = booleanPreferencesKey("answer_longer_circle_drag")
    val ANSWER_SHOW_SILENCE_BTN = booleanPreferencesKey("answer_show_silence_btn")
    val ANSWER_HIDE_MSG_BTN = booleanPreferencesKey("answer_hide_msg_btn")
    val ANSWER_SHOW_REMIND_BTN = booleanPreferencesKey("answer_show_remind_btn")
    val ANSWER_SWAP_BUTTONS = booleanPreferencesKey("answer_swap_buttons")
    val ANSWER_SHOW_LABELS = booleanPreferencesKey("answer_show_labels")
    val ANSWER_BUTTON_CORNER_DP = intPreferencesKey("answer_button_corner_dp")
    val ANSWER_TRACK_OPACITY_PCT = intPreferencesKey("answer_track_opacity_pct")
    val ANSWER_HANDLE_SIZE_DP = intPreferencesKey("answer_handle_size_dp")
    val POCKET_MODE = booleanPreferencesKey("pocket_mode_enabled")
    val VOLUME_KEY_SILENCE = booleanPreferencesKey("volume_key_silence")

    val STRONG_RING_VIBRATION = booleanPreferencesKey("strong_ring_vibration")
    val INCOMING_CALL_ANIM = booleanPreferencesKey("incoming_call_anim")
    val SHOW_INCOMING_TOP_LABEL = booleanPreferencesKey("show_incoming_top_label")
    val HIDE_VIBRATION_TIP = booleanPreferencesKey("hide_vibration_tip")
    val CUSTOM_RINGTONE_URI = stringPreferencesKey("custom_ringtone_uri")
    val SIM1_RINGTONE_URI = stringPreferencesKey("sim1_ringtone_uri")
    val SIM2_RINGTONE_URI = stringPreferencesKey("sim2_ringtone_uri")

    val INCALL_PHOTO_SIZE = stringPreferencesKey("incall_photo_size")
    val INCALL_GLASS_BORDER = booleanPreferencesKey("incall_glass_border")
    val INCALL_END_IN_ROW = booleanPreferencesKey("incall_end_in_row")
    val INCALL_HIDE_CONTACTS = booleanPreferencesKey("incall_hide_contacts")
    val INCALL_REORDER_BTNS = booleanPreferencesKey("incall_reorder_btns")
    val INCALL_BTN_ORDER_CSV = stringPreferencesKey("incall_btn_order_csv")
    val INCALL_SHOW_NAV = booleanPreferencesKey("incall_show_nav")
    val INCALL_BUBBLE = booleanPreferencesKey("incall_bubble")
    val INCALL_PROXIMITY_OFF = booleanPreferencesKey("incall_proximity_off")
    val INCALL_PORTRAIT_LOCK = booleanPreferencesKey("incall_portrait_lock")
    val INCALL_BTNS_POS = stringPreferencesKey("incall_btns_pos")
    val INCALL_SHOW_NUM_UNDER_NAME = booleanPreferencesKey("incall_show_num_under_name")
    val SHOW_ACTIVE_TOP_LABEL = booleanPreferencesKey("show_active_top_label")
    val INCALL_END_DUR_SEC = intPreferencesKey("incall_end_dur_sec")
    val INCALL_POST_CALL_BTNS = booleanPreferencesKey("incall_post_call_btns")
    val INCALL_HIDE_AVATAR_OVER_PHOTO = booleanPreferencesKey("incall_hide_avatar_over_photo")
    val INCALL_DARK_SCRIM = booleanPreferencesKey("incall_dark_scrim")

    val RECENTS_SHOW_CARRIER = booleanPreferencesKey("recents_show_carrier")
    val RECENTS_LAST_NAME_FIRST = booleanPreferencesKey("recents_last_name_first")
    val RECENTS_SHOW_COUNT = booleanPreferencesKey("recents_show_count")
    val RECENTS_SHOW_DURATION = booleanPreferencesKey("recents_show_duration")
    val RECENTS_SHOW_TIME_OLDER = booleanPreferencesKey("recents_show_time_older")
    val RECENTS_LIGHTER_NAMES = booleanPreferencesKey("recents_lighter_names")
    val RECENTS_SHOW_SIM_BADGE = booleanPreferencesKey("recents_show_sim_badge")
    val MISSED_REMINDER_60M = booleanPreferencesKey("missed_reminder_60m")
    val CONFIRM_SWIPE_DELETE = booleanPreferencesKey("confirm_swipe_delete")
    val SWIPE_CALLBACK_ENABLED = booleanPreferencesKey("swipe_callback_enabled")
    val GROUP_CALLS_BY_PERSON = booleanPreferencesKey("group_calls_by_person")

    val KEYPAD_SHOW_PASTE = booleanPreferencesKey("keypad_show_paste")
    val KEYPAD_SHOW_SPEED_DIAL_LABELS = booleanPreferencesKey("keypad_show_speed_dial_labels")
    val INCALL_DIALPAD_TONES = booleanPreferencesKey("incall_dialpad_tones")
    val KEYPAD_FORCE_VIBRATE = booleanPreferencesKey("keypad_force_vibrate")
    val KEYPAD_CALL_BTN_MODE = stringPreferencesKey("keypad_call_btn_mode")
    val CALL_BUTTON_ICON = stringPreferencesKey("call_button_icon")
    val KEYPAD_VIB_STRENGTH = intPreferencesKey("keypad_vib_strength")
    val RECENTS_SHOW_KEYPAD_FAB = booleanPreferencesKey("recents_show_keypad_fab")
    val RECENTS_KEEP_KEYPAD_OPEN = booleanPreferencesKey("recents_keep_keypad_open")

    val SMS_SIM_PICKER_PER_MSG = booleanPreferencesKey("sms_sim_picker_per_msg")
    val SMS_CHAT_BUBBLE_NOTIFS = booleanPreferencesKey("sms_chat_bubble_notifs")
    val KEYPAD_DUAL_SIM_CALL_BTNS = booleanPreferencesKey("keypad_dual_sim_call_btns")

    val OTHER_APPS_WA = booleanPreferencesKey("other_apps_wa")
    val OTHER_APPS_WAB = booleanPreferencesKey("other_apps_wab")
    val OTHER_APPS_TG = booleanPreferencesKey("other_apps_tg")

    val INCALL_INCOMING_BG_STYLE = stringPreferencesKey("incall_incoming_bg_style")
    val INCALL_INCOMING_BG_URI = stringPreferencesKey("incall_incoming_bg_uri")
    val INCALL_ACTIVE_BG_STYLE = stringPreferencesKey("incall_active_bg_style")
    val INCALL_ACTIVE_BG_URI = stringPreferencesKey("incall_active_bg_uri")
    val INCALL_OUTGOING_BG_STYLE = stringPreferencesKey("incall_outgoing_bg_style")
    val INCALL_OUTGOING_BG_URI = stringPreferencesKey("incall_outgoing_bg_uri")
    val CONTACTS_TAP_ACTION = stringPreferencesKey("contacts_tap_action")
    val RECENTS_TAP_ACTION = stringPreferencesKey("recents_tap_action")

    val RECORDINGS_FOLDER_URI = stringPreferencesKey("recordings_folder_uri")
    val BACKUPS_FOLDER_URI = stringPreferencesKey("backups_folder_uri")
    val CALL_RECORDING_SOURCE = stringPreferencesKey("call_recording_source")
    val CALL_RECORDING_FORMAT = stringPreferencesKey("call_recording_format")
    val CALL_RECORDING_QUALITY = stringPreferencesKey("call_recording_quality")
    val CALL_RECORDING_CHANNELS = intPreferencesKey("call_recording_channels")
    val CALL_RECORDING_DELAY_SEC = intPreferencesKey("call_recording_delay_sec")
    val AUTO_RECORD_INCOMING = booleanPreferencesKey("auto_record_incoming")
    val AUTO_RECORD_OUTGOING = booleanPreferencesKey("auto_record_outgoing")
    val RECORDING_FILENAME_PATTERN = stringPreferencesKey("recording_filename_pattern")
    val AUTO_SPEAKER_ON_RECORD = booleanPreferencesKey("auto_speaker_on_record")
    val AUTO_CALL_RECORD_MODE = stringPreferencesKey("auto_call_record_mode")
    val AUTO_RECORD_INCLUDE_CSV = stringPreferencesKey("auto_record_include_csv")
    val AUTO_RECORD_EXCLUDE_CSV = stringPreferencesKey("auto_record_exclude_csv")
    val AUTO_BACKUP_INTERVAL_DAYS = intPreferencesKey("auto_backup_interval_days")
    val LAST_AUTO_BACKUP_MS = longPreferencesKey("last_auto_backup_ms")
    val ANNOUNCE_DELAY_SEC = intPreferencesKey("announce_delay_sec")
    val ANNOUNCE_REPEAT_INTERVAL_SEC = intPreferencesKey("announce_repeat_interval_sec")
    val ANNOUNCE_PREFIX = stringPreferencesKey("announce_prefix")
    val ANNOUNCE_SPEECH_RATE = floatPreferencesKey("announce_speech_rate")
    val ANNOUNCE_PITCH = floatPreferencesKey("announce_pitch")
    val ANNOUNCE_UNKNOWN_CALLERS = booleanPreferencesKey("announce_unknown_callers")
    val ANNOUNCE_RESPECT_SILENT = booleanPreferencesKey("announce_respect_silent")
    val ANNOUNCE_HEADSET_ONLY = booleanPreferencesKey("announce_headset_only")
    val ANNOUNCE_SPEAK_SIM_NAME = booleanPreferencesKey("announce_speak_sim_name")
    val ANNOUNCE_SPEAK_TAG_OR_ORG = booleanPreferencesKey("announce_speak_tag_or_org")
    val ANNOUNCE_NEVER_LIST_CSV = stringPreferencesKey("announce_never_list_csv")
    val ANNOUNCE_ALWAYS_VIP_CSV = stringPreferencesKey("announce_always_vip_csv")
    val RECORDINGS_RETENTION_DAYS = intPreferencesKey("recordings_retention_days")
}

internal fun MutablePreferences.writeSettingsExtras(updated: AppSettings) {
    val k = PreferencesExtraKeys
    this[k.ANSWER_STYLE] = updated.answerStyle.name
    this[k.ANSWER_STYLE_CONFIRMED] = updated.answerStyleConfirmed
    this[k.ANSWER_BAR_SIZE] = updated.answerBarSize
    this[k.ANSWER_GREEN_HANDLE] = updated.answerGreenHandle
    this[k.ANSWER_HUAWEI_STYLE] = updated.answerHuaweiStyle
    this[k.ANSWER_DOTTED_RING_TRACK] = updated.answerDottedRingTrack
    this[k.ANSWER_GOLD_HANDLE] = updated.answerGoldHandle
    this[k.ANSWER_EMPTY_CIRCLE] = updated.answerEmptyCircle
    this[k.ANSWER_CIRCLE_MUST_REACH] = updated.answerCircleMustReachBtn
    this[k.ANSWER_LONGER_CIRCLE_DRAG] = updated.answerLongerCircleDrag
    this[k.ANSWER_SHOW_SILENCE_BTN] = updated.answerShowSilenceBtn
    this[k.ANSWER_HIDE_MSG_BTN] = updated.answerHideMsgBtn
    this[k.ANSWER_SHOW_REMIND_BTN] = updated.answerShowRemindBtn
    this[k.ANSWER_SWAP_BUTTONS] = updated.answerSwapButtons
    this[k.ANSWER_SHOW_LABELS] = updated.answerShowLabels
    this[k.ANSWER_BUTTON_CORNER_DP] = updated.answerButtonCornerDp
    this[k.ANSWER_TRACK_OPACITY_PCT] = updated.answerTrackOpacityPct
    this[k.ANSWER_HANDLE_SIZE_DP] = updated.answerHandleSizeDp
    this[k.POCKET_MODE] = updated.pocketModeEnabled
    this[k.VOLUME_KEY_SILENCE] = updated.volumeKeySilence
    this[k.STRONG_RING_VIBRATION] = updated.strongRingVibration
    this[k.INCOMING_CALL_ANIM] = updated.incomingCallAnimation
    this[k.SHOW_INCOMING_TOP_LABEL] = updated.showIncomingTopLabel
    this[k.HIDE_VIBRATION_TIP] = updated.hideVibrationTip
    this[k.CUSTOM_RINGTONE_URI] = updated.customRingtoneUri
    this[k.SIM1_RINGTONE_URI] = updated.sim1RingtoneUri
    this[k.SIM2_RINGTONE_URI] = updated.sim2RingtoneUri
    this[k.INCALL_PHOTO_SIZE] = updated.inCallPhotoSize
    this[k.INCALL_GLASS_BORDER] = updated.inCallGlassBorder
    this[k.INCALL_END_IN_ROW] = updated.inCallEndInButtonRow
    this[k.INCALL_HIDE_CONTACTS] = updated.inCallHideContactsBtn
    this[k.INCALL_REORDER_BTNS] = updated.inCallReorderButtons
    this[k.INCALL_BTN_ORDER_CSV] = updated.inCallButtonOrderCsv
    this[k.INCALL_SHOW_NAV] = updated.inCallShowNavButtons
    this[k.INCALL_BUBBLE] = updated.inCallBubbleEnabled
    this[k.INCALL_PROXIMITY_OFF] = updated.inCallProximityScreenOff
    this[k.INCALL_PORTRAIT_LOCK] = updated.inCallPortraitLock
    this[k.INCALL_BTNS_POS] = updated.inCallButtonsPosition
    this[k.INCALL_SHOW_NUM_UNDER_NAME] = updated.inCallShowNumberUnderName
    this[k.SHOW_ACTIVE_TOP_LABEL] = updated.showActiveTopLabel
    this[k.INCALL_END_DUR_SEC] = updated.inCallEndScreenDurationSec
    this[k.INCALL_POST_CALL_BTNS] = updated.inCallPostCallButtons
    this[k.INCALL_HIDE_AVATAR_OVER_PHOTO] = updated.inCallHideAvatarOverPhoto
    this[k.INCALL_DARK_SCRIM] = updated.inCallDarkScrimBehindButtons
    this[k.RECENTS_SHOW_CARRIER] = updated.recentsShowCarrierName
    this[k.RECENTS_LAST_NAME_FIRST] = updated.recentsLastNameFirst
    this[k.RECENTS_SHOW_COUNT] = updated.recentsShowCallCount
    this[k.RECENTS_SHOW_DURATION] = updated.recentsShowDuration
    this[k.RECENTS_SHOW_TIME_OLDER] = updated.recentsShowTimeForOlder
    this[k.RECENTS_LIGHTER_NAMES] = updated.recentsLighterNames
    this[k.RECENTS_SHOW_SIM_BADGE] = updated.recentsShowSimBadge
    this[k.MISSED_REMINDER_60M] = updated.missedCallReminder60Min
    this[k.CONFIRM_SWIPE_DELETE] = updated.confirmSwipeDelete
    this[k.SWIPE_CALLBACK_ENABLED] = updated.swipeCallBackEnabled
    this[k.GROUP_CALLS_BY_PERSON] = updated.groupCallsByPerson
    this[k.KEYPAD_SHOW_PASTE] = updated.keypadShowPasteButton
    this[k.KEYPAD_SHOW_SPEED_DIAL_LABELS] = updated.keypadShowSpeedDialLabels
    this[k.INCALL_DIALPAD_TONES] = updated.inCallDialpadTones
    this[k.KEYPAD_FORCE_VIBRATE] = updated.keypadForceVibrate
    this[k.KEYPAD_CALL_BTN_MODE] = updated.keypadCallButtonMode
    this[k.CALL_BUTTON_ICON] = updated.callButtonIcon
    this[k.KEYPAD_VIB_STRENGTH] = updated.keypadVibrationStrength
    this[k.RECENTS_SHOW_KEYPAD_FAB] = updated.recentsShowKeypadFab
    this[k.RECENTS_KEEP_KEYPAD_OPEN] = updated.recentsKeepKeypadOpen
    this[k.SMS_SIM_PICKER_PER_MSG] = updated.smsShowSimPickerPerMsg
    this[k.SMS_CHAT_BUBBLE_NOTIFS] = updated.smsChatBubbleNotifs
    this[k.KEYPAD_DUAL_SIM_CALL_BTNS] = updated.keypadDualSimCallButtons
    this[k.OTHER_APPS_WA] = updated.otherAppsWhatsAppEnabled
    this[k.OTHER_APPS_WAB] = updated.otherAppsWhatsAppBizEnabled
    this[k.OTHER_APPS_TG] = updated.otherAppsTelegramEnabled
    this[k.INCALL_INCOMING_BG_STYLE] = updated.inCallIncomingBgStyle
    this[k.INCALL_INCOMING_BG_URI] = updated.inCallIncomingBgUri
    this[k.INCALL_ACTIVE_BG_STYLE] = updated.inCallActiveBgStyle
    this[k.INCALL_ACTIVE_BG_URI] = updated.inCallActiveBgUri
    this[k.INCALL_OUTGOING_BG_STYLE] = updated.inCallOutgoingBgStyle
    this[k.INCALL_OUTGOING_BG_URI] = updated.inCallOutgoingBgUri
    this[k.CONTACTS_TAP_ACTION] = updated.contactsTapAction
    this[k.RECENTS_TAP_ACTION] = updated.recentsTapAction
    this[k.RECORDINGS_FOLDER_URI] = updated.recordingsFolderUri
    this[k.BACKUPS_FOLDER_URI] = updated.backupsFolderUri
    this[k.CALL_RECORDING_SOURCE] = updated.callRecordingSource
    this[k.CALL_RECORDING_FORMAT] = updated.callRecordingFormat
    this[k.CALL_RECORDING_QUALITY] = updated.callRecordingQuality
    this[k.CALL_RECORDING_CHANNELS] = updated.callRecordingChannels
    this[k.CALL_RECORDING_DELAY_SEC] = updated.callRecordingDelaySec
    this[k.AUTO_RECORD_INCOMING] = updated.autoRecordIncoming
    this[k.AUTO_RECORD_OUTGOING] = updated.autoRecordOutgoing
    this[k.RECORDING_FILENAME_PATTERN] = updated.recordingFilenamePattern
    this[k.AUTO_SPEAKER_ON_RECORD] = updated.autoSpeakerOnRecord
    this[k.AUTO_CALL_RECORD_MODE] = updated.autoCallRecordMode
    this[k.AUTO_RECORD_INCLUDE_CSV] = updated.autoRecordIncludeCsv
    this[k.AUTO_RECORD_EXCLUDE_CSV] = updated.autoRecordExcludeCsv
    this[k.AUTO_BACKUP_INTERVAL_DAYS] = updated.autoBackupIntervalDays
    this[k.LAST_AUTO_BACKUP_MS] = updated.lastAutoBackupMs
    this[k.ANNOUNCE_DELAY_SEC] = updated.announceDelaySec
    this[k.ANNOUNCE_REPEAT_INTERVAL_SEC] = updated.announceRepeatIntervalSec
    this[k.ANNOUNCE_PREFIX] = updated.announcePrefix
    this[k.ANNOUNCE_SPEECH_RATE] = updated.announceSpeechRate
    this[k.ANNOUNCE_PITCH] = updated.announcePitch
    this[k.ANNOUNCE_UNKNOWN_CALLERS] = updated.announceUnknownCallers
    this[k.ANNOUNCE_RESPECT_SILENT] = updated.announceRespectSilent
    this[k.ANNOUNCE_HEADSET_ONLY] = updated.announceHeadsetOnly
    this[k.ANNOUNCE_SPEAK_SIM_NAME] = updated.announceSpeakSimName
    this[k.ANNOUNCE_SPEAK_TAG_OR_ORG] = updated.announceSpeakTagOrOrg
    this[k.ANNOUNCE_NEVER_LIST_CSV] = updated.announceNeverListCsv
    this[k.ANNOUNCE_ALWAYS_VIP_CSV] = updated.announceAlwaysVipListCsv
    this[k.RECORDINGS_RETENTION_DAYS] = updated.recordingsRetentionDays
}

internal fun Preferences.applySettingsExtras(base: AppSettings): AppSettings {
    val k = PreferencesExtraKeys
    val rawAnswerStyle = this[k.ANSWER_STYLE] ?: ""
    val migratedEmptyCircle = rawAnswerStyle == "EMPTY_CIRCLE"
    val resolvedAnswerStyle = if (migratedEmptyCircle) {
        AnswerStyle.CIRCLE_DRAG
    } else {
        runCatching { AnswerStyle.valueOf(rawAnswerStyle) }.getOrDefault(AnswerStyle.SLIDE)
    }
    return base.copy(
        answerStyle = resolvedAnswerStyle,
        answerStyleConfirmed = this[k.ANSWER_STYLE_CONFIRMED] ?: false,
        answerBarSize = this[k.ANSWER_BAR_SIZE] ?: "NORMAL",
        answerGreenHandle = this[k.ANSWER_GREEN_HANDLE] ?: false,
        answerHuaweiStyle = this[k.ANSWER_HUAWEI_STYLE] ?: false,
        answerDottedRingTrack = this[k.ANSWER_DOTTED_RING_TRACK] ?: false,
        answerGoldHandle = this[k.ANSWER_GOLD_HANDLE] ?: false,
        answerEmptyCircle = this[k.ANSWER_EMPTY_CIRCLE] ?: migratedEmptyCircle,
        answerCircleMustReachBtn = this[k.ANSWER_CIRCLE_MUST_REACH] ?: false,
        answerLongerCircleDrag = this[k.ANSWER_LONGER_CIRCLE_DRAG] ?: false,
        answerShowSilenceBtn = this[k.ANSWER_SHOW_SILENCE_BTN] ?: false,
        answerHideMsgBtn = this[k.ANSWER_HIDE_MSG_BTN] ?: false,
        answerShowRemindBtn = this[k.ANSWER_SHOW_REMIND_BTN] ?: true,
        answerSwapButtons = this[k.ANSWER_SWAP_BUTTONS] ?: false,
        answerShowLabels = this[k.ANSWER_SHOW_LABELS] ?: true,
        answerButtonCornerDp = (this[k.ANSWER_BUTTON_CORNER_DP] ?: 20).coerceIn(10, 42),
        answerTrackOpacityPct = (this[k.ANSWER_TRACK_OPACITY_PCT] ?: 26).coerceIn(10, 60),
        answerHandleSizeDp = (this[k.ANSWER_HANDLE_SIZE_DP] ?: 64).coerceIn(52, 92),
        pocketModeEnabled = this[k.POCKET_MODE] ?: false,
        volumeKeySilence = this[k.VOLUME_KEY_SILENCE] ?: true,
        strongRingVibration = this[k.STRONG_RING_VIBRATION] ?: false,
        incomingCallAnimation = this[k.INCOMING_CALL_ANIM] ?: true,
        showIncomingTopLabel = this[k.SHOW_INCOMING_TOP_LABEL] ?: true,
        hideVibrationTip = this[k.HIDE_VIBRATION_TIP] ?: false,
        customRingtoneUri = this[k.CUSTOM_RINGTONE_URI] ?: "",
        sim1RingtoneUri = this[k.SIM1_RINGTONE_URI] ?: "",
        sim2RingtoneUri = this[k.SIM2_RINGTONE_URI] ?: "",
        inCallPhotoSize = this[k.INCALL_PHOTO_SIZE] ?: "NORMAL",
        inCallGlassBorder = this[k.INCALL_GLASS_BORDER] ?: false,
        inCallEndInButtonRow = this[k.INCALL_END_IN_ROW] ?: false,
        inCallHideContactsBtn = this[k.INCALL_HIDE_CONTACTS] ?: false,
        inCallReorderButtons = this[k.INCALL_REORDER_BTNS] ?: false,
        inCallButtonOrderCsv = this[k.INCALL_BTN_ORDER_CSV] ?: DEFAULT_INCALL_BTN_ORDER_CSV,
        inCallShowNavButtons = this[k.INCALL_SHOW_NAV] ?: false,
        inCallBubbleEnabled = this[k.INCALL_BUBBLE] ?: true,
        inCallProximityScreenOff = this[k.INCALL_PROXIMITY_OFF] ?: true,
        inCallPortraitLock = this[k.INCALL_PORTRAIT_LOCK] ?: true,
        inCallButtonsPosition = this[k.INCALL_BTNS_POS] ?: "DEFAULT",
        inCallShowNumberUnderName = this[k.INCALL_SHOW_NUM_UNDER_NAME] ?: true,
        showActiveTopLabel = this[k.SHOW_ACTIVE_TOP_LABEL] ?: true,
        inCallEndScreenDurationSec = this[k.INCALL_END_DUR_SEC] ?: 1,
        inCallPostCallButtons = this[k.INCALL_POST_CALL_BTNS] ?: true,
        inCallHideAvatarOverPhoto = this[k.INCALL_HIDE_AVATAR_OVER_PHOTO] ?: false,
        inCallDarkScrimBehindButtons = this[k.INCALL_DARK_SCRIM] ?: true,
        recentsShowCarrierName = this[k.RECENTS_SHOW_CARRIER] ?: false,
        recentsLastNameFirst = this[k.RECENTS_LAST_NAME_FIRST] ?: false,
        recentsShowCallCount = this[k.RECENTS_SHOW_COUNT] ?: true,
        recentsShowDuration = this[k.RECENTS_SHOW_DURATION] ?: false,
        recentsShowTimeForOlder = this[k.RECENTS_SHOW_TIME_OLDER] ?: false,
        recentsLighterNames = this[k.RECENTS_LIGHTER_NAMES] ?: false,
        recentsShowSimBadge = this[k.RECENTS_SHOW_SIM_BADGE] ?: true,
        missedCallReminder60Min = this[k.MISSED_REMINDER_60M] ?: false,
        confirmSwipeDelete = this[k.CONFIRM_SWIPE_DELETE] ?: false,
        swipeCallBackEnabled = this[k.SWIPE_CALLBACK_ENABLED] ?: true,
        groupCallsByPerson = this[k.GROUP_CALLS_BY_PERSON] ?: false,
        keypadShowPasteButton = this[k.KEYPAD_SHOW_PASTE] ?: true,
        keypadShowSpeedDialLabels = this[k.KEYPAD_SHOW_SPEED_DIAL_LABELS] ?: false,
        inCallDialpadTones = this[k.INCALL_DIALPAD_TONES] ?: true,
        keypadForceVibrate = this[k.KEYPAD_FORCE_VIBRATE] ?: false,
        keypadCallButtonMode = this[k.KEYPAD_CALL_BTN_MODE] ?: "TAP",
        callButtonIcon = this[k.CALL_BUTTON_ICON] ?: "PHONE",
        keypadVibrationStrength = this[k.KEYPAD_VIB_STRENGTH] ?: 1,
        recentsShowKeypadFab = this[k.RECENTS_SHOW_KEYPAD_FAB] ?: false,
        recentsKeepKeypadOpen = this[k.RECENTS_KEEP_KEYPAD_OPEN] ?: false,
        smsShowSimPickerPerMsg = this[k.SMS_SIM_PICKER_PER_MSG] ?: true,
        smsChatBubbleNotifs = this[k.SMS_CHAT_BUBBLE_NOTIFS] ?: false,
        keypadDualSimCallButtons = this[k.KEYPAD_DUAL_SIM_CALL_BTNS] ?: false,
        otherAppsWhatsAppEnabled = this[k.OTHER_APPS_WA] ?: true,
        otherAppsWhatsAppBizEnabled = this[k.OTHER_APPS_WAB] ?: true,
        otherAppsTelegramEnabled = this[k.OTHER_APPS_TG] ?: true,
        inCallIncomingBgStyle = this[k.INCALL_INCOMING_BG_STYLE] ?: "",
        inCallIncomingBgUri = this[k.INCALL_INCOMING_BG_URI] ?: "",
        inCallActiveBgStyle = this[k.INCALL_ACTIVE_BG_STYLE] ?: "",
        inCallActiveBgUri = this[k.INCALL_ACTIVE_BG_URI] ?: "",
        inCallOutgoingBgStyle = this[k.INCALL_OUTGOING_BG_STYLE] ?: "",
        inCallOutgoingBgUri = this[k.INCALL_OUTGOING_BG_URI] ?: "",
        contactsTapAction = this[k.CONTACTS_TAP_ACTION] ?: "DETAILS",
        recentsTapAction = this[k.RECENTS_TAP_ACTION] ?: "DETAILS",
        recordingsFolderUri = this[k.RECORDINGS_FOLDER_URI] ?: "",
        backupsFolderUri = this[k.BACKUPS_FOLDER_URI] ?: "",
        callRecordingSource = this[k.CALL_RECORDING_SOURCE] ?: "AUTO",
        callRecordingFormat = (this[k.CALL_RECORDING_FORMAT] ?: "M4A").takeIf { it in com.example.call.RecordingFormat.VALID_KEYS } ?: "M4A",
        callRecordingQuality = (this[k.CALL_RECORDING_QUALITY] ?: "HIGH").takeIf { it in com.example.call.RecordingQuality.VALID_KEYS } ?: "HIGH",
        callRecordingChannels = (this[k.CALL_RECORDING_CHANNELS] ?: 1).coerceIn(1, 2),
        callRecordingDelaySec = (this[k.CALL_RECORDING_DELAY_SEC] ?: 0).coerceIn(0, 3),
        autoRecordIncoming = this[k.AUTO_RECORD_INCOMING] ?: true,
        autoRecordOutgoing = this[k.AUTO_RECORD_OUTGOING] ?: true,
        recordingFilenamePattern = (this[k.RECORDING_FILENAME_PATTERN] ?: "NAME_DATE").takeIf { it in com.example.call.RecordingFilenamePattern.VALID_KEYS } ?: "NAME_DATE",
        autoSpeakerOnRecord = this[k.AUTO_SPEAKER_ON_RECORD] ?: true,
        autoCallRecordMode = this[k.AUTO_CALL_RECORD_MODE] ?: "OFF",
        autoRecordIncludeCsv = this[k.AUTO_RECORD_INCLUDE_CSV] ?: "",
        autoRecordExcludeCsv = this[k.AUTO_RECORD_EXCLUDE_CSV] ?: "",
        autoBackupIntervalDays = this[k.AUTO_BACKUP_INTERVAL_DAYS] ?: 0,
        lastAutoBackupMs = this[k.LAST_AUTO_BACKUP_MS] ?: 0L,
        announceDelaySec = (this[k.ANNOUNCE_DELAY_SEC] ?: 0).coerceIn(0, 5),
        announceRepeatIntervalSec = (this[k.ANNOUNCE_REPEAT_INTERVAL_SEC] ?: 3).coerceIn(2, 6),
        announcePrefix = this[k.ANNOUNCE_PREFIX] ?: "مكالمة واردة من",
        announceSpeechRate = (this[k.ANNOUNCE_SPEECH_RATE] ?: 1.0f).coerceIn(0.7f, 1.4f),
        announcePitch = (this[k.ANNOUNCE_PITCH] ?: 1.0f).coerceIn(0.8f, 1.3f),
        announceUnknownCallers = this[k.ANNOUNCE_UNKNOWN_CALLERS] ?: true,
        announceRespectSilent = this[k.ANNOUNCE_RESPECT_SILENT] ?: true,
        announceHeadsetOnly = this[k.ANNOUNCE_HEADSET_ONLY] ?: false,
        announceSpeakSimName = this[k.ANNOUNCE_SPEAK_SIM_NAME] ?: false,
        announceSpeakTagOrOrg = this[k.ANNOUNCE_SPEAK_TAG_OR_ORG] ?: false,
        announceNeverListCsv = this[k.ANNOUNCE_NEVER_LIST_CSV] ?: "",
        announceAlwaysVipListCsv = this[k.ANNOUNCE_ALWAYS_VIP_CSV] ?: "",
        recordingsRetentionDays = (this[k.RECORDINGS_RETENTION_DAYS] ?: 0).takeIf { it in setOf(0, 7, 30, 90) } ?: 0,
    )
}
