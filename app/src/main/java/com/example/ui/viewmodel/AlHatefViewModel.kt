package com.example.ui.viewmodel

import android.app.Application
import android.content.ClipboardManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AlHatefApp
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BlockedRuleEntity
import com.example.data.local.CampaignItemEntity
import com.example.data.local.EmergencyCardEntity
import com.example.data.local.ReminderEntity
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.CallStats
import com.example.data.model.ContactEntry
import com.example.data.model.CrmStage
import com.example.data.model.SimInfo
import com.example.data.model.ToolsDestination
import com.example.system.CallReminderScheduler
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlHatefViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AlHatefApp
    private val repo = app.repository
    val dao = app.database.dao()
    val prefs = app.preferences
    val telecom = app.telecomHelper

    val settings: StateFlow<AppSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _selectedTab = MutableStateFlow(prefs.fastStartTab())
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _toolsDest = MutableStateFlow(ToolsDestination.HUB)
    val toolsDest: StateFlow<ToolsDestination> = _toolsDest.asStateFlow()

    private val _dialInput = MutableStateFlow("")
    val dialInput: StateFlow<String> = _dialInput.asStateFlow()

    private val _clipboardPhone = MutableStateFlow<String?>(null)
    val clipboardPhone: StateFlow<String?> = _clipboardPhone.asStateFlow()

    private val _clipboardPhones = MutableStateFlow<List<String>>(emptyList())
    val clipboardPhones: StateFlow<List<String>> = _clipboardPhones.asStateFlow()

    private val _lockedContactPrompt = MutableStateFlow<ContactEntry?>(null)
    val lockedContactPrompt: StateFlow<ContactEntry?> = _lockedContactPrompt.asStateFlow()

    private val _redialCountdown = MutableStateFlow<Pair<String, Int>?>(null)
    val redialCountdown: StateFlow<Pair<String, Int>?> = _redialCountdown.asStateFlow()
    private var redialJob: Job? = null
    private var redialSimSlot: Int = 0

    private val _recentsFilter = MutableStateFlow(CallFilter.ALL)
    val recentsFilter: StateFlow<CallFilter> = _recentsFilter.asStateFlow()

    private val _recentsQuery = MutableStateFlow("")
    val recentsQuery: StateFlow<String> = _recentsQuery.asStateFlow()

    private val _contactsQuery = MutableStateFlow("")
    val contactsQuery: StateFlow<String> = _contactsQuery.asStateFlow()

    private val _selectedTag = MutableStateFlow("")
    val selectedTag: StateFlow<String> = _selectedTag.asStateFlow()

    private val _rawSystemContacts = MutableStateFlow<List<ContactEntry>>(emptyList())
    private val _rawCallLogs = MutableStateFlow<List<CallLogEntry>>(emptyList())
    private val _sims = MutableStateFlow<List<SimInfo>>(emptyList())
    val sims: StateFlow<List<SimInfo>> = _sims.asStateFlow()
    private val _hasContactsPerm = MutableStateFlow(false)
    val hasContactsPerm: StateFlow<Boolean> = _hasContactsPerm.asStateFlow()
    private val _hasCallLogPerm = MutableStateFlow(false)
    val hasCallLogPerm: StateFlow<Boolean> = _hasCallLogPerm.asStateFlow()
    private val _isLocked = MutableStateFlow(prefs.fastShouldStartLocked())
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()
    private val _isRecentsUnlocked = MutableStateFlow(false)
    val isRecentsUnlocked: StateFlow<Boolean> = _isRecentsUnlocked.asStateFlow()
    private val _isDecoyMode = MutableStateFlow(false)
    val isDecoyMode: StateFlow<Boolean> = _isDecoyMode.asStateFlow()
    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar = _snackbar.asSharedFlow()

    private val _pendingConfirmCall = MutableStateFlow<Pair<String, Int>?>(null)
    val pendingConfirmCall: StateFlow<Pair<String, Int>?> = _pendingConfirmCall.asStateFlow()

    private val _selectedContact = MutableStateFlow<ContactEntry?>(null)
    val selectedContact: StateFlow<ContactEntry?> = _selectedContact.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private var appliedInitialStartTab = false
    private var refreshJob: Job? = null

    private val recordsHelper = ViewModelRecordsHelper(
        scope = viewModelScope,
        dao = dao,
        repo = repo,
        telecom = telecom,
        onMessage = ::showMessage,
        onRefresh = ::refreshSystemData,
        onClearSelectedContact = { _selectedContact.value = null },
        onFilterRawLogs = { id -> _rawCallLogs.value = _rawCallLogs.value.filterNot { it.id == id } },
        onClearRawLogs = { _rawCallLogs.value = emptyList() },
        onScheduleReminder = { CallReminderScheduler.schedule(app, it) },
        onCancelReminder = { CallReminderScheduler.cancel(app, it) },
    )
    private val contactEditHelper = ViewModelContactEditHelper(
        app = app,
        scope = viewModelScope,
        dao = dao,
        onMessage = ::showMessage,
        onRefresh = ::refreshSystemData,
        onContactUpdated = { updated -> _selectedContact.value = updated },
    )
    private val backupHelper = ViewModelBackupHelper(
        viewModelScope, dao, prefs, ::showMessage,
        { CallReminderScheduler.schedule(app, it) }, { CallReminderScheduler.cancel(app, it) }, { _isDecoyMode.value },
    )
    private val tagsHelper = ViewModelTagsHelper(
        app = app,
        scope = viewModelScope,
        dao = dao,
        prefs = prefs,
        onMessage = ::showMessage,
        onTagRenamed = { oldName, newName -> if (_selectedTag.value == oldName) _selectedTag.value = newName },
        onTagDeleted = { name -> if (_selectedTag.value == name) _selectedTag.value = "" },
    )
    private val smsRolesHelper = ViewModelSmsAndRolesHelper(app, viewModelScope, telecom, ::showMessage)
    val smsThreads = smsRolesHelper.smsThreads
    val activeThreadMessages = smsRolesHelper.activeThreadMessages
    val activeThreadAddress = smsRolesHelper.activeThreadAddress
    val isDefaultSms = smsRolesHelper.isDefaultSms; val isDefaultDialer = smsRolesHelper.isDefaultDialer
    val smsActions: ViewModelSmsAndRolesHelper get() = smsRolesHelper; val smsExtras = smsRolesHelper.extrasState

    // Room Flows
    val blockedRules = dao.observeBlockedRules().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val blockedEvents = dao.observeBlockedEvents().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val callNotes = dao.observeAllCallNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reminders = dao.observeReminders().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val speedDial = dao.observeSpeedDial().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val quickReplies = dao.observeQuickReplies().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val ussdCodes = dao.observeUssdCodes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val automationRules = dao.observeAutomationRules().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val campaignItems = dao.observeCampaignItems().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val emergencyCard = dao.observeEmergencyCard().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val customGroups = dao.observeCustomGroups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val callScripts = dao.observeCallScripts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val contactMeta = dao.observeAllContactMeta().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val localContacts = dao.observeLocalContacts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val callLogFlags = dao.observeCallLogFlags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allContacts: StateFlow<List<ContactEntry>> = combine(
        _rawSystemContacts, localContacts, contactMeta, _isDecoyMode,
    ) { sys, loc, meta, decoy ->
        if (decoy) emptyList() else repo.mergeWithMeta(sys, loc, meta)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCallLogs: StateFlow<List<CallLogEntry>> = combine(
        _rawCallLogs, allContacts, callLogFlags, callNotes, _isDecoyMode,
    ) { logs, contacts, flags, notes, decoy ->
        enrichCallLogs(logs, contacts, flags, notes, decoy)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<CallStats> = combine(allCallLogs, settings) { logs, s ->
        repo.computeStats(logs, s.homeCountryCode)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CallStats())

    val duplicateGroups: StateFlow<List<List<ContactEntry>>> = combine(allContacts) { arr ->
        repo.findDuplicateContacts(arr[0])
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callCountsBySuffix: StateFlow<Map<String, Int>> = combine(allCallLogs) { arr ->
        buildCallCountsBySuffix(arr[0])
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val keypadMatchItems: StateFlow<List<KeypadMatchItem>> = combine(_dialInput, allContacts, callCountsBySuffix, ::matchKeypadItems)
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val keypadMatches: StateFlow<List<ContactEntry>> = keypadMatchItems.map { it.map(KeypadMatchItem::contact) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repo.seedDefaultsIfEmpty()
            val cur = prefs.current()
            if (!appliedInitialStartTab) {
                appliedInitialStartTab = true
                val visible = cur.visibleTabs()
                val desired = if (cur.startTab in visible) cur.startTab else visible.first()
                if (_selectedTab.value != desired) _selectedTab.value = desired
            }
            if (cur.pinEnabled && cur.appPinHash.isNotBlank() && !cur.lockRecentsOnly) _isLocked.value = true
            refreshSystemData()
        }
    }

    fun refreshSystemData() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            _refreshing.value = true
            try {
                _hasContactsPerm.value = telecom.hasContactsPermission()
                _hasCallLogPerm.value = telecom.hasCallLogPermission()
                _sims.value = telecom.getSimCards()
                smsRolesHelper.refreshRolesAndSms()
                coroutineScope {
                    val contactsDeferred = async { repo.loadSystemContacts() }
                    val logsDeferred = async { repo.loadSystemCallLogs() }
                    val newContacts = contactsDeferred.await()
                    val newLogs = logsDeferred.await()
                    _rawSystemContacts.value = newContacts
                    _rawCallLogs.value = newLogs
                }
                checkClipboard()
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun checkClipboard() {
        viewModelScope.launch {
            if (prefs.current().clipboardAutoDetect) {
                val all = telecom.readAllClipboardPhones()
                _clipboardPhones.value = all
                _clipboardPhone.value = all.firstOrNull()
            } else {
                _clipboardPhones.value = emptyList()
                _clipboardPhone.value = null
            }
        }
    }

    fun readRawClipboardText(): String {
        val cm = app.getSystemService(ClipboardManager::class.java) ?: return ""
        val clip = cm.primaryClip ?: return ""
        return if (clip.itemCount == 0) "" else clip.getItemAt(0)?.coerceToText(app)?.toString().orEmpty()
    }

    fun dismissClipboard() {
        _clipboardPhone.value = null
        _clipboardPhones.value = emptyList()
    }

    private data class NavEntry(val tab: AppTab, val toolsDest: ToolsDestination = ToolsDestination.HUB)

    private val navBackStack = ArrayDeque<NavEntry>()

    private fun pushCurrentNavIfDifferent(targetTab: AppTab, targetDest: ToolsDestination) {
        val current = NavEntry(_selectedTab.value, _toolsDest.value)
        val target = NavEntry(targetTab, targetDest)
        if (current != target && navBackStack.lastOrNull() != current) {
            navBackStack.addLast(current)
            if (navBackStack.size > 32) navBackStack.removeFirst()
        }
    }

    fun setTab(tab: AppTab) {
        appliedInitialStartTab = true
        pushCurrentNavIfDifferent(tab, ToolsDestination.HUB)
        _selectedTab.value = tab
        _toolsDest.value = ToolsDestination.HUB
    }

    fun openTools(dest: ToolsDestination) {
        appliedInitialStartTab = true
        pushCurrentNavIfDifferent(AppTab.TOOLS, dest)
        _selectedTab.value = AppTab.TOOLS
        _toolsDest.value = dest
    }

    fun goBack(): Boolean {
        val prev = navBackStack.removeLastOrNull() ?: return false
        _selectedTab.value = prev.tab
        _toolsDest.value = prev.toolsDest
        return true
    }

    fun resetToTab(tab: AppTab) {
        appliedInitialStartTab = true
        navBackStack.clear()
        _selectedTab.value = tab
        _toolsDest.value = ToolsDestination.HUB
    }

    fun goBackFromTools(): Boolean {
        if (_selectedTab.value == AppTab.TOOLS && _toolsDest.value != ToolsDestination.HUB) {
            val prev = navBackStack.removeLastOrNull()
            if (prev != null) {
                _selectedTab.value = prev.tab
                _toolsDest.value = prev.toolsDest
            } else {
                _toolsDest.value = ToolsDestination.HUB
            }
            return true
        }
        return goBack()
    }

    fun updateDialInput(value: String) {
        _dialInput.value = ArabicPhoneUtils.cleanDialInput(value, settings.value.convertEasternDigits)
    }

    fun appendDialDigit(ch: Char) {
        telecom.playDtmfTone(ch, settings.value.keypadSound)
        telecom.vibrateTap(settings.value.keypadVibrate)
        _dialInput.value += ch
    }

    fun deleteDialDigit() {
        telecom.vibrateTap(settings.value.keypadVibrate)
        if (_dialInput.value.isNotEmpty()) _dialInput.value = _dialInput.value.dropLast(1)
    }

    fun clearDialInput() {
        telecom.vibrateTap(settings.value.keypadVibrate, strong = true)
        _dialInput.value = ""
    }

    fun setRecentsFilter(filter: CallFilter) { _recentsFilter.value = filter }
    fun setRecentsQuery(query: String) { _recentsQuery.value = query }
    fun setContactsQuery(query: String) { _contactsQuery.value = query }
    fun setSelectedTag(tag: String) { _selectedTag.value = if (_selectedTag.value == tag) "" else tag }

    fun openContactDetail(contact: ContactEntry?) {
        if (contact != null && contact.isLocked && settings.value.pinEnabled && settings.value.appPinHash.isNotBlank()) {
            _lockedContactPrompt.value = contact
        } else _selectedContact.value = contact
    }

    fun unlockContactWithPin(pin: String): Boolean {
        val target = _lockedContactPrompt.value ?: return false
        val ok = ArabicPhoneUtils.sha256(pin) == settings.value.appPinHash
        if (ok) {
            _lockedContactPrompt.value = null
            _selectedContact.value = target
        }
        return ok
    }

    fun dismissLockedContactPrompt() { _lockedContactPrompt.value = null }

    fun startAutoRedial(number: String, simSlot: Int = settings.value.defaultSim) {
        val clean = ArabicPhoneUtils.cleanDialInput(number, settings.value.convertEasternDigits)
        if (clean.isBlank()) return
        val interval = settings.value.autoRedialIntervalSec.coerceIn(5, 60)
        val attempts = settings.value.autoRedialAttempts.coerceIn(1, 20)
        redialJob?.cancel(); redialSimSlot = simSlot
        redialJob = viewModelScope.launch {
            for (attempt in 1..attempts) {
                for (sec in interval downTo 1) { _redialCountdown.value = clean to sec; delay(1000) }
                _redialCountdown.value = null; executeCall(clean, redialSimSlot)
                if (attempt < attempts) {
                    delay(5000); while (com.example.call.CallManager.state.value.hasCall) delay(1000)
                    if (com.example.call.CallManager.state.value.endedDurationSec > 0L) break
                }
            }
        }
    }

    fun cancelAutoRedial() {
        redialJob?.cancel()
        redialJob = null
        _redialCountdown.value = null
    }

    fun requestCall(rawNumber: String, simSlot: Int = settings.value.defaultSim) {
        val cleaned = ArabicPhoneUtils.cleanDialInput(rawNumber, settings.value.convertEasternDigits)
        if (cleaned.isBlank()) {
            val last = allCallLogs.value.firstOrNull { it.number.isNotBlank() }?.number ?: settings.value.lastCallNumber
            if (last.isNotBlank()) _dialInput.value = last else showMessage("أدخل رقماً للاتصال")
            return
        }
        val s = settings.value
        val isIntl = ArabicPhoneUtils.isInternationalNumber(cleaned, s.homeCountryCode)
        if (s.confirmBeforeCall || (s.confirmInternational && isIntl)) _pendingConfirmCall.value = cleaned to simSlot
        else executeCall(cleaned, simSlot)
    }

    fun confirmPendingCall() {
        val pair = _pendingConfirmCall.value ?: return
        _pendingConfirmCall.value = null
        executeCall(pair.first, pair.second)
    }

    fun dismissPendingCall() { _pendingConfirmCall.value = null }

    private fun executeCall(number: String, simSlot: Int) {
        if (telecom.placeCall(number, simSlot)) {
            telecom.vibrateTap(settings.value.connectVibrate, strong = true)
            updateSettings { it.copy(lastCallNumber = number) }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) { viewModelScope.launch { prefs.update(transform) } }
    fun showMessage(msg: String) { viewModelScope.launch { _snackbar.emit(msg) } }

    fun pinTabToHome(tab: AppTab) = tagsHelper.pinTabToHome(tab)
    fun addCustomTag(rawName: String) = tagsHelper.addCustomTag(rawName)
    fun renameCustomTag(oldName: String, rawNewName: String) = tagsHelper.renameCustomTag(oldName, rawNewName)
    fun deleteCustomTag(name: String) = tagsHelper.deleteCustomTag(name)

    // Delegated record operations
    fun blockNumber(number: String, category: String = "مزعج", reason: String = "", type: String = "EXACT", isWhitelist: Boolean = false) =
        recordsHelper.blockNumber(number, category, reason, type, isWhitelist)
    fun deleteBlockRule(id: Long) = recordsHelper.deleteBlockRule(id)
    fun toggleBlockRule(rule: BlockedRuleEntity) = recordsHelper.toggleBlockRule(rule)
    fun clearBlockedEvents() = recordsHelper.clearBlockedEvents()
    fun addRegionalSpamPack(packKey: String) = recordsHelper.addRegionalSpamPack(packKey)

    fun addContact(
        name: String, phone: String, secondary: String = "", email: String = "", org: String = "",
        jobTitle: String = "", address: String = "", birthday: String = "", notes: String = "",
        tag: String = "", photoUri: String? = null, saveToSystem: Boolean = true, expiresInHours: Int = 0,
    ) = recordsHelper.addContact(name, phone, secondary, email, org, jobTitle, address, birthday, notes, tag, photoUri, saveToSystem, expiresInHours)
    fun deleteLocalContact(id: Long) = recordsHelper.deleteLocalContact(id)
    suspend fun loadContactEditDetails(contact: ContactEntry) = contactEditHelper.loadEditDetails(contact)
    fun updateContact(
        contact: ContactEntry,
        draft: com.example.data.repository.ContactEditDraft,
        onResult: (com.example.data.repository.ContactEditResult) -> Unit = {},
    ) = contactEditHelper.updateContact(contact, draft, onResult)
    fun saveContactMeta(
        number: String, tag: String? = null, notes: String? = null, preferredSim: Int? = null,
        crmStage: CrmStage? = null, dealValue: String? = null, rating: Int? = null,
        isArchived: Boolean? = null, isVaulted: Boolean? = null, isEmergency: Boolean? = null,
        isLocked: Boolean? = null, birthday: String? = null, periodicDays: Int? = null,
    ) = recordsHelper.saveContactMeta(number, tag, notes, preferredSim, crmStage, dealValue, rating, isArchived, isVaulted, isEmergency, isLocked, birthday, periodicDays)

    fun toggleCallPin(log: CallLogEntry) = recordsHelper.toggleCallPin(log)
    fun toggleCallStar(log: CallLogEntry) = recordsHelper.toggleCallStar(log)
    fun markCallbackDone(log: CallLogEntry, done: Boolean) = recordsHelper.markCallbackDone(log, done)
    fun markAllMissedDone() = recordsHelper.markAllMissedDone(allCallLogs.value)
    fun deleteCallLog(log: CallLogEntry) = recordsHelper.deleteCallLog(log)
    fun clearAllCallLogs() = recordsHelper.clearAllCallLogs()

    fun addCallNote(number: String, note: String, outcome: String = "ناجحة") = recordsHelper.addCallNote(number, note, outcome)
    fun deleteCallNote(id: Long) = recordsHelper.deleteCallNote(id)
    fun clearAllCallNotes() = recordsHelper.clearAllCallNotes()
    fun addReminder(contactName: String, phone: String, title: String, dueAt: Long, priority: String = "عادي") = recordsHelper.addReminder(contactName, phone, title, dueAt, priority)
    fun toggleReminderDone(reminder: ReminderEntity) = recordsHelper.toggleReminderDone(reminder)
    fun deleteReminder(id: Long) = recordsHelper.deleteReminder(id)
    fun setSpeedDial(page: Int, slot: Int, label: String, phone: String) = recordsHelper.setSpeedDial(page, slot, label, phone)
    fun deleteSpeedDial(slotKey: String) = recordsHelper.deleteSpeedDial(slotKey)
    fun deleteSpeedDialPage(page: Int) = recordsHelper.deleteSpeedDialPage(page)
    fun addQuickReply(title: String, body: String, category: String = "عام") = recordsHelper.addQuickReply(title, body, category)
    fun deleteQuickReply(id: Long) = recordsHelper.deleteQuickReply(id)
    fun saveQuickRejectReplies(bodies: List<String>) = recordsHelper.saveQuickRejectReplies(bodies)
    fun addUssdCode(title: String, code: String, carrier: String = "عام") = recordsHelper.addUssdCode(title, code, carrier)
    fun deleteUssdCode(id: Long) = recordsHelper.deleteUssdCode(id)
    fun addAutomationRule(title: String, triggerType: String, triggerValue: String, actionType: String, actionValue: String) = recordsHelper.addAutomationRule(title, triggerType, triggerValue, actionType, actionValue)
    fun toggleAutomationRule(rule: AutomationRuleEntity) = recordsHelper.toggleAutomationRule(rule)
    fun deleteAutomationRule(id: Long) = recordsHelper.deleteAutomationRule(id)
    fun addCampaignItem(name: String, phone: String, campaignName: String = "حملة المتابعة") = recordsHelper.addCampaignItem(name, phone, campaignName)
    fun updateCampaignStatus(item: CampaignItemEntity, status: String, note: String = item.note) = recordsHelper.updateCampaignStatus(item, status, note)
    fun deleteCampaignItem(id: Long) = recordsHelper.deleteCampaignItem(id)
    fun saveEmergencyCard(card: EmergencyCardEntity) = recordsHelper.saveEmergencyCard(card)
    fun addCustomGroup(name: String, colorHex: String, preferredSim: Int = 0) = recordsHelper.addCustomGroup(name, colorHex, preferredSim)
    fun deleteCustomGroup(id: Long) = recordsHelper.deleteCustomGroup(id)
    fun addCallScript(title: String, body: String, category: String = "مبيعات") = recordsHelper.addCallScript(title, body, category)
    fun deleteCallScript(id: Long) = recordsHelper.deleteCallScript(id)

    // Security PIN
    fun pinLockoutRemainingSec(): Int = com.example.util.PinSecurityHelper.remainingLockoutSec(app)
    fun verifyPin(pin: String): Boolean {
        val s = settings.value
        if (s.appPinHash.isBlank()) { _isLocked.value = false; _isRecentsUnlocked.value = true; return true }
        val lockRem = com.example.util.PinSecurityHelper.remainingLockoutSec(app)
        if (lockRem > 0) { showMessage("محاولات خاطئة متكررة — انتظر $lockRem ثانية"); return false }
        val isMain = com.example.util.PinSecurityHelper.verifyPinHash(pin, s.appPinHash)
        val isDecoy = !isMain && s.decoyPinHash.isNotBlank() && com.example.util.PinSecurityHelper.verifyPinHash(pin, s.decoyPinHash)
        if (isMain || isDecoy) {
            com.example.util.PinSecurityHelper.resetGuard(app)
            if (isMain && com.example.util.PinSecurityHelper.needsUpgrade(s.appPinHash)) updateSettings { it.copy(appPinHash = com.example.util.PinSecurityHelper.hashPin(pin)) }
            if (isDecoy && com.example.util.PinSecurityHelper.needsUpgrade(s.decoyPinHash)) updateSettings { it.copy(decoyPinHash = com.example.util.PinSecurityHelper.hashPin(pin)) }
            _isLocked.value = false; _isRecentsUnlocked.value = true; _isDecoyMode.value = isDecoy
            return true
        }
        val nextLock = com.example.util.PinSecurityHelper.recordFailure(app)
        if (nextLock > 0) showMessage("محاولات خاطئة متكررة — انتظر $nextLock ثانية")
        return false
    }
    fun lockNow() {
        val s = settings.value
        if (s.pinEnabled && s.appPinHash.isNotBlank()) { _isRecentsUnlocked.value = false; _isDecoyMode.value = false; if (!s.lockRecentsOnly) _isLocked.value = true }
    }
    fun setAppPin(pin: String, decoyPin: String = "") {
        if (pin.length in 1..3 || decoyPin.length in 1..3) { showMessage("رمز الحماية يجب أن يتكون من 4 أرقام على الأقل"); return }
        val existingDecoy = settings.value.decoyPinHash
        if (pin.length >= 4 && ((decoyPin.length >= 4 && pin == decoyPin) || (decoyPin.isBlank() && com.example.util.PinSecurityHelper.verifyPinHash(pin, existingDecoy)))) {
            showMessage("الرمز الوهمي يجب أن يختلف عن الرمز الحقيقي"); return
        }
        val enabled = pin.length >= 4
        if (!enabled) { _isDecoyMode.value = false; com.example.util.PinSecurityHelper.resetGuard(app) }
        updateSettings {
            it.copy(
                pinEnabled = enabled,
                appPinHash = if (enabled) com.example.util.PinSecurityHelper.hashPin(pin) else "",
                decoyPinHash = when { !enabled -> ""; decoyPin.length >= 4 -> com.example.util.PinSecurityHelper.hashPin(decoyPin); else -> it.decoyPinHash },
            )
        }
        showMessage(if (enabled) "تم تفعيل رمز الحماية" else "تم إلغاء قفل التطبيق")
    }

    // Delegated merge / backup / export / reset
    fun mergeDuplicateGroup(group: List<ContactEntry>) = backupHelper.mergeDuplicateGroup(group, localContacts.value)
    fun importContactsCsv(content: String) = backupHelper.importContactsCsv(content)
    suspend fun buildJsonBackup(password: String = ""): String =
        backupHelper.buildJsonBackup(password, allContacts.value, allCallLogs.value)
    fun restoreJsonBackup(rawContent: String, password: String = "") = backupHelper.restoreJsonBackup(
        rawContent, password, _rawSystemContacts.value.map { ArabicPhoneUtils.digitsOnly(it.primaryNumber).takeLast(9) }.filter { it.length >= 7 }.toSet(),
    )
    fun buildVcfExport(): String = backupHelper.buildVcfExport(allContacts.value)
    fun importVcf(content: String) = backupHelper.importVcf(content)
    fun buildCsvExport(): String = backupHelper.buildCsvExport(allCallLogs.value)
    fun resetSettingsOnly() = backupHelper.resetSettingsOnly()
    fun clearLocalExtras() = backupHelper.clearLocalExtras()

    // In-app SMS & Prayer Mode
    fun refreshSmsAndRoles() = smsRolesHelper.refreshRolesAndSms(); fun openSmsThread(address: String?) = smsRolesHelper.openThread(address)
    fun sendSms(address: String, body: String, simSlot: Int) = smsRolesHelper.sendSms(address, body, simSlot)
    fun activatePrayerMode(durationMin: Int) = smsRolesHelper.activatePrayerMode(durationMin); fun restorePrayerMode() = smsRolesHelper.restorePrayerMode()

    override fun onCleared() {
        super.onCleared()
        telecom.release()
    }
}
