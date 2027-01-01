package com.example.call

import android.Manifest
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AlHatefApp
import com.example.MainActivity
import com.example.data.local.CallNoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.system.AlHatefWidgetProvider
import com.example.system.CallReminderScheduler
import com.example.util.ArabicPhoneUtils
import com.example.util.suspendRunCatching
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
    val context = LocalContext.current
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var activePanel by remember { mutableStateOf<String?>(null) }
    var dtmfInput by remember { mutableStateOf("") }
    var calcExpr by remember { mutableStateOf("") }
    var calcResult by remember { mutableStateOf("") }
    var quickNote by remember { mutableStateOf("") }
    var torchOn by remember { mutableStateOf(false) }
    val latestTorchOn by rememberUpdatedState(torchOn)
    DisposableEffect(Unit) { onDispose { if (latestTorchOn) app.telecomHelper.setTorch(false) } }
    var lastAlertMinute by remember { mutableLongStateOf(0L) }
    val isRecording by SpeakerCallRecorder.isRecording.collectAsStateWithLifecycle()
    val sims = remember(state.hasCall, activePanel) { app.telecomHelper.getSimCards() }

    BackHandler(enabled = activePanel != null) { activePanel = null }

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

    fun startRecNow() {
        val needSpeaker = settings.autoSpeakerOnRecord && !state.isSpeaker && !state.isBluetooth
        if (needSpeaker) CallManager.setSpeaker(true)
        val label = state.callerName.ifBlank { state.number }.ifBlank { "مكالمة" }
        scope.launch {
            if (needSpeaker) delay(280L)
            val ok = withContext(Dispatchers.IO) {
                SpeakerCallRecorder.startRecording(
                    context = context,
                    label = label,
                    preferredSource = settings.callRecordingSource,
                    targetFolderUri = settings.recordingsFolderUri,
                    preferredFormat = settings.callRecordingFormat,
                    preferredQuality = settings.callRecordingQuality,
                    preferredChannels = settings.callRecordingChannels,
                    filenamePattern = settings.recordingFilenamePattern,
                    phoneNumber = state.number,
                    direction = if (state.isIncoming) "INCOMING" else "OUTGOING",
                )
            }
            val msg = if (ok) "بدأ التسجيل (${SpeakerCallRecorder.activeFormatLabel.value})"
            else SpeakerCallRecorder.lastError.value.ifBlank { "تعذر بدء التسجيل" }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    val recordPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && !isPreview) startRecNow()
        else if (!granted) Toast.makeText(context, "يلزم منح صلاحية الميكروفون للتسجيل", Toast.LENGTH_SHORT).show()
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
            if (dur > 0) { delay(dur * 1000L); if (quickNote.isBlank()) onClose() }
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
                        val saved = withContext(NonCancellable) {
                            suspendRunCatching {
                                val entity = ReminderEntity(contactName = endedNum, phoneNumber = endedNum, title = "معاودة الاتصال", dueAt = System.currentTimeMillis() + 3_600_000L)
                                val newId = app.database.dao().upsertReminder(entity)
                                CallReminderScheduler.schedule(app, entity.copy(id = newId))
                            }.isSuccess
                        }
                        if (!saved) Toast.makeText(context, "تعذر حفظ التذكير", Toast.LENGTH_SHORT).show()
                        onClose()
                    }
                } else onClose()
            },
            onSaveAndClose = {
                val norm = ArabicPhoneUtils.normalizeNumberForMatch(endedNum)
                val noteText = quickNote.trim()
                if (noteText.isNotBlank() && norm.isNotBlank()) {
                    scope.launch {
                        val saved = withContext(NonCancellable) {
                            suspendRunCatching { app.database.dao().insertCallNote(CallNoteEntity(normalizedNumber = norm, note = noteText)) }.isSuccess
                        }
                        if (!saved) Toast.makeText(context, "تعذر حفظ الملاحظة", Toast.LENGTH_SHORT).show()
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
        state.isIncoming, isCallConnected, settings.inCallIncomingBgStyle, settings.inCallIncomingBgUri,
        settings.inCallActiveBgStyle, settings.inCallActiveBgUri, settings.inCallOutgoingBgStyle, settings.inCallOutgoingBgUri, settings.inCallBgStyle,
    ) { resolveActiveCallBg(state.isIncoming, settings, isActive = isCallConnected) }
    val photoScale = when (settings.inCallPhotoSize) { "LARGE" -> 1.25f; "XLARGE" -> 1.48f; else -> 1f }
    val avatarSizeVal = (settings.inCallAvatarSizeDp.coerceIn(72, 160) * photoScale).coerceAtMost(210f)
    val bottomPad = when (settings.inCallButtonsPosition) { "LOWER" -> 8.dp; "BOTTOM" -> 0.dp; else -> 20.dp }
    val openContactsTab: () -> Unit = {
        if (isPreview || isFakeCall) Toast.makeText(context, "معاينة: فتح جهات الاتصال", Toast.LENGTH_SHORT).show()
        else runCatching {
            context.startActivity(Intent(context, MainActivity::class.java).apply {
                putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, AppTab.CONTACTS.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
        }
    }
    val hasActiveOverlayPanel = activePanel != null && !(state.isIncoming && !isPreview)

    Box(modifier = Modifier.fillMaxSize()) {
        CallBackgroundLayer(
            styleKey = activeBgStyle,
            imageUri = activeBgUri,
            fallbackStyle = settings.inCallBgStyle,
            darkScrim = settings.inCallDarkScrimBehindButtons,
            modifier = Modifier.fillMaxSize(),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (hasActiveOverlayPanel) Arrangement.Top else Arrangement.Center,
            ) {
                if (hasActiveOverlayPanel) {
                    InCallCompactCallerBar(
                        displayTitle = displayTitle,
                        simSlot = state.simSlot,
                        settings = settings,
                        elapsedSec = elapsedSec,
                        showTimer = settings.inCallShowTimer && (state.callState == Call.STATE_ACTIVE || isPreview),
                        onClosePanel = { activePanel = null },
                    )
                } else {
                    InCallCallerHeader(
                        state = state, settings = settings, isPreview = isPreview, hideCaller = hideCaller,
                        privacyBlurActive = privacyBlurActive, displayTitle = displayTitle, country = country,
                        avatarSizeVal = avatarSizeVal, avatarSizeDp = avatarSizeVal.dp, pulseSizeDp = (avatarSizeVal + 20f).dp,
                        pulseScale = pulseScale, nameSp = settings.inCallNameSizeSp.coerceIn(20, 44).sp,
                        numSp = settings.inCallNumberSizeSp.coerceIn(13, 26).sp, elapsedSec = elapsedSec,
                    )
                }

                AnimatedVisibility(visible = activePanel == "quick_reply") {
                    InCallQuickReplyPanel(
                        quickReplies = quickReplies,
                        onSelect = { body ->
                            when {
                                isFakeCall -> { Toast.makeText(context, "محاكاة: تم الرفض وإرسال «$body»", Toast.LENGTH_SHORT).show(); onFakeReject() }
                                isPreview -> Toast.makeText(context, "معاينة: سيتم إرسال «$body»", Toast.LENGTH_SHORT).show()
                                else -> {
                                    if (CallManager.rejectWithMessage(body)) Toast.makeText(context, "تم رفض المكالمة وإرسال الرسالة", Toast.LENGTH_SHORT).show()
                                    else app.telecomHelper.openSms(state.number, body, settings.defaultSmsSim)
                                }
                            }
                            activePanel = null
                        },
                        onDismiss = { activePanel = null },
                    )
                }
                AnimatedVisibility(visible = activePanel == "note") {
                    InCallNotePanel(
                        quickNote = quickNote,
                        onNoteChange = { quickNote = it },
                        onSave = {
                            val norm = ArabicPhoneUtils.normalizeNumberForMatch(state.number)
                            val noteText = quickNote.trim()
                            if (noteText.isNotBlank() && norm.isNotBlank() && !isFakeCall) {
                                quickNote = ""
                                scope.launch {
                                    val saved = withContext(NonCancellable) {
                                        suspendRunCatching { app.database.dao().insertCallNote(CallNoteEntity(normalizedNumber = norm, note = noteText)) }.isSuccess
                                    }
                                    if (!saved) Toast.makeText(context, "تعذر حفظ الملاحظة", Toast.LENGTH_SHORT).show()
                                }
                            }
                            activePanel = null
                        },
                        onDismiss = { activePanel = null },
                    )
                }
                AnimatedVisibility(visible = activePanel == "dtmf") {
                    InCallDtmfPanel(
                        dtmfInput = dtmfInput,
                        onBackspace = { dtmfInput = dtmfInput.dropLast(1) },
                        onClear = { dtmfInput = "" },
                        onDigit = { d ->
                            dtmfInput += d
                            if (!isPreview && !isFakeCall) CallManager.sendDtmf(d)
                            app.telecomHelper.playDtmfTone(d, settings.inCallDialpadTones)
                        },
                        onDismiss = { activePanel = null },
                    )
                }
                AnimatedVisibility(visible = activePanel == "calc") {
                    InCallCalcPanel(
                        calcExpr = calcExpr,
                        calcResult = calcResult,
                        onKeyPress = { key ->
                            when (key) {
                                "C" -> { calcExpr = ""; calcResult = "" }
                                "⌫" -> { calcExpr = calcExpr.dropLast(1); calcResult = evalSimpleExpression(calcExpr) }
                                "=" -> { val res = evalSimpleExpression(calcExpr); if (res.isNotBlank() && res != "خطأ") { calcExpr = res; calcResult = "" } else calcResult = res }
                                else -> { calcExpr += key; calcResult = evalSimpleExpression(calcExpr) }
                            }
                        },
                        onDismiss = { activePanel = null },
                    )
                }
                AnimatedVisibility(visible = activePanel == "script") {
                    InCallScriptPanel(callScripts = callScripts, onDismiss = { activePanel = null })
                }
                AnimatedVisibility(visible = activePanel == "add_call") {
                    InCallAddCallPanel(
                        settings = settings,
                        sims = sims,
                        defaultSimSlot = state.simSlot,
                        onPlaceCall = { num, slot ->
                            activePanel = null
                            if (isPreview || isFakeCall) Toast.makeText(context, "معاينة: اتصال بـ $num عبر الشريحة $slot", Toast.LENGTH_SHORT).show()
                            else if (app.telecomHelper.placeCall(num, slot)) {
                                Toast.makeText(context, "جارٍ الاتصال عبر الشريحة $slot", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onOpenContacts = openContactsTab,
                        onDismiss = { activePanel = null },
                    )
                }
                AnimatedVisibility(visible = activePanel == "sim_switch") {
                    InCallSimSwitchPanel(
                        currentSimSlot = state.simSlot,
                        number = state.number,
                        settings = settings,
                        sims = sims,
                        onRedialWithSim = { slot ->
                            activePanel = null
                            if (isPreview || isFakeCall) {
                                Toast.makeText(context, "معاينة: إعادة الاتصال عبر الشريحة $slot", Toast.LENGTH_SHORT).show()
                            } else {
                                val targetNum = state.number
                                Toast.makeText(context, "جارٍ إعادة الاتصال عبر الشريحة $slot...", Toast.LENGTH_SHORT).show()
                                scope.launch {
                                    CallManager.rejectOrHangup()
                                    delay(650L)
                                    app.telecomHelper.placeCall(targetNum, slot)
                                }
                            }
                        },
                        onAddCallWithSim = { slot ->
                            activePanel = null
                            if (isPreview || isFakeCall) {
                                Toast.makeText(context, "معاينة: مكالمة إضافية عبر الشريحة $slot", Toast.LENGTH_SHORT).show()
                            } else {
                                app.telecomHelper.placeCall(state.number, slot)
                            }
                        },
                        onDismiss = { activePanel = null },
                    )
                }
                AnimatedVisibility(visible = activePanel == "conference") {
                    InCallConferencePanel(
                        participants = state.conferenceParticipants,
                        onSplit = { id ->
                            if (!CallManager.splitParticipant(id)) Toast.makeText(context, "تعذر فصل الطرف عن المكالمة الجماعية", Toast.LENGTH_SHORT).show()
                            else activePanel = null
                        },
                        onDisconnect = { id ->
                            if (!CallManager.disconnectParticipant(id)) Toast.makeText(context, "تعذر إنهاء اتصال هذا الطرف", Toast.LENGTH_SHORT).show()
                        },
                        onDismiss = { activePanel = null },
                    )
                }
            }

            if (state.isIncoming && !isPreview) {
                InCallIncomingControls(
                    settings = settings,
                    onAnswer = { if (isFakeCall) onFakeAnswer() else CallManager.answer() },
                    onReject = { if (isFakeCall) onFakeReject() else CallManager.rejectOrHangup() },
                    onSilenceRing = onSilenceRing,
                    onToggleQuickReply = { activePanel = if (activePanel == "quick_reply") null else "quick_reply" },
                    onRemindLater = {
                        val targetNum = state.number
                        if (!isFakeCall && targetNum.isNotBlank() && ArabicPhoneUtils.digitsOnly(targetNum).isNotEmpty()) {
                            scope.launch {
                                withContext(NonCancellable) {
                                    suspendRunCatching {
                                        val entity = ReminderEntity(contactName = displayTitle, phoneNumber = targetNum, title = "تذكير بمعاودة الاتصال", dueAt = System.currentTimeMillis() + 30 * 60_000L)
                                        val newId = app.database.dao().upsertReminder(entity)
                                        CallReminderScheduler.schedule(app, entity.copy(id = newId))
                                    }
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
                    state = state, settings = settings, isPreview = isPreview,
                    showDtmf = activePanel == "dtmf", showNote = activePanel == "note",
                    showCalc = activePanel == "calc", showScript = activePanel == "script",
                    showAddCall = activePanel == "add_call", showSimSwitch = activePanel == "sim_switch",
                    showConference = activePanel == "conference",
                    torchOn = torchOn, isRecording = isRecording,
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
                            startRecNow()
                        } else {
                            runCatching { recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                .onFailure { Toast.makeText(context, "تعذر طلب صلاحية الميكروفون", Toast.LENGTH_SHORT).show() }
                        }
                    },
                    onTogglePanel = { panel -> activePanel = if (activePanel == panel) null else panel },
                    onToggleTorch = { val target = !torchOn; if (app.telecomHelper.setTorch(target)) torchOn = target },
                    onOpenContacts = openContactsTab,
                    onAddCall = { activePanel = if (activePanel == "add_call") null else "add_call" },
                    onSwapCalls = {
                        if (!CallManager.swapCalls()) Toast.makeText(context, "تعذر التبديل بين المكالمتين", Toast.LENGTH_SHORT).show()
                    },
                    onMergeCalls = {
                        when (CallManager.mergeConference()) {
                            MergeAttemptResult.SUCCESS -> Toast.makeText(context, "جارٍ دمج المكالمات...", Toast.LENGTH_SHORT).show()
                            MergeAttemptResult.DIFFERENT_SIMS -> Toast.makeText(context, "لا يمكن دمج مكالمتين على شريحتين مختلفتين", Toast.LENGTH_LONG).show()
                            MergeAttemptResult.NOT_ENOUGH_CALLS -> Toast.makeText(context, "أضف مكالمة ثانية أولاً للدمج", Toast.LENGTH_SHORT).show()
                            MergeAttemptResult.NOT_SUPPORTED -> Toast.makeText(context, "الشبكة أو الشريحة لا تدعم دمج هذه المكالمات حالياً", Toast.LENGTH_LONG).show()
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
