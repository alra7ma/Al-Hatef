package com.example.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import androidx.core.app.NotificationCompat
import com.example.AlHatefApp
import com.example.R
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlHatefInCallService : InCallService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ringingAlertJob: Job? = null
    @Volatile private var hideOnLockscreen = false

    override fun onCreate() {
        super.onCreate()
        CallManager.attachService(this)
        ensureChannels()
        serviceScope.launch {
            CallManager.state.collectLatest { st ->
                if (!st.isIncoming) {
                    ringingAlertJob?.cancel()
                    ringingAlertJob = null
                }
                if (st.hasCall) {
                    postCallNotification(st)
                } else {
                    getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
                }
            }
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(call)

        val details = runCatching { call.details }.getOrNull()
        val number = details?.handle?.schemeSpecificPart.orEmpty().ifBlank { "رقم مخفي" }
        val callerName = details?.callerDisplayName.orEmpty().ifBlank { number }
        val st = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) details?.state ?: Call.STATE_NEW
            else @Suppress("DEPRECATION") call.state
        }.getOrDefault(Call.STATE_NEW)

        val snapshot = CallManager.state.value.copy(
            hasCall = true,
            number = number,
            callerName = callerName,
            callState = st,
            isIncoming = st == Call.STATE_RINGING,
        )
        val app = application as? AlHatefApp
        if (app != null) {
            serviceScope.launch(Dispatchers.IO) {
                hideOnLockscreen = runCatching { app.preferences.current().hideCallerOnLockscreen }.getOrDefault(false)
                withContext(Dispatchers.Main.immediate) {
                    if (CallManager.state.value.hasCall) postCallNotification(CallManager.state.value)
                }
            }
        }
        postCallNotification(snapshot)
        launchInCallUi()

        if (app != null && st == Call.STATE_RINGING) {
            ringingAlertJob?.cancel()
            ringingAlertJob = serviceScope.launch(Dispatchers.IO) {
                val settings = runCatching { app.preferences.current() }.getOrNull() ?: return@launch
                hideOnLockscreen = settings.hideCallerOnLockscreen
                val autoRuleSilence = runCatching {
                    app.database.dao().getEnabledAutomationRules().any { rule ->
                        (rule.triggerType == "TIME_WINDOW" || rule.triggerType == "TIME_RANGE") &&
                            ArabicPhoneUtils.isCurrentTimeInRange(rule.triggerValue)
                    }
                }.getOrDefault(false)
                val outsideBusinessHours = if (settings.businessHoursEnabled) {
                    !ArabicPhoneUtils.isCurrentTimeInRange(
                        "${settings.businessStartHour.toString().padStart(2, '0')}:00-${settings.businessEndHour.toString().padStart(2, '0')}:00"
                    )
                } else false
                val quietActive = settings.focusQuietUntilMillis > System.currentTimeMillis() ||
                    autoRuleSilence || outsideBusinessHours
                if (!quietActive) {
                    if (settings.flashAlertEnabled) {
                        launch { app.telecomHelper.blinkFlash(times = 4) }
                    }
                    if (settings.announceCallerEnabled) {
                        val phrase = if (settings.hideCallerOnLockscreen) {
                            "مكالمة واردة"
                        } else {
                            "مكالمة واردة من $callerName"
                        }
                        val repeats = settings.announceRepeatCount.coerceIn(1, 3)
                        repeat(repeats) { idx ->
                            app.telecomHelper.speakArabic(phrase)
                            if (idx < repeats - 1) delay(2500)
                        }
                    }
                }
            }
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        ringingAlertJob?.cancel()
        ringingAlertJob = null
        CallManager.onCallRemoved(call)
        if (!CallManager.state.value.hasCall) {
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

    override fun onDestroy() {
        super.onDestroy()
        ringingAlertJob?.cancel()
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

        val title = st.callerName.ifBlank { st.number.ifBlank { "مكالمة" } }
        val statusText = when {
            st.isIncoming -> "مكالمة واردة"
            st.isHeld -> "المكالمة معلّقة"
            st.callState == Call.STATE_ACTIVE -> "مكالمة جارية"
            else -> "جارٍ الاتصال..."
        }

        val channelId = if (st.isIncoming) INCOMING_CHANNEL_ID else ONGOING_CHANNEL_ID
        val priority = if (st.isIncoming) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW

        val visibility = if (hideOnLockscreen) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (hideOnLockscreen) "مكالمة" else title)
            .setContentText(statusText)
            .setPriority(priority)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(visibility)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentPi)

        if (st.isIncoming) {
            builder.setFullScreenIntent(contentPi, true)
            builder.addAction(0, "رد", actionPi(ACTION_CALL_ANSWER, 1010))
            builder.addAction(0, "رفض", actionPi(ACTION_CALL_HANGUP, 1011))
        } else {
            builder.addAction(0, if (st.isMuted) "إلغاء الكتم" else "كتم", actionPi(ACTION_CALL_MUTE, 1012))
            builder.addAction(0, if (st.isSpeaker) "السماعة الداخلية" else "مكبر الصوت", actionPi(ACTION_CALL_SPEAKER, 1013))
            builder.addAction(0, "إنهاء", actionPi(ACTION_CALL_HANGUP, 1014))
        }

        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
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
