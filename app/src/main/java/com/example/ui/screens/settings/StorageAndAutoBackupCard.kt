package com.example.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.system.AutoBackupRunner
import com.example.system.AutoBackupScheduler
import com.example.ui.components.appFilterChipColors
import com.example.util.ArabicPhoneUtils
import com.example.util.SafFolderHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StorageAndAutoBackupCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var runningNow by remember { mutableStateOf(false) }

    val backupsFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val ok = SafFolderHelper.takePersistableFolderPermission(context, uri)
            if (ok) {
                onUpdateSettings { it.copy(backupsFolderUri = uri.toString()) }
                onShowMessage("تم اختيار مجلد حفظ النسخ الاحتياطية")
            } else {
                onShowMessage("تعذر حفظ صلاحية الوصول لهذا المجلد")
            }
        }
    }

    val folderLabel = remember(settings.backupsFolderUri) {
        SafFolderHelper.folderDisplayName(settings.backupsFolderUri)
    }
    val hasValidFolder = remember(settings.backupsFolderUri) {
        settings.backupsFolderUri.isNotBlank() && SafFolderHelper.hasPersistedPermission(context, settings.backupsFolderUri)
    }
    val intervals = remember {
        listOf(0 to "معطّل", 1 to "يومياً", 7 to "أسبوعياً", 30 to "شهرياً")
    }

    SettingsSectionHeader("مكان حفظ النسخ الاحتياطية والنسخ التلقائي")
    SettingsGroupedCard {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsIconBadge(icon = Icons.Default.FolderOpen, color = SettingsBadgeColors.Blue)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("مجلد النسخ الاحتياطية", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (settings.backupsFolderUri.isNotBlank() && !hasValidFolder) "$folderLabel (بحاجة لإعادة اختيار)" else folderLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching { backupsFolderPicker.launch(null) }
                            .onFailure { onShowMessage("لا يوجد متصفح ملفات متاح") }
                    },
                    modifier = Modifier.weight(1f).testTag("pick_backups_folder_btn"),
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اختيار مجلد")
                }
                if (settings.backupsFolderUri.isNotBlank()) {
                    TextButton(
                        onClick = {
                            onUpdateSettings { it.copy(backupsFolderUri = "") }
                            onShowMessage("تم الإرجاع للمجلد الافتراضي داخل التطبيق")
                        },
                        modifier = Modifier.testTag("reset_backups_folder_btn"),
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("الافتراضي")
                    }
                }
            }
        }
        SettingsRowDivider()
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = SettingsBadgeColors.Emerald, modifier = Modifier.size(20.dp))
                Text("تكرار النسخ الاحتياطي التلقائي", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                intervals.forEach { (days, label) ->
                    FilterChip(
                        selected = settings.autoBackupIntervalDays == days,
                        onClick = {
                            onUpdateSettings { it.copy(autoBackupIntervalDays = days) }
                            AutoBackupScheduler.schedule(context, days)
                            onShowMessage(if (days == 0) "تم إيقاف النسخ الاحتياطي التلقائي" else "تمت جدولة النسخ الاحتياطي ($label)")
                        },
                        label = { Text(label) },
                        colors = appFilterChipColors(),
                        modifier = Modifier.testTag("auto_backup_days_$days"),
                    )
                }
            }
            val lastLabel = if (settings.lastAutoBackupMs > 0L) {
                "آخر نسخة تلقائية: ${ArabicPhoneUtils.formatDateTime(settings.lastAutoBackupMs)}"
            } else {
                "لم يتم تنفيذ نسخة تلقائية بعد"
            }
            Text(lastLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                enabled = !runningNow,
                onClick = {
                    runningNow = true
                    scope.launch {
                        val res = AutoBackupRunner.runNow(context)
                        runningNow = false
                        res.onSuccess { written ->
                            val place = if (written.savedToExternalFolder) "المجلد المختار" else "مجلد التطبيق الداخلي"
                            onShowMessage("تم حفظ ${written.fileName} في $place")
                        }.onFailure {
                            onShowMessage("تعذر تنفيذ النسخ الاحتياطي التلقائي")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("run_auto_backup_now_btn"),
            ) {
                if (runningNow) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text("نسخ تلقائي الآن إلى المجلد المحدّد")
            }
        }
    }
}
