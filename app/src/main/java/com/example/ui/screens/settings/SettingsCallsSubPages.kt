package com.example.ui.screens.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.HideSource
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.model.AppSettings
import com.example.util.SystemSettingsHelper

@Composable
internal fun CallsHubPage(
    onBack: () -> Unit,
    onNavigate: (SettingsRoute) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "المكالمات", showBack = true, onBack = onBack) }
        item {
            SettingsGroupedCard {
                SettingsNavRow("الرد", subtitle = "نمط الرد، الأزرار، القلب للكتم، وضع الجيب", icon = Icons.Default.Call, iconColor = SettingsBadgeColors.Green, showDividerAfter = true) {
                    onNavigate(SettingsRoute.ANSWERING)
                }
                SettingsNavRow("النغمة والاهتزاز", subtitle = "النغمة، الاهتزاز القوي، الوميض، نطق الاسم", icon = Icons.Default.NotificationsActive, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true) {
                    onNavigate(SettingsRoute.RINGTONE_VIBRATION)
                }
                SettingsNavRow("شاشة المكالمة", subtitle = "صورة المتصل، ترتيب الأزرار، الفقاعة العائمة", icon = Icons.Default.PhoneInTalk, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true) {
                    onNavigate(SettingsRoute.CALL_SCREEN)
                }
                SettingsNavRow("الأخيرة والاتصال", subtitle = "عرض السجل، التجميع، التأكيد، التذكيرات", icon = Icons.Default.History, iconColor = SettingsBadgeColors.Blue, showDividerAfter = true) {
                    onNavigate(SettingsRoute.RECENTS_CALLING)
                }
                SettingsNavRow("لوحة الأرقام", subtitle = "اللصق، النغمات، الاهتزاز، زر الاتصال", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Teal, showDividerAfter = true) {
                    onNavigate(SettingsRoute.KEYPAD)
                }
                SettingsNavRow("الأدوات وشرائح SIM", subtitle = "التسجيل، المكالمة الوهمية، الرسائل، الشرائح", icon = Icons.Default.SimCard, iconColor = SettingsBadgeColors.Slate, showDividerAfter = false) {
                    onNavigate(SettingsRoute.TOOLS_SIMS)
                }
            }
        }
    }
}

@Composable
internal fun AnsweringPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenAnswerStyle: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "الرد", showBack = true, onBack = onBack) }
        item {
            SettingsGroupedCard {
                SettingsNavRow(
                    title = "نمط الرد",
                    valueText = settings.answerStyle.labelAr,
                    icon = Icons.Default.Swipe,
                    iconColor = SettingsBadgeColors.Green,
                    showDividerAfter = true,
                    onClick = onOpenAnswerStyle,
                )
                SettingsDropdownItem(
                    title = "شريط الرد",
                    icon = Icons.Default.LinearScale,
                    iconColor = SettingsBadgeColors.Blue,
                    selectedValue = settings.answerBarSize,
                    options = listOf("NORMAL" to "عادي", "LARGE" to "كبير"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(answerBarSize = v) } },
                )
                SettingsToggleItem("مقبض الرد الأخضر", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Emerald, checked = settings.answerGreenHandle, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerGreenHandle = v) }
                }
                SettingsToggleItem("نمط هواوي: أزرار سماعة", "أيقونات سماعة داخل أزرار الرد والرفض.", icon = Icons.Default.Call, iconColor = SettingsBadgeColors.Teal, checked = settings.answerHuaweiStyle, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerHuaweiStyle = v) }
                }
                SettingsToggleItem("مسار منقط للحلقة", icon = Icons.Default.RadioButtonUnchecked, iconColor = SettingsBadgeColors.Indigo, checked = settings.answerDottedRingTrack, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerDottedRingTrack = v) }
                }
                SettingsToggleItem("مقبض الرد الذهبي", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Amber, checked = settings.answerGoldHandle, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerGoldHandle = v) }
                }
                SettingsToggleItem("يجب أن تصل الدائرة إلى الزر", "منع الرد غير المقصود عند السحب الجزئي.", icon = Icons.Default.Swipe, iconColor = SettingsBadgeColors.Purple, checked = settings.answerCircleMustReachBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerCircleMustReachBtn = v) }
                }
                SettingsToggleItem("سحب أطول للدائرة", icon = Icons.Default.LinearScale, iconColor = SettingsBadgeColors.Orange, checked = settings.answerLongerCircleDrag, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerLongerCircleDrag = v) }
                }
                SettingsToggleItem("زر الإسكات", "إظهار زر كتم الرنين أثناء المكالمة الواردة.", icon = Icons.Default.VolumeOff, iconColor = SettingsBadgeColors.Slate, checked = settings.answerShowSilenceBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerShowSilenceBtn = v) }
                }
                SettingsToggleItem("إخفاء زر الرسالة في المكالمات", icon = Icons.Default.Message, iconColor = SettingsBadgeColors.Red, checked = settings.answerHideMsgBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerHideMsgBtn = v) }
                }
                SettingsToggleItem("اقلب للكتم", "اقلب الهاتف على وجهه لإسكات الرنين.", icon = Icons.Default.ScreenRotation, iconColor = SettingsBadgeColors.Indigo, checked = settings.flipToSilence, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(flipToSilence = v) }
                }
                SettingsToggleItem("وضع الجيب", "حماية الشاشة من اللمس غير المقصود داخل الجيب.", icon = Icons.Default.HideSource, iconColor = SettingsBadgeColors.Teal, checked = settings.pocketModeEnabled, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(pocketModeEnabled = v) }
                }
            }
        }
    }
}

