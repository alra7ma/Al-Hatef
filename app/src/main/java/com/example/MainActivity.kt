package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.call.ActiveCallUiState
import com.example.call.InCallScreen
import com.example.data.model.AppTab
import com.example.data.model.ToolsDestination
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.ContactDetailSheet
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.KeypadScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.ToolsHubGrid
import com.example.system.AlHatefWidgetProvider
import com.example.ui.screens.tools.AnalyticsScreen
import com.example.ui.screens.tools.AppearanceScreen
import com.example.ui.screens.tools.AutomationScreen
import com.example.ui.screens.tools.BlocklistScreen
import com.example.ui.screens.tools.CrmAndQueueScreen
import com.example.ui.screens.tools.DiagnosticsAndBackupScreen
import com.example.ui.screens.tools.DriverModePanel
import com.example.ui.screens.tools.DuplicatesCleanerScreen
import com.example.ui.screens.tools.EmergencyCardScreen
import com.example.ui.screens.tools.FeatureCatalogScreen
import com.example.ui.screens.tools.GroupsAndScriptsScreen
import com.example.ui.screens.tools.MyCardQrScreen
import com.example.ui.screens.tools.NotesHubScreen
import com.example.ui.screens.tools.NumberToolsScreen
import com.example.ui.screens.tools.PrivacyVaultScreen
import com.example.ui.screens.tools.SmartModesScreen
import com.example.ui.screens.tools.TemplatesAndUssdScreen
import com.example.ui.screens.tools.TravelAndWorldClockScreen
import com.example.ui.theme.AlHatefTheme
import com.example.ui.viewmodel.AlHatefViewModel
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: AlHatefViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDialIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            AlHatefTheme(
                themeMode = settings.themeMode,
                fontScale = settings.fontScale,
                highContrast = settings.highContrast,
                elderlyMode = settings.elderlyMode,
            ) {
                AlHatefRoot(
                    app = application as AlHatefApp,
                    viewModel = viewModel,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDialIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkClipboard()
    }

    private fun handleDialIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.getStringExtra(AlHatefWidgetProvider.EXTRA_START_TARGET)) {
            "KEYPAD" -> viewModel.setTab(AppTab.KEYPAD)
            "RECENTS" -> viewModel.setTab(AppTab.RECENTS)
            "EMERGENCY" -> viewModel.openTools(ToolsDestination.EMERGENCY_CARD)
        }
        when (intent.action) {
            Intent.ACTION_DIAL, Intent.ACTION_VIEW -> {
                val number = intent.data?.schemeSpecificPart.orEmpty()
                if (number.isNotBlank()) {
                    viewModel.updateDialInput(number)
                    viewModel.setTab(AppTab.KEYPAD)
                }
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
                ArabicPhoneUtils.looksLikePhoneNumber(text)?.let { num ->
                    viewModel.updateDialInput(num)
                    viewModel.setTab(AppTab.KEYPAD)
                }
            }
        }
    }
}

