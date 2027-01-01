package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.system.SmsSettingsHelper
import com.example.ui.components.simColorFor

@Composable
internal fun SmsInThreadSearchBar(
    query: String,
    matchCount: Int,
    activeMatchIdx: Int,
    onQueryChange: (String) -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("ابحث داخل المحادثة...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("sms_thread_search_input"),
            )
            if (query.isNotBlank()) {
                Text(
                    text = if (matchCount == 0) "0" else "${activeMatchIdx + 1}/$matchCount",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (matchCount == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconButton(onClick = onPrevMatch, enabled = matchCount > 0) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "النتيجة السابقة")
                }
                IconButton(onClick = onNextMatch, enabled = matchCount > 0) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "النتيجة التالية")
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("sms_thread_search_close")) {
                Icon(Icons.Default.Close, contentDescription = "إغلاق البحث")
            }
        }
    }
}

@Composable
internal fun SmsSegmentCounterBar(
    text: String,
    modifier: Modifier = Modifier,
) {
    val info = remember(text) { SmsSettingsHelper.computeSegments(text) }
    if (text.isEmpty()) return
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${info.charCount} حرف • متبقٍ ${info.remainingInSegment} • ${info.segmentCount} قطعة",
            style = MaterialTheme.typography.labelSmall,
            color = if (info.segmentCount > 1) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = info.encodingLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun SmsConversationComposerBar(
    draft: String,
    threadSim: Int,
    settings: AppSettings,
    showSimPickerPerMsg: Boolean,
    sim1Label: String,
    sim2Label: String,
    onDraftChange: (String) -> Unit,
    onCycleSim: () -> Unit,
    onSend: () -> Unit,
) {
    if (settings.sms.showCharCounter) {
        SmsSegmentCounterBar(text = draft)
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            placeholder = { Text("اكتب رسالتك...") },
            maxLines = 4,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.weight(1f),
        )
        if (showSimPickerPerMsg) {
            val pickerTint = when (threadSim) {
                1 -> simColorFor(settings.sim1ColorHex, 1)
                2 -> simColorFor(settings.sim2ColorHex, 2)
                else -> MaterialTheme.colorScheme.onSecondaryContainer
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (threadSim in 1..2) pickerTint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
                border = if (threadSim in 1..2) BorderStroke(1.dp, pickerTint.copy(alpha = 0.45f)) else null,
                onClick = onCycleSim,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = when (threadSim) { 1 -> sim1Label.take(4); 2 -> sim2Label.take(4); else -> "SIM" },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = pickerTint,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            onClick = { if (draft.isNotBlank()) onSend() },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = "إرسال",
                tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        }
        Spacer(Modifier.width(2.dp))
    }
}

