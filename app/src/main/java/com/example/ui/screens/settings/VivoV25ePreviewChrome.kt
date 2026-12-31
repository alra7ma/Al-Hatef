package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LocalContactPhoto
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
internal fun androidx.compose.foundation.layout.BoxScope.VivoPreviewChromeOverlays(
    smoothX: Float,
    smoothY: Float,
    visualWPx: Float,
    visualHPx: Float,
    maxWPx: Float,
    maxHPx: Float,
    isDockedCompact: Boolean,
    showExpandPill: Boolean,
    showHint: Boolean,
    onDismiss: () -> Unit,
    onExpandOrReset: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onResizeStart: () -> Unit,
    onResizeDelta: (Float, Float) -> Unit,
    onResizeEnd: () -> Unit,
) {
    val density = LocalDensity.current
    val closeSizePx = with(density) { 48.dp.toPx() }
    val handleW = with(density) { 64.dp.toPx() }
    val resizeSizePx = with(density) { 48.dp.toPx() }

    // Top drag handle capsule: single-finger drag moves freely; double-tap or tap-while-docked expands cleanly.
    Box(
        modifier = Modifier
            .align(AbsoluteAlignment.TopLeft)
            .absoluteOffset {
                IntOffset(
                    x = (smoothX + visualWPx / 2f - handleW / 2f).roundToInt(),
                    y = (smoothY - with(density) { 28.dp.toPx() }).roundToInt().coerceAtLeast(0),
                )
            }
            .minimumInteractiveComponentSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onExpandOrReset() },
                    onTap = { if (isDockedCompact) onExpandOrReset() },
                )
            }
            .pointerInput(maxWPx, maxHPx) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.x, dragAmount.y)
                    },
                )
            }
            .semantics { contentDescription = "مقبض سحب المعاينة — انقر مرتين للتكبير أو الإرجاع" },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.72f),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.28f)),
            shadowElevation = 3.dp,
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.9f)),
                )
            }
        }
    }

    // Close button anchored tightly to the visual top-right corner outside GPU scaling (48dp touch target)
    Surface(
        onClick = onDismiss,
        shape = CircleShape,
        color = Color.Transparent,
        modifier = Modifier
            .align(AbsoluteAlignment.TopLeft)
            .absoluteOffset {
                IntOffset(
                    x = (smoothX + visualWPx - closeSizePx * 0.56f).roundToInt()
                        .coerceIn(0, (maxWPx - closeSizePx).roundToInt().coerceAtLeast(0)),
                    y = (smoothY - closeSizePx * 0.42f).roundToInt()
                        .coerceIn(0, (maxHPx - closeSizePx).roundToInt().coerceAtLeast(0)),
                )
            }
            .size(48.dp)
            .testTag("floating_preview_close_button")
            .semantics { contentDescription = "إغلاق المعاينة" },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = CircleShape,
                color = Color(0xE81C1D22),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
                shadowElevation = 6.dp,
                modifier = Modifier.size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    // One-hand corner resize grip at the visual bottom-right corner
    if (!isDockedCompact) {
        Box(
            modifier = Modifier
                .align(AbsoluteAlignment.TopLeft)
                .absoluteOffset {
                    IntOffset(
                        x = (smoothX + visualWPx - resizeSizePx * 0.58f).roundToInt()
                            .coerceIn(0, (maxWPx - resizeSizePx).roundToInt().coerceAtLeast(0)),
                        y = (smoothY + visualHPx - resizeSizePx * 0.58f).roundToInt()
                            .coerceIn(0, (maxHPx - resizeSizePx).roundToInt().coerceAtLeast(0)),
                    )
                }
                .size(48.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { onResizeStart() },
                        onDragEnd = { onResizeEnd() },
                        onDragCancel = { onResizeEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onResizeDelta(dragAmount.x, dragAmount.y)
                        },
                    )
                }
                .semantics { contentDescription = "مقبض تغيير حجم المعاينة" },
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                shadowElevation = 4.dp,
                modifier = Modifier.size(24.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }

    // Compact expand pill shown while docked at top-left
    AnimatedVisibility(
        visible = showExpandPill,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.88f),
        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.88f),
        modifier = Modifier
            .align(AbsoluteAlignment.TopLeft)
            .absoluteOffset {
                IntOffset(
                    x = (smoothX + 2f).roundToInt().coerceAtLeast(0),
                    y = (smoothY + visualHPx + with(density) { 4.dp.toPx() }).roundToInt(),
                )
            },
    ) {
        Surface(
            onClick = onExpandOrReset,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            shadowElevation = 4.dp,
            modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Default.OpenInFull, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(12.dp))
                Text("تكبير", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }

    // Brief non-intrusive helper hint beneath expanded preview
    AnimatedVisibility(
        visible = showHint,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(650)),
        modifier = Modifier
            .align(AbsoluteAlignment.TopLeft)
            .absoluteOffset {
                val hintHalf = with(density) { 104.dp.toPx() }
                IntOffset(
                    x = (smoothX + visualWPx / 2f - hintHalf).roundToInt()
                        .coerceIn(8, (maxWPx - hintHalf * 2f).roundToInt().coerceAtLeast(8)),
                    y = (smoothY + visualHPx + with(density) { 8.dp.toPx() }).roundToInt(),
                )
            },
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.80f),
        ) {
            Text(
                text = "اسحب من أي مكان للتحريك • تفاعل داخل الشاشة",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
internal fun PreviewContactAvatar(
    photoUri: String?,
    label: String,
    size: Dp,
    bgColor: Color,
    contentColor: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val fallback: @Composable () -> Unit = {
        Box(
            modifier = modifier.size(size).clip(CircleShape).background(bgColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = label, fontSize = fontSize, fontWeight = FontWeight.Bold, color = contentColor, maxLines = 1)
        }
    }
    if (!photoUri.isNullOrBlank()) {
        LocalContactPhoto(
            photoUri = photoUri,
            contentDescription = label,
            size = size,
            modifier = modifier.size(size).clip(CircleShape),
            fallback = fallback,
        )
    } else {
        fallback()
    }
}

/**
 * Allows dragging a floating preview from anywhere on its surface using the Final pointer pass,
 * preserving inner taps, list scrolling, answer sliders, and two-finger pinch gestures.
 */
internal fun Modifier.previewDragFromAnywhere(
    enabled: Boolean = true,
    useScreenCoordinates: Boolean = false,
    onDragStart: () -> Unit = {},
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit = {},
): Modifier = composed {
    if (!enabled) return@composed this
    val coordsState = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentOnStart by rememberUpdatedState(onDragStart)
    val currentOnDelta by rememberUpdatedState(onDragDelta)
    val currentOnEnd by rememberUpdatedState(onDragEnd)

    fun toGlobal(coords: LayoutCoordinates, local: Offset): Offset =
        if (useScreenCoordinates) coords.localToScreen(local) else coords.localToRoot(local)

    this
        .onGloballyPositioned { coordsState.value = it }
        .pointerInput(useScreenCoordinates) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                var lastGlobal = coordsState.value?.takeIf { it.isAttached }?.let { toGlobal(it, down.position) }
                var startedDrag = false
                var accumDx = 0f
                var accumDy = 0f
                val slop = viewConfiguration.touchSlop
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Final)
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty() || pressed.size >= 2) break
                    val change = pressed.firstOrNull { it.id == down.id } ?: pressed.first()
                    if (change.isConsumed) {
                        if (!startedDrag) break
                        continue
                    }
                    val curCoords = coordsState.value?.takeIf { it.isAttached } ?: continue
                    val curGlobal = toGlobal(curCoords, change.position)
                    val prev = lastGlobal
                    lastGlobal = curGlobal
                    if (prev == null) continue
                    val dx = curGlobal.x - prev.x
                    val dy = curGlobal.y - prev.y
                    if (!startedDrag) {
                        accumDx += dx
                        accumDy += dy
                        if (hypot(accumDx, accumDy) > slop) {
                            startedDrag = true
                            currentOnStart()
                            currentOnDelta(accumDx, accumDy)
                            change.consume()
                        }
                    } else {
                        if (dx != 0f || dy != 0f) currentOnDelta(dx, dy)
                        change.consume()
                    }
                }
                if (startedDrag) currentOnEnd()
            }
        }
}

