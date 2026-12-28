package com.example.ui.viewmodel

import android.app.Application
import com.example.system.PrayerModeHelper
import com.example.system.SmsEvents
import com.example.system.SmsMessageItem
import com.example.system.SmsRepository
import com.example.system.SmsThreadSummary
import com.example.util.TelecomHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ViewModelSmsAndRolesHelper(
    private val app: Application,
    private val scope: CoroutineScope,
    private val telecom: TelecomHelper,
    private val onMessage: (String) -> Unit,
) {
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
        if (SmsRepository.hasSendSms(app) && telecom.isDefaultSmsApp()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    SmsRepository.sendSmsDirect(app, address, body, simSlot)
                }
                if (ok) {
                    onMessage("تم إرسال الرسالة النصية")
                } else {
                    onMessage("تعذر الإرسال المباشر — جارٍ الفتح عبر تطبيق الرسائل")
                    telecom.openSms(address, body, simSlot)
                }
            }
        } else {
            telecom.openSms(address, body, simSlot)
        }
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
