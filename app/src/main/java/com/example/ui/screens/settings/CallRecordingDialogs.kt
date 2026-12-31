package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.call.CallRecordingItem
import com.example.call.CallRecordingLibraryHelper
import com.example.call.CallRecordingPolicy
import com.example.call.RecordingQuality
import com.example.util.ArabicPhoneUtils

@Composable
internal fun ConfirmDeleteRecordingDialog(
    items: List<CallRecordingItem>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val starredCount = remember(items) { items.count { it.isStarred } }
    val title = if (items.size == 1) "حذف التسجيل؟" else "حذف ${items.size} تسجيلات؟"
    val body = buildString {
        if (items.size == 1) {
            append("سيتم حذف «${items.first().displayName}» نهائياً ولا يمكن التراجع.")
        } else {
            append("سيتم حذف ${items.size} تسجيلات محددة نهائياً ولا يمكن التراجع.")
        }
        if (starredCount > 0) {
            append("\n\nتنبيه: يوجد $starredCount تسجيل مميّز بنجمة (محمي) ضمن الحذف.")
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = SettingsBadgeColors.Red, contentColor = Color.White),
            ) { Text("حذف نهائياً") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
internal fun EditRecordingMetaDialog(
    item: CallRecordingItem,
    onDismiss: () -> Unit,
    onSave: (title: String, note: String) -> Unit,
) {
    var title by remember(item.id) { mutableStateOf(item.displayName) }
    var note by remember(item.id) { mutableStateOf(item.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اسم التسجيل والملاحظة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان العرض") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة المكالمة (اختياري)") },
                    placeholder = { Text("اكتب ملخصاً مهماً لتتذكّره لاحقاً...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.ifBlank { item.displayName }, note) },
                colors = ButtonDefaults.buttonColors(containerColor = settingsAccent(), contentColor = Color.White),
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
internal fun RecordingDetailsDialog(
    item: CallRecordingItem,
    onDismiss: () -> Unit,
) {
    val directionLabel = when (item.direction) {
        "INCOMING" -> "مكالمة واردة"
        "OUTGOING" -> "مكالمة صادرة"
        "MANUAL" -> "تسجيل يدوي"
        else -> "غير محدد"
    }
    val qualityLabel = if (item.qualityKey.isNotBlank()) RecordingQuality.fromKey(item.qualityKey).labelAr else "—"
    val formatBadge = CallRecordingPolicy.formatBadgeForExtension(item.extension)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تفاصيل التسجيل", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("الاسم", item.displayName)
                if (item.phoneNumber.isNotBlank()) DetailRow("الرقم", ArabicPhoneUtils.formatLtr(item.phoneNumber))
                DetailRow("النوع", directionLabel)
                DetailRow("الصيغة", "$formatBadge (.${item.extension})")
                DetailRow("الجودة", qualityLabel)
                if (item.sourceLabel.isNotBlank()) DetailRow("المصدر", item.sourceLabel)
                DetailRow("المدة", ArabicPhoneUtils.formatDuration(item.durationSec))
                DetailRow("الحجم", ArabicPhoneUtils.formatLtr(CallRecordingLibraryHelper.formatSizeLabel(item.sizeKb)))
                DetailRow("التاريخ", ArabicPhoneUtils.formatDateTime(item.timestampMs))
                DetailRow("مكان الحفظ", if (item.isExternalFolder) "مجلد خارجي مختار" else "ذاكرة التطبيق الداخلية")
                DetailRow("الحماية", if (item.isStarred) "مميّز بنجمة (محمي من الحذف التلقائي)" else "عادي")
                if (item.note.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("الملاحظة:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(item.note, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
