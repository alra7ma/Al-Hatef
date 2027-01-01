package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings

@Composable
internal fun SettingsCallSimAndSummaryCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val sim1Name = settings.sim1Label.ifBlank { "شريحة 1" }
    val sim2Name = settings.sim2Label.ifBlank { "شريحة 2" }
    val simOptions = listOf(
        1 to sim1Name,
        2 to sim2Name,
        0 to "اسأل كل مرة",
    )

    SettingsSectionHeader("الاتصال وملخص المكالمة")
    SettingsGroupedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsIconBadge(icon = Icons.Default.SimCard, color = SettingsBadgeColors.Blue)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "تحديد شريحة الاتصال",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "اختر الشريحة الافتراضية للمكالمات الصادرة أو اسأل قبل كل اتصال",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                simOptions.forEach { (slot, label) ->
                    val selected = settings.defaultSim == slot
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateSettings { it.copy(defaultSim = slot) } },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        leadingIcon = if (slot in 1..2) {
                            {
                                Icon(
                                    imageVector = Icons.Default.SimCard,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else null,
                        shape = RoundedCornerShape(50),
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = settingsAccent(),
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_default_sim_$slot"),
                    )
                }
            }
        }
        SettingsRowDivider()
        SettingsToggleItem(
            title = "شاشة ملخص المكالمة",
            subtitle = if (settings.showPostCallSummary) {
                "مفعّلة • تظهر بعد انتهاء المكالمة مع الخيارات أدناه"
            } else {
                "متوقفة افتراضياً • فعّلها لإظهار خياراتها وتخصيصها"
            },
            icon = Icons.Default.Receipt,
            iconColor = SettingsBadgeColors.Indigo,
            checked = settings.showPostCallSummary,
            showDividerAfter = settings.showPostCallSummary,
        ) { enabled ->
            onUpdateSettings { it.copy(showPostCallSummary = enabled) }
        }
        AnimatedVisibility(
            visible = settings.showPostCallSummary,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            PostCallSummarySubOptions(
                settings = settings,
                showTrailingDivider = false,
                onUpdateSettings = onUpdateSettings,
            )
        }
    }
}

@Composable
internal fun PostCallSummarySubOptions(
    settings: AppSettings,
    showTrailingDivider: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsDropdownItem(
            title = "بقاء شاشة ملخص المكالمة",
            subtitle = "المدة التي تبقى فيها شاشة «انتهت المكالمة» قبل الإغلاق التلقائي",
            icon = Icons.Default.Timer,
            iconColor = SettingsBadgeColors.Orange,
            selectedValue = settings.inCallEndScreenDurationSec,
            options = listOf(
                1 to "ثانية واحدة (افتراضي)",
                3 to "3 ثوانٍ",
                5 to "5 ثوانٍ",
                -1 to "حتى ألمس الشاشة",
            ),
            showDividerAfter = true,
            onSelect = { duration -> onUpdateSettings { it.copy(inCallEndScreenDurationSec = duration) } },
        )
        SettingsToggleItem(
            title = "زرا «معاودة الاتصال» و«إغلاق»",
            subtitle = "إظهار أزرار الإجراء السريع داخل شاشة ملخص المكالمة",
            icon = Icons.Default.Replay,
            iconColor = SettingsBadgeColors.Green,
            checked = settings.inCallPostCallButtons,
            showDividerAfter = showTrailingDivider,
        ) { enabled ->
            onUpdateSettings { it.copy(inCallPostCallButtons = enabled) }
        }
    }
}
