package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Standing app convention: "long press" (الضغط مطولا) is 3/4 of a second (750 ms). */
const val STANDARD_LONG_PRESS_MS: Long = 750L

/**
 * Handles both normal tap and a 750 ms (3/4 second) long press without accidentally firing
 * [onClick] after a long press triggers, while still letting parent scroll containers take over
 * when the finger moves beyond [touchSlop].
 */
@Composable
fun Modifier.tapOrLongPress750(
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
): Modifier {
    if (!enabled) return this
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    return this.pointerInput(enabled) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val touchSlop = viewConfiguration.touchSlop
            var longPressed = false
            var movedPastSlop = false
            var cancelled = false
            val job = scope.launch {
                delay(STANDARD_LONG_PRESS_MS)
                longPressed = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnLongPress()
            }
            try {
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: run {
                        cancelled = true
                        break
                    }
                    if (change.positionChange() != androidx.compose.ui.geometry.Offset.Zero &&
                        (change.position - down.position).getDistance() > touchSlop
                    ) {
                        movedPastSlop = true
                        break
                    }
                    if (change.isConsumed) {
                        cancelled = true
                        break
                    }
                    if (change.changedToUp() || !change.pressed) {
                        if (longPressed) {
                            change.consume()
                        }
                        break
                    }
                }
            } finally {
                job.cancel()
            }
            if (!longPressed && !movedPastSlop && !cancelled) {
                currentOnClick()
            }
        }
    }
}
