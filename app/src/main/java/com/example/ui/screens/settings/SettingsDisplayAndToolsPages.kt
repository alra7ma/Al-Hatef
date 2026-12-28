package com.example.ui.screens.settings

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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.PhoneForwarded
import androidx.compose.material.icons.filled.PhoneMissed
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.system.SmsDeliverReceiver
import com.example.system.TabShortcutHelper
import com.example.util.SystemSettingsHelper

@Composable
internal fun RecentsAndCallingPage(
    settings: AppSettings,
    cornerDp: Dp,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    var showSwipeMore by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "الأخيرة والاتصال", showBack = true, onBack = onBack) }
        item {
            SettingsGroupedCard {
                SettingsDropdownItem(
                    title = "عند الضغط على جهة اتصال في السجل",
                    subtitle = "اختر بين عرض التفاصيل أو الاتصال المباشر فوراً",
                    icon = Icons.Default.TouchApp,
                    iconColor = SettingsBadgeColors.Green,
                    selectedValue = settings.recentsTapAction,
                    options = listOf("DETAILS" to "عرض التفاصيل", "CALL" to "الاتصال المباشر"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(recentsTapAction = v) } },
                )
                SettingsDropdownItem(
                    title = "عند الضغط على جهة اتصال في الأسماء",
                    subtitle = "اختر بين عرض جهة الاتصال أو الاتصال المباشر فوراً",
                    icon = Icons.Default.People,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.contactsTapAction,
                    options = listOf("DETAILS" to "عرض جهة الاتصال", "CALL" to "الاتصال المباشر"),
                    showDividerAfter = false,
                    onSelect = { v -> onUpdateSettings { it.copy(contactsTapAction = v) } },
                )
            }
        }
        item {
            SettingsGroupedCard {
                SettingsToggleItem("أسماء الشبكة في الأخيرة", icon = Icons.Default.Badge, iconColor = SettingsBadgeColors.Indigo, checked = settings.recentsShowCarrierName, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(recentsShowCarrierName = v) }
                }
                SettingsToggleItem("الاسم الأخير أولاً في الأحدث", icon = Icons.Default.Badge, iconColor = SettingsBadgeColors.Indigo, checked = settings.recentsLastNameFirst, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(recentsLastNameFirst = v) }
                }
                SettingsToggleItem("عدد المكالمات بجانب الاسم", icon = Icons.Default.Badge, iconColor = SettingsBadgeColors.Indigo, checked = settings.recentsShowCallCount, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(recentsShowCallCount = v) }
                }
                SettingsToggleItem("مدة المكالمة في السجل", icon = Icons.Default.Badge, iconColor = SettingsBadgeColors.Indigo, checked = settings.recentsShowDuration, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(recentsShowDuration = v) }
                }
                SettingsToggleItem("الوقت في المكالمات الأقدم", icon = Icons.Default.Badge, iconColor = SettingsBadgeColors.Indigo, checked = settings.recentsShowTimeForOlder, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(recentsShowTimeForOlder = v) }
                }
                SettingsToggleItem("أسماء أخف في السجل", icon = Icons.Default.Badge, iconColor = SettingsBadgeColors.Indigo, checked = settings.recentsLighterNames, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(recentsLighterNames = v) }
                }
                SettingsToggleItem("رقم الشريحة في السجل", icon = Icons.Default.Badge, iconColor = SettingsBadgeColors.Indigo, checked = settings.recentsShowSimBadge, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(recentsShowSimBadge = v) }
                }
                SettingsToggleItem("التأكيد قبل الاتصال", "يسأل أولاً حتى لا تجري لمسة عابرة اتصالاً", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Amber, checked = settings.confirmBeforeCall, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(confirmBeforeCall = v) }
                }
                SettingsToggleItem("تذكير بالمكالمات الفائتة", "إذا لم تعاود الاتصال خلال 60 دقيقة، يذكّرك الهاتف مرة واحدة", icon = Icons.Default.NotificationsActive, iconColor = SettingsBadgeColors.Amber, checked = settings.missedCallReminder60Min, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(missedCallReminder60Min = v) }
                }
                SettingsToggleItem("تأكيد الحذف بالسحب", "السؤال قبل أن يحذف السحب مكالمة من الأخيرة", icon = Icons.Default.DeleteSweep, iconColor = SettingsBadgeColors.Red, checked = settings.confirmSwipeDelete, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(confirmSwipeDelete = v) }
                }
                SettingsToggleItem("اسحب المكالمة لمعاودة الاتصال", icon = Icons.Default.Call, iconColor = SettingsBadgeColors.Green, checked = settings.swipeCallBackEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(swipeCallBackEnabled = v) }
                }
                SettingsDropdownItem(
                    title = "فتح الهاتف على",
                    subtitle = "علامة التبويب التي يعرضها الهاتف عند فتحه",
                    icon = Icons.Default.Dialpad,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.startTab,
                    options = AppTab.entries.filter { it != AppTab.SETTINGS }.map { it to it.labelAr },
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(startTab = v) } },
                )
                SettingsToggleItem("تجميع المكالمات حسب الشخص", "صف واحد لكل شخص عبر الأيام، الأحدث أولاً", icon = Icons.Default.People, iconColor = SettingsBadgeColors.Teal, checked = settings.groupCallsByPerson, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(groupCallsByPerson = v) }
                }
            }
        }
        item {
            SettingsGroupedCard {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { showSwipeMore = !showSwipeMore }.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("إجراءات السحب المخصصة ووضع الصلاة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(if (showSwipeMore) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
            }
            AnimatedVisibility(visible = showSwipeMore) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    SettingsSwipeCard(settings = settings, cornerDp = cornerDp, expanded = true, onExpandedChange = {}, onUpdateSettings = onUpdateSettings)
                }
            }
        }
    }
}

