package com.example.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.local.EmergencyCardEntity
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.VisualCardMatrix
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.util.ArabicPhoneUtils

@Composable
fun DiagnosticsAndBackupScreen(
    settings: AppSettings,
    hasContactsPerm: Boolean,
    hasCallLogPerm: Boolean,
    hasCallPhonePerm: Boolean,
    isDefaultDialer: Boolean,
    isScreeningHolder: Boolean,
    isIgnoringBattery: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRequestDialerRole: () -> Unit,
    onRequestScreeningRole: () -> Unit,
    onRequestPerms: () -> Unit,
    onTestFlash: () -> Unit,
    onTestTts: () -> Unit,
    onExportJsonBackup: (String) -> Unit,
    onImportJsonBackup: (String) -> Unit,
    onExportVcf: () -> Unit,
    onImportVcf: () -> Unit,
    onResetSettings: () -> Unit,
    onClearLocalData: () -> Unit,
    onBack: () -> Unit,
) {
    var sim1Name by remember(settings.sim1Label) { mutableStateOf(settings.sim1Label) }
    var sim2Name by remember(settings.sim2Label) { mutableStateOf(settings.sim2Label) }
    var backupPass by remember { mutableStateOf("") }

    ToolsSubScreenScaffold(title = "الصوت والتشخيص والنسخ الاحتياطي", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("الصوت والحساسات والتنبيهات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        SettingSwitchRow("صوت نقرات لوحة الأرقام", settings.keypadSound) { v -> onUpdateSettings { it.copy(keypadSound = v) } }
                        SettingSwitchRow("اهتزاز لوحة الأرقام", settings.keypadVibrate) { v -> onUpdateSettings { it.copy(keypadVibrate = v) } }
                        SettingSwitchRow("اهتزاز عند بدء المكالمة", settings.connectVibrate) { v -> onUpdateSettings { it.copy(connectVibrate = v) } }
                        SettingSwitchRow("فلاش الكاميرا عند ورود مكالمة", settings.flashAlertEnabled) { v -> onUpdateSettings { it.copy(flashAlertEnabled = v) } }
                        SettingSwitchRow("نطق اسم المتصل صوتياً (عربي)", settings.announceCallerEnabled) { v -> onUpdateSettings { it.copy(announceCallerEnabled = v) } }
                        SettingSwitchRow("قلب الهاتف لكتم الرنين", settings.flipToSilence) { v -> onUpdateSettings { it.copy(flipToSilence = v) } }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onTestFlash, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.FlashlightOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تجربة الفلاش")
                            }
                            OutlinedButton(onClick = onTestTts, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تجربة النطق")
                            }
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("تسمية شريحتي الاتصال", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = sim1Name, onValueChange = { sim1Name = it }, label = { Text("اسم SIM 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = sim2Name, onValueChange = { sim2Name = it }, label = { Text("اسم SIM 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { onUpdateSettings { it.copy(sim1Label = sim1Name.ifBlank { "الشريحة 1" }, sim2Label = sim2Name.ifBlank { "الشريحة 2" }) } }, modifier = Modifier.fillMaxWidth()) {
                            Text("حفظ أسماء الشرائح")
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("تشخيص الصلاحيات وأدوار النظام", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        DiagRow("صلاحية جهات الاتصال", hasContactsPerm)
                        DiagRow("صلاحية سجل المكالمات", hasCallLogPerm)
                        DiagRow("صلاحية إجراء المكالمات", hasCallPhonePerm)
                        DiagRow("التطبيق الافتراضي للهاتف", isDefaultDialer)
                        DiagRow("خدمة حظر وفحص المكالمات", isScreeningHolder)
                        DiagRow("مستثنى من قيود البطارية", isIgnoringBattery)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onRequestPerms, modifier = Modifier.weight(1f)) { Text("الصلاحيات") }
                            OutlinedButton(onClick = onRequestDialerRole, modifier = Modifier.weight(1f)) { Text("افتراضي") }
                            OutlinedButton(onClick = onRequestScreeningRole, modifier = Modifier.weight(1f)) { Text("الحماية") }
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("النسخ الاحتياطي المشفّر والاستعادة (AES-256 محلي)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = backupPass,
                            onValueChange = { backupPass = it },
                            label = { Text("كلمة مرور التشفير (اختيارية)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onExportJsonBackup(backupPass) }, modifier = Modifier.weight(1f)) { Text("تصدير JSON") }
                            OutlinedButton(onClick = { onImportJsonBackup(backupPass) }, modifier = Modifier.weight(1f)) { Text("استعادة JSON") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onExportVcf, modifier = Modifier.weight(1f)) { Text("تصدير VCF") }
                            OutlinedButton(onClick = onImportVcf, modifier = Modifier.weight(1f)) { Text("استيراد VCF") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onResetSettings, modifier = Modifier.weight(1f)) { Text("إعادة الإعدادات") }
                            OutlinedButton(
                                onClick = onClearLocalData,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CallMissedRed),
                                modifier = Modifier.weight(1f),
                            ) { Text("مسح البيانات المحلية") }
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("تطبيق الهاتف", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("المعرّف الثابت للترقية بدون حذف: com.aistudio.alhatef.smnkqz", style = MaterialTheme.typography.labelSmall)
                        Text("يعمل محلياً بالكامل بدون إعلانات أو متتبعات.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, ok: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Icon(
            if (ok) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = if (ok) "مفعّل" else "غير مفعّل",
            tint = if (ok) CallIncomingGreen else CallMissedRed,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun DuplicatesCleanerScreen(
    groups: List<List<ContactEntry>>,
    allContacts: List<ContactEntry>,
    onMergeGroup: (List<ContactEntry>) -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
    onBack: () -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = duplicates, 1 = malformed/short
    val weirdContacts = remember(allContacts) {
        allContacts.filter { c ->
            val d = ArabicPhoneUtils.digitsOnly(c.primaryNumber)
            d.length < 7 || c.displayName.length < 2 || c.displayName == "بدون اسم"
        }
    }

    ToolsSubScreenScaffold(title = "تنظيف ودمج الأسماء", onBack = onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("المكررات (${groups.size})") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("بحاجة لمراجعة (${weirdContacts.size})") })
            }
            if (mode == 0) {
                if (groups.isEmpty()) {
                    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Text("ممتاز! لم يتم العثور على أرقام مكررة حالياً.", modifier = Modifier.padding(20.dp), style = MaterialTheme.typography.titleSmall)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                        items(groups) { grp ->
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("رقم متكرر (${grp.size} مرات)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Button(onClick = { onMergeGroup(grp) }) { Text("دمج") }
                                    }
                                    grp.forEach { c ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("${c.displayName} — ${ArabicPhoneUtils.formatLtr(c.primaryNumber)}", style = MaterialTheme.typography.bodySmall)
                                            OutlinedButton(onClick = { onOpenContact(c) }) { Text("فتح") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (weirdContacts.isEmpty()) {
                    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Text("كل الأسماء والأرقام تبدو منظمة وصحيحة!", modifier = Modifier.padding(20.dp), style = MaterialTheme.typography.titleSmall)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                        items(weirdContacts, key = { it.id }) { c ->
                            Card(onClick = { onOpenContact(c) }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(c.displayName, style = MaterialTheme.typography.titleSmall)
                                        LtrPhoneText(c.primaryNumber, style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(onClick = { onOpenContact(c) }) { Text("تعديل") }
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
fun EmergencyCardScreen(
    card: EmergencyCardEntity?,
    onSave: (EmergencyCardEntity) -> Unit,
    onCall: (String) -> Unit,
    onShare: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    var name by remember(card) { mutableStateOf(card?.fullName.orEmpty()) }
    var blood by remember(card) { mutableStateOf(card?.bloodType.orEmpty()) }
    var allergies by remember(card) { mutableStateOf(card?.allergies.orEmpty()) }
    var meds by remember(card) { mutableStateOf(card?.medications.orEmpty()) }
    var c1Name by remember(card) { mutableStateOf(card?.contact1Name.orEmpty()) }
    var c1Phone by remember(card) { mutableStateOf(card?.contact1Phone.orEmpty()) }
    var c2Name by remember(card) { mutableStateOf(card?.contact2Name.orEmpty()) }
    var c2Phone by remember(card) { mutableStateOf(card?.contact2Phone.orEmpty()) }

    val cardSummary = buildString {
        appendLine("بطاقة الطوارئ الطبية SOS")
        if (name.isNotBlank()) appendLine("الاسم: $name")
        if (blood.isNotBlank()) appendLine("فصيلة الدم: $blood")
        if (allergies.isNotBlank()) appendLine("الحساسية: $allergies")
        if (meds.isNotBlank()) appendLine("الأدوية: $meds")
        if (c1Phone.isNotBlank()) appendLine("طوارئ 1: $c1Name ($c1Phone)")
        if (c2Phone.isNotBlank()) appendLine("طوارئ 2: $c2Name ($c2Phone)")
    }.trim()

    ToolsSubScreenScaffold(title = "بطاقة الطوارئ الطبية SOS", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الكامل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("فصيلة الدم:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-")) { bt ->
                                FilterChip(selected = blood == bt, onClick = { blood = bt }, label = { Text(bt) })
                            }
                        }
                        OutlinedTextField(value = blood, onValueChange = { blood = it }, label = { Text("فصيلة الدم (مثال: O+)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = allergies, onValueChange = { allergies = it }, label = { Text("الحساسية") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = meds, onValueChange = { meds = it }, label = { Text("الأدوية الحالية") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = c1Name, onValueChange = { c1Name = it }, label = { Text("اسم جهة الطوارئ 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = c1Phone, onValueChange = { c1Phone = it }, label = { Text("رقم جهة الطوارئ 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = c2Name, onValueChange = { c2Name = it }, label = { Text("اسم جهة الطوارئ 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = c2Phone, onValueChange = { c2Phone = it }, label = { Text("رقم جهة الطوارئ 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onSave(EmergencyCardEntity(1, name, blood, allergies, meds, "", c1Name, c1Phone, c2Name, c2Phone)) }, modifier = Modifier.weight(1f)) {
                                Text("حفظ بطاقة الطوارئ")
                            }
                            OutlinedButton(onClick = { onShare(cardSummary) }) {
                                Icon(Icons.Default.Share, contentDescription = "مشاركة", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (c1Phone.isNotBlank()) {
                            Button(onClick = { onCall(c1Phone) }, colors = ButtonDefaults.buttonColors(containerColor = CallMissedRed), modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Call, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("اتصال طوارئ بـ ${c1Name.ifBlank { c1Phone }}")
                            }
                        }
                        if (c2Phone.isNotBlank()) {
                            OutlinedButton(onClick = { onCall(c2Phone) }, colors = ButtonDefaults.outlinedButtonColors(contentColor = CallMissedRed), modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اتصال طوارئ بـ ${c2Name.ifBlank { c2Phone }}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MyCardQrScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShare: (String) -> Unit,
    onBack: () -> Unit,
) {
    var name by remember(settings.myCardName) { mutableStateOf(settings.myCardName) }
    var phone by remember(settings.myCardPhone) { mutableStateOf(settings.myCardPhone) }
    var email by remember(settings.myCardEmail) { mutableStateOf(settings.myCardEmail) }
    var org by remember(settings.myCardOrg) { mutableStateOf(settings.myCardOrg) }
    fun escVCard(s: String) = s.trim().replace("\\", "\\\\").replace("\r", " ").replace("\n", "\\n").replace(";", "\\;").replace(",", "\\,")
    val vcard = "BEGIN:VCARD\nVERSION:3.0\nFN:${escVCard(name)}\nTEL:${escVCard(phone)}\nEMAIL:${escVCard(email)}\nORG:${escVCard(org)}\nEND:VCARD"

    ToolsSubScreenScaffold(title = "بطاقتي الشخصية vCard", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VisualCardMatrix(vcard, modifier = Modifier.size(210.dp))
                    Text("نمط مرئي للبطاقة — شاركها كنص vCard أو رابط واتساب", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = org, onValueChange = { org = it }, label = { Text("الشركة / العمل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onUpdateSettings { it.copy(myCardName = name, myCardPhone = phone, myCardEmail = email, myCardOrg = org) } }, modifier = Modifier.weight(1f)) {
                                Text("حفظ")
                            }
                            OutlinedButton(onClick = { onShare(vcard) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("مشاركة vCard")
                            }
                        }
                        val waLink = ArabicPhoneUtils.buildWhatsAppUrl(phone)
                        if (waLink.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onShare("تواصل معي مباشرة عبر واتساب:\n$name\n$waLink") },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("مشاركة رابط واتساب المباشر لبطاقتي")
                            }
                        }
                    }
                }
            }
        }
    }
}
