package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeMode
import com.example.data.model.KeypadLettersMode
import com.example.data.model.KeypadStyle
import com.example.ui.components.SIM_COLOR_OPTIONS
import com.example.ui.components.SIM_ICON_OPTIONS
import com.example.ui.components.simColorFor
import kotlin.math.roundToInt

/**
 * Unified hub consolidating every keypad & keypad-appearance setting in one place.
 * Automatically opens an interactive, draggable, pinch-to-zoom Vivo V25e (9:20) live preview
 * upon entering and automatically closes it upon exiting.
 */
@Composable
internal fun KeypadSettingsPage(
    settings: AppSettings,
    cornerDp: Dp,
    hasOverlayPerm: Boolean,
    isFloatingShowing: Boolean,
    onShowFloating: () -> Unit,
    onHideFloating: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    // Auto-open the Vivo V25e live preview when entering Keypad Settings.
    var previewVisible by remember { mutableStateOf(true) }

    // Automatically close any system-wide overlay preview when leaving Keypad Settings.
    DisposableEffect(Unit) {
        onDispose {
            onHideFloating()
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        selectedContainerColor = settingsAccent(),
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SettingsPageHeader(
                    title = "لوحة الأرقام ومظهرها",
                    subtitle = "كل إعدادات اللوحة والأحرف والأزرار والشرائح والصوت في مكان واحد",
                    showBack = true,
                    onBack = onBack,
                    trailingAction = {
                        Surface(
                            onClick = { previewVisible = !previewVisible },
                            shape = RoundedCornerShape(50),
                            color = if (previewVisible) settingsAccent() else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Default.PhoneAndroid,
                                    contentDescription = if (previewVisible) "إخفاء معاينة Vivo V25e" else "إظهار معاينة Vivo V25e",
                                    tint = if (previewVisible) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (previewVisible) "إخفاء" else "معاينة",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (previewVisible) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    },
                )
            }

            // 1. Appearance, Theme, Style, Letters & Dimensions
            item {
                SettingsSectionHeader("المظهر والشكل والأحرف T9")
                SettingsSectionCard(
                    title = "تخصيص المظهر والأبعاد",
                    subtitle = "شاهد كل تغيير فوراً على شاشة Vivo V25e",
                    cornerDp = cornerDp,
                    icon = Icons.Default.Palette,
                    showHeader = false,
                ) {
                    Text("السمة اللونية:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AppThemeMode.entries) { mode ->
                            val sel = settings.themeMode == mode
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                label = { Text(mode.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                            )
                        }
                    }

                    Text("الحروف تحت الأرقام:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(KeypadLettersMode.entries) { mode ->
                            val sel = settings.keypadLettersMode == mode
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdateSettings { it.copy(keypadLettersMode = mode) } },
                                label = { Text(mode.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                            )
                        }
                    }

                    Text("شكل أزرار الأرقام:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(KeypadStyle.entries) { st ->
                            val sel = settings.keypadStyle == st
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdateSettings { it.copy(keypadStyle = st) } },
                                label = { Text(st.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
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
                    SettingsIntSliderRow("استدارة الأزرار", settings.keypadCornerRadiusDp, 6..44, "dp") { v ->
                        onUpdateSettings { it.copy(keypadCornerRadiusDp = v) }
                    }
                    SettingsIntSliderRow("حجم الرقم المكتوب بالأعلى", settings.dialNumberSizeSp, 22..46, "sp") { v ->
                        onUpdateSettings { it.copy(dialNumberSizeSp = v) }
                    }
                }
            }

            // 2. Call Button & Dual SIM controls on the keypad
            item {
                SettingsSectionHeader("زر الاتصال وشرائح SIM على اللوحة")
                SettingsGroupedCard {
                    SettingsDropdownItem(
                        title = "وضع زر الاتصال",
                        subtitle = "لمس مباشر أو سحب جانبي لإجراء المكالمة",
                        icon = Icons.Default.TouchApp,
                        iconColor = SettingsBadgeColors.Green,
                        selectedValue = settings.keypadCallButtonMode,
                        options = listOf("TAP" to "لمس", "SWIPE" to "سحب"),
                        showDividerAfter = true,
                        onSelect = { v -> onUpdateSettings { it.copy(keypadCallButtonMode = v) } },
                    )
                    SettingsToggleItem(
                        title = "زر اتصال مستقل لكل شريحة",
                        subtitle = "يعرض زرّي اتصال على لوحة الأرقام بدل اختيار الشريحة",
                        icon = Icons.Default.Call,
                        iconColor = SettingsBadgeColors.Teal,
                        checked = settings.keypadDualSimCallButtons,
                        showDividerAfter = true,
                    ) { v -> onUpdateSettings { it.copy(keypadDualSimCallButtons = v) } }
                    SettingsToggleItem(
                        title = "تبديل ترتيب الشريحة 1 والشريحة 2",
                        icon = Icons.Default.SwapHoriz,
                        iconColor = SettingsBadgeColors.Indigo,
                        checked = settings.simButtonsSwapped,
                        showDividerAfter = false,
                    ) { v -> onUpdateSettings { it.copy(simButtonsSwapped = v) } }
                }
            }

            item {
                SettingsSectionCard(
                    title = "أبعاد زر الاتصال ومظهر الشرائح",
                    cornerDp = cornerDp,
                    showHeader = false,
                ) {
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
                    Text("مكان أزرار الشرائح:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("RIGHT" to "يمين", "CENTER" to "وسط", "LEFT" to "يسار").forEach { (key, label) ->
                            val sel = settings.simButtonsAlign == key
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdateSettings { it.copy(simButtonsAlign = key) } },
                                label = { Text(label, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                            )
                        }
                    }
                    KeypadSimMiniPicker(
                        title = "لون وأيقونة الشريحة 1 (${settings.sim1Label.ifBlank { "الشريحة 1" }})",
                        selectedColorHex = settings.sim1ColorHex,
                        selectedIconName = settings.sim1IconName,
                        fallbackSlot = 1,
                        chipColors = chipColors,
                        onColorPick = { hex -> onUpdateSettings { it.copy(sim1ColorHex = hex) } },
                        onIconPick = { key -> onUpdateSettings { it.copy(sim1IconName = key) } },
                    )
                    KeypadSimMiniPicker(
                        title = "لون وأيقونة الشريحة 2 (${settings.sim2Label.ifBlank { "الشريحة 2" }})",
                        selectedColorHex = settings.sim2ColorHex,
                        selectedIconName = settings.sim2IconName,
                        fallbackSlot = 2,
                        chipColors = chipColors,
                        onColorPick = { hex -> onUpdateSettings { it.copy(sim2ColorHex = hex) } },
                        onIconPick = { key -> onUpdateSettings { it.copy(sim2IconName = key) } },
                    )
                }
            }

            // 3. Display, Shortcuts, One-Handed & Recents Integration
            item {
                SettingsSectionHeader("العرض والاختصارات والتكامل")
                SettingsGroupedCard {
                    SettingsToggleItem("زر النسخ بجانب الرقم", icon = Icons.Default.ContentCopy, iconColor = SettingsBadgeColors.Blue, checked = settings.keypadShowCopyButton, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(keypadShowCopyButton = v) }
                    }
                    SettingsToggleItem("زر اللصق من الحافظة", "يُظهر «لصق» عند نسخ رقم جديد", icon = Icons.Default.ContentPaste, iconColor = SettingsBadgeColors.Indigo, checked = settings.keypadShowPasteButton, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(keypadShowPasteButton = v) }
                    }
                    SettingsToggleItem("شارة الدولة والشبكة والتوقيت", icon = Icons.Outlined.Badge, iconColor = SettingsBadgeColors.Teal, checked = settings.keypadShowCarrierBadge, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(keypadShowCarrierBadge = v) }
                    }
                    SettingsToggleItem("اختصار رموز USSD بالأعلى", icon = Icons.Outlined.Tag, iconColor = SettingsBadgeColors.Purple, checked = settings.keypadShowUssdButton, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(keypadShowUssdButton = v) }
                    }
                    SettingsToggleItem("تحويل الأرقام العربية الشرقية تلقائياً", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Amber, checked = settings.convertEasternDigits, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(convertEasternDigits = v) }
                    }
                    SettingsToggleItem("وضع اليد الواحدة", "تقريب الأزرار لسهولة الوصول بإبهام واحد", icon = Icons.Default.PhoneAndroid, iconColor = SettingsBadgeColors.Coral, checked = settings.oneHandedMode, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(oneHandedMode = v) }
                    }
                    SettingsToggleItem("زر لوحة المفاتيح العائم في الأخيرة", "زر عائم يفتح لوحة المفاتيح فوق السجل", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Blue, checked = settings.recentsShowKeypadFab, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(recentsShowKeypadFab = v) }
                    }
                    SettingsToggleItem("إبقاء لوحة الأرقام مفتوحة في الأخيرة", "تبقى أسفل السجل مع سهم لطيّها", icon = Icons.Default.Keyboard, iconColor = SettingsBadgeColors.Teal, checked = settings.recentsKeepKeypadOpen, showDividerAfter = false) { v ->
                        onUpdateSettings { it.copy(recentsKeepKeypadOpen = v) }
                    }
                }
            }

            if (settings.oneHandedMode) {
                item {
                    SettingsSectionCard(title = "جهة اليد الواحدة", cornerDp = cornerDp, showHeader = false) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.oneHandedRight,
                                onClick = { onUpdateSettings { it.copy(oneHandedRight = true) } },
                                label = { Text("يمين", fontWeight = if (settings.oneHandedRight) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                            )
                            FilterChip(
                                selected = !settings.oneHandedRight,
                                onClick = { onUpdateSettings { it.copy(oneHandedRight = false) } },
                                label = { Text("يسار", fontWeight = if (!settings.oneHandedRight) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                            )
                        }
                    }
                }
            }

            // 4. Sound, Vibration & Prayer Mode (#)
            item {
                SettingsSectionHeader("الصوت والاهتزاز ووضع الصلاة")
                SettingsGroupedCard {
                    SettingsToggleItem("نغمات لوحة المفاتيح", icon = Icons.Default.MusicNote, iconColor = SettingsBadgeColors.Red, checked = settings.keypadSound, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(keypadSound = v) }
                    }
                    SettingsToggleItem("نغمات أثناء المكالمة", "نقرة لكل زر أثناء المكالمة", icon = Icons.Default.PhoneInTalk, iconColor = SettingsBadgeColors.Orange, checked = settings.inCallDialpadTones, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallDialpadTones = v) }
                    }
                    SettingsToggleItem("اهتزاز الأزرار", "يهتز عند كل ضغطة حتى لو كان اهتزاز اللمس مغلقاً", icon = Icons.Default.Vibration, iconColor = SettingsBadgeColors.Amber, checked = settings.keypadForceVibrate || settings.keypadVibrate, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(keypadForceVibrate = v, keypadVibrate = v) }
                    }
                    SettingsDropdownItem(
                        title = "قوة الاهتزاز",
                        subtitle = "شدة الاهتزاز عند الضغط على الأرقام",
                        icon = Icons.Default.Tune,
                        iconColor = SettingsBadgeColors.Coral,
                        selectedValue = settings.keypadVibrationStrength,
                        options = listOf(0 to "خفيف", 1 to "متوسط", 2 to "قوي"),
                        showDividerAfter = true,
                        onSelect = { v -> onUpdateSettings { it.copy(keypadVibrationStrength = v) } },
                    )
                    SettingsToggleItem(
                        title = "وضع الصلاة بالضغط المطول على #",
                        subtitle = "ضغطة مطولة ثانيتين تكتم الصوت مؤقتاً ثم تعيده تلقائياً",
                        icon = Icons.Default.NotificationsOff,
                        iconColor = SettingsBadgeColors.Purple,
                        checked = settings.prayerModeOnHashLongPress,
                        showDividerAfter = false,
                    ) { v -> onUpdateSettings { it.copy(prayerModeOnHashLongPress = v) } }
                }
            }

            if (settings.prayerModeOnHashLongPress) {
                item {
                    SettingsSectionCard(title = "مدة وضع الصلاة", cornerDp = cornerDp, showHeader = false) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0 to "اسأل كل مرة", 15 to "15 د", 20 to "20 د", 30 to "30 د", 45 to "45 د", 60 to "60 د", 90 to "90 د")) { (mins, label) ->
                                val sel = settings.prayerModeDurationMin == mins
                                FilterChip(
                                    selected = sel,
                                    onClick = { onUpdateSettings { it.copy(prayerModeDurationMin = mins) } },
                                    label = { Text(label, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                    shape = RoundedCornerShape(50),
                                    border = null,
                                    colors = chipColors,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Auto-opened, draggable, pinch-to-zoom Vivo V25e live preview floating over Keypad Settings
        VivoV25eFloatingPreviewHost(
            settings = settings,
            visible = previewVisible,
            hasOverlayPerm = hasOverlayPerm,
            isSystemFloatingShowing = isFloatingShowing,
            onToggleSystemFloating = {
                when {
                    !hasOverlayPerm -> onRequestOverlayPerm()
                    isFloatingShowing -> onHideFloating()
                    else -> {
                        previewVisible = false
                        onShowFloating()
                    }
                }
            },
            onDismiss = { previewVisible = false },
            onRestore = {
                if (isFloatingShowing) onHideFloating()
                previewVisible = true
            },
        )
    }
}

@Composable
private fun KeypadSimMiniPicker(
    title: String,
    selectedColorHex: String,
    selectedIconName: String,
    fallbackSlot: Int,
    chipColors: androidx.compose.material3.SelectableChipColors,
    onColorPick: (String) -> Unit,
    onIconPick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(SIM_COLOR_OPTIONS) { (hex, label) ->
                val color = simColorFor(hex, fallbackSlot)
                val selected = selectedColorHex.equals(hex, ignoreCase = true)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = label }
                        .clickable { onColorPick(hex) },
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SIM_ICON_OPTIONS) { opt ->
                val sel = selectedIconName == opt.key
                FilterChip(
                    selected = sel,
                    onClick = { onIconPick(opt.key) },
                    leadingIcon = { Icon(opt.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(opt.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = chipColors,
                )
            }
        }
    }
}
