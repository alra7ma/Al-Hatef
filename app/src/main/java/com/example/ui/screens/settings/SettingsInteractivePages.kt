package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.data.model.DEFAULT_INCALL_BTN_ORDER_CSV
import com.example.data.model.InCallActionKey
import com.example.data.model.hasBuiltInReject
import com.example.data.model.parseInCallButtonOrder

@Composable
internal fun AnswerStylePickerPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTryNow: () -> Unit,
) {
    var previewVisible by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SettingsPageHeader(
                    title = "نمط الرد",
                    subtitle = "ينطبق سواء كان الهاتف مقفلاً أم لا.",
                    showBack = true,
                    onBack = onBack,
                    trailingAction = {
                        VivoSingleCallPreviewToggle(
                            previewVisible = previewVisible,
                            onToggle = { previewVisible = !previewVisible },
                        )
                    },
                )
            }
            item {
                // Live mini phone preview — only shows the extra fixed red end button when the style lacks a built-in reject control (SLIDE).
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .width(184.dp)
                            .height(282.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF9333EA), Color(0xFF6366F1)))
                            )
                            .border(3.dp, Color(0xFF4F46E5), RoundedCornerShape(28.dp))
                            .padding(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "9:41",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 9.sp,
                                    modifier = Modifier.align(Alignment.End),
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF0EA5E9)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("أح", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("أحمد محمد", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("مكالمة واردة", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (settings.answerShowRemindBtn) {
                                        Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.24f)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.AccessAlarm, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                    if (!settings.answerStyle.hasBuiltInReject()) {
                                        Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFEF4444)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.CallEnd, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                        }
                                    } else if (settings.answerShowSilenceBtn) {
                                        Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.24f)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeOff, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                    if (!settings.answerHideMsgBtn) {
                                        Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.24f)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.AutoMirrored.Filled.Message, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                                AnswerStyleMiniPreviewBar(settings)
                            }
                        }
                    }
                }
            }
            item {
                SettingsSectionHeader("اختر طريقة الرد (${AnswerStyle.entries.size} طريقة)")
                SettingsGroupedCard {
                    AnswerStyle.entries.forEachIndexed { idx, style ->
                        val selected = settings.answerStyle == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .background(if (selected) settingsAccent().copy(alpha = 0.08f) else Color.Transparent)
                                .clickable { onUpdateSettings { it.copy(answerStyle = style) } }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    style.labelAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) settingsAccent() else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(style.subtitleAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "مختار", tint = settingsAccent(), modifier = Modifier.size(22.dp))
                            }
                        }
                        if (idx < AnswerStyle.entries.lastIndex) SettingsRowDivider()
                    }
                }
            }
            item {
                AnswerStyleSpecificSettingsSection(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    Button(
                        onClick = { previewVisible = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("معاينة عائمة", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onTryNow,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("جرّبه الآن", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        VivoV25eCallFloatingPreviewHost(
            mode = VivoCallPreviewMode.INCOMING,
            settings = settings,
            visible = previewVisible,
            onDismiss = { previewVisible = false },
            onRestore = { previewVisible = true },
            onSelectAnswerStyle = { style -> onUpdateSettings { it.copy(answerStyle = style) } },
        )
    }
}

@Composable
private fun AnswerStyleMiniPreviewBar(settings: AppSettings) {
    val style = settings.answerStyle
    val gold = settings.answerGoldHandle
    val green = settings.answerGreenHandle
    val swap = settings.answerSwapButtons
    val huawei = settings.answerHuaweiStyle
    val showLabels = settings.answerShowLabels
    val handleColor = when {
        gold -> Color(0xFFF59E0B)
        green -> Color(0xFF10B981)
        else -> Color.White
    }
    val handleIconColor = if (gold || green) Color.White else Color(0xFF10B981)
    when (style) {
        AnswerStyle.BUTTONS, AnswerStyle.CIRCLE_BUTTONS -> {
            val sz = if (style == AnswerStyle.CIRCLE_BUTTONS) 40.dp else 32.dp
            val startIsAnswer = swap
            val startColor = if (startIsAnswer) Color(0xFF10B981) else Color(0xFFEF4444)
            val endColor = if (startIsAnswer) Color(0xFFEF4444) else Color(0xFF10B981)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    Modifier.size(sz).clip(CircleShape)
                        .background(if (huawei) Color.White.copy(alpha = 0.14f) else startColor)
                        .then(if (huawei) Modifier.border(2.dp, startColor, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (startIsAnswer) Icons.Default.Call else Icons.Default.CallEnd, null, tint = if (huawei) startColor else Color.White, modifier = Modifier.size(18.dp))
                }
                Box(
                    Modifier.size(sz).clip(CircleShape)
                        .background(if (huawei) Color.White.copy(alpha = 0.14f) else endColor)
                        .then(if (huawei) Modifier.border(2.dp, endColor, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (startIsAnswer) Icons.Default.CallEnd else Icons.Default.Call, null, tint = if (huawei) endColor else Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        AnswerStyle.BIG_BUTTONS -> {
            val corner = RoundedCornerShape((settings.answerButtonCornerDp / 2).coerceIn(6, 20).dp)
            val startIsAnswer = swap
            val startColor = if (startIsAnswer) Color(0xFF10B981) else Color(0xFFEF4444)
            val endColor = if (startIsAnswer) Color(0xFFEF4444) else Color(0xFF10B981)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier.weight(1f).height(if (settings.answerBarSize == "LARGE") 38.dp else 32.dp)
                        .clip(corner)
                        .background(if (huawei) Color.White.copy(alpha = 0.14f) else startColor)
                        .then(if (huawei) Modifier.border(2.dp, startColor, corner) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (showLabels) (if (startIsAnswer) "رد" else "رفض") else "•", color = if (huawei) startColor else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier.weight(1f).height(if (settings.answerBarSize == "LARGE") 38.dp else 32.dp)
                        .clip(corner)
                        .background(if (huawei) Color.White.copy(alpha = 0.14f) else endColor)
                        .then(if (huawei) Modifier.border(2.dp, endColor, corner) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (showLabels) (if (startIsAnswer) "رفض" else "رد") else "•", color = if (huawei) endColor else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        AnswerStyle.SWIPE_UP_DOWN -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (showLabels) Text("▲", color = Color(0xFF86EFAC), fontSize = 10.sp)
            Box(
                modifier = Modifier.width(34.dp).height(if (settings.answerLongerCircleDrag) 70.dp else 58.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(handleColor), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Call, null, tint = handleIconColor, modifier = Modifier.size(14.dp))
                }
            }
            if (showLabels) Text("▼", color = Color(0xFFFCA5A5), fontSize = 10.sp)
        }
        AnswerStyle.DUAL_SLIDERS, AnswerStyle.DUAL_TRACKS, AnswerStyle.CENTER_TRACKS -> {
            val h = if (style == AnswerStyle.DUAL_TRACKS) 19.dp else if (settings.answerBarSize == "LARGE") 28.dp else 24.dp
            val reverse = style == AnswerStyle.CENTER_TRACKS
            val answerBar: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF10B981).copy(alpha = 0.32f),
                    border = if (style != AnswerStyle.DUAL_SLIDERS) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.7f)) else null,
                    modifier = Modifier.fillMaxWidth().height(h),
                ) {
                    Box(Modifier.fillMaxSize().padding(horizontal = 3.dp), contentAlignment = Alignment.CenterStart) {
                        Box(Modifier.size(h - 6.dp).clip(CircleShape).background(Color(0xFF10B981)))
                        if (showLabels) Text(if (reverse) "رد ←" else "رد", color = Color.White, fontSize = 9.sp, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
            val rejectBar: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFEF4444).copy(alpha = 0.32f),
                    border = if (style != AnswerStyle.DUAL_SLIDERS) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.7f)) else null,
                    modifier = Modifier.fillMaxWidth().height(h),
                ) {
                    Box(Modifier.fillMaxSize().padding(horizontal = 3.dp), contentAlignment = if (reverse) Alignment.CenterEnd else Alignment.CenterStart) {
                        Box(Modifier.size(h - 6.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                        if (showLabels) Text(if (reverse) "→ رفض" else "رفض", color = Color.White, fontSize = 9.sp, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (swap) { rejectBar(); answerBar() } else { answerBar(); rejectBar() }
            }
        }
        AnswerStyle.CIRCLE_DRAG, AnswerStyle.SIDE_SWIPE, AnswerStyle.EMPTY_CIRCLE -> {
            val isEmpty = style == AnswerStyle.EMPTY_CIRCLE
            val isSide = style == AnswerStyle.SIDE_SWIPE
            val startIsAnswer = swap
            Row(
                modifier = Modifier.fillMaxWidth().height(38.dp).then(
                    if (isSide) Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.22f)).border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(50)).padding(horizontal = 6.dp) else Modifier,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(Modifier.size(22.dp).clip(CircleShape).background((if (startIsAnswer) Color(0xFF10B981) else Color(0xFFEF4444)).copy(alpha = 0.38f)), contentAlignment = Alignment.Center) {
                    Icon(if (startIsAnswer) Icons.Default.Call else Icons.Default.CallEnd, null, tint = if (startIsAnswer) Color(0xFF86EFAC) else Color(0xFFFCA5A5), modifier = Modifier.size(12.dp))
                }
                Box(
                    Modifier
                        .size(if (isSide) 26.dp else 32.dp)
                        .clip(CircleShape)
                        .background(if (isEmpty) Color.Transparent else handleColor)
                        .then(if (isEmpty) Modifier.border(2.dp, Color.White, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Call, null, tint = if (isEmpty) Color.White else handleIconColor, modifier = Modifier.size(15.dp))
                }
                Box(Modifier.size(22.dp).clip(CircleShape).background((if (startIsAnswer) Color(0xFFEF4444) else Color(0xFF10B981)).copy(alpha = 0.38f)), contentAlignment = Alignment.Center) {
                    Icon(if (startIsAnswer) Icons.Default.CallEnd else Icons.Default.Call, null, tint = if (startIsAnswer) Color(0xFFFCA5A5) else Color(0xFF86EFAC), modifier = Modifier.size(12.dp))
                }
            }
        }
        AnswerStyle.SLIDE -> Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.25f),
            modifier = Modifier.fillMaxWidth().height(if (settings.answerBarSize == "LARGE") 40.dp else 34.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(handleColor), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Call, null, tint = handleIconColor, modifier = Modifier.size(15.dp))
                }
                if (showLabels) Text("اسحب للرد", color = Color.White, fontSize = 10.sp)
                Spacer(Modifier.size(12.dp))
            }
        }
    }
}

@Composable
internal fun CallButtonOrderPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val order = remember(settings.inCallButtonOrderCsv) { parseInCallButtonOrder(settings.inCallButtonOrderCsv) }

    fun iconFor(key: InCallActionKey) = when (key) {
        InCallActionKey.MUTE -> Icons.Default.MicOff
        InCallActionKey.KEYPAD -> Icons.Default.Dialpad
        InCallActionKey.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
        InCallActionKey.ADD -> Icons.Default.AddIcCall
        InCallActionKey.HOLD -> Icons.Default.Pause
        InCallActionKey.CONTACTS -> Icons.Default.People
    }

    fun move(index: Int, delta: Int) {
        val target = index + delta
        if (target !in order.indices) return
        val m = order.toMutableList()
        val item = m.removeAt(index)
        m.add(target, item)
        onUpdateSettings { it.copy(inCallButtonOrderCsv = m.joinToString(",") { k -> k.name }) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SettingsPageHeader(title = "أزرار شاشة المكالمة", showBack = true, onBack = onBack) }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF18181B),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    order.chunked(3).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { key ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF3F3F46)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(iconFor(key), contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                    Text(key.labelAr, color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier.size(54.dp).clip(CircleShape).background(Color(0xFFEF4444)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
        item {
            Text(
                "يُستخدم عند تشغيل «إعادة ترتيب أزرار شاشة المكالمة».",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        item {
            SettingsGroupedCard {
                order.forEachIndexed { idx, key ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(iconFor(key), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        Text(key.labelAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { move(idx, -1) }, enabled = idx > 0) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "تحريك لأعلى", tint = if (idx > 0) SettingsBadgeColors.Indigo else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                        }
                        IconButton(onClick = { move(idx, 1) }, enabled = idx < order.lastIndex) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "تحريك لأسفل", tint = if (idx < order.lastIndex) SettingsBadgeColors.Indigo else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                        }
                    }
                    if (idx < order.lastIndex) SettingsRowDivider()
                }
            }
        }
        item {
            TextButton(
                onClick = { onUpdateSettings { it.copy(inCallButtonOrderCsv = DEFAULT_INCALL_BTN_ORDER_CSV) } },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("إعادة الترتيب الافتراضي", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
internal fun FakeCallPage(
    onBack: () -> Unit,
    onSchedule: (name: String, phone: String, delaySec: Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var delaySec by remember { mutableIntStateOf(30) }
    val delays = listOf(5 to "5 ث", 30 to "30 ث", 60 to "1 د", 180 to "3 د")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SettingsPageHeader(title = "مكالمة وهمية", subtitle = "جدولة مكالمة واردة وهمية كوسيلة خروج مهذبة", showBack = true, onBack = onBack)
        Surface(shape = RoundedCornerShape(22.dp), color = settingsCardBg(), tonalElevation = 1.dp, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            TextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("اسم المتصل") },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
        }
        Surface(shape = RoundedCornerShape(22.dp), color = settingsCardBg(), tonalElevation = 1.dp, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            TextField(
                value = phone,
                onValueChange = { phone = it },
                placeholder = { Text("رقم الهاتف (اختياري)") },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
        }
        Text("الرنين بعد", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            delays.forEach { (sec, label) ->
                val isSelected = delaySec == sec
                FilterChip(
                    selected = isSelected,
                    onClick = { delaySec = sec },
                    label = { Text(label, fontWeight = FontWeight.Bold) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = settingsAccent(),
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Button(
                onClick = { onSchedule(name.ifBlank { "مكالمة واردة" }, phone, delaySec) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = settingsAccent(), contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.height(50.dp).width(160.dp),
            ) {
                Text("جدولة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            "جدولة مكالمة واردة وهمية – مخرج مهذب من أي محادثة.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        )
    }
}

@Composable
internal fun QuickRejectRepliesPage(
    initialReplies: List<String>,
    onBack: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val defaults = listOf(
        "سأعاود الاتصال بك.",
        "أنا في اجتماع – سأراسلك لاحقاً.",
        "حسناً 👍",
    )
    var r1 by remember { mutableStateOf(initialReplies.getOrNull(0) ?: defaults[0]) }
    var r2 by remember { mutableStateOf(initialReplies.getOrNull(1) ?: defaults[1]) }
    var r3 by remember { mutableStateOf(initialReplies.getOrNull(2) ?: defaults[2]) }
    var loadedFromDb by remember { mutableStateOf(initialReplies.isNotEmpty()) }
    LaunchedEffect(initialReplies) {
        if (!loadedFromDb && initialReplies.isNotEmpty()) {
            r1 = initialReplies.getOrNull(0) ?: defaults[0]
            r2 = initialReplies.getOrNull(1) ?: defaults[1]
            r3 = initialReplies.getOrNull(2) ?: defaults[2]
            loadedFromDb = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SettingsPageHeader(
            title = "ردود الرفض السريعة",
            subtitle = "تظهر جاهزة عند رفض مكالمة واردة برسالة",
            showBack = true,
            onBack = onBack,
            trailingAction = {
                Button(
                    onClick = {
                        val cleaned = listOf(r1, r2, r3).map { it.trim() }.filter { it.isNotEmpty() }
                        onSave(cleaned.ifEmpty { defaults })
                        onBack()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = settingsAccent(), contentColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("حفظ", fontWeight = FontWeight.Bold)
                }
            },
        )
        listOf(r1 to { v: String -> r1 = v }, r2 to { v: String -> r2 = v }, r3 to { v: String -> r3 = v }).forEachIndexed { idx, (value, setter) ->
            Surface(shape = RoundedCornerShape(22.dp), color = settingsCardBg(), tonalElevation = 1.dp, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).background(settingsAccent().copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${idx + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = settingsAccent(),
                        )
                    }
                    TextField(
                        value = value,
                        onValueChange = setter,
                        placeholder = { Text("الرسالة ${idx + 1}") },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Text(
            "تظهر عند رفض مكالمة واردة برسالة.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}
