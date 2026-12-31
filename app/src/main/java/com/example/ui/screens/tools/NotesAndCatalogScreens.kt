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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.util.ArabicPhoneUtils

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
    var confirmClearAll by remember { mutableStateOf(false) }

    val outcomes = listOf("الكل", "ناجحة", "متابعة", "مشغول", "مهمة")
    val filtered = remember(notes, query, outcomeFilter) {
        val normQuery = ArabicPhoneUtils.normalizeArabicText(query)
        notes.filter { n ->
            (outcomeFilter == "الكل" || n.outcome == outcomeFilter) &&
                (normQuery.isBlank() ||
                    ArabicPhoneUtils.normalizeArabicText(n.note).contains(normQuery) ||
                    n.normalizedNumber.contains(query))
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
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إضافة ملاحظة جديدة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = newNumber, onValueChange = { newNumber = it }, label = { Text("رقم الهاتف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newNote, onValueChange = { newNote = it }, label = { Text("نص الملاحظة أو الاتفاق") }, modifier = Modifier.fillMaxWidth())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(outcomes.drop(1), key = { it }) { out ->
                                FilterChip(selected = newOutcome == out, onClick = { newOutcome = out }, label = { Text(out) })
                            }
                        }
                        Button(
                            enabled = newNumber.isNotBlank() && newNote.isNotBlank(),
                            onClick = {
                                onAddNote(newNumber, newNote, newOutcome)
                                newNumber = ""
                                newNote = ""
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
                    items(outcomes, key = { it }) { out ->
                        FilterChip(selected = outcomeFilter == out, onClick = { outcomeFilter = out }, label = { Text(out) })
                    }
                }
            }

            if (filtered.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        "الملاحظات (${filtered.size})",
                        trailing = "مسح الكل",
                        onTrailingClick = { confirmClearAll = true },
                    )
                }
                items(filtered, key = { it.id }) { n ->
                    Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(modifier = Modifier.padding(start = 12.dp, end = 0.dp, top = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        LtrPhoneText(n.normalizedNumber, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                            Text(n.outcome, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                        }
                                    }
                                    Text(ArabicPhoneUtils.formatRelativeTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onCall(n.normalizedNumber) }) {
                                        Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteNote(n.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف", modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                            Text(n.note, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 12.dp))
                        }
                    }
                }
            } else {
                item {
                    Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Text("لا توجد ملاحظات مطابقة حالياً.", modifier = Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("مسح جميع الملاحظات؟") },
            text = { Text("سيتم حذف ${notes.size} ملاحظة محفوظة بشكل نهائي من الجهاز.") },
            confirmButton = {
                Button(onClick = { onClearAll(); confirmClearAll = false }) { Text("مسح الكل") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) { Text("إلغاء") }
            },
        )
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
                title = "سجل المكالمات والبحث السريع",
                dest = null,
                isOfflineReady = true,
                items = listOf(
                    "فلاتر متعددة: الكل / الفائتة / واردة / صادرة / غير مسجلة / دولية / محظورة / مثبتة / مميزة",
                    "تجميع المكالمات المتكررة حسب اليوم والاتجاه",
                    "إيماءات السحب القابلة للتخصيص يميناً ويساراً أو إيقافها",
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
        val norm = ArabicPhoneUtils.normalizeArabicText(search)
        catalog.filter { grp ->
            val modeOk = when (filterMode) {
                1 -> grp.isOfflineReady
                2 -> !grp.isOfflineReady
                else -> true
            }
            val textOk = norm.isBlank() ||
                ArabicPhoneUtils.normalizeArabicText(grp.title).contains(norm) ||
                grp.items.any { ArabicPhoneUtils.normalizeArabicText(it).contains(norm) }
            modeOk && textOk
        }
    }

    ToolsSubScreenScaffold(title = "دليل مزايا الهاتف", onBack = onBack) {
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = filterMode == 0, onClick = { filterMode = 0 }, label = { Text("الكل (${catalog.size})") }) }
                    item { FilterChip(selected = filterMode == 1, onClick = { filterMode = 1 }, label = { Text("منفذة محلياً") }) }
                    item { FilterChip(selected = filterMode == 2, onClick = { filterMode = 2 }, label = { Text("قيود سحابية/نظام") }) }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Text("لا توجد مزايا مطابقة للبحث حالياً.", modifier = Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            itemsIndexed(filtered, key = { idx, grp -> "cat_${idx}_${grp.title}" }) { _, grp ->
                val cardColors = CardDefaults.cardColors(
                    containerColor = if (grp.isOfflineReady) MaterialTheme.colorScheme.surfaceContainerLow
                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                )
                val cardBody: @Composable () -> Unit = {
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
                val dest = grp.dest
                if (dest != null) {
                    Card(onClick = { onOpenDestination(dest) }, shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = cardColors) { cardBody() }
                } else {
                    Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = cardColors) { cardBody() }
                }
            }
        }
    }
}
