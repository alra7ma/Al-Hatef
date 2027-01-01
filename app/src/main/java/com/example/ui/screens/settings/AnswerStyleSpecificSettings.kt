package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AnswerStyle
import com.example.data.model.AnswerStyleGroup
import com.example.data.model.AppSettings
import com.example.data.model.settingsGroup
import com.example.data.model.supportsHandleColor

/**
 * Displays tailored settings strictly matching the active [AnswerStyle] (or its group),
 * so irrelevant controls (like drag-ring options for tap buttons) are never shown.
 */
@Composable
internal fun AnswerStyleSpecificSettingsSection(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val style = settings.answerStyle
    val group = style.settingsGroup()

    SettingsSectionHeader("إعدادات «${style.labelAr}» • ${group.labelAr}")
    SettingsGroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(settingsAccent().copy(alpha = 0.08f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = null,
                tint = settingsAccent(),
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = group.labelAr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = settingsAccent(),
                )
                Text(
                    text = group.descriptionAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SettingsRowDivider()

        // 1. Style-specific handle color picker (only for styles with a solid draggable handle)
        if (style.supportsHandleColor()) {
            HandleColorChoiceRow(
                greenHandle = settings.answerGreenHandle,
                goldHandle = settings.answerGoldHandle,
                onPick = { green, gold ->
                    onUpdateSettings { it.copy(answerGreenHandle = green, answerGoldHandle = gold) }
                },
            )
            SettingsRowDivider()
        }

        // 2. Group-specific controls
        when (group) {
            AnswerStyleGroup.SINGLE_SLIDER -> {
                SettingsDropdownItem(
                    title = "ارتفاع شريط التمرير",
                    icon = Icons.Default.Swipe,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.answerBarSize,
                    options = listOf("NORMAL" to "عادي", "LARGE" to "كبير"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(answerBarSize = v) } },
                )
                TrackOpacitySliderRow(settings.answerTrackOpacityPct) { v ->
                    onUpdateSettings { it.copy(answerTrackOpacityPct = v) }
                }
                SettingsRowDivider()
                SettingsToggleItem("إظهار نص «مرّر للرد»", icon = Icons.AutoMirrored.Filled.Label, iconColor = SettingsBadgeColors.Blue, checked = settings.answerShowLabels, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerShowLabels = v) }
                }
                SettingsToggleItem("حلقة منقطة حول المقبض", icon = Icons.Default.RadioButtonChecked, iconColor = SettingsBadgeColors.Coral, checked = settings.answerDottedRingTrack, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerDottedRingTrack = v) }
                }
                SettingsToggleItem("مسافة سحب كاملة للرد", "يقلل الرد العرضي داخل الجيب", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Teal, checked = settings.answerCircleMustReachBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerCircleMustReachBtn = v) }
                }
                SettingsToggleItem("توسيع عرض المسار", "مسافة تمرير أطول وأوضح", icon = Icons.Default.SwapHoriz, iconColor = SettingsBadgeColors.Amber, checked = settings.answerLongerCircleDrag, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(answerLongerCircleDrag = v) }
                }
            }

            AnswerStyleGroup.DUAL_SLIDERS -> {
                SettingsDropdownItem(
                    title = "سُمك المسارين",
                    icon = Icons.Default.Swipe,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.answerBarSize,
                    options = listOf("NORMAL" to "عادي", "LARGE" to "عريض"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(answerBarSize = v) } },
                )
                TrackOpacitySliderRow(settings.answerTrackOpacityPct) { v ->
                    onUpdateSettings { it.copy(answerTrackOpacityPct = v) }
                }
                SettingsRowDivider()
                SettingsToggleItem("عكس ترتيب الرد والرفض", "وضع مسار الرفض فوق مسار الرد", icon = Icons.Default.SwapVert, iconColor = SettingsBadgeColors.Purple, checked = settings.answerSwapButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerSwapButtons = v) }
                }
                SettingsToggleItem("إظهار النصوص داخل المسارات", icon = Icons.AutoMirrored.Filled.Label, iconColor = SettingsBadgeColors.Blue, checked = settings.answerShowLabels, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerShowLabels = v) }
                }
                SettingsToggleItem("حلقة منقطة حول المقابض", icon = Icons.Default.RadioButtonChecked, iconColor = SettingsBadgeColors.Coral, checked = settings.answerDottedRingTrack, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerDottedRingTrack = v) }
                }
                SettingsToggleItem("يجب الوصول لنهاية المسار", "لا يُنفّذ الإجراء إلا قرب النهاية", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Teal, checked = settings.answerCircleMustReachBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerCircleMustReachBtn = v) }
                }
                SettingsToggleItem("توسيع عرض المسارين", icon = Icons.Default.SwapHoriz, iconColor = SettingsBadgeColors.Amber, checked = settings.answerLongerCircleDrag, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(answerLongerCircleDrag = v) }
                }
            }

            AnswerStyleGroup.CIRCLE_DRAG -> {
                SettingsToggleItem(
                    title = "جعل الدائرة فارغة",
                    subtitle = "عرض حلقة مفرغة بدلاً من دائرة ممتلئة",
                    icon = Icons.Default.RadioButtonUnchecked,
                    iconColor = SettingsBadgeColors.Indigo,
                    checked = settings.answerEmptyCircle,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(answerEmptyCircle = v) } }
                HandleSizeSliderRow(
                    title = if (settings.answerEmptyCircle) "حجم الدائرة الفارغة" else "حجم دائرة السحب",
                    value = settings.answerHandleSizeDp,
                    range = 52..74,
                ) { v -> onUpdateSettings { it.copy(answerHandleSizeDp = v) } }
                SettingsRowDivider()
                TrackOpacitySliderRow(settings.answerTrackOpacityPct) { v ->
                    onUpdateSettings { it.copy(answerTrackOpacityPct = v) }
                }
                SettingsRowDivider()
                SettingsToggleItem("عكس جهة الرد والرفض", "تبديل اليمين واليسار حسب اليد المفضلة", icon = Icons.Default.SwapHoriz, iconColor = SettingsBadgeColors.Purple, checked = settings.answerSwapButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerSwapButtons = v) }
                }
                SettingsToggleItem("إظهار تسمية «رد» و«رفض»", icon = Icons.AutoMirrored.Filled.Label, iconColor = SettingsBadgeColors.Blue, checked = settings.answerShowLabels, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerShowLabels = v) }
                }
                SettingsToggleItem("مسار منقط حول الدائرة", icon = Icons.Default.RadioButtonChecked, iconColor = SettingsBadgeColors.Coral, checked = settings.answerDottedRingTrack, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerDottedRingTrack = v) }
                }
                SettingsToggleItem("يجب أن تصل الدائرة إلى الزر", "لا يتم الرد أو الرفض إلا عند الوصول للأيقونة", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Teal, checked = settings.answerCircleMustReachBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerCircleMustReachBtn = v) }
                }
                SettingsToggleItem("سحب أطول للدائرة", "مسافة سحب أفقية إضافية لمنع الرد العرضي", icon = Icons.Default.SwapHoriz, iconColor = SettingsBadgeColors.Amber, checked = settings.answerLongerCircleDrag, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(answerLongerCircleDrag = v) }
                }
            }

            AnswerStyleGroup.OPPO_VERTICAL -> {
                SettingsDropdownItem(
                    title = "طول مساري السحب العمودي",
                    icon = Icons.Default.SwapVert,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.answerBarSize,
                    options = listOf("NORMAL" to "عادي", "LARGE" to "طويل"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(answerBarSize = v) } },
                )
                HandleSizeSliderRow("حجم دائرة السحب", settings.answerHandleSizeDp, 50..68) { v ->
                    onUpdateSettings { it.copy(answerHandleSizeDp = v) }
                }
                SettingsRowDivider()
                TrackOpacitySliderRow(settings.answerTrackOpacityPct) { v ->
                    onUpdateSettings { it.copy(answerTrackOpacityPct = v) }
                }
                SettingsRowDivider()
                SettingsToggleItem("إطار شفاف للأزرار", "أسلوب زجاجي خفيف بإطار ملون", icon = Icons.Default.Smartphone, iconColor = SettingsBadgeColors.Red, checked = settings.answerHuaweiStyle, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerHuaweiStyle = v) }
                }
                SettingsToggleItem("تبديل جهة الرد والرفض", "عكس اليمين واليسار لراحة يدك", icon = Icons.Default.SwapHoriz, iconColor = SettingsBadgeColors.Purple, checked = settings.answerSwapButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerSwapButtons = v) }
                }
                SettingsToggleItem("إظهار تسمية «رد» و«رفض»", icon = Icons.AutoMirrored.Filled.Label, iconColor = SettingsBadgeColors.Blue, checked = settings.answerShowLabels, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerShowLabels = v) }
                }
                SettingsToggleItem("حلقة منقطة حول المقبض", icon = Icons.Default.RadioButtonChecked, iconColor = SettingsBadgeColors.Coral, checked = settings.answerDottedRingTrack, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerDottedRingTrack = v) }
                }
                SettingsToggleItem("يجب الوصول لأعلى المسار", "يقلل الرد العرضي داخل الجيب", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Teal, checked = settings.answerCircleMustReachBtn, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(answerCircleMustReachBtn = v) }
                }
            }

            AnswerStyleGroup.IPHONE_SLIDER -> {
                SettingsDropdownItem(
                    title = "ارتفاع شريط التمرير الزجاجي",
                    icon = Icons.Default.Swipe,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.answerBarSize,
                    options = listOf("NORMAL" to "عادي", "LARGE" to "كبير"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(answerBarSize = v) } },
                )
                TrackOpacitySliderRow(settings.answerTrackOpacityPct) { v ->
                    onUpdateSettings { it.copy(answerTrackOpacityPct = v) }
                }
                SettingsRowDivider()
                SettingsToggleItem("إظهار نص «مرّر للرد» وتسمية الرفض", icon = Icons.AutoMirrored.Filled.Label, iconColor = SettingsBadgeColors.Blue, checked = settings.answerShowLabels, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerShowLabels = v) }
                }
                SettingsToggleItem("حلقة منقطة حول المقبض", icon = Icons.Default.RadioButtonChecked, iconColor = SettingsBadgeColors.Coral, checked = settings.answerDottedRingTrack, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerDottedRingTrack = v) }
                }
                SettingsToggleItem("مسافة سحب كاملة للرد", "يقلل الرد العرضي داخل الجيب", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Teal, checked = settings.answerCircleMustReachBtn, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerCircleMustReachBtn = v) }
                }
                SettingsToggleItem("توسيع عرض الشريط", "مسافة تمرير أطول وأوضح", icon = Icons.Default.SwapHoriz, iconColor = SettingsBadgeColors.Amber, checked = settings.answerLongerCircleDrag, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(answerLongerCircleDrag = v) }
                }
            }

            AnswerStyleGroup.ROUND_BUTTONS -> {
                HandleSizeSliderRow("حجم الأزرار الدائرية", settings.answerHandleSizeDp, 56..84) { v ->
                    onUpdateSettings { it.copy(answerHandleSizeDp = v) }
                }
                SettingsRowDivider()
                SettingsToggleItem("نمط هواوي: إطار شفاف", "دوائر بإطار ملون وخلفية زجاجية خفيفة", icon = Icons.Default.Smartphone, iconColor = SettingsBadgeColors.Red, checked = settings.answerHuaweiStyle, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerHuaweiStyle = v) }
                }
                SettingsToggleItem("تبديل مكان زرّي الرد والرفض", "عكس اليمين واليسار لراحة يدك", icon = Icons.Default.SwapHoriz, iconColor = SettingsBadgeColors.Purple, checked = settings.answerSwapButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerSwapButtons = v) }
                }
                SettingsToggleItem("إظهار «رد» و«رفض» أسفل الأزرار", icon = Icons.AutoMirrored.Filled.Label, iconColor = SettingsBadgeColors.Blue, checked = settings.answerShowLabels, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(answerShowLabels = v) }
                }
            }

            AnswerStyleGroup.BIG_BUTTONS -> {
                SettingsDropdownItem(
                    title = "ارتفاع الأزرار الكبيرة",
                    icon = Icons.Default.TouchApp,
                    iconColor = SettingsBadgeColors.Indigo,
                    selectedValue = settings.answerBarSize,
                    options = listOf("NORMAL" to "عادي", "LARGE" to "كبير جداً"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(answerBarSize = v) } },
                )
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SettingsIntSliderRow("استدارة حواف الأزرار", settings.answerButtonCornerDp, 10..42, "dp") { v ->
                        onUpdateSettings { it.copy(answerButtonCornerDp = v) }
                    }
                }
                SettingsRowDivider()
                SettingsToggleItem("نمط هواوي: إطار شفاف", icon = Icons.Default.Smartphone, iconColor = SettingsBadgeColors.Red, checked = settings.answerHuaweiStyle, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerHuaweiStyle = v) }
                }
                SettingsToggleItem("تبديل مكان زرّي الرد والرفض", icon = Icons.Default.SwapHoriz, iconColor = SettingsBadgeColors.Purple, checked = settings.answerSwapButtons, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(answerSwapButtons = v) }
                }
                SettingsToggleItem("إظهار النصوص داخل الأزرار", icon = Icons.AutoMirrored.Filled.Label, iconColor = SettingsBadgeColors.Blue, checked = settings.answerShowLabels, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(answerShowLabels = v) }
                }
            }
        }
    }
}

