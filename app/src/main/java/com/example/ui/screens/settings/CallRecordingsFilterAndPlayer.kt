package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.appFilterChipColors
import com.example.util.ArabicPhoneUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CallRecordingsRetentionRow(
    retentionDays: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.recordings_retention_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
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
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            modifier = Modifier.fillMaxWidth().testTag("recordings_search_input"),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "ALL" to stringResource(R.string.recordings_filter_all),
                "TODAY" to stringResource(R.string.recordings_filter_today),
                "WEEK" to stringResource(R.string.recordings_filter_week),
            ).forEach { (key, label) ->
                FilterChip(
                    selected = dateFilter == key,
                    onClick = { onDateFilterChange(key) },
                    label = { Text(label) },
                    colors = appFilterChipColors(),
                    modifier = Modifier.testTag("recordings_filter_$key"),
                )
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
    onSeek: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
) {
    val safeDuration = durationMs.coerceAtLeast(1)
    val safePos = positionMs.coerceIn(0, safeDuration)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Slider(
                value = safePos.toFloat(),
                onValueChange = { onSeek(it.toInt()) },
                valueRange = 0f..safeDuration.toFloat(),
                modifier = Modifier.fillMaxWidth().testTag("recording_seek_slider"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${ArabicPhoneUtils.formatTimerClock(safePos / 1000L)} / ${ArabicPhoneUtils.formatTimerClock(safeDuration / 1000L)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { opt ->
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
}
