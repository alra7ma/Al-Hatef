package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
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
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary

@Composable
private fun MiniPhoneFrame(
    label: String,
    screenColor: Color,
    scale: Float = 1f,
    showLabel: Boolean = true,
    content: @Composable () -> Unit,
) {
    val s = scale.coerceIn(0.5f, 1.7f)
    Column(
        modifier = if (showLabel) Modifier.fillMaxWidth() else Modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((6f * s).dp),
    ) {
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Box(
            modifier = Modifier
                .width((236f * s).dp)
                .clip(RoundedCornerShape((28f * s).dp))
                .border((3f * s).dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape((28f * s).dp))
                .background(screenColor)
                .padding(horizontal = (10f * s).dp, vertical = (10f * s).dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .width((46f * s).dp)
                        .height((5f * s).dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)),
                )
                Spacer(Modifier.height((8f * s).dp))
                content()
            }
        }
    }
}

@Composable
fun LiveKeypadPreview(
    settings: AppSettings,
    scale: Float = 1f,
    showLabel: Boolean = true,
) {
    val s = scale.coerceIn(0.5f, 1.7f)
    val keyHeight = ((settings.keypadButtonHeightDp * 0.44f).coerceIn(22f, 40f) * s).dp
    val rowGap = ((settings.keypadRowSpacingDp * 0.42f).coerceIn(2f, 10f) * s).dp
    val digitSp = ((settings.keypadDigitSizeSp * 0.48f).coerceIn(9f, 18f) * s).sp
    val letterSp = ((settings.keypadLetterSizeSp * 0.62f).coerceIn(5f, 9f) * s).sp
    val cornerDp = ((settings.keypadCornerRadiusDp * 0.55f).coerceIn(4f, 22f) * s).dp
    val keyShape = when (settings.keypadStyle) {
        KeypadStyle.MINIMAL -> RoundedCornerShape((8f * s).dp)
        else -> RoundedCornerShape(cornerDp)
    }
    val keyBg = if (settings.keypadStyle == KeypadStyle.MINIMAL) Color.Transparent
    else MaterialTheme.colorScheme.surfaceContainerHigh

    val simAlign = when (settings.simButtonsAlign) {
        "RIGHT" -> Arrangement.Start
        "LEFT" -> Arrangement.End
        else -> Arrangement.Center
    }
    val simOrder = if (settings.simButtonsSwapped) listOf(2, 1) else listOf(1, 2)

    MiniPhoneFrame(
        label = "معاينة حية للوحة الأرقام",
        screenColor = MaterialTheme.colorScheme.surface,
        scale = s,
        showLabel = showLabel,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = "01022360003",
                fontSize = ((settings.dialNumberSizeSp * 0.42f).coerceIn(10f, 19f) * s).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height((6f * s).dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = (6f * s).dp),
            horizontalArrangement = simAlign,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            simOrder.forEachIndexed { idx, slot ->
                if (idx > 0) Spacer(Modifier.width((6f * s).dp))
                val c = simColorFor(if (slot == 1) settings.sim1ColorHex else settings.sim2ColorHex, slot)
                val ic = simIconFor(if (slot == 1) settings.sim1IconName else settings.sim2IconName)
                Surface(shape = CircleShape, color = c.copy(alpha = 0.16f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = (6f * s).dp, vertical = (2f * s).dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((2f * s).dp),
                    ) {
                        Icon(ic, contentDescription = null, tint = c, modifier = Modifier.size((10f * s).dp))
                        Text(
                            if (slot == 1) settings.sim1Label.take(6) else settings.sim2Label.take(6),
                            fontSize = (7f * s).sp,
                            color = c,
                        )
                    }
                }
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(rowGap), modifier = Modifier.fillMaxWidth()) {
                KEYPAD_ROWS.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((5f * s).dp)) {
                        row.forEach { key ->
                            val sub = when {
                                key.digit == '0' -> "+"
                                settings.keypadLettersMode == KeypadLettersMode.NONE -> ""
                                settings.keypadLettersMode == KeypadLettersMode.ARABIC -> key.lettersAr
                                settings.keypadLettersMode == KeypadLettersMode.ENGLISH -> key.lettersEn
                                else -> if (key.lettersAr.isNotBlank()) key.lettersEn else ""
                            }
                            Box(
                                modifier = Modifier.weight(1f).height(keyHeight).clip(keyShape).background(keyBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(key.digit.toString(), fontSize = digitSp, fontWeight = FontWeight.SemiBold, lineHeight = digitSp)
                                    if (sub.isNotEmpty() && key.digit != '1') {
                                        Text(sub, fontSize = letterSp, maxLines = 1, lineHeight = letterSp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height((6f * s).dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(settings.callButtonWidthPercent.coerceIn(0.32f, 0.90f))
                .height(((settings.callButtonHeightDp * 0.42f).coerceIn(22f, 34f) * s).dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(SalmonPrimary, SalmonDeep))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size((13f * s).dp))
        }
    }
}

@Composable
fun LiveT9SearchPreview(
    settings: AppSettings,
    scale: Float = 1f,
    showLabel: Boolean = true,
) {
    val s = scale.coerceIn(0.5f, 1.7f)
    val corner = ((settings.cardCornerRadiusDp * 0.65f).coerceIn(6f, 18f) * s).dp
    MiniPhoneFrame(
        label = "معاينة البحث الذكي T9 (الأكثر اتصالاً أولاً)",
        screenColor = MaterialTheme.colorScheme.surface,
        scale = s,
        showLabel = showLabel,
    ) {
        Surface(
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = (8f * s).dp, vertical = (5f * s).dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("بحث T9:", fontSize = (8f * s).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text("5242 (س ا ر ة)", fontSize = (9f * s).sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(Modifier.height((6f * s).dp))
        val samples = listOf(
            Triple("سارة محمود", "01022360003", "18 مكالمة"),
            Triple("سارة أحمد", "01155443322", "4 مكالمات"),
        )
        samples.forEachIndexed { idx, (name, num, calls) ->
            Surface(
                shape = RoundedCornerShape(corner),
                color = if (idx == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().padding(vertical = (2f * s).dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = (8f * s).dp, vertical = (5f * s).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((6f * s).dp),
                ) {
                    Box(
                        modifier = Modifier.size(((settings.avatarSizeDp * 0.52f).coerceIn(18f, 30f) * s).dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(name.take(1), fontSize = (9f * s).sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, fontSize = (9f * s).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (settings.contactsShowNumber) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(num, fontSize = (7f * s).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Text(calls, fontSize = (7f * s).sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LiveInCallPreview(
    settings: AppSettings,
    scale: Float = 1f,
    showLabel: Boolean = true,
) {
    val s = scale.coerceIn(0.5f, 1.7f)
    val bgBrush = when (settings.inCallBgStyle) {
        "OCEAN_DARK" -> Brush.verticalGradient(listOf(Color(0xFF0A2438), Color(0xFF061522)))
        "EMERALD_DARK" -> Brush.verticalGradient(listOf(Color(0xFF0B2C24), Color(0xFF051814)))
        "ROYAL_DARK" -> Brush.verticalGradient(listOf(Color(0xFF282012), Color(0xFF120E08)))
        "AMOLED" -> Brush.verticalGradient(listOf(Color.Black, Color.Black))
        else -> Brush.verticalGradient(listOf(Color(0xFF2E1A18), Color(0xFF160B0A)))
    }
    val avatarSize = ((settings.inCallAvatarSizeDp * 0.48f).coerceIn(36f, 70f) * s).dp
    val nameSp = ((settings.inCallNameSizeSp * 0.42f).coerceIn(9f, 17f) * s).sp
    val numSp = ((settings.inCallNumberSizeSp * 0.50f).coerceIn(7f, 12f) * s).sp
    val btnSize = ((settings.inCallButtonSizeDp * 0.44f).coerceIn(22f, 34f) * s).dp
    val endSize = ((settings.inCallEndButtonSizeDp * 0.44f).coerceIn(26f, 40f) * s).dp

    MiniPhoneFrame(
        label = "معاينة حية لشاشة المكالمة",
        screenColor = Color(0xFF160B0A),
        scale = s,
        showLabel = showLabel,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape((18f * s).dp))
                .background(bgBrush)
                .padding(vertical = (12f * s).dp, horizontal = (8f * s).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((5f * s).dp),
        ) {
            if (settings.inCallShowCountryBadge) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f)) {
                    Text(
                        "مصر",
                        fontSize = (7f * s).sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = (8f * s).dp, vertical = (2f * s).dp),
                    )
                }
            }
            Box(
                modifier = Modifier.size(avatarSize).clip(CircleShape).background(SalmonPrimary.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(avatarSize * 0.55f))
            }
            Text(
                text = "الرحمة للألوميتال - أحمد قطب",
                fontSize = nameSp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = nameSp * 1.25f,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text("01022360003", fontSize = numSp, color = Color.White.copy(alpha = 0.8f))
            }
            if (settings.inCallShowTimer) {
                Text("00:42", fontSize = (8f * s).sp, color = Color.White.copy(alpha = 0.7f))
            }
            Spacer(Modifier.height((4f * s).dp))
            Row(horizontalArrangement = Arrangement.spacedBy((8f * s).dp), verticalAlignment = Alignment.CenterVertically) {
                listOfNotNull(
                    Icons.Default.MicOff,
                    Icons.AutoMirrored.Filled.VolumeUp,
                    if (settings.inCallShowNoteButton) Icons.Default.EditNote else null,
                    if (settings.inCallShowTorchButton) Icons.Default.FlashlightOn else null,
                ).forEach { ic ->
                    Box(
                        modifier = Modifier.size(btnSize).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(ic, contentDescription = null, tint = Color.White, modifier = Modifier.size(btnSize * 0.5f))
                    }
                }
            }
            Spacer(Modifier.height((6f * s).dp))
            Box(
                modifier = Modifier.size(endSize).clip(CircleShape).background(CallMissedRed),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(endSize * 0.5f))
            }
        }
    }
}
