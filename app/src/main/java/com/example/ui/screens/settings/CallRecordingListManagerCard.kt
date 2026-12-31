package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.call.AutoRecordMode
import com.example.data.model.ContactEntry
import com.example.ui.components.LtrPhoneText
import com.example.util.ArabicPhoneUtils

@Composable
internal fun CallRecordingDualListCard(
    activeMode: AutoRecordMode,
    isIncludeTab: Boolean,
    includeCount: Int,
    excludeCount: Int,
    savedNumbers: List<String>,
    filteredSaved: List<String>,
    contactLookup: Map<String, ContactEntry>,
    manualNumber: String,
    listSearch: String,
    onSelectTab: (String) -> Unit,
    onActivateListMode: (AutoRecordMode) -> Unit,
    onOpenMultiPicker: () -> Unit,
    onManualNumberChange: (String) -> Unit,
    onAddManualNumber: () -> Unit,
    onListSearchChange: (String) -> Unit,
    onMoveNumber: (String) -> Unit,
    onRemoveNumber: (String) -> Unit,
    onRequestClearList: () -> Unit,
) {
    val tabAccent = if (isIncludeTab) SettingsBadgeColors.Green else SettingsBadgeColors.Orange

    SettingsGroupedCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ListTabPill(
                    title = "التسجيل فقط ($includeCount)",
                    selected = isIncludeTab,
                    accent = SettingsBadgeColors.Green,
                    icon = Icons.Default.VerifiedUser,
                    modifier = Modifier.weight(1f).testTag("rec_list_tab_include"),
                    onClick = { onSelectTab("INCLUDE") },
                )
                ListTabPill(
                    title = "المستثنون ($excludeCount)",
                    selected = !isIncludeTab,
                    accent = SettingsBadgeColors.Orange,
                    icon = Icons.Default.DoNotDisturbOn,
                    modifier = Modifier.weight(1f).testTag("rec_list_tab_exclude"),
                    onClick = { onSelectTab("EXCLUDE") },
                )
            }

            val needsActivate = (isIncludeTab && activeMode != AutoRecordMode.ONLY_LISTED) ||
                (!isIncludeTab && activeMode != AutoRecordMode.ALL_EXCEPT)
            if (needsActivate && savedNumbers.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tabAccent.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (isIncludeTab) "هذا الوضع غير مفعّل حالياً" else "وضع الاستثناء غير مفعّل حالياً",
                            style = MaterialTheme.typography.labelSmall,
                            color = tabAccent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                onActivateListMode(if (isIncludeTab) AutoRecordMode.ONLY_LISTED else AutoRecordMode.ALL_EXCEPT)
                            },
                            modifier = Modifier.testTag("rec_activate_list_mode_btn"),
                        ) {
                            Text("تفعيل الآن", fontWeight = FontWeight.Bold, color = tabAccent)
                        }
                    }
                }
            }

            Button(
                onClick = onOpenMultiPicker,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = tabAccent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auto_record_pick_contact_btn"),
            ) {
                Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isIncludeTab) "تحديد عدة جهات للتسجيل فقط" else "تحديد عدة جهات للاستثناء",
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = manualNumber,
                    onValueChange = onManualNumberChange,
                    placeholder = { Text("أو أدخل رقماً يدوياً...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("auto_record_number_input"),
                )
                FilledTonalButton(
                    onClick = onAddManualNumber,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.heightIn(min = 52.dp).testTag("auto_record_add_btn"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = "إضافة رقم", modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة")
                }
            }

            if (savedNumbers.size > 4) {
                OutlinedTextField(
                    value = listSearch,
                    onValueChange = onListSearchChange,
                    placeholder = { Text("ابحث داخل القائمة...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (listSearch.isNotEmpty()) {
                            IconButton(onClick = { onListSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (savedNumbers.isEmpty()) {
                Text(
                    text = if (isIncludeTab) {
                        "القائمة فارغة — اضغط «تحديد عدة جهات للتسجيل فقط» لاختيار الأشخاص الذين تريد تسجيل مكالماتهم وحدهم دون غيرهم."
                    } else {
                        "القائمة فارغة — اضغط «تحديد عدة جهات للاستثناء» لإضافة الأشخاص الذين لا ترغب في تسجيل مكالماتهم تلقائياً."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "المحفوظون (${filteredSaved.size}/${savedNumbers.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextButton(onClick = onRequestClearList, modifier = Modifier.testTag("rec_clear_list_btn")) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = SettingsBadgeColors.Red)
                        Spacer(Modifier.width(4.dp))
                        Text("مسح القائمة", color = SettingsBadgeColors.Red, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    filteredSaved.forEachIndexed { idx, num ->
                        val contact = contactLookup[ArabicPhoneUtils.digitsOnly(num).takeLast(9)]
                        val matchedName = contact?.displayName
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PickerContactAvatar(
                                name = matchedName.orEmpty().ifBlank { num },
                                photoUri = contact?.photoUri,
                                accent = tabAccent,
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
                                    style = if (matchedName.isNullOrBlank()) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,
                                    color = if (matchedName.isNullOrBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onMoveNumber(num) }) {
                                Icon(
                                    Icons.Default.SwapHoriz,
                                    contentDescription = if (isIncludeTab) "نقل للمستثنين" else "نقل للتسجيل فقط",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = { onRemoveNumber(num) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "إزالة الرقم",
                                    tint = SettingsBadgeColors.Red.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (idx < filteredSaved.lastIndex) SettingsRowDivider()
                    }
                }
            }
        }
    }
}

@Composable
internal fun ConfirmClearRecordingListDialog(
    isIncludeTab: Boolean,
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأكيد مسح القائمة", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                if (isIncludeTab) "سيتم حذف جميع الأرقام ($count) من قائمة «التسجيل فقط»."
                else "سيتم حذف جميع الأرقام ($count) من قائمة «المستثنين».",
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = SettingsBadgeColors.Red, contentColor = Color.White),
            ) { Text("مسح الكل") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
private fun ListTabPill(
    title: String,
    selected: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
