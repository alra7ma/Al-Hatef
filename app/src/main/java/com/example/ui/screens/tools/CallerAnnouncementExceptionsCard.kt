package com.example.ui.screens.tools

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
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.call.CallerAnnouncementHelper
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.ui.components.AppCardShape
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.appCardBorder
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.FavoriteGold
import com.example.util.ArabicPhoneUtils

@Composable
internal fun CallerAnnouncementExceptionsCard(
    settings: AppSettings,
    allContacts: List<ContactEntry>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    var pickerMode by remember { mutableStateOf<String?>(null) } // "NEVER" or "VIP"

    Card(
        shape = AppCardShape,
        border = appCardBorder(alpha = 0.45f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.announce_exceptions_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            ExceptionListBlock(
                title = stringResource(R.string.announce_vip_title),
                subtitle = stringResource(R.string.announce_vip_subtitle),
                tint = FavoriteGold,
                icon = Icons.Default.Star,
                csv = settings.announceAlwaysVipListCsv,
                allContacts = allContacts,
                tagPrefix = "announce_vip",
                onUpdateCsv = { next -> onUpdateSettings { it.copy(announceAlwaysVipListCsv = next) } },
                onPickContacts = { pickerMode = "VIP" },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ExceptionListBlock(
                title = stringResource(R.string.announce_never_title),
                subtitle = stringResource(R.string.announce_never_subtitle),
                tint = CallMissedRed,
                icon = Icons.Default.PersonOff,
                csv = settings.announceNeverListCsv,
                allContacts = allContacts,
                tagPrefix = "announce_never",
                onUpdateCsv = { next -> onUpdateSettings { it.copy(announceNeverListCsv = next) } },
                onPickContacts = { pickerMode = "NEVER" },
            )
        }
    }

    val activeMode = pickerMode
    if (activeMode != null) {
        val isVip = activeMode == "VIP"
        val currentCsv = if (isVip) settings.announceAlwaysVipListCsv else settings.announceNeverListCsv
        val currentList = remember(currentCsv) { CallerAnnouncementHelper.parseNumberList(currentCsv) }
        ExceptionContactPickerDialog(
            title = if (isVip) stringResource(R.string.announce_vip_title) else stringResource(R.string.announce_never_title),
            contacts = allContacts,
            selectedNumbers = currentList,
            onDismiss = { pickerMode = null },
            onToggleNumber = { num ->
                val exists = currentList.any { ArabicPhoneUtils.numbersMatch(it, num) }
                val next = if (exists) CallerAnnouncementHelper.removeNumber(currentCsv, num)
                else CallerAnnouncementHelper.addNumber(currentCsv, num)
                onUpdateSettings {
                    if (isVip) it.copy(announceAlwaysVipListCsv = next)
                    else it.copy(announceNeverListCsv = next)
                }
            },
        )
    }
}

@Composable
private fun ExceptionListBlock(
    title: String,
    subtitle: String,
    tint: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    csv: String,
    allContacts: List<ContactEntry>,
    tagPrefix: String,
    onUpdateCsv: (String) -> Unit,
    onPickContacts: () -> Unit,
) {
    val numbers = remember(csv) { CallerAnnouncementHelper.parseNumberList(csv) }
    var input by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("$title (${numbers.size})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("أدخل رقماً...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("${tagPrefix}_input"),
            )
            FilledTonalButton(
                onClick = {
                    val clean = input.trim()
                    if (ArabicPhoneUtils.digitsOnly(clean).isNotEmpty()) {
                        onUpdateCsv(CallerAnnouncementHelper.addNumber(csv, clean))
                        input = ""
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.heightIn(min = 50.dp).testTag("${tagPrefix}_add_btn"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة", modifier = Modifier.size(18.dp))
            }
        }
        OutlinedButton(
            onClick = onPickContacts,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("${tagPrefix}_pick_btn"),
        ) {
            Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("اختيار من جهات الاتصال")
        }
        numbers.forEach { num ->
            val name = remember(num, allContacts) {
                allContacts.firstOrNull { c ->
                    ArabicPhoneUtils.numbersMatch(c.primaryNumber, num) ||
                        c.numbers.any { ArabicPhoneUtils.numbersMatch(it.number, num) }
                }?.displayName
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (!name.isNullOrBlank()) {
                        Text(name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    LtrPhoneText(number = num, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { onUpdateCsv(CallerAnnouncementHelper.removeNumber(csv, num)) }) {
                    Icon(Icons.Default.Delete, contentDescription = "إزالة", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ExceptionContactPickerDialog(
    title: String,
    contacts: List<ContactEntry>,
    selectedNumbers: List<String>,
    onDismiss: () -> Unit,
    onToggleNumber: (String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(contacts, search) {
        contacts
            .filter { it.primaryNumber.isNotBlank() }
            .filter { search.isBlank() || ArabicPhoneUtils.matchesQuery(search, it.displayName, it.primaryNumber) }
            .take(80)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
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
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(filtered, key = { it.id }) { c ->
                        val selected = selectedNumbers.any { ArabicPhoneUtils.numbersMatch(it, c.primaryNumber) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clickable { onToggleNumber(c.primaryNumber) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.displayName.ifBlank { c.primaryNumber }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    LtrPhoneText(number = c.primaryNumber, style = MaterialTheme.typography.labelSmall)
                                }
                                if (selected) Icon(Icons.Default.Check, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("تم") } },
    )
}
