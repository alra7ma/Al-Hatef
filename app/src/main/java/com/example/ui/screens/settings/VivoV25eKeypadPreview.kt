package com.example.ui.screens.settings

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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CallReceived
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.KeypadLettersMode
import com.example.data.model.KeypadStyle
import com.example.system.FloatingPreviewData
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.screens.KEYPAD_ROWS
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay

private fun toEasternDigits(text: String): String {
    val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString(text.length) {
        for (ch in text) append(if (ch in '0'..'9') map[ch - '0'] else ch)
    }
}

@Composable
fun VivoV25eKeypadPreview(
    settings: AppSettings,
    scale: Float = 1f,
    interactive: Boolean = true,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier,
    viewportWidthDp: Dp = VIVO_VIEWPORT_W_DP,
    viewportHeightDp: Dp = VIVO_VIEWPORT_H_DP,
) {
    VivoV25ePhoneShell(
        scale = scale,
        showLabel = showLabel,
        labelText = "معاينة حية • Vivo V25e (20:9)",
        modifier = modifier,
        viewportWidthDp = viewportWidthDp,
        viewportHeightDp = viewportHeightDp,
    ) {
        VivoKeypadViewportContent(settings = settings, interactive = interactive)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VivoKeypadViewportContent(
    settings: AppSettings,
    interactive: Boolean,
    onSelectTab: ((Int) -> Unit)? = null,
    onStartCall: ((name: String?, number: String, simSlot: Int) -> Unit)? = null,
    onSimulateIncoming: (() -> Unit)? = null,
) {
    val realLogs by FloatingPreviewData.callLogs.collectAsStateWithLifecycle()
    val realContacts by FloatingPreviewData.contacts.collectAsStateWithLifecycle()
    val hasRealSample = remember(realLogs, realContacts) {
        realLogs.any { it.number.isNotBlank() } || realContacts.any { it.primaryNumber.isNotBlank() }
    }
    val sampleNum = remember(realLogs, realContacts) {
        FloatingPreviewData.pickCallerSample(realLogs, realContacts).second
    }
    var input by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var activeUssdCode by remember { mutableStateOf<String?>(null) }
    val activeSim = settings.defaultSim
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1600L)
            feedback = null
        }
    }

    val matches = remember(input, realContacts) {
        val q = input.trim()
        val digits = q.filter { it.isDigit() }
        if (q.length < 2) emptyList()
        else realContacts.filter { c ->
            ArabicPhoneUtils.matchesQuery(q, c.displayName, c.primaryNumber) ||
                (digits.length >= 2 && (ArabicPhoneUtils.toT9(c.displayName).contains(digits) || ArabicPhoneUtils.wordInitialsT9(c.displayName).contains(digits)))
        }.take(3)
    }

    fun placeCall(simSlot: Int) {
        val target = input.ifBlank { sampleNum }
        if (input.isBlank()) {
            input = target
            feedback = "تم تعبئة آخر رقم — اضغط للاتصال"
            return
        }
        if (target.startsWith("*") && target.endsWith("#")) {
            activeUssdCode = target
            return
        }
        val firstMatch = matches.firstOrNull { it.primaryNumber.endsWith(target.takeLast(8)) } ?: matches.firstOrNull()
        onStartCall?.invoke(firstMatch?.displayName, target, simSlot)
            ?: run { feedback = "جارٍ الاتصال بـ $target" }
    }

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
        KeypadStyle.CIRCLE -> RoundedCornerShape(settings.keypadCornerRadiusDp.coerceIn(10, 36).dp)
        KeypadStyle.ROUNDED -> RoundedCornerShape(settings.keypadCornerRadiusDp.coerceIn(8, 28).dp)
        KeypadStyle.MINIMAL -> RoundedCornerShape(14.dp)
    }
    val keyBg = if (settings.keypadStyle == KeypadStyle.MINIMAL) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            VivoV25eStatusBar(isDark = isDark)

            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalAlignment = horizontalAlign,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (onSimulateIncoming != null) {
                            Surface(
                                onClick = { if (interactive) onSimulateIncoming() },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Default.CallReceived, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                    Text("واردة", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        if (settings.prayerModeOnHashLongPress) {
                            Surface(
                                onClick = { if (interactive) feedback = "تم تجربة وضع الصلاة (معاينة)" },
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
                        }
                    }
                    if (settings.keypadShowUssdButton) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                .clickable(enabled = interactive) { input = "*100#" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.Tag, contentDescription = "رمز USSD", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (matches.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        matches.forEach { matched ->
                            Surface(
                                onClick = { if (interactive) onStartCall?.invoke(matched.displayName, matched.primaryNumber, activeSim) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PreviewContactAvatar(
                                        photoUri = matched.photoUri,
                                        label = matched.displayName.take(1),
                                        size = 28.dp,
                                        bgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        fontSize = 11.sp,
                                    )
                                    Text(matched.displayName, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(ArabicPhoneUtils.formatLtr(matched.primaryNumber), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                        }
                    }
                } else if (settings.keypadShowPasteButton && input.isEmpty() && hasRealSample) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        onClick = { if (interactive) input = sampleNum },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("لصق آخر رقم", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                Text(ArabicPhoneUtils.formatLtr(sampleNum), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .then(
                                    if (interactive && input.isNotEmpty() && settings.keypadShowCopyButton) {
                                        Modifier.clickable {
                                            clipboardManager.setText(AnnotatedString(input))
                                            feedback = "تم نسخ الرقم للحافظة"
                                        }
                                    } else Modifier,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (input.isNotEmpty() && settings.keypadShowCopyButton) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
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
                                        Modifier.combinedClickable(
                                            onClick = { input = input.dropLast(1) },
                                            onLongClick = { input = "" },
                                        )
                                    } else Modifier,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (input.isNotEmpty()) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "حذف", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    if (settings.keypadShowCarrierBadge && input.isNotEmpty()) {
                        val country = remember(input) { ArabicPhoneUtils.detectCountry(input)?.nameAr.orEmpty() }
                        val carrier = remember(input) { ArabicPhoneUtils.detectCarrierHint(input) }
                        val badgeText = listOf(country, carrier).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "مكالمة" }
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Text(badgeText, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                    }
                }

                val gridModifier = if (settings.oneHandedMode) Modifier.fillMaxWidth(0.84f) else Modifier.fillMaxWidth()
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = gridModifier, verticalArrangement = Arrangement.spacedBy(rowGap)) {
                        KEYPAD_ROWS.forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                            .then(
                                                if (interactive) {
                                                    Modifier.combinedClickable(
                                                        onClick = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            if (input.length < 18) input += key.digit
                                                        },
                                                        onLongClick = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            when (key.digit) {
                                                                '0' -> if (input.length < 18) input += '+'
                                                                '#' -> if (settings.prayerModeOnHashLongPress) feedback = "وضع الصلاة مفعّل (معاينة)"
                                                            }
                                                        },
                                                    )
                                                } else Modifier,
                                            ),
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

                VivoV25eKeypadCallBar(
                    settings = settings,
                    activeSim = activeSim,
                    inputNotBlank = input.isNotBlank(),
                    interactive = interactive,
                    onPlaceCall = { placeCall(it) },
                )
            }

            VivoV25eBottomNavBar(selectedTabIndex = 2, isDark = isDark, onSelectTab = onSelectTab)
        }

        if (activeUssdCode != null) {
            PreviewUssdDialogOverlay(
                code = activeUssdCode.orEmpty(),
                onDismiss = { activeUssdCode = null },
            )
        }
        if (feedback != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.9f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 86.dp),
            ) {
                Text(feedback.orEmpty(), color = MaterialTheme.colorScheme.inverseOnSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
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
    initialScale: Float = VIVO_DEFAULT_PREVIEW_SLOT_SCALE,
    initialOffsetYDp: Dp = 88.dp,
    listState: LazyListState? = null,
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
        initialScale = initialScale,
        initialOffsetYDp = initialOffsetYDp,
        listState = listState,
    ) { scale ->
        VivoV25eInteractivePhone(
            settings = settings,
            initialTab = 2,
            scale = scale,
            interactive = true,
            showLabel = false,
        )
    }
}
