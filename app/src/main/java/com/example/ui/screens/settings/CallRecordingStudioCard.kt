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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.call.AutoRecordMode
import com.example.call.CallRecordingLibraryHelper
import com.example.call.RecordingFormat
import com.example.call.RecordingQuality
import com.example.util.ArabicPhoneUtils

@Composable
internal fun CallRecordingStudioCard(
    isRecording: Boolean,
    isRecordingPaused: Boolean,
    elapsedSec: Long,
    waveform: List<Float>,
    activeSource: String,
    activeFormat: String,
    lastError: String,
    hasMicPerm: Boolean,
    chosenFormat: RecordingFormat,
    chosenQuality: RecordingQuality,
    activeMode: AutoRecordMode,
    totalCount: Int,
    totalDurationSec: Long,
    totalSizeKb: Long,
    starredCount: Int,
    onModeBadgeClick: () -> Unit,
    onDismissError: () -> Unit,
    onGrantMicPermission: () -> Unit,
    onTogglePauseRecording: () -> Unit,
    onToggleStartStop: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    SettingsIconBadge(
                        icon = if (isRecording) Icons.Default.GraphicEq else Icons.Default.Mic,
                        color = SettingsBadgeColors.Red,
                    )
                    Column {
                        Text(
                            text = if (isRecording) ArabicPhoneUtils.formatTimerClock(elapsedSec) else "جاهز للتسجيل",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = when {
                                isRecording && isRecordingPaused -> "التسجيل متوقف مؤقتاً"
                                isRecording -> activeFormat.ifBlank { "${chosenFormat.shortBadge} • ${chosenQuality.labelAr}" }
                                else -> "${chosenFormat.labelAr} • جودة ${chosenQuality.labelAr}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isRecording) SettingsBadgeColors.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                val modeTint = when (activeMode) {
                    AutoRecordMode.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
                    AutoRecordMode.ONLY_LISTED -> SettingsBadgeColors.Green
                    AutoRecordMode.ALL_EXCEPT -> SettingsBadgeColors.Orange
                    AutoRecordMode.ALL -> SettingsBadgeColors.Blue
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (activeMode == AutoRecordMode.OFF) MaterialTheme.colorScheme.surfaceContainerHigh else modeTint.copy(alpha = 0.14f),
                    onClick = onModeBadgeClick,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("recordings_mode_badge"),
                ) {
                    Text(
                        text = when (activeMode) {
                            AutoRecordMode.OFF -> "يدوي"
                            AutoRecordMode.ALL -> "تلقائي: الكل"
                            AutoRecordMode.ONLY_LISTED -> "تلقائي: محدّد"
                            AutoRecordMode.ALL_EXCEPT -> "تلقائي: باستثناء"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = modeTint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (isRecording) {
                LiveRecordingWaveform(amplitudes = waveform, isPaused = isRecordingPaused)
                if (activeSource.isNotBlank()) {
                    Text(
                        text = "المصدر النشط: $activeSource",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (lastError.isNotBlank() && !isRecording) {
                Surface(shape = RoundedCornerShape(14.dp), color = SettingsBadgeColors.Red.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(lastError, style = MaterialTheme.typography.labelSmall, color = SettingsBadgeColors.Red, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        IconButton(onClick = onDismissError) {
                            Icon(Icons.Default.Close, contentDescription = "إخفاء التنبيه", tint = SettingsBadgeColors.Red, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (!hasMicPerm) {
                OutlinedButton(
                    onClick = onGrantMicPermission,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("grant_mic_permission_btn"),
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("منح صلاحية الميكروفون للتسجيل", fontWeight = FontWeight.Bold)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isRecording) {
                    FilledTonalButton(
                        onClick = onTogglePauseRecording,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("recordings_pause_button"),
                    ) {
                        Icon(if (isRecordingPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRecordingPaused) "استئناف" else "إيقاف مؤقت", fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onToggleStartStop,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) Color(0xFF18181B) else SettingsBadgeColors.Red,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("recordings_toggle_button"),
                ) {
                    Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRecording) "إيقاف وحفظ" else "بدء تسجيل الآن", fontWeight = FontWeight.Bold)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatChip(Modifier.weight(1f), "التسجيلات", "$totalCount")
                MiniStatChip(Modifier.weight(1f), "المدة", ArabicPhoneUtils.formatDuration(totalDurationSec))
                MiniStatChip(
                    Modifier.weight(1f),
                    "المساحة",
                    if (totalCount == 0) "0 KB" else ArabicPhoneUtils.formatLtr(CallRecordingLibraryHelper.formatSizeLabel(totalSizeKb)),
                )
                MiniStatChip(Modifier.weight(1f), "محمية", "$starredCount", icon = Icons.Default.Star, tint = Color(0xFFD97706))
            }
        }
    }
}

@Composable
private fun MiniStatChip(
    modifier: Modifier,
    label: String,
    value: String,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (icon != null) Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
                Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
