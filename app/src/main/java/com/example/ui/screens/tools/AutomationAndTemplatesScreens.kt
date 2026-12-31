package com.example.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.local.UssdCodeEntity
import com.example.data.model.AppSettings
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.AppCardShape
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.appCardBorder
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallIncomingGreen
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay

@Composable
fun AutomationScreen(
    rules: List<AutomationRuleEntity>,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onAddRule: (title: String, triggerType: String, triggerValue: String, actionType: String, actionValue: String) -> Unit,
    onToggleRule: (AutomationRuleEntity) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var triggerVal by remember { mutableStateOf("23:00-07:00") }
    var actionVal by remember { mutableStateOf("كتم الرنين تلقائياً") }
    var useTimeWindow by remember { mutableStateOf(true) }
    var timeRangeError by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val quietRemainingMs = (settings.focusQuietUntilMillis - nowMillis).coerceAtLeast(0L)
    val quietActive = quietRemainingMs > 0L
    val quietLabel = if (quietRemainingMs < 60_000L) "أقل من دقيقة" else "${(quietRemainingMs + 59_999L) / 60_000L} دقيقة"
    val cal = remember(nowMillis / 30_000L) {
        java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val curHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
    val curMin = cal.get(java.util.Calendar.MINUTE)

    ToolsSubScreenScaffold(title = "الأتمتة والقواعد الذكية", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Nightlight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("وضع الهدوء / الصلاة السريع", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        if (quietActive) {
                            Text("مفعّل — متبقٍ تقريباً $quietLabel (يكتم الرنين تلقائياً لغير المستثنين)", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onUpdateSettings { it.copy(focusQuietUntilMillis = 0L) } }) {
                                Text("إيقاف وضع الهدوء الآن")
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(20, 30, 60, 120), key = { it }) { mins ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            val until = System.currentTimeMillis() + mins * 60_000L
                                            nowMillis = System.currentTimeMillis()
                                            onUpdateSettings { it.copy(focusQuietUntilMillis = until) }
                                        },
                                        label = { Text("$mins د") },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ساعات العمل (كتم الرنين خارجها تلقائياً)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("تفعيل ساعات العمل (${settings.businessStartHour}:00 - ${settings.businessEndHour}:00)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(checked = settings.businessHoursEnabled, onCheckedChange = { v -> onUpdateSettings { it.copy(businessHoursEnabled = v) } })
                        }
                        if (settings.businessHoursEnabled) {
                            Text("بداية الدوام:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(7, 8, 9, 10, 11, 12), key = { it }) { h ->
                                    FilterChip(selected = settings.businessStartHour == h, onClick = { onUpdateSettings { it.copy(businessStartHour = h) } }, label = { Text("$h:00") })
                                }
                            }
                            Text("نهاية الدوام:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(15, 16, 17, 18, 20, 22), key = { it }) { h ->
                                    FilterChip(selected = settings.businessEndHour == h, onClick = { onUpdateSettings { it.copy(businessEndHour = h) } }, label = { Text("$h:00") })
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إنشاء قاعدة جديدة (إذا ← نفّذ)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { FilterChip(selected = useTimeWindow, onClick = { useTimeWindow = true }, label = { Text("جدول زمني فعلي (كتم)") }) }
                            item { FilterChip(selected = !useTimeWindow, onClick = { useTimeWindow = false }, label = { Text("قاعدة مخصصة") }) }
                        }
                        if (useTimeWindow) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("23:00-07:00" to "النوم", "12:00-13:00" to "الظهر", "15:00-16:00" to "قيلولة", "21:00-23:00" to "العائلة"), key = { it.first }) { (range, lbl) ->
                                    FilterChip(selected = triggerVal == range, onClick = { triggerVal = range; if (title.isBlank()) title = "هدوء $lbl" }, label = { Text("$lbl $range") })
                                }
                            }
                        }
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم القاعدة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = triggerVal,
                            onValueChange = { triggerVal = it; timeRangeError = false },
                            label = { Text(if (useTimeWindow) "الفترة (HH:mm-HH:mm)" else "الشرط") },
                            isError = useTimeWindow && timeRangeError,
                            supportingText = if (useTimeWindow && timeRangeError) {
                                { Text("صيغة غير صالحة — استخدم مثال: 23:00-07:00") }
                            } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(value = actionVal, onValueChange = { actionVal = it }, label = { Text("الإجراء") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            enabled = title.isNotBlank() && (!useTimeWindow || triggerVal.isNotBlank()),
                            onClick = {
                                if (useTimeWindow && !ArabicPhoneUtils.isValidTimeRange(triggerVal)) {
                                    timeRangeError = true
                                    return@Button
                                }
                                onAddRule(title, if (useTimeWindow) "TIME_WINDOW" else "CUSTOM", triggerVal.trim(), if (useTimeWindow) "SILENCE" else "CUSTOM", actionVal)
                                title = ""
                                timeRangeError = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة القاعدة")
                        }
                    }
                }
            }

            item { SectionHeaderRow("قواعدك النشطة (${rules.count { it.isEnabled }} / ${rules.size})") }
            if (rules.isEmpty()) {
                item {
                    Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Text(
                            "لا توجد قواعد أتمتة مضافة بعد. أضف جدولاً زمنياً بالأعلى لكتم المكالمات تلقائياً في أوقات الراحة أو العمل.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(rules, key = { it.id }) { rule ->
                    val isTimeRule = (rule.triggerType == "TIME_WINDOW" || rule.triggerType == "TIME_RANGE") &&
                        rule.actionType.startsWith("SILENCE")
                    val isActiveNow = rule.isEnabled && isTimeRule &&
                        ArabicPhoneUtils.isCurrentTimeInRange(rule.triggerValue, curHour, curMin)
                    Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 0.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(rule.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    if (isActiveNow) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = CallIncomingGreen.copy(alpha = 0.16f)) {
                                            Text("نشطة الآن", style = MaterialTheme.typography.labelSmall, color = CallIncomingGreen, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Text("إذا: ${rule.triggerValue} ← ${rule.actionValue}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Switch(checked = rule.isEnabled, onCheckedChange = { onToggleRule(rule) })
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TemplatesAndUssdScreen(
    replies: List<QuickReplyEntity>,
    ussdCodes: List<UssdCodeEntity>,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onAddReply: (String, String, String) -> Unit,
    onDeleteReply: (Long) -> Unit,
    onAddUssd: (String, String, String) -> Unit,
    onDeleteUssd: (Long) -> Unit,
    onDialUssd: (String) -> Unit,
    onShareTemplate: (String) -> Unit,
    onCopyTemplate: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = quick replies, 1 = USSD
    var search by remember { mutableStateOf("") }
    var qrTitle by remember { mutableStateOf("") }
    var qrBody by remember { mutableStateOf("") }
    var ussdTitle by remember { mutableStateOf("") }
    var ussdCode by remember { mutableStateOf("") }
    var ussdCarrier by remember { mutableStateOf("") }
    var vm1 by remember(settings.voicemailSim1) { mutableStateOf(settings.voicemailSim1) }
    var vm2 by remember(settings.voicemailSim2) { mutableStateOf(settings.voicemailSim2) }

    val existingUssdSet = remember(ussdCodes) { ussdCodes.mapTo(hashSetOf()) { it.code.trim() } }
    val filteredReplies = remember(replies, search) {
        val norm = ArabicPhoneUtils.normalizeArabicText(search)
        if (norm.isBlank()) replies else replies.filter {
            ArabicPhoneUtils.normalizeArabicText(it.title).contains(norm) ||
                ArabicPhoneUtils.normalizeArabicText(it.body).contains(norm)
        }
    }
    val filteredUssd = remember(ussdCodes, search) {
        val norm = ArabicPhoneUtils.normalizeArabicText(search)
        if (norm.isBlank()) ussdCodes else ussdCodes.filter {
            ArabicPhoneUtils.normalizeArabicText(it.title).contains(norm) ||
                ArabicPhoneUtils.normalizeArabicText(it.carrier).contains(norm) ||
                it.code.contains(search)
        }
    }

    ToolsSubScreenScaffold(title = "الرسائل السريعة و USSD", onBack = onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = mode == 0, onClick = { mode = 0; search = "" }, label = { Text("قوالب الرد (${replies.size})") }) }
                item { FilterChip(selected = mode == 1, onClick = { mode = 1; search = "" }, label = { Text("رموز USSD (${ussdCodes.size})") }) }
            }

            if (mode == 0) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    item {
                        Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("أضف قالب رد سريع (يدعم {name})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = qrTitle, onValueChange = { qrTitle = it }, label = { Text("عنوان مختصر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = qrBody, onValueChange = { qrBody = it }, label = { Text("نص الرسالة") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    enabled = qrTitle.isNotBlank() && qrBody.isNotBlank(),
                                    onClick = {
                                        onAddReply(qrTitle.trim(), qrBody.trim(), "عام")
                                        qrTitle = ""
                                        qrBody = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text("حفظ القالب") }
                            }
                        }
                    }
                    if (replies.size > 4) {
                        item {
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                placeholder = { Text("ابحث في القوالب...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (filteredReplies.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Text("لا توجد قوالب مطابقة حالياً.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(filteredReplies, key = { it.id }) { qr ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 0.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(qr.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(qr.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onCopyTemplate(qr.body) }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ القالب", modifier = Modifier.size(19.dp))
                                        }
                                        IconButton(onClick = { onShareTemplate(qr.body) }) {
                                            Icon(Icons.Outlined.Sms, contentDescription = "إرسال", modifier = Modifier.size(19.dp))
                                        }
                                        IconButton(onClick = { onDeleteReply(qr.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    item {
                        Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("أرقام البريد الصوتي للشريحتين", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = vm1, onValueChange = { vm1 = it }, label = { Text("بريد SIM 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = vm2, onValueChange = { vm2 = it }, label = { Text("بريد SIM 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(onClick = { onUpdateSettings { it.copy(voicemailSim1 = vm1, voicemailSim2 = vm2) } }, modifier = Modifier.fillMaxWidth()) {
                                    Text("حفظ أرقام البريد الصوتي")
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("أضف رموز شبكتك بضغطة واحدة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(
                                        listOf(
                                            Triple("فودافون رصيد", "*868*1#", "Vodafone EG"),
                                            Triple("أورنج رصيد", "#100*3#", "Orange EG"),
                                            Triple("اتصالات رصيد", "*555#", "e& EG"),
                                            Triple("WE رصيد", "*322#", "WE EG"),
                                            Triple("STC رصيد", "*166#", "STC SA"),
                                            Triple("موبايلي رصيد", "*1411#", "Mobily SA"),
                                            Triple("زين رصيد", "*142#", "Zain SA"),
                                        ),
                                        key = { it.second },
                                    ) { (t, c, car) ->
                                        val added = c in existingUssdSet
                                        FilterChip(
                                            selected = added,
                                            onClick = { if (!added) onAddUssd(t, c, car) },
                                            leadingIcon = if (added) {
                                                { Icon(Icons.Default.Check, contentDescription = "مضاف", modifier = Modifier.size(16.dp)) }
                                            } else null,
                                            label = { Text(if (added) t else "+ $t") },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إضافة رمز USSD جديد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = ussdTitle, onValueChange = { ussdTitle = it }, label = { Text("الاسم (مثال: باقة الإنترنت)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = ussdCode, onValueChange = { ussdCode = it }, label = { Text("الرمز (مثال: *880#)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = ussdCarrier, onValueChange = { ussdCarrier = it }, label = { Text("الشركة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    enabled = ussdTitle.isNotBlank() && ussdCode.isNotBlank(),
                                    onClick = {
                                        onAddUssd(ussdTitle.trim(), ussdCode.trim(), ussdCarrier.trim())
                                        ussdTitle = ""
                                        ussdCode = ""
                                        ussdCarrier = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text("إضافة الرمز") }
                            }
                        }
                    }
                    if (ussdCodes.size > 4) {
                        item {
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                placeholder = { Text("ابحث في رموز USSD...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (filteredUssd.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Text("لا توجد رموز USSD محفوظة حالياً.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(filteredUssd, key = { it.id }) { u ->
                            Card(onClick = { onDialUssd(u.code) }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 0.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(u.carrier, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        LtrPhoneText(u.code, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onDialUssd(u.code) }) {
                                            Icon(Icons.Default.Call, contentDescription = "تنفيذ", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { onDeleteUssd(u.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", modifier = Modifier.size(20.dp))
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
}
