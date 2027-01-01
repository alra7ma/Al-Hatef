package com.example.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.ui.components.AppCardShape
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.appCardBorder
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallMissedRed
import com.example.util.ArabicPhoneUtils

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