@Composable
internal fun KeypadSettingsPage(
    settings: AppSettings,
    cornerDp: Dp,
    hasOverlayPerm: Boolean,
    isFloatingShowing: Boolean,
    onShowFloating: () -> Unit,
    onHideFloating: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    var showAdvanced by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "لوحة الأرقام", showBack = true, onBack = onBack) }
        item {
            SettingsGroupedCard {
                SettingsToggleItem("زر اللصق في لوحة المفاتيح", "يُظهر «لصق» في لوحة المفاتيح الفارغة عندما تنسخ شيئًا", icon = Icons.Default.ContentPaste, iconColor = SettingsBadgeColors.Indigo, checked = settings.keypadShowPasteButton, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(keypadShowPasteButton = v) }
                }
                SettingsToggleItem("نغمات لوحة المفاتيح", icon = Icons.Default.MusicNote, iconColor = SettingsBadgeColors.Red, checked = settings.keypadSound, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(keypadSound = v) }
                }
                SettingsToggleItem("نغمات أثناء المكالمة", "نقرة لكل زر في لوحة الأرقام أثناء المكالمة", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Red, checked = settings.inCallDialpadTones, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallDialpadTones = v) }
                }
                SettingsToggleItem("اهتزاز الأزرار", "يهتز عند كل ضغطة حتى لو كان اهتزاز اللمس في الهاتف مغلقًا", icon = Icons.Default.Vibration, iconColor = SettingsBadgeColors.Red, checked = settings.keypadForceVibrate || settings.keypadVibrate, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(keypadForceVibrate = v, keypadVibrate = v) }
                }
                SettingsDropdownItem(
                    title = "زر الاتصال",
                    subtitle = "المس أو اسحب لإجراء مكالمة",
                    icon = Icons.Default.TouchApp,
                    iconColor = SettingsBadgeColors.Green,
                    selectedValue = settings.keypadCallButtonMode,
                    options = listOf("TAP" to "لمس", "SWIPE" to "سحب"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(keypadCallButtonMode = v) } },
                )
                SettingsDropdownItem(
                    title = "قوة الاهتزاز",
                    subtitle = "للاهتزاز أعلاه",
                    icon = Icons.Default.Vibration,
                    iconColor = SettingsBadgeColors.Red,
                    selectedValue = settings.keypadVibrationStrength,
                    options = listOf(0 to "خفيف", 1 to "متوسط", 2 to "قوي"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(keypadVibrationStrength = v) } },
                )
                SettingsToggleItem("زر لوحة المفاتيح في الأخيرة", "زر لوحة أرقام فوق قائمة المكالمات يفتح لوحة المفاتيح", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Green, checked = settings.recentsShowKeypadFab, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(recentsShowKeypadFab = v) }
                }
                SettingsToggleItem("إبقاء لوحة الأرقام مفتوحة في الأخيرة", "تبقى لوحة الأرقام أسفل قائمة المكالمات كما كانت في تطبيق الهاتف. السهم يطويها.", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Teal, checked = settings.recentsKeepKeypadOpen, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(recentsKeepKeypadOpen = v) }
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
                    Text("تخصيص الأحجام والشكل والأحرف T9", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
            }
            AnimatedVisibility(visible = showAdvanced) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    SettingsKeypadCustomizerCard(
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
                    )
                }
            }
        }
    }
}

