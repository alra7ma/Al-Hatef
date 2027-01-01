package com.example.call

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CallScriptEntity
import com.example.data.local.QuickReplyEntity
import com.example.ui.theme.SalmonPrimary
import com.example.util.ArabicPhoneUtils
import java.util.Locale

private val PanelCardColor = Color(0xFF2E1D18)

@Composable
internal fun InCallQuickReplyPanel(
    quickReplies: List<QuickReplyEntity>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit = {},
) {
    val defaultRejectReplies = listOf(
        QuickReplyEntity(id = -1, title = "سأعاود الاتصال بك", body = "سأعاود الاتصال بك.", category = "رفض"),
        QuickReplyEntity(id = -2, title = "أنا في اجتماع", body = "أنا في اجتماع – سأراسلك لاحقاً.", category = "رفض"),
        QuickReplyEntity(id = -3, title = "أنا أقود الآن", body = "أنا أقود السيارة حالياً، سأتواصل معك بمجرد وصولي.", category = "رفض"),
        QuickReplyEntity(id = -4, title = "في الصلاة", body = "أنا في الصلاة الآن، سأعاود الاتصال بك بعد قليل.", category = "رفض"),
        QuickReplyEntity(id = -5, title = "فضلاً أرسل رسالة", body = "لا أستطيع الرد على المكالمات حالياً، فضلاً أرسل لي رسالة.", category = "رفض"),
    )
    val sorted = (quickReplies.filter { it.category == "رفض" } + quickReplies.filter { it.category != "رفض" })
        .distinctBy { it.body.trim() }
        .ifEmpty { defaultRejectReplies }
        .take(5)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PanelCardColor),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("رفض المكالمة برسالة جاهزة", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("اضغط على الرسالة للرفض والإرسال فوراً", color = Color(0xFFDDC5BE), style = MaterialTheme.typography.labelSmall)
                }
                androidx.compose.material3.TextButton(onClick = onDismiss) {
                    Text("إغلاق", color = Color(0xFFFFC9B9))
                }
            }
            sorted.forEach { qr ->
                Surface(
                    onClick = { onSelect(qr.body) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(qr.body, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
internal fun InCallNotePanel(
    quickNote: String,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit = {},
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("incall_note_panel"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PanelCardColor),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ملاحظة سريعة", color = Color(0xFFFFC9B9), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color(0xFFFFC9B9))
                }
            }
            OutlinedTextField(
                value = quickNote,
                onValueChange = onNoteChange,
                label = { Text("ملاحظة أثناء المكالمة", color = Color(0xFFE0C8C0)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onSave,
                modifier = Modifier.align(Alignment.End),
            ) { Text("حفظ الملاحظة") }
        }
    }
}

@Composable
internal fun InCallDtmfPanel(
    dtmfInput: String,
    onBackspace: () -> Unit,
    onClear: () -> Unit = {},
    onDigit: (Char) -> Unit,
    onDismiss: () -> Unit = {},
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("incall_dtmf_panel"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PanelCardColor),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("لوحة الأرقام (نغمات DTMF)", color = Color(0xFFFFC9B9), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color(0xFFFFC9B9))
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (dtmfInput.isEmpty()) "اضغط الأرقام لإرسال النغمة" else ArabicPhoneUtils.formatLtr(dtmfInput),
                        color = if (dtmfInput.isEmpty()) Color(0xFFDDC5BE) else Color.White,
                        fontSize = if (dtmfInput.isEmpty()) 14.sp else 22.sp,
                        fontWeight = if (dtmfInput.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    if (dtmfInput.isNotEmpty()) {
                        IconButton(onClick = onBackspace) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "حذف", tint = Color.White)
                        }
                        IconButton(onClick = onClear) {
                            Icon(Icons.Default.Close, contentDescription = "مسح الكل", tint = Color(0xFFFFC9B9))
                        }
                    }
                }
            }
            val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'), listOf('*', '0', '#'))
            rows.forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(vertical = 2.dp)) {
                    r.forEach { d ->
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { onDigit(d) }
                                .testTag("incall_dtmf_key_$d"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(d.toString(), color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InCallCalcPanel(
    calcExpr: String,
    calcResult: String,
    onKeyPress: (String) -> Unit,
    onDismiss: () -> Unit = {},
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("incall_calc_panel"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PanelCardColor),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("آلة حاسبة سريعة", color = Color(0xFFFFC9B9), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color(0xFFFFC9B9))
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), horizontalAlignment = Alignment.End) {
                    if (calcExpr.isNotBlank() && calcResult.isNotBlank()) {
                        Text(
                            ArabicPhoneUtils.formatLtr(calcExpr),
                            color = Color(0xFFDDC5BE),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                    Text(
                        ArabicPhoneUtils.formatLtr(calcResult.ifBlank { calcExpr.ifBlank { "0" } }),
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            val calcRows = listOf(
                listOf("C", "⌫", "÷", "×"),
                listOf("7", "8", "9", "-"),
                listOf("4", "5", "6", "+"),
                listOf("1", "2", "3", "="),
                listOf("0", ".", "00", ""),
            )
            calcRows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { key ->
                        if (key.isEmpty()) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            Surface(
                                onClick = { onKeyPress(key) },
                                shape = RoundedCornerShape(12.dp),
                                color = when (key) {
                                    "=" -> SalmonPrimary
                                    "÷", "×", "-", "+", "C", "⌫" -> SalmonPrimary.copy(alpha = 0.32f)
                                    else -> Color.White.copy(alpha = 0.1f)
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("incall_calc_key_$key"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(key, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
internal fun InCallScriptPanel(
    callScripts: List<CallScriptEntity>,
    onDismiss: () -> Unit = {},
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("incall_script_panel"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PanelCardColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "نصوص المكالمة الجاهزة",
                    color = Color(0xFFFFC9B9),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color(0xFFFFC9B9))
                }
            }
            if (callScripts.isEmpty()) {
                Text(
                    "لا توجد نصوص محفوظة بعد. أضفها من المجموعات والنصوص.",
                    color = Color(0xFFDDC5BE),
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                callScripts.take(4).forEach { sc ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(sc.title, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(sc.body, color = Color(0xFFEBD8D2), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InCallActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    buttonSizeDp: Int = 62,
    onClick: () -> Unit,
) {
    val sizeDp = buttonSizeDp.coerceIn(48, 84).dp
    val iconDp = (buttonSizeDp.coerceIn(48, 84) * 0.42f).dp
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(CircleShape)
                .background(if (active) Color.White else Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF2B1712) else Color.White,
                modifier = Modifier.size(iconDp),
            )
        }
        Text(
            text = label,
            color = Color(0xFFEBD8D2),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun evalSimpleExpression(raw: String): String {
    val expr = raw.replace('×', '*').replace('÷', '/').replace(" ", "")
        .trimEnd('+', '-', '*', '/', '.')
    if (expr.isBlank()) return ""
    var pos = 0
    fun parseNumber(): Double? {
        val start = pos
        var hasDot = false
        while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) {
            if (expr[pos] == '.') {
                if (hasDot) return null
                hasDot = true
            }
            pos++
        }
        if (pos == start || expr.substring(start, pos) == ".") return null
        return expr.substring(start, pos).toDoubleOrNull()
    }
    fun parseFactor(): Double? = when {
        pos < expr.length && expr[pos] == '-' -> { pos++; parseFactor()?.let { -it } }
        pos < expr.length && expr[pos] == '+' -> { pos++; parseFactor() }
        else -> parseNumber()
    }
    fun parseTerm(): Double? {
        var acc = parseFactor() ?: return null
        while (pos < expr.length && (expr[pos] == '*' || expr[pos] == '/')) {
            val op = expr[pos++]
            val rhs = parseFactor() ?: return null
            if (op == '/' && rhs == 0.0) return Double.NaN
            acc = if (op == '*') acc * rhs else acc / rhs
        }
        return acc
    }
    val total = runCatching {
        var acc = parseTerm() ?: return@runCatching null
        while (pos < expr.length && (expr[pos] == '+' || expr[pos] == '-')) {
            val op = expr[pos++]
            val rhs = parseTerm() ?: return@runCatching null
            acc = if (op == '+') acc + rhs else acc - rhs
        }
        if (pos != expr.length) null else acc
    }.getOrNull() ?: return "خطأ"
    if (!total.isFinite()) return "خطأ"
    val cleanTotal = if (total == 0.0) 0.0 else total
    return if (cleanTotal % 1.0 == 0.0 && kotlin.math.abs(cleanTotal) <= Long.MAX_VALUE.toDouble()) {
        cleanTotal.toLong().toString()
    } else {
        String.format(Locale.US, "%.6f", cleanTotal).trimEnd('0').trimEnd('.')
    }
}

