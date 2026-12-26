package com.example.call

import android.telecom.Call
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AlHatefApp
import com.example.data.local.CallNoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.model.AppSettings
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

    if (!state.hasCall && state.endedSummaryNumber != null && !isPreview && settings.showPostCallSummary) {
        PostCallSummaryCard(
            endedNum = state.endedSummaryNumber,
            durationSec = state.endedDurationSec,
            quickNote = quickNote,
            onQuickNoteChange = { quickNote = it },
            onOpenWhatsApp = { app.telecomHelper.openWhatsApp(state.endedSummaryNumber) },
            onAddReminder = {
                scope.launch {
                    app.database.dao().upsertReminder(
                        ReminderEntity(
                            contactName = state.endedSummaryNumber,
                            phoneNumber = state.endedSummaryNumber,
                            title = "معاودة الاتصال",
                            dueAt = System.currentTimeMillis() + 3_600_000L,
                        )
                    )
                }
                onClose()
            },
            onSaveAndClose = {
                if (quickNote.isNotBlank()) {
                    scope.launch {
                        app.database.dao().insertCallNote(
                            CallNoteEntity(
                                normalizedNumber = ArabicPhoneUtils.normalizeNumberForMatch(state.endedSummaryNumber),
                                note = quickNote,
                            )
                        )
                    }
                }
                onClose()
            },
            onClose = onClose,
        )
        return
    }

    val bgColors = when (settings.inCallBgStyle) {
        "OCEAN_DARK" -> listOf(Color(0xFF0E293D), Color(0xFF0A1924), Color(0xFF060E15))
        "EMERALD_DARK" -> listOf(Color(0xFF0F2D24), Color(0xFF0A1B16), Color(0xFF050E0B))
        "ROYAL_DARK" -> listOf(Color(0xFF28200D), Color(0xFF171207), Color(0xFF0D0A04))
        "AMOLED" -> listOf(Color(0xFF090909), Color(0xFF000000), Color(0xFF000000))
        else -> listOf(Color(0xFF2B1712), Color(0xFF170D0A), Color(0xFF0E0806))
    }
    val avatarSizeDp = settings.inCallAvatarSizeDp.coerceIn(72, 160).dp
    val pulseSizeDp = (settings.inCallAvatarSizeDp.coerceIn(72, 160) + 20).dp
    val nameSp = settings.inCallNameSizeSp.coerceIn(20, 44).sp
    val numSp = settings.inCallNumberSizeSp.coerceIn(13, 26).sp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = bgColors))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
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
                Spacer(Modifier.height(24.dp))
                Box(contentAlignment = Alignment.Center) {
                    if (state.isIncoming || isPreview) {
                        Box(
                            modifier = Modifier
                                .size(pulseSizeDp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(SalmonPrimary.copy(alpha = 0.2f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(avatarSizeDp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(SalmonPrimary, SalmonDeep))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = ArabicPhoneUtils.initialsOf(displayTitle),
                            color = Color.White,
                            fontSize = (settings.inCallAvatarSizeDp.coerceIn(72, 160) * 0.35f).sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = displayTitle,
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = nameSp, lineHeight = nameSp * 1.15f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                if (state.number.isNotBlank() && !settings.hideCallerOnLockscreen) {
                    val countrySuffix = if (settings.inCallShowCountryBadge) country?.let { " • ${it.flag} ${it.nameAr}" }.orEmpty() else ""
                    Text(
                        text = ArabicPhoneUtils.formatLtr(state.number) + countrySuffix,
                        color = Color(0xFFDDC5BE),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = numSp),
                    )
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
                InCallQuickReplyPanel(quickReplies = quickReplies) { body ->
                    if (!isPreview) CallManager.rejectWithMessage(body)
                    showQuickReply = false
                }
            }
            AnimatedVisibility(visible = showNote) {
                InCallNotePanel(
                    quickNote = quickNote,
                    onNoteChange = { quickNote = it },
                    onSave = {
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
                )
            }
            AnimatedVisibility(visible = showDtmf) {
                InCallDtmfPanel(
                    dtmfInput = dtmfInput,
                    onBackspace = { dtmfInput = dtmfInput.dropLast(1) },
                    onDigit = { d ->
                        dtmfInput += d
                        if (!isPreview) CallManager.sendDtmf(d)
                        app.telecomHelper.playDtmfTone(d, settings.keypadSound)
                    },
                )
            }
            AnimatedVisibility(visible = showCalc) {
                InCallCalcPanel(
                    calcExpr = calcExpr,
                    calcResult = calcResult,
                    onKeyPress = { key ->
                        if (key == "C") {
                            calcExpr = ""
                            calcResult = ""
                        } else {
                            calcExpr += key
                            calcResult = evalSimpleExpression(calcExpr)
                        }
                    },
                )
            }
            AnimatedVisibility(visible = showScript) {
                InCallScriptPanel(callScripts = callScripts)
            }

            if (state.isIncoming && !isPreview) {
                InCallIncomingControls(
                    onToggleQuickReply = { showQuickReply = !showQuickReply },
                    onRemindLater = {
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
                    onEnd = { if (isPreview) onClose() else CallManager.rejectOrHangup() },
                )
            }
        }
    }
}
