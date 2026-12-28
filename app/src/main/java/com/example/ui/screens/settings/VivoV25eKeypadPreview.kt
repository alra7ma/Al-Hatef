package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.KeypadLettersMode
import com.example.data.model.KeypadStyle
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.screens.KEYPAD_ROWS
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary

private fun toEasternDigits(text: String): String {
    val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString(text.length) {
        for (ch in text) {
            if (ch in '0'..'9') append(map[ch - '0']) else append(ch)
        }
    }
}

@Composable
fun VivoV25eKeypadPreview(
    settings: AppSettings,
    scale: Float = 1f,
    interactive: Boolean = true,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var previewInput by remember { mutableStateOf("01022360003") }
    var activeSim by remember(settings.defaultSim) { mutableStateOf(settings.defaultSim.takeIf { it in 1..2 } ?: 1) }

    VivoV25ePhoneShell(
        scale = scale,
        showLabel = showLabel,
        labelText = "معاينة حية • Vivo V25e (20:9)",
        modifier = modifier,
    ) {
        VivoKeypadViewportContent(
            settings = settings,
            input = previewInput,
            activeSim = activeSim,
            interactive = interactive,
            onSelectSim = { activeSim = it },
            onAppend = { ch -> if (previewInput.length < 18) previewInput += ch },
            onDelete = { if (previewInput.isNotEmpty()) previewInput = previewInput.dropLast(1) },
            onClear = { previewInput = "" },
            onPasteSample = { previewInput = "01122334455" },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VivoKeypadViewportContent(
    settings: AppSettings,
    input: String,
    activeSim: Int,
    interactive: Boolean,
    onSelectSim: (Int) -> Unit,
    onAppend: (Char) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onPasteSample: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val displayInput = if (settings.convertEasternDigits) toEasternDigits(input) else input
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
    val keyShape = when (settings.keypadStyle) {
        KeypadStyle.CIRCLE -> RoundedCornerShape(settings.keypadCornerRadiusDp.coerceIn(10, 50).dp)
        KeypadStyle.ROUNDED -> RoundedCornerShape(settings.keypadCornerRadiusDp.coerceIn(8, 28).dp)
        KeypadStyle.MINIMAL -> RoundedCornerShape(14.dp)
    }
    val keyBg = when (settings.keypadStyle) {
        KeypadStyle.MINIMAL -> Color.Transparent
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        VivoV25eStatusBar(isDark = isDark)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalAlignment = horizontalAlign,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (settings.prayerModeOnHashLongPress) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(13.dp))
                            Text("# للصلاة", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                if (settings.keypadShowUssdButton) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Tag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (settings.keypadShowPasteButton && input.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    onClick = { if (interactive) onPasteSample() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("لصق الرقم من الحافظة", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            Text("01122334455", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        if (input.isNotEmpty() && settings.keypadShowCopyButton) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        val baseSp = settings.dialNumberSizeSp.coerceIn(22, 46)
                        val effectiveSp = when {
                            input.length > 14 -> (baseSp - 12).coerceAtLeast(18)
                            input.length > 10 -> (baseSp - 6).coerceAtLeast(22)
                            settings.elderlyMode -> (baseSp + 4).coerceAtMost(48)
                            else -> baseSp
                        }
                        Text(
                            text = displayInput.ifEmpty { "أدخل الرقم" },
                            fontSize = effectiveSp.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (displayInput.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .then(
                                if (interactive && input.isNotEmpty()) {
                                    Modifier.combinedClickable(onClick = onDelete, onLongClick = onClear)
                                } else Modifier,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (input.isNotEmpty()) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                if (settings.keypadShowCarrierBadge && input.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "مصر • فودافون • 09:41",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (!settings.keypadDualSimCallButtons) {
                val simAlign = when (settings.simButtonsAlign) {
                    "RIGHT" -> Arrangement.Start
                    "LEFT" -> Arrangement.End
                    else -> Arrangement.Center
                }
                val simOrder = if (settings.simButtonsSwapped) listOf(2, 1) else listOf(1, 2)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = simAlign,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    simOrder.forEachIndexed { idx, slot ->
                        if (idx > 0) Spacer(Modifier.width(10.dp))
                        val c = simColorFor(if (slot == 1) settings.sim1ColorHex else settings.sim2ColorHex, slot)
                        val ic = simIconFor(if (slot == 1) settings.sim1IconName else settings.sim2IconName)
                        val label = (if (slot == 1) settings.sim1Label else settings.sim2Label).ifBlank { "SIM $slot" }
                        val sel = activeSim == slot
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (sel) c.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (sel) BorderStroke(1.2.dp, c) else null,
                            onClick = { if (interactive) onSelectSim(slot) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(ic, contentDescription = null, tint = c, modifier = Modifier.size(15.dp))
                                Text(label.take(10), fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) c else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            val gridModifier = if (settings.oneHandedMode) Modifier.fillMaxWidth(0.84f) else Modifier.fillMaxWidth()
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(modifier = gridModifier, verticalArrangement = Arrangement.spacedBy(rowGap)) {
                    KEYPAD_ROWS.forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { key ->
                                val sub = when {
                                    key.digit == '0' -> "+"
                                    key.digit == '1' && settings.keypadLettersMode != KeypadLettersMode.NONE -> key.lettersAr
                                    settings.keypadLettersMode == KeypadLettersMode.NONE -> ""
                                    settings.keypadLettersMode == KeypadLettersMode.ARABIC -> key.lettersAr
                                    settings.keypadLettersMode == KeypadLettersMode.ENGLISH -> key.lettersEn
                                    settings.keypadLettersMode == KeypadLettersMode.BOTH -> when {
                                        key.lettersAr.isBlank() -> key.lettersEn
                                        key.lettersEn.isBlank() -> key.lettersAr
                                        else -> "${key.lettersEn} • ${key.lettersAr}"
                                    }
                                    else -> key.lettersAr
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(keyHeight)
                                        .clip(keyShape)
                                        .background(keyBg)
                                        .then(if (interactive) Modifier.clickable { onAppend(key.digit) } else Modifier),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (settings.convertEasternDigits && key.digit in '0'..'9') toEasternDigits(key.digit.toString()) else key.digit.toString(),
                                            fontSize = (if (settings.elderlyMode) settings.keypadDigitSizeSp + 4 else settings.keypadDigitSizeSp).coerceIn(18, 42).sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (sub.isNotEmpty()) {
                                            Text(
                                                text = sub,
                                                fontSize = (if (settings.keypadLettersMode == KeypadLettersMode.BOTH) (settings.keypadLetterSizeSp - 1).coerceAtLeast(7) else settings.keypadLetterSizeSp).coerceIn(7, 15).sp,
                                                maxLines = 1,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (settings.keypadDualSimCallButtons) {
                val slots = if (settings.simButtonsSwapped) listOf(2, 1) else listOf(1, 2)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    slots.forEach { slot ->
                        val c = simColorFor(if (slot == 1) settings.sim1ColorHex else settings.sim2ColorHex, slot)
                        val ic = simIconFor(if (slot == 1) settings.sim1IconName else settings.sim2IconName)
                        val label = (if (slot == 1) settings.sim1Label else settings.sim2Label).ifBlank { "SIM $slot" }
                        Surface(
                            shape = CircleShape,
                            color = c,
                            modifier = Modifier.weight(1f).height(settings.callButtonHeightDp.coerceIn(48, 84).dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(settings.callButtonWidthPercent.coerceIn(0.55f, 0.92f))
                            .height(btnH)
                            .clip(CircleShape)
                            .background(btnBrush),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = "اسحب للاتصال",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(btnH - 8.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = SalmonDeep, modifier = Modifier.size(22.dp))
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(settings.callButtonWidthPercent.coerceIn(0.32f, 0.90f))
                            .height(btnH)
                            .clip(CircleShape)
                            .background(btnBrush)
                            .then(if (interactive && input.isEmpty()) Modifier.clickable { onPasteSample() } else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                            Text(if (input.isNotBlank()) "اتصال" else "آخر رقم", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        VivoV25eBottomNavBar(selectedTabIndex = 2, isDark = isDark)
    }
}

@Composable
internal fun VivoV25eFloatingPreviewHost(
    settings: AppSettings,
    visible: Boolean,
    hasOverlayPerm: Boolean,
    isSystemFloatingShowing: Boolean,
    onToggleSystemFloating: () -> Unit,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VivoV25eDraggablePreviewHost(
        visible = visible,
        onDismiss = onDismiss,
        onRestore = onRestore,
        modifier = modifier,
        restoreLabel = "معاينة Vivo V25e",
        hasOverlayPerm = hasOverlayPerm,
        isSystemFloatingShowing = isSystemFloatingShowing,
        onToggleSystemFloating = onToggleSystemFloating,
    ) { scale ->
        VivoV25eKeypadPreview(
            settings = settings,
            scale = scale,
            interactive = true,
            showLabel = false,
        )
    }
}
