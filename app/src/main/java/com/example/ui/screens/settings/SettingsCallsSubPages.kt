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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewAgenda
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
                SettingsNavRow("الرد", subtitle = "نمط الرد، الشريط، الإسكات، القلب للكتم", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Green, showDividerAfter = true) {
                    onNavigate(SettingsRoute.ANSWERING)
                }
                SettingsNavRow("النغمة والاهتزاز", subtitle = "النغمة، الاهتزاز، الوميض، اسم المتصل", icon = Icons.Default.NotificationsActive, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true) {
                    onNavigate(SettingsRoute.RINGTONE_VIBRATION)
                }
                SettingsNavRow("شاشة المكالمة", subtitle = "الصورة، الأزرار، الملخص، الشاشة عند الأذن", icon = Icons.Default.Smartphone, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true) {
                    onNavigate(SettingsRoute.CALL_SCREEN)
                }
                SettingsNavRow("الأخيرة والاتصال", subtitle = "أسماء المتصلين، التذكيرات، السحب، علامة البدء", icon = Icons.Default.History, iconColor = SettingsBadgeColors.Teal, showDividerAfter = true) {
                    onNavigate(SettingsRoute.RECENTS_CALLING)
                }
                SettingsNavRow("لوحة الأرقام", subtitle = "النغمات، اهتزاز الأزرار، زر الاتصال", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true) {
                    onNavigate(SettingsRoute.KEYPAD)
                }
                SettingsNavRow("الأدوات وشرائح SIM", subtitle = "التسجيل، الاتصال السريع، الردود، شرائح SIM", icon = Icons.Default.Build, iconColor = SettingsBadgeColors.Slate, showDividerAfter = false) {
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
                    icon = Icons.Default.TouchApp,
                    iconColor = SettingsBadgeColors.Indigo,
                    showDividerAfter = true,
                    onClick = onOpenAnswerStyle,
                )
                SettingsDropdownItem(
                    title = "شريط الرد",
                    icon = Icons.Default.Swipe,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.answerBarSize,
                    options = listOf("NORMAL" to "عادي", "LARGE" to "كبير"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(answerBarSize = v) } },
                )
                SettingsToggleItem("مقبض الرد الأخضر", icon = Icons.Default.Swipe, iconColor = SettingsBadgeColors.Green, checked = settings.answerGreenHandle, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerGreenHandle = v) }
                }
                SettingsToggleItem("نمط هواوي: أزرار سماعة", icon = Icons.Default.Swipe, iconColor = SettingsBadgeColors.Red, checked = settings.answerHuaweiStyle, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerHuaweiStyle = v) }
                }
                SettingsToggleItem("مسار منقط للحلقة", icon = Icons.Default.Swipe, iconColor = SettingsBadgeColors.Red, checked = settings.answerDottedRingTrack, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerDottedRingTrack = v) }
                }
                SettingsToggleItem("مقبض الرد الذهبي", icon = Icons.Default.Swipe, iconColor = SettingsBadgeColors.Amber, checked = settings.answerGoldHandle, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerGoldHandle = v) }
                }
                SettingsToggleItem("يجب أن تصل الدائرة إلى الزر", "نمط سحب الدائرة: لا يتم الرد أو الرفض إلا عندما تصل الدائرة إلى الزر الأخضر أو الأحمر", icon = Icons.Default.Swipe, iconColor = SettingsBadgeColors.Indigo, checked = settings.answerCircleMustReachBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerCircleMustReachBtn = v) }
                }
                SettingsToggleItem("سحب أطول للدائرة", "اسحب الدائرة مسافة أطول للرد أو الرفض", icon = Icons.Default.Swipe, iconColor = SettingsBadgeColors.Indigo, checked = settings.answerLongerCircleDrag, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerLongerCircleDrag = v) }
                }
                SettingsToggleItem("زر الإسكات", icon = Icons.Default.NotificationsOff, iconColor = SettingsBadgeColors.Indigo, checked = settings.answerShowSilenceBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerShowSilenceBtn = v) }
                }
                SettingsToggleItem("إخفاء زر الرسالة في المكالمات", icon = Icons.Default.Message, iconColor = SettingsBadgeColors.Slate, checked = settings.answerHideMsgBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerHideMsgBtn = v) }
                }
                SettingsToggleItem("اقلب للكتم", icon = Icons.Default.ScreenRotation, iconColor = SettingsBadgeColors.Indigo, checked = settings.flipToSilence, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(flipToSilence = v) }
                }
                SettingsToggleItem("وضع الجيب", "أثناء رنين المكالمة تُتجاهل اللمسات على شاشة المكالمة حين يكون الهاتف في جيب أو حقيبة", icon = Icons.Default.Sensors, iconColor = SettingsBadgeColors.Indigo, checked = settings.pocketModeEnabled, showDividerAfter = false) { v ->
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
            title = { Text("نغمة الرنين") },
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
                SettingsToggleItem("اهتزاز قوي", icon = Icons.Default.Vibration, iconColor = SettingsBadgeColors.Amber, checked = settings.strongRingVibration, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(strongRingVibration = v) }
                    if (v) SystemSettingsHelper.vibrateStrongRingPulse(context)
                }
                SettingsToggleItem("اهتزاز عند الرد", icon = Icons.Default.Vibration, iconColor = SettingsBadgeColors.Amber, checked = settings.connectVibrate, showDividerAfter = true) { v ->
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
                SettingsToggleItem("وميض عند الرنين", icon = Icons.Default.FlashOn, iconColor = SettingsBadgeColors.Amber, checked = settings.flashAlertEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(flashAlertEnabled = v) }
                }
                SettingsToggleItem("حركة المكالمة الواردة", "يتوهج زر الرد ويلمع شريط السحب أثناء رنين المكالمة", icon = Icons.Default.AutoAwesome, iconColor = SettingsBadgeColors.Green, checked = settings.incomingCallAnimation, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(incomingCallAnimation = v) }
                }
                SettingsToggleItem("نطق اسم المتصل", icon = Icons.Default.RecordVoiceOver, iconColor = SettingsBadgeColors.Amber, checked = settings.announceCallerEnabled, showDividerAfter = false) { v ->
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
    onOpenAnswerStyle: () -> Unit = {},
    onOpenQuickReject: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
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
                SettingsNavRow(
                    title = "طريقة الرد على المكالمات",
                    subtitle = "اختر من بين 11 طريقة للرد والرفض",
                    valueText = settings.answerStyle.labelAr,
                    icon = Icons.Default.TouchApp,
                    iconColor = SettingsBadgeColors.Green,
                    showDividerAfter = true,
                    onClick = onOpenAnswerStyle,
                )
                SettingsNavRow(
                    title = "ردود الرفض السريعة الجاهزة",
                    subtitle = "رسائل معدّة مسبقاً تُرسل عند رفض المكالمة",
                    icon = Icons.Default.Message,
                    iconColor = SettingsBadgeColors.Blue,
                    showDividerAfter = false,
                    onClick = onOpenQuickReject,
                )
            }
        }
        item {
            CallBackgroundSettingsCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onShowMessage = onShowMessage,
            )
        }
        item {
            SettingsGroupedCard {
                SettingsDropdownItem(
                    title = "حجم صورة المتصل",
                    icon = Icons.Default.AccountCircle,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.inCallPhotoSize,
                    options = listOf("NORMAL" to "عادي", "LARGE" to "كبير", "XLARGE" to "كبير جدًا"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(inCallPhotoSize = v) } },
                )
                SettingsToggleItem("حافة زجاجية لأزرار المكالمة", icon = Icons.Default.AutoAwesome, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallGlassBorder, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallGlassBorder = v) }
                }
                SettingsToggleItem("زر إنهاء المكالمة ضمن صف الأزرار", icon = Icons.Default.CallEnd, iconColor = SettingsBadgeColors.Red, checked = settings.inCallEndInButtonRow, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallEndInButtonRow = v) }
                }
                SettingsToggleItem("إخفاء زر جهات الاتصال", icon = Icons.Default.People, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallHideContactsBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallHideContactsBtn = v) }
                }
                SettingsToggleItem("إعادة ترتيب أزرار شاشة المكالمة", icon = Icons.Default.SwapVert, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallReorderButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallReorderButtons = v) }
                }
                SettingsNavRow("ترتيب الأزرار", subtitle = "انقل كل زر للأعلى أو للأسفل وتحقق من المعاينة.", icon = Icons.Default.SwapVert, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true, onClick = onOpenButtonOrder)
                SettingsToggleItem("إظهار أزرار التنقل أثناء المكالمات", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallShowNavButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallShowNavButtons = v) }
                }
                SettingsToggleItem("فقاعة المكالمة فوق التطبيقات", "فقاعة تسحبها إلى أي مكان تعيدك إلى المكالمة، مع مكبر الصوت والكتم وإنهاء المكالمة", icon = Icons.Default.PictureInPictureAlt, iconColor = SettingsBadgeColors.Green, checked = settings.inCallBubbleEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallBubbleEnabled = v) }
                    if (v && !hasOverlayPerm) onRequestOverlayPerm()
                }
                SettingsToggleItem("إطفاء الشاشة عند الأذن", "استخدام مستشعر القرب أثناء المكالمات", icon = Icons.Default.Sensors, iconColor = SettingsBadgeColors.Teal, checked = settings.inCallProximityScreenOff, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallProximityScreenOff = v) }
                }
                SettingsToggleItem("إبقاء الهاتف عموديًا", "لن تدور الشاشة عند إمالة الهاتف", icon = Icons.Default.ScreenLockPortrait, iconColor = SettingsBadgeColors.Teal, checked = settings.inCallPortraitLock, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallPortraitLock = v) }
                }
                SettingsDropdownItem(
                    title = "موضع أزرار المكالمة",
                    subtitle = "تحريك أزرار المكالمة أقرب إلى الحافة السفلية",
                    icon = Icons.Default.ArrowDownward,
                    iconColor = SettingsBadgeColors.Amber,
                    selectedValue = settings.inCallButtonsPosition,
                    options = listOf("DEFAULT" to "افتراضي", "LOWER" to "أسفل", "BOTTOM" to "الأسفل"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(inCallButtonsPosition = v) } },
                )
                SettingsToggleItem("إظهار الرقم تحت الاسم", "في شاشة المكالمة يظهر رقم جهة الاتصال المحفوظة تحت الاسم", icon = Icons.Default.MoreHoriz, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallShowNumberUnderName, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallShowNumberUnderName = v) }
                }
                SettingsToggleItem("ملخص المكالمة", "بعد المكالمة: مدتها مع زرّي معاودة الاتصال والرسالة", icon = Icons.Default.Receipt, iconColor = SettingsBadgeColors.Indigo, checked = settings.showPostCallSummary, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(showPostCallSummary = v) }
                }
                SettingsDropdownItem(
                    title = "بقاء شاشة انتهاء المكالمة",
                    subtitle = "المدة التي تبقى فيها شاشة «مشغول» / «انتهت المكالمة» قبل أن تُغلق",
                    icon = Icons.Default.Receipt,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.inCallEndScreenDurationSec,
                    options = listOf(1 to "ثانية واحدة (افتراضي)", 3 to "3 ثوانٍ", 5 to "5 ثوانٍ", -1 to "حتى ألمس الشاشة"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(inCallEndScreenDurationSec = v) } },
                )
                SettingsToggleItem("زرا «معاودة الاتصال» و«إغلاق» بعد المكالمة", icon = Icons.Default.Receipt, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallPostCallButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallPostCallButtons = v) }
                }
                SettingsToggleItem("إخفاء الصورة الرمزية فوق الصورة", "عندما تملأ صورة شاشة الاتصال، لا تُرسم الصورة الدائرية فوقها", icon = Icons.Default.Receipt, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallHideAvatarOverPhoto, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallHideAvatarOverPhoto = v) }
                }
                SettingsToggleItem("شريط داكن أسفل الأزرار", "يعتّم الصورة خلف أزرار الاتصال لتبقى مقروءة", icon = Icons.Default.ViewAgenda, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallDarkScrimBehindButtons, showDividerAfter = false) { v ->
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
