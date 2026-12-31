package com.example.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.call.AutoRecordMode
import com.example.call.CallRecordingPolicy
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.ui.components.LtrPhoneText
import com.example.util.ArabicPhoneUtils

@Composable
internal fun AutoCallRecordRulesCard(
    settings: AppSettings,
    allContacts: List<ContactEntry>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val activeMode = remember(settings.autoCallRecordMode) {
        AutoRecordMode.fromKey(settings.autoCallRecordMode)
    }
    val isIncludeList = activeMode == AutoRecordMode.ONLY_LISTED
    val rawList = if (isIncludeList) settings.autoRecordIncludeCsv else settings.autoRecordExcludeCsv
    val savedNumbers = remember(rawList) { CallRecordingPolicy.parseNumberList(rawList) }
    var manualNumber by remember { mutableStateOf("") }
    var showContactPicker by remember { mutableStateOf(false) }

    fun saveList(nextRaw: String) {
        onUpdateSettings {
            if (isIncludeList) it.copy(autoRecordIncludeCsv = nextRaw)
            else it.copy(autoRecordExcludeCsv = nextRaw)
        }
    }

    fun addNumberSafe(raw: String) {
        val clean = raw.trim()
        if (ArabicPhoneUtils.digitsOnly(clean).isEmpty()) {
            onShowMessage("أدخل رقم هاتف صحيحاً أولاً")
            return
        }
        val next = CallRecordingPolicy.addNumber(rawList, clean)
        saveList(next)
        manualNumber = ""
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsGroupedCard {
            AutoRecordMode.entries.forEachIndexed { idx, mode ->
                val selected = activeMode == mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { onUpdateSettings { it.copy(autoCallRecordMode = mode.key) } }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("auto_record_mode_${mode.key}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onUpdateSettings { it.copy(autoCallRecordMode = mode.key) } },
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = mode.labelAr,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) settingsAccent() else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = mode.subtitleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (selected) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "محدد",
                            tint = settingsAccent(),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (idx < AutoRecordMode.entries.lastIndex) SettingsRowDivider()
            }
        }

        if (activeMode == AutoRecordMode.ONLY_LISTED || activeMode == AutoRecordMode.ALL_EXCEPT) {
            SettingsGroupedCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (isIncludeList) {
                            "قائمة الأرقام المطلوب تسجيلها (${savedNumbers.size})"
                        } else {
                            "قائمة الأرقام المستثناة من التسجيل (${savedNumbers.size})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = manualNumber,
                            onValueChange = { manualNumber = it },
                            placeholder = { Text("أدخل رقماً لإضافته...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("auto_record_number_input"),
                        )
                        FilledTonalButton(
                            onClick = { addNumberSafe(manualNumber) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 52.dp).testTag("auto_record_add_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "إضافة رقم", modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة")
                        }
                    }
                    OutlinedButton(
                        onClick = { showContactPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auto_record_pick_contact_btn"),
                    ) {
                        Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("اختيار من جهات الاتصال")
                    }

                    if (savedNumbers.isEmpty()) {
                        Text(
                            text = if (isIncludeList) {
                                "لم تُضف أرقام بعد — لن يتم التسجيل تلقائياً لأي مكالمة حتى تضيف رقماً."
                            } else {
                                "لا توجد أرقام مستثناة بعد — سيتم تسجيل جميع المكالمات تلقائياً."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            savedNumbers.forEachIndexed { idx, num ->
                                val matchedName = remember(num, allContacts) {
                                    allContacts.firstOrNull { c ->
                                        ArabicPhoneUtils.numbersMatch(c.primaryNumber, num) ||
                                            c.numbers.any { ArabicPhoneUtils.numbersMatch(it.number, num) }
                                    }?.displayName
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Phone,
                                        contentDescription = null,
                                        tint = if (isIncludeList) SettingsBadgeColors.Green else SettingsBadgeColors.Orange,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (!matchedName.isNullOrBlank()) {
                                            Text(
                                                text = matchedName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        LtrPhoneText(
                                            number = num,
                                            style = if (matchedName.isNullOrBlank()) {
                                                MaterialTheme.typography.bodyMedium
                                            } else {
                                                MaterialTheme.typography.labelSmall
                                            },
                                            color = if (matchedName.isNullOrBlank()) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    IconButton(
                                        onClick = { saveList(CallRecordingPolicy.removeNumber(rawList, num)) },
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "إزالة الرقم",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                if (idx < savedNumbers.lastIndex) SettingsRowDivider()
                            }
                        }
                    }
                }
            }
        }
    }

    if (showContactPicker) {
        ContactNumberPickerDialog(
            contacts = allContacts,
            alreadyAdded = savedNumbers,
            onDismiss = { showContactPicker = false },
            onToggleContact = { num ->
                val exists = savedNumbers.any { ArabicPhoneUtils.numbersMatch(it, num) }
                val next = if (exists) {
                    CallRecordingPolicy.removeNumber(rawList, num)
                } else {
                    CallRecordingPolicy.addNumber(rawList, num)
                }
                saveList(next)
            },
        )
    }
}

@Composable
private fun ContactNumberPickerDialog(
    contacts: List<ContactEntry>,
    alreadyAdded: List<String>,
    onDismiss: () -> Unit,
    onToggleContact: (String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(contacts, search) {
        contacts
            .filter { it.primaryNumber.isNotBlank() }
            .filter { c ->
                search.isBlank() ||
                    ArabicPhoneUtils.matchesQuery(search, c.displayName, c.primaryNumber, c.organization)
            }
            .take(80)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اختر جهات الاتصال", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث بالاسم أو الرقم...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isEmpty()) {
                    Text(
                        "لا توجد جهات اتصال مطابقة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(filtered, key = { it.id }) { c ->
                            val isSelected = alreadyAdded.any { ArabicPhoneUtils.numbersMatch(it, c.primaryNumber) }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) settingsAccent().copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clickable { onToggleContact(c.primaryNumber) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            c.displayName.ifBlank { c.primaryNumber },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        LtrPhoneText(
                                            number = c.primaryNumber,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "مضاف",
                                            tint = settingsAccent(),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("تم") }
        },
    )
}