@Composable
internal fun ToolsAndSimsPage(
    settings: AppSettings,
    cornerDp: Dp,
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean,
    onRequestDialerRole: () -> Unit,
    onRequestSmsRole: () -> Unit,
    onOpenQuickReject: () -> Unit,
    onOpenFakeCall: () -> Unit,
    onOpenSpeedDial: () -> Unit,
    onOpenCallRecordings: () -> Unit,
    onClearCallLogs: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val context = LocalContext.current
    var showSimDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showSimAdvanced by remember { mutableStateOf(false) }

    if (showSimDialog) {
        var s1 by remember { mutableStateOf(settings.sim1Label) }
        var s2 by remember { mutableStateOf(settings.sim2Label) }
        AlertDialog(
            onDismissRequest = { showSimDialog = false },
            title = { Text("تسميات شرائح SIM") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = s1, onValueChange = { s1 = it }, label = { Text("اسم الشريحة 1") }, singleLine = true)
                    OutlinedTextField(value = s2, onValueChange = { s2 = it }, label = { Text("اسم الشريحة 2") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSettings { it.copy(sim1Label = s1.trim().ifBlank { "الشريحة 1" }, sim2Label = s2.trim().ifBlank { "الشريحة 2" }) }
                    showSimDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showSimDialog = false }) { Text("إلغاء") } },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("مسح سجل المكالمات") },
            text = { Text("هل أنت متأكد من حذف جميع سجلات المكالمات من الجهاز؟") },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearCallLogs()
                }) { Text("حذف الكل", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("إلغاء") } },
        )
    }

    val simOptions = listOf(0 to "مثل الهاتف: يسأل في كل مرة", 1 to settings.sim1Label.ifBlank { "الشريحة 1" }, 2 to settings.sim2Label.ifBlank { "الشريحة 2" })

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "الأدوات وشرائح SIM", showBack = true, onBack = onBack) }
        item {
            SettingsGroupedCard {
                SettingsNavRow("التسجيل عبر مكبر الصوت", subtitle = "تسجيل المكالمات عبر مكبر الصوت مجاناً وبلا حدود.", icon = Icons.Default.FiberManualRecord, iconColor = SettingsBadgeColors.Red, showDividerAfter = true, onClick = onOpenCallRecordings)
                SettingsNavRow("الاتصال السريع", icon = Icons.Default.FlashOn, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true, onClick = onOpenSpeedDial)
                SettingsNavRow("ردود الرفض السريعة", icon = Icons.Default.Message, iconColor = SettingsBadgeColors.Green, showDividerAfter = true, onClick = onOpenQuickReject)
                SettingsToggleItem("اختيار شريحة SIM للرسائل", "زر SIM بجوار إرسال على الهواتف ثنائية الشريحة. يُحفظ الاختيار لكل محادثة", icon = Icons.Default.SimCard, iconColor = SettingsBadgeColors.Teal, checked = settings.smsShowSimPickerPerMsg, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(smsShowSimPickerPerMsg = v) }
                }
                SettingsNavRow("إشعارات الرسائل", subtitle = "الصوت والنافذة المنبثقة وشاشة القفل للرسائل الجديدة. يفتح إعدادات الإشعارات في النظام", icon = Icons.Default.Notifications, iconColor = SettingsBadgeColors.Coral, showDividerAfter = true) {
                    SystemSettingsHelper.openNotificationChannelSettings(context, SmsDeliverReceiver.CHANNEL_ID)
                }
                SettingsToggleItem("إشعارات الرسائل بنمط الدردشة", icon = Icons.Default.ChatBubble, iconColor = SettingsBadgeColors.Green, checked = settings.smsChatBubbleNotifs, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(smsChatBubbleNotifs = v) }
                }
                SettingsNavRow("تطبيق الرسائل الافتراضي", subtitle = "اختر التطبيق الذي يستقبل رسائلك النصية ويرسلها. يفتح نافذة النظام", valueText = if (isDefaultSms) "مفعّل" else "غير مفعّل", icon = Icons.Default.ChatBubble, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true, onClick = onRequestSmsRole)
                SettingsNavRow("إضافة الرسائل إلى الشاشة الرئيسية", subtitle = "يضع اختصار الرسائل على شاشتك الرئيسية. سيطلب منك المشغّل التأكيد", icon = Icons.Default.ChatBubble, iconColor = SettingsBadgeColors.Green, showDividerAfter = true) {
                    val ok = TabShortcutHelper.pinTabShortcut(context, AppTab.MESSAGES)
                    onShowMessage(if (ok) "تم إرسال طلب إضافة الاختصار" else "تعذر إضافة الاختصار على هذا المشغل")
                }
                SettingsNavRow("مسح سجل المكالمات", icon = Icons.Default.DeleteSweep, iconColor = SettingsBadgeColors.Red, showDividerAfter = true) {
                    showClearDialog = true
                }
                SettingsNavRow("مكالمة وهمية", icon = Icons.Default.AccessTime, iconColor = SettingsBadgeColors.Purple, showDividerAfter = true, onClick = onOpenFakeCall)
                SettingsNavRow("تسميات SIM", valueText = "${settings.sim1Label} • ${settings.sim2Label}", icon = Icons.Default.Palette, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true) {
                    showSimDialog = true
                }
                SettingsDropdownItem(
                    title = "شريحة SIM الرئيسية",
                    icon = Icons.Default.SimCard,
                    iconColor = SettingsBadgeColors.Slate,
                    selectedValue = settings.defaultSim,
                    options = simOptions,
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(defaultSim = v) } },
                )
                SettingsToggleItem("زر اتصال لكل شريحة", "زرّا اتصال على لوحة المفاتيح، واحد لكل شريحة، بدل اختيار الشريحة", icon = Icons.Default.Call, iconColor = SettingsBadgeColors.Green, checked = settings.keypadDualSimCallButtons, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(keypadDualSimCallButtons = v) }
                }
            }
        }
        item {
            SettingsGroupedCard {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { showSimAdvanced = !showSimAdvanced }.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("إعدادات الشرائح والألوان والمحاذاة المتقدمة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(if (showSimAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
            }
            AnimatedVisibility(visible = showSimAdvanced) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    SettingsSimAndCallsCard(
                        settings = settings,
                        cornerDp = cornerDp,
                        isDefaultDialer = isDefaultDialer,
                        isDefaultSms = isDefaultSms,
                        expanded = true,
                        onExpandedChange = {},
                        onUpdateSettings = onUpdateSettings,
                        onRequestDialerRole = onRequestDialerRole,
                        onRequestSmsRole = onRequestSmsRole,
                    )
                }
            }
        }
    }
}

