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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import com.example.ui.components.AppCardShape
import com.example.ui.components.VisualCardMatrix
import com.example.ui.components.appCardBorder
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
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("قفل التطبيق برمز سري (PIN)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it.filter(Char::isDigit).take(4) },
                            label = { Text("رمز القفل الرئيسي (4 أرقام)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = decoy,
                            onValueChange = { decoy = it.filter(Char::isDigit).take(4) },
                            label = { Text("رمز وهمي اختياري (يفتح قائمة فارغة)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSetPin(pin, decoy); pin = ""; decoy = "" },
                                enabled = pin.length == 4 && (decoy.isEmpty() || (decoy.length == 4 && decoy != pin)),
                                modifier = Modifier.weight(1f),
                            ) {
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
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingSwitchRow("إخفاء اسم المتصل على شاشة القفل", settings.hideCallerOnLockscreen) { v -> onUpdateSettings { it.copy(hideCallerOnLockscreen = v) } }
                        SettingSwitchRow("تمويه شاشة المكالمة عند قفل الهاتف", settings.lockScreenPrivacyBlur) { v -> onUpdateSettings { it.copy(lockScreenPrivacyBlur = v) } }
                        SettingSwitchRow("قفل سجل المكالمات فقط (ترك اللوحة للطوارئ)", settings.lockRecentsOnly) { v -> onUpdateSettings { it.copy(lockRecentsOnly = v) } }
                        SettingSwitchRow("التقاط الأرقام المنسوخة تلقائياً", settings.clipboardAutoDetect) { v -> onUpdateSettings { it.copy(clipboardAutoDetect = v) } }
                    }
                }
            }
            item { SectionHeaderRow("جهات الاتصال المخفية بالخزينة (${vaultedContacts.size})") }
            items(vaultedContacts, key = { it.id }) { c ->
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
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
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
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
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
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
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("تنبيه مدة المكالمة (اهتزاز كل X دقيقة)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0, 1, 3, 5, 10, 15), key = { it }) { m ->
                                FilterChip(
                                    selected = settings.callTimerAlertMin == m,
                                    onClick = { onUpdateSettings { it.copy(callTimerAlertMin = m) } },
                                    label = { Text(if (m == 0) "إيقاف" else "$m د") },
                                )
                            }
                        }
                        Text("عدد محاولات إعادة الاتصال التلقائي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0, 1, 2, 3, 5, 10), key = { it }) { n ->
                                FilterChip(
                                    selected = settings.autoRedialAttempts == n,
                                    onClick = { onUpdateSettings { it.copy(autoRedialAttempts = n) } },
                                    label = { Text(if (n == 0) "مرة واحدة" else "$n محاولات") },
                                )
                            }
                        }
                        Text("فاصل إعادة الاتصال التلقائي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(5, 10, 15, 30), key = { it }) { sec ->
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
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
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
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("الثيم واللون الأساسي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppThemeMode.entries, key = { it.name }) { m ->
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
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("حجم الخط العربي: ${"%.0f".format(settings.fontScale * 100)}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Slider(value = settings.fontScale.coerceIn(0.8f, 1.4f), onValueChange = { v -> onUpdateSettings { it.copy(fontScale = v) } }, valueRange = 0.8f..1.4f)
                        Text("شكل أزرار لوحة الأرقام", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeypadStyle.entries.forEach { ks ->
                                FilterChip(selected = settings.keypadStyle == ks, onClick = { onUpdateSettings { it.copy(keypadStyle = ks) } }, label = { Text(ks.labelAr) })
                            }
                        }
                        Text("تبويب البداية عند فتح التطبيق", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppTab.entries.filter { it !in settings.hiddenTabs() }, key = { it.name }) { tab ->
                                FilterChip(selected = settings.startTab == tab, onClick = { onUpdateSettings { it.copy(startTab = tab) } }, label = { Text(tab.labelAr) })
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingSwitchRow("إظهار الصور الرمزية", settings.showAvatars) { v -> onUpdateSettings { it.copy(showAvatars = v) } }
                        SettingSwitchRow("إظهار الأرقام تحت الأسماء", settings.showNumbersInList) { v -> onUpdateSettings { it.copy(showNumbersInList = v) } }
                        SettingSwitchRow("تجميع المكالمات المتكررة", settings.groupCallLog) { v -> onUpdateSettings { it.copy(groupCallLog = v) } }
                        SettingSwitchRow("عرض مضغوط لعناصر أكثر", settings.compactDensity) { v -> onUpdateSettings { it.copy(compactDensity = v) } }
                        Text("إجراء السحب يميناً", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SwipeAction.entries, key = { "right_${it.name}" }) { a ->
                                FilterChip(selected = settings.swipeRightAction == a, onClick = { onUpdateSettings { it.copy(swipeRightAction = a) } }, label = { Text(a.labelAr) })
                            }
                        }
                        Text("إجراء السحب يساراً", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SwipeAction.entries, key = { "left_${it.name}" }) { a ->
                                FilterChip(selected = settings.swipeLeftAction == a, onClick = { onUpdateSettings { it.copy(swipeLeftAction = a) } }, label = { Text(a.labelAr) })
                            }
                        }
                    }
                }
            }
        }
    }
}
