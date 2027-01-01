package com.example.ui.screens.settings

import android.telecom.Call
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.call.ActiveCallUiState
import com.example.call.CallBackgroundLayer
import com.example.call.InCallActiveControls
import com.example.call.resolveActiveCallBg
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.system.FloatingPreviewData
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallOutgoingBlue
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay

enum class VivoCallPreviewMode(val labelAr: String) {
    INCOMING("الواردة"),
    ACTIVE("الجارية"),
    OUTGOING("الصادرة"),
}

@Composable
internal fun VivoV25eIncomingCallPreview(
    settings: AppSettings,
    scale: Float = 1f,
    interactive: Boolean = true,
    showLabel: Boolean = false,
    onSelectAnswerStyle: ((AnswerStyle) -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewportWidthDp: Dp = VIVO_VIEWPORT_W_DP,
    viewportHeightDp: Dp = VIVO_VIEWPORT_H_DP,
) {
    VivoV25ePhoneShell(
        scale = scale,
        showLabel = showLabel,
        labelText = "معاينة الواردة • Vivo V25e (20:9)",
        modifier = modifier,
        viewportWidthDp = viewportWidthDp,
        viewportHeightDp = viewportHeightDp,
    ) {
        VivoIncomingCallViewport(
            settings = settings,
            interactive = interactive,
            onSelectAnswerStyle = onSelectAnswerStyle,
        )
    }
}

@Composable
internal fun VivoV25eActiveCallPreview(
    settings: AppSettings,
    scale: Float = 1f,
    interactive: Boolean = true,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier,
) {
    VivoV25ePhoneShell(
        scale = scale,
        showLabel = showLabel,
        labelText = "معاينة الجارية • Vivo V25e (20:9)",
        modifier = modifier,
    ) {
        VivoConnectedCallViewport(
            settings = settings,
            interactive = interactive,
            isActiveMode = true,
        )
    }
}

@Composable
internal fun VivoV25eOutgoingCallPreview(
    settings: AppSettings,
    scale: Float = 1f,
    interactive: Boolean = true,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier,
) {
    VivoV25ePhoneShell(
        scale = scale,
        showLabel = showLabel,
        labelText = "معاينة الصادرة • Vivo V25e (20:9)",
        modifier = modifier,
    ) {
        VivoConnectedCallViewport(
            settings = settings,
            interactive = interactive,
            isActiveMode = false,
        )
    }
}

@Composable
internal fun VivoConnectedCallViewport(
    settings: AppSettings,
    interactive: Boolean,
    isActiveMode: Boolean,
    initialElapsedSec: Long = if (isActiveMode) 102L else 0L,
    callerNameOverride: String? = null,
    callerNumberOverride: String? = null,
    callerPhotoUriOverride: String? = null,
    onCloseToPhone: (() -> Unit)? = null,
    onReceiveNewCall: (() -> Unit)? = null,
    onOpenContacts: (() -> Unit)? = null,
    onCallEndedLog: ((durationSec: Long) -> Unit)? = null,
) {
    var isConnected by remember(isActiveMode) { mutableStateOf(isActiveMode) }
    var isRingingRemote by remember(isActiveMode) { mutableStateOf(false) }
    var callEnded by remember(isActiveMode) { mutableStateOf(false) }
    var elapsedSec by remember(isActiveMode, initialElapsedSec) { mutableLongStateOf(initialElapsedSec) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeaker by remember { mutableStateOf(false) }
    var isHeld by remember { mutableStateOf(false) }
    var activePanel by remember { mutableStateOf<String?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isConnected, callEnded) {
        if (!isConnected && !callEnded) {
            isRingingRemote = false
            delay(1600L)
            isRingingRemote = true
        }
    }
    LaunchedEffect(isConnected, isHeld, callEnded) {
        if (isConnected && !isHeld && !callEnded) {
            while (true) {
                delay(1000L)
                elapsedSec += 1L
            }
        }
    }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1800L)
            feedback = null
        }
    }

    val (bgStyle, bgUri) = remember(
        isActiveMode,
        isConnected,
        settings.inCallIncomingBgStyle,
        settings.inCallIncomingBgUri,
        settings.inCallActiveBgStyle,
        settings.inCallActiveBgUri,
        settings.inCallOutgoingBgStyle,
        settings.inCallOutgoingBgUri,
        settings.inCallBgStyle,
    ) {
        resolveActiveCallBg(
            isIncoming = isActiveMode,
            settings = settings,
            isActive = isActiveMode || isConnected,
        )
    }
    val bottomPad = when (settings.inCallButtonsPosition) {
        "LOWER" -> 8.dp
        "BOTTOM" -> 0.dp
        else -> 18.dp
    }
    val realLogs by FloatingPreviewData.callLogs.collectAsStateWithLifecycle()
    val realContacts by FloatingPreviewData.contacts.collectAsStateWithLifecycle()
    val (fallbackName, fallbackNumber, fallbackPhoto) = remember(realLogs, realContacts) {
        FloatingPreviewData.pickCallerSample(realLogs, realContacts)
    }
    val callerName = callerNameOverride?.takeIf { it.isNotBlank() } ?: fallbackName
    val callerNumber = callerNumberOverride?.takeIf { it.isNotBlank() } ?: fallbackNumber
    val callerPhoto = callerPhotoUriOverride?.takeIf { it.isNotBlank() } ?: fallbackPhoto
    val previewState = ActiveCallUiState(
        hasCall = true,
        number = callerNumber,
        callerName = callerName,
        callState = when {
            isHeld -> Call.STATE_HOLDING
            isConnected -> Call.STATE_ACTIVE
            else -> Call.STATE_DIALING
        },
        isIncoming = isActiveMode,
        isMuted = isMuted,
        isSpeaker = isSpeaker,
        isHeld = isHeld,
    )
    val statusText = when {
        callEnded -> "انتهت المكالمة"
        isHeld -> "المكالمة معلّقة"
        isConnected -> when {
            isRecording -> "● جارٍ التسجيل"
            settings.showActiveTopLabel -> "مكالمة جارية"
            else -> ""
        }
        isRingingRemote -> "يرن الآن..."
        else -> "جارٍ الاتصال..."
    }
    val statusColor = when {
        callEnded || isRecording -> Color(0xFFEF4444)
        isHeld -> Color(0xFFFFB74D)
        isConnected -> CallIncomingGreen
        else -> CallOutgoingBlue
    }
    val timerText = if (settings.inCallShowTimer && isConnected) {
        ArabicPhoneUtils.formatLtr(ArabicPhoneUtils.formatTimerClock(elapsedSec))
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        CallBackgroundLayer(
            styleKey = bgStyle,
            imageUri = bgUri,
            fallbackStyle = settings.inCallBgStyle,
            darkScrim = settings.inCallDarkScrimBehindButtons,
            modifier = Modifier.fillMaxSize(),
        )
        Column(modifier = Modifier.fillMaxSize()) {
            VivoV25eStatusBar(isDark = true)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = bottomPad.coerceAtMost(10.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                VivoCallHeader(
                    statusLabel = statusText,
                    settings = settings,
                    showPulse = !isConnected && !callEnded && settings.incomingCallAnimation,
                    timerText = timerText,
                    compact = true,
                    statusAccent = statusColor,
                    callerNameOverride = callerName,
                    callerNumberOverride = callerNumber,
                    callerPhotoUriOverride = callerPhoto,
                    onStatusClick = if (interactive && !callEnded) {
                        {
                            if (isConnected) {
                                isHeld = !isHeld
                                feedback = if (isHeld) "تم تعليق المكالمة" else "تم استئناف المكالمة"
                            } else {
                                isConnected = true
                                feedback = "تم الاتصال"
                            }
                        }
                    } else null,
                )
                VivoCallFeedbackPill(message = feedback)
                if (interactive && !isConnected && !callEnded) {
                    Surface(
                        onClick = {
                            isConnected = true
                            feedback = "ردّ الطرف الآخر"
                        },
                        shape = RoundedCornerShape(50),
                        color = CallIncomingGreen.copy(alpha = 0.25f),
                    ) {
                        Text(
                            text = "محاكاة رد الطرف الآخر",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
                if (callEnded) {
                    VivoCallPostCallOverlay(
                        title = "انتهت المكالمة",
                        callerName = callerName,
                        durationText = if (elapsedSec > 0L) ArabicPhoneUtils.formatLtr(ArabicPhoneUtils.formatTimerClock(elapsedSec)) else null,
                        onRedial = {
                            callEnded = false
                            isConnected = false
                            elapsedSec = 0L
                            isHeld = false
                        },
                        onReceiveNewCall = {
                            onReceiveNewCall?.invoke() ?: run {
                                callEnded = false
                                isConnected = true
                                elapsedSec = 0L
                            }
                        },
                        onCloseToPhone = onCloseToPhone,
                    )
                } else {
                    InCallActiveControls(
                        state = previewState,
                        settings = settings,
                        isPreview = true,
                        showDtmf = activePanel == "dtmf",
                        showNote = activePanel == "note",
                        showCalc = activePanel == "calc",
                        showScript = activePanel == "script",
                        torchOn = torchOn,
                        isRecording = isRecording,
                        onToggleRecord = {
                            if (interactive) {
                                isRecording = !isRecording
                                feedback = if (isRecording) "بدأ التسجيل (معاينة)" else "تم إيقاف التسجيل"
                            }
                        },
                        onTogglePanel = { panel ->
                            if (interactive) {
                                activePanel = if (activePanel == panel) null else panel
                                feedback = when (activePanel) {
                                    "dtmf" -> "لوحة الأرقام"
                                    "note" -> "ملاحظة سريعة"
                                    "calc" -> "آلة حاسبة"
                                    "script" -> "نص المكالمة"
                                    else -> null
                                }
                            }
                        },
                        onToggleTorch = {
                            if (interactive) {
                                torchOn = !torchOn
                                feedback = if (torchOn) "الكشاف يعمل" else "تم إطفاء الكشاف"
                            }
                        },
                        onOpenContacts = {
                            if (interactive) {
                                onOpenContacts?.invoke() ?: run { feedback = "جهات الاتصال" }
                            }
                        },
                        onToggleMutePreview = { if (interactive) isMuted = !isMuted },
                        onToggleSpeakerPreview = { if (interactive) isSpeaker = !isSpeaker },
                        onToggleHoldPreview = { if (interactive) isHeld = !isHeld },
                        showPreviewExitHint = false,
                        compactPreview = true,
                        onEnd = {
                            if (interactive) {
                                val recordedSec = elapsedSec
                                isMuted = false
                                isSpeaker = false
                                isHeld = false
                                isRecording = false
                                activePanel = null
                                callEnded = true
                                onCallEndedLog?.invoke(recordedSec)
                            }
                        },
                    )
                }
            }
            VivoCallNavChrome(showNavButtons = settings.inCallShowNavButtons)
        }
    }
}
