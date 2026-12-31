package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.automirrored.filled.PhoneForwarded
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.system.SmsDeliverReceiver
import com.example.system.TabShortcutHelper
import com.example.util.SystemSettingsHelper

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
                    OutlinedTextField(value = s1, onValueChange = { s1 = it }, label = { Text("اسم الشريحة 1") }, singleLine = true, shape = RoundedCornerShape(16.dp))
                    OutlinedTextField(value = s2, onValueChange = { s2 = it }, label = { Text("اسم الشريحة 2") }, singleLine = true, shape = RoundedCornerShape(16.dp))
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SettingsPageHeader(title = "الأدوات وشرائح SIM", subtitle = "التسجيل والردود والرسائل وإدارة الشرائح", showBack = true, onBack = onBack) }
        item {
            SettingsSectionHeader("أدوات المكالمات")
            SettingsGroupedCard {
                SettingsNavRow("تسجيل المكالمات", subtitle = "في الأدوات • التسجيل التلقائي، مجلد الحفظ والتشغيل", valueText = "الأدوات", icon = Icons.Default.FiberManualRecord, iconColor = SettingsBadgeColors.Red, showDividerAfter = true, onClick = onOpenCallRecordings)
                SettingsNavRow("الاتصال السريع", subtitle = "ربط الأرقام المختصرة بجهات الاتصال", icon = Icons.Default.FlashOn, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true, onClick = onOpenSpeedDial)
                SettingsNavRow("ردود الرفض السريعة", subtitle = "تخصيص الرسائل الجاهزة عند رفض المكالمة", icon = Icons.AutoMirrored.Filled.Message, iconColor = SettingsBadgeColors.Green, showDividerAfter = true, onClick = onOpenQuickReject)
                SettingsNavRow("مكالمة وهمية", subtitle = "جدولة مكالمة واردة وهمية في الوقت المناسب", icon = Icons.Default.AccessTime, iconColor = SettingsBadgeColors.Purple, showDividerAfter = false, onClick = onOpenFakeCall)
            }
        }
        item {
            SettingsSectionHeader("الرسائل النصية")
            SettingsGroupedCard {
                SettingsToggleItem("اختيار شريحة SIM للرسائل", "زر SIM بجوار إرسال مع حفظ الاختيار لكل محادثة", icon = Icons.Default.SimCard, iconColor = SettingsBadgeColors.Teal, checked = settings.smsShowSimPickerPerMsg, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(smsShowSimPickerPerMsg = v) }
                }
                SettingsNavRow("إشعارات الرسائل", subtitle = "الصوت والنافذة المنبثقة وشاشة القفل", icon = Icons.Default.Notifications, iconColor = SettingsBadgeColors.Coral, showDividerAfter = true) {
                    SystemSettingsHelper.openNotificationChannelSettings(context, SmsDeliverReceiver.CHANNEL_ID)
                }
                SettingsToggleItem("إشعارات الرسائل بنمط الدردشة", icon = Icons.Default.ChatBubble, iconColor = SettingsBadgeColors.Green, checked = settings.smsChatBubbleNotifs, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(smsChatBubbleNotifs = v) }
                }
                SettingsNavRow("تطبيق الرسائل الافتراضي", subtitle = "استقبال وإرسال الرسائل عبر تطبيق الهاتف", valueText = if (isDefaultSms) "مفعّل" else "غير مفعّل", icon = Icons.Default.Forum, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true, onClick = onRequestSmsRole)
                SettingsNavRow("إضافة الرسائل إلى الشاشة الرئيسية", subtitle = "وضع اختصار مباشر للرسائل", icon = Icons.AutoMirrored.Filled.AddToHomeScreen, iconColor = SettingsBadgeColors.Blue, showDividerAfter = false) {
                    val ok = TabShortcutHelper.pinTabShortcut(context, AppTab.MESSAGES)
                    onShowMessage(if (ok) "تم إرسال طلب إضافة الاختصار" else "تعذر إضافة الاختصار على هذا المشغل")
                }
            }
        }
        item {
            SettingsSectionHeader("شرائح SIM والصيانة")
            SettingsGroupedCard {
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
                SettingsNavRow("مسح سجل المكالمات", subtitle = "حذف جميع سجلات المكالمات من الجهاز", icon = Icons.Default.DeleteSweep, iconColor = SettingsBadgeColors.Red, showDividerAfter = false) {
                    showClearDialog = true
                }
            }
        }
        item {
            SettingsExpandableSectionCard(
                title = "إعدادات الشرائح والألوان المتقدمة",
                subtitle = "الأدوار الافتراضية وألوان وأيقونات الشريحتين",
                icon = Icons.Default.Tune,
                iconColor = SettingsBadgeColors.Slate,
                expanded = showSimAdvanced,
                onToggle = { showSimAdvanced = !showSimAdvanced },
            ) {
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
                    showHeader = false,
                )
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SettingsPageHeader(title = "مكالمات من تطبيقات أخرى", subtitle = "إظهار اختصارات الاتصال عبر التطبيقات المثبتة", showBack = true, onBack = onBack) }
        item {
            SettingsSectionHeader("تطبيقات التواصل")
            SettingsGroupedCard {
                SettingsToggleItem("WhatsApp", if (hasWa) "مثبّت على الجهاز" else "غير مثبّت", icon = Icons.Default.Forum, iconColor = SettingsBadgeColors.Green, checked = settings.otherAppsWhatsAppEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(otherAppsWhatsAppEnabled = v) }
                }
                SettingsToggleItem("WhatsApp Business", if (hasWaBiz) "مثبّت على الجهاز" else "غير مثبّت", icon = Icons.Default.ChatBubble, iconColor = SettingsBadgeColors.Teal, checked = settings.otherAppsWhatsAppBizEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(otherAppsWhatsAppBizEnabled = v) }
                }
                SettingsToggleItem("Telegram", if (hasTg) "مثبّت على الجهاز" else "غير مثبّت", icon = Icons.AutoMirrored.Filled.PhoneForwarded, iconColor = SettingsBadgeColors.Blue, checked = settings.otherAppsTelegramEnabled, showDividerAfter = false) { v ->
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SettingsPageHeader(title = "حظر المكالمات", subtitle = "حماية تلقائية من الأرقام المزعجة والمخفية", showBack = true, onBack = onBack) }
        item {
            SettingsSectionHeader("الإدارة والفحص")
            SettingsGroupedCard {
                SettingsNavRow("إدارة قائمة الحظر والسجل", subtitle = "إضافة أرقام، نطاقات وكلمات مفتاحية للحظر", icon = Icons.Default.Block, iconColor = SettingsBadgeColors.Red, showDividerAfter = true, onClick = onOpenBlocklist)
                SettingsNavRow("خدمة فحص المكالمات", valueText = if (isScreeningHolder) "مفعّلة" else "اضغط للتفعيل", icon = Icons.Default.Security, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = false, onClick = onRequestScreeningRole)
            }
        }
        item {
            SettingsSectionHeader("قواعد الحظر التلقائي")
            SettingsGroupedCard {
                SettingsToggleItem("حظر الأرقام المخفية", icon = Icons.Default.Warning, iconColor = SettingsBadgeColors.Orange, checked = settings.blockHiddenNumbers, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(blockHiddenNumbers = v) }
                }
                SettingsToggleItem("حظر الأرقام غير المسجلة", icon = Icons.Default.Block, iconColor = SettingsBadgeColors.Amber, checked = settings.blockUnknownNumbers, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(blockUnknownNumbers = v) }
                }
                SettingsToggleItem("حظر المكالمات الدولية", icon = Icons.AutoMirrored.Filled.PhoneMissed, iconColor = SettingsBadgeColors.Slate, checked = settings.blockInternational, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(blockInternational = v) }
                }
                SettingsToggleItem("السماح بالمتصل المتكرر", "السماح بالمكالمة الثانية من نفس الرقم", icon = Icons.AutoMirrored.Filled.PhoneCallback, iconColor = SettingsBadgeColors.Green, checked = settings.repeatCallerBypass, showDividerAfter = false) { v ->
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { SettingsPageHeader(title = "المظهر", subtitle = "السمة، الألوان، الخطوط، التبويبات والوسوم", showBack = true, onBack = onBack) }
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
                showHeader = false,
            )
        }
        item {
            SettingsSectionHeader("سلوك تبويب الأسماء")
            SettingsGroupedCard {
                SettingsDropdownItem(
                    title = "عند الضغط على جهة اتصال في الأسماء",
                    subtitle = "اختر بين فتح بطاقة جهة الاتصال أو الاتصال المباشر فوراً",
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
            SettingsTabsManagerCard(settings = settings, cornerDp = cornerDp, initiallyExpanded = false, onUpdateSettings = onUpdateSettings, onPinTab = onPinTab)
        }
        item {
            SettingsTagsManagerCard(settings = settings, cornerDp = cornerDp, initiallyExpanded = false, onAddTag = onAddTag, onRenameTag = onRenameTag, onDeleteTag = onDeleteTag)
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SettingsPageHeader(title = "النظام", subtitle = "الأمان والنسخ الاحتياطي والصلاحيات والتشخيص", showBack = true, onBack = onBack) }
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
                showHeader = false,
            )
        }
        item {
            StorageAndAutoBackupCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onShowMessage = { msg -> android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show() },
            )
        }
        item {
            SettingsSectionHeader("سلوك القفل")
            SettingsGroupedCard {
                SettingsToggleItem(
                    title = "قفل سجل المكالمات فقط",
                    subtitle = "يترك لوحة الأرقام متاحة للطوارئ عند تفعيل رمز القفل",
                    icon = Icons.Default.Lock,
                    iconColor = SettingsBadgeColors.Purple,
                    checked = settings.lockRecentsOnly,
                    showDividerAfter = false,
                ) { v -> onUpdateSettings { it.copy(lockRecentsOnly = v) } }
            }
        }
        item {
            SettingsSectionHeader("التشخيص والمعلومات")
            SettingsGroupedCard {
                SettingsNavRow("تشخيص الصلاحيات والحالة", subtitle = "فحص جميع الأذونات والأدوار الافتراضية", icon = Icons.Default.SettingsApplications, iconColor = SettingsBadgeColors.Blue, showDividerAfter = true, onClick = onOpenDiagnostics)
                SettingsNavRow("حول الهاتف", subtitle = "الإصدار $versionName • جميع المزايا مفعّلة بالكامل ومجاناً", icon = Icons.Default.Info, iconColor = SettingsBadgeColors.Slate, showDividerAfter = false, onClick = { showAboutDialog = true })
            }
        }
    }
}
