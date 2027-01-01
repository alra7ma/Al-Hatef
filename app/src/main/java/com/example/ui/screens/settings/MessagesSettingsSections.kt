package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScheduleSend
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Quickreply
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.system.SmsSettingsHelper
import com.example.ui.components.AppCardShape
import com.example.ui.components.appCardBorder
import com.example.ui.components.appFilterChipColors
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor

data class MessagesTelemetry(
    val threadCount: Int = 0,
    val unreadCount: Int = 0,
    val archivedCount: Int = 0,
    val scheduledCount: Int = 0,
    val starredCount: Int = 0,
    val templateCount: Int = 0,
    val pinnedCount: Int = 0,
    val quickSlotsUsed: Int = 0,
)

fun buildMessagesTelemetry(
    threads: List<com.example.system.SmsThreadSummary>,
    extras: com.example.data.prefs.SmsExtrasState,
    templateCount: Int,
    scheduledCount: Int,
): MessagesTelemetry {
    val archSet = extras.archivedThreadKeys
    val unreadTotal = threads.count {
        it.unreadCount > 0 || com.example.data.prefs.smsThreadKey(it.address) in extras.unreadOverrideKeys
    }
    val archivedTotal = threads.count { com.example.data.prefs.smsThreadKey(it.address) in archSet }
    return MessagesTelemetry(
        threadCount = threads.size,
        unreadCount = unreadTotal,
        archivedCount = archivedTotal,
        scheduledCount = scheduledCount,
        starredCount = extras.starredMessageIds.size,
        templateCount = templateCount,
        pinnedCount = extras.pinnedThreadKeys.size,
        quickSlotsUsed = extras.quickSlots.count { it.phone.isNotBlank() },
    )
}

@Composable
internal fun MessagesEngineHeroCard(
    telemetry: MessagesTelemetry,
    isDefaultSmsApp: Boolean,
    settings: AppSettings,
    onRequestDefaultSms: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        shape = AppCardShape,
        color = settingsCardBg(),
        border = appCardBorder(alpha = 0.5f),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsIconBadge(icon = Icons.Default.Forum, color = SettingsBadgeColors.Indigo)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "محرك الرسائل",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (settings.backupsFolderUri.isNotBlank()) {
                            "مسار النسخ التلقائي جاهز"
                        } else {
                            "النسخ اليدوي مفعّل"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    onClick = { if (!isDefaultSmsApp) onRequestDefaultSms() },
                    enabled = !isDefaultSmsApp,
                    shape = RoundedCornerShape(50),
                    color = if (isDefaultSmsApp) {
                        SettingsBadgeColors.Green.copy(alpha = 0.16f)
                    } else {
                        SettingsBadgeColors.Amber.copy(alpha = 0.2f)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("msg_settings_role_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (isDefaultSmsApp) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isDefaultSmsApp) SettingsBadgeColors.Green else SettingsBadgeColors.Amber,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (isDefaultSmsApp) "افتراضي" else "تفعيل الدور",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDefaultSmsApp) SettingsBadgeColors.Green else SettingsBadgeColors.Amber,
                        )
                    }
                }
            }

            // 2x3 Engineered Telemetry Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryStatTile("المحادثات", telemetry.threadCount, Icons.Default.Forum, SettingsBadgeColors.Indigo, Modifier.weight(1f))
                    TelemetryStatTile("غير مقروءة", telemetry.unreadCount, Icons.Default.MarkEmailUnread, SettingsBadgeColors.Red, Modifier.weight(1f))
                    TelemetryStatTile("المؤرشفة", telemetry.archivedCount, Icons.Default.Archive, SettingsBadgeColors.Slate, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryStatTile("المجدولة", telemetry.scheduledCount, Icons.AutoMirrored.Filled.ScheduleSend, SettingsBadgeColors.Blue, Modifier.weight(1f))
                    TelemetryStatTile("المميّزة", telemetry.starredCount, Icons.Default.Star, SettingsBadgeColors.Amber, Modifier.weight(1f))
                    TelemetryStatTile("القوالب", telemetry.templateCount, Icons.Default.Quickreply, SettingsBadgeColors.Teal, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatTile(
    label: String,
    value: Int,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.09f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun MessagesDefaultSimSelector(
    settings: AppSettings,
    onSelectSim: (Int) -> Unit,
) {
    val options = listOf(
        Triple(0, "تلقائي", MaterialTheme.colorScheme.onSurfaceVariant),
        Triple(1, settings.sim1Label.take(10), simColorFor(settings.sim1ColorHex, 1)),
        Triple(2, settings.sim2Label.take(10), simColorFor(settings.sim2ColorHex, 2)),
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "الشريحة الافتراضية للإرسال",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (slot, label, tint) ->
                val selected = settings.defaultSmsSim == slot
                val iconName = when (slot) {
                    1 -> settings.sim1IconName
                    2 -> settings.sim2IconName
                    else -> "SIM"
                }
                Surface(
                    onClick = { onSelectSim(slot) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) tint.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = if (selected) BorderStroke(1.2.dp, tint) else null,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("msg_settings_sim_$slot"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    ) {
                        Icon(simIconFor(iconName), contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MessagesDefaultModeSelector(
    selectedMode: String,
    onSelectMode: (String) -> Unit,
) {
    val modes = listOf(
        "AUTO" to "تلقائي ذكي",
        "INBOX" to "صندوق الوارد",
        "QUICK" to "مراسلة سريعة",
        "COMPOSE" to "إنشاء رسالة",
        "TEMPLATES" to "القوالب",
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "شاشة البداية عند فتح الرسائل",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            modes.forEach { (key, label) ->
                FilterChip(
                    selected = selectedMode == key,
                    onClick = { onSelectMode(key) },
                    label = { Text(label) },
                    colors = appFilterChipColors(),
                    shape = RoundedCornerShape(50),
                )
            }
        }
    }
}

@Composable
internal fun MessagesPreviewLinesSelector(
    lines: Int,
    onSelectLines: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "أسطر معاينة الرسالة",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1, 2, 3).forEach { count ->
                val selected = lines.coerceIn(1, 3) == count
                Surface(
                    onClick = { onSelectLines(count) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) settingsAccent() else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("msg_settings_lines_$count"),
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun MessagesSignatureEditorBlock(
    signatureText: String,
    visible: Boolean,
    onTextChange: (String) -> Unit,
) {
    val segInfo = remember(signatureText) { SmsSettingsHelper.computeSegments(signatureText) }
    AnimatedVisibility(visible = visible) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = signatureText,
                onValueChange = { if (it.length <= 120) onTextChange(it) },
                label = { Text("نص التوقيع التلقائي") },
                placeholder = { Text("مثال: مع تحياتي — أحمد") },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("msg_settings_signature_input"),
            )
            if (signatureText.isNotBlank()) {
                Text(
                    text = "يستهلك التوقيع: ${segInfo.charCount} حرف (${segInfo.encodingLabel})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
