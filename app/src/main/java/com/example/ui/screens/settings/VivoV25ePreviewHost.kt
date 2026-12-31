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
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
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
import kotlin.math.roundToInt

/**
 * Reusable in-app draggable & pinch-to-zoom Vivo V25e floating preview host.
 * Automatically mounts when the user enters the matching settings page and unmounts on exit.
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
    initialScale: Float = VIVO_DEFAULT_IN_APP_SCALE,
    initialOffsetYDp: Dp = 0.dp,
    phoneContent: @Composable BoxScope.(scale: Float) -> Unit,
) {
    val density = LocalDensity.current
    val initialOffsetYPx = with(density) { initialOffsetYDp.toPx() }
    var targetScale by remember { mutableFloatStateOf(initialScale) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(initialOffsetYPx) }
    var hasUserDragged by remember { mutableStateOf(false) }
    LaunchedEffect(initialOffsetYPx) {
        if (!hasUserDragged) {
            offsetY = initialOffsetYPx
        }
    }
    var showHint by remember(visible) { mutableStateOf(visible) }
    LaunchedEffect(visible) {
        if (visible) {
            showHint = true
            delay(5000L)
            showHint = false
        }
    }
    val smoothScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "vivo_scale",
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxWPx = with(density) { maxWidth.toPx() }
        val maxHPx = with(density) { maxHeight.toPx() }
        val approxPhoneWPx = with(density) { ((VIVO_BASE_SCREEN_W_DP + VIVO_FRAME_SIDE_DP * 2) * targetScale).toPx() }
        val approxPhoneHPx = with(density) {
            ((VIVO_VIEWPORT_H_DP * (VIVO_BASE_SCREEN_W_DP.value / VIVO_VIEWPORT_W_DP.value) + VIVO_FRAME_TOP_DP + VIVO_FRAME_CHIN_DP) * targetScale).toPx()
        }

        fun clampOffsets(nx: Float, ny: Float): Pair<Float, Float> {
            val halfPadX = (maxWPx - approxPhoneWPx * 0.35f).coerceAtLeast(80f) / 2f
            val minY = -20f
            val maxY = (maxHPx - (approxPhoneHPx * 0.25f).coerceAtLeast(120f)).coerceAtLeast(40f)
            return nx.coerceIn(-halfPadX, halfPadX) to ny.coerceIn(minY, maxY)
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
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.82f, animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.82f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .absoluteOffset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .pointerInput(maxWPx, maxHPx) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (zoom != 1f) {
                                targetScale = (targetScale * zoom).coerceIn(VIVO_MIN_SCALE, VIVO_MAX_SCALE)
                            }
                            if (pan.x != 0f || pan.y != 0f) {
                                hasUserDragged = true
                                val (cx, cy) = clampOffsets(offsetX + pan.x, offsetY + pan.y)
                                offsetX = cx
                                offsetY = cy
                            }
                        }
                    }
                    .semantics { contentDescription = "معاينة Vivo V25e الحية — اسحب للتحريك واقرص بإصبعين للتحكم في الحجم" },
            ) {
                Box {
                    Box(modifier = Modifier.padding(top = 12.dp, end = 12.dp, start = 4.dp)) {
                        phoneContent(smoothScale)
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(48.dp)
                            .testTag("floating_preview_close_button")
                            .semantics { contentDescription = "إغلاق المعاينة" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xE61F1F23),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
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
                }

                AnimatedVisibility(
                    visible = showHint,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(900)),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.72f),
                    ) {
                        Text(
                            text = "اسحب للتحريك • اقرص بإصبعين للحجم",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
