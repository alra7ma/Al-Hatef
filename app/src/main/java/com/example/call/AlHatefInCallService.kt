package com.example.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.InCallService
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import com.example.AlHatefApp
import com.example.R
import com.example.data.model.AppSettings
import com.example.util.ArabicPhoneUtils
import com.example.util.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlHatefInCallService : InCallService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ringingAlertJob: Job? = null
    @Volatile private var hideOnLockscreen = false
    @Volatile private var disconnectVibrate = true
    @Volatile private var connectVibrate = false
    @Volatile private var privacyLoaded = false
    @Volatile private var latestSettings = AppSettings()
    @Volatile private var autoRecordAttemptedForActiveCall = false
    private var prevCallState = Call.STATE_NEW

    private var lastLookedUpNumber: String = ""

    override fun onCreate() {
        super.onCreate()
        CallManager.attachService(this) { call -> resolveSimSlotFromCall(this, call) }
        ensureChannels()
        val app = application as? AlHatefApp
        if (app != null) {
            serviceScope.launch {
                app.preferences.settingsFlow.collectLatest { s ->
                    latestSettings = s
                    hideOnLockscreen = s.hideCallerOnLockscreen
                    disconnectVibrate = s.disconnectVibrate
                    connectVibrate = s.connectVibrate
                    privacyLoaded = true
                    if (CallManager.state.value.hasCall) postCallNotification(CallManager.state.value)
                }
            }
        } else {
            privacyLoaded = true
        }
        serviceScope.launch {
            CallManager.state.collectLatest { st ->
                val becameActive = prevCallState != Call.STATE_ACTIVE && st.callState == Call.STATE_ACTIVE
                prevCallState = st.callState
                if (becameActive) {
                    if (connectVibrate) {
                        (application as? AlHatefApp)?.telecomHelper?.vibrateTap(enabled = true, strong = false)
                    }
                    maybeStartAutoRecording(st)
                }
                if (st.hasCall && st.number.isNotBlank() && st.number != "رقم مخفي" && st.callerName.isBlank() && st.number != lastLookedUpNumber) {
                    lastLookedUpNumber = st.number
                    serviceScope.launch(Dispatchers.IO) {
                        val resolved = resolveCallerInfo(this@AlHatefInCallService, app, st.number)
                        if (resolved.name.isNotBlank()) {
                            CallManager.updateResolvedCaller(st.number, resolved.name, resolved.photoUri)
                        }
                    }
                }
                if (!st.isIncoming) {
                    ringingAlertJob?.cancel()
                    ringingAlertJob = null
                    SimRingtonePlayer.stop(applicationContext)
                    (application as? AlHatefApp)?.telecomHelper?.stopSpeaking()
                }
                if (st.hasCall) {
                    if (privacyLoaded) postCallNotification(st)
                } else {
                    lastLookedUpNumber = ""
                    autoRecordAttemptedForActiveCall = false
                    InCallBubbleOverlay.hide()
                    if (SpeakerCallRecorder.isRecording.value) {
                        serviceScope.launch(Dispatchers.IO) {
                            SpeakerCallRecorder.stopRecording(applicationContext)
                        }
                    }
                    getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
                }
            }
        }
    }

    private fun maybeStartAutoRecording(st: ActiveCallUiState) {
        if (!st.hasCall || autoRecordAttemptedForActiveCall || SpeakerCallRecorder.isRecording.value) return
        val s = latestSettings
        val shouldRecord = CallRecordingPolicy.shouldAutoRecordForCall(
            number = st.number,
            isIncoming = st.isIncoming,
            modeKey = s.autoCallRecordMode,
            includeRaw = s.autoRecordIncludeCsv,
            excludeRaw = s.autoRecordExcludeCsv,
            recordIncoming = s.autoRecordIncoming,
            recordOutgoing = s.autoRecordOutgoing,
        )
        if (!shouldRecord) return
        autoRecordAttemptedForActiveCall = true
        if (!SpeakerCallRecorder.hasRecordPermission(applicationContext)) {
            SpeakerCallRecorder.setLastError("يلزم منح صلاحية الميكروفون للتسجيل التلقائي")
            return
        }
        val shouldEnableSpeaker = s.autoSpeakerOnRecord && !st.isSpeaker && !st.isBluetooth
        val delayMs = (s.callRecordingDelaySec.coerceIn(0, 3) * 1000L)
        serviceScope.launch(Dispatchers.IO) {
            if (delayMs > 0L) delay(delayMs)
            val latestCall = CallManager.state.value
            if (!latestCall.hasCall || SpeakerCallRecorder.isRecording.value) return@launch
            if (shouldEnableSpeaker && !latestCall.isSpeaker && !latestCall.isBluetooth) {
                withContext(Dispatchers.Main.immediate) { CallManager.setSpeaker(true) }
                delay(320L)
            }
            val currentCall = CallManager.state.value
            if (!currentCall.hasCall || SpeakerCallRecorder.isRecording.value) return@launch
            val label = currentCall.callerName.ifBlank { currentCall.number }.ifBlank { "مكالمة" }
            SpeakerCallRecorder.startRecording(
                context = applicationContext,
                label = label,
                preferredSource = s.callRecordingSource,
                targetFolderUri = s.recordingsFolderUri,
                preferredFormat = s.callRecordingFormat,
                preferredQuality = s.callRecordingQuality,
                preferredChannels = s.callRecordingChannels,
                filenamePattern = s.recordingFilenamePattern,
                phoneNumber = currentCall.number,
                direction = if (currentCall.isIncoming) "INCOMING" else "OUTGOING",
            )
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(call)

        val details = runCatching { call.details }.getOrNull()
        val rawNumber = details?.handle?.schemeSpecificPart.orEmpty()
        val number = rawNumber.ifBlank { "رقم مخفي" }
        val systemDisplayName = details?.callerDisplayName.orEmpty()
        val st = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) details?.state ?: Call.STATE_NEW
            else @Suppress("DEPRECATION") call.state
        }.getOrDefault(Call.STATE_NEW)

        val app = application as? AlHatefApp
        val lookupDeferred = if (rawNumber.isNotBlank()) {
            lastLookedUpNumber = rawNumber
            serviceScope.async(Dispatchers.IO) {
                val resolved = resolveCallerInfo(this@AlHatefInCallService, app, rawNumber)
                val finalName = resolved.name.ifBlank { systemDisplayName }
                if (finalName.isNotBlank()) {
                    CallManager.updateResolvedCaller(rawNumber, finalName, resolved.photoUri)
                }
                resolved
            }
        } else null
        if (app != null) {
            serviceScope.launch(Dispatchers.IO) {
                val s = suspendRunCatching { app.preferences.current() }.getOrNull()
                hideOnLockscreen = s?.hideCallerOnLockscreen ?: false
                disconnectVibrate = s?.disconnectVibrate ?: true
                connectVibrate = s?.connectVibrate ?: false
                privacyLoaded = true
                withContext(Dispatchers.Main.immediate) {
                    if (CallManager.state.value.hasCall) postCallNotification(CallManager.state.value)
                }
            }
        }
        val incomingSimSlot = resolveSimSlotFromCall(this, call)
        if (incomingSimSlot in 1..2) {
            CallManager.updateSimSlot(incomingSimSlot)
        }
        launchInCallUi()

        if (app != null && st == Call.STATE_RINGING) {
            ringingAlertJob?.cancel()
            ringingAlertJob = serviceScope.launch(Dispatchers.IO) {
                val settings = suspendRunCatching { app.preferences.current() }.getOrNull() ?: return@launch
                hideOnLockscreen = settings.hideCallerOnLockscreen
                val resolved = suspendRunCatching { lookupDeferred?.await() }.getOrNull() ?: ResolvedCallerInfo()
                val callerName = resolved.name.ifBlank { systemDisplayName }.ifBlank { number }
                val callerDigits = ArabicPhoneUtils.digitsOnly(number)
                val callerMeta = if (callerDigits.isNotBlank()) suspendRunCatching {
                    app.database.dao().getContactMeta(callerDigits.takeLast(9))
                }.getOrNull() else null
                val isFamilyOrEmergency = callerMeta != null &&
                    (callerMeta.isEmergencyAllowed || callerMeta.customTag.contains("عائلة"))
                val autoRuleSilence = suspendRunCatching {
                    app.database.dao().getEnabledAutomationRules().any { rule ->
                        ArabicPhoneUtils.doesRuleSilenceCall(rule.triggerType, rule.triggerValue, rule.actionType, isFamilyOrEmergency)
                    }
                }.getOrDefault(false)
                val quietActive = shouldSilenceIncomingCall(
                    focusQuietUntilMillis = settings.focusQuietUntilMillis,
                    nowMillis = System.currentTimeMillis(),
                    businessHoursEnabled = settings.businessHoursEnabled,
                    businessStartHour = settings.businessStartHour,
                    businessEndHour = settings.businessEndHour,
                    autoRuleSilence = autoRuleSilence,
                    isFamilyOrEmergency = isFamilyOrEmergency,
                )
                if (!quietActive) {
                    val perContactUri = if (rawNumber.isNotBlank()) {
                        com.example.data.prefs.ContactRingtoneStore.getRingtoneUri(this@AlHatefInCallService, rawNumber)
                    } else ""
                    val incomingRingtoneUri = resolveIncomingRingtoneUri(perContactUri, incomingSimSlot, settings)
                    if (incomingRingtoneUri.isNotBlank() && CallManager.state.value.isIncoming) {
                        SimRingtonePlayer.startIncoming(this@AlHatefInCallService, incomingRingtoneUri)
                    }
                    if (settings.flashAlertEnabled) {
                        launch { app.telecomHelper.blinkFlash(times = 4) }
                    }
                    if (settings.strongRingVibration) {
                        launch {
                            repeat(12) {
                                com.example.util.SystemSettingsHelper.vibrateStrongRingPulse(this@AlHatefInCallService)
                                delay(2200)
                            }
                        }
                    }
                    if (CallerAnnouncementHelper.shouldAnnounceNow(
                            context = this@AlHatefInCallService,
                            settings = settings,
                            callerNumber = rawNumber,
                            isEmergencyAllowed = callerMeta?.isEmergencyAllowed == true,
                        )
                    ) {
                        val isSavedContact = resolved.name.isNotBlank()
                        val phrase = CallerAnnouncementHelper.buildAnnouncementPhrase(
                            settings = settings,
                            callerName = callerName,
                            simSlot = incomingSimSlot,
                            isSavedContact = isSavedContact,
                            callerNumber = rawNumber,
                            contactTag = callerMeta?.customTag.orEmpty(),
                            isEmergencyAllowed = callerMeta?.isEmergencyAllowed == true,
                        )
                        if (!phrase.isNullOrBlank()) {
                            val delayMs = settings.announceDelaySec.coerceIn(0, 5) * 1000L
                            if (delayMs > 0L) delay(delayMs)
                            val repeats = settings.announceRepeatCount.coerceIn(1, 3)
                            val intervalMs = settings.announceRepeatIntervalSec.coerceIn(2, 6) * 1000L
                            repeat(repeats) { idx ->
                                if (!CallManager.state.value.isIncoming) return@launch
                                app.telecomHelper.speakArabic(
                                    text = phrase,
                                    speechRate = settings.announceSpeechRate,
                                    pitch = settings.announcePitch,
                                )
                                if (idx < repeats - 1) delay(intervalMs)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        val prevState = CallManager.state.value
        val wasIncomingBefore = prevState.isIncoming
        val callerNum = runCatching { call.details?.handle?.schemeSpecificPart.orEmpty() }.getOrDefault("")
        val callerName = prevState.callerName.ifBlank {
            runCatching { call.details?.callerDisplayName.orEmpty() }.getOrDefault("")
        }.ifBlank { callerNum }
        ringingAlertJob?.cancel()
        ringingAlertJob = null
        SimRingtonePlayer.stop(applicationContext)
        CallManager.onCallRemoved(call)
        val after = CallManager.state.value
        if (!after.hasCall) {
            lastLookedUpNumber = ""
            val app = application as? AlHatefApp
            app?.telecomHelper?.let { helper ->
                helper.stopSpeaking()
                helper.vibrateTap(enabled = disconnectVibrate, strong = true)
            }
            val wasRejected = CallManager.consumeRejectedFlag()
            if (wasIncomingBefore && !wasRejected && after.endedDurationSec == 0L && callerNum.isNotBlank() && app != null) {
                serviceScope.launch(Dispatchers.IO) {
                    withContext(NonCancellable) {
                        suspendRunCatching {
                            val s = app.preferences.current()
                            if (s.missedCallReminder60Min) {
                                val resolved = resolveCallerInfo(this@AlHatefInCallService, app, callerNum)
                                val entity = com.example.data.local.ReminderEntity(
                                    contactName = resolved.name.ifBlank { callerName }.ifBlank { callerNum },
                                    phoneNumber = callerNum,
                                    title = "تذكير بمكالمة فائتة",
                                    dueAt = System.currentTimeMillis() + 60 * 60_000L,
                                )
                                val id = app.database.dao().upsertReminder(entity)
                                com.example.system.CallReminderScheduler.schedule(app, entity.copy(id = id))
                            }
                        }
                    }
                }
            }
            autoRecordAttemptedForActiveCall = false
            InCallBubbleOverlay.hide()
            if (SpeakerCallRecorder.isRecording.value) {
                serviceScope.launch(Dispatchers.IO) {
                    withContext(NonCancellable) {
                        SpeakerCallRecorder.stopRecording(applicationContext)
                    }
                }
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.cancel(NOTIFICATION_ID)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        @Suppress("DEPRECATION")
        super.onCallAudioStateChanged(audioState)
        CallManager.onAudioStateChanged(audioState)
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    override fun onAvailableCallEndpointsChanged(availableEndpoints: List<CallEndpoint>) {
        super.onAvailableCallEndpointsChanged(availableEndpoints)
        CallManager.onAvailableEndpointsChanged(availableEndpoints)
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    override fun onCallEndpointChanged(callEndpoint: CallEndpoint) {
        super.onCallEndpointChanged(callEndpoint)
        CallManager.onEndpointChanged(callEndpoint)
    }

    override fun onDestroy() {
        super.onDestroy()
        ringingAlertJob?.cancel()
        InCallBubbleOverlay.hide()
        SimRingtonePlayer.stop(applicationContext)
        (application as? AlHatefApp)?.telecomHelper?.stopSpeaking()
        CallManager.attachService(null)
        serviceScope.cancel()
    }

    private fun buildInCallIntent(): Intent =
        Intent(this, InCallActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
        }

    private fun launchInCallUi() {
        runCatching { startActivity(buildInCallIntent()) }
    }

    private fun postCallNotification(st: ActiveCallUiState) {
        val contentPi = PendingIntent.getActivity(
            this,
            1001,
            buildInCallIntent(),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun actionPi(action: String, req: Int): PendingIntent =
            PendingIntent.getBroadcast(
                this,
                req,
                Intent(this, CallNotificationActionReceiver::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val displayNum = when {
            st.number.isBlank() -> "مكالمة"
            st.number == "رقم مخفي" -> st.number
            else -> ArabicPhoneUtils.formatLtr(st.number)
        }
        val title = st.callerName.ifBlank { displayNum }
        val statusText = when {
            st.isIncoming -> "مكالمة واردة"
            st.isConference -> "مكالمة جماعية (${st.conferenceParticipants.size.coerceAtLeast(2)})"
            st.callCount >= 2 -> "مكالمتان (${if (st.isHeld) "معلّقة" else "نشطة"})"
            st.isHeld -> "المكالمة معلّقة"
            st.callState == Call.STATE_ACTIVE -> "مكالمة جارية"
            else -> "جارٍ الاتصال..."
        }

        val channelId = if (st.isIncoming) INCOMING_CHANNEL_ID else ONGOING_CHANNEL_ID
        val priority = if (st.isIncoming) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW

        val visibility = if (hideOnLockscreen) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_phone)
            .setContentTitle(if (hideOnLockscreen) "مكالمة" else title)
            .setContentText(statusText)
            .setPriority(priority)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(visibility)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(!st.isIncoming)
            .setContentIntent(contentPi)

        val nm = getSystemService(NotificationManager::class.java)
        if (st.isIncoming) {
            val canFullScreen = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                (nm?.canUseFullScreenIntent() == true)
            if (canFullScreen) {
                builder.setFullScreenIntent(contentPi, true)
            }
            builder.addAction(0, "رد", actionPi(ACTION_CALL_ANSWER, 1010))
            builder.addAction(0, "رفض", actionPi(ACTION_CALL_HANGUP, 1011))
        } else {
            builder.addAction(0, if (st.isMuted) "إلغاء الكتم" else "كتم", actionPi(ACTION_CALL_MUTE, 1012))
            builder.addAction(0, if (st.isSpeaker) "السماعة الداخلية" else "مكبر الصوت", actionPi(ACTION_CALL_SPEAKER, 1013))
            builder.addAction(0, "إنهاء", actionPi(ACTION_CALL_HANGUP, 1014))
        }

        runCatching {
            nm?.notify(NOTIFICATION_ID, builder.build())
        }
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val incomingChannel = NotificationChannel(
                INCOMING_CHANNEL_ID,
                "المكالمات الواردة",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "إظهار شاشة المكالمة الواردة فوق التطبيقات وشاشة القفل"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val ongoingChannel = NotificationChannel(
                ONGOING_CHANNEL_ID,
                "المكالمات الجارية",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "أزرار التحكم أثناء المكالمة الجارية في شريط الإشعارات"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannels(listOf(incomingChannel, ongoingChannel))
        }
    }

    companion object {
        private const val INCOMING_CHANNEL_ID = "alhatef_calls_incoming_v3"
        private const val ONGOING_CHANNEL_ID = "alhatef_calls_ongoing_v3"
        private const val NOTIFICATION_ID = 4401
    }
}
