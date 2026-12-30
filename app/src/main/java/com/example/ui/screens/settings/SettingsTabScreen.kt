package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.system.FakeCallReceiver
import com.example.system.FloatingPreviewMode
import com.example.system.FloatingPreviewOverlay
import com.example.ui.components.appCardBorder
import kotlin.math.roundToInt

private data class SettingsSearchEntry(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val route: SettingsRoute,
    val icon: ImageVector,
    val color: Color,
)

@Composable
fun SettingsTabScreen(
    settings: AppSettings,
    hasContactsPerm: Boolean,
    hasCallLogPerm: Boolean,
    hasCallPhonePerm: Boolean,
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean = false,
    isScreeningHolder: Boolean,
    hasOverlayPerm: Boolean = false,
    quickReplies: List<String> = emptyList(),
    onRequestOverlayPerm: () -> Unit = {},
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPinTab: (AppTab) -> Unit,
    onAddTag: (String) -> Unit,
    onRenameTag: (String, String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onSaveQuickRejectReplies: (List<String>) -> Unit = {},
    onOpenCallPreview: () -> Unit,
    onOpenPrivacyVault: () -> Unit,
    onOpenBlocklist: () -> Unit = {},
    onOpenSpeedDial: () -> Unit = {},
    onOpenNotesHub: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onClearCallLogs: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onRequestPerms: () -> Unit,
    onRequestDialerRole: () -> Unit,
    onRequestSmsRole: () -> Unit = {},
    onRequestScreeningRole: () -> Unit,
    onTestFlash: () -> Unit,
    onTestTts: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportVcf: () -> Unit,
    onResetSettings: () -> Unit,
) {
    val context = LocalContext.current
    val backStack = remember { mutableStateListOf(SettingsRoute.MAIN) }
    val currentRoute = backStack.lastOrNull() ?: SettingsRoute.MAIN
    var searchQuery by remember { mutableStateOf("") }
    var openPreviewSection by remember { mutableStateOf<FloatingPreviewMode?>(null) }
    val isFloatingShowing by FloatingPreviewOverlay.isShowing.collectAsStateWithLifecycle()
    val cardCorner = settings.cardCornerRadiusDp.coerceIn(12, 28).dp

    fun navigate(route: SettingsRoute) {
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    BackHandler(enabled = backStack.size > 1) { goBack() }

    fun openFloatingFor(section: FloatingPreviewMode) {
        openPreviewSection = section
        if (hasOverlayPerm) {
            FloatingPreviewOverlay.show(context = context, mode = section, settings = settings, onClose = { openPreviewSection = null })
        }
    }

    LaunchedEffect(settings) { FloatingPreviewOverlay.updateSettings(settings) }
    LaunchedEffect(hasOverlayPerm, openPreviewSection) {
        val target = openPreviewSection
        if (hasOverlayPerm && target != null && !isFloatingShowing) {
            FloatingPreviewOverlay.show(context = context, mode = target, settings = settings, onClose = { openPreviewSection = null })
        }
    }
    LaunchedEffect(currentRoute) {
        if (currentRoute != SettingsRoute.KEYPAD && currentRoute != SettingsRoute.CALL_SCREEN && currentRoute != SettingsRoute.APPEARANCE) {
            openPreviewSection = null
            FloatingPreviewOverlay.hide()
        }
    }
    DisposableEffect(Unit) { onDispose { FloatingPreviewOverlay.hide() } }

    val searchIndex = remember {
        listOf(
            SettingsSearchEntry("الرد", "نمط الرد، اقلب للكتم، وضع الجيب، المقبض الذهبي", "الرد سحب مقبض هواوي جيب silence pocket", SettingsRoute.ANSWERING, Icons.Default.Call, SettingsBadgeColors.Green),
            SettingsSearchEntry("نمط الرد", "11 نمطاً للرد على المكالمات الواردة", "نمط الرد أزرار شريط دوائر تمرير", SettingsRoute.ANSWER_STYLE, Icons.Default.Swipe, SettingsBadgeColors.Green),
            SettingsSearchEntry("النغمة والاهتزاز", "نغمة الرنين، اهتزاز قوي، وميض، نطق الاسم", "نغمة رنين اهتزاز فلاش وميض نطق", SettingsRoute.RINGTONE_VIBRATION, Icons.Default.NotificationsActive, SettingsBadgeColors.Amber),
            SettingsSearchEntry("شاشة المكالمة", "خلفية الواردة والصادرة، صورة المتصل، أزرار مع معاينة Vivo V25e حية", "شاشة مكالمة خلفية واردة صادرة صورة أزرار فقاعة عمودي معاينة حية vivo v25e", SettingsRoute.CALL_SCREEN, Icons.Default.PhoneInTalk, SettingsBadgeColors.Indigo),
            SettingsSearchEntry("ترتيب أزرار المكالمة", "إعادة ترتيب كتم الصوت ولوحة الأرقام والتعليق", "ترتيب أزرار شاشة المكالمة", SettingsRoute.CALL_BUTTON_ORDER, Icons.Default.PhoneInTalk, SettingsBadgeColors.Teal),
            SettingsSearchEntry("سجل المكالمات ومظهره", "تجميع المكالمات، التفاصيل، السحب والأحجام مع معاينة Vivo V25e الحية", "الأخيرة سجل مكالمات مظهر ضغط اتصال مباشر عرض تفاصيل شبكة تذكير فائتة سحب تجميع كثافة معاينة حية vivo v25e", SettingsRoute.RECENTS_CALLING, Icons.Default.History, SettingsBadgeColors.Blue),
            SettingsSearchEntry("لوحة الأرقام ومظهرها", "تحديد شريحة الاتصال، الأزرار والأحرف والشرائح مع معاينة Vivo V25e الحية", "لوحة أرقام مظهر لصق اهتزاز T9 نغمات تحديد شريحة الاتصال شرائح SIM صلاة معاينة حية vivo v25e", SettingsRoute.KEYPAD, Icons.Default.Dialpad, SettingsBadgeColors.Teal),
            SettingsSearchEntry("الأدوات وشرائح SIM", "التسجيل، مكالمة وهمية، ردود الرفض، تسميات الشرائح، مسح السجل", "أدوات شريحة SIM رسائل مسح اتصال سريع تسجيل", SettingsRoute.TOOLS_SIMS, Icons.Default.SimCard, SettingsBadgeColors.Slate),
            SettingsSearchEntry("التسجيل عبر مكبر الصوت", "تسجيل المكالمات وتشغيلها وحذفها محلياً", "تسجيل صوت مكبر الصوت مكالمات", SettingsRoute.CALL_RECORDINGS, Icons.Default.Mic, SettingsBadgeColors.Red),
            SettingsSearchEntry("مكالمة وهمية", "جدولة مكالمة واردة وهمية", "وهمية مزيفة خروج جدولة", SettingsRoute.FAKE_CALL, Icons.Default.Call, SettingsBadgeColors.Orange),
            SettingsSearchEntry("ردود الرفض السريعة", "تخصيص الرسائل عند رفض المكالمة", "رفض سريعة رسائل رد", SettingsRoute.QUICK_REJECT_REPLIES, Icons.Default.Forum, SettingsBadgeColors.Blue),
            SettingsSearchEntry("المظهر", "السمة والألوان والتبويبات والوسوم", "مظهر ألوان داكن فاتح خط تبويبات وسوم", SettingsRoute.APPEARANCE, Icons.Default.Palette, SettingsBadgeColors.Indigo),
            SettingsSearchEntry("حظر المكالمات", "قائمة الحظر والأرقام المخفية والدولية", "حظر إزعاج مخفي دولي قائمة", SettingsRoute.CALL_BLOCKING, Icons.Default.Block, SettingsBadgeColors.Red),
            SettingsSearchEntry("مكالمات من تطبيقات أخرى", "WhatsApp وWhatsApp Business وTelegram", "واتساب تيليجرام تطبيقات أخرى", SettingsRoute.OTHER_APPS, Icons.Default.Forum, SettingsBadgeColors.Teal),
            SettingsSearchEntry("النظام", "الأمان والنسخ الاحتياطي والصلاحيات والتشخيص", "نظام نسخ احتياطي رمز قفل صلاحيات حول", SettingsRoute.SYSTEM, Icons.Default.Settings, SettingsBadgeColors.Slate),
        )
    }

    Surface(modifier = Modifier.fillMaxSize(), color = settingsScreenBg()) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(90)) },
            label = "settings_nav",
        ) { route ->
        when (route) {
            SettingsRoute.MAIN -> SettingsMainHomePage(
                settings = settings,
                isDefaultDialer = isDefaultDialer,
                isScreeningHolder = isScreeningHolder,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                searchIndex = searchIndex,
                onNavigate = ::navigate,
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.CALLS -> CallsHubPage(onBack = ::goBack, onNavigate = ::navigate)
            SettingsRoute.ANSWERING -> AnsweringPage(
                settings = settings,
                onBack = ::goBack,
                onOpenAnswerStyle = { navigate(SettingsRoute.ANSWER_STYLE) },
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.ANSWER_STYLE -> AnswerStylePickerPage(
                settings = settings,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
                onTryNow = onOpenCallPreview,
            )
            SettingsRoute.RINGTONE_VIBRATION -> RingtoneVibrationPage(
                settings = settings,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
                onTestFlash = onTestFlash,
                onTestTts = onTestTts,
                onShowMessage = onShowMessage,
            )
            SettingsRoute.CALL_SCREEN -> CallScreenSettingsPage(
                settings = settings,
                cornerDp = cardCorner,
                hasOverlayPerm = hasOverlayPerm,
                isFloatingShowing = isFloatingShowing && openPreviewSection == FloatingPreviewMode.INCALL,
                onShowFloating = { openFloatingFor(FloatingPreviewMode.INCALL) },
                onHideFloating = { openPreviewSection = null; FloatingPreviewOverlay.hide() },
                onRequestOverlayPerm = onRequestOverlayPerm,
                onOpenCallPreview = onOpenCallPreview,
                onOpenButtonOrder = { navigate(SettingsRoute.CALL_BUTTON_ORDER) },
                onOpenAnswerStyle = { navigate(SettingsRoute.ANSWER_STYLE) },
                onOpenQuickReject = { navigate(SettingsRoute.QUICK_REJECT_REPLIES) },
                onShowMessage = onShowMessage,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.CALL_BUTTON_ORDER -> CallButtonOrderPage(
                settings = settings,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.RECENTS_CALLING -> RecentsAndCallingPage(
                settings = settings,
                cornerDp = cardCorner,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.KEYPAD -> KeypadSettingsPage(
                settings = settings,
                cornerDp = cardCorner,
                hasOverlayPerm = hasOverlayPerm,
                isFloatingShowing = isFloatingShowing && openPreviewSection == FloatingPreviewMode.KEYPAD,
                onShowFloating = { openFloatingFor(FloatingPreviewMode.KEYPAD) },
                onHideFloating = { openPreviewSection = null; FloatingPreviewOverlay.hide() },
                onRequestOverlayPerm = onRequestOverlayPerm,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.TOOLS_SIMS -> ToolsAndSimsPage(
                settings = settings,
                cornerDp = cardCorner,
                isDefaultDialer = isDefaultDialer,
                isDefaultSms = isDefaultSms,
                onRequestDialerRole = onRequestDialerRole,
                onRequestSmsRole = onRequestSmsRole,
                onOpenQuickReject = { navigate(SettingsRoute.QUICK_REJECT_REPLIES) },
                onOpenFakeCall = { navigate(SettingsRoute.FAKE_CALL) },
                onOpenSpeedDial = onOpenSpeedDial,
                onOpenCallRecordings = { navigate(SettingsRoute.CALL_RECORDINGS) },
                onClearCallLogs = onClearCallLogs,
                onShowMessage = onShowMessage,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.CALL_RECORDINGS -> CallRecordingsPage(
                onBack = ::goBack,
                onShowMessage = onShowMessage,
            )
            SettingsRoute.FAKE_CALL -> FakeCallPage(
                onBack = ::goBack,
                onSchedule = { name, phone, delaySec ->
                    FakeCallReceiver.schedule(context, name, phone, delaySec)
                    onShowMessage("تمت جدولة المكالمة الوهمية بعد $delaySec ثانية")
                    goBack()
                },
            )
            SettingsRoute.QUICK_REJECT_REPLIES -> QuickRejectRepliesPage(
                initialReplies = quickReplies,
                onBack = ::goBack,
                onSave = { list ->
                    onSaveQuickRejectReplies(list)
                    onShowMessage("تم حفظ ردود الرفض السريعة")
                },
            )
            SettingsRoute.APPEARANCE -> AppearanceSettingsPage(
                settings = settings,
                cornerDp = cardCorner,
                hasOverlayPerm = hasOverlayPerm,
                isFloatingShowing = isFloatingShowing && openPreviewSection == FloatingPreviewMode.CONTACTS,
                onShowFloating = { openFloatingFor(FloatingPreviewMode.CONTACTS) },
                onHideFloating = { openPreviewSection = null; FloatingPreviewOverlay.hide() },
                onRequestOverlayPerm = onRequestOverlayPerm,
                onPinTab = onPinTab,
                onAddTag = onAddTag,
                onRenameTag = onRenameTag,
                onDeleteTag = onDeleteTag,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.CALL_BLOCKING -> CallBlockingEntryPage(
                settings = settings,
                isScreeningHolder = isScreeningHolder,
                onBack = ::goBack,
                onRequestScreeningRole = onRequestScreeningRole,
                onOpenBlocklist = onOpenBlocklist,
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.OTHER_APPS -> OtherAppsCallsPage(
                settings = settings,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
            )
            SettingsRoute.SYSTEM -> SystemAndAboutPage(
                settings = settings,
                cornerDp = cardCorner,
                hasContactsPerm = hasContactsPerm,
                hasCallLogPerm = hasCallLogPerm,
                hasCallPhonePerm = hasCallPhonePerm,
                isDefaultDialer = isDefaultDialer,
                isDefaultSms = isDefaultSms,
                isScreeningHolder = isScreeningHolder,
                hasOverlayPerm = hasOverlayPerm,
                onBack = ::goBack,
                onUpdateSettings = onUpdateSettings,
                onOpenPrivacyVault = onOpenPrivacyVault,
                onOpenDiagnostics = onOpenDiagnostics,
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
    }
    }
}

@Composable
private fun SettingsMainHomePage(
    settings: AppSettings,
    isDefaultDialer: Boolean,
    isScreeningHolder: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    searchIndex: List<SettingsSearchEntry>,
    onNavigate: (SettingsRoute) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val context = LocalContext.current
    var showAboutDialog by remember { mutableStateOf(false) }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty().ifBlank { "1.0" }
    }
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("حول تطبيق الهاتف", fontWeight = FontWeight.Bold) },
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
    val q = query.trim().lowercase()
    val filtered = remember(q, searchIndex) {
        if (q.isEmpty()) emptyList()
        else searchIndex.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) || it.keywords.lowercase().contains(q)
        }
    }
    val shortTheme = remember(settings.themeMode) {
        when (settings.themeMode.name) {
            "SALMON_LIGHT" -> "سيموني"
            "SALMON_DARK" -> "داكن"
            "AMOLED" -> "AMOLED"
            "SYSTEM" -> "النظام"
            "EMERALD" -> "زمردي"
            "OCEAN" -> "بحري"
            "ROYAL_GOLD" -> "ذهبي"
            else -> "ديناميكي"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SettingsPageHeader(title = "الإعدادات", subtitle = "تحكم كامل ومرتب في المكالمات والمظهر والحماية") }
        item { SettingsSearchBar(query = query, onQueryChange = onQueryChange) }
        if (q.isNotEmpty()) {
            item {
                if (filtered.isEmpty()) {
                    Text(
                        "لا توجد نتائج مطابقة للبحث.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                    )
                } else {
                    SettingsSectionHeader("نتائج البحث (${filtered.size})")
                    SettingsGroupedCard {
                        filtered.forEachIndexed { idx, entry ->
                            SettingsNavRow(
                                title = entry.title,
                                subtitle = entry.subtitle,
                                icon = entry.icon,
                                iconColor = entry.color,
                                showDividerAfter = idx < filtered.lastIndex,
                                onClick = { onQueryChange(""); onNavigate(entry.route) },
                            )
                        }
                    }
                }
            }
        } else {
            item {
                SettingsHeroSummaryCard(
                    versionName = versionName,
                    isDefaultDialer = isDefaultDialer,
                    isScreeningHolder = isScreeningHolder,
                    themeLabel = shortTheme,
                    onOpenSystem = { onNavigate(SettingsRoute.SYSTEM) },
                    onOpenBlocking = { onNavigate(SettingsRoute.CALL_BLOCKING) },
                    onOpenAppearance = { onNavigate(SettingsRoute.APPEARANCE) },
                )
            }
            item {
                SettingsQuickTogglesCard(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )
            }
            item {
                SettingsSectionHeader("المكالمات وشاشة الاتصال")
                SettingsGroupedCard {
                    SettingsNavRow(
                        title = "المكالمات والرد",
                        subtitle = "الرد، النغمة والاهتزاز، السجل والضغط",
                        icon = Icons.Default.Call,
                        iconColor = SettingsBadgeColors.Green,
                        showDividerAfter = true,
                    ) { onNavigate(SettingsRoute.CALLS) }
                    SettingsNavRow(
                        title = "سجل المكالمات ومظهره",
                        subtitle = "تجميع المكالمات، التفاصيل، السحب والأحجام مع معاينة Vivo V25e حية",
                        icon = Icons.Default.History,
                        iconColor = SettingsBadgeColors.Blue,
                        showDividerAfter = true,
                    ) { onNavigate(SettingsRoute.RECENTS_CALLING) }
                    SettingsNavRow(
                        title = "لوحة الأرقام ومظهرها",
                        subtitle = "تخصيص الأزرار والأحرف والشرائح مع معاينة Vivo V25e حية",
                        icon = Icons.Default.Dialpad,
                        iconColor = SettingsBadgeColors.Teal,
                        showDividerAfter = true,
                    ) { onNavigate(SettingsRoute.KEYPAD) }
                    SettingsNavRow(
                        title = "شاشة المكالمة والخلفيات",
                        subtitle = "خلفية الواردة والصادرة، 11 طريقة رد، وردود الرفض",
                        icon = Icons.Default.PhoneInTalk,
                        iconColor = SettingsBadgeColors.Indigo,
                        showDividerAfter = false,
                    ) { onNavigate(SettingsRoute.CALL_SCREEN) }
                }
            }
            item {
                SettingsSectionHeader("المظهر والتنظيم")
                SettingsGroupedCard {
                    SettingsNavRow(
                        title = "المظهر والتبويبات والوسوم",
                        subtitle = "السمة، الألوان، الخطوط، ترتيب التبويبات والوسوم",
                        icon = Icons.Default.Palette,
                        iconColor = SettingsBadgeColors.Purple,
                        showDividerAfter = false,
                    ) { onNavigate(SettingsRoute.APPEARANCE) }
                }
            }
            item {
                SettingsSectionHeader("الحماية والتواصل")
                SettingsGroupedCard {
                    SettingsNavRow(
                        title = "حظر المكالمات",
                        subtitle = "قائمة الحظر، فحص الإزعاج، المخفية والدولية",
                        icon = Icons.Default.Block,
                        iconColor = SettingsBadgeColors.Red,
                        showDividerAfter = true,
                    ) { onNavigate(SettingsRoute.CALL_BLOCKING) }
                    SettingsNavRow(
                        title = "تطبيقات التواصل الأخرى",
                        subtitle = "اختصارات واتساب وواتساب أعمال وتيليجرام",
                        icon = Icons.Default.Apps,
                        iconColor = SettingsBadgeColors.Teal,
                        showDividerAfter = false,
                    ) { onNavigate(SettingsRoute.OTHER_APPS) }
                }
            }
            item {
                SettingsSectionHeader("الأدوات والنظام")
                SettingsGroupedCard {
                    SettingsNavRow(
                        title = "الأدوات وشرائح SIM",
                        subtitle = "التسجيل، مكالمة وهمية، ردود الرفض، والرسائل",
                        icon = Icons.Default.SimCard,
                        iconColor = SettingsBadgeColors.Amber,
                        showDividerAfter = true,
                    ) { onNavigate(SettingsRoute.TOOLS_SIMS) }
                    SettingsNavRow(
                        title = "النظام والخصوصية",
                        subtitle = "الصلاحيات، القفل، النسخ الاحتياطي والتشخيص",
                        icon = Icons.Default.Settings,
                        iconColor = SettingsBadgeColors.Slate,
                        showDividerAfter = false,
                    ) { onNavigate(SettingsRoute.SYSTEM) }
                }
            }
            item {
                SettingsSectionHeader("معلومات التطبيق")
                SettingsGroupedCard {
                    SettingsNavRow(
                        title = "حول تطبيق الهاتف",
                        subtitle = "الإصدار $versionName • جميع المميزات مفتوحة ومجانية بالكامل",
                        icon = Icons.Default.Info,
                        iconColor = SettingsBadgeColors.Blue,
                        showDividerAfter = false,
                        onClick = { showAboutDialog = true },
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsSectionCard(
    title: String,
    subtitle: String? = null,
    cornerDp: Dp,
    icon: ImageVector? = null,
    initiallyExpanded: Boolean = true,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    showHeader: Boolean = true,
    content: @Composable () -> Unit,
) {
    var localExpanded by remember { mutableStateOf(initiallyExpanded) }
    val isExpanded = if (!showHeader) true else (expanded ?: localExpanded)
    val canToggle = expanded == null || onExpandedChange != null
    fun toggle() {
        if (!canToggle) return
        val next = !isExpanded
        if (onExpandedChange != null) onExpandedChange(next) else localExpanded = next
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerDp.coerceIn(16.dp, 24.dp)),
        color = settingsCardBg(),
        border = appCardBorder(alpha = 0.45f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showHeader) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (canToggle) Modifier.clickable { toggle() } else Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (icon != null) {
                        SettingsIconBadge(icon = icon, color = settingsAccent())
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (!subtitle.isNullOrBlank()) {
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (canToggle) {
                        Icon(
                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "طي القسم" else "توسيع القسم",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = settingsAccent(),
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedBorderColor = Color.Transparent,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}

@Composable
internal fun SettingsIntSliderRow(
    label: String,
    value: Int,
    range: IntRange,
    unit: String = "",
    onValueChange: (Int) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (unit.isNotEmpty()) "$value $unit" else "$value",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
        )
    }
}