/**
 * Returns the Vivo preview render scale whose visual area equals [areaFraction] of the container,
 * capped at 54% of either axis so wide/tall screens keep the docked preview compact.
 */
internal fun computeQuarterAreaScale(
    containerWidth: Float,
    containerHeight: Float,
    phoneBaseWidth: Float,
    phoneBaseHeight: Float,
    areaFraction: Float = 0.25f,
): Float {
    val safeW = phoneBaseWidth.coerceAtLeast(1f)
    val safeH = phoneBaseHeight.coerceAtLeast(1f)
    val areaScale = sqrt((areaFraction * containerWidth * containerHeight) / (safeW * safeH))
    return minOf(areaScale, (containerWidth * 0.54f) / safeW, (containerHeight * 0.54f) / safeH)
}

internal fun computeVivoOverlayMinScale(
    screenWidthDp: Float,
    screenHeightDp: Float,
    defaultOverlayScale: Float,
    minOverlayScale: Float,
    maxOverlayScale: Float,
): Float {
    val phoneW = VIVO_BASE_SCREEN_W_DP.value + VIVO_FRAME_SIDE_DP.value * 2f
    val phoneH = VIVO_VIEWPORT_H_DP.value * (VIVO_BASE_SCREEN_W_DP.value / VIVO_VIEWPORT_W_DP.value) +
        VIVO_FRAME_TOP_DP.value + VIVO_FRAME_CHIN_DP.value
    val baseRender = (screenWidthDp * 0.56f) / VIVO_BASE_SCREEN_W_DP.value
    val minRender = computeQuarterAreaScale(screenWidthDp, screenHeightDp, phoneW, phoneH)
    return (defaultOverlayScale * (minRender / baseRender.coerceAtLeast(0.1f)))
        .coerceIn(minOverlayScale, maxOverlayScale)
}
