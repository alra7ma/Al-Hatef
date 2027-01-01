package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

internal const val VIVO_DEFAULT_PREVIEW_SLOT_SCALE = 0.86f
internal const val VIVO_DOCKED_TOP_LEFT_SCALE = 0.78f
private const val VIVO_BASE_RENDER_SCALE = 0.84f

@Composable
internal fun rememberVivoPreviewSlotHeightDp(previewScale: Float = VIVO_DEFAULT_PREVIEW_SLOT_SCALE): Dp =
    remember(previewScale) {
        val screenH = VIVO_VIEWPORT_H_DP.value * (VIVO_BASE_SCREEN_W_DP.value / VIVO_VIEWPORT_W_DP.value)
        // Reserves exact space for 8dp top gap + 26dp drag handle + phone frame + 26dp bottom clearance (for resize grip).
        ((screenH + VIVO_FRAME_TOP_DP.value + VIVO_FRAME_CHIN_DP.value) * previewScale + 60f).dp
    }

/**
 * Reusable in-app interactive Vivo V25e floating preview host.
 * - Opens cleanly below the measured settings header without obscuring content.
 * - Smoothly glides and shrinks into the physical top-left corner (below the status bar) as the user scrolls.
 * - Instant zero-lag snap() during active drag/pinch/corner-resize; spring() settles gracefully on release.
 * - Supports one-hand corner resizing, two-finger pinch anywhere, and double-tap on the handle to expand/reset.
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
    // Parent Scaffold already applies statusBars insets, so dock tightly at top-left with an 8dp breathing margin.
    val dockTopPx = with(density) { 8.dp.toPx() }
    val handleTopPx = with(density) { 26.dp.toPx() }
    val initialOffsetYPx = with(density) { initialOffsetYDp.toPx() }
    val phoneBaseWPx = with(density) { phoneBaseW.toPx() }.coerceAtLeast(1f)
    val phoneBaseHPx = with(density) { phoneBaseH.toPx() }.coerceAtLeast(1f)
    val offscreenScrollPx = initialOffsetYPx + phoneBaseHPx * VIVO_MAX_SCALE + with(density) { 140.dp.toPx() }

    // Track LazyColumn scroll directly with zero lag so the preview stays inside its empty slot and never covers content.
    val scrollOffsetPx by remember(listState, offscreenScrollPx) {
        derivedStateOf {
            when {
                listState == null -> 0f
                listState.firstVisibleItemIndex == 0 -> listState.firstVisibleItemScrollOffset.toFloat()
                else -> offscreenScrollPx
            }
        }
    }

    var hasUserDragged by remember { mutableStateOf(false) }
    var userScale by remember { mutableFloatStateOf(initialScale) }
    var isPinching by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var isResizing by remember { mutableStateOf(false) }
    var userOffsetX by remember { mutableFloatStateOf(0f) }
    var userAnchorY by remember { mutableFloatStateOf(0f) }

    var showHint by remember(visible) { mutableStateOf(visible) }
    LaunchedEffect(visible) {
        if (visible) {
            showHint = true
            delay(4000L)
            showHint = false
        }
    }

    val directManipulation = isDragging || isPinching || isResizing

    BoxWithConstraints(modifier = modifier.fillMaxSize().clipToBounds()) {
        val maxWPx = with(density) { maxWidth.toPx() }
        val maxHPx = with(density) { maxHeight.toPx() }
        val minScale = computeQuarterAreaScale(maxWPx, maxHPx, phoneBaseWPx, phoneBaseHPx)
            .coerceIn(0.45f, initialScale)
        val maxFitScale = ((maxWPx - with(density) { 32.dp.toPx() }) / phoneBaseWPx)
            .coerceIn(0.45f, VIVO_MAX_SCALE)
        // Match the reserved empty slot height accurately so the preview never spills into content below.
        val effectiveInitialScale = initialScale.coerceAtMost(maxFitScale)
        val activeUserScale = if (hasUserDragged) {
            userScale.coerceIn(minScale, VIVO_MAX_SCALE)
        } else {
            effectiveInitialScale
        }
        val smoothScale by animateFloatAsState(
            targetValue = activeUserScale,
            animationSpec = if (directManipulation) snap() else spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
            label = "vivo_smooth_scale",
        )

        val layerFactor = (smoothScale / VIVO_BASE_RENDER_SCALE).coerceIn(0.35f, 2.2f)
        val visualWPx = renderWPx * layerFactor
        val visualHPx = renderHPx * layerFactor

        val expandedX = ((maxWPx - renderWPx * (activeUserScale / VIVO_BASE_RENDER_SCALE)) / 2f).coerceAtLeast(8f)
        val expandedAnchorY = initialOffsetYPx + handleTopPx

        fun clampX(x: Float, wPx: Float = visualWPx): Float =
            x.coerceIn(-(wPx * 0.28f), (maxWPx - wPx * 0.40f).coerceAtLeast(dockMarginXPx))

        fun clampDragAnchorY(anchorY: Float): Float {
            val minScreenY = dockTopPx - with(density) { 4.dp.toPx() }
            val maxScreenY = (maxHPx - visualHPx * 0.24f).coerceAtLeast(dockTopPx)
            return anchorY.coerceIn(minScreenY + scrollOffsetPx, maxScreenY + scrollOffsetPx)
        }

        val moveSpec = if (directManipulation) snap<Float>() else spring<Float>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
        val smoothX by animateFloatAsState(
            targetValue = clampX(if (hasUserDragged) userOffsetX else expandedX),
            animationSpec = moveSpec,
            label = "vivo_smooth_x",
        )
        val smoothAnchorY by animateFloatAsState(
            targetValue = if (hasUserDragged) userAnchorY else expandedAnchorY,
            animationSpec = moveSpec,
            label = "vivo_smooth_anchor_y",
        )
        // Subtract live scroll offset outside animateFloatAsState so vertical scroll tracking has zero frame lag.
        val smoothY = smoothAnchorY - scrollOffsetPx
        val isScrolledOffTop = smoothY + visualHPx < -with(density) { 36.dp.toPx() }

        fun expandOrReset() {
            hasUserDragged = false
            userScale = effectiveInitialScale
            if (listState != null && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)) {
                scope.launch { listState.animateScrollToItem(0) }
            }
        }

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
            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                if (!isScrolledOffTop) {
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
                            .pointerInput(minScale) {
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
                                                    userAnchorY = smoothAnchorY
                                                    userScale = smoothScale.coerceAtLeast(minScale)
                                                    hasUserDragged = true
                                                }
                                            }
                                            val zoom = event.calculateZoom()
                                            val pan = event.calculatePan()
                                            if (zoom.isFinite() && abs(zoom - 1f) > 0.002f) {
                                                userScale = (userScale * zoom).coerceIn(minScale, VIVO_MAX_SCALE)
                                            }
                                            if (pan.x != 0f || pan.y != 0f) {
                                                userOffsetX = clampX(userOffsetX + pan.x)
                                                userAnchorY = clampDragAnchorY(userAnchorY + pan.y)
                                            }
                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                        }
                                    } while (pressed.isNotEmpty())
                                    if (zooming) isPinching = false
                                }
                            }
                            .previewDragFromAnywhere(
                                useScreenCoordinates = false,
                                onDragStart = {
                                    isDragging = true
                                    if (!hasUserDragged) {
                                        userOffsetX = smoothX
                                        userAnchorY = smoothAnchorY
                                        userScale = smoothScale.coerceAtLeast(minScale)
                                        hasUserDragged = true
                                    }
                                },
                                onDragDelta = { dx, dy ->
                                    userOffsetX = clampX(userOffsetX + dx)
                                    userAnchorY = clampDragAnchorY(userAnchorY + dy)
                                },
                                onDragEnd = { isDragging = false },
                            )
                            .semantics { contentDescription = "معاينة Vivo V25e التفاعلية — اسحب من أي مكان للتحريك" },
                    ) {
                        phoneContent(VIVO_BASE_RENDER_SCALE)
                    }

                    VivoPreviewChromeOverlays(
                        smoothX = smoothX,
                        smoothY = smoothY,
                        visualWPx = visualWPx,
                        visualHPx = visualHPx,
                        maxWPx = maxWPx,
                        maxHPx = maxHPx,
                        isDockedCompact = false,
                        showExpandPill = hasUserDragged && activeUserScale < effectiveInitialScale * 0.94f,
                        showHint = showHint && !hasUserDragged,
                        onDismiss = onDismiss,
                        onExpandOrReset = ::expandOrReset,
                        onDragStart = {
                            isDragging = true
                            if (!hasUserDragged) {
                                userOffsetX = smoothX
                                userAnchorY = smoothAnchorY
                                userScale = smoothScale
                                hasUserDragged = true
                            }
                        },
                        onDragDelta = { dx, dy ->
                            userOffsetX = clampX(userOffsetX + dx)
                            userAnchorY = clampDragAnchorY(userAnchorY + dy)
                        },
                        onDragEnd = { isDragging = false },
                        onResizeStart = {
                            isResizing = true
                            if (!hasUserDragged) {
                                userOffsetX = smoothX
                                userAnchorY = smoothAnchorY
                                userScale = smoothScale
                                hasUserDragged = true
                            }
                        },
                        onResizeDelta = { dx, dy ->
                            val delta = (dx + dy * 0.5f) / renderWPx.coerceAtLeast(1f)
                            userScale = (userScale + delta * VIVO_BASE_RENDER_SCALE).coerceIn(minScale, VIVO_MAX_SCALE)
                        },
                        onResizeEnd = { isResizing = false },
                    )
                }
            }
        }
    }
}
