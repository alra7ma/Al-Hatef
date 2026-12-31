package com.example.call

import android.Manifest
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AlHatefApp
import com.example.MainActivity
import com.example.data.local.CallNoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.model.AppSettings
import com.example.system.CallReminderScheduler
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InCallScreen(
    state: ActiveCallUiState,
    isPreview: Boolean,
    app: AlHatefApp,
    settings: AppSettings,
    isFakeCall: Boolean = false,
    onFakeAnswer: () -> Unit = {},
    onFakeReject: () -> Unit = {},
    onSilenceRing: () -> Unit = {},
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
    val latestTorchOn by rememberUpdatedState(torchOn)
    DisposableEffect(Unit) { onDispose { if (latestTorchOn) app.telecomHelper.setTorch(false) } }
    var lastAlertMinute by remember { mutableLongStateOf(0L) }
    val isRecording by SpeakerCallRecorder.isRecording.collectAsStateWithLifecycle()

    LaunchedEffect(state.callState, state.connectedAtMillis, settings.callTimerAlertMin) {
        while (state.callState == Call.STATE_ACTIVE || isPreview) {
            val base = if (state.connectedAtMillis > 0) state.connectedAtMillis else System.currentTimeMillis()
            elapsedSec = if (isPreview || isFakeCall) elapsedSec + 1 else ((System.currentTimeMillis() - base) / 1000L).coerceAtLeast(0L)
            val alertMin = settings.callTimerAlertMin
            if (!isPreview && !isFakeCall && alertMin > 0 && elapsedSec > 0 && elapsedSec % (alertMin * 60L) == 0L) {
                val curMin = elapsedSec / 60L
                if (curMin != lastAlertMinute) {
                    lastAlertMinute = curMin
                    app.telecomHelper.vibrateTap(enabled = true, strong = true)
                }
            }
            delay(1000)
        }
    }

    val infinite = rememberInfiniteTransition(label = "ring_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "pulse_scale",
    )

    val context = LocalContext.current
    val recordPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && !isPreview) {
            val needSpeaker = settings.autoSpeakerOnRecord && !state.isSpeaker && !state.isBluetooth
            if (needSpeaker) CallManager.setSpeaker(true)
            val label = state.callerName.ifBlank { state.number }.ifBlank { "مكالمة" }
            scope.launch {
                if (needSpeaker) delay(280L)
                val ok = withContext(Dispatchers.IO) {
                    SpeakerCallRecorder.startRecording(context, label, settings.callRecordingSource, settings.recordingsFolderUri)
                }
                val msg = if (ok) "بدأ التسجيل (${SpeakerCallRecorder.activeSourceLabel.value})"
                else SpeakerCallRecorder.lastError.value.ifBlank { "تعذر بدء التسجيل" }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        } else if (!granted) {
            Toast.makeText(context, "يلزم منح صلاحية الميكروفون للتسجيل", Toast.LENGTH_SHORT).show()
        }
    }
    val isDeviceLocked = remember(state.hasCall, state.isIncoming) {
        runCatching { context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true }.getOrDefault(false)
    }
    val privacyBlurActive = settings.lockScreenPrivacyBlur && state.isIncoming && isDeviceLocked && !isPreview
    val quickReplies by app.database.dao().observeQuickReplies().collectAsStateWithLifecycle(initialValue = emptyList())
    val callScripts by app.database.dao().observeCallScripts().collectAsStateWithLifecycle(initialValue = emptyList())
    val hideCaller = (settings.hideCallerOnLockscreen && state.isIncoming && !isPreview && !isFakeCall) ||
        (privacyBlurActive && Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
    val displayTitle = when {
        hideCaller -> "مكالمة واردة"
        state.callerName.isNotBlank() -> state.callerName
        state.number.isNotBlank() -> state.number
        else -> "مكالمة"
    }
    val country = remember(state.number) { ArabicPhoneUtils.detectCountry(state.number) }

    if (!state.hasCall && state.endedSummaryNumber != null && !isPreview && !isFakeCall && settings.showPostCallSummary) {
        val endedNum = state.endedSummaryNumber
        val canDialEnded = ArabicPhoneUtils.digitsOnly(endedNum).isNotEmpty()
        LaunchedEffect(settings.inCallEndScreenDurationSec, endedNum) {
            val dur = settings.inCallEndScreenDurationSec
            if (dur > 0) {
                delay(dur * 1000L)
                if (quickNote.isBlank()) onClose()
            }
        }
        PostCallSummaryCard(
            endedNum = endedNum,
            endedName = state.endedSummaryName,
            durationSec = state.endedDurationSec,
            quickNote = quickNote,
            showPostCallButtons = settings.inCallPostCallButtons,
            onQuickNoteChange = { quickNote = it },
            onCallBack = if (canDialEnded) { { app.telecomHelper.placeCall(endedNum, settings.defaultSim); onClose() } } else null,
            onOpenWhatsApp = { if (canDialEnded) app.telecomHelper.openWhatsApp(endedNum) },
            onAddReminder = {
                if (endedNum.isNotBlank() && canDialEnded) {
                    scope.launch {
                        withContext(NonCancellable) {
                            val entity = ReminderEntity(
                                contactName = endedNum,
                                phoneNumber = endedNum,
                                title = "معاودة الاتصال",
                                dueAt = System.currentTimeMillis() + 3_600_000L,
                            )
                            val newId = app.database.dao().upsertReminder(entity)
                            CallReminderScheduler.schedule(app, entity.copy(id = newId))
                        }
                        onClose()
                    }
                } else onClose()
            },
            onSaveAndClose = {
                val norm = ArabicPhoneUtils.normalizeNumberForMatch(endedNum)
                val noteText = quickNote.trim()
                if (noteText.isNotBlank() && norm.isNotBlank()) {
                    scope.launch {
                        withContext(NonCancellable) {
                            app.database.dao().insertCallNote(CallNoteEntity(normalizedNumber = norm, note = noteText))
                        }
                        onClose()
                    }
                } else onClose()
            },
            onClose = onClose,
        )
        return
    }

    val isCallConnected = state.callState == Call.STATE_ACTIVE || state.callState == Call.STATE_HOLDING
    val (activeBgStyle, activeBgUri) = remember(
        state.isIncoming,
        isCallConnected,
        settings.inCallIncomingBgStyle,
        settings.inCallIncomingBgUri,
        settings.inCallActiveBgStyle,
        settings.inCallActiveBgUri,
        settings.inCallOutgoingBgStyle,
        settings.inCallOutgoingBgUri,
        settings.inCallBgStyle,
    ) {
        resolveActiveCallBg(state.isIncoming, settings, isActive = isCallConnected)
    }
    val photoScale = when (settings.inCallPhotoSize) {
        "LARGE" -> 1.25f
        "XLARGE" -> 1.48f
        else -> 1f
    }
    val avatarSizeVal = (settings.inCallAvatarSizeDp.coerceIn(72, 160) * photoScale).coerceAtMost(210f)
    val avatarSizeDp = avatarSizeVal.dp
    val pulseSizeDp = (avatarSizeVal + 20f).dp
    val nameSp = settings.inCallNameSizeSp.coerceIn(20, 44).sp
    val numSp = settings.inCallNumberSizeSp.coerceIn(13, 26).sp
    val bottomPad = when (settings.inCallButtonsPosition) {
        "LOWER" -> 8.dp
        "BOTTOM" -> 0.dp
        else -> 20.dp
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CallBackgroundLayer(
            styleKey = activeBgStyle,
            imageUri = activeBgUri,
            fallbackStyle = settings.inCallBgStyle,
            darkScrim = settings.inCallDarkScrimBehindButtons,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = bottomPad),
        ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(shape = RoundedCornerShape(50), color = SalmonPrimary.copy(alpha = 0.18f)) {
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
                Spacer(Modifier.height(22.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = if (privacyBlurActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(18.dp) else Modifier,
                ) {
                    if (!settings.inCallHideAvatarOverPhoto) {
                        Box(contentAlignment = Alignment.Center) {
                            if ((state.isIncoming || isPreview) && settings.incomingCallAnimation) {
                                Box(
                                    modifier = Modifier
                                        .size(pulseSizeDp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(SalmonPrimary.copy(alpha = 0.22f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(avatarSizeDp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(SalmonPrimary, SalmonDeep))),
                                contentAlignment = Alignment.Center,
                            ) {
                                val photo = state.callerPhotoUri?.takeIf { !hideCaller && it.isNotBlank() }
                                if (photo != null) {
                                    com.example.ui.components.LocalContactPhoto(
                                        photoUri = photo,
                                        contentDescription = displayTitle,
                                        size = avatarSizeDp,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        fallback = {
                                            Text(
                                                text = ArabicPhoneUtils.initialsOf(displayTitle),
                                                color = Color.White,
                                                fontSize = (avatarSizeVal * 0.34f).sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        },
                                    )
                                } else {
                                    Text(
                                        text = ArabicPhoneUtils.initialsOf(displayTitle),
                                        color = Color.White,
                                        fontSize = (avatarSizeVal * 0.34f).sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    Text(
                        text = displayTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = nameSp, lineHeight = nameSp * 1.15f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (settings.inCallShowNumberUnderName && state.number.isNotBlank() && !hideCaller) {
                        val countrySuffix = if (settings.inCallShowCountryBadge) country?.let { " • ${it.flag} ${it.nameAr}" }.orEmpty() else ""
                        Text(
                            text = ArabicPhoneUtils.formatLtr(state.number) + countrySuffix,
                            color = Color(0xFFDDC5BE),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = numSp),
                        )
                    }
                }
                if (privacyBlurActive) {
                    Spacer(Modifier.height(6.dp))
                    Text("تفاصيل المتصل مموهة لحماية خصوصيتك على شاشة القفل", color = Color(0xFFFFC9B9), style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(10.dp))
                if (settings.inCallShowTimer && (state.callState == Call.STATE_ACTIVE || isPreview)) {
                    Text(
                        text = ArabicPhoneUtils.formatLtr(ArabicPhoneUtils.formatTimerClock(elapsedSec)),
                        color = Color(0xFFFFC2B0),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }

            AnimatedVisibility(visible = showQuickReply) {
                InCallQuickReplyPanel(
                    quickReplies = quickReplies,
                    onSelect = { body ->
                        when {
                            isFakeCall -> {
                                Toast.makeText(context, "محاكاة: تم الرفض وإرسال «$body»", Toast.LENGTH_SHORT).show()
                                onFakeReject()
                            }
                            isPreview -> Toast.makeText(context, "معاينة: سيتم إرسال «$body»", Toast.LENGTH_SHORT).show()
                            else -> {
                                val ok = CallManager.rejectWithMessage(body)
                                if (ok) {
                                    Toast.makeText(context, "تم رفض المكالمة وإرسال الرسالة", Toast.LENGTH_SHORT).show()
                                } else {
                                    app.telecomHelper.openSms(state.number, body, settings.defaultSmsSim)
                                }
                            }
                        }
                        showQuickReply = false
                    },
                    onDismiss = { showQuickReply = false },
                )
            }
            AnimatedVisibility(visible = showNote) {
                InCallNotePanel(
                    quickNote = quickNote,
                    onNoteChange = { quickNote = it },
                    onSave = {
                        val norm = ArabicPhoneUtils.normalizeNumberForMatch(state.number)
                        val noteText = quickNote.trim()
                        if (noteText.isNotBlank() && norm.isNotBlank() && !isFakeCall) {
                            quickNote = ""
                            scope.launch {
                                withContext(NonCancellable) {
                                    app.database.dao().insertCallNote(CallNoteEntity(normalizedNumber = norm, note = noteText))
                                }
                            }
                        }
                        showNote = false
                    },
                )
            }
            AnimatedVisibility(visible = showDtmf) {
                InCallDtmfPanel(
                    dtmfInput = dtmfInput,
                    onBackspace = { dtmfInput = dtmfInput.dropLast(1) },
                    onDigit = { d ->
                        dtmfInput += d
                        if (!isPreview && !isFakeCall) CallManager.sendDtmf(d)
                        app.telecomHelper.playDtmfTone(d, settings.inCallDialpadTones)
                    },
                )
            }
            AnimatedVisibility(visible = showCalc) {
                InCallCalcPanel(
                    calcExpr = calcExpr,
                    calcResult = calcResult,
                    onKeyPress = { key ->
                        if (key == "C") { calcExpr = ""; calcResult = "" } else {
                            calcExpr += key
                            calcResult = evalSimpleExpression(calcExpr)
                        }
                    },
                )
            }
            AnimatedVisibility(visible = showScript) { InCallScriptPanel(callScripts = callScripts) }
            }

            if (state.isIncoming && !isPreview) {
                InCallIncomingControls(
                    settings = settings,
                    onAnswer = { if (isFakeCall) onFakeAnswer() else CallManager.answer() },
                    onReject = { if (isFakeCall) onFakeReject() else CallManager.rejectOrHangup() },
                    onSilenceRing = onSilenceRing,
                    onToggleQuickReply = { showQuickReply = !showQuickReply },
                    onRemindLater = {
                        val targetNum = state.number
                        if (!isFakeCall && targetNum.isNotBlank() && ArabicPhoneUtils.digitsOnly(targetNum).isNotEmpty()) {
                            scope.launch {
                                withContext(NonCancellable) {
                                    val entity = ReminderEntity(
                                        contactName = displayTitle,
                                        phoneNumber = targetNum,
                                        title = "تذكير بمعاودة الاتصال",
                                        dueAt = System.currentTimeMillis() + 30 * 60_000L,
                                    )
                                    val newId = app.database.dao().upsertReminder(entity)
                                    CallReminderScheduler.schedule(app, entity.copy(id = newId))
                                }
                                CallManager.rejectOrHangup()
                            }
                        } else {
                            if (isFakeCall) onFakeReject() else CallManager.rejectOrHangup()
                        }
                    },
                )
            } else {
                InCallActiveControls(
                    state = state,
                    settings = settings,
                    isPreview = isPreview,
                    showDtmf = showDtmf,
                    showNote = showNote,
                    showCalc = showCalc,
                    showScript = showScript,
                    torchOn = torchOn,
                    isRecording = isRecording,
                    onToggleRecord = {
                        if (isPreview) return@InCallActiveControls
                        if (isRecording) {
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) { SpeakerCallRecorder.stopRecording(context) }
                                Toast.makeText(
                                    context,
                                    when {
                                        saved == null -> SpeakerCallRecorder.lastError.value.ifBlank { "تم إيقاف التسجيل" }
                                        saved.savedToExternalFolder -> "تم الحفظ في المجلد المختار"
                                        else -> "تم حفظ التسجيل"
                                    },
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        } else if (SpeakerCallRecorder.hasRecordPermission(context)) {
                            val needSpeaker = settings.autoSpeakerOnRecord && !state.isSpeaker && !state.isBluetooth
                            if (needSpeaker) CallManager.setSpeaker(true)
                            scope.launch {
                                if (needSpeaker) delay(280L)
                                val ok = withContext(Dispatchers.IO) {
                                    SpeakerCallRecorder.startRecording(context, displayTitle, settings.callRecordingSource, settings.recordingsFolderUri)
                                }
                                val msg = if (ok) "بدأ التسجيل (${SpeakerCallRecorder.activeSourceLabel.value})"
                                else SpeakerCallRecorder.lastError.value.ifBlank { "تعذر بدء التسجيل" }
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        } else {
                            runCatching { recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                .onFailure { Toast.makeText(context, "تعذر طلب صلاحية الميكروفون", Toast.LENGTH_SHORT).show() }
                        }
                    },
                    onTogglePanel = { panel ->
                        val next = when (panel) {
                            "dtmf" -> !showDtmf
                            "note" -> !showNote
                            "calc" -> !showCalc
                            else -> !showScript
                        }
                        showDtmf = panel == "dtmf" && next
                        showNote = panel == "note" && next
                        showCalc = panel == "calc" && next
                        showScript = panel == "script" && next
                    },
                    onToggleTorch = {
                        val target = !torchOn
                        if (app.telecomHelper.setTorch(target)) torchOn = target
                    },
                    onOpenContacts = {
                        runCatching {
                            context.startActivity(Intent(context, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                        }
                    },
                    onEnd = {
                        when {
                            isPreview -> onClose()
                            isFakeCall -> onFakeReject()
                            else -> CallManager.rejectOrHangup()
                        }
                    },
                )
            }
        }
        }
    }
}
