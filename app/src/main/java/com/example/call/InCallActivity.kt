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
    private var flipSilenceEnabled = true
    private var flipSilenced = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenFlags()
        enableEdgeToEdge()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val app = application as AlHatefApp
        setContent {
            val settings by app.preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            val callState by CallManager.state.collectAsStateWithLifecycle()
            flipSilenceEnabled = settings.flipToSilence
            if (!callState.isIncoming) flipSilenced = false

            var sawCall by remember { mutableStateOf(callState.hasCall) }
            LaunchedEffect(callState.hasCall) {
                if (callState.hasCall) sawCall = true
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
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!flipSilenceEnabled || flipSilenced || event == null || event.values.size < 3) return
        if (CallManager.state.value.isIncoming && event.values[2] < -8.0f) {
            flipSilenced = true
            runCatching {
                val am = getSystemService(AudioManager::class.java)
                am?.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
