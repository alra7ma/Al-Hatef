package com.example.ui.screens.settings

import android.telecom.Call
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.call.ActiveCallUiState
import com.example.call.CallBackgroundLayer
import com.example.call.InCallActiveControls
import com.example.call.InCallIncomingControls
import com.example.call.resolveActiveCallBg
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.system.FloatingPreviewData
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay

internal enum class VivoCallPreviewMode(val labelAr: String) {
    INCOMING("الواردة"),
    ACTIVE("الجارية"),
    OUTGOING("الصادرة"),
}

private const val SAMPLE_CALLER_NAME = "الرحمة للألوميتال - أحمد قطب"
private const val SAMPLE_CALLER_NUMBER = "01022360003"

/**
 * Interactive Vivo V25e (9:20) live preview for the incoming calls screen.
 * Mirrors the real InCallScreen background, caller info, pulse animation, and all 11 answer styles.
 */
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

/**
 * Interactive Vivo V25e (9:20) live preview for the ongoing connected call screen.
 * Mirrors the real InCallScreen active background, live ticking timer, and call controls.
 */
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

/**
 * Interactive Vivo V25e (9:20) live preview for the outgoing calls screen.
 * Mirrors the real InCallScreen outgoing background, caller info, dialing pulse, and call controls.
 */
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
private fun VivoIncomingCallViewport(
    settings: AppSettings,
    interactive: Boolean,
    onSelectAnswerStyle: ((AnswerStyle) -> Unit)? = null,
) {
    var feedback by remember { mutableStateOf<String?>(null) }
    var previewStyle by remember(settings.answerStyle) { mutableStateOf(settings.answerStyle) }
    val effectiveSettings = remember(settings, previewStyle) {
        if (previewStyle == settings.answerStyle) settings else settings.copy(answerStyle = previewStyle)
    }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1800L)
            feedback = null
        }
    }
    val (bgStyle, bgUri) = remember(
        settings.inCallIncomingBgStyle,
        settings.inCallIncomingBgUri,
        settings.inCallBgStyle,
    ) {
        resolveActiveCallBg(isIncoming = true, settings = settings)
    }
    val bottomPad = when (settings.inCallButtonsPosition) {
        "LOWER" -> 8.dp
        "BOTTOM" -> 0.dp
        else -> 16.dp
    }
    val allStyles = AnswerStyle.entries
    val currentIdx = allStyles.indexOf(previewStyle).coerceAtLeast(0)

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
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = bottomPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                VivoCallHeader(
                    statusLabel = "مكالمة واردة",
                    settings = effectiveSettings,
                    showPulse = settings.incomingCallAnimation,
                    timerText = null,
                    compact = previewStyle == AnswerStyle.SWIPE_UP_DOWN && settings.answerLongerCircleDrag,
                    onStatusClick = null,
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VivoCallFeedbackPill(message = feedback)
                    if (interactive) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.42f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            val prev = allStyles[(currentIdx - 1 + allStyles.size) % allStyles.size]
                                            previewStyle = prev
                                            onSelectAnswerStyle?.invoke(prev)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "الطريقة السابقة",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = "${currentIdx + 1}/${allStyles.size} • ${previewStyle.labelAr}",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            val next = allStyles[(currentIdx + 1) % allStyles.size]
                                            previewStyle = next
                                            onSelectAnswerStyle?.invoke(next)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "الطريقة التالية",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    InCallIncomingControls(
                        settings = effectiveSettings,
                        onAnswer = { if (interactive) feedback = "تم الرد (معاينة)" },
                        onReject = { if (interactive) feedback = "تم الرفض (معاينة)" },
                        onSilenceRing = { if (interactive) feedback = "تم إسكات الرنين (معاينة)" },
                        onToggleQuickReply = { if (interactive) feedback = "رد برسالة جاهزة (معاينة)" },
                        onRemindLater = { if (interactive) feedback = "تذكير بعد 30 د (معاينة)" },
                    )
                }
            }
            VivoCallNavChrome(showNavButtons = settings.inCallShowNavButtons)
        }
    }
}

