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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import kotlin.math.roundToInt

/**
 * OPPO / ColorOS-inspired incoming call controls: two sleek vertical pill tracks
 * with animated pulsing upward chevron arrows and draggable circular phone knobs.
 */
@Composable
internal fun OppoVerticalSwipeControls(
    trackHeight: Dp,
    knobSize: Dp,
    trackAlpha: Float,
    threshold: Float,
    dotted: Boolean,
    huaweiStyle: Boolean,
    swapSides: Boolean,
    showLabels: Boolean,
    animate: Boolean,
    horizontalPad: Dp,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
) {
    val wavePhase = if (animate) {
        val transition = rememberInfiniteTransition(label = "oppo_chevrons")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
            label = "oppo_chevron_phase",
        ).value
    } else 0.5f

    val clampedKnob = knobSize.coerceIn(50.dp, 68.dp)
    val trackWidth = clampedKnob + 12.dp
    val clampedHeight = trackHeight.coerceAtLeast(clampedKnob + 50.dp)
    val startIsAnswer = swapSides

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad.coerceAtLeast(18.dp)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        OppoVerticalSwipeTrack(
            isAnswer = startIsAnswer,
            trackWidth = trackWidth,
            trackHeight = clampedHeight,
            knobSize = clampedKnob,
            trackAlpha = trackAlpha,
            threshold = threshold,
            dotted = dotted,
            huaweiStyle = huaweiStyle,
            showLabel = showLabels,
            wavePhase = wavePhase,
            onTriggered = if (startIsAnswer) onAnswer else onReject,
        )
        OppoVerticalSwipeTrack(
            isAnswer = !startIsAnswer,
            trackWidth = trackWidth,
            trackHeight = clampedHeight,
            knobSize = clampedKnob,
            trackAlpha = trackAlpha,
            threshold = threshold,
            dotted = dotted,
            huaweiStyle = huaweiStyle,
            showLabel = showLabels,
            wavePhase = wavePhase,
            onTriggered = if (startIsAnswer) onReject else onAnswer,
        )
    }
}

