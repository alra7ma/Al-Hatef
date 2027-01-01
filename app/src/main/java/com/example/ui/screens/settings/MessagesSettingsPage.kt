package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.automirrored.filled.ScheduleSend
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.QuickReplyEntity
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.system.SmsDeliverReceiver
import com.example.system.SmsSettingsHelper
import com.example.util.SystemSettingsHelper
import com.example.system.TabShortcutHelper

@Composable
fun MessagesSettingsPage(
    settings: AppSettings,
    isDefaultSmsApp: Boolean,
    telemetry: MessagesTelemetry = MessagesTelemetry(),
    quickReplies: List<QuickReplyEntity> = emptyList(),
    showBack: Boolean = true,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRequestDefaultSms: () -> Unit = {},
    onOpenScheduledSms: (() -> Unit)? = null,
    onExportSmsBackup: (() -> Unit)? = null,
    onAddTemplateClick: (() -> Unit)? = null,
    onDeleteTemplate: (Long) -> Unit = {},
    onUnpinAllThreads: () -> Unit = {},
    onClearAllQuickSlots: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    var confirmClearSlots by remember { mutableStateOf(false) }
    var confirmUnpinAll by remember { mutableStateOf(false) }

    BackHandler(enabled = showBack) { onBack() }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("إعادة ضبط إعدادات الرسائل؟") },
            text = { Text("ستعود إعدادات الرسائل فقط للوضع الافتراضي دون المساس بالمكالمات أو الأسماء أو السمة.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onUpdateSettings { SmsSettingsHelper.resetOnlySmsSettings(it) }
                    onShowMessage("تمت إعادة ضبط إعدادات الرسائل")
                }) { Text("إعادة الضبط", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("إلغاء") } },
        )
    }

    if (confirmClearSlots) {
        AlertDialog(
            onDismissRequest = { confirmClearSlots = false },
            title = { Text("تفريغ الاختصارات السريعة؟") },
            text = { Text("سيتم مسح جميع الخانات المثبتة أعلى صندوق الوارد (${telemetry.quickSlotsUsed} خانة).") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearSlots = false
                    onClearAllQuickSlots()
                }) { Text("تفريغ الكل", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClearSlots = false }) { Text("إلغاء") } },
        )
    }

    if (confirmUnpinAll) {
        AlertDialog(
            onDismissRequest = { confirmUnpinAll = false },
            title = { Text("إلغاء تثبيت جميع المحادثات؟") },
            text = { Text("سيتم إلغاء تثبيت ${telemetry.pinnedCount} محادثة وإعادتها للترتيب الزمني.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnpinAll = false
                    onUnpinAllThreads()
                }) { Text("إلغاء التثبيت") }
            },
            dismissButton = { TextButton(onClick = { confirmUnpinAll = false }) { Text("تراجع") } },
        )
    }

    val showToolsActions = isDefaultSmsApp || telemetry.threadCount > 0

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).testTag("messages_settings_page"),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            SettingsPageHeader(
                title = "إعدادات الرسائل",
                subtitle = "هندسة كاملة لصندوق الوارد والإرسال والخصوصية",
                showBack = showBack,
                onBack = onBack,
            )
        }

        // 1. Live Engine Telemetry Hero Card
        item {
            MessagesEngineHeroCard(
                telemetry = telemetry,
                isDefaultSmsApp = isDefaultSmsApp,
                settings = settings,
                onRequestDefaultSms = onRequestDefaultSms,
            )
        }

        // 2. Moved Quick Tools & Backup Hub
        item {
            SettingsSectionHeader("الأدوات السريعة والنسخ")
            SettingsGroupedCard {
                if (onOpenScheduledSms != null) {
                    SettingsNavRow(
                        title = "الرسائل المجدولة",
                        subtitle = "إدارة وجدولة الرسائل لإرسالها تلقائياً في وقت محدد",
                        valueText = if (telemetry.scheduledCount > 0) "${telemetry.scheduledCount}" else null,
                        icon = Icons.AutoMirrored.Filled.ScheduleSend,
                        iconColor = SettingsBadgeColors.Indigo,
                        showDividerAfter = true,
                        onClick = onOpenScheduledSms,
                    )
                }
                if (onExportSmsBackup != null) {
                    SettingsNavRow(
                        title = "نسخ الرسائل احتياطياً",
                        subtitle = if (showToolsActions) "تصدير جميع الرسائل إلى ملف JSON آمن" else "فعّل دور الرسائل الافتراضي أو امنح صلاحية القراءة أولاً",
                        icon = Icons.Default.CloudDownload,
                        iconColor = SettingsBadgeColors.Blue,
                        showDividerAfter = true,
                        onClick = onExportSmsBackup,
                    )
                }
                SettingsNavRow(
                    title = "إضافة الرسائل للشاشة الرئيسية",
                    subtitle = "اختصار مباشر لفتح تبويب الرسائل فوراً",
                    icon = Icons.AutoMirrored.Filled.AddToHomeScreen,
                    iconColor = SettingsBadgeColors.Teal,
                    showDividerAfter = false,
                ) {
                    val ok = TabShortcutHelper.pinTabShortcut(context, AppTab.MESSAGES)
                    onShowMessage(if (ok) "تم إرسال طلب إضافة الاختصار" else "تعذر إضافة الاختصار على هذا المشغل")
                }
            }
        }

        // 3. Sending Engine & Dual SIM
        item {
            SettingsSectionHeader("محرك الإرسال والشريحة")
            SettingsGroupedCard {
                MessagesDefaultSimSelector(
                    settings = settings,
                    onSelectSim = { slot -> onUpdateSettings { it.copy(defaultSmsSim = slot) } },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                SettingsToggleItem(
                    title = "اختيار الشريحة لكل محادثة",
                    subtitle = "زر SIM بجوار الإرسال مع حفظ آخر شريحة لكل جهة",
                    icon = Icons.Default.SimCard,
                    iconColor = SettingsBadgeColors.Teal,
                    checked = settings.smsShowSimPickerPerMsg,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(smsShowSimPickerPerMsg = v) } }
                SettingsToggleItem(
                    title = "إظهار شارات الشريحة داخل الرسائل",
                    subtitle = "عرض أيقونة ورقم الشريحة على المحادثات والفقاعات",
                    icon = Icons.Default.Subtitles,
                    iconColor = SettingsBadgeColors.Blue,
                    checked = settings.sms.showSimBadges,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(showSimBadges = v)) } }
                SettingsToggleItem(
                    title = "بادئة «أنت:» للرسائل الصادرة",
                    subtitle = "تمييز آخر رسالة أرسلتها في معاينة صندوق الوارد",
                    icon = Icons.Default.Person,
                    iconColor = SettingsBadgeColors.Slate,
                    checked = settings.sms.showSenderPrefix,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(showSenderPrefix = v)) } }
                MessagesDefaultModeSelector(
                    selectedMode = settings.sms.defaultMode,
                    onSelectMode = { mode -> onUpdateSettings { it.copy(sms = it.sms.copy(defaultMode = mode)) } },
                )
            }
        }

        // 4. Inbox & Conversation Display
        item {
            SettingsSectionHeader("عرض الصندوق والمحادثات")
            SettingsGroupedCard {
                SettingsToggleItem(
                    title = "شريط البحث الذكي في الصندوق",
                    subtitle = "البحث بالاسم والرقم وداخل نصوص الرسائل والأكواد والروابط",
                    icon = Icons.Default.Search,
                    iconColor = SettingsBadgeColors.Indigo,
                    checked = settings.sms.showSearchBar,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(showSearchBar = v)) } }
                SettingsToggleItem(
                    title = "شريط الاختصارات السريعة (المثبتون)",
                    subtitle = "صف الأيقونات المثبتة أعلى صندوق الوارد",
                    icon = Icons.Default.PushPin,
                    iconColor = SettingsBadgeColors.Amber,
                    checked = settings.sms.showPinnedRow,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(showPinnedRow = v)) } }
                SettingsToggleItem(
                    title = "شارة المؤرشفة في الصندوق",
                    subtitle = "إظهار زر التبديل السريع للمحادثات المؤرشفة",
                    icon = Icons.Default.Archive,
                    iconColor = SettingsBadgeColors.Slate,
                    checked = settings.sms.showArchiveChip,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(showArchiveChip = v)) } }
                SettingsToggleItem(
                    title = "فواصل التاريخ اليومية",
                    subtitle = "عرض اليوم والتاريخ بين مجموعات الرسائل داخل المحادثة",
                    icon = Icons.Default.Today,
                    iconColor = SettingsBadgeColors.Green,
                    checked = settings.sms.showDayHeaders,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(showDayHeaders = v)) } }
                SettingsToggleItem(
                    title = "أزرار النجمة بجانب الرسائل",
                    subtitle = "سهولة تمييز أي رسالة كمهمة بلمسة واحدة",
                    icon = Icons.Default.Star,
                    iconColor = SettingsBadgeColors.Amber,
                    checked = settings.sms.showStarButtons,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(showStarButtons = v)) } }
                SettingsToggleItem(
                    title = "الوضع المدمج (مشترك)",
                    subtitle = "تقليل المسافات لعرض محادثات أكثر في الشاشة الواحدة",
                    icon = Icons.Default.Compress,
                    iconColor = SettingsBadgeColors.Purple,
                    checked = settings.compactDensity,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(compactDensity = v) } }
                MessagesPreviewLinesSelector(
                    lines = settings.sms.previewLines,
                    onSelectLines = { l -> onUpdateSettings { it.copy(sms = it.sms.copy(previewLines = l)) } },
                )
            }
        }

        // 5. Smart Composer & Signature
        item {
            SettingsSectionHeader("الإنشاء الذكي والتوقيع")
            SettingsGroupedCard {
                SettingsToggleItem(
                    title = "عدّاد الأحرف والقطع (GSM / Unicode)",
                    subtitle = "حساب دقيق لعدد الرسائل العربية والإنجليزية قبل الإرسال",
                    icon = Icons.Default.FormatListNumbered,
                    iconColor = SettingsBadgeColors.Teal,
                    checked = settings.sms.showCharCounter,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(showCharCounter = v)) } }
                SettingsToggleItem(
                    title = "توقيع تلقائي للرسائل الصادرة",
                    subtitle = "إلحاق نص ثابت نهاية كل رسالة نصية جديدة تلقائياً",
                    icon = Icons.Default.Draw,
                    iconColor = SettingsBadgeColors.Indigo,
                    checked = settings.sms.signatureEnabled,
                    showDividerAfter = settings.sms.signatureEnabled,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(signatureEnabled = v)) } }
                MessagesSignatureEditorBlock(
                    signatureText = settings.sms.signatureText,
                    visible = settings.sms.signatureEnabled,
                    onTextChange = { t -> onUpdateSettings { it.copy(sms = it.sms.copy(signatureText = t)) } },
                )
            }
        }

        // 6. Notifications & Privacy
        item {
            SettingsSectionHeader("الإشعارات والخصوصية")
            SettingsGroupedCard {
                SettingsToggleItem(
                    title = "إشعارات بنمط الدردشة",
                    subtitle = "عرض الرسائل الواردة كسلسلة محادثة داخل الإشعار",
                    icon = Icons.Default.ChatBubble,
                    iconColor = SettingsBadgeColors.Green,
                    checked = settings.smsChatBubbleNotifs,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(smsChatBubbleNotifs = v) } }
                SettingsToggleItem(
                    title = "إخفاء نص الرسالة في الإشعار",
                    subtitle = "عرض «رسالة نصية جديدة» فقط لحماية الخصوصية على شاشة القفل",
                    icon = Icons.Default.Lock,
                    iconColor = SettingsBadgeColors.Coral,
                    checked = settings.sms.hideNotificationContent,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(sms = it.sms.copy(hideNotificationContent = v)) } }
                SettingsNavRow(
                    title = "إعدادات قناة إشعارات النظام",
                    subtitle = "النغمة والاهتزاز والظهور أعلى الشاشة وشاشة القفل",
                    icon = Icons.Default.Notifications,
                    iconColor = SettingsBadgeColors.Orange,
                    showDividerAfter = false,
                ) {
                    SystemSettingsHelper.openNotificationChannelSettings(context, SmsDeliverReceiver.CHANNEL_ID)
                }
            }
        }

        // 7. Quick Replies / Templates Manager (when callbacks supplied)
        if (quickReplies.isNotEmpty() || onAddTemplateClick != null) {
            item {
                SettingsSectionHeader("القوالب والردود السريعة (${quickReplies.size})")
                SettingsGroupedCard {
                    if (onAddTemplateClick != null) {
                        SettingsNavRow(
                            title = "إضافة قالب رسالة جديد",
                            subtitle = "حفظ رد سريع جاهز للاستخدام في الإنشاء والجماعي",
                            icon = Icons.Default.Add,
                            iconColor = SettingsBadgeColors.Green,
                            showDividerAfter = quickReplies.isNotEmpty(),
                            onClick = onAddTemplateClick,
                        )
                    }
                    quickReplies.take(6).forEachIndexed { idx, qr ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(qr.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(qr.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onDeleteTemplate(qr.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف القالب", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (idx < minOf(quickReplies.size, 6) - 1) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }

        // 8. Maintenance & Scoped Reset
        item {
            SettingsSectionHeader("الصيانة وإعادة الضبط")
            SettingsGroupedCard {
                if (telemetry.pinnedCount > 0) {
                    SettingsNavRow(
                        title = "إلغاء تثبيت جميع المحادثات",
                        subtitle = "${telemetry.pinnedCount} محادثة مثبتة حالياً",
                        icon = Icons.Default.PushPin,
                        iconColor = SettingsBadgeColors.Orange,
                        showDividerAfter = true,
                        onClick = { confirmUnpinAll = true },
                    )
                }
                if (telemetry.quickSlotsUsed > 0) {
                    SettingsNavRow(
                        title = "تفريغ الاختصارات السريعة",
                        subtitle = "${telemetry.quickSlotsUsed} خانة مستخدمة أعلى الصندوق",
                        icon = Icons.Default.Delete,
                        iconColor = SettingsBadgeColors.Red,
                        showDividerAfter = true,
                        onClick = { confirmClearSlots = true },
                    )
                }
                SettingsNavRow(
                    title = "إعادة ضبط إعدادات الرسائل فقط",
                    subtitle = "إرجاع خيارات الرسائل للوضع الافتراضي بأمان",
                    icon = Icons.Default.RestartAlt,
                    iconColor = SettingsBadgeColors.Red,
                    showDividerAfter = false,
                    onClick = { confirmReset = true },
                )
            }
        }
    }
}
