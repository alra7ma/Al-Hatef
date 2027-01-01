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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CallNoteEntity
import com.example.ui.components.AppCardShape
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.appCardBorder
import com.example.ui.screens.ToolsSubScreenScaffold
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
