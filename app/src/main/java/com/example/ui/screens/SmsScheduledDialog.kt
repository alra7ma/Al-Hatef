package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScheduleSend
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.system.ScheduledSmsItem
import com.example.system.ScheduledSmsScheduler
import com.example.system.ScheduledSmsStore
import com.example.ui.components.appFilterChipColors
import com.example.util.ArabicPhoneUtils
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SmsScheduledDialog(
    initialAddress: String,
    initialBody: String,
    defaultSim: Int,
    sim1Label: String,
    sim2Label: String,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val store = remember(context) { ScheduledSmsStore(context) }
    var items by remember { mutableStateOf(store.loadAll()) }
    var address by remember { mutableStateOf(initialAddress) }
    var body by remember { mutableStateOf(initialBody) }
    var delayChoice by remember { mutableIntStateOf(15) } // 15m, 60m, 180m, -1=tomorrow 9am
    var simSlot by remember { mutableIntStateOf(defaultSim.coerceIn(0, 2)) }

    fun computeTargetTimeMs(): Long {
        if (delayChoice > 0) return System.currentTimeMillis() + delayChoice.toLong() * 60_000L
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.ScheduleSend, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("الرسائل المجدولة (${items.size})")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("رقم المستلم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("scheduled_sms_number_input"),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("نص الرسالة") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("scheduled_sms_body_input"),
                )
                Text("موعد الإرسال", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(15 to "بعد 15 د", 60 to "بعد ساعة", 180 to "بعد 3 ساعات", -1 to "غداً 9 ص").forEach { (valMin, label) ->
                        FilterChip(
                            selected = delayChoice == valMin,
                            onClick = { delayChoice = valMin },
                            label = { Text(label) },
                            colors = appFilterChipColors(),
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "تلقائي", 1 to sim1Label.take(10), 2 to sim2Label.take(10)).forEach { (slot, label) ->
                        FilterChip(
                            selected = simSlot == slot,
                            onClick = { simSlot = slot },
                            label = { Text(label) },
                            colors = appFilterChipColors(),
                        )
                    }
                }
                Button(
                    onClick = {
                        val cleanNum = ArabicPhoneUtils.cleanDialInput(address).ifBlank { address.trim() }
                        if (cleanNum.isBlank() || body.isBlank()) {
                            onShowMessage("أدخل رقم المستلم ونص الرسالة")
                            return@Button
                        }
                        val created = store.add(cleanNum, body, computeTargetTimeMs(), simSlot)
                        val scheduled = ScheduledSmsScheduler.schedule(context, created)
                        items = store.loadAll()
                        body = ""
                        onShowMessage(
                            if (scheduled) "تمت جدولة الرسالة بنجاح"
                            else "حُفظت الرسالة لكن تعذر ضبط المنبّه — تحقّق من الأذونات وإعدادات البطارية",
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("scheduled_sms_add_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ScheduleSend, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة إلى الجدولة")
                }

                if (items.isNotEmpty()) {
                    HorizontalDivider()
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 170.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(items, key = { it.id }) { item: ScheduledSmsItem ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ArabicPhoneUtils.formatLtr(item.address), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(item.body, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            ArabicPhoneUtils.formatDateTime(item.scheduledAtMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(onClick = {
                                        ScheduledSmsScheduler.cancel(context, item.id)
                                        store.remove(item.id)
                                        items = store.loadAll()
                                        onShowMessage("تم إلغاء الرسالة المجدولة")
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "إلغاء الجدولة")
                                    }
                                }
                            }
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
