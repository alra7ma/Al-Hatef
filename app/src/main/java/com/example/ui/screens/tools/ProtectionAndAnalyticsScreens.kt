package com.example.ui.screens.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BlockedEventEntity
import com.example.data.local.BlockedRuleEntity
import com.example.data.model.AppSettings
import com.example.data.model.BlockRuleType
import com.example.data.model.CallStats
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.AppCardShape
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.appCardBorder
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.SimOneColor
import com.example.ui.theme.SimTwoColor
import com.example.util.ArabicPhoneUtils

@Composable
fun BlocklistScreen(
    rules: List<BlockedRuleEntity>,
    events: List<BlockedEventEntity>,
    settings: AppSettings,
    isScreeningRoleHeld: Boolean,
    onRequestScreeningRole: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onAddRule: (pattern: String, type: String, category: String, isWhitelist: Boolean) -> Unit,
    onToggleRule: (BlockedRuleEntity) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onClearEvents: () -> Unit,
    onAddSpamPack: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    var pattern by remember { mutableStateOf("") }
    var ruleType by remember { mutableStateOf(BlockRuleType.EXACT) }
    var category by remember { mutableStateOf("تسويق / مزعج") }
    var isWhitelist by remember { mutableStateOf(false) }
    var testNumber by remember { mutableStateOf("") }

    val testResult = remember(testNumber, rules, settings) {
        val clean = ArabicPhoneUtils.cleanDialInput(testNumber)
        if (clean.isBlank()) null else {
            val enabled = rules.filter { it.isEnabled }
            val wl = enabled.firstOrNull { it.isWhitelist && ArabicPhoneUtils.evaluateRuleMatch(it.pattern, it.ruleType, clean) }
            val intl = settings.blockInternational && ArabicPhoneUtils.isInternationalNumber(clean, settings.homeCountryCode)
            val blk = enabled.firstOrNull { !it.isWhitelist && ArabicPhoneUtils.evaluateRuleMatch(it.pattern, it.ruleType, clean) }
            when {
                wl != null -> true to "مسموح (موجود في القائمة البيضاء: ${ArabicPhoneUtils.formatLtr(wl.pattern)})"
                intl -> false to "سيُحظر (مكالمة دولية غير مستثناة)"
                blk != null -> false to "سيُحظر (${blk.category} — قاعدة: ${ArabicPhoneUtils.formatLtr(blk.pattern)})"
                else -> true to "مسموح (لا توجد قاعدة حظر مطابقة)"
            }
        }
    }

    ToolsSubScreenScaffold(title = "الحماية وحظر الإزعاج", onBack = onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            if (!isScreeningRoleHeld) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("تفعيل خدمة فحص وحظر المكالمات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text("لتنفيذ الحظر التلقائي فعلياً على المكالمات الواردة، فعّل دور حماية المكالمات لتطبيق الهاتف.", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = onRequestScreeningRole) { Text("تفعيل الحماية الآن") }
                        }
                    }
                }
            }

            item {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("قواعد الحماية العامة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        SettingSwitchRow("حظر الأرقام المخفية / المجهولة", settings.blockHiddenNumbers) { v -> onUpdateSettings { it.copy(blockHiddenNumbers = v) } }
                        SettingSwitchRow("حظر الأرقام غير المسجلة بالأسماء", settings.blockUnknownNumbers) { v -> onUpdateSettings { it.copy(blockUnknownNumbers = v) } }
                        SettingSwitchRow("حظر الأرقام الدولية غير المسجلة", settings.blockInternational) { v -> onUpdateSettings { it.copy(blockInternational = v) } }
                        SettingSwitchRow("السماح للمتصل المكرر (مرتين خلال 3 د)", settings.repeatCallerBypass) { v -> onUpdateSettings { it.copy(repeatCallerBypass = v) } }
                        SettingSwitchRow("رفض صامت دون إشعارات مزعجة", settings.silentBlockReject) { v -> onUpdateSettings { it.copy(silentBlockReject = v) } }
                    }
                }
            }

            item {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("حزم بادئات الحماية الإقليمية الجاهزة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("أضف أشهر بادئات التسويق والأرقام الدولية المشبوهة بضغطة واحدة:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(
                                listOf(
                                    "EG_MARKETING" to "تسويق مصر",
                                    "SA_PROMO" to "ترويج السعودية",
                                    "UAE_PROMO" to "مبيعات الإمارات",
                                    "INTL_SCAM" to "دولي مشبوه",
                                ),
                                key = { it.first },
                            ) { (key, label) ->
                                FilterChip(selected = false, onClick = { onAddSpamPack(key) }, label = { Text("+ $label") })
                            }
                        }
                    }
                }
            }

            item {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("مختبر قواعد الحظر الفوري", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = testNumber,
                            onValueChange = { testNumber = it },
                            label = { Text("جرّب أي رقم لمعرفة قرار الحماية") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        testResult?.let { (allowed, msg) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = (if (allowed) CallIncomingGreen else CallMissedRed).copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    msg,
                                    color = if (allowed) CallIncomingGreen else CallMissedRed,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إضافة قاعدة حظر أو استثناء", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = pattern, onValueChange = { pattern = it }, label = { Text("الرقم أو البادئة (مثل ${ArabicPhoneUtils.formatLtr("010")} أو ${ArabicPhoneUtils.formatLtr("+971")})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BlockRuleType.entries, key = { it.name }) { rt ->
                                FilterChip(selected = ruleType == rt, onClick = { ruleType = rt }, label = { Text(rt.labelAr) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !isWhitelist, onClick = { isWhitelist = false }, label = { Text("قائمة سوداء") })
                            FilterChip(selected = isWhitelist, onClick = { isWhitelist = true }, label = { Text("قائمة بيضاء") })
                        }
                        Button(
                            enabled = pattern.isNotBlank(),
                            onClick = {
                                onAddRule(pattern, ruleType.name, category, isWhitelist)
                                pattern = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isWhitelist) "إضافة للقائمة البيضاء" else "حفظ قاعدة الحظر")
                        }
                    }
                }
            }

            item { SectionHeaderRow("القواعد المحفوظة (${rules.size})") }
            items(rules, key = { it.id }) { rule ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            LtrPhoneText(rule.pattern, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${if (rule.isWhitelist) "استثناء" else rule.category} • ${rule.hitCount} مرة",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (rule.isWhitelist) CallIncomingGreen else CallMissedRed,
                            )
                        }
                        Switch(checked = rule.isEnabled, onCheckedChange = { onToggleRule(rule) })
                        IconButton(onClick = { onDeleteRule(rule.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف")
                        }
                    }
                }
            }

            if (events.isNotEmpty()) {
                item {
                    SectionHeaderRow("سجل المكالمات المحظورة (${events.size})", trailing = "مسح", onTrailingClick = onClearEvents)
                }
                items(events.take(20), key = { it.id }) { ev ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = CallMissedRed.copy(alpha = 0.08f))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                LtrPhoneText(ev.number, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(ev.reason, style = MaterialTheme.typography.labelSmall, color = CallMissedRed)
                            }
                            Text(ArabicPhoneUtils.formatRelativeTime(ev.timestamp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsScreen(
    stats: CallStats,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onExportCsv: () -> Unit,
    onBack: () -> Unit,
) {
    val sim1Min = (stats.sim1DurationSec / 60).toInt()
    val sim2Min = (stats.sim2DurationSec / 60).toInt()
    val sim1Progress = (sim1Min.toFloat() / settings.sim1QuotaMin.coerceAtLeast(1)).coerceIn(0f, 1f)
    val sim2Progress = (sim2Min.toFloat() / settings.sim2QuotaMin.coerceAtLeast(1)).coerceIn(0f, 1f)

    ToolsSubScreenScaffold(
        title = "الإحصائيات والباقات",
        onBack = onBack,
        trailing = {
            IconButton(onClick = onExportCsv) {
                Icon(Icons.Default.FileDownload, contentDescription = "تصدير CSV")
            }
        },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            // Summary Cards
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMiniCard("إجمالي المكالمات", stats.totalCalls.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    StatMiniCard("نسبة الرد", "${stats.answeredRatePercent}%", CallIncomingGreen, Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMiniCard("إجمالي المدة", ArabicPhoneUtils.formatDuration(stats.totalDurationSec), CallOutgoingBlue, Modifier.weight(1f))
                    StatMiniCard("المكالمات الفائتة", stats.missedCalls.toString(), CallMissedRed, Modifier.weight(1f))
                }
            }

            // Donut Chart (Distribution)
            item {
                if (stats.totalCalls == 0) {
                    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Text(
                            "لا توجد بيانات مكالمات كافية لعرض الرسوم البيانية بعد. ستظهر الإحصائيات تلقائياً مع وجود سجل مكالمات.",
                            modifier = Modifier.padding(18.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            val total = stats.totalCalls.coerceAtLeast(1).toFloat()
                            Canvas(modifier = Modifier.size(110.dp)) {
                                val stroke = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Butt)
                                val incSweep = (stats.incomingCalls / total) * 360f
                                val outSweep = (stats.outgoingCalls / total) * 360f
                                val misSweep = (stats.missedCalls / total) * 360f
                                val blkSweep = (stats.blockedCalls / total) * 360f
                                drawArc(CallIncomingGreen, -90f, incSweep, false, style = stroke)
                                drawArc(CallOutgoingBlue, -90f + incSweep, outSweep, false, style = stroke)
                                drawArc(CallMissedRed, -90f + incSweep + outSweep, misSweep, false, style = stroke)
                                drawArc(CallBlockedAmber, -90f + incSweep + outSweep + misSweep, blkSweep, false, style = stroke)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LegendRow("واردة", stats.incomingCalls, CallIncomingGreen)
                                LegendRow("صادرة", stats.outgoingCalls, CallOutgoingBlue)
                                LegendRow("فائتة", stats.missedCalls, CallMissedRed)
                                LegendRow("محظورة / مرفوضة", stats.blockedCalls, CallBlockedAmber)
                            }
                        }
                    }
                }
            }

            // Weekly Bar Chart
            item {
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("نشاط المكالمات خلال أيام الأسبوع", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val maxVal = (stats.weeklyCounts.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
                        val barColor = MaterialTheme.colorScheme.primary
                        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                            val barW = size.width / (stats.weeklyCounts.size * 1.8f)
                            val gap = (size.width - barW * stats.weeklyCounts.size) / (stats.weeklyCounts.size + 1)
                            stats.weeklyCounts.forEachIndexed { idx, v ->
                                val h = (v / maxVal) * (size.height - 16.dp.toPx())
                                val x = gap + idx * (barW + gap)
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - h.coerceAtLeast(6f)),
                                    size = Size(barW, h.coerceAtLeast(6f)),
                                    cornerRadius = CornerRadius(12f, 12f),
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            listOf("ح", "ن", "ث", "ر", "خ", "ج", "س").forEach { d ->
                                Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 24-Hour Activity Heatmap
            item {
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("خريطة ساعات الذروة (0 – 23)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val maxH = (stats.hourlyCounts.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
                        val heatColor = MaterialTheme.colorScheme.primary
                        Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                            val cellW = size.width / 24f
                            stats.hourlyCounts.forEachIndexed { h, v ->
                                val alpha = (v / maxH).coerceIn(0.08f, 1f)
                                drawRoundRect(
                                    color = heatColor.copy(alpha = alpha),
                                    topLeft = Offset(h * cellW + 2f, 4f),
                                    size = Size((cellW - 4f).coerceAtLeast(2f), size.height - 8f),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("12 ص", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("6 ص", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("12 م", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("6 م", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("11 م", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (stats.prevMonthDurationSec > 0) {
                            Text(
                                "مقارنة بالشهر السابق: ${ArabicPhoneUtils.formatDuration(stats.prevMonthDurationSec)} • دولية: ${stats.internationalCalls}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // SIM Quota Trackers
            item {
                val sim1Pct = ((sim1Min * 100f) / settings.sim1QuotaMin.coerceAtLeast(1)).toInt()
                val sim2Pct = ((sim2Min * 100f) / settings.sim2QuotaMin.coerceAtLeast(1)).toInt()
                val sim1Tint = when {
                    sim1Pct >= 100 -> CallMissedRed
                    sim1Pct >= 80 -> CallBlockedAmber
                    else -> SimOneColor
                }
                val sim2Tint = when {
                    sim2Pct >= 100 -> CallMissedRed
                    sim2Pct >= 80 -> CallBlockedAmber
                    else -> SimTwoColor
                }
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("تتبع باقات الدقائق (تجديد يوم ${settings.simRenewDay})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(settings.sim1Label, style = MaterialTheme.typography.bodyMedium)
                                Text("$sim1Min / ${settings.sim1QuotaMin} د ($sim1Pct%)", style = MaterialTheme.typography.labelMedium, color = sim1Tint)
                            }
                            LinearProgressIndicator(progress = { sim1Progress }, color = sim1Tint, modifier = Modifier.fillMaxWidth().height(8.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(settings.sim2Label, style = MaterialTheme.typography.bodyMedium)
                                Text("$sim2Min / ${settings.sim2QuotaMin} د ($sim2Pct%)", style = MaterialTheme.typography.labelMedium, color = sim2Tint)
                            }
                            LinearProgressIndicator(progress = { sim2Progress }, color = sim2Tint, modifier = Modifier.fillMaxWidth().height(8.dp))
                        }
                    }
                }
            }

            // Top Contacts
            if (stats.topContacts.isNotEmpty()) {
                item { SectionHeaderRow("الأكثر تواصلاً") }
                items(stats.topContacts, key = { it.first }) { (label, pair) ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                label,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text("${pair.first} مكالمة • ${ArabicPhoneUtils.formatDuration(pair.second)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun LegendRow(label: String, value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = RoundedCornerShape(4.dp), color = color, modifier = Modifier.size(12.dp)) {}
        Text("$label: $value", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun SettingSwitchRow(title: String, checked: Boolean, subtitle: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
