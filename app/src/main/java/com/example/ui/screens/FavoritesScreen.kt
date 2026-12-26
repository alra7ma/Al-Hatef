package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.EmergencyCardEntity
import com.example.data.local.SpeedDialEntity
import com.example.data.model.AppSettings
import com.example.data.model.CallLogEntry
import com.example.data.model.CallStats
import com.example.data.model.ContactEntry
import com.example.ui.components.ContactAvatar
import com.example.ui.components.EmptyCallsIllustration
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.FavoriteGold
import com.example.util.ArabicPhoneUtils

@Composable
fun FavoritesScreen(
    contacts: List<ContactEntry>,
    callLogs: List<CallLogEntry> = emptyList(),
    speedDial: List<SpeedDialEntity>,
    stats: CallStats,
    emergencyCard: EmergencyCardEntity?,
    settings: AppSettings,
    onCall: (String, Int) -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
    onSaveSpeedDial: (Int, Int, String, String) -> Unit,
    onDeleteSpeedDial: (String) -> Unit = {},
    onOpenEmergency: () -> Unit,
) {
    val favorites = remember(contacts) { contacts.filter { it.isStarred && !it.isVaulted && !it.isArchived } }
    val birthdays = remember(contacts) { contacts.filter { it.birthday.isNotBlank() } }
    val dueReconnect = remember(contacts, callLogs) {
        val now = System.currentTimeMillis()
        val lastCallBySuffix = HashMap<String, Long>(callLogs.size)
        for (log in callLogs) {
            val k = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
            if (k.length >= 7) {
                val prev = lastCallBySuffix[k] ?: 0L
                if (log.timestamp > prev) lastCallBySuffix[k] = log.timestamp
            }
        }
        contacts.filter { c ->
            if (c.periodicDays <= 0) return@filter false
            val k = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
            val last = if (k.length >= 7) lastCallBySuffix[k] ?: 0L else 0L
            (now - last) >= c.periodicDays * 86_400_000L
        }
    }
    var speedPage by remember { mutableIntStateOf(1) }
    val speedMap = remember(speedDial, speedPage) { speedDial.filter { it.page == speedPage }.associateBy { it.slot } }

    var editingSlot by remember { mutableIntStateOf(-1) }
    var sdLabel by remember { mutableStateOf("") }
    var sdPhone by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 10.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("المفضلة والطلب السريع", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Icon(Icons.Default.Star, contentDescription = null, tint = FavoriteGold)
            }
        }

        // Elderly / Quick SOS Banner
        item {
            Card(
                onClick = onOpenEmergency,
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = CallMissedRed.copy(alpha = 0.12f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(shape = RoundedCornerShape(14.dp), color = CallMissedRed, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.LocalHospital, contentDescription = null, tint = Color.White)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("بطاقة الطوارئ الطبية SOS", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (emergencyCard?.contact1Phone?.isNotBlank() == true) "جهة الطوارئ: ${emergencyCard.contact1Name}"
                            else "أضف فصيلة الدم وأرقام العائلة للطوارئ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (emergencyCard?.contact1Phone?.isNotBlank() == true) {
                        Button(
                            onClick = { onCall(emergencyCard.contact1Phone, 0) },
                            colors = ButtonDefaults.buttonColors(containerColor = CallMissedRed),
                        ) { Text("اتصال") }
                    }
                }
            }
        }

        // Favorites Grid / Cards
        if (favorites.isNotEmpty()) {
            item { SectionHeaderRow("جهات الاتصال المفضلة (${favorites.size})") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favorites, key = { it.id }) { c ->
                        Card(
                            onClick = { onCall(c.primaryNumber, c.preferredSim) },
                            modifier = Modifier.width(if (settings.elderlyMode) 150.dp else 118.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ContactAvatar(c.displayName, c.photoUri, size = if (settings.elderlyMode) 68.dp else 54.dp, isStarred = true)
                                Text(c.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Surface(
                                    onClick = { onOpenContact(c) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text("التفاصيل", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                EmptyCallsIllustration(
                    title = "لا توجد مفضلة بعد",
                    subtitle = "ميّز أقرب الأشخاص إليك بنجمة من تطبيق الأسماء ليظهروا هنا للاتصال بلمسة واحدة.",
                )
            }
        }

        // Birthdays
        if (birthdays.isNotEmpty()) {
            item { SectionHeaderRow("أعياد الميلاد والمناسبات") }
            items(birthdays, key = { "bd_${it.id}" }) { c ->
                Card(
                    onClick = { onOpenContact(c) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.displayName, style = MaterialTheme.typography.titleSmall)
                            Text("التاريخ: ${c.birthday}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onCall(c.primaryNumber, c.preferredSim) }) {
                            Icon(Icons.Default.Call, contentDescription = "تهنئة", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Most Contacted
        if (stats.topContacts.isNotEmpty()) {
            item { SectionHeaderRow("الأكثر تواصلاً") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(stats.topContacts.take(6), key = { it.first }) { (label, pair) ->
                        val resolvedNumber = remember(label, contacts, callLogs) {
                            contacts.firstOrNull { it.displayName == label }?.primaryNumber
                                ?: callLogs.firstOrNull { it.cachedName == label }?.number
                                ?: ArabicPhoneUtils.looksLikePhoneNumber(label)
                                ?: label
                        }
                        val resolvedSim = remember(resolvedNumber, contacts) {
                            contacts.firstOrNull { ArabicPhoneUtils.numbersMatch(it.primaryNumber, resolvedNumber) }?.preferredSim
                                ?: settings.defaultSim
                        }
                        Card(
                            onClick = { onCall(resolvedNumber, resolvedSim) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ContactAvatar(label, size = 38.dp)
                                Column {
                                    Text(label.take(14), style = MaterialTheme.typography.titleSmall)
                                    Text("${pair.first} مكالمة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Periodic Reconnect Reminders
        if (dueReconnect.isNotEmpty()) {
            item { SectionHeaderRow("حان وقت التواصل معهم (${dueReconnect.size})") }
            items(dueReconnect, key = { "rc_${it.id}" }) { c ->
                Card(
                    onClick = { onCall(c.primaryNumber, c.preferredSim) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("تذكير كل ${c.periodicDays} أيام", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onCall(c.primaryNumber, c.preferredSim) }) {
                            Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Speed Dial Slots 1-9 (3 Pages = 27 Slots!)
        item { SectionHeaderRow("اختصارات الطلب السريع (صفحة $speedPage / 3)") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..3).forEach { p ->
                    FilterChip(selected = speedPage == p, onClick = { speedPage = p }, label = { Text("صفحة $p") })
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { slot ->
                            val sd = speedMap[slot]
                            Card(
                                onClick = {
                                    if (sd != null) onCall(sd.phoneNumber, settings.defaultSim)
                                    else {
                                        editingSlot = slot
                                        sdLabel = ""
                                        sdPhone = ""
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (sd != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(slot.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        if (sd != null) {
                                            IconButton(
                                                onClick = {
                                                    editingSlot = slot
                                                    sdLabel = sd.label
                                                    sdPhone = sd.phoneNumber
                                                },
                                                modifier = Modifier.size(48.dp),
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "تعديل", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    if (sd != null) {
                                        Text(sd.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    } else {
                                        Icon(Icons.Default.Add, contentDescription = "إضافة", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (editingSlot in 1..9) {
        val existingKey = "${speedPage}_$editingSlot"
        val hasExisting = speedMap[editingSlot] != null
        AlertDialog(
            onDismissRequest = { editingSlot = -1 },
            title = { Text("ضبط الطلب السريع — صفحة $speedPage زر $editingSlot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sdLabel, onValueChange = { sdLabel = it }, label = { Text("الاسم المختصر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sdPhone, onValueChange = { sdPhone = it }, label = { Text("رقم الهاتف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (sdPhone.isNotBlank()) onSaveSpeedDial(speedPage, editingSlot, sdLabel, sdPhone)
                    editingSlot = -1
                }) { Text("حفظ") }
            },
            dismissButton = {
                Row {
                    if (hasExisting) {
                        TextButton(onClick = { onDeleteSpeedDial(existingKey); editingSlot = -1 }) { Text("حذف", color = CallMissedRed) }
                    }
                    TextButton(onClick = { editingSlot = -1 }) { Text("إلغاء") }
                }
            },
        )
    }
}
