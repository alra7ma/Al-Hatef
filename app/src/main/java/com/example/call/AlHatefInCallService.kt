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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AlHatefInCallService : InCallService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        CallManager.attachService(this)
        ensureChannel()
        serviceScope.launch {
            CallManager.state.collectLatest { st ->
                if (st.hasCall) postShadeNotification(st)
            }
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(call)

        val number = call.details.handle?.schemeSpecificPart.orEmpty().ifBlank { "رقم مخفي" }
        val callerName = call.details.callerDisplayName.orEmpty().ifBlank { number }

        postShadeNotification(CallManager.state.value.copy(hasCall = true, number = number, callerName = callerName))

        val app = application as? AlHatefApp
        val st = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) call.details.state else @Suppress("DEPRECATION") call.state
        if (app != null && st == Call.STATE_RINGING) {
            serviceScope.launch {
                val settings = app.preferences.current()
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
                        app.telecomHelper.blinkFlash(times = 4)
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
                            if (idx < repeats - 1) kotlinx.coroutines.delay(2500)
                        }
                    }
                }
            }
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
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
        CallManager.attachService(null)
        serviceScope.cancel()
    }

    private fun postShadeNotification(st: ActiveCallUiState) {
        val openIntent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        val contentPi = PendingIntent.getActivity(this, 1001, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        fun actionPi(action: String, req: Int): PendingIntent =
            PendingIntent.getBroadcast(
                this,
                req,
                Intent(this, CallNotificationActionReceiver::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val title = st.callerName.ifBlank { st.number.ifBlank { "مكالمة" } }
        val statusText = when {
            st.isIncoming -> "مكالمة واردة — تحكم من قائمة الإشعارات"
            st.isHeld -> "المكالمة معلّقة"
            st.callState == Call.STATE_ACTIVE -> "مكالمة جارية"
            else -> "جارٍ الاتصال..."
        }

        // Notification stays strictly in the notification shade (LOW importance, NO heads-up/full-screen popup)
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(statusText)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentPi)

        if (st.isIncoming) {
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

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            // Use LOW importance so the call notification lives inside the pull-down shade without popping over the screen
            val channel = NotificationChannel(CHANNEL_ID, "تحكم المكالمات (شريط الإشعارات)", NotificationManager.IMPORTANCE_LOW).apply {
                description = "أزرار التحكم في المكالمة داخل قائمة الإشعارات المنسدلة فقط"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "alhatef_calls_shade_v2"
        private const val NOTIFICATION_ID = 4401
    }
}
