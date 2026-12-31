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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import com.example.data.local.CallNoteEntity
import com.example.data.model.ToolsDestination
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.AppCardShape
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.appCardBorder
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ArabicPhoneUtils

@Composable
fun NumberToolsScreen(
    homeCountryCode: String,
    clipboardText: String,
    onReadClipboard: () -> String = { clipboardText },
    onCall: (String) -> Unit,
    onWhatsApp: (String) -> Unit,
    onSms: (String) -> Unit,
    onSaveContact: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onBack: () -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = extract, 1 = analyzer/formatter
    var rawText by remember { mutableStateOf("") }
    var analyzeInput by remember { mutableStateOf("") }

    val extracted = remember(rawText) { ArabicPhoneUtils.extractAllPhoneNumbers(rawText) }

    ToolsSubScreenScaffold(title = "أدوات الأرقام والاستخراج", onBack = onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("استخراج من نص (${extracted.size})") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("محلل ومحوّل الرقم") })
            }

            if (mode == 0) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    item {
                        Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("استخراج جميع أرقام الهواتف من أي نص", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("الصق رسالة واتساب أو إعلاناً أو فاتورة لاستخراج كل الأرقام (العربية والغربية) فوراً.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedTextField(
                                    value = rawText,
                                    onValueChange = { rawText = it },
                                    label = { Text("النص المحتوي على أرقام...") },
                                    minLines = 3,
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        val latest = onReadClipboard()
                                        if (latest.isNotBlank()) rawText = latest
                                    }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("لصق الحافظة")
                                    }
                                    if (rawText.isNotBlank()) {
                                        OutlinedButton(onClick = { rawText = "" }, modifier = Modifier.weight(1f)) {
                                            Text("مسح")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (extracted.isNotEmpty()) {
                        item {
                            SectionHeaderRow(
                                "الأرقام المستخرجة (${extracted.size})",
                                trailing = "نسخ الكل",
                                onTrailingClick = { onCopy(extracted.joinToString("\n")) },
                            )
                        }
                        items(extracted, key = { it }) { num ->
                            val country = ArabicPhoneUtils.detectCountry(num)
                            val carrier = ArabicPhoneUtils.detectCarrierHint(num)
                            Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            LtrPhoneText(num, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                            val meta = listOfNotNull(country?.let { "${it.flag} ${it.nameAr}" }, carrier.takeIf(String::isNotBlank)).joinToString(" • ")
                                            if (meta.isNotBlank()) {
                                                Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onCall(num) }) { Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen, modifier = Modifier.size(20.dp)) }
                                            IconButton(onClick = { onWhatsApp(num) }) { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "واتساب", tint = WhatsAppGreen, modifier = Modifier.size(20.dp)) }
                                            IconButton(onClick = { onSms(num) }) { Icon(Icons.Outlined.Sms, contentDescription = "رسالة", modifier = Modifier.size(20.dp)) }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { onSaveContact(num) }, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("حفظ")
                                        }
                                        OutlinedButton(onClick = { onAddToQueue(num) }, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("لحملة الاتصال")
                                        }
                                        OutlinedButton(onClick = { onCopy(num) }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val cleaned = ArabicPhoneUtils.cleanDialInput(analyzeInput)
                val digits = ArabicPhoneUtils.digitsOnly(analyzeInput)
                val country = ArabicPhoneUtils.detectCountry(cleaned)
                val carrier = ArabicPhoneUtils.detectCarrierHint(cleaned)
                val intlFormat = if (cleaned.isNotBlank()) ArabicPhoneUtils.applyAssistedDialing(cleaned, homeCountryCode) else ""
                val doubleZero = if (intlFormat.startsWith("+")) "00${intlFormat.drop(1)}" else intlFormat
                val masked = if (cleaned.isNotBlank()) ArabicPhoneUtils.maskPhoneNumber(cleaned) else ""
                val waUrl = if (digits.length >= 7) ArabicPhoneUtils.buildWhatsAppUrl(cleaned) else ""
                val localTime = country?.let { ArabicPhoneUtils.formatLocalTimeForOffset(it.utcOffsetHours) }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    item {
                        OutlinedTextField(
                            value = analyzeInput,
                            onValueChange = { analyzeInput = it },
                            label = { Text("أدخل أي رقم لتحليله وتحويل صيغته") },
                            placeholder = { Text("مثال: 01012345678 أو ٠٥٠١٢٣٤٥٦٧") },
                            singleLine = true,
                            trailingIcon = {
                                if (analyzeInput.isNotEmpty()) {
                                    IconButton(onClick = { analyzeInput = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "مسح")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (digits.isNotEmpty()) {
                        item {
                            Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("نتائج التحليل الفوري", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("الدولة: ${country?.let { "${it.flag} ${it.nameAr} (${it.code})" } ?: "غير محددة"}")
                                    if (carrier.isNotBlank()) Text("الشبكة المحتملة: $carrier")
                                    if (localTime != null) {
                                        Text(
                                            "الوقت المحلي الآن: ${localTime.first}${if (localTime.second) " (وقت نوم/ليل)" else ""}",
                                            color = if (localTime.second) CallBlockedAmber else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Text("عدد الأرقام: ${digits.length} خانة")
                                    Text("معاينة الخصوصية: ${ArabicPhoneUtils.formatLtr(masked)}")
                                }
                            }
                        }

                        item {
                            Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("صيغ وروابط جاهزة للنسخ والمشاركة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FormatCopyRow("الصيغة الدولية (+)", intlFormat, onCopy)
                                    FormatCopyRow("صيغة (00)", doubleZero, onCopy)
                                    FormatCopyRow("أرقام فقط", digits, onCopy)
                                    FormatCopyRow("رابط اتصال مباشر", "tel:$intlFormat", onCopy)
                                    if (waUrl.isNotBlank()) {
                                        FormatCopyRow("رابط واتساب مباشر", waUrl, onCopy)
                                        Button(
                                            onClick = { onShare("رابط التواصل المباشر عبر واتساب:\n$waUrl") },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("مشاركة رابط واتساب")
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

@Composable
private fun FormatCopyRow(label: String, value: String, onCopy: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LtrPhoneText(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        IconButton(onClick = { onCopy(value) }) {
            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ $label", modifier = Modifier.size(18.dp))
        }
    }
}
