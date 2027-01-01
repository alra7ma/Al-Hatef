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
    currentRingerMode: Int = android.media.AudioManager.RINGER_MODE_NORMAL,
    onSetRingerMode: (Int) -> Unit = {},
    onOpenCallPreview: () -> Unit,
    onBack: () -> Unit,
) {
    ToolsSubScreenScaffold(title = "وضع الرنين والمعاينة", onBack = onBack) {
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
                Button(onClick = onOpenCallPreview, modifier = Modifier.fillMaxWidth()) {
                    Text("معاينة شاشة المكالمة الآن")
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Text(
                        "لضبط أوضاع كبار السن والقيادة واليد الواحدة والمؤقتات والبريد الصوتي، انتقل إلى تبويب الإعدادات حيث يظهر كل خيار مرة واحدة في مكانه المخصص.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AppearanceScreen(
    onBack: () -> Unit,
) {
    ToolsSubScreenScaffold(title = "المظهر والثيمات والخطوط", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Text(
                        "تم توحيد جميع إعدادات المظهر والخطوط والتبويبات والكثافة والصور الرمزية داخل تبويب الإعدادات ← المظهر والتبويبات لتجنّب أي تكرار.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}
