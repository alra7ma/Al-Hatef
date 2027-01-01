package com.example.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CampaignItemEntity
import com.example.data.local.ReminderEntity
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.data.model.CrmStage
import com.example.system.CallReminderScheduler
import com.example.ui.components.AppCardShape
import com.example.ui.components.CallReminderDialog
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.appCardBorder
import com.example.ui.components.formatReminderCountdownAr
import com.example.ui.components.reminderPriorityColor
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.util.ArabicPhoneUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrmAndQueueScreen(
    contacts: List<ContactEntry>,
    reminders: List<ReminderEntity>,
    campaignItems: List<CampaignItemEntity>,
    onCall: (String) -> Unit,
    onAddReminder: (String, String, String, Long) -> Unit,
    onAddReminderExtended: (String, String, String, Long, String, String, Int) -> Unit = { n, p, t, d, _, _, _ -> onAddReminder(n, p, t, d) },
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onAddCampaignItem: (String, String) -> Unit,
    onUpdateCampaignStatus: (CampaignItemEntity, String) -> Unit,
    onDeleteCampaignItem: (Long) -> Unit,
    onImportCsv: () -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
    onBack: () -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = reminders, 1 = queue, 2 = pipeline
    var rName by remember { mutableStateOf("") }
    var rPhone by remember { mutableStateOf("") }
    var crmQuery by remember { mutableStateOf("") }
    var showReminderPicker by remember { mutableStateOf(false) }
    var showContactPicker by remember { mutableStateOf(false) }
    var confirmClearCompleted by remember { mutableStateOf(false) }

    val pendingRemCount = remember(reminders) { reminders.count { !it.isDone } }
    val completedQueueItems = remember(campaignItems) { campaignItems.filter { it.status == "DONE" || it.status == "ANSWERED" } }

    ToolsSubScreenScaffold(title = "العملاء والتذكيرات", onBack = onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("التذكيرات ($pendingRemCount)") }) }
                item { FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("قائمة الاتصال (${campaignItems.size})") }) }
                item { FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("العملاء CRM") }) }
            }

            if (mode == 0) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    item {
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إضافة تذكير معاودة اتصال", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "حدّد الرقم والموعد (اليوم والساعة) ليصلك إشعار تذكير مع زر اتصال مباشر.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(onClick = { showReminderPicker = true }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Outlined.AccessAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("جدولة تذكير بتاريخ ووقت مخصص")
                                }
                            }
                        }
                    }
                    if (reminders.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Text(
                                    "لا توجد تذكيرات معاودة اتصال حالياً. استخدم الزر بالأعلى لإضافة أول تذكير.",
                                    modifier = Modifier.padding(18.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(reminders, key = { it.id }) { rem ->
                            val priorityColor = reminderPriorityColor(rem.priority)
                            val isOverdue = !rem.isDone && rem.dueAt < System.currentTimeMillis()
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                border = appCardBorder(alpha = 0.45f),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 2.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = rem.isDone, onCheckedChange = { onToggleReminder(rem) })
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(modifier = Modifier.size(8.dp).background(priorityColor, CircleShape))
                                            Text(
                                                rem.contactName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                        }
                                        Text(rem.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        LtrPhoneText(rem.phoneNumber, style = MaterialTheme.typography.labelSmall)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isOverdue) CallMissedRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                            ) {
                                                Text(
                                                    if (rem.isDone) "مكتمل" else if (isOverdue) "متأخر • ${ArabicPhoneUtils.formatDateTime(rem.dueAt)}" else formatReminderCountdownAr(rem.dueAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (rem.isDone) MaterialTheme.colorScheme.onSurfaceVariant else if (isOverdue) CallMissedRed else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                            if (rem.priority != "عادي") {
                                                Surface(shape = RoundedCornerShape(8.dp), color = priorityColor.copy(alpha = 0.14f)) {
                                                    Text(rem.priority, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = priorityColor, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                                }
                                            }
                                            if (rem.repeatRule != "NONE") {
                                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                                    Text(CallReminderScheduler.repeatLabelAr(rem.repeatRule), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                                }
                                            }
                                            if (rem.preferredSim in 1..2) {
                                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                                    Text("شريحة ${rem.preferredSim}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp), verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onCall(rem.phoneNumber) }) {
                                            Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (showReminderPicker) {
                    CallReminderDialog(
                        contacts = contacts,
                        onDismiss = { showReminderPicker = false },
                        onConfirm = { name, phone, title, dueAt -> onAddReminder(name, phone, title, dueAt) },
                        onConfirmExtended = { name, phone, title, dueAt, priority, repeatRule, preferredSim ->
                            onAddReminderExtended(name, phone, title, dueAt, priority, repeatRule, preferredSim)
                        },
                    )
                }
            } else if (mode == 1) {
                val doneCount = completedQueueItems.size
                val totalCount = campaignItems.size
                val nextLead = campaignItems.firstOrNull { it.status == "PENDING" || it.status == "NO_ANSWER" }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    if (totalCount > 0) {
                        item {
                            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("تقدم حملة الاتصال: $doneCount / $totalCount", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (doneCount > 0) {
                                            TextButton(onClick = { confirmClearCompleted = true }) { Text("مسح المكتملة") }
                                        }
                                    }
                                    LinearProgressIndicator(progress = { doneCount.toFloat() / totalCount.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
                                    if (nextLead != null) {
                                        Text("العميل التالي: ${nextLead.contactName} — ${ArabicPhoneUtils.formatLtr(nextLead.phoneNumber)}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Button(onClick = { onCall(nextLead.phoneNumber) }, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("اتصل بالعميل التالي")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("أضف رقماً لقائمة الاتصال", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (contacts.isNotEmpty()) {
                                        TextButton(onClick = { showContactPicker = true }) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("من الأسماء")
                                        }
                                    }
                                }
                                OutlinedTextField(value = rName, onValueChange = { rName = it }, label = { Text("اسم العميل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = rPhone, onValueChange = { rPhone = it }, label = { Text("الرقم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = rPhone.isNotBlank(),
                                        onClick = { onAddCampaignItem(rName, rPhone); rName = ""; rPhone = "" },
                                        modifier = Modifier.weight(1f),
                                    ) { Text("إضافة للقائمة") }
                                    OutlinedButton(onClick = onImportCsv, modifier = Modifier.weight(1f)) { Text("استيراد CSV") }
                                }
                            }
                        }
                    }
                    if (campaignItems.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Text(
                                    "قائمة الاتصال فارغة حالياً. أضف أرقاماً يدوياً أو اختر من الأسماء أو استورد ملف CSV.",
                                    modifier = Modifier.padding(18.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(campaignItems, key = { it.id }) { item ->
                            val statusColor = when (item.status.uppercase()) {
                                "ANSWERED", "DONE" -> CallIncomingGreen
                                "NO_ANSWER" -> CallBlockedAmber
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(modifier = Modifier.padding(start = 12.dp, end = 0.dp, top = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(item.contactName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            LtrPhoneText(item.phoneNumber, style = MaterialTheme.typography.bodySmall)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.14f)) {
                                                    Text(
                                                        campaignStatusLabelAr(item.status),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = statusColor,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                                Text("المحاولات: ${item.attempts}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onCall(item.phoneNumber) }) {
                                                Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen, modifier = Modifier.size(20.dp))
                                            }
                                            IconButton(onClick = { onDeleteCampaignItem(item.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف", modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                    Row(modifier = Modifier.padding(end = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { onUpdateCampaignStatus(item, "ANSWERED") }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.weight(1f)) { Text("رد", maxLines = 1) }
                                        OutlinedButton(onClick = { onUpdateCampaignStatus(item, "NO_ANSWER") }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.weight(1f)) { Text("لم يرد", maxLines = 1) }
                                        OutlinedButton(onClick = { onUpdateCampaignStatus(item, "DONE") }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(2.dp))
                                            Text("تم", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val crmContacts = remember(contacts, crmQuery) {
                    val norm = ArabicPhoneUtils.normalizeArabicText(crmQuery)
                    contacts.filter {
                        it.crmStage != CrmStage.NONE && (
                            norm.isBlank() ||
                                ArabicPhoneUtils.normalizeArabicText(it.displayName).contains(norm) ||
                                ArabicPhoneUtils.normalizeArabicText(it.crmStage.labelAr).contains(norm) ||
                                it.primaryNumber.contains(crmQuery)
                            )
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    item { SectionHeaderRow("ملخص مراحل العملاء (${crmContacts.size})") }
                    if (contacts.count { it.crmStage != CrmStage.NONE } > 3) {
                        item {
                            OutlinedTextField(
                                value = crmQuery,
                                onValueChange = { crmQuery = it },
                                placeholder = { Text("ابحث بالاسم أو المرحلة...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (crmContacts.isEmpty()) {
                        item {
                            Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Text(
                                    "افتح أي جهة اتصال من تبويب «الأسماء» واختر حالتها (عميل جديد / قيد المتابعة / تم الاتفاق) لتظهر هنا.",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    } else {
                        items(crmContacts, key = { it.id }) { c ->
                            Card(onClick = { onOpenContact(c) }, shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 0.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            c.crmStage.labelAr + if (c.dealValue.isNotBlank()) " • ${c.dealValue}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { onCall(c.primaryNumber) }) {
                                        Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showContactPicker) {
        CrmContactPickerDialog(
            contacts = contacts,
            onPick = { c ->
                onAddCampaignItem(c.displayName, c.primaryNumber)
                showContactPicker = false
            },
            onDismiss = { showContactPicker = false },
        )
    }

    if (confirmClearCompleted) {
        CrmClearCompletedDialog(
            count = completedQueueItems.size,
            onConfirm = {
                completedQueueItems.forEach { onDeleteCampaignItem(it.id) }
                confirmClearCompleted = false
            },
            onDismiss = { confirmClearCompleted = false },
        )
    }
}

@Composable
fun TravelAndWorldClockScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDialCode: (String) -> Unit,
    onCallEmergency: (String) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var minutesInput by remember { mutableStateOf("10") }
    var rateInput by remember(settings.intlRatePerMin) { mutableStateOf(settings.intlRatePerMin.toString()) }
    val filtered = remember(query) {
        ArabicPhoneUtils.WORLD_COUNTRIES.filter {
            query.isBlank() || it.nameAr.contains(query) || it.code.contains(query)
        }
    }
    val rate = rateInput.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: settings.intlRatePerMin
    val estCost = (minutesInput.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0) * rate

    ToolsSubScreenScaffold(title = "السفر والتوقيت العالمي", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingSwitchRow("وضع السفر الذكي", settings.travelMode, "تفعيل تنبيهات المكالمات الدولية وتفضيل التطبيقات المجانية") { v -> onUpdateSettings { it.copy(travelMode = v) } }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = minutesInput, onValueChange = { minutesInput = it }, label = { Text("الدقائق") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(
                                value = rateInput,
                                onValueChange = {
                                    rateInput = it
                                    it.toDoubleOrNull()?.takeIf { r -> r.isFinite() && r >= 0.0 }?.let { r -> onUpdateSettings { s -> s.copy(intlRatePerMin = r) } }
                                },
                                label = { Text("سعر الدقيقة") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text("التكلفة التقديرية للمكالمة: ≈ ${"%.1f".format(estCost)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث عن دولة أو مفتاح اتصال...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            items(filtered, key = { it.code }) { c ->
                val (localTime, isNight) = ArabicPhoneUtils.formatLocalTimeForOffset(c.utcOffsetHours)
                Card(onClick = { onDialCode(c.code) }, shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(c.flag, style = MaterialTheme.typography.headlineSmall)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(c.nameAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                LtrPhoneText(c.code, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            if (c.carrierHint.isNotBlank()) {
                                Text(c.carrierHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("الطوارئ: ${c.emergencyNumber}", style = MaterialTheme.typography.labelSmall, color = CallMissedRed)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isNight) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (isNight) Icon(Icons.Outlined.Nightlight, contentDescription = "ليل", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(localTime, style = MaterialTheme.typography.labelMedium, color = if (isNight) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            IconButton(onClick = { onCallEmergency(c.emergencyNumber) }) {
                                Icon(Icons.Default.Call, contentDescription = "اتصال بالطوارئ ${c.emergencyNumber}", tint = CallMissedRed, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
