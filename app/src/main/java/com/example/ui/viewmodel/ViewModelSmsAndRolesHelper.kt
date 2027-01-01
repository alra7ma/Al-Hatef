package com.example.ui.viewmodel

import android.app.Application
import com.example.data.prefs.SmsExtrasState
import com.example.data.prefs.SmsExtrasStore
import com.example.system.PrayerModeHelper
import com.example.system.SmsEvents
import com.example.system.SmsMessageItem
import com.example.system.SmsRepository
import com.example.system.SmsSettingsHelper
import com.example.system.SmsThreadSummary
import com.example.util.ArabicPhoneUtils
import com.example.util.TelecomHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ViewModelSmsAndRolesHelper(
    private val app: Application,
    private val scope: CoroutineScope,
    private val telecom: TelecomHelper,
    private val onMessage: (String) -> Unit,
) {
    val extrasStore = SmsExtrasStore(app)
    val extrasState: StateFlow<SmsExtrasState> = extrasStore.state

    private val _smsThreads = MutableStateFlow<List<SmsThreadSummary>>(emptyList())
    val smsThreads: StateFlow<List<SmsThreadSummary>> = _smsThreads.asStateFlow()

    private val _activeThreadMessages = MutableStateFlow<List<SmsMessageItem>>(emptyList())
    val activeThreadMessages: StateFlow<List<SmsMessageItem>> = _activeThreadMessages.asStateFlow()

    private val _activeThreadAddress = MutableStateFlow<String?>(null)
    val activeThreadAddress: StateFlow<String?> = _activeThreadAddress.asStateFlow()

    private val _isDefaultSms = MutableStateFlow(telecom.isDefaultSmsApp())
    val isDefaultSms: StateFlow<Boolean> = _isDefaultSms.asStateFlow()

    private val _isDefaultDialer = MutableStateFlow(telecom.isDefaultDialer())
    val isDefaultDialer: StateFlow<Boolean> = _isDefaultDialer.asStateFlow()

    private var threadLoadJob: Job? = null
    private var refreshSmsJob: Job? = null

    init {
        scope.launch {
            SmsEvents.refresh.collect {
                val openAddr = _activeThreadAddress.value
                if (!openAddr.isNullOrBlank()) openThread(openAddr) else refreshSms()
            }
        }
    }

    fun refreshRolesAndSms() {
        _isDefaultSms.value = telecom.isDefaultSmsApp()
        _isDefaultDialer.value = telecom.isDefaultDialer()
        refreshSms()
    }

    fun refreshSms() {
        refreshSmsJob?.cancel()
        refreshSmsJob = scope.launch {
            _smsThreads.value = SmsRepository.loadConversations(app)
        }
    }

    fun openThread(address: String?) {
        _activeThreadAddress.value = address
        threadLoadJob?.cancel()
        if (address.isNullOrBlank()) {
            _activeThreadMessages.value = emptyList()
            return
        }
        extrasStore.setUnreadOverride(address, false)
        threadLoadJob = scope.launch {
            val msgs = SmsRepository.loadMessagesForAddress(app, address)
            val threads = SmsRepository.loadConversations(app)
            if (_activeThreadAddress.value == address) {
                _activeThreadMessages.value = msgs
            }
            _smsThreads.value = threads
        }
    }

    fun sendSms(address: String, body: String, simSlot: Int) {
        if (address.isBlank() || body.isBlank()) {
            onMessage("أدخل رقم المستلم ونص الرسالة")
            return
        }
        if (!ArabicPhoneUtils.isSmsReplyableAddress(address)) {
            onMessage("لا يمكن الرد برسالة نصية على هذا المرسل (معرّف نصي فقط)")
            return
        }
        if (SmsRepository.hasSendSms(app) && telecom.isDefaultSmsApp()) {
            scope.launch {
                val settings = (app as? com.example.AlHatefApp)?.preferences?.current()
                val finalBody = if (settings != null) SmsSettingsHelper.applySignature(body, settings) else body
                val ok = withContext(Dispatchers.IO) {
                    SmsRepository.sendSmsDirect(app, address, finalBody, simSlot)
                }
                if (ok) {
                    onMessage("تم إرسال الرسالة النصية")
                } else {
                    onMessage("تعذر الإرسال المباشر — جارٍ الفتح عبر تطبيق الرسائل")
                    telecom.openSms(address, finalBody, simSlot)
                }
            }
        } else {
            scope.launch {
                val settings = (app as? com.example.AlHatefApp)?.preferences?.current()
                val finalBody = if (settings != null) SmsSettingsHelper.applySignature(body, settings) else body
                telecom.openSms(address, finalBody, simSlot)
            }
        }
    }

    fun retryFailedSms(failedId: Long, address: String, body: String, simSlot: Int) {
        if (address.isBlank() || body.isBlank()) return
        if (!ArabicPhoneUtils.isSmsReplyableAddress(address)) {
            onMessage("لا يمكن إعادة الإرسال لهذا المرسل")
            return
        }
        if (SmsRepository.hasSendSms(app) && telecom.isDefaultSmsApp()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    val sent = SmsRepository.sendSmsDirect(app, address, body, simSlot)
                    if (sent && failedId > 0L) SmsRepository.deleteMessages(app, listOf(failedId))
                    sent
                }
                if (ok) {
                    onMessage("جارٍ إعادة إرسال الرسالة")
                    val openAddr = _activeThreadAddress.value
                    if (!openAddr.isNullOrBlank()) openThread(openAddr) else refreshSms()
                } else {
                    onMessage("تعذر إعادة الإرسال — جارٍ الفتح عبر تطبيق الرسائل")
                    telecom.openSms(address, body, simSlot)
                }
            }
        } else {
            telecom.openSms(address, body, simSlot)
        }
    }

    fun toggleStarMessage(messageId: Long) {
        val starred = extrasStore.toggleStar(messageId)
        onMessage(if (starred) "تم تمييز الرسالة بنجمة" else "تمت إزالة النجمة")
    }

    fun setStarredForMessages(ids: Collection<Long>, starred: Boolean) {
        extrasStore.setStarredForAll(ids, starred)
        onMessage(if (starred) "تم تمييز الرسائل المحددة بنجمة" else "تمت إزالة النجمة عن المحددة")
    }

    fun deleteMessages(ids: Collection<Long>, onDone: () -> Unit = {}) {
        if (ids.isEmpty()) return
        if (!telecom.isDefaultSmsApp()) {
            onMessage("لحذف الرسائل يجب جعل الهاتف تطبيق الرسائل الافتراضي")
            return
        }
        scope.launch {
            val count = SmsRepository.deleteMessages(app, ids)
            if (count > 0) {
                extrasStore.removeStarredIds(ids)
                onMessage("تم حذف $count رسالة")
                val openAddr = _activeThreadAddress.value
                if (!openAddr.isNullOrBlank()) openThread(openAddr) else refreshSms()
            } else {
                onMessage("تعذر حذف الرسائل المحددة")
            }
            onDone()
        }
    }

    fun deleteThreads(addresses: Collection<String>, includeStarred: Boolean, onDone: () -> Unit = {}) {
        if (addresses.isEmpty()) return
        if (!telecom.isDefaultSmsApp()) {
            onMessage("لحذف المحادثات يجب جعل الهاتف تطبيق الرسائل الافتراضي")
            return
        }
        scope.launch {
            val allIds = SmsRepository.loadMessageIdsForAddresses(app, addresses)
            val starred = extrasStore.state.value.starredMessageIds
            val toDelete = if (includeStarred) allIds else allIds.filterNot { it in starred }
            if (toDelete.isEmpty()) {
                onMessage("لا توجد رسائل غير مميزة للحذف")
                onDone()
                return@launch
            }
            val count = SmsRepository.deleteMessages(app, toDelete)
            if (count > 0) {
                extrasStore.removeStarredIds(toDelete)
                onMessage("تم حذف $count رسالة")
                refreshSms()
            } else {
                onMessage("تعذر حذف المحادثات المحددة")
            }
            onDone()
        }
    }

    suspend fun findStarredInThreads(addresses: Collection<String>): Int {
        val allIds = SmsRepository.loadMessageIdsForAddresses(app, addresses)
        val starred = extrasStore.state.value.starredMessageIds
        return allIds.count { it in starred }
    }

    fun togglePinThread(address: String) {
        val pinned = extrasStore.togglePinThread(address)
        onMessage(if (pinned) "تم تثبيت المحادثة بالأعلى" else "تم إلغاء تثبيت المحادثة")
    }

    fun pinThreads(addresses: Collection<String>, pin: Boolean) {
        extrasStore.pinThreads(addresses, pin)
        onMessage(if (pin) "تم التثبيت بالأعلى" else "تم إلغاء التثبيت")
    }

    fun toggleArchiveThread(address: String) {
        val archived = extrasStore.toggleArchiveThread(address)
        onMessage(if (archived) "تمت أرشفة المحادثة" else "تمت إعادة المحادثة للوارد")
    }

    fun archiveThreads(addresses: Collection<String>, archive: Boolean) {
        extrasStore.archiveThreads(addresses, archive)
        onMessage(if (archive) "تمت أرشفة المحادثات المحددة" else "تم إلغاء أرشفة المحددة")
    }

    fun markThreadsUnread(addresses: Collection<String>) {
        if (addresses.isEmpty()) return
        scope.launch {
            addresses.forEach { addr ->
                extrasStore.setUnreadOverride(addr, true)
                if (telecom.isDefaultSmsApp()) {
                    SmsRepository.markThreadUnread(app, addr)
                }
            }
            onMessage("تم تحديد المحادثات كغير مقروءة")
            refreshSms()
        }
    }

    fun saveQuickSlot(index: Int, name: String, phone: String, photoUri: String) {
        extrasStore.saveQuickSlot(index, name, phone, photoUri)
        onMessage("تم حفظ الخانة السريعة")
    }

    fun swapQuickSlots(fromIndex: Int, toIndex: Int) {
        extrasStore.swapQuickSlots(fromIndex, toIndex)
    }

    fun clearQuickSlot(index: Int) {
        extrasStore.clearQuickSlot(index)
        onMessage("تم تفريغ الخانة")
    }

    fun clearAllQuickSlots() {
        extrasStore.clearAllQuickSlots()
        onMessage("تم تفريغ جميع الاختصارات السريعة")
    }

    fun unpinAllThreads() {
        extrasStore.unpinAllThreads()
        onMessage("تم إلغاء تثبيت جميع المحادثات")
    }

    fun activatePrayerMode(durationMin: Int) {
        val clamped = durationMin.coerceIn(5, 240)
        val ok = PrayerModeHelper.activate(app, clamped)
        if (ok) {
            onMessage("تم تفعيل وضع الصلاة (صامت) لمدة $clamped دقيقة")
        } else {
            onMessage("اسمح بصلاحية «عدم الإزعاج» ثم أعد الضغط المطول على #")
        }
    }

    fun restorePrayerMode() {
        PrayerModeHelper.restoreNow(app)
        onMessage("تم إلغاء وضع الصلاة وإعادة الصوت")
    }
}
