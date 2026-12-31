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
import com.example.data.local.UssdCodeEntity
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.CallStats
import com.example.data.model.ContactEntry
import com.example.data.model.ToolsDestination
import com.example.ui.screens.ToolsHubGrid
import com.example.ui.screens.settings.CallRecordingsPage
import com.example.ui.screens.tools.AnalyticsScreen
import com.example.ui.screens.tools.AppearanceScreen
import com.example.ui.screens.tools.AutomationScreen
import com.example.ui.screens.tools.BlocklistScreen
import com.example.ui.screens.tools.CallerAnnouncementScreen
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
import com.example.ui.viewmodel.AlHatefViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ToolsDestinationRouter(
    dest: ToolsDestination,
    viewModel: AlHatefViewModel,
    scope: CoroutineScope,
    settings: AppSettings,
    allContacts: List<ContactEntry>,
    stats: CallStats,
    duplicates: List<List<ContactEntry>>,
    hasContactsPerm: Boolean,
    hasCallLogPerm: Boolean,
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
    resumeTick: Int = 0,
    onAddReminder: (String, String, String, Long) -> Unit = { n, p, t, d -> viewModel.addReminder(n, p, t, d) },
    onRingerModeChanged: (Int) -> Unit,
    onLaunchPermissions: () -> Unit,
    onLaunchRole: (Intent) -> Unit,
    onExportDocument: (String, String) -> Unit,
    onImportDocument: (String, String, Array<String>) -> Unit,
) {
    when (dest) {
        ToolsDestination.HUB -> ToolsHubGrid(
            blockedCount = blockedRules.count { it.isEnabled },
            pendingReminders = reminders.count { !it.isDone },
            duplicateCount = duplicates.size,
            activeRulesCount = automationRules.count { it.isEnabled },
            groupsCount = customGroups.size,
            notesCount = callNotes.size,
            quickRepliesCount = quickReplies.size,
            ussdCount = ussdCodes.size,
            announceCallerEnabled = settings.announceCallerEnabled,
            announceRepeatCount = settings.announceRepeatCount,
            announceSpeechRate = settings.announceSpeechRate,
            onOpen = { viewModel.openTools(it) },
        )
        ToolsDestination.BLOCKLIST -> {
            val isScreeningHeld = remember(resumeTick, hasContactsPerm, hasCallLogPerm) { viewModel.telecom.isCallScreeningHolder() }
            BlocklistScreen(
            rules = blockedRules,
            events = blockedEvents,
            settings = settings,
            isScreeningRoleHeld = isScreeningHeld,
            onRequestScreeningRole = {
                viewModel.telecom.createRequestCallScreeningIntent()?.let(onLaunchRole)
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
        }
        ToolsDestination.ANALYTICS -> AnalyticsScreen(
            stats = stats,
            settings = settings,
            onUpdateSettings = { viewModel.updateSettings(it) },
            onExportCsv = {
                scope.launch {
                    val csv = withContext(Dispatchers.IO) { viewModel.buildCsvExport() }
                    onExportDocument(csv, "alhatef_analytics.csv")
                }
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
            onCopyTemplate = {
                viewModel.telecom.copyToClipboard("template", it)
                viewModel.showMessage("تم نسخ القالب")
            },
            onBack = { viewModel.goBackFromTools() },
        )
        ToolsDestination.CRM_QUEUE -> CrmAndQueueScreen(
            contacts = allContacts,
            reminders = reminders,
            campaignItems = campaignItems,
            onCall = { viewModel.requestCall(it) },
            onAddReminder = onAddReminder,
            onToggleReminder = { viewModel.toggleReminderDone(it) },
            onDeleteReminder = { viewModel.deleteReminder(it) },
            onAddCampaignItem = { n, p -> viewModel.addCampaignItem(n, p) },
            onUpdateCampaignStatus = { i, st -> viewModel.updateCampaignStatus(i, st) },
            onDeleteCampaignItem = { viewModel.deleteCampaignItem(it) },
            onImportCsv = {
                onImportDocument("csv", "", arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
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
                if (viewModel.telecom.setRingerMode(mode)) {
                    onRingerModeChanged(mode)
                    viewModel.showMessage("تم تغيير وضع الرنين")
                }
            },
            onUpdateSettings = { viewModel.updateSettings(it) },
            onOpenCallPreview = { viewModel.openTools(ToolsDestination.CALL_PREVIEW) },
            onBack = { viewModel.goBackFromTools() },
        )
        ToolsDestination.NUMBER_TOOLS -> NumberToolsScreen(
            homeCountryCode = settings.homeCountryCode,
            clipboardText = "",
            onReadClipboard = { viewModel.readRawClipboardText() },
            onCall = { viewModel.requestCall(it) },
            onWhatsApp = { viewModel.telecom.openWhatsApp(it) },
            onSms = { viewModel.telecom.openSms(it, simSlot = settings.defaultSmsSim) },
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
        ToolsDestination.DIAGNOSTICS_BACKUP -> {
            val hasCallPhonePerm = remember(resumeTick, hasContactsPerm, hasCallLogPerm) { viewModel.telecom.hasCallPhonePermission() }
            val isDefaultDialer = remember(resumeTick, hasContactsPerm, hasCallLogPerm) { viewModel.telecom.isDefaultDialer() }
            val isScreeningHolder = remember(resumeTick, hasContactsPerm, hasCallLogPerm) { viewModel.telecom.isCallScreeningHolder() }
            val isIgnoringBattery = remember(resumeTick) { viewModel.telecom.isIgnoringBatteryOptimizations() }
            DiagnosticsAndBackupScreen(
            settings = settings,
            hasContactsPerm = hasContactsPerm,
            hasCallLogPerm = hasCallLogPerm,
            hasCallPhonePerm = hasCallPhonePerm,
            isDefaultDialer = isDefaultDialer,
            isScreeningHolder = isScreeningHolder,
            isIgnoringBattery = isIgnoringBattery,
            onUpdateSettings = { viewModel.updateSettings(it) },
            onRequestDialerRole = {
                viewModel.telecom.createRequestDefaultDialerIntent()?.let(onLaunchRole)
                    ?: viewModel.showMessage("تعذر فتح طلب التطبيق الافتراضي")
            },
            onRequestScreeningRole = {
                viewModel.telecom.createRequestCallScreeningIntent()?.let(onLaunchRole)
                    ?: viewModel.showMessage("تعذر فتح طلب خدمة الحظر")
            },
            onRequestPerms = onLaunchPermissions,
            onTestFlash = { scope.launch(Dispatchers.IO) { viewModel.telecom.blinkFlash(3) } },
            onTestTts = { viewModel.telecom.speakArabic("تجربة نطق اسم المتصل من تطبيق الهاتف") },
            onExportJsonBackup = { pass ->
                scope.launch {
                    val out = viewModel.buildJsonBackup(pass)
                    if (out.isNotBlank()) onExportDocument(out, "alhatef_backup.json")
                }
            },
            onImportJsonBackup = { pass ->
                onImportDocument("json", pass, arrayOf("application/json", "*/*"))
            },
            onExportVcf = {
                scope.launch {
                    val vcf = withContext(Dispatchers.IO) { viewModel.buildVcfExport() }
                    onExportDocument(vcf, "alhatef_contacts.vcf")
                }
            },
            onImportVcf = {
                onImportDocument("vcf", "", arrayOf("text/x-vcard", "text/vcard", "*/*"))
            },
            onResetSettings = { viewModel.resetSettingsOnly() },
            onClearLocalData = { viewModel.clearLocalExtras() },
            onBack = { viewModel.goBackFromTools() },
        )
        }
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
            onCopy = { viewModel.telecom.copyToClipboard("my_card", it); viewModel.showMessage("تم نسخ بيانات بطاقتك الشخصية") },
            onShowMessage = { viewModel.showMessage(it) },
            onBack = { viewModel.goBackFromTools() },
        )
        ToolsDestination.CALLER_ANNOUNCEMENT -> CallerAnnouncementScreen(
            settings = settings,
            onUpdateSettings = { viewModel.updateSettings(it) },
            onTestSpeak = { phrase, rate, pitch ->
                viewModel.telecom.speakArabic(phrase, speechRate = rate, pitch = pitch)
            },
            onStopSpeak = { viewModel.telecom.stopSpeaking() },
            onBack = { viewModel.goBackFromTools() },
        )
        ToolsDestination.CALL_RECORDINGS -> CallRecordingsPage(
            settings = settings,
            allContacts = allContacts,
            onUpdateSettings = { viewModel.updateSettings(it) },
            onBack = { viewModel.goBackFromTools() },
            onShowMessage = { viewModel.showMessage(it) },
        )
        ToolsDestination.CALL_PREVIEW -> Unit
    }
}
