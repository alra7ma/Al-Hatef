package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SpeedDialEntity
import com.example.data.model.AppSettings
import com.example.data.model.KeypadLettersMode
import com.example.data.model.KeypadStyle
import com.example.data.model.SimInfo
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal data class KeypadKey(
    val digit: Char,
    val lettersEn: String,
    val lettersAr: String,
)

// Requested Arabic T9 keypad distribution
internal val KEYPAD_ROWS = listOf(
    listOf(
        KeypadKey('1', "بريد", "بريد"),
        KeypadKey('2', "ABC", "ب ت ة ث"),
        KeypadKey('3', "DEF", "ا أ آ إ ء"),
    ),
    listOf(
        KeypadKey('4', "GHI", "س ش ص ض"),
        KeypadKey('5', "JKL", "د ذ ر ز"),
        KeypadKey('6', "MNO", "ج ح خ"),
    ),
    listOf(
        KeypadKey('7', "PQRS", "ن ه و ي"),
        KeypadKey('8', "TUV", "ف ق ك ل م"),
        KeypadKey('9', "WXYZ", "ط ظ ع غ"),
    ),
    listOf(
        KeypadKey('*', "", ""),
        KeypadKey('0', "+", "+"),
        KeypadKey('#', "", ""),
    ),
)

@Composable
internal fun KeypadClipboardBanner(
    allClips: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        onClick = {
            allClips.firstOrNull()?.let(onSelect)
            onDismiss()
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (allClips.size > 1) "تم اكتشاف ${allClips.size} أرقام في الحافظة" else "لصق الرقم من الحافظة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (allClips.size == 1) LtrPhoneText(allClips.first(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "إغلاق", modifier = Modifier.size(18.dp))
                }
            }
            if (allClips.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    items(allClips) { num ->
                        FilterChip(
                            selected = false,
                            onClick = { onSelect(num); onDismiss() },
                            label = { LtrPhoneText(num, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun KeypadSimSelectorRow(
    sims: List<SimInfo>,
    activeSim: Int,
    settings: AppSettings,
    onSelect: (Int) -> Unit,
) {
    if (sims.size < 2 && settings.defaultSim == 0) return
    val sim1Color = simColorFor(settings.sim1ColorHex, 1)
    val sim2Color = simColorFor(settings.sim2ColorHex, 2)
    val sim1Icon = simIconFor(settings.sim1IconName)
    val sim2Icon = simIconFor(settings.sim2IconName)

    val alignment = when (settings.simButtonsAlign) {
        "RIGHT" -> Arrangement.Start
        "LEFT" -> Arrangement.End
        else -> Arrangement.Center
    }
    val orderedSlots = if (settings.simButtonsSwapped) listOf(2, 1) else listOf(1, 2)

    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = alignment,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        orderedSlots.forEachIndexed { idx, slot ->
            if (idx > 0) Spacer(Modifier.width(10.dp))
            val color = if (slot == 1) sim1Color else sim2Color
            val icon = if (slot == 1) sim1Icon else sim2Icon
            val label = if (slot == 1) settings.sim1Label else settings.sim2Label
            FilterChip(
                selected = activeSim == slot,
                onClick = { onSelect(slot) },
                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = color) },
                label = { Text(label, color = if (activeSim == slot) color else MaterialTheme.colorScheme.onSurface) },
                modifier = Modifier.testTag("sim_btn_$slot"),
            )
        }
    }
}

@Composable
internal fun KeypadGridSection(
    settings: AppSettings,
    speedDial: List<SpeedDialEntity>,
    onAppend: (Char) -> Unit,
    onReplaceInput: (String) -> Unit,
    onCall: (String) -> Unit,
    onHashTwoSecLongPress: () -> Unit = {},
) {
    val speedPage1 = speedDial.filter { it.page == 1 }.associateBy { it.slot }
    val widthModifier = if (settings.oneHandedMode) Modifier.fillMaxWidth(0.84f) else Modifier.fillMaxWidth()
    val horizontalAlign = when {
        settings.oneHandedMode && settings.oneHandedRight -> Alignment.End
        settings.oneHandedMode && !settings.oneHandedRight -> Alignment.Start
        else -> Alignment.CenterHorizontally
    }
    val keyHeight = when {
        settings.elderlyMode -> (settings.keypadButtonHeightDp + 10).coerceIn(48, 100).dp
        settings.driverMode -> (settings.keypadButtonHeightDp + 14).coerceIn(48, 104).dp
        else -> settings.keypadButtonHeightDp.coerceIn(48, 96).dp
    }
    val rowGap = settings.keypadRowSpacingDp.coerceIn(4, 24).dp

    val keyCtx = LocalContext.current
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (horizontalAlign == Alignment.End) Alignment.CenterEnd else if (horizontalAlign == Alignment.Start) Alignment.CenterStart else Alignment.Center) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = widthModifier.widthIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(rowGap),
            ) {
                KEYPAD_ROWS.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { key ->
                            val sdSlot = if (key.digit in '1'..'9') speedPage1[key.digit - '0'] else null
                            DialKeyButton(
                                key = key,
                                style = settings.keypadStyle,
                                lettersMode = settings.keypadLettersMode,
                                digitSizeSp = if (settings.elderlyMode) settings.keypadDigitSizeSp + 4 else settings.keypadDigitSizeSp,
                                letterSizeSp = settings.keypadLetterSizeSp,
                                cornerRadiusDp = settings.keypadCornerRadiusDp,
                                hasSpeedDial = sdSlot != null,
                                speedLabel = sdSlot?.label.orEmpty(),
                                modifier = Modifier.weight(1f).height(keyHeight),
                                onClick = {
                                    if (settings.keypadForceVibrate || settings.keypadVibrate) {
                                        com.example.util.SystemSettingsHelper.vibrateWithStrength(keyCtx, settings.keypadVibrationStrength, settings.keypadForceVibrate)
                                    }
                                    onAppend(key.digit)
                                },
                                onLongClick = {
                                    when {
                                        key.digit == '0' -> onAppend('+')
                                        key.digit == '*' -> onAppend(',')
                                        sdSlot != null -> onCall(sdSlot.phoneNumber)
                                        key.digit == '1' -> {
                                            val vm = if (settings.defaultSim == 2 && settings.voicemailSim2.isNotBlank()) settings.voicemailSim2
                                            else settings.voicemailSim1.ifBlank { settings.voicemailSim2 }
                                            if (vm.isNotBlank()) onCall(vm)
                                        }
                                    }
                                },
                                onTwoSecHold = if (key.digit == '#' && settings.prayerModeOnHashLongPress) onHashTwoSecLongPress else null,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DialKeyButton(
    key: KeypadKey,
    style: KeypadStyle,
    lettersMode: KeypadLettersMode,
    digitSizeSp: Int,
    letterSizeSp: Int,
    cornerRadiusDp: Int,
    hasSpeedDial: Boolean,
    speedLabel: String,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTwoSecHold: (() -> Unit)? = null,
) {
    val shape = when (style) {
        KeypadStyle.CIRCLE -> RoundedCornerShape(cornerRadiusDp.coerceIn(10, 50).dp)
        KeypadStyle.ROUNDED -> RoundedCornerShape(cornerRadiusDp.coerceIn(8, 28).dp)
        KeypadStyle.MINIMAL -> RoundedCornerShape(14.dp)
    }
    val bgColor = when (style) {
        KeypadStyle.MINIMAL -> Color.Transparent
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val latestOnClick by rememberUpdatedState(onClick)
    val latestTwoSecHold by rememberUpdatedState(onTwoSecHold)

    val subText = when {
        hasSpeedDial -> speedLabel.take(6)
        key.digit == '0' -> "+"
        key.digit == '1' && lettersMode != KeypadLettersMode.NONE -> key.lettersAr
        lettersMode == KeypadLettersMode.NONE -> ""
        lettersMode == KeypadLettersMode.ARABIC -> key.lettersAr
        lettersMode == KeypadLettersMode.ENGLISH -> key.lettersEn
        lettersMode == KeypadLettersMode.BOTH -> when {
            key.lettersAr.isBlank() -> key.lettersEn
            key.lettersEn.isBlank() -> key.lettersAr
            else -> "${key.lettersEn} • ${key.lettersAr}"
        }
        else -> key.lettersAr
    }

    val gestureMod = if (onTwoSecHold != null) {
        modifier
            .clip(shape)
            .background(bgColor)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { latestOnClick() },
                    onPress = {
                        val holdJob = scope.launch {
                            delay(2000L)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestTwoSecHold?.invoke()
                        }
                        try {
                            awaitRelease()
                        } finally {
                            holdJob.cancel()
                        }
                    }
                )
            }
    } else {
        modifier
            .clip(shape)
            .background(bgColor)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    }

    Box(
        modifier = gestureMod.testTag("key_${key.digit}"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = key.digit.toString(),
                fontSize = digitSizeSp.coerceIn(18, 42).sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subText.isNotEmpty()) {
                Text(
                    text = subText,
                    fontSize = (if (lettersMode == KeypadLettersMode.BOTH) (letterSizeSp - 1).coerceAtLeast(7) else letterSizeSp).coerceIn(7, 15).sp,
                    maxLines = 1,
                    color = if (hasSpeedDial) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun KeypadCallActionButton(
    hasInput: Boolean,
    lastCallNumber: String,
    heightDp: Int = 60,
    widthPercent: Float = 0.50f,
    activeSim: Int = 0,
    settings: AppSettings = AppSettings(),
    onClick: () -> Unit,
) {
    val btnBrush = when (activeSim) {
        1 -> {
            val c = simColorFor(settings.sim1ColorHex, 1)
            Brush.horizontalGradient(listOf(c, c.copy(alpha = 0.85f)))
        }
        2 -> {
            val c = simColorFor(settings.sim2ColorHex, 2)
            Brush.horizontalGradient(listOf(c, c.copy(alpha = 0.85f)))
        }
        else -> Brush.horizontalGradient(listOf(SalmonPrimary, SalmonDeep))
    }
    val btnIcon = when (activeSim) {
        1 -> simIconFor(settings.sim1IconName)
        2 -> simIconFor(settings.sim2IconName)
        else -> Icons.Default.Call
    }
    if (settings.keypadCallButtonMode == "SWIPE") {
        val density = LocalDensity.current
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        var trackW by remember { mutableFloatStateOf(0f) }
        var dragX by remember { mutableFloatStateOf(0f) }
        val knobSize = (heightDp.coerceIn(48, 84) - 8).dp
        val maxDrag = (trackW - with(density) { (knobSize + 10.dp).toPx() }).coerceAtLeast(1f)
        Box(
            modifier = Modifier
                .fillMaxWidth(widthPercent.coerceIn(0.55f, 0.92f))
                .height(heightDp.coerceIn(48, 84).dp)
                .onSizeChanged { trackW = it.width.toFloat() }
                .clip(CircleShape)
                .background(btnBrush)
                .testTag("dial_call_button"),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = if (hasInput || lastCallNumber.isBlank()) "اسحب للاتصال" else "اسحب لآخر رقم",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center),
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .offset { IntOffset(dragX.roundToInt(), 0) }
                    .size(knobSize)
                    .pointerInput(maxDrag, isRtl) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragX >= maxDrag * 0.65f) onClick()
                                dragX = 0f
                            },
                            onDragCancel = { dragX = 0f },
                            onHorizontalDrag = { _, d ->
                                val delta = if (isRtl) -d else d
                                dragX = (dragX + delta).coerceIn(0f, maxDrag)
                            },
                        )
                    }
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(btnIcon, contentDescription = "اسحب للاتصال", tint = SalmonDeep, modifier = Modifier.size(24.dp))
            }
        }
        return
    }
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth(widthPercent.coerceIn(0.32f, 0.90f))
            .height(heightDp.coerceIn(48, 84).dp)
            .background(btnBrush, CircleShape)
            .testTag("dial_call_button"),
    ) {
        Icon(btnIcon, contentDescription = "اتصال", tint = Color.White, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (hasInput || lastCallNumber.isBlank()) "اتصال" else "آخر رقم",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun KeypadDualSimCallRow(
    hasInput: Boolean,
    lastCallNumber: String,
    heightDp: Int = 60,
    settings: AppSettings,
    onCallSim: (Int) -> Unit,
) {
    val slots = if (settings.simButtonsSwapped) listOf(2, 1) else listOf(1, 2)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        slots.forEach { slot ->
            val c = simColorFor(if (slot == 1) settings.sim1ColorHex else settings.sim2ColorHex, slot)
            val icon = simIconFor(if (slot == 1) settings.sim1IconName else settings.sim2IconName)
            val label = if (slot == 1) settings.sim1Label.ifBlank { "SIM 1" } else settings.sim2Label.ifBlank { "SIM 2" }
            Button(
                onClick = { onCallSim(slot) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = c),
                modifier = Modifier.weight(1f).height(heightDp.coerceIn(48, 84).dp),
            ) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (hasInput || lastCallNumber.isBlank()) label.take(8) else "آخر رقم", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}