@Composable
private fun VivoConnectedCallViewport(
    settings: AppSettings,
    interactive: Boolean,
    isActiveMode: Boolean,
) {
    var isConnected by remember(isActiveMode) { mutableStateOf(isActiveMode) }
    var elapsedSec by remember(isActiveMode) { mutableLongStateOf(if (isActiveMode) 102L else 0L) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeaker by remember { mutableStateOf(false) }
    var isHeld by remember { mutableStateOf(false) }
    var activePanel by remember { mutableStateOf<String?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isConnected, isHeld) {
        if (isConnected && !isHeld) {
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
    val realLogs by FloatingPreviewData.callLogs.collectAsState()
    val realContacts by FloatingPreviewData.contacts.collectAsState()
    val (callerName, callerNumber, _) = remember(realLogs, realContacts) {
        FloatingPreviewData.pickCallerSample(realLogs, realContacts)
    }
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
        isHeld -> "المكالمة معلّقة"
        isConnected -> "مكالمة جارية"
        else -> "جارٍ الاتصال..."
    }
    val statusColor = when {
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
                    showPulse = !isConnected && settings.incomingCallAnimation,
                    timerText = timerText,
                    compact = true,
                    statusAccent = statusColor,
                    onStatusClick = if (interactive) {
                        {
                            if (isActiveMode) {
                                isHeld = !isHeld
                                feedback = if (isHeld) "تم تعليق المكالمة (معاينة)" else "تم استئناف المكالمة (معاينة)"
                            } else {
                                isConnected = !isConnected
                                feedback = if (isConnected) "تم الرد (معاينة)" else "جارٍ الاتصال... (معاينة)"
                            }
                        }
                    } else null,
                )
                VivoCallFeedbackPill(message = feedback)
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
                            feedback = if (isRecording) "بدأ التسجيل (معاينة)" else "تم إيقاف التسجيل (معاينة)"
                        }
                    },
                    onTogglePanel = { panel ->
                        if (interactive) {
                            activePanel = if (activePanel == panel) null else panel
                            feedback = when (activePanel) {
                                "dtmf" -> "لوحة الأرقام (معاينة)"
                                "note" -> "ملاحظة سريعة (معاينة)"
                                "calc" -> "آلة حاسبة (معاينة)"
                                "script" -> "نص المكالمة (معاينة)"
                                else -> null
                            }
                        }
                    },
                    onToggleTorch = {
                        if (interactive) {
                            torchOn = !torchOn
                            feedback = if (torchOn) "الكشاف يعمل (معاينة)" else "تم إطفاء الكشاف"
                        }
                    },
                    onOpenContacts = {
                        if (interactive) feedback = "جهات الاتصال (معاينة)"
                    },
                    onToggleMutePreview = { if (interactive) isMuted = !isMuted },
                    onToggleSpeakerPreview = { if (interactive) isSpeaker = !isSpeaker },
                    onToggleHoldPreview = { if (interactive) isHeld = !isHeld },
                    showPreviewExitHint = false,
                    compactPreview = true,
                    onEnd = {
                        if (interactive) {
                            isConnected = false
                            isMuted = false
                            isSpeaker = false
                            isHeld = false
                            isRecording = false
                            activePanel = null
                            feedback = "تم إنهاء المكالمة (معاينة)"
                        }
                    },
                )
            }
            VivoCallNavChrome(showNavButtons = settings.inCallShowNavButtons)
        }
    }
}

@Composable
private fun VivoCallHeader(
    statusLabel: String,
    settings: AppSettings,
    showPulse: Boolean,
    timerText: String?,
    compact: Boolean = false,
    statusAccent: Color = SalmonPrimary,
    onStatusClick: (() -> Unit)?,
) {
    val photoScale = when (settings.inCallPhotoSize) {
        "LARGE" -> 1.25f
        "XLARGE" -> 1.48f
        else -> 1f
    }
    val maxAvatar = if (compact) 96f else 156f
    val avatarSizeVal = (settings.inCallAvatarSizeDp.coerceIn(72, 160) * photoScale).coerceAtMost(maxAvatar)
    val avatarSizeDp = avatarSizeVal.dp
    val pulseSizeDp = (avatarSizeVal + if (compact) 14f else 20f).dp
    val rawNameSp = settings.inCallNameSizeSp.coerceIn(20, 44)
    val nameSp = (if (compact) rawNameSp.coerceAtMost(26) else rawNameSp).sp
    val rawNumSp = settings.inCallNumberSizeSp.coerceIn(13, 26)
    val numSp = (if (compact) rawNumSp.coerceAtMost(15) else rawNumSp).sp
    val realLogs by FloatingPreviewData.callLogs.collectAsState()
    val realContacts by FloatingPreviewData.contacts.collectAsState()
    val (callerName, callerNumber, _) = remember(realLogs, realContacts) {
        FloatingPreviewData.pickCallerSample(realLogs, realContacts)
    }
    val country = remember(callerNumber) { ArabicPhoneUtils.detectCountry(callerNumber) }

    val pulseScale = if (showPulse) {
        val infinite = rememberInfiniteTransition(label = "vivo_call_pulse")
        infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.20f,
            animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
            label = "vivo_call_pulse_scale",
        ).value
    } else 1f

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(50),
            color = statusAccent.copy(alpha = 0.24f),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .then(if (onStatusClick != null) Modifier.clickable(onClick = onStatusClick) else Modifier),
        ) {
            Text(
                text = statusLabel,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
        if (!settings.inCallHideAvatarOverPhoto) {
            Box(contentAlignment = Alignment.Center) {
                if (showPulse) {
                    Box(
                        modifier = Modifier
                            .size(pulseSizeDp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(SalmonPrimary.copy(alpha = 0.22f)),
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
                        text = ArabicPhoneUtils.initialsOf(callerName),
                        color = Color.White,
                        fontSize = (avatarSizeVal * 0.34f).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 8.dp else 14.dp))
        }
        Text(
            text = callerName,
            color = Color.White,
            style = MaterialTheme.typography.displayMedium.copy(fontSize = nameSp, lineHeight = nameSp * 1.15f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (settings.inCallShowNumberUnderName) {
            Spacer(Modifier.height(if (compact) 3.dp else 6.dp))
            val countrySuffix = if (settings.inCallShowCountryBadge) country?.let { " • ${it.flag} ${it.nameAr}" }.orEmpty() else ""
            Text(
                text = ArabicPhoneUtils.formatLtr(callerNumber) + countrySuffix,
                color = Color(0xFFDDC5BE),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = numSp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (timerText != null) {
            Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
            Text(
                text = timerText,
                color = Color(0xFFFFC2B0),
                style = (if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium).copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
private fun VivoCallFeedbackPill(message: String?) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(240)),
    ) {
        if (message != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.65f),
            ) {
                Text(
                    text = message,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun VivoCallNavChrome(showNavButtons: Boolean) {
    if (showNavButtons) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Color.Black.copy(alpha = 0.28f))
                .padding(horizontal = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.CropSquare, contentDescription = null, tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(16.dp))
            Icon(Icons.Default.RadioButtonUnchecked, contentDescription = null, tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(16.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(18.dp))
        }
    } else {
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.42f)),
            )
        }
    }
}
