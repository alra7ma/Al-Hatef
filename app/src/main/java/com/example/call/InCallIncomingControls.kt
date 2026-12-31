package com.example.call

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import kotlin.math.abs
import kotlin.math.roundToInt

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
    val barHeight = if (settings.answerBarSize == "LARGE") 78.dp else 64.dp
    val threshold = if (settings.answerCircleMustReachBtn) 0.85f else 0.60f
    val extraPad = if (settings.answerLongerCircleDrag) 4.dp else 20.dp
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!settings.answerHideMsgBtn) {
                OutlinedButton(onClick = onToggleQuickReply) {
                    Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("رد برسالة", color = Color.White)
                }
            }
            if (settings.answerShowSilenceBtn) {
                OutlinedButton(onClick = onSilenceRing) {
                    Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إسكات", color = Color.White)
                }
            }
            OutlinedButton(onClick = onRemindLater) {
                Icon(Icons.Outlined.AccessAlarm, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تذكير", color = Color.White)
            }
        }

        when (settings.answerStyle) {
            AnswerStyle.BUTTONS, AnswerStyle.CIRCLE_BUTTONS -> {
                val btnSize = if (settings.answerStyle == AnswerStyle.CIRCLE_BUTTONS) 84.dp else 72.dp
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AnswerRoundButton(btnSize, CallMissedRed, settings.answerHuaweiStyle, isAnswer = false, glowAlpha = 0f, onClick = onReject)
                    AnswerRoundButton(btnSize, CallIncomingGreen, settings.answerHuaweiStyle, isAnswer = true, glowAlpha = pulseAlpha, onClick = onAnswer)
                }
            }
            AnswerStyle.BIG_BUTTONS -> Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    onClick = onReject,
                    shape = RoundedCornerShape(20.dp),
                    color = CallMissedRed,
                    modifier = Modifier.weight(1f).height(barHeight),
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CallEnd, null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("رفض", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
                Surface(
                    onClick = onAnswer,
                    shape = RoundedCornerShape(20.dp),
                    color = CallIncomingGreen,
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight)
                        .then(
                            if (pulseAlpha > 0f) {
                                Modifier.border(3.dp, Color.White.copy(alpha = pulseAlpha * 0.85f), RoundedCornerShape(20.dp))
                            } else Modifier,
                        ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (shimmerProgress >= -0.4f) {
                            TrackShimmerOverlay(shimmerProgress, RoundedCornerShape(20.dp))
                        }
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Call, null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("رد", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }
            AnswerStyle.SWIPE_UP_DOWN -> VerticalSwipeAnswerPad(
                handleBg = handleBg,
                handleTint = handleTint,
                dotted = settings.answerDottedRingTrack,
                threshold = threshold,
                glowAlpha = pulseAlpha,
                onAnswer = onAnswer,
                onReject = onReject,
            )
            AnswerStyle.DUAL_SLIDERS, AnswerStyle.DUAL_TRACKS, AnswerStyle.CENTER_TRACKS -> Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = extraPad),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SingleHorizontalSlider(
                    label = "اسحب للرد",
                    trackColor = CallIncomingGreen.copy(alpha = 0.28f),
                    handleBg = CallIncomingGreen,
                    handleTint = Color.White,
                    icon = Icons.Default.Call,
                    barHeight = barHeight,
                    threshold = threshold,
                    dotted = settings.answerDottedRingTrack,
                    reverseDir = false,
                    shimmerProgress = shimmerProgress,
                    glowAlpha = pulseAlpha,
                    onTriggered = onAnswer,
                )
                SingleHorizontalSlider(
                    label = "اسحب للرفض",
                    trackColor = CallMissedRed.copy(alpha = 0.28f),
                    handleBg = CallMissedRed,
                    handleTint = Color.White,
                    icon = Icons.Default.CallEnd,
                    barHeight = barHeight,
                    threshold = threshold,
                    dotted = settings.answerDottedRingTrack,
                    reverseDir = settings.answerStyle == AnswerStyle.CENTER_TRACKS,
                    shimmerProgress = -1f,
                    glowAlpha = 0f,
                    onTriggered = onReject,
                )
            }
            AnswerStyle.CIRCLE_DRAG, AnswerStyle.SIDE_SWIPE, AnswerStyle.EMPTY_CIRCLE -> CenterBidirectionalDrag(
                emptyRing = settings.answerStyle == AnswerStyle.EMPTY_CIRCLE,
                dotted = settings.answerDottedRingTrack,
                handleBg = handleBg,
                handleTint = handleTint,
                threshold = threshold,
                horizontalPad = extraPad,
                glowAlpha = pulseAlpha,
                onAnswer = onAnswer,
                onReject = onReject,
            )
            AnswerStyle.SLIDE -> SingleHorizontalSlider(
                label = "مرّر للرد",
                trackColor = Color.White.copy(alpha = 0.20f),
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
            ).also {
                Text(
                    "رفض المكالمة",
                    color = Color(0xFFFFB4AB),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onReject).padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun AnswerRoundButton(
    size: androidx.compose.ui.unit.Dp,
    bg: Color,
    huaweiStyle: Boolean,
    isAnswer: Boolean,
    glowAlpha: Float,
    onClick: () -> Unit,
) {
    Box(contentAlignment = Alignment.Center) {
        if (glowAlpha > 0f && isAnswer) {
            Box(
                modifier = Modifier
                    .size(size + 14.dp)
                    .clip(CircleShape)
                    .border(3.dp, bg.copy(alpha = glowAlpha), CircleShape),
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (huaweiStyle) Color.White.copy(alpha = 0.16f) else bg)
                .then(if (huaweiStyle) Modifier.border(2.5.dp, bg, CircleShape) else Modifier)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (isAnswer) Icons.Default.Call else Icons.Default.CallEnd,
                contentDescription = if (isAnswer) "رد" else "رفض",
                tint = if (huaweiStyle) bg else Color.White,
                modifier = Modifier.size(size * 0.44f),
            )
        }
    }
}