@Composable
private fun HandleColorChoiceRow(
    greenHandle: Boolean,
    goldHandle: Boolean,
    onPick: (green: Boolean, gold: Boolean) -> Unit,
) {
    val active = when {
        goldHandle -> "GOLD"
        greenHandle -> "GREEN"
        else -> "WHITE"
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Palette, contentDescription = null, tint = SettingsBadgeColors.Amber, modifier = Modifier.size(18.dp))
            Text("لون مقبض السحب", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("WHITE", "أبيض", Color(0xFFE5E7EB)),
                Triple("GREEN", "أخضر", Color(0xFF10B981)),
                Triple("GOLD", "ذهبي", Color(0xFFF59E0B)),
            ).forEach { (key, label, swatch) ->
                val selected = active == key
                FilterChip(
                    selected = selected,
                    onClick = {
                        when (key) {
                            "GREEN" -> onPick(true, false)
                            "GOLD" -> onPick(false, true)
                            else -> onPick(false, false)
                        }
                    },
                    leadingIcon = {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(swatch))
                    },
                    label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContainerColor = settingsAccent(),
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun TrackOpacitySliderRow(
    opacityPct: Int,
    onChange: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Opacity, contentDescription = null, tint = SettingsBadgeColors.Blue, modifier = Modifier.size(16.dp))
            Text("شفافية خلفية المسار", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SettingsIntSliderRow("وضوح المسار", opacityPct, 10..60, "%", onChange)
    }
}

@Composable
private fun HandleSizeSliderRow(
    title: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        SettingsIntSliderRow(title, value.coerceIn(range), range, "dp", onChange)
    }
}
