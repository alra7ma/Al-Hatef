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
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.Slider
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
import com.example.data.model.AppTab
import com.example.data.model.AppThemeMode
import com.example.data.model.ContactEntry
import com.example.data.model.KeypadStyle
import com.example.data.model.SwipeAction
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VisualCardMatrix
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.util.ArabicPhoneUtils

@Composable
fun PrivacyVaultScreen(
    vaultedContacts: List<ContactEntry>,
    settings: AppSettings,
    onSetPin: (String, String) -> Unit,
    onLockNow: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onUnvault: (ContactEntry) -> Unit,
    onCall: (String) -> Unit,
    onBack: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var decoy by remember { mutableStateOf("") }

    ToolsSubScreenScaffold(title = "الخصوصية والخزينة", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("قفل التطبيق برمز سري (PIN)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = pin, onValueChange = { if (it.length <= 4) pin = it.filter(Char::isDigit) }, label = { Text("رمز القفل الرئيسي (4 أرقام)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = decoy, onValueChange = { if (it.length <= 4) decoy = it.filter(Char::isDigit) }, label = { Text("رمز وهمي اختياري (يفتح قائمة فارغة)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onSetPin(pin, decoy); pin = ""; decoy = "" }, modifier = Modifier.weight(1f)) {
                                Text(if (settings.pinEnabled) "تحديث الرمز" else "تفعيل القفل")
                            }
                            if (settings.pinEnabled) {
                                OutlinedButton(onClick = { onSetPin("", "") }, modifier = Modifier.weight(1f)) { Text("إلغاء القفل") }
                            }
                        }
                        if (settings.pinEnabled) {
                            OutlinedButton(onClick = onLockNow, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("قفل التطبيق الآن")
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingSwitchRow("إخفاء اسم المتصل على شاشة القفل", settings.hideCallerOnLockscreen) { v -> onUpdateSettings { it.copy(hideCallerOnLockscreen = v) } }
                        SettingSwitchRow("قفل سجل المكالمات فقط (ترك اللوحة للطوارئ)", settings.lockRecentsOnly) { v -> onUpdateSettings { it.copy(lockRecentsOnly = v) } }
                        SettingSwitchRow("التقاط الأرقام المنسوخة تلقائياً", settings.clipboardAutoDetect) { v -> onUpdateSettings { it.copy(clipboardAutoDetect = v) } }
                    }
                }
            }
            item { SectionHeaderRow("جهات الاتصال المخفية بالخزينة (${vaultedContacts.size})") }
            items(vaultedContacts, key = { it.id }) { c ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ContactAvatar(c.displayName, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.displayName, style = MaterialTheme.typography.titleSmall)
                            LtrPhoneText(c.primaryNumber, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { onUnvault(c) }) { Text("إظهار") }
                        Button(onClick = { onCall(c.primaryNumber) }) { Icon(Icons.Default.Call, contentDescription = "اتصال", modifier = Modifier.size(16.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
fun SmartModesScreen(
    settings: AppSettings,
    currentRingerMode: Int = android.media.AudioManager.RINGER_MODE_NORMAL,
    onSetRingerMode: (Int) -> Unit = {},
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenCallPreview: () -> Unit,
    onBack: () -> Unit,
) {
    var vm1 by remember(settings.voicemailSim1) { mutableStateOf(settings.voicemailSim1) }
    var vm2 by remember(settings.voicemailSim2) { mutableStateOf(settings.voicemailSim2) }

    ToolsSubScreenScaffold(title = "الأوضاع الذكية وسهولة الاستخدام", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("وضع رنين الهاتف الآن", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                android.media.AudioManager.RINGER_MODE_NORMAL to "عام",
                                android.media.AudioManager.RINGER_MODE_VIBRATE to "اهتزاز",
                                android.media.AudioManager.RINGER_MODE_SILENT to "صامت",
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = currentRingerMode == mode,
                                    onClick = { onSetRingerMode(mode) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingSwitchRow("وضع كبار السن", settings.elderlyMode, "أزرار وخطوط عملاقة ووضوح عالٍ") { v -> onUpdateSettings { it.copy(elderlyMode = v) } }
                        SettingSwitchRow("وضع القيادة", settings.driverMode, "تأكيد أقل وأزرار مريحة وتقليل التشتيت") { v -> onUpdateSettings { it.copy(driverMode = v) } }
                        SettingSwitchRow("وضع اليد الواحدة للوحة الأرقام", settings.oneHandedMode, "تقريب الأرقام للجانب المريح لإبهامك") { v -> onUpdateSettings { it.copy(oneHandedMode = v) } }
                        if (settings.oneHandedMode) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = settings.oneHandedRight, onClick = { onUpdateSettings { it.copy(oneHandedRight = true) } }, label = { Text("اليمين") })
                                FilterChip(selected = !settings.oneHandedRight, onClick = { onUpdateSettings { it.copy(oneHandedRight = false) } }, label = { Text("اليسار") })
                            }
                        }
                        SettingSwitchRow("التباين العالي", settings.highContrast) { v -> onUpdateSettings { it.copy(highContrast = v) } }
                        SettingSwitchRow("تحويل الأرقام العربية (٠١٢٣) تلقائياً", settings.convertEasternDigits) { v -> onUpdateSettings { it.copy(convertEasternDigits = v) } }
                        SettingSwitchRow("تأكيد قبل أي مكالمة (حماية من الخطأ)", settings.confirmBeforeCall) { v -> onUpdateSettings { it.copy(confirmBeforeCall = v) } }
                        SettingSwitchRow("شاشة ملخص بعد انتهاء المكالمة", settings.showPostCallSummary) { v -> onUpdateSettings { it.copy(showPostCallSummary = v) } }
                        SettingSwitchRow("تفعيل ساعات العمل", settings.businessHoursEnabled, "${settings.businessStartHour}:00 - ${settings.businessEndHour}:00") { v -> onUpdateSettings { it.copy(businessHoursEnabled = v) } }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("تنبيه مدة المكالمة (اهتزاز كل X دقيقة)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0, 1, 3, 5, 10, 15)) { m ->
                                FilterChip(
                                    selected = settings.callTimerAlertMin == m,
                                    onClick = { onUpdateSettings { it.copy(callTimerAlertMin = m) } },
                                    label = { Text(if (m == 0) "إيقاف" else "$m د") },
                                )
                            }
                        }
                        Text("فاصل إعادة الاتصال التلقائي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(5, 10, 15, 30)) { sec ->
                                FilterChip(
                                    selected = settings.autoRedialIntervalSec == sec,
                                    onClick = { onUpdateSettings { it.copy(autoRedialIntervalSec = sec) } },
                                    label = { Text("$sec ث") },
                                )
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("أرقام البريد الصوتي (ضغط مطوّل على 1)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = vm1, onValueChange = { vm1 = it }, label = { Text("بريد SIM 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = vm2, onValueChange = { vm2 = it }, label = { Text("بريد SIM 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { onUpdateSettings { it.copy(voicemailSim1 = vm1, voicemailSim2 = vm2) } }, modifier = Modifier.fillMaxWidth()) {
                            Text("حفظ أرقام البريد الصوتي")
                        }
                    }
                }
            }
            item {
                Button(onClick = onOpenCallPreview, modifier = Modifier.fillMaxWidth()) {
                    Text("معاينة شاشة المكالمة الآن")
                }
            }
        }
    }
}

@Composable
fun AppearanceScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit,
) {
    ToolsSubScreenScaffold(title = "المظهر والثيمات والخطوط", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("الثيم واللون الأساسي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppThemeMode.entries) { m ->
                                FilterChip(
                                    selected = settings.themeMode == m,
                                    onClick = { onUpdateSettings { it.copy(themeMode = m) } },
                                    label = { Text(m.labelAr) },
                                )
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("حجم الخط العربي: ${"%.0f".format(settings.fontScale * 100)}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Slider(value = settings.fontScale, onValueChange = { v -> onUpdateSettings { it.copy(fontScale = v) } }, valueRange = 0.88f..1.35f)
                        Text("شكل أزرار لوحة الأرقام", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeypadStyle.entries.forEach { ks ->
                                FilterChip(selected = settings.keypadStyle == ks, onClick = { onUpdateSettings { it.copy(keypadStyle = ks) } }, label = { Text(ks.labelAr) })
                            }
                        }
                        Text("تبويب البداية عند فتح التطبيق", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppTab.entries) { tab ->
                                FilterChip(selected = settings.startTab == tab, onClick = { onUpdateSettings { it.copy(startTab = tab) } }, label = { Text(tab.labelAr) })
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingSwitchRow("إظهار الصور الرمزية", settings.showAvatars) { v -> onUpdateSettings { it.copy(showAvatars = v) } }
                        SettingSwitchRow("إظهار الأرقام تحت الأسماء", settings.showNumbersInList) { v -> onUpdateSettings { it.copy(showNumbersInList = v) } }
                        SettingSwitchRow("تجميع المكالمات المتكررة", settings.groupCallLog) { v -> onUpdateSettings { it.copy(groupCallLog = v) } }
                        SettingSwitchRow("عرض مضغوط لعناصر أكثر", settings.compactDensity) { v -> onUpdateSettings { it.copy(compactDensity = v) } }
                        Text("إجراء السحب يميناً", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SwipeAction.entries) { a ->
                                FilterChip(selected = settings.swipeRightAction == a, onClick = { onUpdateSettings { it.copy(swipeRightAction = a) } }, label = { Text(a.labelAr) })
                            }
                        }
                        Text("إجراء السحب يساراً", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SwipeAction.entries) { a ->
                                FilterChip(selected = settings.swipeLeftAction == a, onClick = { onUpdateSettings { it.copy(swipeLeftAction = a) } }, label = { Text(a.labelAr) })
                            }
                        }
                    }
                }
            }
        }
    }
}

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
    val vcard = "BEGIN:VCARD\nVERSION:3.0\nFN:$name\nTEL:$phone\nEMAIL:$email\nORG:$org\nEND:VCARD"

    ToolsSubScreenScaffold(title = "بطاقتي الشخصية QR", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            item {
                VisualCardMatrix(vcard, modifier = Modifier.size(210.dp))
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
                        if (phone.isNotBlank()) {
                            val waLink = ArabicPhoneUtils.buildWhatsAppUrl(phone)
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
