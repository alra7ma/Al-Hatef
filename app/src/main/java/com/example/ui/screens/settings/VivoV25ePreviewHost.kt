package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val VIVO_DEFAULT_PREVIEW_SLOT_SCALE = 0.68f
internal const val VIVO_DOCKED_TOP_LEFT_SCALE = 0.40f
private const val VIVO_BASE_RENDER_SCALE = 0.84f

@Composable
internal fun rememberVivoPreviewSlotHeightDp(previewScale: Float = VIVO_DEFAULT_PREVIEW_SLOT_SCALE): Dp =
    remember(previewScale) {
        val screenH = VIVO_VIEWPORT_H_DP.value * (VIVO_BASE_SCREEN_W_DP.value / VIVO_VIEWPORT_W_DP.value)
        ((screenH + VIVO_FRAME_TOP_DP.value + VIVO_FRAME_CHIN_DP.value) * previewScale + 36f).dp
    }

/**
 * Reusable in-app interactive Vivo V25e floating preview host.
 * - Starts cleanly centered below the settings header without obscuring any content.
 * - Smoothly glides and shrinks into the physical top-left corner as the user scrolls down.
 * - Uses GPU-accelerated graphicsLayer scaling/translation for fluid 60-120fps animations.
 * - Multi-touch pinch scales smoothly anywhere; single-finger taps/scrolls/swipes inside the
 *   phone screen remain completely responsive; the sleek top handle pill drags with one finger.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
internal fun VivoV25eDraggablePreviewHost(
    visible: Boolean,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
    restoreLabel: String = "معاينة Vivo V25e",
    hasOverlayPerm: Boolean = false,
    isSystemFloatingShowing: Boolean = false,
    onToggleSystemFloating: (() -> Unit)? = null,
    initialScale: Float = VIVO_DEFAULT_PREVIEW_SLOT_SCALE,
    initialOffsetYDp: Dp = 88.dp,
    listState: LazyListState? = null,
    phoneContent: @Composable BoxScope.(scale: Float) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val phoneBaseW = VIVO_BASE_SCREEN_W_DP + VIVO_FRAME_SIDE_DP * 2
    val phoneBaseH = (VIVO_VIEWPORT_H_DP.value * (VIVO_BASE_SCREEN_W_DP.value / VIVO_VIEWPORT_W_DP.value) +
        VIVO_FRAME_TOP_DP.value + VIVO_FRAME_CHIN_DP.value).dp

    val renderW = phoneBaseW * VIVO_BASE_RENDER_SCALE
    val renderH = phoneBaseH * VIVO_BASE_RENDER_SCALE
    val renderWPx = with(density) { renderW.toPx() }
    val renderHPx = with(density) { renderH.toPx() }
    val dockMarginXPx = with(density) { 10.dp.toPx() }
    val dockMarginYPx = with(density) { 8.dp.toPx() }
    val handleTopPx = with(density) { 26.dp.toPx() }
    val initialOffsetYPx = with(density) { initialOffsetYDp.toPx() }
    val dockThresholdPx = with(density) { (initialOffsetYDp + phoneBaseH * initialScale * 0.65f).toPx() }.coerceAtLeast(180f)

    val rawDockProgress by remember(listState, dockThresholdPx) {
        derivedStateOf {
            if (listState == null) 0f
            else {
                val raw = if (listState.firstVisibleItemIndex > 0) 1f
                else (listState.firstVisibleItemScrollOffset / dockThresholdPx).coerceIn(0f, 1f)
                // Smoothstep easing for natural acceleration into the top-left corner.
                raw * raw * (3f - 2f * raw)
            }
        }
    }

    var hasUserDragged by remember { mutableStateOf(false) }
    var userScale by remember { mutableFloatStateOf(initialScale) }
    var isPinching by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var userOffsetX by remember { mutableFloatStateOf(0f) }
    var userOffsetY by remember { mutableFloatStateOf(0f) }

    // Returning to the very top gently re-attaches the preview to its clean slot.
    LaunchedEffect(rawDockProgress) {
        if (hasUserDragged && !isDragging && !isPinching && rawDockProgress <= 0.01f) {
            hasUserDragged = false
        }
    }

    var showHint by remember(visible) { mutableStateOf(visible) }
    LaunchedEffect(visible) {
        if (visible) {
            showHint = true
            delay(4200L)
            showHint = false
        }
    }

    val smoothDock by animateFloatAsState(
        targetValue = if (hasUserDragged) 0f else rawDockProgress,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "vivo_dock_progress",
    )

    val targetScale = if (hasUserDragged) {
        userScale
    } else {
        lerpFloat(userScale, VIVO_DOCKED_TOP_LEFT_SCALE, smoothDock)
    }
    val smoothScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (isPinching) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "vivo_smooth_scale",
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxWPx = with(density) { maxWidth.toPx() }
        val maxHPx = with(density) { maxHeight.toPx() }

        val layerFactor = (smoothScale / VIVO_BASE_RENDER_SCALE).coerceIn(0.35f, 2.2f)
        val visualWPx = renderWPx * layerFactor
        val visualHPx = renderHPx * layerFactor

        val expandedX = ((maxWPx - renderWPx * (userScale / VIVO_BASE_RENDER_SCALE)) / 2f).coerceAtLeast(8f)
        val expandedY = initialOffsetYPx + handleTopPx
        val autoTargetX = lerpFloat(expandedX, dockMarginXPx, smoothDock)
        val autoTargetY = lerpFloat(expandedY, dockMarginYPx + with(density) { 12.dp.toPx() }, smoothDock)

        val desiredX = if (hasUserDragged) userOffsetX else autoTargetX
        val desiredY = if (hasUserDragged) userOffsetY else autoTargetY

        fun clampX(x: Float, wPx: Float = visualWPx): Float =
            x.coerceIn(-(wPx * 0.28f), (maxWPx - wPx * 0.42f).coerceAtLeast(dockMarginXPx))

        fun clampY(y: Float, hPx: Float = visualHPx): Float =
            y.coerceIn(dockMarginYPx, (maxHPx - hPx * 0.26f).coerceAtLeast(dockMarginYPx))

        val smoothX by animateFloatAsState(
            targetValue = clampX(desiredX),
            animationSpec = if (isDragging || isPinching) {
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
            } else {
                spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            },
            label = "vivo_smooth_x",
        )
        val smoothY by animateFloatAsState(
            targetValue = clampY(desiredY),
            animationSpec = if (isDragging || isPinching) {
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
            } else {
                spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            },
            label = "vivo_smooth_y",
        )

        val isDockedCompact = !hasUserDragged && smoothDock > 0.65f
        val closeSizePx = with(density) { 48.dp.toPx() }
        val handleW = with(density) { 64.dp.toPx() }

        // Restore pill when hidden
        AnimatedVisibility(
            visible = !visible,
            enter = fadeIn(tween(180)) + scaleIn(spring(stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(tween(120)) + scaleOut(),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            Surface(
                onClick = onRestore,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Default.OpenInFull, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                    Text(restoreLabel, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Main GPU-accelerated floating phone preview (anchored physically at top-left)
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Scaled phone container: single-finger events pass through to interactive screen;
                // two-finger pinch zooms smoothly anywhere on the frame.
                Box(
                    modifier = Modifier
                        .align(AbsoluteAlignment.TopLeft)
                        .graphicsLayer {
                            translationX = smoothX
                            translationY = smoothY
                            scaleX = layerFactor
                            scaleY = layerFactor
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                var zooming = false
                                do {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size >= 2) {
                                        if (!zooming) {
                                            zooming = true
                                            isPinching = true
                                            if (!hasUserDragged) {
                                                userOffsetX = smoothX
                                                userOffsetY = smoothY
                                                userScale = smoothScale
                                                hasUserDragged = true
                                            }
                                        }
                                        val zoom = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        if (zoom.isFinite() && abs(zoom - 1f) > 0.002f) {
                                            userScale = (userScale * zoom).coerceIn(VIVO_MIN_SCALE * 0.8f, VIVO_MAX_SCALE)
                                        }
                                        if (pan.x != 0f || pan.y != 0f) {
                                            userOffsetX = clampX(userOffsetX + pan.x)
                                            userOffsetY = clampY(userOffsetY + pan.y)
                                        }
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                } while (pressed.isNotEmpty())
                                if (zooming) isPinching = false
                            }
                        }
                        .semantics { contentDescription = "معاينة Vivo V25e التفاعلية — اسحب المقبض العلوي للتحريك واقرص بإصبعين للحجم" },
                ) {
                    phoneContent(VIVO_BASE_RENDER_SCALE)
                }

                // Sleek top drag-handle capsule bar outside GPU scale so touch targets stay 48dp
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
                        .pointerInput(maxWPx, maxHPx) {
                            detectDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    if (!hasUserDragged) {
                                        userOffsetX = smoothX
                                        userOffsetY = smoothY
                                        userScale = smoothScale
                                        hasUserDragged = true
                                    }
                                },
                                onDragEnd = { isDragging = false },
                                onDragCancel = { isDragging = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    userOffsetX = clampX(userOffsetX + dragAmount.x)
                                    userOffsetY = clampY(userOffsetY + dragAmount.y)
                                },
                            )
                        }
                        .semantics { contentDescription = "مقبض سحب المعاينة" },
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.68f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .then(
                                if (isDockedCompact && listState != null) {
                                    Modifier.clickable {
                                        scope.launch { listState.animateScrollToItem(0) }
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.88f)),
                            )
                        }
                    }
                }

                // Close button positioned crisply at the visual top-right corner of the scaled phone (48dp touch target)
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
                            color = Color(0xE61F1F23),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Compact "expand" pill while docked at top-left
                AnimatedVisibility(
                    visible = isDockedCompact && listState != null,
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
                        onClick = {
                            scope.launch { listState?.animateScrollToItem(0) }
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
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

                // Brief helper hint underneath expanded preview
                AnimatedVisibility(
                    visible = showHint && !isDockedCompact && !hasUserDragged,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(700)),
                    modifier = Modifier
                        .align(AbsoluteAlignment.TopLeft)
                        .absoluteOffset {
                            IntOffset(
                                x = (smoothX + visualWPx / 2f - with(density) { 92.dp.toPx() }).roundToInt()
                                    .coerceIn(8, (maxWPx - with(density) { 184.dp.toPx() }).roundToInt().coerceAtLeast(8)),
                                y = (smoothY + visualHPx + with(density) { 6.dp.toPx() }).roundToInt(),
                            )
                        },
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.78f),
                    ) {
                        Text(
                            text = "تفاعل داخل الشاشة • اقرص للحجم",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction
