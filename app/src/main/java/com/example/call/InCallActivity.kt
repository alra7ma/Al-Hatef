package com.example.call

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AlHatefApp
import com.example.data.model.AppSettings
import com.example.ui.theme.AlHatefTheme

class InCallActivity : ComponentActivity(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var accelSensor: Sensor? = null
    private var flipSilenceEnabled = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val app = application as AlHatefApp
        setContent {
            val settings by app.preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            val callState by CallManager.state.collectAsStateWithLifecycle()
            flipSilenceEnabled = settings.flipToSilence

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

    override fun onResume() {
        super.onResume()
        accelSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!flipSilenceEnabled || event == null) return
        if (CallManager.state.value.isIncoming && event.values[2] < -8.0f) {
            runCatching {
                val am = getSystemService(AudioManager::class.java)
                am?.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
