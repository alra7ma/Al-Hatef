package com.example.call

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.telecom.Call
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AlHatefApp
import com.example.data.model.AppSettings
import com.example.system.FakeCallReceiver
import com.example.ui.theme.AlHatefTheme
import com.example.util.SystemSettingsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class InCallActivity : ComponentActivity(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var accelSensor: Sensor? = null
    private var proximitySensor: Sensor? = null
    private var proximityWakeLock: PowerManager.WakeLock? = null
    private var fakeRingtone: Ringtone? = null
    @Volatile private var flipSilenceEnabled = true
    @Volatile private var volumeKeySilenceEnabled = true
    @Volatile private var autoSpeakerOnMove = false
    @Volatile private var pocketModeEnabled = false
    @Volatile private var bubbleEnabled = true
    @Volatile private var isProximityNear = false
    @Volatile private var flipSilenced = false
    @Volatile private var flipFaceDownSinceMs = 0L
    @Volatile private var weMutedRing = false
    private val proximityNearState = mutableStateOf(false)
    private val resumedTick = mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenFlags()
        enableEdgeToEdge()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        val isFakeCall = intent.getBooleanExtra(FakeCallReceiver.EXTRA_FAKE_CALL, false)
        val fakeName = intent.getStringExtra(FakeCallReceiver.EXTRA_FAKE_NAME).orEmpty().ifBlank { "مكالمة واردة" }
        val fakePhone = intent.getStringExtra(FakeCallReceiver.EXTRA_FAKE_PHONE).orEmpty()

        val app = application as AlHatefApp
        setContent {
            val settings by app.preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            val realCallState by CallManager.state.collectAsStateWithLifecycle()
            var fakeAnswered by remember { mutableStateOf(false) }
            var fakeConnectedAt by remember { mutableLongStateOf(0L) }

            LaunchedEffect(settings.inCallPortraitLock) {
                requestedOrientation = if (settings.inCallPortraitLock) {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
            LaunchedEffect(settings.inCallShowNavButtons) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (settings.inCallShowNavButtons) {
                    controller.show(WindowInsetsCompat.Type.navigationBars())
                } else {
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.navigationBars())
                }
            }
            LaunchedEffect(settings.flipToSilence, settings.volumeKeySilence, settings.autoSpeakerOnMove, settings.pocketModeEnabled, settings.inCallBubbleEnabled) {
                flipSilenceEnabled = settings.flipToSilence
                volumeKeySilenceEnabled = settings.volumeKeySilence
                autoSpeakerOnMove = settings.autoSpeakerOnMove
                pocketModeEnabled = settings.pocketModeEnabled
                bubbleEnabled = settings.inCallBubbleEnabled
            }
            LaunchedEffect(settings.inCallProximityScreenOff, realCallState.callState, fakeAnswered, resumedTick.longValue) {
                val active = realCallState.callState == Call.STATE_ACTIVE || fakeAnswered
                if (settings.inCallProximityScreenOff && active) acquireProximityLock() else releaseProximityLock()
            }

            if (isFakeCall) {
                var fakeConnectVibrated by remember { mutableStateOf(false) }
                LaunchedEffect(fakeAnswered, settings.customRingtoneUri, settings.sim1RingtoneUri, settings.sim2RingtoneUri, settings.defaultSim, settings.strongRingVibration, settings.flashAlertEnabled) {
                    if (!fakeAnswered) {
                        val perContact = withContext(Dispatchers.IO) {
                            com.example.data.prefs.ContactRingtoneStore.getRingtoneUri(this@InCallActivity, fakePhone)
                        }
                        val chosenUri = resolveIncomingRingtoneUri(perContact, settings.defaultSim, settings)
                        startFakeRingtone(chosenUri)
                        if (settings.flashAlertEnabled) {
                            launch(Dispatchers.IO) {
                                while (!fakeAnswered) {
                                    app.telecomHelper.blinkFlash(times = 4)
                                    delay(1400)
                                }
                            }
                        }
                        if (settings.strongRingVibration) {
                            while (!fakeAnswered) {
                                SystemSettingsHelper.vibrateStrongRingPulse(this@InCallActivity)
                                delay(2200)
                            }
                        }
                    } else {
                        stopFakeRingtone()
                        if (settings.connectVibrate && !fakeConnectVibrated) {
                            fakeConnectVibrated = true
                            app.telecomHelper.vibrateTap(enabled = true, strong = false)
                        }
                    }
                }
            } else {
                LaunchedEffect(realCallState.isIncoming, realCallState.hasCall) {
                    if (!realCallState.isIncoming) {
                        flipSilenced = false
                        flipFaceDownSinceMs = 0L
                        restoreRingMuteIfNeeded()
                    }
                }
                var sawCall by remember { mutableStateOf(realCallState.hasCall) }
                LaunchedEffect(realCallState.hasCall) {
                    if (realCallState.hasCall) {
                        sawCall = true
                    } else if (!sawCall && realCallState.endedSummaryNumber == null) {
                        delay(1500)
                        if (!CallManager.state.value.hasCall && CallManager.state.value.endedSummaryNumber == null) {
                            finish()
                        }
                    }
                }
                LaunchedEffect(sawCall, realCallState.hasCall, realCallState.endedSummaryNumber, settings.showPostCallSummary) {
                    if (sawCall && !realCallState.hasCall && (realCallState.endedSummaryNumber == null || !settings.showPostCallSummary)) {
                        CallManager.clearEndedSummary()
                        finish()
                    }
                }
            }

            val uiState = if (isFakeCall) {
                ActiveCallUiState(
                    hasCall = true,
                    number = fakePhone,
                    callerName = fakeName,
                    callState = if (fakeAnswered) Call.STATE_ACTIVE else Call.STATE_RINGING,
                    isIncoming = !fakeAnswered,
                    connectedAtMillis = fakeConnectedAt,
                )
            } else realCallState

            AlHatefTheme(
                themeMode = settings.themeMode,
                fontScale = settings.fontScale,
                elderlyMode = settings.elderlyMode,
                highContrast = settings.highContrast,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    InCallScreen(
                        state = uiState,
                        isPreview = false,
                        app = app,
                        settings = settings,
                        isFakeCall = isFakeCall,
                        onFakeAnswer = {
                            fakeAnswered = true
                            fakeConnectedAt = System.currentTimeMillis()
                            stopFakeRingtone()
                        },
                        onFakeReject = {
                            stopFakeRingtone()
                            if (settings.disconnectVibrate) app.telecomHelper.vibrateTap(enabled = true, strong = true)
                            FakeCallReceiver.cancel(this@InCallActivity)
                            finish()
                        },
                        onSilenceRing = { silenceRingNow() },
                        onClose = {
                            stopFakeRingtone()
                            if (isFakeCall && settings.disconnectVibrate) app.telecomHelper.vibrateTap(enabled = true, strong = true)
                            if (!isFakeCall) CallManager.clearEndedSummary()
                            finish()
                        },
                    )
                    if (settings.pocketModeEnabled && proximityNearState.value && uiState.isIncoming) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.85f))
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) { awaitPointerEvent() }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("وضع الجيب نشط — تم قفل اللمس مؤقتاً", color = Color.White)
                        }
                    }
                }
            }
        }
    }

    private fun startFakeRingtone(customUriStr: String) {
        stopFakeRingtone()
        runCatching {
            val uri = customUriStr.takeIf { it.isNotBlank() }?.let { it.toUri() }
                ?: RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE)
                ?: return
            fakeRingtone = RingtoneManager.getRingtone(this, uri)?.also {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.isLooping = true
                it.play()
            }
        }
    }

    private fun stopFakeRingtone() {
        runCatching { fakeRingtone?.stop() }
        fakeRingtone = null
    }

    private fun silenceRingNow() {
        stopFakeRingtone()
        SimRingtonePlayer.stop(this)
        if (flipSilenced) return
        flipSilenced = true
        runCatching {
            val am = getSystemService(AudioManager::class.java) ?: return@runCatching
            if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL && am.getStreamVolume(AudioManager.STREAM_RING) > 0) {
                am.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
                weMutedRing = true
            }
        }
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireProximityLock() {
        if (proximityWakeLock?.isHeld == true) return
        runCatching {
            val pm = getSystemService(PowerManager::class.java) ?: return
            if (pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                proximityWakeLock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "alhatef:proximity_lock").also {
                    it.setReferenceCounted(false)
                    it.acquire(60 * 60 * 1000L)
                }
            }
        }
    }

    private fun releaseProximityLock() {
        runCatching {
            if (proximityWakeLock?.isHeld == true) proximityWakeLock?.release()
        }
        proximityWakeLock = null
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
        InCallBubbleOverlay.hide()
        resumedTick.longValue += 1L
        accelSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        proximitySensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
        releaseProximityLock()
        val isInteractive = getSystemService(PowerManager::class.java)?.isInteractive != false
        if (bubbleEnabled && CallManager.state.value.hasCall && !isFinishing && isInteractive) {
            InCallBubbleOverlay.show(this)
        }
    }

    override fun onDestroy() {
        stopFakeRingtone()
        SimRingtonePlayer.stop(this)
        releaseProximityLock()
        restoreRingMuteIfNeeded()
        if (!CallManager.state.value.hasCall) {
            InCallBubbleOverlay.hide()
            if (SpeakerCallRecorder.isRecording.value) {
                val appCtx = applicationContext
                Thread({ runCatching { SpeakerCallRecorder.stopRecording(appCtx) } }, "alhatef-stop-rec").apply {
                    isDaemon = true
                    start()
                }
            }
        }
        super.onDestroy()
    }

    private fun restoreRingMuteIfNeeded() {
        if (!weMutedRing) return
        weMutedRing = false
        runCatching {
            getSystemService(AudioManager::class.java)?.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (
            volumeKeySilenceEnabled &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            (CallManager.state.value.isIncoming || fakeRingtone?.isPlaying == true)
        ) {
            silenceRingNow()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.values.isEmpty()) return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                if (!flipSilenceEnabled || flipSilenced || event.values.size < 3) {
                    flipFaceDownSinceMs = 0L
                    return
                }
                val isRinging = CallManager.state.value.isIncoming || fakeRingtone?.isPlaying == true
                if (!isRinging) {
                    flipFaceDownSinceMs = 0L
                    return
                }
                if (isAlmostFaceDownFlip(event.values[0], event.values[1], event.values[2])) {
                    val now = SystemClock.elapsedRealtime()
                    if (flipFaceDownSinceMs == 0L) {
                        flipFaceDownSinceMs = now
                    } else if (now - flipFaceDownSinceMs >= FLIP_HOLD_DURATION_MS) {
                        flipFaceDownSinceMs = 0L
                        silenceRingNow()
                    }
                } else {
                    flipFaceDownSinceMs = 0L
                }
            }
            Sensor.TYPE_PROXIMITY -> {
                val maxRange = event.sensor.maximumRange.coerceAtLeast(1f).coerceAtMost(5f)
                val isFar = event.values[0] >= maxRange
                isProximityNear = !isFar
                proximityNearState.value = isProximityNear && pocketModeEnabled
                if (!autoSpeakerOnMove) return
                val st = CallManager.state.value
                if (!st.hasCall || st.callState != Call.STATE_ACTIVE || st.isBluetooth) return
                CallManager.setSpeaker(isFar)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        // 85% of a full 180° flip = 153° from face-up => cos(153°) ≈ -0.891f.
        internal const val FLIP_FACE_DOWN_COS_THRESHOLD = -0.891f
        internal const val FLIP_HOLD_DURATION_MS = 350L

        internal fun isAlmostFaceDownFlip(x: Float, y: Float, z: Float): Boolean {
            val mag = kotlin.math.sqrt(x * x + y * y + z * z)
            if (mag < 7.0f || mag > 12.8f) return false
            return (z / mag) <= FLIP_FACE_DOWN_COS_THRESHOLD
        }
    }
}
