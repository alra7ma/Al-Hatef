package com.example.ui.screens.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.call.CallRecordingItem
import com.example.call.CallRecordingLibraryHelper
import com.example.call.CallRecordingPolicy
import com.example.util.ArabicPhoneUtils

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CallRecordingsLibraryCard(
    recordings: List<CallRecordingItem>,
    playingId: String?,
    isPlaybackPaused: Boolean,
    playbackPosMs: Int,
    playbackDurationMs: Int,
    playbackSpeed: Float,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    onToggleSelect: (CallRecordingItem) -> Unit,
    onEnterSelection: (CallRecordingItem) -> Unit,
    onTogglePlay: (CallRecordingItem) -> Unit,
    onTogglePause: () -> Unit,
    onStopPlayback: () -> Unit,
    onSkipBy: (Int) -> Unit,
    onSeek: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleStar: (CallRecordingItem) -> Unit,
    onEditMeta: (CallRecordingItem) -> Unit,
    onShowDetails: (CallRecordingItem) -> Unit,
    onShare: (CallRecordingItem) -> Unit,
    onRequestDelete: (CallRecordingItem) -> Unit,
) {
    SettingsGroupedCard {
        recordings.forEachIndexed { idx, rec ->
            val isPlaying = playingId == rec.id
            val isSelected = rec.id in selectedIds
            var menuOpen by remember { mutableStateOf(false) }
            val fmtBadge = CallRecordingPolicy.formatBadgeForExtension(rec.extension)
            val badgeColor = when (fmtBadge) {
                "WAV" -> SettingsBadgeColors.Green
                "M4A" -> SettingsBadgeColors.Indigo
                "AAC" -> SettingsBadgeColors.Blue
                "AMR" -> SettingsBadgeColors.Teal
                "3GP" -> SettingsBadgeColors.Orange
                else -> MaterialTheme.colorScheme.primary
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = if (isSelected) settingsAccent().copy(alpha = 0.08f) else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                if (selectionMode) onToggleSelect(rec)
                                else onTogglePlay(rec)
                            },
                            onLongClick = { onEnterSelection(rec) },
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 2.dp, top = 8.dp, bottom = if (isPlaying) 2.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (selectionMode) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onToggleSelect(rec) },
                            )
                        } else {
                            IconButton(onClick = { onTogglePlay(rec) }) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isPlaying && !isPlaybackPaused) SettingsBadgeColors.Red.copy(alpha = 0.14f) else SettingsBadgeColors.Indigo.copy(alpha = 0.12f),
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = when {
                                                isPlaying && !isPlaybackPaused -> Icons.Default.Pause
                                                else -> Icons.Default.PlayArrow
                                            },
                                            contentDescription = if (isPlaying && !isPlaybackPaused) "إيقاف مؤقت" else "تشغيل",
                                            tint = if (isPlaying && !isPlaybackPaused) SettingsBadgeColors.Red else SettingsBadgeColors.Indigo,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                when (rec.direction) {
                                    "INCOMING" -> Icon(Icons.Default.CallReceived, contentDescription = "واردة", tint = SettingsBadgeColors.Green, modifier = Modifier.size(14.dp))
                                    "OUTGOING" -> Icon(Icons.Default.CallMade, contentDescription = "صادرة", tint = SettingsBadgeColors.Blue, modifier = Modifier.size(14.dp))
                                    "MANUAL" -> Icon(Icons.Default.Mic, contentDescription = "يدوي", tint = SettingsBadgeColors.Red, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    text = ArabicPhoneUtils.formatLtr(rec.displayName),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (rec.isStarred) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "مميّز بنجمة",
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeColor.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = fmtBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                                Text(
                                    text = "${ArabicPhoneUtils.formatDuration(rec.durationSec)} • ${ArabicPhoneUtils.formatLtr(CallRecordingLibraryHelper.formatSizeLabel(rec.sizeKb))} • ${ArabicPhoneUtils.formatDateTime(rec.timestampMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (rec.note.isNotBlank()) {
                                Text(
                                    text = rec.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = settingsAccent(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (!selectionMode) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleStar(rec) }) {
                                    Icon(
                                        imageVector = if (rec.isStarred) Icons.Default.Star else Icons.Default.StarOutline,
                                        contentDescription = if (rec.isStarred) "إلغاء التمييز" else "تمييز وحماية",
                                        tint = if (rec.isStarred) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box {
                                    IconButton(onClick = { menuOpen = true }) {
                                        Icon(
                                            Icons.Default.MoreVert,
                                            contentDescription = "خيارات التسجيل",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text("تعديل الاسم والملاحظة") },
                                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                            onClick = { menuOpen = false; onEditMeta(rec) },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("تفاصيل الملف") },
                                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                            onClick = { menuOpen = false; onShowDetails(rec) },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("مشاركة التسجيل") },
                                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                            onClick = { menuOpen = false; onShare(rec) },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("تحديد متعدد") },
                                            leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                                            onClick = { menuOpen = false; onEnterSelection(rec) },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("حذف التسجيل", color = SettingsBadgeColors.Red) },
                                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = SettingsBadgeColors.Red) },
                                            onClick = { menuOpen = false; onRequestDelete(rec) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isPlaying && !selectionMode) {
                    RecordingInlinePlayerBar(
                        positionMs = playbackPosMs,
                        durationMs = if (playbackDurationMs > 0) playbackDurationMs else (rec.durationSec * 1000L).toInt(),
                        speed = playbackSpeed,
                        isPaused = isPlaybackPaused,
                        onTogglePause = onTogglePause,
                        onStop = onStopPlayback,
                        onSkipBy = onSkipBy,
                        onSeek = onSeek,
                        onSpeedChange = onSpeedChange,
                    )
                }
            }
            if (idx < recordings.lastIndex) SettingsRowDivider()
        }
    }
}

@Composable
internal fun RecordingsSelectionBar(
    selectedCount: Int,
    totalCount: Int,
    onSelectAll: () -> Unit,
    onShareSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onCancel: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = settingsAccent().copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth().testTag("recordings_selection_bar"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "محدد: $selectedCount",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = settingsAccent(),
                    modifier = Modifier.padding(start = 6.dp),
                )
                if (selectedCount < totalCount) {
                    TextButton(onClick = onSelectAll) { Text("الكل") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onShareSelected, enabled = selectedCount > 0) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة المحدد", tint = settingsAccent())
                }
                IconButton(onClick = onDeleteSelected, enabled = selectedCount > 0) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف المحدد", tint = SettingsBadgeColors.Red)
                }
                TextButton(onClick = onCancel) { Text("إلغاء") }
            }
        }
    }
}