@Composable
internal fun OtherAppsCallsPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val context = LocalContext.current
    val hasWa = remember { SystemSettingsHelper.isPackageInstalled(context, "com.whatsapp") }
    val hasWaBiz = remember { SystemSettingsHelper.isPackageInstalled(context, "com.whatsapp.w4b") }
    val hasTg = remember { SystemSettingsHelper.isPackageInstalled(context, "org.telegram.messenger") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "مكالمات من تطبيقات أخرى", subtitle = "إظهار اختصارات الاتصال عبر التطبيقات المثبتة.", showBack = true, onBack = onBack) }
        item {
            SettingsGroupedCard {
                SettingsToggleItem("WhatsApp", if (hasWa) "مثبّت على الجهاز" else "غير مثبّت", icon = Icons.Default.Forum, iconColor = SettingsBadgeColors.Green, checked = settings.otherAppsWhatsAppEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(otherAppsWhatsAppEnabled = v) }
                }
                SettingsToggleItem("WhatsApp Business", if (hasWaBiz) "مثبّت على الجهاز" else "غير مثبّت", icon = Icons.Default.Forum, iconColor = SettingsBadgeColors.Teal, checked = settings.otherAppsWhatsAppBizEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(otherAppsWhatsAppBizEnabled = v) }
                }
                SettingsToggleItem("Telegram", if (hasTg) "مثبّت على الجهاز" else "غير مثبّت", icon = Icons.Default.PhoneForwarded, iconColor = SettingsBadgeColors.Blue, checked = settings.otherAppsTelegramEnabled, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(otherAppsTelegramEnabled = v) }
                }
            }
        }
    }
}

