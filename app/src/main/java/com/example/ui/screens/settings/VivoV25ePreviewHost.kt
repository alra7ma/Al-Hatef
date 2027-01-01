package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
private const val VIVO_BASE_RENDER_SCALE = 0.84f

@Composable
internal fun rememberVivoPreviewSlotHeightDp(previewScale: Float = VIVO_DEFAULT_PREVIEW_SLOT_SCALE): Dp =
    remember(previewScale) {
        val screenH = VIVO_VIEWPORT_H_DP.value * (VIVO_BASE_SCREEN_W_DP.value / VIVO_VIEWPORT_W_DP.value)
        // Reserves exact clearance for header gap + 30dp drag handle + phone frame + 48dp bottom clearance (resize grip & hint).
        ((screenH + VIVO_FRAME_TOP_DP.value + VIVO_FRAME_CHIN_DP.value) * previewScale + 78f).dp
    }

/**
 * Reusable in-app interactive Vivo V25e floating preview host.
 * - Opens cleanly below the measured settings header inside its reserved slot (zero overlap with content).
 * - Tracks vertical scroll 1:1 upward while shrinking smoothly so content below is never covered.
 * - Docks cleanly at the top edge once scrolled past the header so settings content scrolls underneath it.
 * - Uses critically-damped smooth springs for fluid expand/shrink and zero-lag snap() during active touch.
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
    val dockTopPx = with(density) { 6.dp.toPx() }
    val handleTopPx = with(density) { 30.dp.toPx() }
    val dockAnchorY = dockTopPx + handleTopPx
    val initialOffsetYPx = with(density) { initialOffsetYDp.toPx() }
    val phoneBaseWPx = with(density) { phoneBaseW.toPx() }.coerceAtLeast(1f)
    val phoneBaseHPx = with(density) { phoneBaseH.toPx() }.coerceAtLeast(1f)
    val largeScrollPx = initialOffsetYPx + phoneBaseHPx * VIVO_MAX_SCALE + with(density) { 240.dp.toPx() }

    val scrollOffsetPx by remember(listState, largeScrollPx) {
        derivedStateOf {
            when {
                listState == null -> 0f
                listState.firstVisibleItemIndex == 0 -> listState.firstVisibleItemScrollOffset.toFloat()
                else -> largeScrollPx
            }
        }
    }

    var hasUserDragged by remember { mutableStateOf(false) }
    var userScale by remember { mutableFloatStateOf(initialScale) }
    var isPinching by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var isResizing by remember { mutableStateOf(false) }
    var userOffsetX by remember { mutableFloatStateOf(0f) }
    var userScreenY by remember { mutableFloatStateOf(0f) }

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
            .coerceIn(0.42f, initialScale)
        val maxFitScale = ((maxWPx - with(density) { 32.dp.toPx() }) / phoneBaseWPx)
            .coerceIn(0.45f, VIVO_MAX_SCALE)
        val effectiveInitialScale = initialScale.coerceAtMost(maxFitScale)
        val dockFitScale = minOf(
            ((maxWPx * 0.43f) / phoneBaseWPx),
            ((maxHPx * 0.36f) / phoneBaseHPx),
            effectiveInitialScale * 0.66f,
        ).coerceIn(minScale, effectiveInitialScale)

        val expandedAnchorY = (initialOffsetYPx + handleTopPx).coerceAtLeast(dockAnchorY)
        val scrollTravelPx = (expandedAnchorY - dockAnchorY).coerceAtLeast(1f)
        val rawDockProgress = if (listState == null) 0f else (scrollOffsetPx / scrollTravelPx).coerceIn(0f, 1f)
        val easedDockProgress = FastOutSlowInEasing.transform(rawDockProgress)
        val isScrollDocked = !hasUserDragged && listState != null && rawDockProgress >= 0.99f

        // While scrolling down before docking, smoothly shrink toward dockFitScale so the bottom edge
        // lifts away faster than incoming content cards — keeping zero overlap the whole way up.
        val autoScale = effectiveInitialScale + (dockFitScale - effectiveInitialScale) * easedDockProgress
        val targetScale = if (hasUserDragged) {
            userScale.coerceIn(minScale, VIVO_MAX_SCALE)
        } else {
            autoScale
        }
        val smoothScale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = if (directManipulation) {
                snap()
            } else {
                spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow)
            },
            label = "vivo_smooth_scale",
        )

        val layerFactor = (smoothScale / VIVO_BASE_RENDER_SCALE).coerceIn(0.32f, 2.2f)
        val visualWPx = renderWPx * layerFactor
        val visualHPx = renderHPx * layerFactor

        fun clampX(x: Float, wPx: Float = visualWPx): Float =
            x.coerceIn(-(wPx * 0.28f), (maxWPx - wPx * 0.40f).coerceAtLeast(dockMarginXPx))

        fun clampScreenY(screenY: Float): Float {
            val minScreenY = dockAnchorY - with(density) { 4.dp.toPx() }
            val maxScreenY = (maxHPx - visualHPx * 0.24f).coerceAtLeast(dockAnchorY)
            return screenY.coerceIn(minScreenY, maxScreenY)
        }

        // Track scroll 1:1 with zero frame lag; clamp at dockAnchorY so the preview stays pinned at the top.
        val liveAutoY = (expandedAnchorY - scrollOffsetPx).coerceAtLeast(dockAnchorY)
        val centeredAutoX = ((maxWPx - visualWPx) / 2f).coerceAtLeast(dockMarginXPx)

        val moveSpec = if (directManipulation) {
            snap<Float>()
        } else {
            spring<Float>(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow)
        }
        val animatedUserX by animateFloatAsState(
            targetValue = clampX(if (hasUserDragged) userOffsetX else centeredAutoX),
            animationSpec = moveSpec,
            label = "vivo_user_x",
        )
        val animatedUserY by animateFloatAsState(
            targetValue = if (hasUserDragged) clampScreenY(userScreenY) else liveAutoY,
            animationSpec = moveSpec,
            label = "vivo_user_y",
        )
        val smoothX = if (hasUserDragged) animatedUserX else centeredAutoX
        val smoothY = if (hasUserDragged) animatedUserY else liveAutoY

        val dockBackdropAlpha by animateFloatAsState(
            targetValue = if (visible && isScrollDocked) 1f else 0f,
            animationSpec = tween(220),
            label = "vivo_dock_backdrop",
        )
        val bgColor = MaterialTheme.colorScheme.background
        val backdropHeightDp = with(density) { (smoothY + visualHPx + with(density) { 30.dp.toPx() }).toDp() }

        fun enterUserControl() {
            if (!hasUserDragged) {
                userOffsetX = smoothX
                userScreenY = smoothY
                userScale = smoothScale.coerceIn(minScale, VIVO_MAX_SCALE)
                hasUserDragged = true
            }
        }

        fun expandOrReset() {
            hasUserDragged = false
            userScale = effectiveInitialScale
            if (listState != null && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)) {
                scope.launch { listState.animateScrollToItem(0) }
            }
        }

        fun toggleQuickScale() {
            if (isScrollDocked) {
                expandOrReset()
            } else if (!hasUserDragged) {
                enterUserControl()
                val enlarged = (effectiveInitialScale * 1.12f).coerceAtMost(maxFitScale)
                userScale = if (abs(smoothScale - enlarged) < 0.05f) dockFitScale else enlarged
                userOffsetX = clampX((maxWPx - renderWPx * (userScale / VIVO_BASE_RENDER_SCALE)) / 2f)
            } else {
                expandOrReset()
            }
        }

        AnimatedVisibility(
            visible = !visible,
            enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium)),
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
                initialScale = 0.90f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow),
            ),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.88f),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                // Soft non-blocking top veil while docked so scrolling content clearly passes underneath.
                if (dockBackdropAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(backdropHeightDp.coerceAtLeast(80.dp))
                            .align(Alignment.TopCenter)
                            .graphicsLayer { alpha = dockBackdropAlpha }
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        bgColor.copy(alpha = 0.92f),
                                        bgColor.copy(alpha = 0.72f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                }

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
                                            enterUserControl()
                                        }
                                        val zoom = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        if (zoom.isFinite() && abs(zoom - 1f) > 0.002f) {
                                            val prevScale = userScale
                                            val nextScale = (prevScale * zoom).coerceIn(minScale, VIVO_MAX_SCALE)
                                            // Keep pinch centered around the phone midpoint for buttery smooth scaling.
                                            val prevW = renderWPx * (prevScale / VIVO_BASE_RENDER_SCALE)
                                            val nextW = renderWPx * (nextScale / VIVO_BASE_RENDER_SCALE)
                                            userScale = nextScale
                                            userOffsetX = clampX(userOffsetX + (prevW - nextW) * 0.5f + pan.x, nextW)
                                            userScreenY = clampScreenY(userScreenY + pan.y)
                                        } else if (pan.x != 0f || pan.y != 0f) {
                                            userOffsetX = clampX(userOffsetX + pan.x)
                                            userScreenY = clampScreenY(userScreenY + pan.y)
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
                                enterUserControl()
                            },
                            onDragDelta = { dx, dy ->
                                userOffsetX = clampX(userOffsetX + dx)
                                userScreenY = clampScreenY(userScreenY + dy)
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
                    isDockedCompact = isScrollDocked,
                    showExpandPill = isScrollDocked || (hasUserDragged && activeScaleBelowDefault(targetScale, effectiveInitialScale)),
                    showHint = showHint && !hasUserDragged && !isScrollDocked && rawDockProgress < 0.15f,
                    onDismiss = onDismiss,
                    onExpandOrReset = ::toggleQuickScale,
                    onDragStart = {
                        isDragging = true
                        enterUserControl()
                    },
                    onDragDelta = { dx, dy ->
                        userOffsetX = clampX(userOffsetX + dx)
                        userScreenY = clampScreenY(userScreenY + dy)
                    },
                    onDragEnd = { isDragging = false },
                    onResizeStart = {
                        isResizing = true
                        enterUserControl()
                    },
                    onResizeDelta = { dx, dy ->
                        val aspect = (renderWPx / renderHPx.coerceAtLeast(1f)).coerceIn(0.35f, 1f)
                        val delta = (dx * 0.65f + dy * 0.35f * aspect) / renderWPx.coerceAtLeast(1f)
                        userScale = (userScale + delta * VIVO_BASE_RENDER_SCALE).coerceIn(minScale, VIVO_MAX_SCALE)
                    },
                    onResizeEnd = { isResizing = false },
                )
            }
        }
    }
}

private fun activeScaleBelowDefault(activeScale: Float, defaultScale: Float): Boolean =
    activeScale < defaultScale * 0.94f
