package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.call.CallBackgroundLayer
import com.example.call.InCallIncomingControls
import com.example.call.resolveActiveCallBg
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.system.FloatingPreviewData
import kotlinx.coroutines.delay

@Composable
internal fun VivoIncomingCallViewport(
    settings: AppSettings,
    interactive: Boolean,
    callerNameOverride: String? = null,
    callerNumberOverride: String? = null,
    callerPhotoUriOverride: String? = null,
    onSelectAnswerStyle: ((AnswerStyle) -> Unit)? = null,
    onCloseToPhone: (() -> Unit)? = null,
    onReceiveNewCall: (() -> Unit)? = null,
    onOpenKeypad: (() -> Unit)? = null,
    onCallLogged: ((direction: CallDirection, durationSec: Long) -> Unit)? = null,
) {
    var stage by remember { mutableStateOf("RINGING") } // RINGING, ACTIVE, REJECTED, REPLIED
    var showQuickReplies by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var previewStyle by remember(settings.answerStyle) { mutableStateOf(settings.answerStyle) }
    val realLogs by FloatingPreviewData.callLogs.collectAsStateWithLifecycle()
    val realContacts by FloatingPreviewData.contacts.collectAsStateWithLifecycle()
    val (fallbackName, fallbackNumber, fallbackPhoto) = remember(realLogs, realContacts) {
        FloatingPreviewData.pickCallerSample(realLogs, realContacts)
    }
    val resolvedName = callerNameOverride?.takeIf { it.isNotBlank() } ?: fallbackName
    val resolvedNumber = callerNumberOverride?.takeIf { it.isNotBlank() } ?: fallbackNumber
    val resolvedPhoto = callerPhotoUriOverride?.takeIf { it.isNotBlank() } ?: fallbackPhoto

    AnimatedContent(
        targetState = stage == "ACTIVE",
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220))) togetherWith
                (fadeOut(tween(160)) + scaleOut(targetScale = 1.02f, animationSpec = tween(160)))
        },
        label = "incoming_to_active_transition",
    ) { isActive ->
        if (isActive) {
            VivoConnectedCallViewport(
                settings = settings,
                interactive = interactive,
                isActiveMode = true,
                initialElapsedSec = 0L,
                callerNameOverride = resolvedName,
                callerNumberOverride = resolvedNumber,
                callerPhotoUriOverride = resolvedPhoto,
                onCloseToPhone = onCloseToPhone,
                onReceiveNewCall = { stage = "RINGING"; showQuickReplies = false },
                onOpenContacts = onOpenKeypad ?: onCloseToPhone,
                onCallEndedLog = { sec -> onCallLogged?.invoke(CallDirection.INCOMING, sec) },
            )
            return@AnimatedContent
        }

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
                    statusLabel = when (stage) {
                        "REJECTED" -> "تم رفض المكالمة"
                        "REPLIED" -> "تم إرسال رد سريع"
                        else -> "مكالمة واردة"
                    },
                    settings = effectiveSettings,
                    showPulse = stage == "RINGING" && settings.incomingCallAnimation,
                    timerText = null,
                    compact = previewStyle == AnswerStyle.SWIPE_UP_DOWN && settings.answerLongerCircleDrag,
                    callerNameOverride = resolvedName,
                    callerNumberOverride = resolvedNumber,
                    callerPhotoUriOverride = resolvedPhoto,
                    onStatusClick = null,
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VivoCallFeedbackPill(message = feedback)
                    AnimatedContent(
                        targetState = when {
                            stage != "RINGING" -> "POST"
                            showQuickReplies -> "REPLIES"
                            else -> "CONTROLS"
                        },
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "incoming_stage",
                    ) { panel ->
                        when (panel) {
                            "POST" -> VivoCallPostCallOverlay(
                                title = if (stage == "REPLIED") "تم الرد برسالة" else "انتهت المكالمة الواردة",
                                callerName = resolvedName,
                                durationText = null,
                                onRedial = { stage = "ACTIVE" },
                                onReceiveNewCall = {
                                    stage = "RINGING"
                                    showQuickReplies = false
                                    onReceiveNewCall?.invoke()
                                },
                                onCloseToPhone = onCloseToPhone,
                            )
                            "REPLIES" -> VivoQuickReplyChipsOverlay(
                                onPickReply = { msg ->
                                    showQuickReplies = false
                                    feedback = "أُرسلت: $msg"
                                    stage = "REPLIED"
                                },
                                onDismiss = { showQuickReplies = false },
                            )
                            else -> Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (interactive && onSelectAnswerStyle != null) {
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
                                    onAnswer = { if (interactive) stage = "ACTIVE" },
                                    onReject = {
                                        if (interactive) {
                                            stage = "REJECTED"
                                            onCallLogged?.invoke(CallDirection.REJECTED, 0L)
                                        }
                                    },
                                    onSilenceRing = { if (interactive) feedback = "تم إسكات الرنين (معاينة)" },
                                    onToggleQuickReply = { if (interactive) showQuickReplies = true },
                                    onRemindLater = { if (interactive) feedback = "تم ضبط تذكير بعد 30 د" },
                                )
                            }
                        }
                    }
                }
            }
            VivoCallNavChrome(showNavButtons = settings.inCallShowNavButtons)
        }
    }
    }
}