@Composable
internal fun CallBlockingEntryPage(
    settings: AppSettings,
    isScreeningHolder: Boolean,
    onBack: () -> Unit,
    onRequestScreeningRole: () -> Unit,
    onOpenBlocklist: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "حظر المكالمات", showBack = true, onBack = onBack) }
        item {
            SettingsGroupedCard {
                SettingsNavRow("إدارة قائمة الحظر والسجل", subtitle = "إضافة أرقام، نطاقات، وكلمات مفتاحية للحظر.", icon = Icons.Default.Block, iconColor = SettingsBadgeColors.Red, showDividerAfter = true, onClick = onOpenBlocklist)
                SettingsNavRow("خدمة فحص المكالمات", valueText = if (isScreeningHolder) "مفعّلة" else "اضغط للتفعيل", icon = Icons.Default.Security, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true, onClick = onRequestScreeningRole)
                SettingsToggleItem("حظر الأرقام المخفية", icon = Icons.Default.Warning, iconColor = SettingsBadgeColors.Orange, checked = settings.blockHiddenNumbers, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(blockHiddenNumbers = v) }
                }
                SettingsToggleItem("حظر الأرقام غير المسجلة", icon = Icons.Default.Block, iconColor = SettingsBadgeColors.Amber, checked = settings.blockUnknownNumbers, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(blockUnknownNumbers = v) }
                }
                SettingsToggleItem("حظر المكالمات الدولية", icon = Icons.Default.PhoneMissed, iconColor = SettingsBadgeColors.Slate, checked = settings.blockInternational, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(blockInternational = v) }
                }
                SettingsToggleItem("السماح بالمتصل المتكرر", "السماح بالمكالمة الثانية من نفس الرقم.", icon = Icons.Default.PhoneCallback, iconColor = SettingsBadgeColors.Green, checked = settings.repeatCallerBypass, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(repeatCallerBypass = v) }
                }
            }
        }
    }
}