@Composable
internal fun RingtoneVibrationPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTestFlash: () -> Unit,
    onTestTts: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var showWriteSettingsDialog by remember { mutableStateOf(false) }
    val currentTitle = remember(settings.customRingtoneUri) {
        SystemSettingsHelper.getRingtoneTitle(context, settings.customRingtoneUri)
    }

    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri != null) {
                onUpdateSettings { it.copy(customRingtoneUri = uri.toString()) }
                val applied = SystemSettingsHelper.setSystemRingtone(context, uri)
                onShowMessage(if (applied) "تم تحديث نغمة الرنين بنجاح" else "تم حفظ النغمة داخل التطبيق")
            }
        }
    }

    fun openRingtonePicker() {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "اختر نغمة الرنين")
            val existing = settings.customRingtoneUri.takeIf { it.isNotBlank() }?.let { runCatching { it.toUri() }.getOrNull() }
                ?: runCatching { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE) }.getOrNull()
            if (existing != null) putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
        }
        runCatching { ringtonePicker.launch(intent) }
            .onFailure { onShowMessage("تعذر فتح منتقي النغمات على هذا الجهاز") }
    }

    if (showWriteSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showWriteSettingsDialog = false },
            title = { Text("السماح بتغيير نغمة الرنين") },
            text = { Text("لتغيير نغمة الهاتف، اسمح لـ الهاتف بتعديل إعدادات النظام في الشاشة التالية.") },
            confirmButton = {
                TextButton(onClick = {
                    showWriteSettingsDialog = false
                    SystemSettingsHelper.openWriteSettings(context)
                }) { Text("فتح الإعدادات") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showWriteSettingsDialog = false }) { Text("إلغاء") }
                    TextButton(onClick = {
                        showWriteSettingsDialog = false
                        openRingtonePicker()
                    }) { Text("للتطبيق فقط") }
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "النغمة والاهتزاز", showBack = true, onBack = onBack) }
        item {
            SettingsGroupedCard {
                if (!settings.hideVibrationTip) {
                    SettingsTipCard(
                        title = "نصيحة: اهتزاز رنين أقوى",
                        body = "فعّل الاهتزاز القوي أدناه لتشعر بالمكالمة الواردة أكثر.",
                        onDismiss = { onUpdateSettings { it.copy(hideVibrationTip = true) } },
                    )
                }
                SettingsToggleItem("اهتزاز قوي", "نبضات اهتزاز أقوى عند رنين المكالمة الواردة.", icon = Icons.Default.Vibration, iconColor = SettingsBadgeColors.Amber, checked = settings.strongRingVibration, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(strongRingVibration = v) }
                    if (v) SystemSettingsHelper.vibrateStrongRingPulse(context)
                }
                SettingsToggleItem("اهتزاز عند الرد", "نبضة خفيفة عند بدء الاتصال الفعلي.", icon = Icons.Default.Vibration, iconColor = SettingsBadgeColors.Amber, checked = settings.connectVibrate, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(connectVibrate = v) }
                }
                SettingsNavRow(
                    title = "نغمة الرنين",
                    subtitle = "يمكن لكل جهة اتصال نغمتها الخاصة، من بطاقتها.",
                    valueText = currentTitle,
                    icon = Icons.Default.MusicNote,
                    iconColor = SettingsBadgeColors.Red,
                    showDividerAfter = true,
                    onClick = {
                        if (!SystemSettingsHelper.canWriteSystemSettings(context)) {
                            showWriteSettingsDialog = true
                        } else {
                            openRingtonePicker()
                        }
                    },
                )
                SettingsToggleItem("وميض عند الرنين", "ومض فلاش الكاميرا مع المكالمة الواردة.", icon = Icons.Default.FlashOn, iconColor = SettingsBadgeColors.Amber, checked = settings.flashAlertEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(flashAlertEnabled = v) }
                }
                SettingsToggleItem("حركة المكالمة الواردة", "يتوهج زر الرد ويلمع شريط السحب أثناء رنين المكالمة", icon = Icons.Default.Animation, iconColor = SettingsBadgeColors.Green, checked = settings.incomingCallAnimation, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(incomingCallAnimation = v) }
                }
                SettingsToggleItem("نطق اسم المتصل", "قراءة اسم أو رقم المتصل بصوت مسموع.", icon = Icons.Default.RecordVoiceOver, iconColor = SettingsBadgeColors.Amber, checked = settings.announceCallerEnabled, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(announceCallerEnabled = v) }
                }
            }
        }
        item {
            SettingsGroupedCard {
                SettingsNavRow("تجربة وميض الفلاش", icon = Icons.Default.FlashOn, iconColor = SettingsBadgeColors.Orange, showDividerAfter = true, onClick = onTestFlash)
                SettingsNavRow("تجربة نطق اسم المتصل", icon = Icons.Default.RecordVoiceOver, iconColor = SettingsBadgeColors.Emerald, showDividerAfter = false, onClick = onTestTts)
            }
        }
    }
}