@Composable
private fun OppoVerticalSwipeTrack(
    isAnswer: Boolean,
    trackWidth: Dp,
    trackHeight: Dp,
    knobSize: Dp,
    trackAlpha: Float,
    threshold: Float,
    dotted: Boolean,
    huaweiStyle: Boolean,
    showLabel: Boolean,
    wavePhase: Float,
    onTriggered: () -> Unit,
) {
    val density = LocalDensity.current
    val accent = if (isAnswer) CallIncomingGreen else CallMissedRed
    val icon: ImageVector = if (isAnswer) Icons.Default.Call else Icons.Default.CallEnd
    val label = if (isAnswer) "رد" else "رفض"
    val maxDrag = with(density) { (trackHeight - knobSize - 12.dp).toPx() }.coerceAtLeast(1f)
    var offsetY by remember { mutableFloatStateOf(0f) }
    val progress = ((-offsetY) / maxDrag).coerceIn(0f, 1f)

    // Bottom chevron peaks first, top chevron peaks second (rising wave motion).
    val bottomArrowAlpha = (1f - progress * 2.2f).coerceAtLeast(0f) *
        (0.28f + 0.65f * ((1f - kotlin.math.abs(wavePhase - 0.30f) * 3f).coerceIn(0f, 1f)))
    val topArrowAlpha = (1f - progress * 2.2f).coerceAtLeast(0f) *
        (0.28f + 0.65f * ((1f - kotlin.math.abs(wavePhase - 0.68f) * 3f).coerceIn(0f, 1f)))

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .width(trackWidth)
                .height(trackHeight)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = (trackAlpha * 0.45f).coerceIn(0.08f, 0.32f)),
                            accent.copy(alpha = trackAlpha.coerceIn(0.16f, 0.50f)),
                        ),
                    ),
                )
                .border(
                    width = 1.2.dp,
                    color = accent.copy(alpha = 0.48f + progress * 0.38f),
                    shape = RoundedCornerShape(50),
                )
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((-8).dp),
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp).alpha(topArrowAlpha),
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp).alpha(bottomArrowAlpha),
                )
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(0, offsetY.roundToInt()) }
                    .size(knobSize)
                    .pointerInput(maxDrag, threshold) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (((-offsetY) / maxDrag) >= threshold) onTriggered()
                                offsetY = 0f
                            },
                            onDragCancel = { offsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                offsetY = (offsetY + dragAmount).coerceIn(-maxDrag, 0f)
                            },
                        )
                    }
                    .clip(CircleShape)
                    .background(if (huaweiStyle) Color.White.copy(alpha = 0.14f) else accent)
                    .then(
                        when {
                            huaweiStyle -> Modifier.border(2.5.dp, accent, CircleShape)
                            else -> Modifier.border(2.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (dotted) DottedCircleOverlay(knobSize * 0.84f)
                Icon(
                    imageVector = icon,
                    contentDescription = if (isAnswer) "اسحب لأعلى للرد" else "اسحب لأعلى للرفض",
                    tint = if (huaweiStyle) accent else Color.White,
                    modifier = Modifier.size((knobSize * 0.44f).coerceAtLeast(22.dp)),
                )
            }
        }
        if (showLabel) {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/**
 * iPhone (iOS) inspired lock-screen incoming call control: frosted glass capsule
 * with a sweeping metallic text-shimmer label, circular draggable handle, and a
 * crisp circular red decline button underneath.
 */
@Composable
internal fun IphoneSlideToAnswer(
    barHeight: Dp,
    handleBg: Color,
    handleTint: Color,
    trackAlpha: Float,
    threshold: Float,
    dotted: Boolean,
    showLabels: Boolean,
    animate: Boolean,
    horizontalPad: Dp,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
) {
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val knobSize = (barHeight - 8.dp).coerceAtLeast(44.dp)
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var offsetPx by remember { mutableFloatStateOf(0f) }
    val knobPx = with(density) { knobSize.toPx() }
    val maxDrag = (trackWidthPx - knobPx - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)
    val progress = (offsetPx / maxDrag).coerceIn(0f, 1f)

    val shimmerFrac = if (animate) {
        val transition = rememberInfiniteTransition(label = "ios_text_shimmer")
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing), RepeatMode.Restart),
            label = "ios_shimmer_x",
        ).value
    } else 0.5f

    val textSpan = 420f
    val shimmerCenter = if (isRtl) (1f - shimmerFrac) * textSpan else shimmerFrac * textSpan
    val iosTextBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.42f),
            Color.White,
            Color.White.copy(alpha = 0.42f),
        ),
        start = Offset(shimmerCenter - 110f, 0f),
        end = Offset(shimmerCenter + 110f, 0f),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad)
                .height(barHeight)
                .onSizeChanged { trackWidthPx = it.width.toFloat() }
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = (trackAlpha * 0.68f).coerceIn(0.12f, 0.36f)))
                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50)),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (progress > 0.01f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(CallIncomingGreen.copy(alpha = progress * 0.28f)),
                )
            }
            if (showLabels) {
                Text(
                    text = "مرّر للرد",
                    style = TextStyle(
                        brush = iosTextBrush,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.3.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = knobSize + 10.dp)
                        .alpha((1f - progress * 1.9f).coerceIn(0f, 1f)),
                )
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .offset { IntOffset(offsetPx.roundToInt(), 0) }
                    .size(knobSize)
                    .pointerInput(maxDrag, threshold, isRtl) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if ((offsetPx / maxDrag) >= threshold) onAnswer()
                                offsetPx = 0f
                            },
                            onDragCancel = { offsetPx = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                val delta = if (isRtl) -dragAmount else dragAmount
                                offsetPx = (offsetPx + delta).coerceIn(0f, maxDrag)
                            },
                        )
                    }
                    .clip(CircleShape)
                    .background(handleBg),
                contentAlignment = Alignment.Center,
            ) {
                if (dotted) DottedCircleOverlay(knobSize * 0.84f)
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "مرّر للرد",
                    tint = handleTint,
                    modifier = Modifier
                        .size((knobSize * 0.48f).coerceAtLeast(22.dp))
                        .graphicsLayer { rotationZ = progress * (if (isRtl) -24f else 24f) },
                )
            }
        }

        // Sleek iOS circular decline button underneath the frosted slider.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                onClick = onReject,
                shape = CircleShape,
                color = CallMissedRed,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "رفض المكالمة",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            if (showLabels) {
                Text(
                    text = "رفض",
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}
