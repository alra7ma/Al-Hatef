package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.AppTab

@Composable
internal fun SettingsTabsManagerCard(
    settings: AppSettings,
    cornerDp: Dp,
    initiallyExpanded: Boolean = true,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPinTab: (AppTab) -> Unit,
) {
    val orderedTabs = remember(settings.tabOrderCsv) { settings.orderedTabs() }
    val hiddenTabs = remember(settings.hiddenTabsCsv) { settings.hiddenTabs() }

    fun moveTab(index: Int, delta: Int) {
        val target = index + delta
        if (target !in orderedTabs.indices) return
        val mutable = orderedTabs.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        onUpdateSettings { it.copy(tabOrderCsv = mutable.joinToString(",") { t -> t.name }) }
    }

    SettingsSectionCard(
        title = "التبويبات السفلية وصفحات المفضلة",
        subtitle = "اضغط مطولاً ثانيتين على أي تبويب بالأسفل لتحريكه فوراً. صفحات المفضلة الحالية: ${settings.favoritePagesCount} (حتى 10 من علامة +).",
        cornerDp = cornerDp,
        icon = Icons.Default.ViewCarousel,
        initiallyExpanded = initiallyExpanded,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
    ) {
        Text("التبويب الافتراضي عند فتح التطبيق:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(orderedTabs.filter { it !in hiddenTabs }, key = { it.name }) { tab ->
                val sel = settings.startTab == tab
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(startTab = tab) } },
                    label = { Text(tab.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContainerColor = settingsAccent(),
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            orderedTabs.forEachIndexed { idx, tab ->
                val isSettingsTab = tab == AppTab.SETTINGS
                val isVisible = isSettingsTab || tab !in hiddenTabs
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                            Text(tab.labelAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            if (isSettingsTab) {
                                Text("ثابت لضمان الوصول للإعدادات", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { moveTab(idx, -1) }, enabled = idx > 0) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "تحريك لأعلى", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { moveTab(idx, 1) }, enabled = idx < orderedTabs.lastIndex) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "تحريك لأسفل", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onPinTab(tab) }) {
                            Icon(Icons.Default.PushPin, contentDescription = "تثبيت على الشاشة الرئيسية", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        Switch(
                            checked = isVisible,
                            enabled = !isSettingsTab,
                            onCheckedChange = { show ->
                                if (isSettingsTab) return@Switch
                                val nextHidden = if (show) hiddenTabs - tab else hiddenTabs + tab
                                onUpdateSettings {
                                    val nextStart = if (!show && it.startTab == tab) {
                                        orderedTabs.firstOrNull { t -> t !in nextHidden } ?: AppTab.SETTINGS
                                    } else {
                                        it.startTab
                                    }
                                    it.copy(
                                        hiddenTabsCsv = nextHidden.joinToString(",") { t -> t.name },
                                        startTab = nextStart,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsTagsManagerCard(
    settings: AppSettings,
    cornerDp: Dp,
    initiallyExpanded: Boolean = true,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    onAddTag: (String) -> Unit,
    onRenameTag: (String, String) -> Unit,
    onDeleteTag: (String) -> Unit,
) {
    val tags = remember(settings.customTagsCsv) { settings.customTags() }
    var newTagText by remember { mutableStateOf("") }
    var editingTag by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }

    SettingsSectionCard(
        title = "إدارة الوسوم والتصنيفات",
        subtitle = "أضف وسوماً جديدة، أو عدّل اسم أي وسم، أو احذفه مع تحديث جهات الاتصال تلقائياً.",
        cornerDp = cornerDp,
        icon = Icons.AutoMirrored.Filled.Label,
        initiallyExpanded = initiallyExpanded,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = newTagText,
                onValueChange = { newTagText = it.replace(",", " ") },
                label = { Text("اسم الوسم الجديد") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f),
            )
            FilledTonalIconButton(
                onClick = {
                    if (newTagText.isNotBlank()) {
                        onAddTag(newTagText)
                        newTagText = ""
                    }
                },
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة وسم")
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tags.forEach { tag ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(tag, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                editingTag = tag
                                renameText = tag
                            },
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل الوسم", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteTag(tag) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف الوسم", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    editingTag?.let { oldName ->
        AlertDialog(
            onDismissRequest = { editingTag = null },
            title = { Text("تعديل اسم الوسم") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.replace(",", " ") },
                    label = { Text("الاسم الجديد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        onRenameTag(oldName, renameText)
                        editingTag = null
                    },
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingTag = null }) { Text("إلغاء") }
            },
        )
    }
}
