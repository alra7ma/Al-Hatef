package com.example.ui.screens.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.ui.components.callButtonIconFor
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import kotlin.math.roundToInt

@Composable
internal fun VivoV25eKeypadCallBar(
    settings: AppSettings,
    activeSim: Int,
    inputNotBlank: Boolean,
    interactive: Boolean,
    onPlaceCall: (Int) -> Unit,
) {
    if (settings.keypadDualSimCallButtons) {
        val slots = if (settings.simButtonsSwapped) listOf(2, 1) else listOf(1, 2)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            slots.forEach { slot ->
                val c = simColorFor(if (slot == 1) settings.sim1ColorHex else settings.sim2ColorHex, slot)
                val ic = simIconFor(if (slot == 1) settings.sim1IconName else settings.sim2IconName)
                val label = (if (slot == 1) settings.sim1Label else settings.sim2Label).ifBlank { "SIM $slot" }
                Surface(
                    onClick = { if (interactive) onPlaceCall(slot) },
                    shape = CircleShape,
                    color = c,
                    modifier = Modifier.weight(1f).height(settings.callButtonHeightDp.coerceIn(48, 84).dp),
                ) {
                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(ic, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(label.take(8), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                    }
                }
            }
        }
    } else {
        val btnBrush = when (activeSim) {
            1 -> simColorFor(settings.sim1ColorHex, 1).let { Brush.horizontalGradient(listOf(it, it.copy(alpha = 0.85f))) }
            2 -> simColorFor(settings.sim2ColorHex, 2).let { Brush.horizontalGradient(listOf(it, it.copy(alpha = 0.85f))) }
            else -> Brush.horizontalGradient(listOf(SalmonPrimary, SalmonDeep))
        }
        val btnH = settings.callButtonHeightDp.coerceIn(48, 84).dp
        if (settings.keypadCallButtonMode == "SWIPE") {
            var trackW by remember { mutableFloatStateOf(0f) }
            var dragX by remember { mutableFloatStateOf(0f) }
            var dragging by remember { mutableStateOf(false) }
            val smoothDragX by animateFloatAsState(
                targetValue = dragX,
                animationSpec = if (dragging) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                label = "keypad_swipe_knob",
            )
            // Enforce LTR coordinate space so drag deltas always match knob direction accurately.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(settings.callButtonWidthPercent.coerceIn(0.58f, 0.92f))
                        .height(btnH)
                        .clip(CircleShape)
                        .background(btnBrush)
                        .onSizeChanged { trackW = it.width.toFloat() },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.Center).padding(start = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("اسحب للاتصال", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.82f), modifier = Modifier.size(16.dp))
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(smoothDragX.roundToInt(), 0) }
                            .padding(horizontal = 4.dp)
                            .size(btnH - 8.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .then(
                                if (interactive) {
                                    Modifier.pointerInput(trackW) {
                                        detectHorizontalDragGestures(
                                            onDragStart = { dragging = true },
                                            onDragEnd = {
                                                dragging = false
                                                if (trackW > 0f && dragX > trackW * 0.42f) onPlaceCall(activeSim)
                                                dragX = 0f
                                            },
                                            onDragCancel = {
                                                dragging = false
                                                dragX = 0f
                                            },
                                            onHorizontalDrag = { _, delta ->
                                                val maxDrag = (trackW - btnH.toPx()).coerceAtLeast(0f)
                                                dragX = (dragX + delta).coerceIn(0f, maxDrag)
                                            },
                                        )
                                    }
                                } else Modifier,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(callButtonIconFor(settings.callButtonIcon), contentDescription = null, tint = SalmonDeep, modifier = Modifier.size(22.dp))
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth(settings.callButtonWidthPercent.coerceIn(0.32f, 0.90f))
                    .height(btnH)
                    .clip(CircleShape)
                    .background(btnBrush)
                    .then(if (interactive) Modifier.clickable { onPlaceCall(activeSim) } else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(callButtonIconFor(settings.callButtonIcon), contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    Text(if (inputNotBlank) "اتصال" else "آخر رقم", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