@Composable
private fun SingleHorizontalSlider(
    label: String,
    trackColor: Color,
    handleBg: Color,
    handleTint: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    barHeight: androidx.compose.ui.unit.Dp,
    threshold: Float,
    dotted: Boolean,
    reverseDir: Boolean,
    shimmerProgress: Float,
    glowAlpha: Float,
    onTriggered: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val knobSize = barHeight - 10.dp
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var offsetPx by remember { mutableFloatStateOf(0f) }
    val knobPx = with(density) { knobSize.toPx() }
    val maxDrag = (trackWidthPx - knobPx - with(density) { 10.dp.toPx() }).coerceAtLeast(1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .clip(RoundedCornerShape(50))
            .background(trackColor),
        contentAlignment = if (reverseDir) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        if (shimmerProgress >= -0.4f) {
            TrackShimmerOverlay(shimmerProgress, RoundedCornerShape(50))
        }
        Text(
            label,
            color = Color.White.copy(alpha = 0.85f),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Center),
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 5.dp)
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .size(knobSize)
                .pointerInput(reverseDir, maxDrag, threshold, isRtl) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val progress = if (reverseDir) (-offsetPx) / maxDrag else offsetPx / maxDrag
                            if (progress >= threshold) onTriggered()
                            offsetPx = 0f
                        },
                        onDragCancel = { offsetPx = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            val delta = if (isRtl) -dragAmount else dragAmount
                            offsetPx = if (reverseDir) {
                                (offsetPx + delta).coerceIn(-maxDrag, 0f)
                            } else {
                                (offsetPx + delta).coerceIn(0f, maxDrag)
                            }
                        },
                    )
                }
                .clip(CircleShape)
                .background(handleBg)
                .then(if (glowAlpha > 0f) Modifier.border(2.5.dp, Color.White.copy(alpha = glowAlpha), CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (dotted) DottedCircleOverlay()
            Icon(icon, contentDescription = label, tint = handleTint, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun CenterBidirectionalDrag(
    emptyRing: Boolean,
    dotted: Boolean,
    handleBg: Color,
    handleTint: Color,
    threshold: Float,
    horizontalPad: androidx.compose.ui.unit.Dp,
    glowAlpha: Float,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
) {
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var widthPx by remember { mutableFloatStateOf(0f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    val halfMax = ((widthPx - with(density) { 80.dp.toPx() }) / 2f).coerceAtLeast(1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad)
            .height(82.dp)
            .onSizeChanged { widthPx = it.width.toFloat() },
        contentAlignment = Alignment.Center,
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(CallMissedRed.copy(alpha = 0.28f)).clickable(onClick = onReject), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.CallEnd, contentDescription = "رفض", tint = CallMissedRed, modifier = Modifier.size(22.dp))
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(CallIncomingGreen.copy(alpha = 0.28f)).clickable(onClick = onAnswer), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Call, contentDescription = "رد", tint = CallIncomingGreen, modifier = Modifier.size(22.dp))
            }
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .size(66.dp)
                .pointerInput(halfMax, threshold, isRtl) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val ratio = abs(offsetX) / halfMax
                            if (ratio >= threshold) {
                                if (offsetX > 0f) onAnswer() else onReject()
                            }
                            offsetX = 0f
                        },
                        onDragCancel = { offsetX = 0f },
                        onHorizontalDrag = { _, d ->
                            val delta = if (isRtl) -d else d
                            offsetX = (offsetX + delta).coerceIn(-halfMax, halfMax)
                        },
                    )
                }
                .clip(CircleShape)
                .background(if (emptyRing) Color.Transparent else handleBg)
                .then(
                    when {
                        emptyRing -> Modifier.border(3.dp, Color.White, CircleShape)
                        glowAlpha > 0f -> Modifier.border(3.dp, CallIncomingGreen.copy(alpha = glowAlpha), CircleShape)
                        else -> Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (dotted) DottedCircleOverlay()
            Icon(Icons.Default.Call, contentDescription = "اسحب للرد أو الرفض", tint = if (emptyRing) Color.White else handleTint, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun VerticalSwipeAnswerPad(
    handleBg: Color,
    handleTint: Color,
    dotted: Boolean,
    threshold: Float,
    glowAlpha: Float,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
) {
    val density = LocalDensity.current
    val maxPx = with(density) { 58.dp.toPx() }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("▲ اسحب لأعلى للرد", color = CallIncomingGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Box(
            modifier = Modifier
                .height(148.dp)
                .width(74.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, offsetY.roundToInt()) }
                    .size(62.dp)
                    .pointerInput(maxPx, threshold) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (-offsetY >= maxPx * threshold) onAnswer()
                                else if (offsetY >= maxPx * threshold) onReject()
                                offsetY = 0f
                            },
                            onDragCancel = { offsetY = 0f },
                            onVerticalDrag = { _, d -> offsetY = (offsetY + d).coerceIn(-maxPx, maxPx) },
                        )
                    }
                    .clip(CircleShape)
                    .background(handleBg)
                    .then(if (glowAlpha > 0f) Modifier.border(3.dp, CallIncomingGreen.copy(alpha = glowAlpha), CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (dotted) DottedCircleOverlay()
                Icon(Icons.Default.Call, contentDescription = "اسحب لأعلى للرد أو لأسفل للرفض", tint = handleTint, modifier = Modifier.size(26.dp))
            }
        }
        Text("▼ اسحب لأسفل للرفض", color = CallMissedRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TrackShimmerOverlay(progress: Float, shape: androidx.compose.ui.graphics.Shape) {
    Canvas(modifier = Modifier.fillMaxWidth().height(78.dp).clip(shape)) {
        val band = size.width * 0.35f
        val startX = progress * size.width - band
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
                start = Offset(startX, 0f),
                end = Offset(startX + band, size.height),
            ),
        )
    }
}

@Composable
private fun DottedCircleOverlay() {
    Canvas(modifier = Modifier.size(52.dp)) {
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = size.minDimension / 2f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)),
        )
    }
}
