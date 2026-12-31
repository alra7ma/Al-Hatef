package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.ContactEntry
import com.example.data.model.ToolsDestination
import com.example.system.FakeCallReceiver
import com.example.system.FloatingPreviewMode
import com.example.system.FloatingPreviewOverlay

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
    allContacts: List<ContactEntry> = emptyList(),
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
    onOpenToolsDestination: (ToolsDestination) -> Unit = {},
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
    val backStack = rememberSaveable(
        saver = listSaver(
            save = { list -> list.map { it.name } },
            restore = { saved ->
                saved.mapNotNull { name -> runCatching { SettingsRoute.valueOf(name) }.getOrNull() }
                    .ifEmpty { listOf(SettingsRoute.MAIN) }
                    .toMutableStateList()
            },
        ),
    ) { mutableStateListOf(SettingsRoute.MAIN) }
    val routeStateHolder = rememberSaveableStateHolder()
    val currentRoute = backStack.lastOrNull() ?: SettingsRoute.MAIN
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var openPreviewSection by remember { mutableStateOf<FloatingPreviewMode?>(null) }
    val isFloatingShowing by FloatingPreviewOverlay.isShowing.collectAsStateWithLifecycle()
    val cardCorner = settings.cardCornerRadiusDp.coerceIn(12, 28).dp

    fun navigate(route: SettingsRoute) {
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    fun goBack() {
        if (backStack.size > 1) {
            val popped = backStack.removeAt(backStack.lastIndex)
            routeStateHolder.removeState(popped.name)
        }
    }

    BackHandler(enabled = backStack.size > 1 || searchQuery.isNotBlank()) {
        if (backStack.size > 1) goBack() else searchQuery = ""
    }

    fun openFloatingFor(section: FloatingPreviewMode) {
        openPreviewSection = section
        if (hasOverlayPerm) {
            FloatingPreviewOverlay.show(
                context = context,
                mode = section,
                settings = settings,
                onClose = { openPreviewSection = null },
                onAnswerStyleChanged = if (section == FloatingPreviewMode.INCALL) {
                    { style -> onUpdateSettings { it.copy(answerStyle = style) } }
                } else {
                    null
                },
            )
        }
    }

    LaunchedEffect(settings) { FloatingPreviewOverlay.updateSettings(settings) }
    LaunchedEffect(hasOverlayPerm, openPreviewSection) {
        val target = openPreviewSection
        if (hasOverlayPerm && target != null && !isFloatingShowing) {
            FloatingPreviewOverlay.show(
                context = context,
                mode = target,
                settings = settings,
                onClose = { openPreviewSection = null },
                onAnswerStyleChanged = if (target == FloatingPreviewMode.INCALL) {
                    { style -> onUpdateSettings { it.copy(answerStyle = style) } }
                } else {
                    null
                },
            )
        }
    }
    LaunchedEffect(currentRoute) {
        if (
            currentRoute != SettingsRoute.KEYPAD &&
            currentRoute != SettingsRoute.APPEARANCE
        ) {
            openPreviewSection = null
            FloatingPreviewOverlay.hide()
        }
    }
    DisposableEffect(Unit) { onDispose { FloatingPreviewOverlay.hide() } }

    val searchIndex = remember { buildSettingsSearchIndex() }

    Surface(modifier = Modifier.fillMaxSize(), color = settingsScreenBg()) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(90)) },
            label = "settings_nav",
        ) { route ->
            routeStateHolder.SaveableStateProvider(key = route.name) {
                when (route) {
                SettingsRoute.MAIN -> SettingsMainHomePage(
                    settings = settings,
                    isDefaultDialer = isDefaultDialer,
                    isScreeningHolder = isScreeningHolder,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    searchIndex = searchIndex,
                    onNavigate = ::navigate,
                    onOpenToolsDestination = onOpenToolsDestination,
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
                    onOpenIncoming = { navigate(SettingsRoute.CALL_SCREEN_INCOMING) },
                    onOpenActive = { navigate(SettingsRoute.CALL_SCREEN_ACTIVE) },
                    onOpenOutgoing = { navigate(SettingsRoute.CALL_SCREEN_OUTGOING) },
                    onOpenCallPreview = onOpenCallPreview,
                    onOpenButtonOrder = { navigate(SettingsRoute.CALL_BUTTON_ORDER) },
                    onOpenAnswerStyle = { navigate(SettingsRoute.ANSWER_STYLE) },
                    onOpenQuickReject = { navigate(SettingsRoute.QUICK_REJECT_REPLIES) },
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALL_SCREEN_INCOMING -> IncomingCallAppearancePage(
                    settings = settings,
                    onBack = ::goBack,
                    onOpenAnswerStyle = { navigate(SettingsRoute.ANSWER_STYLE) },
                    onOpenQuickReject = { navigate(SettingsRoute.QUICK_REJECT_REPLIES) },
                    onShowMessage = onShowMessage,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALL_SCREEN_ACTIVE -> ActiveCallAppearancePage(
                    settings = settings,
                    hasOverlayPerm = hasOverlayPerm,
                    onRequestOverlayPerm = onRequestOverlayPerm,
                    onOpenButtonOrder = { navigate(SettingsRoute.CALL_BUTTON_ORDER) },
                    onShowMessage = onShowMessage,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALL_SCREEN_OUTGOING -> OutgoingCallAppearancePage(
                    settings = settings,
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
                SettingsRoute.CONTACTS_SETTINGS -> ContactsSettingsPage(
                    settings = settings,
                    cornerDp = cardCorner,
                    onAddTag = onAddTag,
                    onRenameTag = onRenameTag,
                    onDeleteTag = onDeleteTag,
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
                    onOpenCallRecordings = { onOpenToolsDestination(ToolsDestination.CALL_RECORDINGS) },
                    onClearCallLogs = onClearCallLogs,
                    onShowMessage = onShowMessage,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALL_RECORDINGS -> CallRecordingsPage(
                    settings = settings,
                    allContacts = allContacts,
                    onUpdateSettings = onUpdateSettings,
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
    onOpenToolsDestination: (ToolsDestination) -> Unit,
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

    val filtered = remember(query, searchIndex) { filterSettingsSearchEntries(searchIndex, query) }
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
        item { SettingsPageHeader(title = "الإعدادات", subtitle = "كل إعداد في مكانه الواضح دون تكرار") }
        item { SettingsSearchBar(query = query, onQueryChange = onQueryChange, placeholder = "ابحث عن أي إعداد أو ميزة...") }
        if (query.isNotBlank()) {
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
                                valueText = entry.category,
                                icon = entry.icon,
                                iconColor = entry.color,
                                showDividerAfter = idx < filtered.lastIndex,
                                onClick = {
                                    onQueryChange("")
                                    val toolsTarget = entry.targetToolsDest
                                    if (toolsTarget != null) onOpenToolsDestination(toolsTarget)
                                    else onNavigate(entry.route)
                                },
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
                    onOpenCallerAnnouncement = { onOpenToolsDestination(ToolsDestination.CALLER_ANNOUNCEMENT) },
                )
            }
            item {
                SettingsSectionHeader("المكالمات وشاشة الاتصال")
                SettingsGroupedCard {
                    SettingsNavRow("الرد على المكالمات", "نمط الرد، الرد برسالة، تذكير، إسكات", icon = Icons.Default.Call, iconColor = SettingsBadgeColors.Green, showDividerAfter = true) { onNavigate(SettingsRoute.ANSWERING) }
                    SettingsNavRow("النغمة والاهتزاز والفلاش", "نغمة الرنين، الاهتزاز، وميض الفلاش", icon = Icons.Default.NotificationsActive, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true) { onNavigate(SettingsRoute.RINGTONE_VIBRATION) }
                    SettingsNavRow("شاشة المكالمة والخلفيات", "الواردة، الجارية، والصادرة مع معاينة خاصة لكل حالة", icon = Icons.Default.PhoneInTalk, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true) { onNavigate(SettingsRoute.CALL_SCREEN) }
                    SettingsNavRow("سجل المكالمات ومظهره", "التجميع، التفاصيل، السحب، والزر العائم مع معاينة حية", icon = Icons.Default.History, iconColor = SettingsBadgeColors.Blue, showDividerAfter = true) { onNavigate(SettingsRoute.RECENTS_CALLING) }
                    SettingsNavRow("جهات الاتصال ومظهرها", "العرض الشبكي أو القائمة، بطاقتي، الوسوم والأحجام مع معاينة حية", icon = Icons.Default.People, iconColor = SettingsBadgeColors.Coral, showDividerAfter = true) { onNavigate(SettingsRoute.CONTACTS_SETTINGS) }
                    SettingsNavRow("لوحة الأرقام ومظهرها", "رمز زر الاتصال، أزرار الشريحتين، الأحرف T9 مع معاينة حية", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Teal, showDividerAfter = false) { onNavigate(SettingsRoute.KEYPAD) }
                }
            }
            item {
                SettingsSectionHeader("الرسائل والشرائح والأدوات")
                SettingsGroupedCard {
                    SettingsNavRow("شرائح SIM والرسائل والأدوات", "الشريحة الرئيسية، التسميات والألوان، الرسائل والمكالمة الوهمية", icon = Icons.Default.SimCard, iconColor = SettingsBadgeColors.Amber, showDividerAfter = false) { onNavigate(SettingsRoute.TOOLS_SIMS) }
                }
            }
            item {
                SettingsSectionHeader("المظهر والتنظيم")
                SettingsGroupedCard {
                    SettingsNavRow("المظهر والتبويبات والوسوم", "السمة والألوان، الخطوط، سلوك الأسماء، تبويب البداية والوسوم", icon = Icons.Default.Palette, iconColor = SettingsBadgeColors.Purple, showDividerAfter = false) { onNavigate(SettingsRoute.APPEARANCE) }
                }
            }
            item {
                SettingsSectionHeader("الحماية والتواصل")
                SettingsGroupedCard {
                    SettingsNavRow("حظر المكالمات", "قائمة الحظر، فحص الإزعاج، المخفية والدولية", icon = Icons.Default.Block, iconColor = SettingsBadgeColors.Red, showDividerAfter = true) { onNavigate(SettingsRoute.CALL_BLOCKING) }
                    SettingsNavRow("تطبيقات التواصل الأخرى", "اختصارات واتساب وواتساب أعمال وتيليجرام", icon = Icons.Default.Apps, iconColor = SettingsBadgeColors.Teal, showDividerAfter = false) { onNavigate(SettingsRoute.OTHER_APPS) }
                }
            }
            item {
                SettingsSectionHeader("النظام والمعلومات")
                SettingsGroupedCard {
                    SettingsNavRow("النظام والخصوصية والنسخ الاحتياطي", "الصلاحيات، القفل والخزينة، النسخ الاحتياطي والتشخيص", icon = Icons.Default.Settings, iconColor = SettingsBadgeColors.Slate, showDividerAfter = true) { onNavigate(SettingsRoute.SYSTEM) }
                    SettingsNavRow("حول تطبيق الهاتف", "الإصدار $versionName • جميع المميزات مجانية بالكامل", icon = Icons.Default.Info, iconColor = SettingsBadgeColors.Blue, showDividerAfter = false) { showAboutDialog = true }
                }
            }
        }
    }
}

