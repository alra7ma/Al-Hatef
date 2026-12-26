package com.example.call

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Bundle
import android.telecom.Call
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapCalls
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AlHatefApp
import com.example.data.local.CallNoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.model.AppSettings
import com.example.ui.theme.AlHatefTheme
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

@Composable
fun InCallScreen(
    state: ActiveCallUiState,
    isPreview: Boolean,
    app: AlHatefApp,
    settings: AppSettings,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var showDtmf by remember { mutableStateOf(false) }
    var dtmfInput by remember { mutableStateOf("") }
    var showQuickReply by remember { mutableStateOf(false) }
    var showNote by remember { mutableStateOf(false) }
    var showCalc by remember { mutableStateOf(false) }
    var showScript by remember { mutableStateOf(false) }
    var calcExpr by remember { mutableStateOf("") }
    var calcResult by remember { mutableStateOf("") }
    var quickNote by remember { mutableStateOf("") }
    var torchOn by remember { mutableStateOf(false) }
    var lastAlertMinute by remember { mutableLongStateOf(0L) }

    // Live timer + periodic minute alert vibration
    LaunchedEffect(state.callState, state.connectedAtMillis, settings.callTimerAlertMin) {
        while (state.callState == Call.STATE_ACTIVE || isPreview) {
            val base = if (state.connectedAtMillis > 0) state.connectedAtMillis else System.currentTimeMillis()
            elapsedSec = if (isPreview) elapsedSec + 1 else ((System.currentTimeMillis() - base) / 1000L).coerceAtLeast(0L)
            val alertMin = settings.callTimerAlertMin
            if (!isPreview && alertMin > 0 && elapsedSec > 0 && elapsedSec % (alertMin * 60L) == 0L) {
                val curMin = elapsedSec / 60L
                if (curMin != lastAlertMinute) {
                    lastAlertMinute = curMin
                    app.telecomHelper.vibrateTap(enabled = true, strong = true)
                }
            }
            delay(1000)
        }
    }

    // Pulse animation while ringing
    val infinite = rememberInfiniteTransition(label = "ring_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "pulse_scale",
    )

    val quickReplies by app.database.dao().observeQuickReplies().collectAsStateWithLifecycle(initialValue = emptyList())
    val callScripts by app.database.dao().observeCallScripts().collectAsStateWithLifecycle(initialValue = emptyList())
    val displayTitle = when {
        settings.hideCallerOnLockscreen && state.isIncoming -> "مكالمة واردة"
        state.callerName.isNotBlank() -> state.callerName
        state.number.isNotBlank() -> state.number
        else -> "مكالمة"
    }
    val country = remember(state.number) { ArabicPhoneUtils.detectCountry(state.number) }

    // Post-call summary
    if (!state.hasCall && state.endedSummaryNumber != null && !isPreview && settings.showPostCallSummary) {
        val endedNum = state.endedSummaryNumber
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CallEnd, contentDescription = null, tint = SalmonDeep, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("انتهت المكالمة", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(ArabicPhoneUtils.formatLtr(endedNum), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("المدة: ${ArabicPhoneUtils.formatDuration(state.endedDurationSec)}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(20.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { app.telecomHelper.openWhatsApp(endedNum) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("واتساب")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    app.database.dao().upsertReminder(
                                        ReminderEntity(
                                            contactName = endedNum,
                                            phoneNumber = endedNum,
                                            title = "معاودة الاتصال",
                                            dueAt = System.currentTimeMillis() + 3_600_000L,
                                        )
                                    )
                                }
                                onClose()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.AccessAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تذكير")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = quickNote,
                        onValueChange = { quickNote = it },
                        label = { Text("ملاحظة سريعة بعد المكالمة") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (quickNote.isNotBlank()) {
                                    scope.launch {
                                        app.database.dao().insertCallNote(
                                            CallNoteEntity(
                                                normalizedNumber = ArabicPhoneUtils.normalizeNumberForMatch(endedNum),
                                                note = quickNote,
                                            )
                                        )
                                    }
                                }
                                onClose()
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("حفظ وإغلاق") }
                        OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) { Text("إغلاق") }
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2B1712), Color(0xFF170D0A), Color(0xFF0E0806))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Info
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SalmonPrimary.copy(alpha = 0.18f),
                ) {
                    Text(
                        text = when {
                            isPreview -> "معاينة شاشة المكالمة"
                            state.isIncoming -> "مكالمة واردة"
                            state.isHeld -> "المكالمة معلّقة"
                            state.callState == Call.STATE_ACTIVE -> "مكالمة جارية"
                            else -> "جارٍ الاتصال..."
                        },
                        color = Color(0xFFFFC9B9),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }

                Spacer(Modifier.height(28.dp))

                Box(contentAlignment = Alignment.Center) {
                    if (state.isIncoming || isPreview) {
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(SalmonPrimary.copy(alpha = 0.2f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(SalmonPrimary, SalmonDeep))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = ArabicPhoneUtils.initialsOf(displayTitle),
                            color = Color.White,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    text = displayTitle,
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                if (state.number.isNotBlank() && !settings.hideCallerOnLockscreen) {
                    Text(
                        text = ArabicPhoneUtils.formatLtr(state.number) +
                            (country?.let { " • ${it.flag} ${it.nameAr}" }.orEmpty()),
                        color = Color(0xFFDDC5BE),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (state.callState == Call.STATE_ACTIVE || isPreview) {
                    Text(
                        text = ArabicPhoneUtils.formatLtr(ArabicPhoneUtils.formatTimerClock(elapsedSec)),
                        color = Color(0xFFFFC2B0),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }

            // Optional In-call Panels
            AnimatedVisibility(visible = showQuickReply) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2E1D18)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("رد سريع برسالة", color = Color.White, style = MaterialTheme.typography.titleSmall)
                        quickReplies.take(4).forEach { qr ->
                            Surface(
                                onClick = {
                                    if (!isPreview) CallManager.rejectWithMessage(qr.body)
                                    showQuickReply = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(qr.title, color = Color.White, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showNote) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2E1D18)),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        OutlinedTextField(
                            value = quickNote,
                            onValueChange = { quickNote = it },
                            label = { Text("ملاحظة أثناء المكالمة", color = Color(0xFFE0C8C0)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (quickNote.isNotBlank() && state.number.isNotBlank()) {
                                    scope.launch {
                                        app.database.dao().insertCallNote(
                                            CallNoteEntity(
                                                normalizedNumber = ArabicPhoneUtils.normalizeNumberForMatch(state.number),
                                                note = quickNote,
                                            )
                                        )
                                    }
                                    quickNote = ""
                                }
                                showNote = false
                            },
                            modifier = Modifier.align(Alignment.End),
                        ) { Text("حفظ الملاحظة") }
                    }
                }
            }

            AnimatedVisibility(visible = showDtmf) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (dtmfInput.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ArabicPhoneUtils.formatLtr(dtmfInput), color = Color.White, fontSize = 22.sp)
                            IconButton(onClick = { dtmfInput = dtmfInput.dropLast(1) }) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "حذف", tint = Color.White)
                            }
                        }
                    }
                    val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'), listOf('*', '0', '#'))
                    rows.forEach { r ->
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                            r.forEach { d ->
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .clickable {
                                            dtmfInput += d
                                            if (!isPreview) CallManager.sendDtmf(d)
                                            app.telecomHelper.playDtmfTone(d, settings.keypadSound)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(d.toString(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showCalc) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2E1D18)),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("آلة حاسبة سريعة", color = Color(0xFFFFC9B9), style = MaterialTheme.typography.labelLarge)
                            Text(
                                ArabicPhoneUtils.formatLtr(calcResult.ifBlank { calcExpr.ifBlank { "0" } }),
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (calcExpr.isNotBlank() && calcResult.isNotBlank()) {
                            Text(
                                ArabicPhoneUtils.formatLtr(calcExpr),
                                color = Color(0xFFDDC5BE),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.align(Alignment.End),
                            )
                        }
                        val calcRows = listOf(
                            listOf("7", "8", "9", "÷"),
                            listOf("4", "5", "6", "×"),
                            listOf("1", "2", "3", "-"),
                            listOf("C", "0", ".", "+"),
                        )
                        calcRows.forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { key ->
                                    Surface(
                                        onClick = {
                                            when (key) {
                                                "C" -> {
                                                    calcExpr = ""
                                                    calcResult = ""
                                                }
                                                else -> {
                                                    calcExpr += key
                                                    calcResult = evalSimpleExpression(calcExpr)
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (key in listOf("÷", "×", "-", "+", "C")) SalmonPrimary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.1f),
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(key, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showScript) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2E1D18)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("نصوص المكالمة الجاهزة", color = Color(0xFFFFC9B9), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (callScripts.isEmpty()) {
                            Text("لا توجد نصوص محفوظة بعد. أضفها من المجموعات والنصوص.", color = Color(0xFFDDC5BE), style = MaterialTheme.typography.bodySmall)
                        } else {
                            callScripts.take(4).forEach { sc ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(sc.title, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(2.dp))
                                        Text(sc.body, color = Color(0xFFEBD8D2), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Controls
            if (state.isIncoming && !isPreview) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        OutlinedButton(onClick = { showQuickReply = !showQuickReply }) {
                            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("رد برسالة", color = Color.White)
                        }
                        OutlinedButton(onClick = {
                            scope.launch {
                                app.database.dao().upsertReminder(
                                    ReminderEntity(
                                        contactName = displayTitle,
                                        phoneNumber = state.number,
                                        title = "تذكير بمعاودة الاتصال",
                                        dueAt = System.currentTimeMillis() + 30 * 60_000L,
                                    )
                                )
                            }
                            CallManager.rejectOrHangup()
                        }) {
                            Icon(Icons.Outlined.AccessAlarm, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تذكير لاحقاً", color = Color.White)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(CallMissedRed)
                                .clickable { CallManager.rejectOrHangup() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = "رفض", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(CallIncomingGreen)
                                .clickable { CallManager.answer() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "رد", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        InCallActionButton(
                            icon = if (state.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            label = "كتم",
                            active = state.isMuted,
                            onClick = { if (!isPreview) CallManager.toggleMute() },
                        )
                        InCallActionButton(
                            icon = Icons.Default.Dialpad,
                            label = "الأرقام",
                            active = showDtmf,
                            onClick = {
                                val next = !showDtmf
                                showDtmf = next
                                if (next) { showNote = false; showCalc = false; showScript = false }
                            },
                        )
                        InCallActionButton(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = "مكبر",
                            active = state.isSpeaker,
                            onClick = { if (!isPreview) CallManager.toggleSpeaker() },
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        InCallActionButton(
                            icon = if (state.isHeld) Icons.Default.PlayArrow else Icons.Default.Pause,
                            label = if (state.isHeld) "استئناف" else "تعليق",
                            active = state.isHeld,
                            onClick = { if (!isPreview) CallManager.toggleHold() },
                        )
                        InCallActionButton(
                            icon = Icons.Default.NoteAlt,
                            label = "ملاحظة",
                            active = showNote,
                            onClick = {
                                val next = !showNote
                                showNote = next
                                if (next) { showDtmf = false; showCalc = false; showScript = false }
                            },
                        )
                        InCallActionButton(
                            icon = Icons.Default.FlashlightOn,
                            label = "كشاف",
                            active = torchOn,
                            onClick = {
                                val target = !torchOn
                                if (app.telecomHelper.setTorch(target)) torchOn = target
                            },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = showCalc,
                            onClick = {
                                val next = !showCalc
                                showCalc = next
                                if (next) { showDtmf = false; showNote = false; showScript = false }
                            },
                            label = { Text("آلة حاسبة", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Calculate, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        )
                        FilterChip(
                            selected = showScript,
                            onClick = {
                                val next = !showScript
                                showScript = next
                                if (next) { showDtmf = false; showNote = false; showCalc = false }
                            },
                            label = { Text("نص المكالمة", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        )
                    }
                    if (state.callCount >= 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { CallManager.swapCalls() }) {
                                Icon(Icons.Default.SwapCalls, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(4.dp))
                                Text("تبديل", color = Color.White)
                            }
                            if (state.canConference) {
                                OutlinedButton(onClick = { CallManager.mergeConference() }) {
                                    Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(4.dp))
                                    Text("دمج", color = Color.White)
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(CallMissedRed)
                            .clickable {
                                if (isPreview) onClose() else CallManager.rejectOrHangup()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "إنهاء المكالمة", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    if (isPreview) {
                        Text("اضغط زر الإنهاء للخروج من المعاينة", color = Color(0xFFDDC5BE), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun InCallActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(if (active) Color.White else Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF2B1712) else Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(text = label, color = Color(0xFFEBD8D2), style = MaterialTheme.typography.labelMedium)
    }
}

private val CALC_TOKEN_REGEX = Regex("(\\d+\\.\\d+|\\d+|[+\\-*/])")

private fun evalSimpleExpression(raw: String): String {
    val expr = raw.replace('×', '*').replace('÷', '/').trimEnd('+', '-', '*', '/', '.')
    if (expr.isBlank()) return ""
    return runCatching {
        val tokens = CALC_TOKEN_REGEX.findAll(expr).map { it.value }.toMutableList()
        if (tokens.isEmpty()) return ""
        var i = 0
        while (i < tokens.size) {
            if ((tokens[i] == "*" || tokens[i] == "/") && i > 0 && i < tokens.size - 1) {
                val a = tokens[i - 1].toDouble()
                val b = tokens[i + 1].toDouble()
                if (tokens[i] == "/" && b == 0.0) return "خطأ"
                val res = if (tokens[i] == "*") a * b else a / b
                tokens[i - 1] = res.toString()
                tokens.removeAt(i)
                tokens.removeAt(i)
            } else i++
        }
        var total = tokens[0].toDouble()
        var j = 1
        while (j + 1 < tokens.size) {
            val op = tokens[j]
            val v = tokens[j + 1].toDouble()
            total = if (op == "+") total + v else total - v
            j += 2
        }
        if (!total.isFinite()) return "خطأ"
        if (total % 1.0 == 0.0) total.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", total).trimEnd('0').trimEnd('.')
    }.getOrDefault("")
}
