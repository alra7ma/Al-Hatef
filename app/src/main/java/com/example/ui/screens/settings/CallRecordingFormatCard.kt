package com.example.ui.screens.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.call.RecordingFilenamePattern
import com.example.call.RecordingFormat
import com.example.call.RecordingFormatCatalog
import com.example.call.RecordingFormatCatalog.supportsStereo
import com.example.call.RecordingQuality
import com.example.data.model.AppSettings
import com.example.ui.components.appFilterChipColors
import com.example.util.ArabicPhoneUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CallRecordingAudioSettingsSection(
    settings: AppSettings,
    folderLabel: String,
    hasValidFolder: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPickFolder: () -> Unit,
    onResetFolder: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val selectedFormat = remember(settings.callRecordingFormat) {
        RecordingFormat.fromKey(settings.callRecordingFormat)
    }
    val selectedQuality = remember(settings.callRecordingQuality) {
        RecordingQuality.fromKey(settings.callRecordingQuality)
    }
    val estimate = remember(settings.callRecordingFormat, settings.callRecordingQuality, settings.callRecordingChannels) {
        RecordingFormatCatalog.estimate(
            settings.callRecordingFormat,
            settings.callRecordingQuality,
            settings.callRecordingChannels,
        )
    }
    val sourceOptions = remember {
        listOf(
            "AUTO" to "تلقائي (الأفضل)",
            "VOICE_CALL" to "خط المكالمة",
            "VOICE_COMMUNICATION" to "اتصال صوتي",
            "VOICE_RECOGNITION" to "تعرف صوتي",
            "MIC" to "الميكروفون",
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1) Format & Quality Studio Card
        SettingsSectionHeader("صيغة الملف وجودة التسجيل")
        SettingsGroupedCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsIconBadge(icon = Icons.Default.AudioFile, color = SettingsBadgeColors.Indigo)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("صيغة الحفظ الصوتية", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(selectedFormat.descriptionAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    RecordingFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = selectedFormat == fmt,
                            onClick = { onUpdateSettings { it.copy(callRecordingFormat = fmt.key) } },
                            label = { Text(fmt.labelAr) },
                            colors = appFilterChipColors(),
                            modifier = Modifier.testTag("rec_format_${fmt.key}"),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SettingsBadgeColors.Indigo.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = SettingsBadgeColors.Indigo, modifier = Modifier.size(18.dp))
                        Text(
                            text = "المواصفات المتوقعة: ${ArabicPhoneUtils.formatLtr(estimate.labelAr)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = SettingsBadgeColors.Indigo,
                        )
                    }
                }
            }

            SettingsRowDivider()

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsIconBadge(icon = Icons.Default.HighQuality, color = SettingsBadgeColors.Blue)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("جودة التسجيل", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(selectedQuality.subtitleAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    RecordingQuality.entries.forEach { q ->
                        FilterChip(
                            selected = selectedQuality == q,
                            onClick = { onUpdateSettings { it.copy(callRecordingQuality = q.key) } },
                            label = { Text(q.labelAr) },
                            colors = appFilterChipColors(),
                            modifier = Modifier.testTag("rec_quality_${q.key}"),
                        )
                    }
                }
                if (selectedFormat.supportsStereo()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("القنوات الصوتية:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FilterChip(
                            selected = settings.callRecordingChannels != 2,
                            onClick = { onUpdateSettings { it.copy(callRecordingChannels = 1) } },
                            label = { Text("أحادي (Mono)") },
                            colors = appFilterChipColors(),
                            modifier = Modifier.testTag("rec_channels_1"),
                        )
                        FilterChip(
                            selected = settings.callRecordingChannels == 2,
                            onClick = { onUpdateSettings { it.copy(callRecordingChannels = 2) } },
                            label = { Text("ستيريو (Stereo)") },
                            colors = appFilterChipColors(),
                            modifier = Modifier.testTag("rec_channels_2"),
                        )
                    }
                }
            }
        }

        // 2) Audio Source & Speaker Card
        SettingsSectionHeader("مصدر الصوت وسلوك التسجيل")
        SettingsGroupedCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("مصدر التسجيل المفضّل", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    sourceOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = settings.callRecordingSource == key,
                            onClick = { onUpdateSettings { it.copy(callRecordingSource = key) } },
                            label = { Text(label) },
                            colors = appFilterChipColors(),
                            modifier = Modifier.testTag("rec_source_$key"),
                        )
                    }
                }
                Text(
                    text = "ملاحظة: يعتمد نجاح تسجيل خط المكالمة مباشرة على الشركة المصنّعة وإصدار أندرويد؛ عند المنع ينتقل التطبيق تلقائياً لصيغة أو مصدر رسمي مسموح.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SettingsRowDivider()
            SettingsToggleItem(
                title = "تشغيل مكبر الصوت تلقائياً عند التسجيل",
                subtitle = "يحسّن وضوح صوت الطرف الآخر أثناء المكالمات المسجلة عبر الميكروفون",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                iconColor = SettingsBadgeColors.Teal,
                checked = settings.autoSpeakerOnRecord,
                showDividerAfter = false,
            ) { v -> onUpdateSettings { it.copy(autoSpeakerOnRecord = v) } }
        }

        // 3) Filename Pattern & Storage Folder Card
        SettingsSectionHeader("التسمية ومكان الحفظ والاحتفاظ")
        SettingsGroupedCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null, tint = SettingsBadgeColors.Orange, modifier = Modifier.size(18.dp))
                    Text("نمط تسمية الملفات الجديدة", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RecordingFilenamePattern.entries.forEach { pat ->
                        FilterChip(
                            selected = settings.recordingFilenamePattern == pat.key,
                            onClick = { onUpdateSettings { it.copy(recordingFilenamePattern = pat.key) } },
                            label = { Text(pat.labelAr) },
                            colors = appFilterChipColors(),
                            modifier = Modifier.testTag("rec_pattern_${pat.key}"),
                        )
                    }
                }
                val currentPat = RecordingFilenamePattern.fromKey(settings.recordingFilenamePattern)
                Text(
                    text = "مثال: ${ArabicPhoneUtils.formatLtr("${currentPat.exampleAr}.${selectedFormat.extension}")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsRowDivider()

            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsIconBadge(icon = Icons.Default.FolderOpen, color = SettingsBadgeColors.Blue)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("مجلد حفظ التسجيلات", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = folderLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (settings.recordingsFolderUri.isNotBlank() && !hasValidFolder) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SettingsBadgeColors.Orange.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = SettingsBadgeColors.Orange, modifier = Modifier.size(18.dp))
                            Text(
                                text = "انتهت صلاحية الوصول لهذا المجلد — أعد اختياره أو ارجع للمجلد الافتراضي داخل التطبيق.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SettingsBadgeColors.Orange,
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPickFolder,
                        modifier = Modifier.weight(1f).testTag("pick_recordings_folder_btn"),
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (settings.recordingsFolderUri.isNotBlank() && !hasValidFolder) "إعادة اختيار المجلد" else "اختيار مجلد")
                    }
                    if (settings.recordingsFolderUri.isNotBlank()) {
                        TextButton(
                            onClick = onResetFolder,
                            modifier = Modifier.testTag("reset_recordings_folder_btn"),
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("الافتراضي")
                        }
                    }
                }
            }

            SettingsRowDivider()

            CallRecordingsRetentionRow(
                retentionDays = settings.recordingsRetentionDays,
                onSelect = { days ->
                    onUpdateSettings { it.copy(recordingsRetentionDays = days) }
                    if (days > 0) onShowMessage("سيتم حذف التسجيلات غير المحمية الأقدم من $days يوماً تلقائياً")
                },
            )
        }
    }
}
