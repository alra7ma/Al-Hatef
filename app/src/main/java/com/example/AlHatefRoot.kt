package com.example

import android.Manifest
import android.os.Build
import android.telecom.Call
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.call.ActiveCallUiState
import com.example.call.InCallScreen
import com.example.data.model.AppTab
import com.example.data.model.ToolsDestination
import com.example.system.FloatingPreviewOverlay
import com.example.ui.components.AlHatefBottomBar
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.KeypadScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.settings.SettingsTabScreen
import com.example.ui.viewmodel.AlHatefViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AlHatefRoot(
    app: AlHatefApp,
    viewModel: AlHatefViewModel,
    onExitApp: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val stateHolder = rememberSaveableStateHolder()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val toolsDest by viewModel.toolsDest.collectAsStateWithLifecycle()
    val dialInput by viewModel.dialInput.collectAsStateWithLifecycle()
    val clipboardPhone by viewModel.clipboardPhone.collectAsStateWithLifecycle()
    val clipboardPhones by viewModel.clipboardPhones.collectAsStateWithLifecycle()
    val lockedContactPrompt by viewModel.lockedContactPrompt.collectAsStateWithLifecycle()
    val redialCountdown by viewModel.redialCountdown.collectAsStateWithLifecycle()
    val keypadMatches by viewModel.keypadMatches.collectAsStateWithLifecycle()
    val keypadMatchItems by viewModel.keypadMatchItems.collectAsStateWithLifecycle()
    val allContacts by viewModel.allContacts.collectAsStateWithLifecycle()
    val allCallLogs by viewModel.allCallLogs.collectAsStateWithLifecycle()
    val callCounts by viewModel.callCountsBySuffix.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val duplicates by viewModel.duplicateGroups.collectAsStateWithLifecycle()
    val sims by viewModel.sims.collectAsStateWithLifecycle()
    val hasContactsPerm by viewModel.hasContactsPerm.collectAsStateWithLifecycle()
    val hasCallLogPerm by viewModel.hasCallLogPerm.collectAsStateWithLifecycle()
    val isDefaultDialer by viewModel.isDefaultDialer.collectAsStateWithLifecycle()
    val isDefaultSms by viewModel.isDefaultSms.collectAsStateWithLifecycle()
    val smsThreads by viewModel.smsThreads.collectAsStateWithLifecycle()
    val activeThreadAddress by viewModel.activeThreadAddress.collectAsStateWithLifecycle()
    val activeThreadMessages by viewModel.activeThreadMessages.collectAsStateWithLifecycle()
    val smsExtras by viewModel.smsExtras.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val isRecentsUnlocked by viewModel.isRecentsUnlocked.collectAsStateWithLifecycle()
    val isDecoyMode by viewModel.isDecoyMode.collectAsStateWithLifecycle()
    val selectedContact by viewModel.selectedContact.collectAsStateWithLifecycle()
    val pendingConfirm by viewModel.pendingConfirmCall.collectAsStateWithLifecycle()
    val recentsFilter by viewModel.recentsFilter.collectAsStateWithLifecycle()
    val recentsQuery by viewModel.recentsQuery.collectAsStateWithLifecycle()
    val contactsQuery by viewModel.contactsQuery.collectAsStateWithLifecycle()
    val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
    val blockedRules by viewModel.blockedRules.collectAsStateWithLifecycle()
    val blockedEvents by viewModel.blockedEvents.collectAsStateWithLifecycle()
    val callNotes by viewModel.callNotes.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val speedDial by viewModel.speedDial.collectAsStateWithLifecycle()
    val quickReplies by viewModel.quickReplies.collectAsStateWithLifecycle()
    val ussdCodes by viewModel.ussdCodes.collectAsStateWithLifecycle()
    val automationRules by viewModel.automationRules.collectAsStateWithLifecycle()
    val campaignItems by viewModel.campaignItems.collectAsStateWithLifecycle()
    val emergencyCard by viewModel.emergencyCard.collectAsStateWithLifecycle()
    val customGroups by viewModel.customGroups.collectAsStateWithLifecycle()
    val callScripts by viewModel.callScripts.collectAsStateWithLifecycle()
    var currentRingerMode by remember { mutableIntStateOf(viewModel.telecom.getRingerMode()) }
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_RESUME) { resumeTick++; currentRingerMode = viewModel.telecom.getRingerMode() } }
        lifecycleOwner.lifecycle.addObserver(obs); onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(Unit) { viewModel.snackbar.collect { msg -> snackbarHostState.showSnackbar(msg) } }
    LaunchedEffect(allCallLogs, allContacts) { FloatingPreviewOverlay.updateRealData(allCallLogs, allContacts) }

    val homeTab = remember(settings.tabOrderCsv, settings.hiddenTabsCsv) {
        val visible = settings.visibleTabs().filter { it != AppTab.SETTINGS && it != AppTab.KEYPAD }
        if (AppTab.RECENTS in visible) AppTab.RECENTS else visible.firstOrNull() ?: AppTab.RECENTS
    }
    var lastTabBeforeKeypad by rememberSaveable { mutableStateOf(AppTab.RECENTS.name) }
    BackHandler {
        when {
            selectedTab == AppTab.TOOLS && toolsDest != ToolsDestination.HUB -> viewModel.goBackFromTools()
            selectedTab == AppTab.MESSAGES && activeThreadAddress != null -> viewModel.openSmsThread(null)
            selectedTab == AppTab.KEYPAD -> viewModel.setTab(runCatching { AppTab.valueOf(lastTabBeforeKeypad) }.getOrDefault(homeTab))
            selectedTab != homeTab -> viewModel.setTab(homeTab)
            else -> onExitApp()
        }
    }

    val corePermissions = remember {
        val base = listOf(
            Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.READ_CALL_LOG, Manifest.permission.WRITE_CALL_LOG,
            Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_SMS, Manifest.permission.SEND_SMS,
            Manifest.permission.RECEIVE_SMS, Manifest.permission.CAMERA,
        )
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) base + Manifest.permission.POST_NOTIFICATIONS else base).toTypedArray()
    }
    val overlayPerm = rememberOverlayPermissionState(app)
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.refreshSystemData(); overlayPerm.launchIfArmed()
    }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { viewModel.refreshSystemData() }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun safeLaunchPerms() {
        runCatching { permLauncher.launch(corePermissions) }
            .onFailure { viewModel.showMessage("تعذر فتح طلب الصلاحيات على هذا الجهاز") }
    }
    fun safeLaunchRole(intent: android.content.Intent?, fallbackMsg: String) {
        if (intent == null) {
            viewModel.showMessage(fallbackMsg)
            return
        }
        runCatching { roleLauncher.launch(intent) }
            .onFailure { viewModel.showMessage(fallbackMsg) }
    }
    fun scheduleReminderSafe(name: String, phone: String, title: String, dueAt: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !viewModel.telecom.hasNotificationsPermission()) {
            runCatching { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
        viewModel.addReminder(name, phone, title, dueAt)
    }
    val requestDialerRole = {
        safeLaunchRole(viewModel.telecom.createRequestDefaultDialerIntent(), "تعذر فتح طلب التطبيق الافتراضي")
    }
    val requestSmsRole = {
        safeLaunchRole(viewModel.telecom.createRequestDefaultSmsIntent(), "تعذر فتح طلب تطبيق الرسائل الافتراضي")
    }

    var pendingExportContent by remember { mutableStateOf("") }
    val createDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val contentToWrite = pendingExportContent
        pendingExportContent = ""
        if (uri != null && contentToWrite.isNotBlank()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        app.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(contentToWrite.toByteArray(Charsets.UTF_8))
                        } ?: error("null output stream")
                    }.isSuccess
                }
                viewModel.showMessage(if (ok) "تم حفظ الملف بنجاح" else "تعذر حفظ الملف")
            }
        }
    }

    var importMode by rememberSaveable { mutableStateOf("json") }
    var pendingBackupPassword by remember { mutableStateOf("") }
    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val mode = importMode
        val password = pendingBackupPassword
        pendingBackupPassword = ""
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    }
                }
                result.onSuccess { content ->
                    when (mode) {
                        "vcf" -> viewModel.importVcf(content)
                        "csv" -> viewModel.importContactsCsv(content)
                        else -> viewModel.restoreJsonBackup(content, password)
                    }
                }.onFailure { viewModel.showMessage("تعذر قراءة الملف") }
            }
        }
    }

    if (!settings.onboardingDone) {
        OnboardingScreen { profileId, _ ->
            viewModel.updateSettings {
                it.copy(onboardingDone = true, userProfileMode = profileId, elderlyMode = profileId == "simple", startTab = AppTab.RECENTS)
            }
            viewModel.setTab(AppTab.RECENTS)
        }
        return
    }
    if (isLocked) {
        PinLockOverlay(
            initialLockoutSec = viewModel.pinLockoutRemainingSec(),
            remainingLockoutSecProvider = { viewModel.pinLockoutRemainingSec() },
            onVerify = { pin -> viewModel.verifyPin(pin) },
        )
        return
    }
    if (selectedTab == AppTab.TOOLS && toolsDest == ToolsDestination.CALL_PREVIEW) {
        BackHandler { viewModel.goBackFromTools() }
        InCallScreen(
            state = ActiveCallUiState(
                hasCall = true,
                number = "01022360003",
                callerName = "الرحمة للألوميتال - أحمد قطب",
                callState = Call.STATE_ACTIVE,
                isIncoming = false,
            ),
            isPreview = true,
            app = app,
            settings = settings,
            onClose = { viewModel.goBackFromTools() },
        )
        return
    }

    val iconMap = remember { mapOf(
        AppTab.FAVORITES to (Icons.Filled.Star to Icons.Outlined.StarOutline), AppTab.RECENTS to (Icons.Filled.Call to Icons.Outlined.Call),
        AppTab.CONTACTS to (Icons.Filled.People to Icons.Outlined.People),
        AppTab.MESSAGES to (Icons.Filled.Sms to Icons.Outlined.Sms), AppTab.TOOLS to (Icons.Filled.GridView to Icons.Outlined.GridView),
        AppTab.SETTINGS to (Icons.Filled.Settings to Icons.Outlined.Settings),
    ) }
    val navItems = remember(settings.tabOrderCsv, settings.hiddenTabsCsv) {
        settings.visibleTabs().filter { it != AppTab.SETTINGS && it != AppTab.KEYPAD }.map { tab ->
            val p = iconMap[tab] ?: (Icons.Filled.GridView to Icons.Outlined.GridView); Triple(tab, p.first, p.second)
        }
    }
    val moveTab: (AppTab, Int) -> Unit = remember(settings.tabOrderCsv, settings.hiddenTabsCsv) {
        { tab, delta ->
            val ordered = settings.orderedTabs().toMutableList()
            val visible = settings.visibleTabs().filter { it != AppTab.SETTINGS && it != AppTab.KEYPAD }
            val visIdx = visible.indexOf(tab)
            val targetVisIdx = visIdx + delta
            if (visIdx >= 0 && targetVisIdx in visible.indices) {
                val swapTab = visible[targetVisIdx]; val a = ordered.indexOf(tab); val b = ordered.indexOf(swapTab)
                if (a >= 0 && b >= 0) {
                    ordered[a] = swapTab; ordered[b] = tab
                    viewModel.updateSettings { it.copy(tabOrderCsv = ordered.joinToString(",") { t -> t.name }) }
                }
            }
        }
    }
    val showKeypadFab = selectedTab == AppTab.RECENTS || selectedTab == AppTab.FAVORITES || selectedTab == AppTab.CONTACTS

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val isExpanded = maxWidth >= 600.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButtonPosition = FabPosition.End,
            floatingActionButton = {
                if (showKeypadFab) {
                    FloatingActionButton(
                        onClick = { lastTabBeforeKeypad = selectedTab.name; viewModel.setTab(AppTab.KEYPAD) },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(60.dp).testTag("fab_open_keypad"),
                    ) {
                        Icon(Icons.Filled.Dialpad, contentDescription = "لوحة الأرقام", modifier = Modifier.size(26.dp))
                    }
                }
            },
            bottomBar = {
                if (!isExpanded && !(selectedTab == AppTab.TOOLS && toolsDest != ToolsDestination.HUB)) {
                    AlHatefBottomBar(
                        items = navItems,
                        selectedTab = selectedTab,
                        onSelect = { viewModel.setTab(it) },
                        onMoveTab = moveTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (isExpanded) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.setTab(tab) },
                                icon = { Icon(if (selected) filledIcon else outlinedIcon, contentDescription = null) },
                                label = { Text(tab.labelAr) },
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = selectedTab to toolsDest,
                        transitionSpec = { fadeIn(tween(110)) togetherWith fadeOut(tween(80)) },
                        label = "main_content",
                    ) { (tab, dest) ->
                        val stateKey = if (tab == AppTab.TOOLS) "${tab.name}_${dest.name}" else tab.name
                        stateHolder.SaveableStateProvider(key = stateKey) {
                            when (tab) {
                                AppTab.KEYPAD -> KeypadScreen(
                                    input = dialInput, matches = keypadMatches, matchItems = keypadMatchItems,
                                    clipboardPhone = clipboardPhone, clipboardPhones = clipboardPhones,
                                    speedDial = if (isDecoyMode) emptyList() else speedDial, sims = sims, settings = settings,
                                    lastCallLogNumber = allCallLogs.firstOrNull { it.number.isNotBlank() }?.number.orEmpty(),
                                    isDefaultDialer = isDefaultDialer,
                                    onRequestDialerRole = requestDialerRole,
                                    onActivatePrayerMode = { viewModel.activatePrayerMode(it) },
                                    onRestorePrayerMode = { viewModel.restorePrayerMode() },
                                    onAppend = { viewModel.appendDialDigit(it) },
                                    onDelete = { viewModel.deleteDialDigit() },
                                    onClear = { viewModel.clearDialInput() },
                                    onReplaceInput = { viewModel.updateDialInput(it) },
                                    onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                    onAutoRedial = { num, sim -> viewModel.startAutoRedial(num, sim) },
                                    onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
                                    onSms = { viewModel.telecom.openSms(it, simSlot = settings.defaultSmsSim) },
                                    onAddContact = { name, phone -> viewModel.addContact(name = name, phone = phone) },
                                    onContactClick = { viewModel.openContactDetail(it) },
                                    onDismissClipboard = { viewModel.dismissClipboard() },
                                    onCopy = { viewModel.telecom.copyToClipboard("phone", it); viewModel.showMessage("تم نسخ الرقم") },
                                    onOpenUssd = { viewModel.openTools(ToolsDestination.TEMPLATES_USSD) },
                                    onOpenSettings = { viewModel.setTab(AppTab.SETTINGS) },
                                )
                                AppTab.RECENTS -> if (settings.pinEnabled && settings.appPinHash.isNotBlank() && settings.lockRecentsOnly && !isRecentsUnlocked) {
                                    PinLockOverlay(
                                        initialLockoutSec = viewModel.pinLockoutRemainingSec(),
                                        remainingLockoutSecProvider = { viewModel.pinLockoutRemainingSec() },
                                        onVerify = { pin -> viewModel.verifyPin(pin) },
                                    )
                                } else RecentsScreen(
                                    logs = allCallLogs, hasPermission = hasCallLogPerm,
                                    isDefaultDialer = isDefaultDialer, onRequestDialerRole = requestDialerRole,
                                    filter = recentsFilter, query = recentsQuery, settings = settings,
                                    onRequestPermission = { safeLaunchPerms() },
                                    onFilterChange = { viewModel.setRecentsFilter(it) },
                                    onQueryChange = { viewModel.setRecentsQuery(it) },
                                    onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                    onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
                                    onSms = { viewModel.telecom.openSms(it, simSlot = settings.defaultSmsSim) },
                                    onCopy = { viewModel.telecom.copyToClipboard("phone", it); viewModel.showMessage("تم نسخ الرقم") },
                                    onBlock = { viewModel.blockNumber(it) },
                                    onTogglePin = { viewModel.toggleCallPin(it) },
                                    onToggleStar = { viewModel.toggleCallStar(it) },
                                    onMarkCallbackDone = { log, done -> viewModel.markCallbackDone(log, done) },
                                    onDeleteLog = { viewModel.deleteCallLog(it) },
                                    onAddNote = { num, note -> viewModel.addCallNote(num, note) },
                                    onAddReminder = { n, p, t, due -> scheduleReminderSafe(n, p, t, due) },
                                    onClearAll = { viewModel.clearAllCallLogs() },
                                    onExportCsv = { scope.launch { pendingExportContent = withContext(Dispatchers.IO) { viewModel.buildCsvExport() }; runCatching { createDocLauncher.launch("alhatef_call_log.csv") }.onFailure { pendingExportContent = ""; viewModel.showMessage("لا يوجد تطبيق لحفظ الملفات") } } },
                                    onMarkAllMissedDone = { viewModel.markAllMissedDone() }, onOpenKeypad = { viewModel.setTab(AppTab.KEYPAD) },
                                    onOpenSettings = { viewModel.setTab(AppTab.SETTINGS) },
                                )
                                AppTab.CONTACTS -> ContactsScreen(
                                    contacts = allContacts, callCounts = callCounts, hasPermission = hasContactsPerm,
                                    query = contactsQuery, selectedTag = selectedTag, duplicateCount = duplicates.size, settings = settings,
                                    onRequestPermission = { safeLaunchPerms() },
                                    onQueryChange = { viewModel.setContactsQuery(it) },
                                    onTagSelect = { viewModel.setSelectedTag(it) },
                                    onToggleGrid = { viewModel.updateSettings { it.copy(showContactGrid = !it.showContactGrid) } },
                                    onOpenDuplicates = { viewModel.openTools(ToolsDestination.DUPLICATES_CLEANER) },
                                    onOpenContact = { viewModel.openContactDetail(it) },
                                    onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                    onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
                                    onAddContact = { name, phone, sec, email, org, job, addr, bday, note, tag, photo, expHrs ->
                                        viewModel.addContact(name, phone, sec, email, org, job, addr, bday, note, tag, photo, true, expHrs)
                                    },
                                    onExportVcf = { scope.launch { pendingExportContent = withContext(Dispatchers.IO) { viewModel.buildVcfExport() }; runCatching { createDocLauncher.launch("alhatef_contacts.vcf") }.onFailure { pendingExportContent = ""; viewModel.showMessage("لا يوجد تطبيق لحفظ الملفات") } } },
                                    onOpenSettings = { viewModel.setTab(AppTab.SETTINGS) },
                                    onOpenMyCard = { viewModel.openTools(ToolsDestination.MY_CARD_QR) },
                                )
                                AppTab.FAVORITES -> FavoritesScreen(
                                    contacts = allContacts, callLogs = allCallLogs, speedDial = if (isDecoyMode) emptyList() else speedDial,
                                    stats = stats, emergencyCard = if (isDecoyMode) null else emergencyCard, settings = settings,
                                    onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                    onOpenContact = { viewModel.openContactDetail(it) },
                                    onSaveSpeedDial = { p, s, l, num -> viewModel.setSpeedDial(p, s, l, num) },
                                    onDeleteSpeedDial = { viewModel.deleteSpeedDial(it) },
                                    onOpenEmergency = { viewModel.openTools(ToolsDestination.EMERGENCY_CARD) },
                                    onAddFavoritePage = {
                                        val next = (settings.favoritePagesCount + 1).coerceAtMost(10)
                                        val names = settings.favoritePageNames().toMutableList()
                                        while (names.size < next) names.add("صفحة ${names.size + 1}")
                                        viewModel.updateSettings { it.copy(favoritePagesCount = next, favoritePageNamesCsv = names.joinToString(",")) }
                                    },
                                    onRenameFavoritePage = { pageIdx, newName ->
                                        val names = settings.favoritePageNames().toMutableList()
                                        if (pageIdx in 1..names.size && newName.isNotBlank()) {
                                            names[pageIdx - 1] = newName.replace(",", " ").trim()
                                            viewModel.updateSettings { it.copy(favoritePageNamesCsv = names.joinToString(",")) }
                                        }
                                    },
                                    onDeleteFavoritePage = { pageIdx ->
                                        val names = settings.favoritePageNames().toMutableList()
                                        if (names.size > 1 && pageIdx in 1..names.size) {
                                            names.removeAt(pageIdx - 1)
                                            viewModel.deleteSpeedDialPage(pageIdx)
                                            viewModel.updateSettings { it.copy(favoritePagesCount = names.size, favoritePageNamesCsv = names.joinToString(",")) }
                                            viewModel.showMessage("تم حذف الصفحة وإعادة ترقيم الصفحات")
                                        }
                                    },
                                )
                                AppTab.MESSAGES -> MessagesScreen(
                                    contacts = allContacts, recentLogs = allCallLogs, callCounts = callCounts,
                                    quickReplies = quickReplies, customGroups = if (isDecoyMode) emptyList() else customGroups,
                                    smsThreads = if (isDecoyMode) emptyList() else smsThreads, activeThreadAddress = if (isDecoyMode) null else activeThreadAddress,
                                    activeThreadMessages = if (isDecoyMode) emptyList() else activeThreadMessages,
                                    smsExtras = smsExtras, isDefaultSmsApp = isDefaultSms,
                                    settings = settings, onRequestDefaultSms = requestSmsRole,
                                    onOpenThread = { viewModel.openSmsThread(it) },
                                    onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                    onUpdateSmsSim = { slot -> viewModel.updateSettings { it.copy(defaultSmsSim = slot) } },
                                    onSendSms = { num, body, sim -> viewModel.sendSms(num, body, sim) },
                                    onSendGroupSms = { nums, body, sim -> viewModel.telecom.openGroupSms(nums, body, sim) },
                                    onOpenWhatsApp = { num, body, biz -> viewModel.telecom.openWhatsApp(num, body, biz) },
                                    onOpenTelegram = { viewModel.telecom.openTelegram(it) },
                                    onAddQuickReply = { t, b, c -> viewModel.addQuickReply(t, b, c) },
                                    onDeleteQuickReply = { viewModel.deleteQuickReply(it) },
                                    onCopy = { viewModel.telecom.copyToClipboard("message", it); viewModel.showMessage("تم نسخ النص") },
                                    onShare = { viewModel.telecom.shareText("رسالة", it) },
                                    onToggleStarMessage = { viewModel.smsActions.toggleStarMessage(it) },
                                    onSetStarredForMessages = { ids, starred -> viewModel.smsActions.setStarredForMessages(ids, starred) },
                                    onDeleteMessages = { viewModel.smsActions.deleteMessages(it) },
                                    onBlockNumbers = { nums -> nums.forEach { viewModel.blockNumber(it) } },
                                    onCheckStarredInThreads = { addrs -> viewModel.smsActions.findStarredInThreads(addrs) },
                                    onDeleteThreads = { addrs, inc -> viewModel.smsActions.deleteThreads(addrs, inc) },
                                    onArchiveThreads = { addrs, arch -> viewModel.smsActions.archiveThreads(addrs, arch) },
                                    onPinThreads = { addrs, pin -> viewModel.smsActions.pinThreads(addrs, pin) },
                                    onMarkThreadsUnread = { addrs -> viewModel.smsActions.markThreadsUnread(addrs) },
                                    onSaveQuickSlot = { i, n, p, u -> viewModel.smsActions.saveQuickSlot(i, n, p, u) },
                                    onSwapQuickSlots = { f, t -> viewModel.smsActions.swapQuickSlots(f, t) },
                                    onClearQuickSlot = { i -> viewModel.smsActions.clearQuickSlot(i) },
                                    onExportSmsBackup = {
                                        scope.launch {
                                            val json = com.example.system.SmsArchiveHelper.exportAllSmsJson(app)
                                            if (json.isBlank()) {
                                                viewModel.showMessage("لا توجد رسائل متاحة للتصدير أو تنقص صلاحية القراءة")
                                            } else {
                                                val fileName = "alhatef_sms_backup.json"
                                                val savedUri = if (settings.backupsFolderUri.isNotBlank()) {
                                                    withContext(Dispatchers.IO) {
                                                        com.example.util.SafFolderHelper.saveTextToFolder(app, settings.backupsFolderUri, fileName, "application/json", json)
                                                    }
                                                } else null
                                                if (savedUri != null) {
                                                    viewModel.showMessage("تم حفظ نسخة الرسائل في المجلد المختار")
                                                } else {
                                                    pendingExportContent = json
                                                    runCatching { createDocLauncher.launch(fileName) }.onFailure { pendingExportContent = ""; viewModel.showMessage("لا يوجد تطبيق لحفظ الملفات") }
                                                }
                                            }
                                        }
                                    },
                                    onShowMessage = { viewModel.showMessage(it) },
                                )
                                AppTab.SETTINGS -> {
                                    val hasCallPhonePerm = remember(resumeTick, hasContactsPerm, hasCallLogPerm, isDefaultDialer) { viewModel.telecom.hasCallPhonePermission() }
                                    val isScreeningHolder = remember(resumeTick, hasContactsPerm, isDefaultDialer, isDefaultSms) { viewModel.telecom.isCallScreeningHolder() }
                                    SettingsTabScreen(
                                        settings = settings, hasContactsPerm = hasContactsPerm, hasCallLogPerm = hasCallLogPerm,
                                        hasCallPhonePerm = hasCallPhonePerm, isDefaultDialer = isDefaultDialer, isDefaultSms = isDefaultSms,
                                        isScreeningHolder = isScreeningHolder, hasOverlayPerm = overlayPerm.hasPermission, onRequestOverlayPerm = overlayPerm.request,
                                        quickReplies = quickReplies.filter { it.category == "رفض" }.map { it.body },
                                        onSaveQuickRejectReplies = { viewModel.saveQuickRejectReplies(it) },
                                        onOpenBlocklist = { viewModel.openTools(ToolsDestination.BLOCKLIST) },
                                        onOpenSpeedDial = { viewModel.setTab(AppTab.FAVORITES) },
                                        onOpenNotesHub = { viewModel.openTools(ToolsDestination.NOTES_HUB) },
                                        onOpenDiagnostics = { viewModel.openTools(ToolsDestination.DIAGNOSTICS_BACKUP) },
                                        onClearCallLogs = { viewModel.clearAllCallLogs() }, onShowMessage = { viewModel.showMessage(it) },
                                        onUpdateSettings = { viewModel.updateSettings(it) }, onPinTab = { viewModel.pinTabToHome(it) },
                                        onAddTag = { viewModel.addCustomTag(it) }, onRenameTag = { o, n -> viewModel.renameCustomTag(o, n) }, onDeleteTag = { viewModel.deleteCustomTag(it) },
                                        onOpenCallPreview = { viewModel.openTools(ToolsDestination.CALL_PREVIEW) }, onOpenPrivacyVault = { viewModel.openTools(ToolsDestination.PRIVACY_VAULT) },
                                        onRequestPerms = { safeLaunchPerms() }, onRequestDialerRole = requestDialerRole, onRequestSmsRole = requestSmsRole,
                                        onRequestScreeningRole = { safeLaunchRole(viewModel.telecom.createRequestCallScreeningIntent(), "تعذر فتح طلب خدمة الحظر") },
                                        onTestFlash = { scope.launch(Dispatchers.IO) { viewModel.telecom.blinkFlash(3) } }, onTestTts = { viewModel.telecom.speakArabic("تجربة نطق اسم المتصل من تطبيق الهاتف") },
                                        onExportBackup = {
                                            scope.launch {
                                                val out = viewModel.buildJsonBackup("")
                                                if (out.isNotBlank()) {
                                                    val savedUri = if (settings.backupsFolderUri.isNotBlank()) {
                                                        withContext(Dispatchers.IO) {
                                                            com.example.util.SafFolderHelper.saveTextToFolder(app, settings.backupsFolderUri, "alhatef_backup.json", "application/json", out)
                                                        }
                                                    } else null
                                                    if (savedUri != null) {
                                                        viewModel.showMessage("تم حفظ النسخة الاحتياطية في المجلد المختار")
                                                    } else {
                                                        pendingExportContent = out
                                                        runCatching { createDocLauncher.launch("alhatef_backup.json") }.onFailure { pendingExportContent = ""; viewModel.showMessage("لا يوجد تطبيق لحفظ الملفات") }
                                                    }
                                                }
                                            }
                                        },
                                        onImportBackup = { importMode = "json"; pendingBackupPassword = ""; runCatching { openDocLauncher.launch(arrayOf("application/json", "*/*")) }.onFailure { viewModel.showMessage("لا يوجد تطبيق لاختيار الملفات") } },
                                        onExportVcf = { scope.launch { val out = withContext(Dispatchers.IO) { viewModel.buildVcfExport() }; if (out.isNotBlank()) { pendingExportContent = out; runCatching { createDocLauncher.launch("alhatef_contacts.vcf") }.onFailure { pendingExportContent = ""; viewModel.showMessage("لا يوجد تطبيق لحفظ الملفات") } } } },
                                        onResetSettings = { viewModel.resetSettingsOnly() },
                                    )
                                }
                                AppTab.TOOLS -> ToolsDestinationRouter(
                                    dest = dest, viewModel = viewModel, scope = scope, settings = settings,
                                    allContacts = allContacts, stats = stats, duplicates = duplicates,
                                    hasContactsPerm = hasContactsPerm, hasCallLogPerm = hasCallLogPerm,
                                    blockedRules = if (isDecoyMode) emptyList() else blockedRules, blockedEvents = if (isDecoyMode) emptyList() else blockedEvents,
                                    callNotes = if (isDecoyMode) emptyList() else callNotes, reminders = if (isDecoyMode) emptyList() else reminders, quickReplies = quickReplies,
                                    ussdCodes = ussdCodes, automationRules = automationRules,
                                    campaignItems = if (isDecoyMode) emptyList() else campaignItems, emergencyCard = if (isDecoyMode) null else emergencyCard,
                                    customGroups = if (isDecoyMode) emptyList() else customGroups, callScripts = if (isDecoyMode) emptyList() else callScripts,
                                    currentRingerMode = currentRingerMode, resumeTick = resumeTick, onAddReminder = ::scheduleReminderSafe,
                                    onRingerModeChanged = { currentRingerMode = it },
                                    onLaunchPermissions = { safeLaunchPerms() },
                                    onLaunchRole = { safeLaunchRole(it, "تعذر فتح طلب الصلاحية المطلوبة") },
                                    onExportDocument = { content, fileName -> if (content.isNotBlank()) { pendingExportContent = content; runCatching { createDocLauncher.launch(fileName) }.onFailure { pendingExportContent = ""; viewModel.showMessage("لا يوجد تطبيق لحفظ الملفات") } } },
                                    onImportDocument = { mode, password, mimeTypes ->
                                        importMode = mode; pendingBackupPassword = password
                                        runCatching { openDocLauncher.launch(mimeTypes) }.onFailure { viewModel.showMessage("لا يوجد تطبيق لاختيار الملفات") }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    AlHatefOverlays(
        viewModel = viewModel, selectedContact = selectedContact,
        availableTags = settings.customTags(), defaultSmsSim = settings.defaultSmsSim,
        pendingConfirm = pendingConfirm, redialCountdown = redialCountdown,
        lockedContactPrompt = lockedContactPrompt,
        showWhatsApp = settings.otherAppsWhatsAppEnabled,
        showWhatsAppBiz = settings.otherAppsWhatsAppBizEnabled,
        showTelegram = settings.otherAppsTelegramEnabled,
        onAddReminder = ::scheduleReminderSafe,
    )
}
