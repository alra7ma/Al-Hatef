package com.example.ui.screens.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.call.RecordingSortOrder
import com.example.ui.components.appFilterChipColors
import com.example.util.ArabicPhoneUtils

@Composable
internal fun LiveRecordingWaveform(
    amplitudes: List<Float>,
    isPaused: Boolean,
    accent: Color = SettingsBadgeColors.Red,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(42.dp).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        amplitudes.forEach { level ->
            val targetDp = if (isPaused) 6.dp else (6f + level.coerceIn(0f, 1f) * 34f).dp
            val barHeight by animateDpAsState(
                targetValue = targetDp,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
                label = "wave_bar",
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(50))
                    .background(if (isPaused) accent.copy(alpha = 0.35f) else accent.copy(alpha = 0.5f + level.coerceIn(0f, 1f) * 0.5f)),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CallRecordingsRetentionRow(
    retentionDays: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.recordings_retention_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "التسجيلات المميّزة بنجمة محمية دائماً من الحذف التلقائي.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                0 to stringResource(R.string.recordings_retention_forever),
                7 to stringResource(R.string.recordings_retention_7d),
                30 to stringResource(R.string.recordings_retention_30d),
                90 to stringResource(R.string.recordings_retention_90d),
            ).forEach { (days, label) ->
                FilterChip(
                    selected = retentionDays == days,
                    onClick = { onSelect(days) },
                    label = { Text(label) },
                    colors = appFilterChipColors(),
                    modifier = Modifier.testTag("recordings_retention_$days"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CallRecordingsSearchAndFilter(
    query: String,
    onQueryChange: (String) -> Unit,
    dateFilter: String,
    onDateFilterChange: (String) -> Unit,
    formatFilter: String = "ALL",
    onFormatFilterChange: (String) -> Unit = {},
    availableFormats: List<String> = emptyList(),
    starredOnly: Boolean = false,
    onStarredOnlyChange: (Boolean) -> Unit = {},
    sortOrder: RecordingSortOrder = RecordingSortOrder.NEWEST,
    onSortOrderChange: (RecordingSortOrder) -> Unit = {},
) {
    var showSortMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.recordings_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("recordings_search_input"),
            )
            Box {
                Surface(
                    onClick = { showSortMenu = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.heightIn(min = 52.dp).widthIn(min = 48.dp).testTag("recordings_sort_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Icon(Icons.Default.Sort, contentDescription = "ترتيب التسجيلات", modifier = Modifier.size(20.dp))
                    }
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    RecordingSortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    order.labelAr,
                                    fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                    color = if (order == sortOrder) settingsAccent() else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            onClick = {
                                onSortOrderChange(order)
                                showSortMenu = false
                            },
                        )
                    }
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                "ALL" to stringResource(R.string.recordings_filter_all),
                "TODAY" to stringResource(R.string.recordings_filter_today),
                "WEEK" to stringResource(R.string.recordings_filter_week),
                "MONTH" to "آخر 30 يوماً",
            ).forEach { (key, label) ->
                FilterChip(
                    selected = dateFilter == key,
                    onClick = { onDateFilterChange(key) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    colors = appFilterChipColors(),
                    modifier = Modifier.testTag("recordings_filter_$key"),
                )
            }
            FilterChip(
                selected = starredOnly,
                onClick = { onStarredOnlyChange(!starredOnly) },
                leadingIcon = {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (starredOnly) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                label = { Text("المميّزة", style = MaterialTheme.typography.labelSmall) },
                colors = appFilterChipColors(),
                modifier = Modifier.testTag("recordings_filter_STARRED"),
            )
            if (availableFormats.size > 1) {
                availableFormats.forEach { fmt ->
                    FilterChip(
                        selected = formatFilter.equals(fmt, ignoreCase = true),
                        onClick = { onFormatFilterChange(if (formatFilter.equals(fmt, true)) "ALL" else fmt) },
                        label = { Text(fmt, style = MaterialTheme.typography.labelSmall) },
                        colors = appFilterChipColors(),
                        modifier = Modifier.testTag("recordings_fmt_$fmt"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecordingInlinePlayerBar(
    positionMs: Int,
    durationMs: Int,
    speed: Float,
    isPaused: Boolean = false,
    onTogglePause: () -> Unit = {},
    onStop: () -> Unit = {},
    onSkipBy: (Int) -> Unit = {},
    onSeek: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
) {
    val safeDuration = durationMs.coerceAtLeast(1)
    var isDragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(positionMs.toFloat()) }
    val displayPos = if (isDragging) dragPos else positionMs.coerceIn(0, safeDuration).toFloat()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Slider(
                value = displayPos.coerceIn(0f, safeDuration.toFloat()),
                onValueChange = {
                    isDragging = true
                    dragPos = it
                },
                onValueChangeFinished = {
                    isDragging = false
                    onSeek(dragPos.toInt())
                },
                valueRange = 0f..safeDuration.toFloat(),
                modifier = Modifier.fillMaxWidth().testTag("recording_seek_slider"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ArabicPhoneUtils.formatLtr(
                        "${ArabicPhoneUtils.formatTimerClock(displayPos.toLong() / 1000L)} / ${ArabicPhoneUtils.formatTimerClock(safeDuration / 1000L)}",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onSkipBy(-10_000) }) {
                        Icon(Icons.Default.Replay10, contentDescription = "ترجيع 10 ثوانٍ", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onTogglePause) {
                        Icon(
                            if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (isPaused) "استئناف" else "إيقاف مؤقت",
                            tint = SettingsBadgeColors.Indigo,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = { onSkipBy(10_000) }) {
                        Icon(Icons.Default.Forward10, contentDescription = "تقديم 10 ثوانٍ", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onStop) {
                        Icon(Icons.Default.Stop, contentDescription = "إيقاف التشغيل", tint = SettingsBadgeColors.Red, modifier = Modifier.size(20.dp))
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { opt ->
                    val label = if (opt == 1.0f) "1×" else if (opt == 2.0f) "2×" else "${opt}×"
                    FilterChip(
                        selected = kotlin.math.abs(speed - opt) < 0.05f,
                        onClick = { onSpeedChange(opt) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = appFilterChipColors(),
                    )
                }
            }
        }
    }
}
