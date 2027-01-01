package com.example

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BlockedEventEntity
import com.example.data.local.BlockedRuleEntity
import com.example.data.local.CallNoteEntity
import com.example.data.local.CallScriptEntity
import com.example.data.local.CampaignItemEntity
import com.example.data.local.CustomGroupEntity
import com.example.data.local.EmergencyCardEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SpeedDialEntity
import com.example.data.local.UssdCodeEntity
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.CallStats
import com.example.data.model.ContactEntry
import com.example.data.model.SimInfo
import com.example.data.model.ToolsDestination
import com.example.data.prefs.SmsExtrasState
import com.example.system.ScheduledSmsStore
import com.example.system.SmsArchiveHelper
import com.example.system.SmsMessageItem
import com.example.system.SmsThreadSummary
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.KeypadScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.settings.SettingsTabScreen
import com.example.ui.screens.settings.buildMessagesTelemetry
import com.example.ui.viewmodel.AlHatefViewModel
import com.example.ui.viewmodel.KeypadMatchItem
import com.example.util.SafFolderHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AlHatefTabContent(
    tab: AppTab,
    dest: ToolsDestination,
    app: AlHatefApp,
    viewModel: AlHatefViewModel,
    scope: CoroutineScope,
    settings: AppSettings,
    dialInput: String,
    keypadMatches: List<ContactEntry>,
    keypadMatchItems: List<KeypadMatchItem>,
    clipboardPhone: String?,
    clipboardPhones: List<String>,
    speedDial: List<SpeedDialEntity>,
    sims: List<SimInfo>,
    allContacts: List<ContactEntry>,
    allCallLogs: List<CallLogEntry>,
    callCounts: Map<String, Int>,
    stats: CallStats,
    duplicates: List<List<ContactEntry>>,
    hasContactsPerm: Boolean,
    hasCallLogPerm: Boolean,
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean,
    hasOverlayPerm: Boolean,
    onRequestOverlayPerm: () -> Unit,
    smsThreads: List<SmsThreadSummary>,
    activeThreadAddress: String?,
    activeThreadMessages: List<SmsMessageItem>,
    smsExtras: SmsExtrasState,
    isRecentsUnlocked: Boolean,
    isDecoyMode: Boolean,
    recentsFilter: CallFilter,
    recentsQuery: String,
    contactsQuery: String,
    selectedTag: String,
    blockedRules: List<BlockedRuleEntity>,
    blockedEvents: List<BlockedEventEntity>,
    callNotes: List<CallNoteEntity>,
    reminders: List<ReminderEntity>,
    quickReplies: List<QuickReplyEntity>,
    ussdCodes: List<UssdCodeEntity>,
    automationRules: List<AutomationRuleEntity>,
    campaignItems: List<CampaignItemEntity>,
    emergencyCard: EmergencyCardEntity?,
    customGroups: List<CustomGroupEntity>,
    callScripts: List<CallScriptEntity>,
    currentRingerMode: Int,
    resumeTick: Int,
    onRingerModeChanged: (Int) -> Unit,
    onLaunchPermissions: () -> Unit,
    onLaunchRole: (Intent?) -> Unit,
    requestDialerRole: () -> Unit,
    requestSmsRole: () -> Unit,
    onAddReminder: (String, String, String, Long) -> Unit,
    onAddReminderExtended: (String, String, String, Long, String, String, Int) -> Unit = { n, p, t, d, _, _, _ -> onAddReminder(n, p, t, d) },
    onExportDocument: (String, String) -> Unit,
    onImportDocument: (String, String, Array<String>) -> Unit,
) {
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
            logs = allCallLogs, topContacts = stats.topContacts, contacts = allContacts,
            hasPermission = hasCallLogPerm,
            isDefaultDialer = isDefaultDialer, onRequestDialerRole = requestDialerRole,
            filter = recentsFilter, query = recentsQuery, settings = settings,
            onRequestPermission = onLaunchPermissions,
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
            onAddReminder = onAddReminder,
            onClearAll = { viewModel.clearAllCallLogs() },
            onExportCsv = {
                scope.launch {
                    val csv = withContext(Dispatchers.IO) { viewModel.buildCsvExport() }
                    onExportDocument(csv, "alhatef_call_log.csv")
                }
            },
            onMarkAllMissedDone = { viewModel.markAllMissedDone() }, onOpenKeypad = { viewModel.setTab(AppTab.KEYPAD) },
            onOpenSettings = { viewModel.setTab(AppTab.SETTINGS) },
        )
        AppTab.CONTACTS -> ContactsScreen(
            contacts = allContacts, callCounts = callCounts, hasPermission = hasContactsPerm,
            query = contactsQuery, selectedTag = selectedTag, duplicateCount = duplicates.size, settings = settings,
            onRequestPermission = onLaunchPermissions,
            onQueryChange = { viewModel.setContactsQuery(it) },
            onTagSelect = { viewModel.setSelectedTag(it) },
            onToggleGrid = { viewModel.updateSettings { it.copy(showContactGrid = !it.showContactGrid) } },
            onOpenDuplicates = { viewModel.openTools(ToolsDestination.DUPLICATES_CLEANER) },
            onOpenContact = { viewModel.openContactDetail(it) },
            onCall = { num, sim -> viewModel.requestCall(num, sim) },
            onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
            onSms = { viewModel.telecom.openSms(it, simSlot = settings.defaultSmsSim) },
            onCopy = { viewModel.telecom.copyToClipboard("phone", it); viewModel.showMessage("تم نسخ الرقم") },
            onBlock = { viewModel.blockNumber(it) },
            onAddContact = { name, phone, sec, email, org, job, addr, bday, note, tag, photo, expHrs ->
                viewModel.addContact(name, phone, sec, email, org, job, addr, bday, note, tag, photo, true, expHrs)
            },
            onExportVcf = {
                scope.launch {
                    val vcf = withContext(Dispatchers.IO) { viewModel.buildVcfExport() }
                    onExportDocument(vcf, "alhatef_contacts.vcf")
                }
            },
            onOpenSettings = { viewModel.setTab(AppTab.SETTINGS) },
            onOpenMyCard = { viewModel.openTools(ToolsDestination.MY_CARD_QR) },
        )
        AppTab.FAVORITES -> FavoritesScreen(
            contacts = allContacts, callLogs = allCallLogs, speedDial = if (isDecoyMode) emptyList() else speedDial,
            settings = settings,
            onCall = { num, sim -> viewModel.requestCall(num, sim) },
            onOpenContact = { viewModel.openContactDetail(it) },
            onSaveSpeedDial = { p, s, l, num -> viewModel.setSpeedDial(p, s, l, num) },
            onDeleteSpeedDial = { viewModel.deleteSpeedDial(it) },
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
            onToggleFavorite = { contact, starred -> viewModel.setContactStarred(contact, starred) },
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
            onRetryFailedSms = { id, num, body, sim -> viewModel.smsActions.retryFailedSms(id, num, body, sim) },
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
            onClearAllQuickSlots = { viewModel.smsActions.clearAllQuickSlots() },
            onUnpinAllThreads = { viewModel.smsActions.unpinAllThreads() },
            onUpdateSettings = { viewModel.updateSettings(it) },
            onExportSmsBackup = {
                scope.launch {
                    val json = SmsArchiveHelper.exportAllSmsJson(app)
                    if (json.isBlank()) {
                        viewModel.showMessage("لا توجد رسائل متاحة للتصدير أو تنقص صلاحية القراءة")
                    } else {
                        val fileName = "alhatef_sms_backup.json"
                        val savedUri = if (settings.backupsFolderUri.isNotBlank()) {
                            withContext(Dispatchers.IO) {
                                SafFolderHelper.saveTextToFolder(app, settings.backupsFolderUri, fileName, "application/json", json)
                            }
                        } else null
                        if (savedUri != null) {
                            viewModel.showMessage("تم حفظ نسخة الرسائل في المجلد المختار")
                        } else {
                            onExportDocument(json, fileName)
                        }
                    }
                }
            },
            onShowMessage = { viewModel.showMessage(it) },
        )
        AppTab.SETTINGS -> {
            val hasCallPhonePerm = remember(resumeTick, hasContactsPerm, hasCallLogPerm, isDefaultDialer) { viewModel.telecom.hasCallPhonePermission() }
            val isScreeningHolder = remember(resumeTick, hasContactsPerm, isDefaultDialer, isDefaultSms) { viewModel.telecom.isCallScreeningHolder() }
            val liveMsgTelemetry = remember(smsThreads, smsExtras, quickReplies, resumeTick, isDecoyMode) {
                val scheduledCount = if (isDecoyMode) 0 else runCatching { ScheduledSmsStore(app).loadAll().size }.getOrDefault(0)
                buildMessagesTelemetry(
                    threads = if (isDecoyMode) emptyList() else smsThreads,
                    extras = smsExtras,
                    templateCount = quickReplies.size,
                    scheduledCount = scheduledCount,
                )
            }
            SettingsTabScreen(
                settings = settings, hasContactsPerm = hasContactsPerm, hasCallLogPerm = hasCallLogPerm,
                hasCallPhonePerm = hasCallPhonePerm, isDefaultDialer = isDefaultDialer, isDefaultSms = isDefaultSms,
                isScreeningHolder = isScreeningHolder, hasOverlayPerm = hasOverlayPerm, onRequestOverlayPerm = onRequestOverlayPerm,
                quickReplies = quickReplies.filter { it.category == "رفض" }.map { it.body },
                messagesTelemetry = liveMsgTelemetry,
                allContacts = allContacts,
                onSaveQuickRejectReplies = { viewModel.saveQuickRejectReplies(it) },
                onUnpinAllThreads = { viewModel.smsActions.unpinAllThreads() },
                onClearAllQuickSlots = { viewModel.smsActions.clearAllQuickSlots() },
                onOpenBlocklist = { viewModel.openTools(ToolsDestination.BLOCKLIST) },
                onOpenSpeedDial = { viewModel.setTab(AppTab.FAVORITES) },
                onOpenNotesHub = { viewModel.openTools(ToolsDestination.NOTES_HUB) },
                onOpenDiagnostics = { viewModel.openTools(ToolsDestination.DIAGNOSTICS_BACKUP) },
                onOpenToolsDestination = { viewModel.openTools(it) },
                onClearCallLogs = { viewModel.clearAllCallLogs() }, onShowMessage = { viewModel.showMessage(it) },
                onUpdateSettings = { viewModel.updateSettings(it) }, onPinTab = { viewModel.pinTabToHome(it) },
                onAddTag = { viewModel.addCustomTag(it) }, onRenameTag = { o, n -> viewModel.renameCustomTag(o, n) }, onDeleteTag = { viewModel.deleteCustomTag(it) },
                onOpenCallPreview = { viewModel.openTools(ToolsDestination.CALL_PREVIEW) }, onOpenPrivacyVault = { viewModel.openTools(ToolsDestination.PRIVACY_VAULT) },
                onRequestPerms = onLaunchPermissions, onRequestDialerRole = requestDialerRole, onRequestSmsRole = requestSmsRole,
                onRequestScreeningRole = { onLaunchRole(viewModel.telecom.createRequestCallScreeningIntent()) },
                onTestFlash = { scope.launch(Dispatchers.IO) { viewModel.telecom.blinkFlash(3) } },
                onExportBackup = {
                    scope.launch {
                        val out = viewModel.buildJsonBackup("")
                        if (out.isNotBlank()) {
                            val savedUri = if (settings.backupsFolderUri.isNotBlank()) {
                                withContext(Dispatchers.IO) {
                                    SafFolderHelper.saveTextToFolder(app, settings.backupsFolderUri, "alhatef_backup.json", "application/json", out)
                                }
                            } else null
                            if (savedUri != null) {
                                viewModel.showMessage("تم حفظ النسخة الاحتياطية في المجلد المختار")
                            } else {
                                onExportDocument(out, "alhatef_backup.json")
                            }
                        }
                    }
                },
                onImportBackup = { onImportDocument("json", "", arrayOf("application/json", "*/*")) },
                onExportVcf = {
                    scope.launch {
                        val out = withContext(Dispatchers.IO) { viewModel.buildVcfExport() }
                        onExportDocument(out, "alhatef_contacts.vcf")
                    }
                },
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
            currentRingerMode = currentRingerMode, resumeTick = resumeTick, onAddReminder = onAddReminder,
            onAddReminderExtended = onAddReminderExtended,
            onRingerModeChanged = onRingerModeChanged,
            onLaunchPermissions = onLaunchPermissions,
            onLaunchRole = onLaunchRole,
            onExportDocument = onExportDocument,
            onImportDocument = onImportDocument,
        )
    }
}