@Composable
private fun AlHatefRoot(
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
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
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

    // SAF Document Launchers (Zero broad storage permissions!)
    var pendingExportContent by remember { mutableStateOf("") }
    val createDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri != null && pendingExportContent.isNotBlank()) {
            runCatching {
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingExportContent.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.showMessage("تم حفظ الملف بنجاح")
            }.onFailure {
                viewModel.showMessage("تعذر حفظ الملف")
            }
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
            }.onFailure {
                viewModel.showMessage("تعذر قراءة الملف")
            }
            pendingBackupPassword = ""
        }
    }

    // Onboarding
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

    // PIN Lock
    if (isLocked) {
        PinLockOverlay(onVerify = { pin -> viewModel.verifyPin(pin) })
        return
    }

    // Preview Call Screen
    if (selectedTab == AppTab.TOOLS && toolsDest == ToolsDestination.CALL_PREVIEW) {
        BackHandler { viewModel.goBackFromTools() }
        InCallScreen(
            state = ActiveCallUiState(
                hasCall = true,
                number = "+201001234567",
                callerName = "أحمد محمد",
                callState = android.telecom.Call.STATE_ACTIVE,
                isIncoming = false,
            ),
            isPreview = true,
            app = app,
            settings = settings,
            onClose = { viewModel.goBackFromTools() },
        )
        return
    }

    val navItems = listOf(
        Triple(AppTab.FAVORITES, Icons.Filled.Star, Icons.Outlined.StarOutline),
        Triple(AppTab.RECENTS, Icons.Filled.Call, Icons.Outlined.Call),
        Triple(AppTab.CONTACTS, Icons.Filled.People, Icons.Outlined.People),
        Triple(AppTab.KEYPAD, Icons.Filled.Dialpad, Icons.Outlined.Dialpad),
        Triple(AppTab.TOOLS, Icons.Filled.GridView, Icons.Outlined.GridView),
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isExpanded && !(selectedTab == AppTab.TOOLS && toolsDest != ToolsDestination.HUB)) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.setTab(tab) },
                                icon = {
                                    Icon(
                                        if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.labelAr,
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpanded) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.setTab(tab) },
                                icon = {
                                    Icon(
                                        if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.labelAr,
                                    )
                                },
                                label = { Text(tab.labelAr) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(targetState = selectedTab to toolsDest, label = "main_content") { (tab, dest) ->
                        when (tab) {
                            AppTab.KEYPAD -> KeypadScreen(
                                input = dialInput,
                                matches = keypadMatches,
                                clipboardPhone = clipboardPhone,
                                clipboardPhones = clipboardPhones,
                                speedDial = speedDial,
                                sims = sims,
                                settings = settings,
                                onAppend = { viewModel.appendDialDigit(it) },
                                onDelete = { viewModel.deleteDialDigit() },
                                onClear = { viewModel.clearDialInput() },
                                onReplaceInput = { viewModel.updateDialInput(it) },
                                onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                onAutoRedial = { num, sim -> viewModel.startAutoRedial(num, sim) },
                                onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
                                onSms = { viewModel.telecom.openSms(it) },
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
                                logs = allCallLogs,
                                hasPermission = hasCallLogPerm,
                                filter = recentsFilter,
                                query = recentsQuery,
                                settings = settings,
                                onRequestPermission = { permLauncher.launch(corePermissions) },
                                onFilterChange = { viewModel.setRecentsFilter(it) },
                                onQueryChange = { viewModel.setRecentsQuery(it) },
                                onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
                                onSms = { viewModel.telecom.openSms(it) },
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
                                onAddReminder = { n, p, t, due -> viewModel.addReminder(n, p, t, due) },
                                onClearAll = { viewModel.clearAllCallLogs() },
                                onExportCsv = {
                                    pendingExportContent = viewModel.buildCsvExport()
                                    createDocLauncher.launch("alhatef_call_log.csv")
                                },
                                onMarkAllMissedDone = { viewModel.markAllMissedDone() },
                            )

                            AppTab.CONTACTS -> ContactsScreen(
                                contacts = allContacts,
                                hasPermission = hasContactsPerm,
                                query = contactsQuery,
                                selectedTag = selectedTag,
                                duplicateCount = duplicates.size,
                                settings = settings,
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
                                contacts = allContacts,
                                callLogs = allCallLogs,
                                speedDial = speedDial,
                                stats = stats,
                                emergencyCard = emergencyCard,
                                settings = settings,
                                onCall = { num, sim -> viewModel.requestCall(num, sim) },
                                onOpenContact = { viewModel.openContactDetail(it) },
                                onSaveSpeedDial = { p, s, l, num -> viewModel.setSpeedDial(p, s, l, num) },
                                onDeleteSpeedDial = { viewModel.deleteSpeedDial(it) },
                                onOpenEmergency = { viewModel.openTools(ToolsDestination.EMERGENCY_CARD) },
                            )

                            AppTab.TOOLS -> when (dest) {
                                ToolsDestination.HUB -> ToolsHubGrid(
                                    blockedCount = blockedRules.count { it.isEnabled },
                                    pendingReminders = reminders.count { !it.isDone },
                                    duplicateCount = duplicates.size,
                                    activeRulesCount = automationRules.count { it.isEnabled },
                                    groupsCount = customGroups.size,
                                    notesCount = callNotes.size,
                                    onOpen = { viewModel.openTools(it) },
                                )
                                ToolsDestination.BLOCKLIST -> BlocklistScreen(
                                    rules = blockedRules,
                                    events = blockedEvents,
                                    settings = settings,
                                    isScreeningRoleHeld = viewModel.telecom.isCallScreeningHolder(),
                                    onRequestScreeningRole = {
                                        viewModel.telecom.createRequestCallScreeningIntent()?.let { roleLauncher.launch(it) }
                                            ?: viewModel.showMessage("هذا الجهاز لا يدعم دور فحص المكالمات")
                                    },
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onAddRule = { pat, type, cat, wl -> viewModel.blockNumber(pat, cat, "", type, wl) },
                                    onToggleRule = { viewModel.toggleBlockRule(it) },
                                    onDeleteRule = { viewModel.deleteBlockRule(it) },
                                    onClearEvents = { viewModel.clearBlockedEvents() },
                                    onAddSpamPack = { viewModel.addRegionalSpamPack(it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.ANALYTICS -> AnalyticsScreen(
                                    stats = stats,
                                    settings = settings,
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onExportCsv = {
                                        pendingExportContent = viewModel.buildCsvExport()
                                        createDocLauncher.launch("alhatef_analytics.csv")
                                    },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.AUTOMATION -> AutomationScreen(
                                    rules = automationRules,
                                    settings = settings,
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onAddRule = { t, tt, tv, at, av -> viewModel.addAutomationRule(t, tt, tv, at, av) },
                                    onToggleRule = { viewModel.toggleAutomationRule(it) },
                                    onDeleteRule = { viewModel.deleteAutomationRule(it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.TEMPLATES_USSD -> TemplatesAndUssdScreen(
                                    replies = quickReplies,
                                    ussdCodes = ussdCodes,
                                    settings = settings,
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onAddReply = { t, b, c -> viewModel.addQuickReply(t, b, c) },
                                    onDeleteReply = { viewModel.deleteQuickReply(it) },
                                    onAddUssd = { t, c, car -> viewModel.addUssdCode(t, c, car) },
                                    onDeleteUssd = { viewModel.deleteUssdCode(it) },
                                    onDialUssd = { viewModel.requestCall(it) },
                                    onShareTemplate = { viewModel.telecom.shareText("قالب رسالة", it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.CRM_QUEUE -> CrmAndQueueScreen(
                                    contacts = allContacts,
                                    reminders = reminders,
                                    campaignItems = campaignItems,
                                    onCall = { viewModel.requestCall(it) },
                                    onAddReminder = { n, p, t, d -> viewModel.addReminder(n, p, t, d) },
                                    onToggleReminder = { viewModel.toggleReminderDone(it) },
                                    onDeleteReminder = { viewModel.deleteReminder(it) },
                                    onAddCampaignItem = { n, p -> viewModel.addCampaignItem(n, p) },
                                    onUpdateCampaignStatus = { i, st -> viewModel.updateCampaignStatus(i, st) },
                                    onDeleteCampaignItem = { viewModel.deleteCampaignItem(it) },
                                    onImportCsv = {
                                        importMode = "csv"
                                        openDocLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                                    },
                                    onOpenContact = { viewModel.openContactDetail(it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.TRAVEL_WORLD -> TravelAndWorldClockScreen(
                                    settings = settings,
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onDialCode = {
                                        viewModel.updateDialInput(it)
                                        viewModel.setTab(AppTab.KEYPAD)
                                    },
                                    onCallEmergency = { viewModel.requestCall(it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.PRIVACY_VAULT -> PrivacyVaultScreen(
                                    vaultedContacts = allContacts.filter { it.isVaulted },
                                    settings = settings,
                                    onSetPin = { p, d -> viewModel.setAppPin(p, d) },
                                    onLockNow = { viewModel.lockNow() },
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onUnvault = { c -> viewModel.saveContactMeta(c.primaryNumber, isVaulted = false) },
                                    onCall = { viewModel.requestCall(it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.SMART_MODES -> SmartModesScreen(
                                    settings = settings,
                                    currentRingerMode = currentRingerMode,
                                    onSetRingerMode = { mode ->
                                        val ok = viewModel.telecom.setRingerMode(mode)
                                        if (ok) {
                                            currentRingerMode = mode
                                            viewModel.showMessage("تم تغيير وضع الرنين")
                                        }
                                    },
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onOpenCallPreview = { viewModel.openTools(ToolsDestination.CALL_PREVIEW) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.NUMBER_TOOLS -> NumberToolsScreen(
                                    homeCountryCode = settings.homeCountryCode,
                                    clipboardText = viewModel.readRawClipboardText(),
                                    onReadClipboard = { viewModel.readRawClipboardText() },
                                    onCall = { viewModel.requestCall(it) },
                                    onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
                                    onSms = { viewModel.telecom.openSms(it) },
                                    onSaveContact = { num ->
                                        viewModel.updateDialInput(num)
                                        viewModel.setTab(AppTab.KEYPAD)
                                    },
                                    onAddToQueue = { num -> viewModel.addCampaignItem(num, num) },
                                    onCopy = {
                                        viewModel.telecom.copyToClipboard("phone", it)
                                        viewModel.showMessage("تم النسخ")
                                    },
                                    onShare = { viewModel.telecom.shareText("رقم / رابط", it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.NOTES_HUB -> NotesHubScreen(
                                    notes = callNotes,
                                    onAddNote = { num, note, outcome -> viewModel.addCallNote(num, note, outcome) },
                                    onDeleteNote = { viewModel.deleteCallNote(it) },
                                    onClearAll = { viewModel.clearAllCallNotes() },
                                    onCall = { viewModel.requestCall(it) },
                                    onShareAll = { viewModel.telecom.shareText("تقرير ملاحظات المكالمات", it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.FEATURE_CATALOG -> FeatureCatalogScreen(
                                    onOpenDestination = { viewModel.openTools(it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.APPEARANCE -> AppearanceScreen(
                                    settings = settings,
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.DIAGNOSTICS_BACKUP -> DiagnosticsAndBackupScreen(
                                    settings = settings,
                                    hasContactsPerm = hasContactsPerm,
                                    hasCallLogPerm = hasCallLogPerm,
                                    hasCallPhonePerm = viewModel.telecom.hasCallPhonePermission(),
                                    isDefaultDialer = viewModel.telecom.isDefaultDialer(),
                                    isScreeningHolder = viewModel.telecom.isCallScreeningHolder(),
                                    isIgnoringBattery = viewModel.telecom.isIgnoringBatteryOptimizations(),
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onRequestDialerRole = {
                                        viewModel.telecom.createRequestDefaultDialerIntent()?.let { roleLauncher.launch(it) }
                                            ?: viewModel.showMessage("تعذر فتح طلب التطبيق الافتراضي")
                                    },
                                    onRequestScreeningRole = {
                                        viewModel.telecom.createRequestCallScreeningIntent()?.let { roleLauncher.launch(it) }
                                            ?: viewModel.showMessage("تعذر فتح طلب خدمة الحظر")
                                    },
                                    onRequestPerms = { permLauncher.launch(corePermissions) },
                                    onTestFlash = { scope.launch { viewModel.telecom.blinkFlash(3) } },
                                    onTestTts = { viewModel.telecom.speakArabic("تجربة نطق اسم المتصل من تطبيق الهاتف") },
                                    onExportJsonBackup = { pass ->
                                        scope.launch {
                                            pendingExportContent = viewModel.buildJsonBackup(pass)
                                            createDocLauncher.launch("alhatef_backup.json")
                                        }
                                    },
                                    onImportJsonBackup = { pass ->
                                        importMode = "json"
                                        pendingBackupPassword = pass
                                        openDocLauncher.launch(arrayOf("application/json", "*/*"))
                                    },
                                    onExportVcf = {
                                        pendingExportContent = viewModel.buildVcfExport()
                                        createDocLauncher.launch("alhatef_contacts.vcf")
                                    },
                                    onImportVcf = {
                                        importMode = "vcf"
                                        openDocLauncher.launch(arrayOf("text/x-vcard", "text/vcard", "*/*"))
                                    },
                                    onResetSettings = { viewModel.resetSettingsOnly() },
                                    onClearLocalData = { viewModel.clearLocalExtras() },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.DUPLICATES_CLEANER -> DuplicatesCleanerScreen(
                                    groups = duplicates,
                                    allContacts = allContacts,
                                    onMergeGroup = { viewModel.mergeDuplicateGroup(it) },
                                    onOpenContact = { viewModel.openContactDetail(it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.GROUPS_SCRIPTS -> GroupsAndScriptsScreen(
                                    groups = customGroups,
                                    scripts = callScripts,
                                    contacts = allContacts,
                                    onAddGroup = { n, c, s -> viewModel.addCustomGroup(n, c, s) },
                                    onDeleteGroup = { viewModel.deleteCustomGroup(it) },
                                    onAddScript = { t, b, c -> viewModel.addCallScript(t, b, c) },
                                    onDeleteScript = { viewModel.deleteCallScript(it) },
                                    onGroupSms = { nums -> viewModel.telecom.openGroupSms(nums) },
                                    onShareScript = { viewModel.telecom.shareText("نص مكالمة", it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.DRIVER_PANEL -> DriverModePanel(
                                    favorites = allContacts.filter { it.isStarred }.ifEmpty { allContacts.take(6) },
                                    onCall = { viewModel.requestCall(it) },
                                    onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
                                    onExitDriverMode = {
                                        viewModel.updateSettings { it.copy(driverMode = false) }
                                        viewModel.goBackFromTools()
                                    },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.EMERGENCY_CARD -> EmergencyCardScreen(
                                    card = emergencyCard,
                                    onSave = { viewModel.saveEmergencyCard(it) },
                                    onCall = { viewModel.requestCall(it) },
                                    onShare = { viewModel.telecom.shareText("بطاقة الطوارئ الطبية SOS", it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.MY_CARD_QR -> MyCardQrScreen(
                                    settings = settings,
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                    onShare = { viewModel.telecom.shareText("بطاقتي الشخصية", it) },
                                    onBack = { viewModel.goBackFromTools() },
                                )
                                ToolsDestination.CALL_PREVIEW -> Unit
                            }
                        }
                    }
                }
            }
        }
    }

    selectedContact?.let { contact ->
        ContactDetailSheet(
            contact = contact,
            onDismiss = { viewModel.openContactDetail(null) },
            onCall = { num, sim -> viewModel.requestCall(num, sim) },
            onWhatsApp = { num, biz -> viewModel.telecom.openWhatsApp(num, business = biz) },
            onTelegram = { viewModel.telecom.openTelegram(it) },
            onSms = { viewModel.telecom.openSms(it) },
            onEmail = { viewModel.telecom.openEmail(it) },
            onMaps = { viewModel.telecom.openMaps(it) },
            onCopy = {
                viewModel.telecom.copyToClipboard("phone", it)
                viewModel.showMessage("تم نسخ الرقم")
            },
            onShare = { viewModel.telecom.shareText(contact.displayName, it) },
            onBlock = { viewModel.blockNumber(it) },
            onDeleteLocal = { viewModel.deleteLocalContact(it) },
            onSaveMeta = { num, tag, notes, sim, stage, deal, rating, arch, vault, bday, locked, pDays ->
                viewModel.saveContactMeta(
                    number = num,
                    tag = tag,
                    notes = notes,
                    preferredSim = sim,
                    crmStage = stage,
                    dealValue = deal,
                    rating = rating,
                    isArchived = arch,
                    isVaulted = vault,
                    isLocked = locked,
                    birthday = bday,
                    periodicDays = pDays,
                )
            },
        )
    }

    pendingConfirm?.let { (number, _) ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingCall() },
            title = { Text("تأكيد إجراء المكالمة") },
            text = {
                Column {
                    Text("هل تريد الاتصال بالرقم التالي؟")
                    LtrPhoneText(number, style = MaterialTheme.typography.titleMedium)
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmPendingCall() }) { Text("نعم، اتصال") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPendingCall() }) { Text("إلغاء") }
            },
        )
    }

    redialCountdown?.let { (number, secLeft) ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelAutoRedial() },
            title = { Text("إعادة اتصال تلقائية") },
            text = {
                Column {
                    Text("سيتم الاتصال تلقائياً بعد $secLeft ثانية:")
                    LtrPhoneText(number, style = MaterialTheme.typography.titleMedium)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.cancelAutoRedial()
                    viewModel.requestCall(number)
                }) { Text("اتصال الآن") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelAutoRedial() }) { Text("إلغاء") }
            },
        )
    }

    lockedContactPrompt?.let { lockedContact ->
        var pinInput by remember(lockedContact.id) { mutableStateOf("") }
        var wrongPin by remember(lockedContact.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { viewModel.dismissLockedContactPrompt() },
            title = { Text("بطاقة مقفولة — ${lockedContact.displayName}") },
            text = {
                Column {
                    Text("أدخل رمز الحماية (PIN) لعرض تفاصيل جهة الاتصال:")
                    androidx.compose.material3.OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 4) {
                                pinInput = it.filter(Char::isDigit)
                                wrongPin = false
                            }
                        },
                        label = { Text("رمز PIN") },
                        singleLine = true,
                        isError = wrongPin,
                    )
                    if (wrongPin) {
                        Text("الرمز غير صحيح", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (!viewModel.unlockContactWithPin(pinInput)) {
                        wrongPin = true
                    }
                }) { Text("فتح") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissLockedContactPrompt() }) { Text("إلغاء") }
            },
        )
    }
}