@Composable
internal fun CallScreenSettingsPage(
    settings: AppSettings,
    cornerDp: Dp,
    hasOverlayPerm: Boolean,
    isFloatingShowing: Boolean,
    onShowFloating: () -> Unit,
    onHideFloating: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
    onOpenCallPreview: () -> Unit,
    onOpenButtonOrder: () -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    var showAdvanced by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "شاشة المكالمة", showBack = true, onBack = onBack) }
        item {
            SettingsGroupedCard {
                SettingsDropdownItem(
                    title = "حجم صورة المتصل",
                    icon = Icons.Default.Person,
                    iconColor = SettingsBadgeColors.Blue,
                    selectedValue = settings.inCallPhotoSize,
                    options = listOf("NORMAL" to "عادي", "LARGE" to "كبير", "XLARGE" to "كبير جداً"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(inCallPhotoSize = v) } },
                )
                SettingsToggleItem("حافة زجاجية لأزرار المكالمة", icon = Icons.Default.Layers, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallGlassBorder, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallGlassBorder = v) }
                }
                SettingsToggleItem("زر إنهاء المكالمة ضمن صف الأزرار", icon = Icons.Default.CallEnd, iconColor = SettingsBadgeColors.Red, checked = settings.inCallEndInButtonRow, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallEndInButtonRow = v) }
                }
                SettingsToggleItem("إخفاء زر جهات الاتصال", icon = Icons.Default.People, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallHideContactsBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallHideContactsBtn = v) }
                }
                SettingsToggleItem("إعادة ترتيب أزرار شاشة المكالمة", icon = Icons.Default.FormatListBulleted, iconColor = SettingsBadgeColors.Purple, checked = settings.inCallReorderButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallReorderButtons = v) }
                }
                SettingsNavRow("ترتيب الأزرار", subtitle = "تخصيص موضع كل زر داخل شاشة المكالمة.", icon = Icons.Default.ViewAgenda, iconColor = SettingsBadgeColors.Teal, showDividerAfter = true, onClick = onOpenButtonOrder)
                SettingsToggleItem("إظهار أزرار التنقل أثناء المكالمات", icon = Icons.Default.Navigation, iconColor = SettingsBadgeColors.Blue, checked = settings.inCallShowNavButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallShowNavButtons = v) }
                }
                SettingsToggleItem("فقاعة المكالمة فوق التطبيقات", "عرض مؤقت وأزرار سريعة عند مغادرة شاشة المكالمة.", icon = Icons.Default.PictureInPictureAlt, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallBubbleEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallBubbleEnabled = v) }
                    if (v && !hasOverlayPerm) onRequestOverlayPerm()
                }
                SettingsToggleItem("إطفاء الشاشة عند الأذن", icon = Icons.Default.Visibility, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallProximityScreenOff, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallProximityScreenOff = v) }
                }
                SettingsToggleItem("إبقاء الهاتف عمودياً", "منع تدوير شاشة المكالمة تلقائياً.", icon = Icons.Default.ScreenLockPortrait, iconColor = SettingsBadgeColors.Emerald, checked = settings.inCallPortraitLock, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallPortraitLock = v) }
                }
                SettingsDropdownItem(
                    title = "موضع أزرار المكالمة",
                    icon = Icons.Default.ViewAgenda,
                    iconColor = SettingsBadgeColors.Orange,
                    selectedValue = settings.inCallButtonsPosition,
                    options = listOf("DEFAULT" to "افتراضي", "LOWER" to "أسفل", "BOTTOM" to "الأسفل"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(inCallButtonsPosition = v) } },
                )
                SettingsToggleItem("إظهار الرقم تحت الاسم", icon = Icons.Default.Badge, iconColor = SettingsBadgeColors.Blue, checked = settings.inCallShowNumberUnderName, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallShowNumberUnderName = v) }
                }
                SettingsToggleItem("ملخص المكالمة", "عرض بطاقة ملخص سريعة بعد انتهاء المكالمة.", icon = Icons.Default.Summarize, iconColor = SettingsBadgeColors.Green, checked = settings.showPostCallSummary, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(showPostCallSummary = v) }
                }
                SettingsDropdownItem(
                    title = "بقاء شاشة انتهاء المكالمة",
                    icon = Icons.Default.Timer,
                    iconColor = SettingsBadgeColors.Amber,
                    selectedValue = settings.inCallEndScreenDurationSec,
                    options = listOf(1 to "ثانية واحدة", 3 to "3 ثوانٍ", 5 to "5 ثوانٍ", -1 to "حتى ألمس الشاشة"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(inCallEndScreenDurationSec = v) } },
                )
                SettingsToggleItem("زرا «معاودة الاتصال» و«إغلاق» بعد المكالمة", icon = Icons.Default.PhoneCallback, iconColor = SettingsBadgeColors.Teal, checked = settings.inCallPostCallButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallPostCallButtons = v) }
                }
                SettingsToggleItem("إخفاء الصورة الرمزية فوق الصورة", icon = Icons.Default.HideSource, iconColor = SettingsBadgeColors.Purple, checked = settings.inCallHideAvatarOverPhoto, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallHideAvatarOverPhoto = v) }
                }
                SettingsToggleItem("شريط داكن أسفل الأزرار", "لتحسين وضوح الأزرار فوق الصور الفاتحة.", icon = Icons.Default.Layers, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallDarkScrimBehindButtons, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(inCallDarkScrimBehindButtons = v) }
                }
            }
        }
        item {
            SettingsGroupedCard {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { showAdvanced = !showAdvanced }.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("خيارات متقدمة (الألوان والأحجام والخصوصية)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
            }
            AnimatedVisibility(visible = showAdvanced) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    SettingsInCallCustomizerCard(
                        settings = settings,
                        cornerDp = cornerDp,
                        expanded = true,
                        onExpandedChange = {},
                        hasOverlayPerm = hasOverlayPerm,
                        isFloatingShowing = isFloatingShowing,
                        onShowFloating = onShowFloating,
                        onHideFloating = onHideFloating,
                        onRequestOverlayPerm = onRequestOverlayPerm,
                        onUpdateSettings = onUpdateSettings,
                        onOpenCallPreview = onOpenCallPreview,
                    )
                }
            }
        }
    }
}
