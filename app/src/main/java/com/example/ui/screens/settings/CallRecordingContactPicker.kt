package com.example.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactEntry
import com.example.ui.components.LocalContactPhoto
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.appFilterChipColors
import com.example.util.ArabicPhoneUtils

internal data class SelectableContactNumber(
    val key: String,
    val displayName: String,
    val number: String,
    val label: String,
    val photoUri: String?,
    val organization: String,
)

private fun normalizeKey(number: String): String =
    ArabicPhoneUtils.digitsOnly(number).takeLast(9).ifBlank { number.trim() }

/**
 * Full multi-select contact picker for call recording Include/Exclude lists.
 * Supports multi-number contacts, Arabic-normalized search, Select All / Clear,
 * Selected-only filter, and conflict badges showing numbers in the opposite list.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MultiContactRecordingPickerDialog(
    isIncludeList: Boolean,
    contacts: List<ContactEntry>,
    initialSelectedNumbers: List<String>,
    oppositeListNumbers: List<String>,
    onDismiss: () -> Unit,
    onSaveSelection: (List<String>) -> Unit,
) {
    val accent = if (isIncludeList) SettingsBadgeColors.Green else SettingsBadgeColors.Orange
    val allSelectable = remember(contacts) {
        val out = ArrayList<SelectableContactNumber>()
        val seenKeys = HashSet<String>()
        contacts.sortedBy { it.displayName.lowercase() }.forEach { c ->
            val nums = if (c.numbers.isNotEmpty()) {
                c.numbers.map { it.number to it.typeLabel }
            } else if (c.primaryNumber.isNotBlank()) {
                listOf(c.primaryNumber to "")
            } else {
                emptyList()
            }
            nums.forEach { (num, lbl) ->
                val norm = normalizeKey(num)
                if (norm.isNotBlank() && seenKeys.add(norm)) {
                    out.add(
                        SelectableContactNumber(
                            key = norm,
                            displayName = c.displayName.ifBlank { num },
                            number = num.trim(),
                            label = if (nums.size > 1) lbl else "",
                            photoUri = c.photoUri,
                            organization = c.organization,
                        ),
                    )
                }
            }
        }
        out
    }

    val initialMap = remember(initialSelectedNumbers) {
        initialSelectedNumbers.associateBy { normalizeKey(it) }
    }
    val oppositeKeys = remember(oppositeListNumbers) {
        oppositeListNumbers.map { normalizeKey(it) }.toSet()
    }

    var selectedMap by remember(initialSelectedNumbers) { mutableStateOf(initialMap) }
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, SELECTED, UNSELECTED

    val filtered = remember(allSelectable, search, filterMode, selectedMap) {
        allSelectable.filter { entry ->
            val isSel = entry.key in selectedMap
            val modeOk = when (filterMode) {
                "SELECTED" -> isSel
                "UNSELECTED" -> !isSel
                else -> true
            }
            val qOk = search.isBlank() ||
                ArabicPhoneUtils.matchesQuery(search, entry.displayName, entry.number, entry.organization)
            modeOk && qOk
        }
    }

    val conflictCount = remember(selectedMap, oppositeKeys) {
        selectedMap.keys.count { it in oppositeKeys }
    }
    val allSelectableKeys = remember(allSelectable) { allSelectable.map { it.key }.toSet() }
    val manualOnlyCount = remember(selectedMap, allSelectableKeys) {
        selectedMap.keys.count { it !in allSelectableKeys }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isIncludeList) "تحديد جهات للتسجيل فقط" else "تحديد جهات للاستثناء",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                val manualSuffix = if (manualOnlyCount > 0) " (منها $manualOnlyCount يدوي)" else ""
                Text(
                    text = "تم تحديد ${selectedMap.size} رقم$manualSuffix • اضغط لحفظ الجميع دفعة واحدة",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث بالاسم أو الرقم...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("rec_picker_search"),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        "ALL" to "الكل (${allSelectable.size})",
                        "SELECTED" to "المحدد (${selectedMap.size})",
                        "UNSELECTED" to "غير محدد",
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filterMode == key,
                            onClick = { filterMode = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = appFilterChipColors(),
                            modifier = Modifier.testTag("rec_picker_filter_$key"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = {
                            val next = selectedMap.toMutableMap()
                            filtered.forEach { next[it.key] = it.number }
                            selectedMap = next
                        },
                        modifier = Modifier.testTag("rec_picker_select_all"),
                    ) {
                        Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحديد الكل", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = { selectedMap = emptyMap() },
                        enabled = selectedMap.isNotEmpty(),
                        modifier = Modifier.testTag("rec_picker_clear_all"),
                    ) {
                        Icon(Icons.Default.Deselect, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إلغاء الكل", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (conflictCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SettingsBadgeColors.Orange.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isIncludeList) {
                                "$conflictCount من الأرقام المحددة موجودة في «المستثنين» وسيتم نقلها تلقائياً إلى «التسجيل فقط» عند الحفظ."
                            } else {
                                "$conflictCount من الأرقام المحددة موجودة في «التسجيل فقط» وسيتم نقلها تلقائياً إلى «المستثنين» عند الحفظ."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SettingsBadgeColors.Orange,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = if (allSelectable.isEmpty()) {
                            "لا توجد جهات اتصال بأرقام هاتف متاحة حالياً."
                        } else {
                            "لا توجد جهات اتصال مطابقة للبحث أو التصفية."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 310.dp)) {
                        items(filtered, key = { it.key }) { item ->
                            val isSelected = item.key in selectedMap
                            val inOpposite = item.key in oppositeKeys
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) accent.copy(alpha = 0.12f) else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clickable {
                                        val next = selectedMap.toMutableMap()
                                        if (isSelected) next.remove(item.key) else next[item.key] = item.number
                                        selectedMap = next
                                    }
                                    .testTag("rec_picker_item_${item.key}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            val next = selectedMap.toMutableMap()
                                            if (checked) next[item.key] = item.number else next.remove(item.key)
                                            selectedMap = next
                                        },
                                    )
                                    PickerContactAvatar(
                                        name = item.displayName,
                                        photoUri = item.photoUri,
                                        accent = accent,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            LtrPhoneText(
                                                number = item.number,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (item.label.isNotBlank()) {
                                                Text(
                                                    text = "• ${item.label}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        if (inOpposite) {
                                            Text(
                                                text = if (isIncludeList) "موجود حالياً في المستثنين" else "موجود حالياً في التسجيل فقط",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SettingsBadgeColors.Orange,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveSelection(selectedMap.values.toList()) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("rec_picker_save_btn"),
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("حفظ (${selectedMap.size})", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
internal fun PickerContactAvatar(
    name: String,
    photoUri: String?,
    accent: Color,
) {
    Surface(
        modifier = Modifier.size(36.dp).clip(CircleShape),
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            val fallbackInitial: @Composable () -> Unit = {
                Text(
                    text = name.trim().firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            if (!photoUri.isNullOrBlank()) {
                LocalContactPhoto(
                    photoUri = photoUri,
                    contentDescription = name,
                    size = 36.dp,
                    modifier = Modifier.size(36.dp).clip(CircleShape),
                    fallback = fallbackInitial,
                )
            } else {
                fallbackInitial()
            }
        }
    }
}
