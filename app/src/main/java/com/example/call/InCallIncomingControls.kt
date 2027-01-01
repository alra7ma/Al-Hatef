package com.example.call

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed

@Composable
fun InCallIncomingControls(
    settings: AppSettings,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    onSilenceRing: () -> Unit,
    onToggleQuickReply: () -> Unit,
    onRemindLater: () -> Unit,
) {
    val handleBg = when {
        settings.answerGoldHandle -> Color(0xFFF59E0B)
        settings.answerGreenHandle -> CallIncomingGreen
        else -> Color.White
    }
    val handleTint = if (settings.answerGoldHandle || settings.answerGreenHandle) Color.White else CallIncomingGreen
    val barHeight = if (settings.answerBarSize == "LARGE") 74.dp else 58.dp
    val handleSize = settings.answerHandleSizeDp.coerceIn(52, 88).dp
    val btnCorner = RoundedCornerShape(settings.answerButtonCornerDp.coerceIn(10, 42).dp)
    val trackAlpha = (settings.answerTrackOpacityPct.coerceIn(10, 60) / 100f)
    val threshold = if (settings.answerCircleMustReachBtn) 0.85f else 0.58f
    val extraPad = if (settings.answerLongerCircleDrag) 2.dp else 16.dp
    val animateIncoming = settings.incomingCallAnimation
    val shimmerProgress = if (animateIncoming) {
        val transition = rememberInfiniteTransition(label = "incoming_shimmer")
        transition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
            label = "shimmer_offset",
        ).value
    } else -1f
    val pulseAlpha = if (animateIncoming) {
        val transition = rememberInfiniteTransition(label = "incoming_pulse")
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "pulse_alpha",
        ).value
    } else 0f

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Responsive quick-action row: evenly adapts for 1, 2, or 3 enabled buttons on one neat line.
        val quickActions = buildList {
            if (!settings.answerHideMsgBtn) {
                add(QuickIncomingAction(Icons.AutoMirrored.Filled.Message, "رد برسالة", "رسالة", onToggleQuickReply))
            }
            if (settings.answerShowRemindBtn) {
                add(QuickIncomingAction(Icons.Outlined.AccessAlarm, "تذكير", "تذكير", onRemindLater))
            }
            if (settings.answerShowSilenceBtn) {
                add(QuickIncomingAction(Icons.AutoMirrored.Filled.VolumeOff, "إسكات", "إسكات", onSilenceRing))
            }
        }
        if (quickActions.isNotEmpty()) {
            val fontScale = LocalDensity.current.fontScale
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val count = quickActions.size
                val isCompactThree = count == 3 && (maxWidth < 360.dp || fontScale > 1.05f)
                val rowGap = if (count == 3) 6.dp else 10.dp
                val outerPad = when (count) {
                    2 -> 16.dp
                    else -> 0.dp
                }
                val hPad = when {
                    isCompactThree -> 6.dp
                    count == 3 -> 8.dp
                    count == 2 -> 12.dp
                    else -> 20.dp
                }
                val iconSize = if (isCompactThree) 14.dp else 16.dp
                val iconGap = if (isCompactThree) 4.dp else 5.dp
                val textSize = when {
                    isCompactThree && (maxWidth < 310.dp || fontScale > 1.25f) -> 10.5.sp
                    isCompactThree -> 11.5.sp
                    count == 1 -> 13.sp
                    else -> 12.sp
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = outerPad),
                    horizontalArrangement = Arrangement.spacedBy(rowGap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    quickActions.forEach { action ->
                        val chipLabel = if (isCompactThree) action.shortLabel else action.fullLabel
                        val chipModifier = if (count == 1) Modifier else Modifier.weight(1f)
                        QuickIncomingChip(
                            icon = action.icon,
                            label = chipLabel,
                            horizontalPadding = hPad,
                            iconSize = iconSize,
                            iconGap = iconGap,
                            fontSize = textSize,
                            onClick = action.onClick,
                            modifier = chipModifier,
                        )
                    }
                }
            }
        }

        when (settings.answerStyle) {
            AnswerStyle.CIRCLE_BUTTONS -> {
                val btnSize = (handleSize + 14.dp).coerceAtMost(92.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val startIsAnswer = settings.answerSwapButtons
                    AnswerRoundButton(
                        size = btnSize,
                        bg = if (startIsAnswer) CallIncomingGreen else CallMissedRed,
                        huaweiStyle = settings.answerHuaweiStyle,
                        isAnswer = startIsAnswer,
                        showLabel = settings.answerShowLabels,
                        glowAlpha = if (startIsAnswer) pulseAlpha else 0f,
                        onClick = if (startIsAnswer) onAnswer else onReject,
                    )
                    AnswerRoundButton(
                        size = btnSize,
                        bg = if (startIsAnswer) CallMissedRed else CallIncomingGreen,
                        huaweiStyle = settings.answerHuaweiStyle,
                        isAnswer = !startIsAnswer,
                        showLabel = settings.answerShowLabels,
                        glowAlpha = if (!startIsAnswer) pulseAlpha else 0f,
                        onClick = if (startIsAnswer) onReject else onAnswer,
                    )
                }
            }
            AnswerStyle.BIG_BUTTONS -> Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val startIsAnswer = settings.answerSwapButtons
                BigAnswerActionButton(
                    isAnswer = startIsAnswer,
                    huaweiStyle = settings.answerHuaweiStyle,
                    showLabel = settings.answerShowLabels,
                    shape = btnCorner,
                    height = barHeight,
                    shimmerProgress = if (startIsAnswer) shimmerProgress else -1f,
                    pulseAlpha = if (startIsAnswer) pulseAlpha else 0f,
                    onClick = if (startIsAnswer) onAnswer else onReject,
                    modifier = Modifier.weight(1f),
                )
                BigAnswerActionButton(
                    isAnswer = !startIsAnswer,
                    huaweiStyle = settings.answerHuaweiStyle,
                    showLabel = settings.answerShowLabels,
                    shape = btnCorner,
                    height = barHeight,
                    shimmerProgress = if (!startIsAnswer) shimmerProgress else -1f,
                    pulseAlpha = if (!startIsAnswer) pulseAlpha else 0f,
                    onClick = if (startIsAnswer) onReject else onAnswer,
                    modifier = Modifier.weight(1f),
                )
            }
            AnswerStyle.DUAL_TRACKS, AnswerStyle.CENTER_TRACKS -> {
                val isSlimTracks = settings.answerStyle == AnswerStyle.DUAL_TRACKS
                val isCenter = settings.answerStyle == AnswerStyle.CENTER_TRACKS
                val sliderHeight = if (isSlimTracks) (barHeight - 10.dp).coerceAtLeast(48.dp) else barHeight
                val answerRow: @Composable () -> Unit = {
                    SingleHorizontalSlider(
                        label = when {
                            !settings.answerShowLabels -> ""
                            isCenter -> "رد ←"
                            else -> "اسحب للرد"
                        },
                        trackColor = CallIncomingGreen.copy(alpha = trackAlpha),
                        trackBorderColor = if (isSlimTracks || isCenter) CallIncomingGreen.copy(alpha = 0.72f) else null,
                        handleBg = CallIncomingGreen,
                        handleTint = Color.White,
                        icon = Icons.Default.Call,
                        barHeight = sliderHeight,
                        threshold = threshold,
                        dotted = settings.answerDottedRingTrack,
                        reverseDir = false,
                        shimmerProgress = shimmerProgress,
                        glowAlpha = pulseAlpha,
                        onTriggered = onAnswer,
                    )
                }
                val rejectRow: @Composable () -> Unit = {
                    SingleHorizontalSlider(
                        label = when {
                            !settings.answerShowLabels -> ""
                            isCenter -> "→ رفض"
                            else -> "اسحب للرفض"
                        },
                        trackColor = CallMissedRed.copy(alpha = trackAlpha),
                        trackBorderColor = if (isSlimTracks || isCenter) CallMissedRed.copy(alpha = 0.72f) else null,
                        handleBg = CallMissedRed,
                        handleTint = Color.White,
                        icon = Icons.Default.CallEnd,
                        barHeight = sliderHeight,
                        threshold = threshold,
                        dotted = settings.answerDottedRingTrack,
                        reverseDir = isCenter,
                        shimmerProgress = -1f,
                        glowAlpha = 0f,
                        onTriggered = onReject,
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = extraPad),
                    verticalArrangement = Arrangement.spacedBy(if (isSlimTracks) 8.dp else 10.dp),
                ) {
                    if (settings.answerSwapButtons) {
                        rejectRow()
                        answerRow()
                    } else {
                        answerRow()
                        rejectRow()
                    }
                }
            }
            AnswerStyle.CIRCLE_DRAG -> CenterBidirectionalDrag(
                emptyRing = settings.answerEmptyCircle,
                dotted = settings.answerDottedRingTrack,
                handleSize = handleSize,
                handleBg = handleBg,
                handleTint = handleTint,
                trackAlpha = trackAlpha,
                swapSides = settings.answerSwapButtons,
                showLabels = settings.answerShowLabels,
                threshold = threshold,
                horizontalPad = extraPad,
                glowAlpha = pulseAlpha,
                onAnswer = onAnswer,
                onReject = onReject,
            )
            AnswerStyle.OPPO_STYLE -> OppoVerticalSwipeControls(
                trackHeight = if (settings.answerBarSize == "LARGE") 142.dp else 118.dp,
                knobSize = handleSize,
                trackAlpha = trackAlpha,
                threshold = threshold,
                dotted = settings.answerDottedRingTrack,
                huaweiStyle = settings.answerHuaweiStyle,
                swapSides = settings.answerSwapButtons,
                showLabels = settings.answerShowLabels,
                animate = animateIncoming,
                horizontalPad = extraPad,
                onAnswer = onAnswer,
                onReject = onReject,
            )
            AnswerStyle.IPHONE_STYLE -> IphoneSlideToAnswer(
                barHeight = barHeight,
                handleBg = handleBg,
                handleTint = handleTint,
                trackAlpha = trackAlpha,
                threshold = threshold,
                dotted = settings.answerDottedRingTrack,
                showLabels = settings.answerShowLabels,
                animate = animateIncoming,
                horizontalPad = extraPad,
                onAnswer = onAnswer,
                onReject = onReject,
            )
            AnswerStyle.SLIDE -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SingleHorizontalSlider(
                    label = if (settings.answerShowLabels) "مرّر للرد" else "",
                    trackColor = Color.White.copy(alpha = trackAlpha),
                    handleBg = handleBg,
                    handleTint = handleTint,
                    icon = Icons.Default.Call,
                    barHeight = barHeight,
                    threshold = threshold,
                    dotted = settings.answerDottedRingTrack,
                    reverseDir = false,
                    shimmerProgress = shimmerProgress,
                    glowAlpha = pulseAlpha,
                    onTriggered = onAnswer,
                    modifier = Modifier.padding(horizontal = extraPad),
                )
                // Only SLIDE shows a standalone decline action because it has no built-in reject control.
                Surface(
                    onClick = onReject,
                    shape = RoundedCornerShape(50),
                    color = CallMissedRed.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, CallMissedRed.copy(alpha = 0.65f)),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(18.dp))
                        Text(
                            text = "رفض المكالمة",
                            color = Color(0xFFFFB4AB),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private data class QuickIncomingAction(
    val icon: ImageVector,
    val fullLabel: String,
    val shortLabel: String,
    val onClick: () -> Unit,
)

@Composable
private fun QuickIncomingChip(
    icon: ImageVector,
    label: String,
    horizontalPadding: Dp,
    iconSize: Dp,
    iconGap: Dp,
    fontSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconSize))
            Spacer(Modifier.width(iconGap))
            Text(
                text = label,
                color = Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BigAnswerActionButton(
    isAnswer: Boolean,
    huaweiStyle: Boolean,
    showLabel: Boolean,
    shape: RoundedCornerShape,
    height: androidx.compose.ui.unit.Dp,
    shimmerProgress: Float,
    pulseAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (isAnswer) CallIncomingGreen else CallMissedRed
    val bg = if (huaweiStyle) Color.White.copy(alpha = 0.14f) else accent
    val contentTint = if (huaweiStyle) accent else Color.White
    Surface(
        onClick = onClick,
        shape = shape,
        color = bg,
        modifier = modifier
            .height(height)
            .then(
                when {
                    huaweiStyle -> Modifier.border(2.5.dp, accent, shape)
                    pulseAlpha > 0f && isAnswer -> Modifier.border(2.5.dp, Color.White.copy(alpha = pulseAlpha * 0.85f), shape)
                    else -> Modifier
                },
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (shimmerProgress >= -0.4f && isAnswer) {
                TrackShimmerOverlay(shimmerProgress, shape, height)
            }
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isAnswer) Icons.Default.Call else Icons.Default.CallEnd, null, tint = contentTint, modifier = Modifier.size(22.dp))
                if (showLabel) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isAnswer) "رد" else "رفض",
                        color = contentTint,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
