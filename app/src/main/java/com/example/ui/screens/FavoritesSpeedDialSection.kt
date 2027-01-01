package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SpeedDialEntity
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.appCardBorder
import com.example.ui.components.tapOrLongPress750
import com.example.ui.theme.CallMissedRed
import com.example.util.ArabicPhoneUtils

internal fun LazyListScope.favoritesSpeedDialItems(
    pageNames: List<String>,
    speedPage: Int,
    speedMap: Map<Int, SpeedDialEntity>,
    contactsBySuffix: Map<String, ContactEntry>,
    settings: AppSettings,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onRequestRenamePage: (Int) -> Unit,
    onRequestDeletePage: (Int) -> Unit,
    onCall: (String, Int) -> Unit,
    onEditSlot: (Int, SpeedDialEntity?) -> Unit,
) {
    val maxPages = pageNames.size
    val currentTitle = pageNames.getOrNull(speedPage - 1) ?: "صفحة $speedPage"

    item(key = "sd_header") {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "الطلب السريع",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onRequestRenamePage(speedPage) },
                    modifier = Modifier.testTag("rename_fav_page_btn"),
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "تغيير اسم الصفحة",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (maxPages > 1) {
                    IconButton(
                        onClick = { onRequestDeletePage(speedPage) },
                        modifier = Modifier.testTag("delete_fav_page_btn"),
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "حذف الصفحة",
                            tint = CallMissedRed,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Text(
                text = "$currentTitle • $speedPage من $maxPages • اضغط مطولاً للتعديل",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    item(key = "sd_pages_row") {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(pageNames.indices.toList(), key = { "page_$it" }) { idx ->
                val pageNum = idx + 1
                val selected = speedPage == pageNum
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPage(pageNum) },
                    label = { Text(pageNames[idx], maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("fav_page_chip_$pageNum"),
                )
            }
            if (maxPages < 10) {
                item(key = "add_page_btn") {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onAddPage,
                        modifier = Modifier.size(48.dp).testTag("add_fav_page_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "إضافة صفحة جديدة",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "sd_grid") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { slot ->
                        val sd = speedMap[slot]
                        val sdContact = sd?.let { s ->
                            val k = ArabicPhoneUtils.digitsOnly(s.phoneNumber).takeLast(9)
                            if (k.length >= 7) contactsBySuffix[k] else null
                        }
                        SpeedDialSlotCard(
                            slot = slot,
                            entry = sd,
                            contact = sdContact,
                            onTap = {
                                if (sd != null) onCall(sd.phoneNumber, settings.defaultSim)
                                else onEditSlot(slot, null)
                            },
                            onLongPress = { onEditSlot(slot, sd) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedDialSlotCard(
    slot: Int,
    entry: SpeedDialEntity?,
    contact: ContactEntry?,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (entry != null) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = appCardBorder(alpha = if (entry != null) 0.55f else 0.35f),
        modifier = modifier
            .heightIn(min = 104.dp)
            .clip(RoundedCornerShape(18.dp))
            .tapOrLongPress750(onClick = onTap, onLongPress = onLongPress)
            .testTag("speed_dial_slot_$slot"),
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            Surface(
                shape = CircleShape,
                color = if (entry != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.size(22.dp).align(Alignment.TopStart),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = slot.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (entry != null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().align(Alignment.Center).padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (entry != null) {
                    ContactAvatar(
                        name = entry.label,
                        photoUri = contact?.photoUri,
                        size = 40.dp,
                    )
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    LtrPhoneText(
                        number = entry.phoneNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                } else {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "إضافة اختصار للزر $slot",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = "إضافة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun RenameFavoritePageDialog(
    pageNum: Int,
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(pageNum, initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تغيير اسم الصفحة $pageNum") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.replace(",", " ") },
                label = { Text("اسم الصفحة") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("rename_fav_page_input"),
            )
        },
        confirmButton = {
            Button(
                enabled = text.isNotBlank(),
                onClick = { onSave(text.trim()) },
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
internal fun DeleteFavoritePageDialog(
    pageNum: Int,
    pageName: String,
    shortcutCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حذف صفحة «$pageName»؟") },
        text = {
            val detail = if (shortcutCount > 0) {
                "تحتوي هذه الصفحة على $shortcutCount اختصار للطلب السريع. عند الحذف ستُزال هذه الاختصارات وتُعاد ترقيم الصفحات التالية تلقائياً."
            } else {
                "سيتم حذف الصفحة $pageNum وإعادة ترقيم الصفحات التالية تلقائياً."
            }
            Text(detail)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = CallMissedRed),
                modifier = Modifier.testTag("confirm_delete_fav_page_btn"),
            ) { Text("حذف الصفحة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
internal fun SpeedDialEditorDialog(
    pageName: String,
    slot: Int,
    hasExisting: Boolean,
    initialLabel: String,
    initialPhone: String,
    contacts: List<ContactEntry>,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: () -> Unit,
) {
    var label by remember(slot, initialLabel) { mutableStateOf(initialLabel) }
    var phone by remember(slot, initialPhone) { mutableStateOf(initialPhone) }
    var showPicker by remember { mutableStateOf(false) }
    var pendingMultiContact by remember { mutableStateOf<ContactEntry?>(null) }
    var search by remember { mutableStateOf("") }

    if (showPicker) {
        val normQ = remember(search) { ArabicPhoneUtils.normalizeArabicText(search) }
        val filtered = remember(contacts, normQ) {
            if (normQ.isBlank()) contacts.take(50)
            else contacts.filter {
                ArabicPhoneUtils.normalizeArabicText(it.displayName).contains(normQ) ||
                    it.primaryNumber.contains(search.trim())
            }.take(50)
        }
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("اختر جهة اتصال") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("بحث بالاسم أو الرقم") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(filtered, key = { it.id }) { c ->
                            Surface(
                                onClick = {
                                    if (com.example.ui.components.hasMultipleNumbers(c)) {
                                        pendingMultiContact = c
                                    } else {
                                        label = c.displayName
                                        phone = c.primaryNumber
                                        showPicker = false
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ContactAvatar(c.displayName, c.photoUri, size = 34.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            LtrPhoneText(c.primaryNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            extraNumbersLabel(c.numbers.size)?.let { lbl ->
                                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPicker = false }) { Text("إغلاق") } },
        )
        pendingMultiContact?.let { multi ->
            com.example.ui.components.PhoneNumberPickerSheet(
                contact = multi,
                action = com.example.ui.components.ContactNumberAction.SELECT,
                onPickNumber = { chosen ->
                    label = multi.displayName
                    phone = chosen
                    pendingMultiContact = null
                    showPicker = false
                },
                onDismiss = { pendingMultiContact = null },
            )
        }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الطلب السريع — $pageName (زر $slot)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اختيار من جهات الاتصال")
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("الاسم المختصر") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = phone.isNotBlank(),
                onClick = { onSave(label, phone) },
            ) { Text("حفظ") }
        },
        dismissButton = {
            Row {
                if (hasExisting) {
                    TextButton(onClick = onDelete) { Text("حذف", color = CallMissedRed) }
                }
                TextButton(onClick = onDismiss) { Text("إلغاء") }
            }
        },
    )
}
