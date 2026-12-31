package com.example.call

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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun AnswerRoundButton(
    size: Dp,
    bg: Color,
    huaweiStyle: Boolean,
    isAnswer: Boolean,
    showLabel: Boolean,
    glowAlpha: Float,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(contentAlignment = Alignment.Center) {
            if (glowAlpha > 0f && isAnswer) {
                Box(
                    modifier = Modifier
                        .size(size + 12.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, bg.copy(alpha = glowAlpha), CircleShape),
                )
            }
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(if (huaweiStyle) Color.White.copy(alpha = 0.14f) else bg)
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
        if (showLabel) {
            Text(
                text = if (isAnswer) "رد" else "رفض",
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun SingleHorizontalSlider(
    label: String,
    trackColor: Color,
    trackBorderColor: Color? = null,
    handleBg: Color,
    handleTint: Color,
    icon: ImageVector,
    barHeight: Dp,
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
    val knobSize = (barHeight - 10.dp).coerceAtLeast(38.dp)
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
            .background(trackColor)
            .then(
                if (trackBorderColor != null) Modifier.border(1.2.dp, trackBorderColor, RoundedCornerShape(50))
                else Modifier,
            ),
        contentAlignment = if (reverseDir) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        if (shimmerProgress >= -0.4f) {
            TrackShimmerOverlay(shimmerProgress, RoundedCornerShape(50), barHeight)
        }
        if (label.isNotEmpty()) {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = knobSize + 8.dp),
            )
        }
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
            if (dotted) DottedCircleOverlay(knobSize * 0.84f)
            Icon(icon, contentDescription = label.ifEmpty { "اسحب" }, tint = handleTint, modifier = Modifier.size((knobSize * 0.48f).coerceAtLeast(20.dp)))
        }
    }
}

@Composable
internal fun CenterBidirectionalDrag(
    emptyRing: Boolean,
    sideSwipeBar: Boolean,
    dotted: Boolean,
    handleSize: Dp,
    handleBg: Color,
    handleTint: Color,
    trackAlpha: Float,
    swapSides: Boolean,
    showLabels: Boolean,
    threshold: Float,
    horizontalPad: Dp,
    glowAlpha: Float,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
) {
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var widthPx by remember { mutableFloatStateOf(0f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    val clampedHandle = handleSize.coerceIn(52.dp, 74.dp)
    val halfMax = ((widthPx - with(density) { (clampedHandle + 18.dp).toPx() }) / 2f).coerceAtLeast(1f)
    val trackHeight = if (sideSwipeBar) (clampedHandle + 12.dp) else (clampedHandle + 16.dp)

    val containerBg = if (sideSwipeBar) Color.White.copy(alpha = trackAlpha.coerceIn(0.10f, 0.55f)) else Color.Transparent
    val containerBorder = if (sideSwipeBar) Color.White.copy(alpha = (trackAlpha + 0.14f).coerceAtMost(0.65f)) else Color.Transparent
    val startIsAnswer = swapSides

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad)
            .height(trackHeight)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .clip(RoundedCornerShape(50))
            .background(containerBg)
            .then(if (sideSwipeBar) Modifier.border(1.dp, containerBorder, RoundedCornerShape(50)) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BidirectionalTarget(
                isAnswer = startIsAnswer,
                showLabel = showLabels && !sideSwipeBar,
                filledAlpha = if (sideSwipeBar) 0.22f else trackAlpha.coerceIn(0.18f, 0.55f),
                onClick = if (startIsAnswer) onAnswer else onReject,
            )
            BidirectionalTarget(
                isAnswer = !startIsAnswer,
                showLabel = showLabels && !sideSwipeBar,
                filledAlpha = if (sideSwipeBar) 0.22f else trackAlpha.coerceIn(0.18f, 0.55f),
                onClick = if (startIsAnswer) onReject else onAnswer,
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .size(clampedHandle)
                .pointerInput(halfMax, threshold, isRtl, swapSides) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val ratio = abs(offsetX) / halfMax
                            if (ratio >= threshold) {
                                val draggedTowardEnd = offsetX > 0f
                                val shouldAnswer = if (swapSides) !draggedTowardEnd else draggedTowardEnd
                                if (shouldAnswer) onAnswer() else onReject()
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
            if (dotted) DottedCircleOverlay(clampedHandle * 0.82f)
            Icon(
                Icons.Default.Call,
                contentDescription = "اسحب للرد أو الرفض",
                tint = if (emptyRing) Color.White else handleTint,
                modifier = Modifier.size((clampedHandle * 0.42f).coerceAtLeast(22.dp)),
            )
        }
    }
}

@Composable
private fun BidirectionalTarget(
    isAnswer: Boolean,
    showLabel: Boolean,
    filledAlpha: Float,
    onClick: () -> Unit,
) {
    val tint = if (isAnswer) CallIncomingGreen else CallMissedRed
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = filledAlpha))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (isAnswer) Icons.Default.Call else Icons.Default.CallEnd,
                contentDescription = if (isAnswer) "رد" else "رفض",
                tint = if (isAnswer) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                modifier = Modifier.size(21.dp),
            )
        }
        if (showLabel) {
            Text(
                text = if (isAnswer) "رد" else "رفض",
                color = if (isAnswer) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
internal fun VerticalSwipeAnswerPad(
    handleSize: Dp,
    handleBg: Color,
    handleTint: Color,
    trackAlpha: Float,
    showLabels: Boolean,
    dotted: Boolean,
    longerDrag: Boolean,
    threshold: Float,
    glowAlpha: Float,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
) {
    val density = LocalDensity.current
    val clampedHandle = handleSize.coerceIn(52.dp, 72.dp)
    val trackHeight = if (longerDrag) 172.dp else 136.dp
    val maxPx = with(density) { ((trackHeight - clampedHandle - 12.dp) / 2f).coerceAtLeast(24.dp).toPx() }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (showLabels) {
            Text("▲ اسحب لأعلى للرد", color = Color(0xFF86EFAC), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(
            modifier = Modifier
                .height(trackHeight)
                .width(clampedHandle + 14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = trackAlpha.coerceIn(0.10f, 0.55f)))
                .border(1.dp, Color.White.copy(alpha = (trackAlpha + 0.12f).coerceAtMost(0.6f)), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, offsetY.roundToInt()) }
                    .size(clampedHandle)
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
                if (dotted) DottedCircleOverlay(clampedHandle * 0.82f)
                Icon(
                    Icons.Default.Call,
                    contentDescription = "اسحب لأعلى للرد أو لأسفل للرفض",
                    tint = handleTint,
                    modifier = Modifier.size((clampedHandle * 0.42f).coerceAtLeast(22.dp)),
                )
            }
        }
        if (showLabels) {
            Text("▼ اسحب لأسفل للرفض", color = Color(0xFFFCA5A5), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
internal fun TrackShimmerOverlay(progress: Float, shape: Shape, height: Dp) {
    Canvas(modifier = Modifier.fillMaxWidth().height(height).clip(shape)) {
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
internal fun DottedCircleOverlay(sizeDp: Dp = 52.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = size.minDimension / 2f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)),
        )
    }
}
