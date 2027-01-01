package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.ui.components.appFilterChipColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IncomingAnswerStyleStepSection(
    settings: AppSettings,
    onOpenAnswerStyle: () -> Unit,
    onOpenQuickReject: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    if (!settings.answerStyleConfirmed) {
        SettingsSectionHeader("الخطوة 1: اختر نمط الرد أولاً")
        SettingsGroupedCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "اختر نمط الرد الذي تفضّله للمكالمات الواردة أولاً لتظهر لك بقية الإعدادات تلقائياً.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnswerStyle.entries.forEach { style ->
                        val selected = settings.answerStyle == style
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdateSettings {
                                    it.copy(answerStyle = style, answerStyleConfirmed = true)
                                }
                            },
                            label = { Text(style.labelAr, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else {
                                null
                            },
                            colors = appFilterChipColors(),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("incoming_step_style_${style.name.lowercase()}"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onOpenAnswerStyle,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_answer_style_picker_button"),
                    ) {
                        Text("عرض التفاصيل")
                    }
                    Button(
                        onClick = { onUpdateSettings { it.copy(answerStyleConfirmed = true) } },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("confirm_answer_style_button"),
                    ) {
                        Text("تأكيد النمط ومتابعة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    } else {
        SettingsSectionHeader("طريقة الرد الأساسية")
        SettingsGroupedCard {
            SettingsNavRow(
                title = "نمط الرد",
                subtitle = "${AnswerStyle.entries.size} طرق مختلفة للرد والرفض",
                valueText = settings.answerStyle.labelAr,
                icon = Icons.Default.TouchApp,
                iconColor = SettingsBadgeColors.Green,
                showDividerAfter = true,
                onClick = onOpenAnswerStyle,
            )
            SettingsNavRow(
                title = "ردود الرفض السريعة الجاهزة",
                subtitle = "رسائل معدّة مسبقاً تُرسل عند رفض المكالمة",
                icon = Icons.AutoMirrored.Filled.Message,
                iconColor = SettingsBadgeColors.Blue,
                showDividerAfter = false,
                onClick = onOpenQuickReject,
            )
        }
    }
}
