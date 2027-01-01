package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.data.model.DEFAULT_INCALL_BTN_ORDER_CSV
import com.example.data.model.InCallActionKey
import com.example.data.model.parseInCallButtonOrder
import com.example.ui.components.AppCardShape
import com.example.ui.components.appCardBorder
import com.example.ui.components.appFilterChipColors
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceHigh

@Composable
internal fun AnswerStylePickerPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTryNow: () -> Unit,
) {
    var previewVisible by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val previewScale = VIVO_DEFAULT_PREVIEW_SLOT_SCALE
    val previewSlotHeightDp = rememberVivoPreviewSlotHeightDp(previewScale)
    val initialOffsetYDp = remember(headerHeightPx, density) {
        if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } + 8.dp else 88.dp
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.onSizeChanged { headerHeightPx = it.height }) {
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
                    AnimatedVisibility(visible = previewVisible) {
                        Spacer(modifier = Modifier.fillMaxWidth().height(previewSlotHeightDp))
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
                                .clickable { onUpdateSettings { it.copy(answerStyle = style, answerStyleConfirmed = true) } }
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
                        onClick = { previewVisible = !previewVisible },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(if (previewVisible) "إخفاء المعاينة" else "معاينة عائمة", fontWeight = FontWeight.Bold)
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
            initialScale = previewScale,
            initialOffsetYDp = initialOffsetYDp,
            listState = listState,
            onDismiss = { previewVisible = false },
            onRestore = { previewVisible = true },
            onSelectAnswerStyle = { style -> onUpdateSettings { it.copy(answerStyle = style, answerStyleConfirmed = true) } },
        )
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
                shape = AppCardShape,
                color = ObsidianBackground,
                border = appCardBorder(alpha = 0.3f),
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
                                        modifier = Modifier.size(48.dp).clip(CircleShape).background(ObsidianSurfaceHigh),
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
                        modifier = Modifier.size(54.dp).clip(CircleShape).background(CallMissedRed),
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
        Surface(shape = AppCardShape, color = settingsCardBg(), border = appCardBorder(alpha = 0.45f), tonalElevation = 0.dp, shadowElevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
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
        Surface(shape = AppCardShape, color = settingsCardBg(), border = appCardBorder(alpha = 0.45f), tonalElevation = 0.dp, shadowElevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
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
            val chipColors = appFilterChipColors()
            delays.forEach { (sec, label) ->
                val isSelected = delaySec == sec
                FilterChip(
                    selected = isSelected,
                    onClick = { delaySec = sec },
                    label = { Text(label, fontWeight = FontWeight.Bold) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = chipColors,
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
            Surface(shape = AppCardShape, color = settingsCardBg(), border = appCardBorder(alpha = 0.45f), tonalElevation = 0.dp, shadowElevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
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
