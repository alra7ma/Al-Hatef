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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import com.example.ui.screens.OnboardingScreen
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
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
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
    BackHandler {
        when {
            selectedTab == AppTab.TOOLS && toolsDest != ToolsDestination.HUB -> viewModel.goBackFromTools()
            selectedTab == AppTab.MESSAGES && activeThreadAddress != null -> viewModel.openSmsThread(null)
            viewModel.goBack() -> Unit
            selectedTab != homeTab -> viewModel.resetToTab(homeTab)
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
            Manifest.permission.RECORD_AUDIO,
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
    fun scheduleReminderExtendedSafe(
        name: String,
        phone: String,
        title: String,
        dueAt: Long,
        priority: String,
        repeatRule: String,
        preferredSim: Int,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !viewModel.telecom.hasNotificationsPermission()) {
            runCatching { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
        viewModel.addReminder(name, phone, title, dueAt, priority, repeatRule, preferredSim)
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
        if (!settingsLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            )
            return
        }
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
        val (previewName, previewNumber, _) = remember(allCallLogs, allContacts) {
            com.example.system.FloatingPreviewData.pickCallerSample(allCallLogs, allContacts)
        }
        InCallScreen(
            state = ActiveCallUiState(
                hasCall = true,
                number = previewNumber,
                callerName = previewName,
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
            floatingActionButtonPosition = FabPosition.End,
            floatingActionButton = {
                if (showKeypadFab) {
                    FloatingActionButton(
                        onClick = { viewModel.setTab(AppTab.KEYPAD) },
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
                            AlHatefTabContent(
                                tab = tab,
                                dest = dest,
                                app = app,
                                viewModel = viewModel,
                                scope = scope,
                                settings = settings,
                                dialInput = dialInput,
                                keypadMatches = keypadMatches,
                                keypadMatchItems = keypadMatchItems,
                                clipboardPhone = clipboardPhone,
                                clipboardPhones = clipboardPhones,
                                speedDial = speedDial,
                                sims = sims,
                                allContacts = allContacts,
                                allCallLogs = allCallLogs,
                                callCounts = callCounts,
                                stats = stats,
                                duplicates = duplicates,
                                hasContactsPerm = hasContactsPerm,
                                hasCallLogPerm = hasCallLogPerm,
                                isDefaultDialer = isDefaultDialer,
                                isDefaultSms = isDefaultSms,
                                hasOverlayPerm = overlayPerm.hasPermission,
                                onRequestOverlayPerm = overlayPerm.request,
                                smsThreads = smsThreads,
                                activeThreadAddress = activeThreadAddress,
                                activeThreadMessages = activeThreadMessages,
                                smsExtras = smsExtras,
                                isRecentsUnlocked = isRecentsUnlocked,
                                isDecoyMode = isDecoyMode,
                                recentsFilter = recentsFilter,
                                recentsQuery = recentsQuery,
                                contactsQuery = contactsQuery,
                                selectedTag = selectedTag,
                                blockedRules = blockedRules,
                                blockedEvents = blockedEvents,
                                callNotes = callNotes,
                                reminders = reminders,
                                quickReplies = quickReplies,
                                ussdCodes = ussdCodes,
                                automationRules = automationRules,
                                campaignItems = campaignItems,
                                emergencyCard = emergencyCard,
                                customGroups = customGroups,
                                callScripts = callScripts,
                                currentRingerMode = currentRingerMode,
                                resumeTick = resumeTick,
                                onRingerModeChanged = { currentRingerMode = it },
                                onLaunchPermissions = { safeLaunchPerms() },
                                onLaunchRole = { safeLaunchRole(it, "تعذر فتح طلب الصلاحية المطلوبة") },
                                requestDialerRole = requestDialerRole,
                                requestSmsRole = requestSmsRole,
                                onAddReminder = ::scheduleReminderSafe,
                                onAddReminderExtended = ::scheduleReminderExtendedSafe,
                                onExportDocument = { content, fileName ->
                                    if (content.isNotBlank()) {
                                        pendingExportContent = content
                                        runCatching { createDocLauncher.launch(fileName) }
                                            .onFailure { pendingExportContent = ""; viewModel.showMessage("لا يوجد تطبيق لحفظ الملفات") }
                                    }
                                },
                                onImportDocument = { mode, password, mimeTypes ->
                                    importMode = mode
                                    pendingBackupPassword = password
                                    runCatching { openDocLauncher.launch(mimeTypes) }
                                        .onFailure { viewModel.showMessage("لا يوجد تطبيق لاختيار الملفات") }
                                },
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(50f)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(18.dp),
            )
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
