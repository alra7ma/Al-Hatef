package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AlHatefApp
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BlockedEventEntity
import com.example.data.local.BlockedRuleEntity
import com.example.data.local.CallLogFlagEntity
import com.example.data.local.CallNoteEntity
import com.example.data.local.CallScriptEntity
import com.example.data.local.CampaignItemEntity
import com.example.data.local.ContactMetaEntity
import com.example.data.local.CustomGroupEntity
import com.example.data.local.EmergencyCardEntity
import com.example.data.local.LocalContactEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SpeedDialEntity
import com.example.data.local.UssdCodeEntity
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.CallDirection
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.CallStats
import com.example.data.model.ContactEntry
import com.example.data.model.CrmStage
import com.example.data.model.SimInfo
import com.example.data.model.ToolsDestination
import com.example.util.ArabicPhoneUtils
import com.example.util.BackupCryptoUtils
import com.example.util.VcfCsvBackupUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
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

    private val _selectedTab = MutableStateFlow(AppTab.KEYPAD)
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
    private var redialJob: kotlinx.coroutines.Job? = null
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

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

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

    // Unified contacts (computed off Main thread)
    val allContacts: StateFlow<List<ContactEntry>> = combine(
        _rawSystemContacts,
        localContacts,
        contactMeta,
        _isDecoyMode,
    ) { sys, loc, meta, decoy ->
        if (decoy) emptyList() else repo.mergeWithMeta(sys, loc, meta)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Enriched call logs (O(N+M) contact hash join on Default dispatcher)
    val allCallLogs: StateFlow<List<CallLogEntry>> = combine(
        _rawCallLogs,
        allContacts,
        callLogFlags,
        callNotes,
        _isDecoyMode,
    ) { logs, contacts, flags, notes, decoy ->
        if (decoy) return@combine emptyList()
        val contactsBySuffix = HashMap<String, ContactEntry>(contacts.size * 2)
        for (c in contacts) {
            val primaryKey = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
            if (primaryKey.length >= 7) contactsBySuffix.putIfAbsent(primaryKey, c)
            for (n in c.numbers) {
                val altKey = ArabicPhoneUtils.digitsOnly(n.number).takeLast(9)
                if (altKey.length >= 7) contactsBySuffix.putIfAbsent(altKey, c)
            }
        }
        val flagMap = flags.associateBy { it.callKey }
        val noteMap = notes.groupBy { ArabicPhoneUtils.digitsOnly(it.normalizedNumber).takeLast(9) }
        logs.map { log ->
            val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
            val matched = if (key.length >= 7) contactsBySuffix[key] else contacts.firstOrNull { ArabicPhoneUtils.numbersMatch(it.primaryNumber, log.number) }
            val flag = flagMap[key] ?: flagMap[log.id.toString()]
            val latestNote = noteMap[key]?.firstOrNull()?.note.orEmpty()
            log.copy(
                cachedName = matched?.displayName ?: log.cachedName,
                isSaved = matched != null,
                isPinned = flag?.isPinned == true,
                isStarred = flag?.isStarred == true,
                callbackDone = flag?.callbackDone == true,
                note = latestNote,
            )
        }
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

    val keypadMatches: StateFlow<List<ContactEntry>> = combine(_dialInput, allContacts) { query, contacts ->
        if (query.isBlank()) emptyList()
        else {
            val cleanQ = ArabicPhoneUtils.convertEasternDigits(query.trim())
            val qDigits = ArabicPhoneUtils.digitsOnly(cleanQ)
            contacts.asSequence()
                .filter { c ->
                    !c.isArchived && !c.isVaulted &&
                        ArabicPhoneUtils.matchesQuery(query, c.displayName, c.primaryNumber, "${c.notes} ${c.organization} ${c.jobTitle} ${c.customTag}")
                }
                .map { c ->
                    val numDigits = ArabicPhoneUtils.digitsOnly(c.primaryNumber)
                    val score = when {
                        qDigits.isNotEmpty() && numDigits.startsWith(qDigits) -> 100
                        qDigits.isNotEmpty() && ArabicPhoneUtils.toT9(c.displayName).startsWith(qDigits) -> 90
                        qDigits.isNotEmpty() && numDigits.contains(qDigits) -> 70
                        else -> 50
                    } + (if (c.isStarred) 15 else 0) + (if (c.preferredSim in 1..2) 3 else 0)
                    c to score
                }
                .sortedByDescending { it.second }
                .take(6)
                .map { it.first }
                .toList()
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repo.seedDefaultsIfEmpty()
            val cur = prefs.current()
            if (!appliedInitialStartTab) {
                appliedInitialStartTab = true
                _selectedTab.value = cur.startTab
            }
            if (cur.pinEnabled && cur.appPinHash.isNotBlank() && !cur.lockRecentsOnly) {
                _isLocked.value = true
            }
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
                coroutineScope {
                    val contactsDeferred = async { repo.loadSystemContacts() }
                    val logsDeferred = async { repo.loadSystemCallLogs() }
                    _rawSystemContacts.value = contactsDeferred.await()
                    _rawCallLogs.value = logsDeferred.await()
                }
                checkClipboard()
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun checkClipboard() {
        viewModelScope.launch {
            val s = prefs.current()
            if (s.clipboardAutoDetect) {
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
        val cm = app.getSystemService(android.content.ClipboardManager::class.java) ?: return ""
        val clip = cm.primaryClip ?: return ""
        if (clip.itemCount == 0) return ""
        return clip.getItemAt(0)?.coerceToText(app)?.toString().orEmpty()
    }

    fun dismissClipboard() {
        _clipboardPhone.value = null
        _clipboardPhones.value = emptyList()
    }

    fun setTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab != AppTab.TOOLS) _toolsDest.value = ToolsDestination.HUB
    }

    fun openTools(dest: ToolsDestination) {
        _selectedTab.value = AppTab.TOOLS
        _toolsDest.value = dest
    }

    fun goBackFromTools(): Boolean {
        return if (_selectedTab.value == AppTab.TOOLS && _toolsDest.value != ToolsDestination.HUB) {
            _toolsDest.value = ToolsDestination.HUB
            true
        } else false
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
        } else {
            _selectedContact.value = contact
        }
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
        val interval = settings.value.autoRedialIntervalSec.coerceIn(5, 60)
        if (clean.isBlank()) return
        redialJob?.cancel()
        redialSimSlot = simSlot
        redialJob = viewModelScope.launch {
            for (sec in interval downTo 1) {
                _redialCountdown.value = clean to sec
                kotlinx.coroutines.delay(1000)
            }
            _redialCountdown.value = null
            executeCall(clean, redialSimSlot)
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
            val last = settings.value.lastCallNumber
            if (last.isNotBlank()) {
                _dialInput.value = last
            } else {
                showMessage("أدخل رقماً للاتصال")
            }
            return
        }
        val s = settings.value
        val isIntl = ArabicPhoneUtils.isInternationalNumber(cleaned, s.homeCountryCode)
        if (s.confirmBeforeCall || (s.confirmInternational && isIntl)) {
            _pendingConfirmCall.value = cleaned to simSlot
        } else {
            executeCall(cleaned, simSlot)
        }
    }

    fun confirmPendingCall() {
        val pair = _pendingConfirmCall.value ?: return
        _pendingConfirmCall.value = null
        executeCall(pair.first, pair.second)
    }

    fun dismissPendingCall() { _pendingConfirmCall.value = null }

    private fun executeCall(number: String, simSlot: Int) {
        val ok = telecom.placeCall(number, simSlot)
        if (ok) {
            telecom.vibrateTap(settings.value.connectVibrate, strong = true)
            updateSettings { it.copy(lastCallNumber = number) }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { prefs.update(transform) }
    }

    fun showMessage(msg: String) {
        viewModelScope.launch { _snackbar.emit(msg) }
    }

    // Blocking
    fun blockNumber(number: String, category: String = "مزعج", reason: String = "", type: String = "EXACT", isWhitelist: Boolean = false) {
        val clean = ArabicPhoneUtils.cleanDialInput(number)
        if (clean.isBlank()) return
        viewModelScope.launch {
            dao.upsertBlockedRule(
                BlockedRuleEntity(pattern = clean, ruleType = type, category = category, reason = reason, isWhitelist = isWhitelist)
            )
            showMessage(if (isWhitelist) "تمت الإضافة للقائمة البيضاء" else "تم حظر الرقم بنجاح")
        }
    }

    fun deleteBlockRule(id: Long) {
        viewModelScope.launch {
            dao.deleteBlockedRule(id)
            showMessage("تم حذف القاعدة")
        }
    }

    fun toggleBlockRule(rule: BlockedRuleEntity) {
        viewModelScope.launch {
            dao.upsertBlockedRule(rule.copy(isEnabled = !rule.isEnabled))
        }
    }

    fun clearBlockedEvents() {
        viewModelScope.launch {
            dao.clearBlockedEvents()
            showMessage("تم مسح سجل الحظر")
        }
    }

    fun addRegionalSpamPack(packKey: String) {
        val rulesToAdd = when (packKey) {
            "EG_MARKETING" -> listOf(
                Triple("19", "PREFIX", "خطوط ساخنة وترويج"),
                Triple("16", "PREFIX", "عروض ومبيعات"),
                Triple("022", "PREFIX", "تسويق أرضي القاهرة"),
            )
            "SA_PROMO" -> listOf(
                Triple("9200", "PREFIX", "مراكز اتصال ترويجية"),
                Triple("800", "PREFIX", "أرقام مجانية تسويقية"),
            )
            "UAE_PROMO" -> listOf(
                Triple("800", "PREFIX", "مبيعات الإمارات"),
                Triple("600", "PREFIX", "مراكز خدمات وترويج"),
            )
            "INTL_SCAM" -> listOf(
                Triple("+224", "COUNTRY", "مكالمات دولية مشبوهة"),
                Triple("+247", "COUNTRY", "مكالمات دولية مشبوهة"),
                Triple("+882", "COUNTRY", "أرقام أقمار صناعية مكلفة"),
            )
            else -> emptyList()
        }
        viewModelScope.launch {
            rulesToAdd.forEach { (pat, type, cat) ->
                dao.upsertBlockedRule(BlockedRuleEntity(pattern = pat, ruleType = type, category = cat, reason = "حزمة حماية جاهزة"))
            }
            showMessage("تمت إضافة ${rulesToAdd.size} قواعد حماية")
        }
    }

    // Contacts & Metadata
    fun addContact(
        name: String,
        phone: String,
        secondary: String = "",
        email: String = "",
        org: String = "",
        jobTitle: String = "",
        address: String = "",
        birthday: String = "",
        notes: String = "",
        tag: String = "",
        photoUri: String? = null,
        saveToSystem: Boolean = true,
        expiresInHours: Int = 0,
    ) {
        if (name.isBlank() || phone.isBlank()) {
            showMessage("الاسم ورقم الهاتف مطلوبان")
            return
        }
        viewModelScope.launch {
            val cleanPhone = ArabicPhoneUtils.cleanDialInput(phone)
            if (saveToSystem && telecom.hasPermission(android.Manifest.permission.WRITE_CONTACTS)) {
                repo.insertSystemContact(name.trim(), cleanPhone, email.trim(), org.trim())
            } else {
                val exp = if (expiresInHours > 0) System.currentTimeMillis() + expiresInHours * 3_600_000L else 0L
                dao.upsertLocalContact(
                    LocalContactEntity(
                        displayName = name.trim(),
                        phoneNumber = cleanPhone,
                        secondaryNumber = ArabicPhoneUtils.cleanDialInput(secondary),
                        email = email.trim(),
                        organization = org.trim(),
                        jobTitle = jobTitle.trim(),
                        address = address.trim(),
                        birthday = birthday.trim(),
                        notes = notes.trim(),
                        tag = tag,
                        photoUri = photoUri,
                        expiresAt = exp,
                    )
                )
            }
            if (tag.isNotBlank() || notes.isNotBlank() || birthday.isNotBlank() || jobTitle.isNotBlank()) {
                val key = ArabicPhoneUtils.digitsOnly(cleanPhone).takeLast(9)
                if (key.isNotEmpty()) {
                    val prev = dao.getContactMeta(key) ?: ContactMetaEntity(normalizedNumber = key)
                    dao.upsertContactMeta(
                        prev.copy(
                            customTag = tag.ifBlank { prev.customTag },
                            notes = notes.trim().ifBlank { prev.notes },
                            company = org.trim().ifBlank { prev.company },
                            jobTitle = jobTitle.trim().ifBlank { prev.jobTitle },
                            birthday = birthday.trim().ifBlank { prev.birthday },
                            updatedAt = System.currentTimeMillis(),
                        )
                    )
                }
            }
            refreshSystemData()
            showMessage("تم حفظ جهة الاتصال")
        }
    }

    fun deleteLocalContact(id: Long) {
        viewModelScope.launch {
            if (id < 0) {
                dao.deleteLocalContact(-id)
                _selectedContact.value = null
                showMessage("تم حذف جهة الاتصال المحلية")
            }
        }
    }

    fun saveContactMeta(
        number: String,
        tag: String? = null,
        notes: String? = null,
        preferredSim: Int? = null,
        crmStage: CrmStage? = null,
        dealValue: String? = null,
        rating: Int? = null,
        isArchived: Boolean? = null,
        isVaulted: Boolean? = null,
        isEmergency: Boolean? = null,
        isLocked: Boolean? = null,
        birthday: String? = null,
        periodicDays: Int? = null,
    ) {
        val key = ArabicPhoneUtils.digitsOnly(number).takeLast(9)
        if (key.isEmpty()) return
        viewModelScope.launch {
            val prev = dao.getContactMeta(key) ?: ContactMetaEntity(normalizedNumber = key)
            dao.upsertContactMeta(
                prev.copy(
                    customTag = tag ?: prev.customTag,
                    notes = notes ?: prev.notes,
                    preferredSim = preferredSim ?: prev.preferredSim,
                    crmStage = crmStage?.name ?: prev.crmStage,
                    dealValue = dealValue ?: prev.dealValue,
                    rating = rating ?: prev.rating,
                    isArchived = isArchived ?: prev.isArchived,
                    isVaulted = isVaulted ?: prev.isVaulted,
                    isEmergencyAllowed = isEmergency ?: prev.isEmergencyAllowed,
                    isLocked = isLocked ?: prev.isLocked,
                    birthday = birthday ?: prev.birthday,
                    periodicContactDays = periodicDays ?: prev.periodicContactDays,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            showMessage("تم تحديث البيانات")
        }
    }

    // Call log actions
    fun toggleCallPin(log: CallLogEntry) {
        val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
        viewModelScope.launch {
            val cur = dao.getCallLogFlag(key) ?: CallLogFlagEntity(key)
            dao.upsertCallLogFlag(cur.copy(isPinned = !cur.isPinned, updatedAt = System.currentTimeMillis()))
        }
    }

    fun toggleCallStar(log: CallLogEntry) {
        val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
        viewModelScope.launch {
            val cur = dao.getCallLogFlag(key) ?: CallLogFlagEntity(key)
            dao.upsertCallLogFlag(cur.copy(isStarred = !cur.isStarred, updatedAt = System.currentTimeMillis()))
        }
    }

    fun markCallbackDone(log: CallLogEntry, done: Boolean) {
        val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
        viewModelScope.launch {
            val cur = dao.getCallLogFlag(key) ?: CallLogFlagEntity(key)
            dao.upsertCallLogFlag(cur.copy(callbackDone = done, updatedAt = System.currentTimeMillis()))
            showMessage(if (done) "تم وضع علامة تمت المعاودة" else "تمت إعادة المكالمة للمتابعة")
        }
    }

    fun deleteCallLog(log: CallLogEntry) {
        viewModelScope.launch {
            val ok = repo.deleteSystemCallLogById(log.id)
            if (ok) {
                _rawCallLogs.value = _rawCallLogs.value.filterNot { it.id == log.id }
                showMessage("تم حذف المكالمة من السجل")
            } else {
                showMessage("يلزم منح صلاحية تعديل السجل لحذف المكالمة")
            }
        }
    }

    fun clearAllCallLogs() {
        viewModelScope.launch {
            if (repo.clearAllSystemCallLogs()) {
                _rawCallLogs.value = emptyList()
                showMessage("تم مسح سجل المكالمات")
            } else {
                showMessage("يلزم صلاحية تعديل سجل المكالمات")
            }
        }
    }

    // Notes, Reminders, SpeedDial, QuickReplies, USSD, Automation, Campaigns
    fun addCallNote(number: String, note: String, outcome: String = "ناجحة") {
        if (note.isBlank()) return
        viewModelScope.launch {
            dao.insertCallNote(
                CallNoteEntity(
                    normalizedNumber = ArabicPhoneUtils.normalizeNumberForMatch(number),
                    outcome = outcome,
                    note = note.trim(),
                )
            )
            showMessage("تم حفظ الملاحظة")
        }
    }

    fun deleteCallNote(id: Long) { viewModelScope.launch { dao.deleteCallNote(id) } }

    fun clearAllCallNotes() {
        viewModelScope.launch {
            dao.clearCallNotes()
            showMessage("تم مسح جميع ملاحظات المكالمات")
        }
    }

    fun addReminder(contactName: String, phone: String, title: String, dueAt: Long, priority: String = "عادي") {
        viewModelScope.launch {
            dao.upsertReminder(
                ReminderEntity(
                    contactName = contactName.ifBlank { phone },
                    phoneNumber = phone,
                    title = title.ifBlank { "معاودة الاتصال" },
                    dueAt = dueAt,
                    priority = priority,
                )
            )
            showMessage("تمت إضافة التذكير")
        }
    }

    fun toggleReminderDone(reminder: ReminderEntity) {
        viewModelScope.launch { dao.setReminderDone(reminder.id, !reminder.isDone) }
    }

    fun deleteReminder(id: Long) { viewModelScope.launch { dao.deleteReminder(id) } }

    fun setSpeedDial(page: Int, slot: Int, label: String, phone: String) {
        viewModelScope.launch {
            dao.upsertSpeedDial(SpeedDialEntity("${page}_$slot", page, slot, label.ifBlank { phone }, phone))
            showMessage("تم حفظ اختصار الطلب السريع ($slot)")
        }
    }

    fun deleteSpeedDial(slotKey: String) {
        viewModelScope.launch { dao.deleteSpeedDial(slotKey) }
    }

    fun addQuickReply(title: String, body: String, category: String = "عام") {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            dao.upsertQuickReply(QuickReplyEntity(title = title.trim(), body = body.trim(), category = category))
            showMessage("تمت إضافة القالب")
        }
    }

    fun deleteQuickReply(id: Long) { viewModelScope.launch { dao.deleteQuickReply(id) } }

    fun addUssdCode(title: String, code: String, carrier: String = "عام") {
        if (title.isBlank() || code.isBlank()) return
        viewModelScope.launch {
            dao.upsertUssdCode(UssdCodeEntity(title = title.trim(), code = code.trim(), carrier = carrier.trim().ifBlank { "عام" }))
            showMessage("تم حفظ الرمز السريع")
        }
    }

    fun deleteUssdCode(id: Long) { viewModelScope.launch { dao.deleteUssdCode(id) } }

    fun addAutomationRule(title: String, triggerType: String, triggerValue: String, actionType: String, actionValue: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            dao.upsertAutomationRule(
                AutomationRuleEntity(
                    title = title.trim(),
                    triggerType = triggerType,
                    triggerValue = triggerValue,
                    actionType = actionType,
                    actionValue = actionValue,
                )
            )
            showMessage("تم إنشاء القاعدة الذكية")
        }
    }

    fun toggleAutomationRule(rule: AutomationRuleEntity) {
        viewModelScope.launch { dao.setAutomationRuleEnabled(rule.id, !rule.isEnabled) }
    }

    fun deleteAutomationRule(id: Long) { viewModelScope.launch { dao.deleteAutomationRule(id) } }

    fun addCampaignItem(name: String, phone: String, campaignName: String = "حملة المتابعة") {
        if (phone.isBlank()) return
        viewModelScope.launch {
            dao.upsertCampaignItem(CampaignItemEntity(campaignName = campaignName, contactName = name.ifBlank { phone }, phoneNumber = phone))
            showMessage("تمت الإضافة لقائمة الاتصال")
        }
    }

    fun updateCampaignStatus(item: CampaignItemEntity, status: String, note: String = item.note) {
        viewModelScope.launch {
            dao.upsertCampaignItem(
                item.copy(status = status, attempts = item.attempts + 1, note = note, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun deleteCampaignItem(id: Long) { viewModelScope.launch { dao.deleteCampaignItem(id) } }

    fun saveEmergencyCard(card: EmergencyCardEntity) {
        viewModelScope.launch {
            dao.upsertEmergencyCard(card)
            showMessage("تم حفظ بطاقة الطوارئ الطبية")
        }
    }

    // Security PIN
    fun verifyPin(pin: String): Boolean {
        val hash = ArabicPhoneUtils.sha256(pin)
        val s = settings.value
        return when {
            hash == s.appPinHash -> {
                _isLocked.value = false
                _isDecoyMode.value = false
                true
            }
            s.decoyPinHash.isNotBlank() && hash == s.decoyPinHash -> {
                _isLocked.value = false
                _isDecoyMode.value = true
                true
            }
            else -> false
        }
    }

    fun lockNow() {
        if (settings.value.pinEnabled && settings.value.appPinHash.isNotBlank()) {
            _isLocked.value = true
        }
    }

    fun setAppPin(pin: String, decoyPin: String = "") {
        if (pin.length >= 4 && decoyPin.length >= 4 && pin == decoyPin) {
            showMessage("الرمز الوهمي يجب أن يختلف عن الرمز الحقيقي")
            return
        }
        updateSettings {
            val enabled = pin.length >= 4
            it.copy(
                pinEnabled = enabled,
                appPinHash = if (enabled) ArabicPhoneUtils.sha256(pin) else "",
                decoyPinHash = when {
                    !enabled -> ""
                    decoyPin.length >= 4 -> ArabicPhoneUtils.sha256(decoyPin)
                    else -> it.decoyPinHash
                },
            )
        }
        showMessage(if (pin.length >= 4) "تم تفعيل رمز الحماية" else "تم إلغاء قفل التطبيق")
    }

    fun markAllMissedDone() {
        viewModelScope.launch {
            allCallLogs.value.filter { it.direction == CallDirection.MISSED && !it.callbackDone }.forEach { log ->
                val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
                if (key.isNotEmpty()) {
                    val cur = dao.getCallLogFlag(key) ?: CallLogFlagEntity(key)
                    dao.upsertCallLogFlag(cur.copy(callbackDone = true, updatedAt = System.currentTimeMillis()))
                }
            }
            showMessage("تم تحديد كل المكالمات الفائتة كمقروءة")
        }
    }

    fun addCustomGroup(name: String, colorHex: String, preferredSim: Int = 0) {
        if (name.isBlank()) return
        viewModelScope.launch {
            dao.upsertCustomGroup(CustomGroupEntity(name = name.trim(), colorHex = colorHex, preferredSim = preferredSim))
            showMessage("تم إنشاء المجموعة")
        }
    }

    fun deleteCustomGroup(id: Long) {
        viewModelScope.launch { dao.deleteCustomGroup(id) }
    }

    fun addCallScript(title: String, body: String, category: String = "مبيعات") {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            dao.upsertCallScript(CallScriptEntity(title = title.trim(), body = body.trim(), category = category))
            showMessage("تم حفظ نص المكالمة")
        }
    }

    fun deleteCallScript(id: Long) {
        viewModelScope.launch { dao.deleteCallScript(id) }
    }

    fun mergeDuplicateGroup(group: List<ContactEntry>) {
        if (group.size < 2) return
        viewModelScope.launch {
            val primary = group.first()
            val mergedNote = group.mapNotNull { it.notes.takeIf(String::isNotBlank) }.distinct().joinToString(" | ")
            val mergedEmail = group.firstOrNull { it.email.isNotBlank() }?.email.orEmpty()
            val mergedTag = group.firstOrNull { it.customTag.isNotBlank() }?.customTag.orEmpty()
            val mergedOrg = group.firstOrNull { it.organization.isNotBlank() }?.organization.orEmpty()
            val key = ArabicPhoneUtils.digitsOnly(primary.primaryNumber).takeLast(9)
            val prev = dao.getContactMeta(key) ?: ContactMetaEntity(normalizedNumber = key)
            dao.upsertContactMeta(
                prev.copy(
                    notes = mergedNote,
                    customTag = mergedTag,
                    company = mergedOrg,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            // Remove extra local-only duplicates cleanly
            group.drop(1).filter { it.isLocalOnly }.forEach { extra ->
                dao.deleteLocalContact(-extra.id)
            }
            if (primary.isLocalOnly && mergedEmail.isNotBlank()) {
                val existingLocal = localContacts.value.firstOrNull { it.id == -primary.id }
                if (existingLocal != null) {
                    dao.upsertLocalContact(existingLocal.copy(email = mergedEmail, notes = mergedNote, tag = mergedTag))
                }
            }
            showMessage("تم دمج بيانات ${group.size} جهات اتصال بنجاح")
        }
    }

    fun importContactsCsv(content: String) {
        viewModelScope.launch {
            val parsed = VcfCsvBackupUtils.parseContactsCsv(content)
            parsed.forEach { dao.upsertLocalContact(it) }
            showMessage("تم استيراد ${parsed.size} عميل من CSV")
        }
    }

    // Export / Import (supports optional AES-256-GCM password!)
    suspend fun buildJsonBackup(password: String = ""): String {
        val raw = VcfCsvBackupUtils.exportJsonBackup(dao)
        return if (password.isNotBlank()) BackupCryptoUtils.encrypt(raw, password) else raw
    }

    fun restoreJsonBackup(rawContent: String, password: String = "") {
        viewModelScope.launch {
            runCatching {
                val json = if (BackupCryptoUtils.isEncrypted(rawContent)) {
                    require(password.isNotBlank()) { "هذا الملف مشفّر — أدخل كلمة المرور أولاً" }
                    BackupCryptoUtils.decrypt(rawContent, password)
                } else rawContent
                VcfCsvBackupUtils.importJsonBackup(dao, json)
            }
                .onSuccess { showMessage("تمت استعادة $it عنصر بنجاح") }
                .onFailure { showMessage(it.message ?: "فشل استعادة النسخة: تأكد من الملف وكلمة المرور") }
        }
    }

    fun buildVcfExport(): String = VcfCsvBackupUtils.buildVcfAll(allContacts.value)
    fun importVcf(content: String) {
        viewModelScope.launch {
            val parsed = VcfCsvBackupUtils.parseVcf(content)
            parsed.forEach { dao.upsertLocalContact(it) }
            showMessage("تم استيراد ${parsed.size} جهة اتصال")
        }
    }

    fun buildCsvExport(): String = VcfCsvBackupUtils.buildCallLogCsv(allCallLogs.value)

    fun resetSettingsOnly() {
        viewModelScope.launch {
            prefs.resetDefaultsKeepingOnboarding()
            showMessage("تمت إعادة ضبط الإعدادات للوضع الافتراضي")
        }
    }

    fun clearLocalExtras() {
        viewModelScope.launch {
            dao.clearBlockedRules()
            dao.clearBlockedEvents()
            dao.clearContactMeta()
            dao.clearCallNotes()
            dao.clearReminders()
            dao.clearSpeedDial()
            dao.clearCampaignItems()
            dao.clearLocalContacts()
            dao.clearCustomGroups()
            dao.clearCallScripts()
            showMessage("تم مسح البيانات المحلية بنجاح")
        }
    }

    override fun onCleared() {
        super.onCleared()
        telecom.release()
    }
}
