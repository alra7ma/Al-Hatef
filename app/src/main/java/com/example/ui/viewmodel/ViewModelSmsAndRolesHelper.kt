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

    init {
        scope.launch {
            SmsEvents.refresh.collect {
                refreshSms()
                _activeThreadAddress.value?.let { openThread(it) }
            }
        }
    }

    fun refreshRolesAndSms() {
        _isDefaultSms.value = telecom.isDefaultSmsApp()
        _isDefaultDialer.value = telecom.isDefaultDialer()
        refreshSms()
    }

    fun refreshSms() {
        scope.launch {
            _smsThreads.value = SmsRepository.loadConversations(app)
        }
    }

    fun openThread(address: String?) {
        _activeThreadAddress.value = address
        if (address.isNullOrBlank()) {
            _activeThreadMessages.value = emptyList()
            return
        }
        scope.launch {
            _activeThreadMessages.value = SmsRepository.loadMessagesForAddress(app, address)
            _smsThreads.value = SmsRepository.loadConversations(app)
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
                    openThread(address)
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
        val ok = PrayerModeHelper.activate(app, durationMin)
        if (ok) {
            onMessage("تم تفعيل وضع الصلاة (صامت) لمدة $durationMin دقيقة")
        } else {
            onMessage("اسمح بصلاحية «عدم الإزعاج» ثم أعد الضغط المطول على #")
        }
    }

    fun restorePrayerMode() {
        PrayerModeHelper.restoreNow(app)
        onMessage("تم إلغاء وضع الصلاة وإعادة الصوت")
    }
}
