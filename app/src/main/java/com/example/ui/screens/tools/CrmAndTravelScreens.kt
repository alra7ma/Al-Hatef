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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CampaignItemEntity
import com.example.data.local.ReminderEntity
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.data.model.CrmStage
import com.example.ui.components.CallReminderDialog
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.SectionHeaderRow
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.util.ArabicPhoneUtils

@Composable
fun CrmAndQueueScreen(
    contacts: List<ContactEntry>,
    reminders: List<ReminderEntity>,
    campaignItems: List<CampaignItemEntity>,
    onCall: (String) -> Unit,
    onAddReminder: (String, String, String, Long) -> Unit,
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
    var rTitle by remember { mutableStateOf("") }
    var showReminderPicker by remember { mutableStateOf(false) }

    ToolsSubScreenScaffold(title = "العملاء والتذكيرات والحملات", onBack = onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("التذكيرات (${reminders.count { !it.isDone }})") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("قائمة الاتصال (${campaignItems.size})") })
                FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("العملاء CRM") })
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
                                Button(
                                    onClick = { showReminderPicker = true },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Outlined.AccessAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("جدولة تذكير بتاريخ ووقت مخصص")
                                }
                            }
                        }
                    }
                    items(reminders, key = { it.id }) { rem ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = rem.isDone, onCheckedChange = { onToggleReminder(rem) })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rem.contactName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(rem.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    LtrPhoneText(rem.phoneNumber, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        ArabicPhoneUtils.formatDateTime(rem.dueAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rem.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                                IconButton(onClick = { onCall(rem.phoneNumber) }) {
                                    Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen)
                                }
                                IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف")
                                }
                            }
                        }
                    }
                }
                if (showReminderPicker) {
                    CallReminderDialog(
                        onDismiss = { showReminderPicker = false },
                        onConfirm = { name, phone, title, dueAt ->
                            onAddReminder(name, phone, title, dueAt)
                        },
                    )
                }
            } else if (mode == 1) {
                val doneCount = campaignItems.count { it.status == "DONE" || it.status == "ANSWERED" }
                val totalCount = campaignItems.size
                val nextLead = campaignItems.firstOrNull { it.status == "PENDING" || it.status == "NO_ANSWER" }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    if (totalCount > 0) {
                        item {
                            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("تقدم حملة الاتصال: $doneCount / $totalCount", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    androidx.compose.material3.LinearProgressIndicator(
                                        progress = { doneCount.toFloat() / totalCount.coerceAtLeast(1) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (nextLead != null) {
                                        Text("العميل التالي: ${nextLead.contactName} — ${ArabicPhoneUtils.formatLtr(nextLead.phoneNumber)}", style = MaterialTheme.typography.bodySmall)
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
                                Text("أضف رقماً لسلسلة الاتصال (Call Queue)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = rName, onValueChange = { rName = it }, label = { Text("اسم العميل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = rPhone, onValueChange = { rPhone = it }, label = { Text("الرقم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { if (rPhone.isNotBlank()) { onAddCampaignItem(rName, rPhone); rName = ""; rPhone = "" } }, modifier = Modifier.weight(1f)) {
                                        Text("إضافة للقائمة")
                                    }
                                    OutlinedButton(onClick = onImportCsv, modifier = Modifier.weight(1f)) {
                                        Text("استيراد CSV")
                                    }
                                }
                            }
                        }
                    }
                    items(campaignItems, key = { it.id }) { item ->
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.contactName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        LtrPhoneText(item.phoneNumber, style = MaterialTheme.typography.bodySmall)
                                        Text("المحاولات: ${item.attempts} • الحالة: ${item.status}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(onClick = { onCall(item.phoneNumber) }) {
                                        Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen)
                                    }
                                    IconButton(onClick = { onDeleteCampaignItem(item.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { onUpdateCampaignStatus(item, "ANSWERED") }, modifier = Modifier.weight(1f)) { Text("رد") }
                                    OutlinedButton(onClick = { onUpdateCampaignStatus(item, "NO_ANSWER") }, modifier = Modifier.weight(1f)) { Text("لم يرد") }
                                    OutlinedButton(onClick = { onUpdateCampaignStatus(item, "DONE") }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text("تم")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val crmContacts = remember(contacts) { contacts.filter { it.crmStage != CrmStage.NONE } }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    item {
                        SectionHeaderRow("ملخص مراحل العملاء (${crmContacts.size})")
                    }
                    if (crmContacts.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Text(
                                    "افتح أي جهة اتصال من تبويب «الأسماء» واختر حالتها (عميل جديد / قيد المتابعة / تم الاتفاق) لتظهر هنا.",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    } else {
                        items(crmContacts, key = { it.id }) { c ->
                            Card(onClick = { onOpenContact(c) }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(c.crmStage.labelAr + if (c.dealValue.isNotBlank()) " • ${c.dealValue}" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onCall(c.primaryNumber) }) {
                                        Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen)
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
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingSwitchRow("وضع السفر الذكي", settings.travelMode, "تفعيل تنبيهات المكالمات الدولية وتفضيل التطبيقات المجانية") { v -> onUpdateSettings { it.copy(travelMode = v) } }
                        SettingSwitchRow("تأكيد قبل الاتصال الدولي", settings.confirmInternational) { v -> onUpdateSettings { it.copy(confirmInternational = v) } }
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
                Card(onClick = { onDialCode(c.code) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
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