@Composable
internal fun AppearanceSettingsPage(
    settings: AppSettings,
    cornerDp: Dp,
    hasOverlayPerm: Boolean,
    isFloatingShowing: Boolean,
    onShowFloating: () -> Unit,
    onHideFloating: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
    onPinTab: (AppTab) -> Unit,
    onAddTag: (String) -> Unit,
    onRenameTag: (String, String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "المظهر", showBack = true, onBack = onBack) }
        item {
            SettingsAppearanceCard(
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
            )
        }
        item {
            SettingsTabsManagerCard(settings = settings, cornerDp = cornerDp, expanded = false, onExpandedChange = null, onUpdateSettings = onUpdateSettings, onPinTab = onPinTab)
        }
        item {
            SettingsTagsManagerCard(settings = settings, cornerDp = cornerDp, expanded = false, onExpandedChange = null, onAddTag = onAddTag, onRenameTag = onRenameTag, onDeleteTag = onDeleteTag)
        }
    }
}

@Composable
internal fun SystemAndAboutPage(
    settings: AppSettings,
    cornerDp: Dp,
    hasContactsPerm: Boolean,
    hasCallLogPerm: Boolean,
    hasCallPhonePerm: Boolean,
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean,
    isScreeningHolder: Boolean,
    hasOverlayPerm: Boolean,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenPrivacyVault: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onRequestPerms: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
    onRequestDialerRole: () -> Unit,
    onRequestSmsRole: () -> Unit,
    onRequestScreeningRole: () -> Unit,
    onTestFlash: () -> Unit,
    onTestTts: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportVcf: () -> Unit,
    onResetSettings: () -> Unit,
) {
    val context = LocalContext.current
    var showAboutDialog by remember { mutableStateOf(false) }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty().ifBlank { "1.0" }
    }
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("حول تطبيق الهاتف") },
            text = {
                Text(
                    "الهاتف • الإصدار $versionName\n\n" +
                        "تطبيق اتصال وإدارة مكالمات عربي متكامل يعمل محلياً بالكامل على جهازك لحماية خصوصيتك.\n\n" +
                        "جميع المزايا والأدوات والتخصيصات مفعّلة بالكامل ومجانية تماماً بدون إعلانات أو اشتراكات.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("حسناً") }
            },
        )
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SettingsPageHeader(title = "النظام", showBack = true, onBack = onBack) }
        item {
            SettingsSoundSecurityBackupCard(
                settings = settings,
                cornerDp = cornerDp,
                hasContactsPerm = hasContactsPerm,
                hasCallLogPerm = hasCallLogPerm,
                hasCallPhonePerm = hasCallPhonePerm,
                isDefaultDialer = isDefaultDialer,
                isDefaultSms = isDefaultSms,
                isScreeningHolder = isScreeningHolder,
                hasOverlayPerm = hasOverlayPerm,
                expanded = true,
                onExpandedChange = {},
                onUpdateSettings = onUpdateSettings,
                onOpenPrivacyVault = onOpenPrivacyVault,
                onRequestPerms = onRequestPerms,
                onRequestOverlayPerm = onRequestOverlayPerm,
                onRequestDialerRole = onRequestDialerRole,
                onRequestSmsRole = onRequestSmsRole,
                onRequestScreeningRole = onRequestScreeningRole,
                onTestFlash = onTestFlash,
                onTestTts = onTestTts,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onExportVcf = onExportVcf,
                onResetSettings = onResetSettings,
            )
        }
        item {
            SettingsGroupedCard {
                SettingsNavRow("تشخيص الصلاحيات والحالة", icon = Icons.Default.SettingsApplications, iconColor = SettingsBadgeColors.Blue, showDividerAfter = true, onClick = onOpenDiagnostics)
                SettingsNavRow("حول الهاتف", subtitle = "الإصدار $versionName • جميع المزايا مفعّلة بالكامل ومجاناً.", icon = Icons.Default.Info, iconColor = SettingsBadgeColors.Slate, showDividerAfter = false, onClick = { showAboutDialog = true })
            }
        }
    }
}
