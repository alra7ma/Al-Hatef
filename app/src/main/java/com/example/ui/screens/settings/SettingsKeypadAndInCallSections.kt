package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.KeypadLettersMode
import com.example.data.model.KeypadStyle
import kotlin.math.roundToInt

@Composable
internal fun FloatingPreviewControlBar(
    hasOverlayPerm: Boolean,
    isFloatingShowing: Boolean,
    onShowFloating: () -> Unit,
    onHideFloating: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
) {
    if (!hasOverlayPerm) {
        OutlinedButton(onClick = onRequestOverlayPerm, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تفعيل المعاينة العائمة فوق التطبيقات")
        }
    } else {
        OutlinedButton(
            onClick = if (isFloatingShowing) onHideFloating else onShowFloating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isFloatingShowing) "إخفاء المعاينة العائمة" else "إظهار المعاينة العائمة فوق التطبيقات")
        }
        if (isFloatingShowing) {
            Text(
                text = "اسحب المعاينة بالإصبع وكبّرها أو صغّرها بالقرص بإصبعين. تُغلق تلقائياً عند طي الإعدادات.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun SettingsKeypadCustomizerCard(
    settings: AppSettings,
    cornerDp: Dp,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    hasOverlayPerm: Boolean,
    isFloatingShowing: Boolean,
    onShowFloating: () -> Unit,
    onHideFloating: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    showHeader: Boolean = true,
) {
    SettingsSectionCard(
        title = "تخصيص لوحة الأرقام والبحث T9",
        subtitle = "افتح القسم لإظهار المعاينة الحية العائمة فوق التطبيقات مع التكبير والسحب.",
        cornerDp = cornerDp,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        showHeader = showHeader,
    ) {
        FloatingPreviewControlBar(
            hasOverlayPerm = hasOverlayPerm,
            isFloatingShowing = isFloatingShowing,
            onShowFloating = onShowFloating,
            onHideFloating = onHideFloating,
            onRequestOverlayPerm = onRequestOverlayPerm,
        )
        if (!isFloatingShowing) {
            LiveKeypadPreview(settings)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("الحروف تحت الأرقام", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(KeypadLettersMode.entries) { mode ->
                val sel = settings.keypadLettersMode == mode
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(keypadLettersMode = mode) } },
                    label = { Text(mode.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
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

        Text("شكل أزرار الأرقام", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(KeypadStyle.entries) { st ->
                val sel = settings.keypadStyle == st
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(keypadStyle = st) } },
                    label = { Text(st.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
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
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("الأحجام والمسافات", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())

        SettingsIntSliderRow("ارتفاع زر الرقم", settings.keypadButtonHeightDp, 48..92, "dp") { v ->
            onUpdateSettings { it.copy(keypadButtonHeightDp = v) }
        }
        SettingsIntSliderRow("حجم خط الرقم", settings.keypadDigitSizeSp, 18..38, "sp") { v ->
            onUpdateSettings { it.copy(keypadDigitSizeSp = v) }
        }
        SettingsIntSliderRow("حجم الحروف أسفل الرقم", settings.keypadLetterSizeSp, 8..16, "sp") { v ->
            onUpdateSettings { it.copy(keypadLetterSizeSp = v) }
        }
        SettingsIntSliderRow("المسافة بين الصفوف", settings.keypadRowSpacingDp, 4..24, "dp") { v ->
            onUpdateSettings { it.copy(keypadRowSpacingDp = v) }
        }
        SettingsIntSliderRow("استدارة الأزرار (للشكل الناعم)", settings.keypadCornerRadiusDp, 6..44, "dp") { v ->
            onUpdateSettings { it.copy(keypadCornerRadiusDp = v) }
        }
        SettingsIntSliderRow("حجم الرقم المكتوب بالأعلى", settings.dialNumberSizeSp, 22..46, "sp") { v ->
            onUpdateSettings { it.copy(dialNumberSizeSp = v) }
        }
        SettingsIntSliderRow("ارتفاع زر الاتصال", settings.callButtonHeightDp, 48..84, "dp") { v ->
            onUpdateSettings { it.copy(callButtonHeightDp = v) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("عرض زر الاتصال", style = MaterialTheme.typography.bodyMedium)
            Text(
                "${(settings.callButtonWidthPercent * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = settings.callButtonWidthPercent,
            onValueChange = { v -> onUpdateSettings { it.copy(callButtonWidthPercent = v.coerceIn(0.32f, 0.92f)) } },
            valueRange = 0.32f..0.92f,
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("خيارات العرض والراحة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        SettingsSwitchRow("إظهار زر النسخ بجانب الرقم", settings.keypadShowCopyButton) { v ->
            onUpdateSettings { it.copy(keypadShowCopyButton = v) }
        }
        SettingsSwitchRow("إظهار شارة الدولة والشبكة والتوقيت", settings.keypadShowCarrierBadge) { v ->
            onUpdateSettings { it.copy(keypadShowCarrierBadge = v) }
        }
        SettingsSwitchRow("إظهار اختصار رموز USSD بالأعلى", settings.keypadShowUssdButton) { v ->
            onUpdateSettings { it.copy(keypadShowUssdButton = v) }
        }
        SettingsSwitchRow("وضع اليد الواحدة", settings.oneHandedMode) { v ->
            onUpdateSettings { it.copy(oneHandedMode = v) }
        }
        if (settings.oneHandedMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.oneHandedRight,
                    onClick = { onUpdateSettings { it.copy(oneHandedRight = true) } },
                    label = { Text("يمين", fontWeight = if (settings.oneHandedRight) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContainerColor = settingsAccent(),
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
                FilterChip(
                    selected = !settings.oneHandedRight,
                    onClick = { onUpdateSettings { it.copy(oneHandedRight = false) } },
                    label = { Text("يسار", fontWeight = if (!settings.oneHandedRight) FontWeight.Bold else FontWeight.Medium) },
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
        SettingsSwitchRow("تحويل الأرقام العربية الشرقية تلقائياً", settings.convertEasternDigits) { v ->
            onUpdateSettings { it.copy(convertEasternDigits = v) }
        }
    }
}

@Composable
internal fun SettingsInCallCustomizerCard(
    settings: AppSettings,
    cornerDp: Dp,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    hasOverlayPerm: Boolean,
    isFloatingShowing: Boolean,
    onShowFloating: () -> Unit,
    onHideFloating: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenCallPreview: () -> Unit,
    showHeader: Boolean = true,
) {
    val bgOptions = listOf(
        "WARM_DARK" to "سيموني ليلي",
        "OCEAN_DARK" to "بحري داكن",
        "EMERALD_DARK" to "زمردي داكن",
        "ROYAL_DARK" to "ذهبي ليلي",
        "AMOLED" to "أسود نقي",
    )

    SettingsSectionCard(
        title = "تخصيص شاشة المكالمة",
        subtitle = "افتح القسم لإظهار معاينة المكالمة العائمة فوق التطبيقات وتكبيرها أو سحبها.",
        cornerDp = cornerDp,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        showHeader = showHeader,
    ) {
        FloatingPreviewControlBar(
            hasOverlayPerm = hasOverlayPerm,
            isFloatingShowing = isFloatingShowing,
            onShowFloating = onShowFloating,
            onHideFloating = onHideFloating,
            onRequestOverlayPerm = onRequestOverlayPerm,
        )
        if (!isFloatingShowing) {
            LiveInCallPreview(settings)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("نمط الخلفية الافتراضية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(bgOptions) { (key, label) ->
                val sel = settings.inCallBgStyle == key
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(inCallBgStyle = key) } },
                    label = { Text(label, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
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
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("الأحجام", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())

        SettingsIntSliderRow("حجم صورة/رمز المتصل", settings.inCallAvatarSizeDp, 72..160, "dp") { v ->
            onUpdateSettings { it.copy(inCallAvatarSizeDp = v) }
        }
        SettingsIntSliderRow("حجم اسم المتصل", settings.inCallNameSizeSp, 20..44, "sp") { v ->
            onUpdateSettings { it.copy(inCallNameSizeSp = v) }
        }
        SettingsIntSliderRow("حجم رقم المتصل", settings.inCallNumberSizeSp, 13..26, "sp") { v ->
            onUpdateSettings { it.copy(inCallNumberSizeSp = v) }
        }
        SettingsIntSliderRow("حجم أزرار التحكم", settings.inCallButtonSizeDp, 48..84, "dp") { v ->
            onUpdateSettings { it.copy(inCallButtonSizeDp = v) }
        }
        SettingsIntSliderRow("حجم زر إنهاء المكالمة", settings.inCallEndButtonSizeDp, 56..98, "dp") { v ->
            onUpdateSettings { it.copy(inCallEndButtonSizeDp = v) }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("الأدوات والخصوصية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        SettingsSwitchRow("إظهار الدولة والعلم", settings.inCallShowCountryBadge) { v ->
            onUpdateSettings { it.copy(inCallShowCountryBadge = v) }
        }
        SettingsSwitchRow("إظهار مؤقت المكالمة", settings.inCallShowTimer) { v ->
            onUpdateSettings { it.copy(inCallShowTimer = v) }
        }
        SettingsSwitchRow("إظهار زر الملاحظة", settings.inCallShowNoteButton) { v ->
            onUpdateSettings { it.copy(inCallShowNoteButton = v) }
        }
        SettingsSwitchRow("إظهار زر الكشاف", settings.inCallShowTorchButton) { v ->
            onUpdateSettings { it.copy(inCallShowTorchButton = v) }
        }
        SettingsSwitchRow("إظهار الآلة الحاسبة", settings.inCallShowCalcButton) { v ->
            onUpdateSettings { it.copy(inCallShowCalcButton = v) }
        }
        SettingsSwitchRow("إظهار نص المكالمة الجاهز", settings.inCallShowScriptButton) { v ->
            onUpdateSettings { it.copy(inCallShowScriptButton = v) }
        }
        SettingsSwitchRow("إظهار ملخص ما بعد المكالمة", settings.showPostCallSummary) { v ->
            onUpdateSettings { it.copy(showPostCallSummary = v) }
        }
        SettingsSwitchRow("إخفاء بيانات المتصل على شاشة القفل", settings.hideCallerOnLockscreen) { v ->
            onUpdateSettings { it.copy(hideCallerOnLockscreen = v) }
        }
        SettingsSwitchRow("تمويه شاشة المكالمة عند قفل الهاتف", settings.lockScreenPrivacyBlur) { v ->
            onUpdateSettings { it.copy(lockScreenPrivacyBlur = v) }
        }
        SettingsSwitchRow("مكبر الصوت تلقائياً عند الإبعاد عن الأذن", settings.autoSpeakerOnMove) { v ->
            onUpdateSettings { it.copy(autoSpeakerOnMove = v) }
        }
        SettingsSwitchRow("اهتزاز عند انتهاء المكالمة", settings.disconnectVibrate) { v ->
            onUpdateSettings { it.copy(disconnectVibrate = v) }
        }

        Button(onClick = onOpenCallPreview, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("معاينة شاشة المكالمة الآن")
        }
    }
}
