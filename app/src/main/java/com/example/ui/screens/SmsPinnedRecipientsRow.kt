package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactEntry
import com.example.data.prefs.SMS_QUICK_SLOTS_COUNT
import com.example.data.prefs.SmsQuickSlot
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.tapOrLongPress750
import java.io.File

@Composable
internal fun SmsPinnedRecipientsRow(
    slots: List<SmsQuickSlot>,
    contacts: List<ContactEntry>,
    onOpenThread: (String) -> Unit,
    onSaveSlot: (index: Int, name: String, phone: String, photoUri: String) -> Unit,
    onSwapSlots: (fromIndex: Int, toIndex: Int) -> Unit,
    onClearSlot: (index: Int) -> Unit,
) {
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "المستلمون السريعون (6)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "ضغط مطول للتعديل والترتيب",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(slots, key = { idx, s -> "quick_slot_${idx}_${s.phone}" }) { idx, slot ->
                val isEmpty = slot.isEmpty
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .tapOrLongPress750(
                            onClick = {
                                if (isEmpty || slot.phone.isBlank()) editingIndex = idx
                                else onOpenThread(slot.phone)
                            },
                            onLongPress = { editingIndex = idx },
                        )
                        .padding(vertical = 4.dp)
                        .testTag("sms_quick_slot_$idx"),
                ) {
                    if (isEmpty) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.size(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "إضافة مستلم سريع",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    } else {
                        val label = slot.name.ifBlank { slot.phone }
                        Box(contentAlignment = Alignment.BottomEnd) {
                            ContactAvatar(
                                name = label,
                                photoUri = slot.photoUri.ifBlank { null },
                                size = 52.dp,
                            )
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isEmpty) "خانة ${idx + 1}" else slot.name.ifBlank { slot.phone },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isEmpty) FontWeight.Normal else FontWeight.SemiBold,
                        color = if (isEmpty) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    val targetIdx = editingIndex
    if (targetIdx != null && targetIdx in slots.indices) {
        SmsQuickSlotEditorDialog(
            slotIndex = targetIdx,
            current = slots[targetIdx],
            contacts = contacts,
            onDismiss = { editingIndex = null },
            onSave = { name, phone, photoUri ->
                onSaveSlot(targetIdx, name, phone, photoUri)
                editingIndex = null
            },
            onMovePrev = if (targetIdx > 0) {
                {
                    onSwapSlots(targetIdx, targetIdx - 1)
                    editingIndex = targetIdx - 1
                }
            } else null,
            onMoveNext = if (targetIdx < SMS_QUICK_SLOTS_COUNT - 1) {
                {
                    onSwapSlots(targetIdx, targetIdx + 1)
                    editingIndex = targetIdx + 1
                }
            } else null,
            onClear = {
                onClearSlot(targetIdx)
                editingIndex = null
            },
        )
    }
}

@Composable
private fun SmsQuickSlotEditorDialog(
    slotIndex: Int,
    current: SmsQuickSlot,
    contacts: List<ContactEntry>,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, photoUri: String) -> Unit,
    onMovePrev: (() -> Unit)?,
    onMoveNext: (() -> Unit)?,
    onClear: () -> Unit,
) {
    val context = LocalContext.current
    var name by remember(slotIndex, current) { mutableStateOf(current.name) }
    var phone by remember(slotIndex, current) { mutableStateOf(current.phone) }
    var photoUri by remember(slotIndex, current) { mutableStateOf(current.photoUri) }
    var showContactPicker by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val persisted = copySlotImageToInternal(context, slotIndex, uri)
            photoUri = persisted ?: uri.toString()
        }
    }

    if (showContactPicker) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(contacts, search) {
            val q = search.trim().lowercase()
            contacts.filter {
                !it.isVaulted && (q.isEmpty() || it.displayName.lowercase().contains(q) || it.primaryNumber.contains(q))
            }.take(40)
        }
        AlertDialog(
            onDismissRequest = { showContactPicker = false },
            title = { Text("اختر جهة اتصال") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("ابحث بالاسم أو الرقم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        items(filtered, key = { it.id }) { c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        name = c.displayName
                                        phone = c.primaryNumber
                                        if (photoUri.isBlank() && !c.photoUri.isNullOrBlank()) {
                                            photoUri = c.photoUri
                                        }
                                        showContactPicker = false
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ContactAvatar(c.displayName, c.photoUri, size = 36.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    LtrPhoneText(c.primaryNumber, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showContactPicker = false }) { Text("إغلاق") }
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تخصيص الخانة ${slotIndex + 1}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ContactAvatar(name.ifBlank { phone.ifBlank { "${slotIndex + 1}" } }, photoUri.ifBlank { null }, size = 56.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" اختيار صورة", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showContactPicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" من الأسماء", maxLines = 1)
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("الاسم المعروض") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("الترتيب:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { onMovePrev?.invoke() }, enabled = onMovePrev != null) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "تقديم")
                        }
                        IconButton(onClick = { onMoveNext?.invoke() }, enabled = onMoveNext != null) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "تأخير")
                        }
                        if (!current.isEmpty) {
                            IconButton(onClick = onClear) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "تفريغ الخانة", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() || phone.isNotBlank(),
                onClick = { onSave(name, phone, photoUri) },
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

private fun copySlotImageToInternal(context: Context, slotIndex: Int, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "sms_slots").apply { mkdirs() }
    val dest = File(dir, "slot_${slotIndex}_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    }
    if (dest.exists() && dest.length() > 0L) Uri.fromFile(dest).toString() else null
}.getOrNull()
