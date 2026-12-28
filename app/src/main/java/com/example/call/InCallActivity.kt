package com.example.call

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AlHatefApp
import com.example.data.model.AppSettings
import com.example.ui.theme.AlHatefTheme

class InCallActivity : ComponentActivity(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var accelSensor: Sensor? = null
    private var proximitySensor: Sensor? = null
    @Volatile private var flipSilenceEnabled = true
    @Volatile private var autoSpeakerOnMove = false
    @Volatile private var flipSilenced = false
    @Volatile private var weMutedRing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenFlags()
        enableEdgeToEdge()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        val app = application as AlHatefApp
        setContent {
            val settings by app.preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            val callState by CallManager.state.collectAsStateWithLifecycle()

            LaunchedEffect(settings.flipToSilence, settings.autoSpeakerOnMove) {
                flipSilenceEnabled = settings.flipToSilence
                autoSpeakerOnMove = settings.autoSpeakerOnMove
            }
            LaunchedEffect(callState.isIncoming, callState.hasCall) {
                if (!callState.isIncoming) {
                    flipSilenced = false
                    restoreRingMuteIfNeeded()
                }
            }

            var sawCall by remember { mutableStateOf(callState.hasCall) }
            LaunchedEffect(callState.hasCall) {
                if (callState.hasCall) {
                    sawCall = true
                } else if (!sawCall && callState.endedSummaryNumber == null) {
                    kotlinx.coroutines.delay(1500)
                    if (!CallManager.state.value.hasCall && CallManager.state.value.endedSummaryNumber == null) {
                        finish()
                    }
                }
            }
            LaunchedEffect(sawCall, callState.hasCall, callState.endedSummaryNumber, settings.showPostCallSummary) {
                if (sawCall && !callState.hasCall && (callState.endedSummaryNumber == null || !settings.showPostCallSummary)) {
                    CallManager.clearEndedSummary()
                    finish()
                }
            }

            AlHatefTheme(
                themeMode = settings.themeMode,
                fontScale = settings.fontScale,
                elderlyMode = settings.elderlyMode,
                highContrast = settings.highContrast,
            ) {
                InCallScreen(
                    state = callState,
                    isPreview = false,
                    app = app,
                    settings = settings,
                    onClose = {
                        CallManager.clearEndedSummary()
                        finish()
                    },
                )
            }
        }
    }

    private fun configureLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onResume() {
        super.onResume()
        accelSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        proximitySensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
    }

    override fun onDestroy() {
        restoreRingMuteIfNeeded()
        super.onDestroy()
    }

    private fun restoreRingMuteIfNeeded() {
        if (!weMutedRing) return
        weMutedRing = false
        runCatching {
            val am = getSystemService(AudioManager::class.java)
            am?.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.values.isEmpty()) return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                if (!flipSilenceEnabled || flipSilenced || event.values.size < 3) return
                if (CallManager.state.value.isIncoming && event.values[2] < -8.0f) {
                    flipSilenced = true
                    runCatching {
                        val am = getSystemService(AudioManager::class.java) ?: return@runCatching
                        if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL && am.getStreamVolume(AudioManager.STREAM_RING) > 0) {
                            am.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
                            weMutedRing = true
                        }
                    }
                }
            }
            Sensor.TYPE_PROXIMITY -> {
                if (!autoSpeakerOnMove) return
                val st = CallManager.state.value
                if (!st.hasCall || st.callState != android.telecom.Call.STATE_ACTIVE || st.isBluetooth) return
                val maxRange = (event.sensor.maximumRange).coerceAtLeast(1f).coerceAtMost(5f)
                val isFar = event.values[0] >= maxRange
                CallManager.setSpeaker(isFar)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
