package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.roundToInt

/**
 * Reusable container whose [header] smoothly collapses out of view when the nested
 * scrollable [content] is scrolled down, and reveals again on upward scroll—leaving
 * only [pinnedAfterHeader] (e.g., a search bar during active search) fixed at top.
 */
@Composable
fun CollapsingHeaderColumn(
    modifier: Modifier = Modifier,
    collapseEnabled: Boolean = true,
    header: @Composable () -> Unit,
    pinnedAfterHeader: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var headerHeightPx by remember { mutableFloatStateOf(0f) }
    var headerOffsetPx by remember { mutableFloatStateOf(0f) }
    val scrollConnection = remember(collapseEnabled) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!collapseEnabled) return Offset.Zero
                val maxCollapse = headerHeightPx
                if (maxCollapse <= 0f) return Offset.Zero
                val prev = headerOffsetPx
                val next = (prev + available.y).coerceIn(-maxCollapse, 0f)
                val delta = next - prev
                headerOffsetPx = next
                return if (available.y < 0f && delta != 0f) Offset(0f, delta) else Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!collapseEnabled) return Offset.Zero
                val maxCollapse = headerHeightPx
                if (maxCollapse <= 0f || available.y <= 0f) return Offset.Zero
                val prev = headerOffsetPx
                val next = (prev + available.y).coerceIn(-maxCollapse, 0f)
                val delta = next - prev
                headerOffsetPx = next
                return Offset(0f, delta)
            }
        }
    }
    Column(modifier = modifier.nestedScroll(scrollConnection)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val fullH = placeable.height
                    if (headerHeightPx != fullH.toFloat()) headerHeightPx = fullH.toFloat()
                    val offset = if (collapseEnabled) headerOffsetPx else 0f
                    val visibleH = (fullH + offset).roundToInt().coerceIn(0, fullH)
                    layout(placeable.width, visibleH) {
                        placeable.placeRelative(0, offset.roundToInt())
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { if (it.height > 0) headerHeightPx = it.height.toFloat() },
            ) {
                header()
            }
        }
        pinnedAfterHeader?.invoke()
        content()
    }
}
