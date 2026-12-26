package com.example

import android.Manifest
import android.os.Build
import android.telecom.Call
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.call.ActiveCallUiState
import com.example.call.InCallScreen
import com.example.data.model.AppTab
import com.example.data.model.ToolsDestination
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
import kotlinx.coroutines.launch

@Composable
internal fun AlHatefRoot(
    app: AlHatefApp,
    viewModel: AlHatefViewModel,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val toolsDest by viewModel.toolsDest.collectAsStateWithLifecycle()
    val dialInput by viewModel.dialInput.collectAsStateWithLifecycle()
    val clipboardPhone by viewModel.clipboardPhone.collectAsStateWithLifecycle()
    val clipboardPhones by viewModel.clipboardPhones.collectAsStateWithLifecycle()
    val lockedContactPrompt by viewModel.lockedContactPrompt.collectAsStateWithLifecycle()
    val redialCountdown by viewModel.redialCountdown.collectAsStateWithLifecycle()
    val keypadMatches by viewModel.keypadMatches.collectAsStateWithLifecycle()
    val allContacts by viewModel.allContacts.collectAsStateWithLifecycle()
    val allCallLogs by viewModel.allCallLogs.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val duplicates by viewModel.duplicateGroups.collectAsStateWithLifecycle()
    val sims by viewModel.sims.collectAsStateWithLifecycle()
    val hasContactsPerm by viewModel.hasContactsPerm.collectAsStateWithLifecycle()
    val hasCallLogPerm by viewModel.hasCallLogPerm.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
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

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val corePermissions = remember {
        buildList {
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.WRITE_CONTACTS)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.WRITE_CALL_LOG)
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.refreshSystemData()
    }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refreshSystemData()
    }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun scheduleReminderSafe(name: String, phone: String, title: String, dueAt: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !viewModel.telecom.hasNotificationsPermission()) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.addReminder(name, phone, title, dueAt)
    }

    var pendingExportContent by remember { mutableStateOf("") }
    val createDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri != null && pendingExportContent.isNotBlank()) {
            runCatching {
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingExportContent.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess { viewModel.showMessage("تم حفظ الملف بنجاح") }
                .onFailure { viewModel.showMessage("تعذر حفظ الملف") }
            pendingExportContent = ""
        }
    }

    var importMode by remember { mutableStateOf("json") }
    var pendingBackupPassword by remember { mutableStateOf("") }
    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.onSuccess { content ->
                when (importMode) {
                    "vcf" -> viewModel.importVcf(content)
                    "csv" -> viewModel.importContactsCsv(content)
                    else -> viewModel.restoreJsonBackup(content, pendingBackupPassword)
                }
            }.onFailure { viewModel.showMessage("تعذر قراءة الملف") }
            pendingBackupPassword = ""
        }
    }

    if (!settings.onboardingDone) {
        OnboardingScreen { profileId, requestPerms ->
            viewModel.updateSettings {
                it.copy(
                    onboardingDone = true,
                    userProfileMode = profileId,
                    elderlyMode = profileId == "simple",
                    startTab = if (profileId == "business") AppTab.RECENTS else AppTab.KEYPAD,
                )
            }
            if (requestPerms) permLauncher.launch(corePermissions)
        }
        return
    }
    if (isLocked) {
        PinLockOverlay(onVerify = { pin -> viewModel.verifyPin(pin) })
        return
    }
    if (selectedTab == AppTab.TOOLS && toolsDest == ToolsDestination.CALL_PREVIEW) {
        BackHandler { viewModel.goBackFromTools() }
        InCallScreen(
            state = ActiveCallUiState(
                hasCall = true,
                number = "+201001234567",
                callerName = "أحمد محمد",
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

    val iconMap = remember {
        mapOf(
            AppTab.FAVORITES to (Icons.Filled.Star to Icons.Outlined.StarOutline),
            AppTab.RECENTS to (Icons.Filled.Call to Icons.Outlined.Call),
            AppTab.CONTACTS to (Icons.Filled.People to Icons.Outlined.People),
            AppTab.KEYPAD to (Icons.Filled.Dialpad to Icons.Outlined.Dialpad),
            AppTab.MESSAGES to (Icons.Filled.Sms to Icons.Outlined.Sms),
            AppTab.TOOLS to (Icons.Filled.GridView to Icons.Outlined.GridView),
            AppTab.SETTINGS to (Icons.Filled.Settings to Icons.Outlined.Settings),
        )
    }
    val navItems = remember(settings.tabOrderCsv, settings.hiddenTabsCsv) {
        settings.visibleTabs().map { tab ->
            val pair = iconMap[tab] ?: (Icons.Filled.GridView to Icons.Outlined.GridView)
            Triple(tab, pair.first, pair.second)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val isExpanded = maxWidth >= 600.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isExpanded && !(selectedTab == AppTab.TOOLS && toolsDest != ToolsDestination.HUB)) {
                    AlHatefBottomBar(
                        items = navItems,
                        selectedTab = selectedTab,
                        onSelect = { viewModel.setTab(it) },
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
                                icon = { Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.labelAr) },
                                label = { Text(tab.labelAr) },
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(targetState = selectedTab to toolsDest, label = "main_content") { (tab, dest) ->
                        when (tab) {
                            AppTab.KEYPAD -> KeypadScreen(
                                input = dialInput, matches = keypadMatches,
                                clipboardPhone = clipboardPhone, clipboardPhones = clipboardPhones,
                                speedDial = speedDial, sims = sims, settings = settings,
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
                                onCopy = {
                                    viewModel.telecom.copyToClipboard("phone", it)
                                    viewModel.showMessage("تم نسخ الرقم")
                                },
                                onOpenUssd = { viewModel.openTools(ToolsDestination.TEMPLATES_USSD) },
                            )
                            AppTab.RECENTS -> RecentsScreen(
                                logs = allCallLogs, hasPermission = hasCallLogPerm,
                                filter = recentsFilter, query = recentsQuery, settings = settings,
                                onRequestPermission = { permLauncher.launch(corePermissions) },
                                onFilterChange = { viewModel.setRecentsFilter(it) },
                                onQueryChange = { viewModel.setRecentsQuery(it) },
                                onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
                                onSms = { viewModel.telecom.openSms(it, simSlot = settings.defaultSmsSim) },
                                onCopy = {
                                    viewModel.telecom.copyToClipboard("phone", it)
                                    viewModel.showMessage("تم نسخ الرقم")
                                },
                                onBlock = { viewModel.blockNumber(it) },
                                onTogglePin = { viewModel.toggleCallPin(it) },
                                onToggleStar = { viewModel.toggleCallStar(it) },
                                onMarkCallbackDone = { log, done -> viewModel.markCallbackDone(log, done) },
                                onDeleteLog = { viewModel.deleteCallLog(it) },
                                onAddNote = { num, note -> viewModel.addCallNote(num, note) },
                                onAddReminder = { n, p, t, due -> scheduleReminderSafe(n, p, t, due) },
                                onClearAll = { viewModel.clearAllCallLogs() },
                                onExportCsv = {
                                    pendingExportContent = viewModel.buildCsvExport()
                                    createDocLauncher.launch("alhatef_call_log.csv")
                                },
                                onMarkAllMissedDone = { viewModel.markAllMissedDone() },
                            )
                            AppTab.CONTACTS -> ContactsScreen(
                                contacts = allContacts, hasPermission = hasContactsPerm,
                                query = contactsQuery, selectedTag = selectedTag,
                                duplicateCount = duplicates.size, settings = settings,
                                onRequestPermission = { permLauncher.launch(corePermissions) },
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
                                onExportVcf = {
                                    pendingExportContent = viewModel.buildVcfExport()
                                    createDocLauncher.launch("alhatef_contacts.vcf")
                                },
                            )
                            AppTab.FAVORITES -> FavoritesScreen(
                                contacts = allContacts, callLogs = allCallLogs, speedDial = speedDial,
                                stats = stats, emergencyCard = emergencyCard, settings = settings,
                                onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                onOpenContact = { viewModel.openContactDetail(it) },
                                onSaveSpeedDial = { p, s, l, num -> viewModel.setSpeedDial(p, s, l, num) },
                                onDeleteSpeedDial = { viewModel.deleteSpeedDial(it) },
                                onOpenEmergency = { viewModel.openTools(ToolsDestination.EMERGENCY_CARD) },
                            )
                            AppTab.MESSAGES -> MessagesScreen(
                                contacts = allContacts,
                                recentLogs = allCallLogs,
                                quickReplies = quickReplies,
                                customGroups = customGroups,
                                settings = settings,
                                onUpdateSmsSim = { slot -> viewModel.updateSettings { it.copy(defaultSmsSim = slot) } },
                                onSendSms = { num, body, sim -> viewModel.telecom.openSms(num, body, sim) },
                                onSendGroupSms = { nums, body, sim -> viewModel.telecom.openGroupSms(nums, body, sim) },
                                onOpenWhatsApp = { num, body, biz -> viewModel.telecom.openWhatsApp(num, body, biz) },
                                onOpenTelegram = { viewModel.telecom.openTelegram(it) },
                                onAddQuickReply = { t, b, c -> viewModel.addQuickReply(t, b, c) },
                                onDeleteQuickReply = { viewModel.deleteQuickReply(it) },
                                onCopy = {
                                    viewModel.telecom.copyToClipboard("message", it)
                                    viewModel.showMessage("تم نسخ النص")
                                },
                                onShare = { viewModel.telecom.shareText("رسالة", it) },
                            )
                            AppTab.SETTINGS -> SettingsTabScreen(
                                settings = settings,
                                hasContactsPerm = hasContactsPerm,
                                hasCallLogPerm = hasCallLogPerm,
                                hasCallPhonePerm = viewModel.telecom.hasCallPhonePermission(),
                                isDefaultDialer = viewModel.telecom.isDefaultDialer(),
                                isScreeningHolder = viewModel.telecom.isCallScreeningHolder(),
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onPinTab = { viewModel.pinTabToHome(it) },
                                onAddTag = { viewModel.addCustomTag(it) },
                                onRenameTag = { oldName, newName -> viewModel.renameCustomTag(oldName, newName) },
                                onDeleteTag = { viewModel.deleteCustomTag(it) },
                                onOpenCallPreview = { viewModel.openTools(ToolsDestination.CALL_PREVIEW) },
                                onOpenPrivacyVault = { viewModel.openTools(ToolsDestination.PRIVACY_VAULT) },
                                onRequestPerms = { permLauncher.launch(corePermissions) },
                                onRequestDialerRole = {
                                    viewModel.telecom.createRequestDefaultDialerIntent()?.let { roleLauncher.launch(it) }
                                        ?: viewModel.showMessage("تعذر فتح طلب التطبيق الافتراضي")
                                },
                                onRequestScreeningRole = {
                                    viewModel.telecom.createRequestCallScreeningIntent()?.let { roleLauncher.launch(it) }
                                        ?: viewModel.showMessage("تعذر فتح طلب خدمة الحظر")
                                },
                                onTestFlash = { scope.launch { viewModel.telecom.blinkFlash(3) } },
                                onTestTts = { viewModel.telecom.speakArabic("تجربة نطق اسم المتصل من تطبيق الهاتف") },
                                onExportBackup = {
                                    scope.launch {
                                        pendingExportContent = viewModel.buildJsonBackup("")
                                        createDocLauncher.launch("alhatef_backup.json")
                                    }
                                },
                                onImportBackup = {
                                    importMode = "json"
                                    pendingBackupPassword = ""
                                    openDocLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onExportVcf = {
                                    pendingExportContent = viewModel.buildVcfExport()
                                    createDocLauncher.launch("alhatef_contacts.vcf")
                                },
                                onResetSettings = { viewModel.resetSettingsOnly() },
                            )
                            AppTab.TOOLS -> ToolsDestinationRouter(
                                dest = dest, viewModel = viewModel, scope = scope, settings = settings,
                                allContacts = allContacts, stats = stats, duplicates = duplicates,
                                hasContactsPerm = hasContactsPerm, hasCallLogPerm = hasCallLogPerm,
                                blockedRules = blockedRules, blockedEvents = blockedEvents,
                                callNotes = callNotes, reminders = reminders, quickReplies = quickReplies,
                                ussdCodes = ussdCodes, automationRules = automationRules,
                                campaignItems = campaignItems, emergencyCard = emergencyCard,
                                customGroups = customGroups, callScripts = callScripts,
                                currentRingerMode = currentRingerMode,
                                onRingerModeChanged = { currentRingerMode = it },
                                onLaunchPermissions = { permLauncher.launch(corePermissions) },
                                onLaunchRole = { roleLauncher.launch(it) },
                                onExportDocument = { content, fileName ->
                                    pendingExportContent = content
                                    createDocLauncher.launch(fileName)
                                },
                                onImportDocument = { mode, password, mimeTypes ->
                                    importMode = mode
                                    pendingBackupPassword = password
                                    openDocLauncher.launch(mimeTypes)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    AlHatefOverlays(
        viewModel = viewModel,
        selectedContact = selectedContact,
        availableTags = settings.customTags(),
        defaultSmsSim = settings.defaultSmsSim,
        pendingConfirm = pendingConfirm,
        redialCountdown = redialCountdown,
        lockedContactPrompt = lockedContactPrompt,
        onAddReminder = ::scheduleReminderSafe,
    )
}
