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
import kotlinx.coroutines.launch

class AlHatefInCallService : InCallService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        CallManager.attachService(this)
        ensureChannel()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(call)

        val number = call.details.handle?.schemeSpecificPart.orEmpty().ifBlank { "رقم مخفي" }
        val callerName = call.details.callerDisplayName.orEmpty().ifBlank { number }

        val intent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        val pi = PendingIntent.getActivity(this, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(callerName)
            .setContentText("مكالمة جارية - الهاتف")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .build()

        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
        }
        runCatching { startActivity(intent) }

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

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(CHANNEL_ID, "المكالمات", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "إشعارات المكالمات الواردة والجارية"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "alhatef_calls_channel"
        private const val NOTIFICATION_ID = 4401
    }
}
