package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.SimCard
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SpeedDialEntity
import com.example.data.model.AppSettings
import com.example.data.model.KeypadLettersMode
import com.example.data.model.KeypadStyle
import com.example.data.model.SimInfo
import com.example.ui.components.LtrPhoneText
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.ui.theme.SimOneColor
import com.example.ui.theme.SimTwoColor

internal data class KeypadKey(
    val digit: Char,
    val lettersEn: String,
    val lettersAr: String,
)

internal val KEYPAD_ROWS = listOf(
    listOf(
        KeypadKey('1', "بريد", "بريد"),
        KeypadKey('2', "ABC", "أ ب ت ث ة"),
        KeypadKey('3', "DEF", "ج ح خ د ذ"),
    ),
    listOf(
        KeypadKey('4', "GHI", "ر ز س ش"),
        KeypadKey('5', "JKL", "ص ض ط ظ"),
        KeypadKey('6', "MNO", "ع غ ف ق"),
    ),
    listOf(
        KeypadKey('7', "PQRS", "ك ل م ن"),
        KeypadKey('8', "TUV", "ه و ؤ"),
        KeypadKey('9', "WXYZ", "ي ى ئ"),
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
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (allClips.size > 1) "${allClips.size} أرقام منسوخة في الحافظة" else "رقم منسوخ في الحافظة",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (allClips.size == 1) {
                        LtrPhoneText(allClips[0], color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "إغلاق", modifier = Modifier.size(18.dp))
                }
            }
            if (allClips.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allClips, key = { it }) { clipNum ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                onSelect(clipNum)
                                onDismiss()
                            },
                            label = { LtrPhoneText(clipNum) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun KeypadDigitsGrid(
    keypadWidthModifier: Modifier,
    speedMap: Map<Int, SpeedDialEntity>,
    settings: AppSettings,
    onAppend: (Char) -> Unit,
    onCall: (String, Int) -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = keypadWidthModifier.widthIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(
                if (settings.compactDensity) (settings.keypadRowSpacingDp - 4).coerceAtLeast(4).dp else settings.keypadRowSpacingDp.dp
            ),
        ) {
            KEYPAD_ROWS.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    row.forEach { key ->
                        val sd = if (key.digit in '1'..'9') speedMap[key.digit.digitToInt()] else null
                        val keyShape = when (settings.keypadStyle) {
                            KeypadStyle.CIRCLE -> CircleShape
                            KeypadStyle.ROUNDED -> RoundedCornerShape(settings.keypadCornerRadiusDp.coerceIn(6, 48).dp)
                            KeypadStyle.MINIMAL -> RoundedCornerShape(12.dp)
                        }
                        val bg = when (settings.keypadStyle) {
                            KeypadStyle.MINIMAL -> Color.Transparent
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }
                        val baseH = settings.keypadButtonHeightDp.coerceIn(48, 96)
                        val btnH = when {
                            settings.elderlyMode -> (baseH + 8).coerceAtMost(96).dp
                            settings.compactDensity -> (baseH - 8).coerceAtLeast(48).dp
                            else -> baseH.dp
                        }
                        val digitSp = if (settings.elderlyMode) (settings.keypadDigitSizeSp + 4).coerceAtMost(40).sp else settings.keypadDigitSizeSp.coerceIn(18, 38).sp
                        val letterSp = settings.keypadLetterSizeSp.coerceIn(8, 16).sp
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                                .height(btnH)
                                .clip(keyShape)
                                .background(bg)
                                .combinedClickable(
                                    onClick = { onAppend(key.digit) },
                                    onLongClick = {
                                        when {
                                            key.digit == '0' -> onAppend('+')
                                            key.digit == '1' && settings.voicemailSim1.isNotBlank() -> onCall(settings.voicemailSim1, 1)
                                            sd != null -> onCall(sd.phoneNumber, settings.defaultSim)
                                        }
                                    },
                                )
                                .testTag("keypad_btn_${key.digit}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = key.digit.toString(),
                                    fontSize = digitSp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = digitSp,
                                )
                                if (sd != null) {
                                    Text(
                                        text = sd.label.take(7),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = letterSp,
                                        maxLines = 1,
                                    )
                                } else if (key.digit == '0') {
                                    if (settings.keypadLettersMode != KeypadLettersMode.NONE) {
                                        Text(
                                            text = "+",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = letterSp,
                                        )
                                    }
                                } else if (key.digit == '1') {
                                    if (settings.keypadLettersMode != KeypadLettersMode.NONE) {
                                        Text(
                                            text = "بريد",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = letterSp,
                                            maxLines = 1,
                                        )
                                    }
                                } else if (key.lettersAr.isNotEmpty() || key.lettersEn.isNotEmpty()) {
                                    when (settings.keypadLettersMode) {
                                        KeypadLettersMode.ARABIC -> Text(
                                            text = key.lettersAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = (letterSp.value - 0.5f).coerceAtLeast(8f).sp,
                                            maxLines = 1,
                                        )
                                        KeypadLettersMode.ENGLISH -> Text(
                                            text = key.lettersEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = letterSp,
                                            maxLines = 1,
                                        )
                                        KeypadLettersMode.BOTH -> {
                                            Text(
                                                text = key.lettersEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = (letterSp.value - 1f).coerceAtLeast(7.5f).sp,
                                                lineHeight = (letterSp.value + 1f).sp,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = key.lettersAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                                fontSize = (letterSp.value - 1.5f).coerceAtLeast(7f).sp,
                                                lineHeight = (letterSp.value + 1f).sp,
                                                maxLines = 1,
                                            )
                                        }
                                        KeypadLettersMode.NONE -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KeypadCallActionRow(
    keypadWidthModifier: Modifier,
    input: String,
    sims: List<SimInfo>,
    settings: AppSettings,
    onCall: (String, Int) -> Unit,
) {
    val callHeight = settings.callButtonHeightDp.coerceIn(48, 84).dp
    val callWidthFrac = settings.callButtonWidthPercent.coerceIn(0.32f, 0.92f)
    Row(
        modifier = keypadWidthModifier.widthIn(max = 420.dp).padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (sims.size >= 2) {
            Button(
                onClick = { onCall(input, 1) },
                modifier = Modifier.weight(1f).height(callHeight).padding(horizontal = 4.dp).testTag("call_sim1_button"),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SimOneColor),
            ) {
                Icon(Icons.Default.SimCard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(settings.sim1Label.take(10), fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { onCall(input, 2) },
                modifier = Modifier.weight(1f).height(callHeight).padding(horizontal = 4.dp).testTag("call_sim2_button"),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SimTwoColor),
            ) {
                Icon(Icons.Default.SimCard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(settings.sim2Label.take(10), fontWeight = FontWeight.Bold)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth(callWidthFrac)
                    .height(callHeight)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Brush.linearGradient(listOf(SalmonPrimary, SalmonDeep)))
                    .clickable { onCall(input, 1) }
                    .testTag("call_primary_button"),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Call, contentDescription = "اتصال", tint = Color.White, modifier = Modifier.size(26.dp))
                    Text("اتصال", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
