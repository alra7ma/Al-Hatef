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
import com.example.ui.components.SectionHeaderRow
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
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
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
                        items(extracted) { num ->
                            val country = ArabicPhoneUtils.detectCountry(num)
                            val carrier = ArabicPhoneUtils.detectCarrierHint(num)
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            LtrPhoneText(num, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                            val meta = listOfNotNull(country?.let { "${it.flag} ${it.nameAr}" }, carrier.takeIf(String::isNotBlank)).joinToString(" • ")
                                            if (meta.isNotBlank()) {
                                                Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { onCall(num) }) { Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen) }
                                            IconButton(onClick = { onWhatsApp(num) }) { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "واتساب", tint = WhatsAppGreen) }
                                            IconButton(onClick = { onSms(num) }) { Icon(Icons.Outlined.Sms, contentDescription = "رسالة") }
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
                            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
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
                            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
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

@Composable
fun NotesHubScreen(
    notes: List<CallNoteEntity>,
    onAddNote: (number: String, note: String, outcome: String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onClearAll: () -> Unit,
    onCall: (String) -> Unit,
    onShareAll: (String) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var outcomeFilter by remember { mutableStateOf("الكل") }
    var newNumber by remember { mutableStateOf("") }
    var newNote by remember { mutableStateOf("") }
    var newOutcome by remember { mutableStateOf("متابعة") }

    val outcomes = listOf("الكل", "ناجحة", "متابعة", "مشغول", "مهمة")
    val filtered = remember(notes, query, outcomeFilter) {
        notes.filter { n ->
            (outcomeFilter == "الكل" || n.outcome == outcomeFilter) &&
                (query.isBlank() || n.note.contains(query, true) || n.normalizedNumber.contains(query))
        }
    }

    ToolsSubScreenScaffold(
        title = "سجل ملاحظات المكالمات",
        onBack = onBack,
        trailing = {
            if (notes.isNotEmpty()) {
                IconButton(onClick = {
                    val report = notes.joinToString("\n\n") {
                        "${it.normalizedNumber} [${it.outcome}] — ${ArabicPhoneUtils.formatRelativeTime(it.createdAt)}\n${it.note}"
                    }
                    onShareAll(report)
                }) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة التقرير")
                }
            }
        },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إضافة ملاحظة جديدة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = newNumber, onValueChange = { newNumber = it }, label = { Text("رقم الهاتف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newNote, onValueChange = { newNote = it }, label = { Text("نص الملاحظة أو الاتفاق") }, modifier = Modifier.fillMaxWidth())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(outcomes.drop(1)) { out ->
                                FilterChip(selected = newOutcome == out, onClick = { newOutcome = out }, label = { Text(out) })
                            }
                        }
                        Button(
                            onClick = {
                                if (newNumber.isNotBlank() && newNote.isNotBlank()) {
                                    onAddNote(newNumber, newNote, newOutcome)
                                    newNumber = ""
                                    newNote = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("حفظ الملاحظة")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث في الملاحظات أو الأرقام...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(outcomes) { out ->
                        FilterChip(selected = outcomeFilter == out, onClick = { outcomeFilter = out }, label = { Text(out) })
                    }
                }
            }

            if (filtered.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        "الملاحظات (${filtered.size})",
                        trailing = "مسح الكل",
                        onTrailingClick = onClearAll,
                    )
                }
                items(filtered, key = { it.id }) { n ->
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        LtrPhoneText(n.normalizedNumber, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                            Text(n.outcome, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                        }
                                    }
                                    Text(ArabicPhoneUtils.formatRelativeTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onCall(n.normalizedNumber) }) {
                                    Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen)
                                }
                                IconButton(onClick = { onDeleteNote(n.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف")
                                }
                            }
                            Text(n.note, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                item {
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Text("لا توجد ملاحظات مطابقة حالياً.", modifier = Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

private data class CatalogGroup(
    val title: String,
    val dest: ToolsDestination?,
    val isOfflineReady: Boolean,
    val items: List<String>,
)

@Composable
fun FeatureCatalogScreen(
    onOpenDestination: (ToolsDestination) -> Unit,
    onBack: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0 = all, 1 = ready, 2 = requires cloud/OS

    val catalog = remember {
        listOf(
            CatalogGroup(
                title = "لوحة الاتصال الذكية و T9 العربي",
                dest = null,
                isOfflineReady = true,
                items = listOf(
                    "بحث T9 عربي وإنجليزي متكامل مع التطبيع وإزالة التشكيل",
                    "البحث بالحروف الأولى والأسماء والمهن والملاحظات",
                    "التعرف التلقائي على الأرقام المنسوخة في الحافظة (فردي أو متعدد)",
                    "تحويل الأرقام العربية الشرقية (٠١٢٣) تلقائياً",
                    "التحويل السريع بين + و 00 وإدراج وقفة التحويل (, / ;)",
                    "عرض الدولة والشبكة والتوقيت المحلي وتنبيه الليل قبل الاتصال",
                    "أوضاع لوحة الاتصال: دائري / مربع ناعم / بسيط / يد واحدة يمين ويسار",
                    "دعم الشريحتين SIM 1 و SIM 2 وتخصيص أسمائهما",
                    "إعادة اتصال آخر رقم فوراً عند الضغط على زر الاتصال فارغاً",
                    "اختصارات الطلب السريع متعددة الصفحات (3 صفحات × 9 أرقام = 27 اختصاراً)",
                ),
            ),
            CatalogGroup(
                title = "الحماية وفحص وحظر المكالمات",
                dest = ToolsDestination.BLOCKLIST,
                isOfflineReady = true,
                items = listOf(
                    "خدمة CallScreeningService فعلية على مستوى النظام",
                    "قائمة سوداء وبيضاء بأنماط: مطابق / بادئة / يحتوي / ينتهي / دولة",
                    "حظر الأرقام المخفية والدولية وغير المسجلة في جهات الاتصال",
                    "حزم بادئات إزعاج إقليمية جاهزة للإضافة بضغطة واحدة",
                    "استثناء المتصل المكرر (مرتين خلال 3 دقائق للطوارئ)",
                    "مختبر قواعد الحظر الفوري قبل وصول أي مكالمة",
                    "سجل كامل للمكالمات المحظورة مع السبب وعداد الإصابة لكل قاعدة",
                ),
            ),
            CatalogGroup(
                title = "سجل المكالمات وإدارة المعاودة",
                dest = null,
                isOfflineReady = true,
                items = listOf(
                    "فلاتر متعددة: الكل / الفائتة / تحتاج معاودة / واردة / صادرة / غير مسجلة / دولية / محظورة / مثبتة / مميزة",
                    "تجميع المكالمات المتكررة حسب اليوم والاتجاه",
                    "إيماءات السحب القابلة للتخصيص يميناً ويساراً",
                    "تحديد كل المكالمات الفائتة كمقروءة بضغطة واحدة",
                    "تصدير السجل بصيغة CSV قابلة للفتح في Excel",
                    "إضافة ملاحظة وتذكير وحظر ونسخ وحذف لكل مكالمة",
                ),
            ),
            CatalogGroup(
                title = "شاشة المكالمة والأدوات أثناء التحدث",
                dest = ToolsDestination.CALL_PREVIEW,
                isOfflineReady = true,
                items = listOf(
                    "واجهة InCallService مخصصة مع مؤشر نبض للمكالمة الواردة",
                    "كتم الصوت / مكبر الصوت / تعليق / تبديل / دمج المكالمات",
                    "لوحة DTMF للأرقام والرد السريع برسالة نصية",
                    "آلة حاسبة مدمجة أثناء المكالمة + عرض نصوص المحادثة الجاهزة",
                    "تدوين ملاحظة فورية + تشغيل الكشاف + قلب الهاتف لكتم الرنين",
                    "تنبيه اهتزاز دوري حسب الدقائق المحددة وملخص ما بعد المكالمة",
                ),
            ),
            CatalogGroup(
                title = "إدارة العملاء (CRM) والحملات والملاحظات",
                dest = ToolsDestination.CRM_QUEUE,
                isOfflineReady = true,
                items = listOf(
                    "تصنيف مراحل العملاء وقيمة الصفقة وتقييم بالنجوم",
                    "قائمة اتصال تسلسلية (Call Queue) مع شريط تقدم واستيراد CSV",
                    "نظام تذكيرات ومتابعة ومواعيد معاودة الاتصال",
                    "مركز موحّد لاستعراض وبحث ومشاركة كل ملاحظات المكالمات",
                ),
            ),
            CatalogGroup(
                title = "المجموعات والنصوص وأدوات الأرقام",
                dest = ToolsDestination.NUMBER_TOOLS,
                isOfflineReady = true,
                items = listOf(
                    "مجموعات مخصصة بألوان وشريحة اتصال مفضلة وإرسال SMS جماعي",
                    "نصوص محادثة جاهزة (مبيعات / متابعة / شكر) متاحة أثناء المكالمة",
                    "استخراج جميع الأرقام من أي رسالة أو إعلان أو فاتورة",
                    "محلل ومحوّل الأرقام وروابط واتساب و tel: المباشرة ومعاينة الخصوصية",
                ),
            ),
            CatalogGroup(
                title = "الإحصائيات والباقات والسفر العالمي",
                dest = ToolsDestination.ANALYTICS,
                isOfflineReady = true,
                items = listOf(
                    "مخطط دائري وتوزيع أسبوعي وخريطة حرارية لنشاط المكالمات 24 ساعة",
                    "تتبع استهلاك دقائق SIM 1 و SIM 2 وتاريخ التجديد ومقارنة بالشهر السابق",
                    "دليل 40+ دولة ومفاتيح اتصال وتوقيت عالمي وحاسبة تكلفة التجوال",
                    "زر اتصال طوارئ مباشر لكل دولة",
                ),
            ),
            CatalogGroup(
                title = "الخصوصية والتشفير والأنظمة المساعدة",
                dest = ToolsDestination.DIAGNOSTICS_BACKUP,
                isOfflineReady = true,
                items = listOf(
                    "قفل التطبيق برمز PIN مع رمز وهمي وخزينة إخفاء جهات الاتصال",
                    "قفل تفاصيل جهات اتصال مختارة وتذكير بالتواصل الدوري",
                    "نسخ احتياطي JSON مشفر بـ AES-256-GCM واستعادة آمنة",
                    "استيراد وتصدير VCF و CSV بدون صلاحيات تخزين واسعة",
                    "تبديل وضع رنين الهاتف (عام / اهتزاز / صامت) ووضع القيادة وكبار السن",
                    "ودجت الشاشة الرئيسية + اختصار الإعدادات السريعة (Quick Settings Tile)",
                    "دمج وتدقيق الأسماء المكررة والقصيرة + بطاقة الطوارئ الطبية وQR الشخصي",
                ),
            ),
            CatalogGroup(
                title = "مزايا تتطلب خوادم سحابية أو قيود نظام أندرويد",
                dest = null,
                isOfflineReady = false,
                items = listOf(
                    "كشف هوية المتصل العالمي عبر قاعدة بيانات جماعية متجددة (يتطلب خادماً سحابياً)",
                    "تسجيل المكالمات التلقائي ثنائي الاتجاه (مقيد بسياسات أندرويد الحديثة وحسب الشركة المصنّعة)",
                    "المزامنة السحابية اللحظية بين عدة أجهزة وحسابات (يتطلب استضافة سحابية)",
                    "التحويل الصوتي الفوري والترجمة الحية للمكالمات عبر السحابة",
                    "تفعيل eSIM / VoLTE / Wi-Fi Calling المباشر (صلاحيات حصرية لشركات الاتصالات والنظام)",
                ),
            ),
        )
    }

    val filtered = remember(search, filterMode, catalog) {
        catalog.filter { grp ->
            val modeOk = when (filterMode) {
                1 -> grp.isOfflineReady
                2 -> !grp.isOfflineReady
                else -> true
            }
            val textOk = search.isBlank() || grp.title.contains(search, true) || grp.items.any { it.contains(search, true) }
            modeOk && textOk
        }
    }

    ToolsSubScreenScaffold(title = "دليل مزايا الهاتف التفاعلي", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث عن أي ميزة...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filterMode == 0, onClick = { filterMode = 0 }, label = { Text("الكل") })
                    FilterChip(selected = filterMode == 1, onClick = { filterMode = 1 }, label = { Text("منفذة محلياً") })
                    FilterChip(selected = filterMode == 2, onClick = { filterMode = 2 }, label = { Text("قيود سحابية/نظام") })
                }
            }
            items(filtered, key = { it.title }) { grp ->
                Card(
                    onClick = { grp.dest?.let(onOpenDestination) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (grp.isOfflineReady) MaterialTheme.colorScheme.surfaceContainerLow
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                    ),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (grp.isOfflineReady) Icons.Default.CheckCircle else Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = if (grp.isOfflineReady) CallIncomingGreen else CallBlockedAmber,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(grp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            if (grp.dest != null) {
                                Text("فتح", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        grp.items.forEach { item ->
                            Text("• $item", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
