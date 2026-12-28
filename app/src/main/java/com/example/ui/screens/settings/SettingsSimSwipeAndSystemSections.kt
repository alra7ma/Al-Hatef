package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.model.SwipeAction
import com.example.ui.components.SIM_COLOR_OPTIONS
import com.example.ui.components.SIM_ICON_OPTIONS
import com.example.ui.components.simColorFor
import kotlin.math.roundToInt

@Composable
internal fun SettingsSimAndCallsCard(
    settings: AppSettings,
    cornerDp: Dp,
    isDefaultDialer: Boolean = false,
    isDefaultSms: Boolean = false,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRequestDialerRole: () -> Unit = {},
    onRequestSmsRole: () -> Unit = {},
    showHeader: Boolean = true,
) {
    SettingsSectionCard(
        title = "الشرائح والاتصال والرسائل",
        subtitle = "تعيين التطبيق الافتراضي، الشريحة المفضلة، ومكان ولون وأيقونة كل شريحة.",
        cornerDp = cornerDp,
        icon = Icons.Default.SimCard,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        showHeader = showHeader,
    ) {
        if (!isDefaultDialer || !isDefaultSms) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isDefaultDialer) {
                    OutlinedButton(onClick = onRequestDialerRole, modifier = Modifier.weight(1f)) {
                        Text("تفعيل الهاتف الافتراضي", maxLines = 1)
                    }
                }
                if (!isDefaultSms) {
                    OutlinedButton(onClick = onRequestSmsRole, modifier = Modifier.weight(1f)) {
                        Text("تفعيل الرسائل الافتراضي", maxLines = 1)
                    }
                }
            }
        }

        Text("الأدوار والشريحة الافتراضية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        val simOptions = listOf(0 to "تلقائي / سؤال", 1 to settings.sim1Label.ifBlank { "الشريحة 1" }, 2 to settings.sim2Label.ifBlank { "الشريحة 2" })

        Text("الشريحة المفضلة للاتصال:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(simOptions) { (slot, label) ->
                val sel = settings.defaultSim == slot
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(defaultSim = slot) } },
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

        Text("الشريحة المفضلة لإرسال الرسائل:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(simOptions) { (slot, label) ->
                val sel = settings.defaultSmsSim == slot
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(defaultSmsSim = slot) } },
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

        Text("مكان أزرار الشرائح في لوحة الأرقام:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("RIGHT" to "يمين", "CENTER" to "وسط", "LEFT" to "يسار").forEach { (key, label) ->
                val sel = settings.simButtonsAlign == key
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(simButtonsAlign = key) } },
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
        SettingsSwitchRow("تبديل ترتيب الشريحة 1 والشريحة 2", settings.simButtonsSwapped) { v ->
            onUpdateSettings { it.copy(simButtonsSwapped = v) }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("تخصيص الألوان والأيقونات والأسماء", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())

        SimStylePicker(
            title = "لون وأيقونة الشريحة 1 (${settings.sim1Label})",
            selectedColorHex = settings.sim1ColorHex,
            selectedIconName = settings.sim1IconName,
            fallbackSlot = 1,
            onColorPick = { hex -> onUpdateSettings { it.copy(sim1ColorHex = hex) } },
            onIconPick = { key -> onUpdateSettings { it.copy(sim1IconName = key) } },
        )
        SimStylePicker(
            title = "لون وأيقونة الشريحة 2 (${settings.sim2Label})",
            selectedColorHex = settings.sim2ColorHex,
            selectedIconName = settings.sim2IconName,
            fallbackSlot = 2,
            onColorPick = { hex -> onUpdateSettings { it.copy(sim2ColorHex = hex) } },
            onIconPick = { key -> onUpdateSettings { it.copy(sim2IconName = key) } },
        )

        OutlinedTextField(
            value = settings.sim1Label,
            onValueChange = { v -> onUpdateSettings { it.copy(sim1Label = v) } },
            label = { Text("اسم الشريحة 1") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = settings.sim2Label,
            onValueChange = { v -> onUpdateSettings { it.copy(sim2Label = v) } },
            label = { Text("اسم الشريحة 2") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = settings.voicemailSim1,
            onValueChange = { v -> onUpdateSettings { it.copy(voicemailSim1 = v) } },
            label = { Text("رقم البريد الصوتي (ضغطة مطولة على 1)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("التأكيد ومؤقتات الاتصال", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())

        SettingsSwitchRow("تأكيد قبل إجراء أي مكالمة", settings.confirmBeforeCall) { v ->
            onUpdateSettings { it.copy(confirmBeforeCall = v) }
        }
        SettingsSwitchRow("تأكيد قبل المكالمات الدولية", settings.confirmInternational) { v ->
            onUpdateSettings { it.copy(confirmInternational = v) }
        }
        SettingsIntSliderRow("تنبيه اهتزاز أثناء المكالمة كل (دقيقة)", settings.callTimerAlertMin, 0..30, "د") { v ->
            onUpdateSettings { it.copy(callTimerAlertMin = v) }
        }
        SettingsIntSliderRow("مهلة إعادة الاتصال التلقائي", settings.autoRedialIntervalSec, 5..60, "ث") { v ->
            onUpdateSettings { it.copy(autoRedialIntervalSec = v) }
        }
    }
}

@Composable
private fun SimStylePicker(
    title: String,
    selectedColorHex: String,
    selectedIconName: String,
    fallbackSlot: Int,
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
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(if (selected) 3.dp else 0.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape),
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
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContainerColor = settingsAccent(),
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
}

@Composable
internal fun SettingsSwipeCard(
    settings: AppSettings,
    cornerDp: Dp,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    showHeader: Boolean = true,
) {
    SettingsSectionCard(
        title = "السحب في السجل ووضع الصلاة",
        subtitle = "تحكم في سحب المكالمات يميناً ويساراً وتفعيل الصامت المؤقت عند الضغط المطول على #.",
        cornerDp = cornerDp,
        icon = Icons.Default.Swipe,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        showHeader = showHeader,
    ) {
        Text("إجراءات السحب", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        Text("عند السحب لليمين (بداية السطر):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SwipeAction.entries) { action ->
                val sel = settings.swipeRightAction == action
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(swipeRightAction = action) } },
                    label = { Text(action.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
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
        Text("عند السحب لليسار (نهاية السطر):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SwipeAction.entries) { action ->
                val sel = settings.swipeLeftAction == action
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(swipeLeftAction = action) } },
                    label = { Text(action.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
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
        OutlinedButton(
            onClick = { onUpdateSettings { it.copy(swipeRightAction = SwipeAction.NONE, swipeLeftAction = SwipeAction.NONE) } },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("إيقاف السحب نهائياً")
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("التجميع ووضع الصلاة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        SettingsSwitchRow("تجميع المكالمات المتكررة في نفس اليوم", settings.groupCallLog) { v ->
            onUpdateSettings { it.copy(groupCallLog = v) }
        }
        SettingsSwitchRow(
            label = "وضع الصلاة بالضغط المطول على # (ثانيتان)",
            subtitle = "يكتم صوت الهاتف مؤقتاً ويعيده تلقائياً بعد انتهاء المدة.",
            checked = settings.prayerModeOnHashLongPress,
        ) { v ->
            onUpdateSettings { it.copy(prayerModeOnHashLongPress = v) }
        }
        if (settings.prayerModeOnHashLongPress) {
            Text("مدة وضع الصلاة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(0 to "اسأل كل مرة", 15 to "15 د", 20 to "20 د", 30 to "30 د", 45 to "45 د", 60 to "60 د", 90 to "90 د")) { (mins, label) ->
                    val sel = settings.prayerModeDurationMin == mins
                    FilterChip(
                        selected = sel,
                        onClick = { onUpdateSettings { it.copy(prayerModeDurationMin = mins) } },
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
        }
    }
}

@Composable
internal fun SettingsAppearanceCard(
    settings: AppSettings,
    cornerDp: Dp,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    hasOverlayPerm: Boolean = false,
    isFloatingShowing: Boolean = false,
    onShowFloating: () -> Unit = {},
    onHideFloating: () -> Unit = {},
    onRequestOverlayPerm: () -> Unit = {},
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    showHeader: Boolean = true,
) {
    SettingsSectionCard(
        title = "المظهر العام وأحجام التطبيق",
        subtitle = "افتح القسم لإظهار معاينة تبويب الأسماء العائمة فوق التطبيقات وتكبيرها أو سحبها.",
        cornerDp = cornerDp,
        icon = Icons.Default.Palette,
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
            LiveContactsPreview(settings)
        }
        Text("المعاينة وطريقة العرض", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        Text("العرض في تبويب الأسماء:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !settings.contactsShowNumber,
                onClick = { onUpdateSettings { it.copy(contactsShowNumber = false) } },
                label = { Text("الاسم فقط", fontWeight = if (!settings.contactsShowNumber) FontWeight.Bold else FontWeight.Medium) },
                shape = RoundedCornerShape(50),
                border = null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedContainerColor = settingsAccent(),
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
            FilterChip(
                selected = settings.contactsShowNumber,
                onClick = { onUpdateSettings { it.copy(contactsShowNumber = true) } },
                label = { Text("الاسم والرقم معاً", fontWeight = if (settings.contactsShowNumber) FontWeight.Bold else FontWeight.Medium) },
                shape = RoundedCornerShape(50),
                border = null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedContainerColor = settingsAccent(),
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("السمة اللونية والأحجام", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AppThemeMode.entries) { mode ->
                val sel = settings.themeMode == mode
                FilterChip(
                    selected = sel,
                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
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

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("مقياس الخط العام", style = MaterialTheme.typography.bodyMedium)
            Text("${(settings.fontScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = settings.fontScale,
            onValueChange = { v -> onUpdateSettings { it.copy(fontScale = v.coerceIn(0.8f, 1.4f)) } },
            valueRange = 0.8f..1.4f,
        )

        SettingsIntSliderRow("حجم الصورة الدائرية في القوائم", settings.avatarSizeDp, 32..64, "dp") { v ->
            onUpdateSettings { it.copy(avatarSizeDp = v) }
        }
        SettingsIntSliderRow("المسافة العمودية لصفوف القوائم", settings.listRowPaddingDp, 6..22, "dp") { v ->
            onUpdateSettings { it.copy(listRowPaddingDp = v) }
        }
        SettingsIntSliderRow("استدارة البطاقات ومربعات البحث", settings.cardCornerRadiusDp, 8..28, "dp") { v ->
            onUpdateSettings { it.copy(cardCornerRadiusDp = v) }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("أوضاع القراءة والراحة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        SettingsSwitchRow("إظهار الصور الرمزية", settings.showAvatars) { v ->
            onUpdateSettings { it.copy(showAvatars = v) }
        }
        SettingsSwitchRow("إظهار الأرقام تحت الأسماء في السجل", settings.showNumbersInList) { v ->
            onUpdateSettings { it.copy(showNumbersInList = v) }
        }
        SettingsSwitchRow("كثافة مضغوطة (مساحات أقل)", settings.compactDensity) { v ->
            onUpdateSettings { it.copy(compactDensity = v) }
        }
        SettingsSwitchRow("تباين عالٍ لسهولة القراءة", settings.highContrast) { v ->
            onUpdateSettings { it.copy(highContrast = v) }
        }
        SettingsSwitchRow("وضع كبار السن (أزرار وخطوط أكبر)", settings.elderlyMode) { v ->
            onUpdateSettings { it.copy(elderlyMode = v) }
        }
        SettingsSwitchRow("وضع القيادة", settings.driverMode) { v ->
            onUpdateSettings { it.copy(driverMode = v) }
        }
    }
}

@Composable
internal fun SettingsSoundSecurityBackupCard(
    settings: AppSettings,
    cornerDp: Dp,
    hasContactsPerm: Boolean,
    hasCallLogPerm: Boolean,
    hasCallPhonePerm: Boolean,
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean = false,
    isScreeningHolder: Boolean,
    hasOverlayPerm: Boolean = false,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenPrivacyVault: () -> Unit,
    onRequestPerms: () -> Unit,
    onRequestOverlayPerm: () -> Unit = {},
    onRequestDialerRole: () -> Unit,
    onRequestSmsRole: () -> Unit = {},
    onRequestScreeningRole: () -> Unit,
    onTestFlash: () -> Unit,
    onTestTts: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportVcf: () -> Unit,
    onResetSettings: () -> Unit,
    showHeader: Boolean = true,
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    SettingsSectionCard(
        title = "الصوت والأمان والنسخ الاحتياطي الشامل",
        subtitle = "نسخة احتياطية واحدة تحفظ حرفياً كل شيء: الأسماء والسجل والإعدادات والملاحظات.",
        cornerDp = cornerDp,
        icon = Icons.Default.Security,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        showHeader = showHeader,
    ) {
        Text("التنبيهات والحافظة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        SettingsSwitchRow("نغمة ضغط الأزرار (DTMF)", settings.keypadSound) { v ->
            onUpdateSettings { it.copy(keypadSound = v) }
        }
        SettingsSwitchRow("اهتزاز عند ضغط الأزرار", settings.keypadVibrate) { v ->
            onUpdateSettings { it.copy(keypadVibrate = v) }
        }
        SettingsSwitchRow("اهتزاز عند بدء المكالمة", settings.connectVibrate) { v ->
            onUpdateSettings { it.copy(connectVibrate = v) }
        }
        SettingsSwitchRow("اكتشاف الأرقام في الحافظة تلقائياً", settings.clipboardAutoDetect) { v ->
            onUpdateSettings { it.copy(clipboardAutoDetect = v) }
        }
        SettingsSwitchRow("وميض الفلاش عند الرنين", settings.flashAlertEnabled) { v ->
            onUpdateSettings { it.copy(flashAlertEnabled = v) }
        }
        SettingsSwitchRow("نطق اسم المتصل بالعربية", settings.announceCallerEnabled) { v ->
            onUpdateSettings { it.copy(announceCallerEnabled = v) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onTestFlash, modifier = Modifier.weight(1f)) { Text("تجربة الفلاش") }
            OutlinedButton(onClick = onTestTts, modifier = Modifier.weight(1f)) { Text("تجربة النطق") }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("حالة الصلاحيات والأدوار", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            listOf(
                "الأسماء" to hasContactsPerm,
                "السجل" to hasCallLogPerm,
                "الاتصال" to hasCallPhonePerm,
                "الهاتف الافتراضي" to isDefaultDialer,
                "الرسائل" to isDefaultSms,
                "الفحص" to isScreeningHolder,
                "فوق التطبيقات" to hasOverlayPerm,
            ).forEach { (label, granted) ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (granted) SettingsBadgeColors.Green.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (granted) SettingsBadgeColors.Green else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (granted) FontWeight.Bold else FontWeight.Normal,
                            color = if (granted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRequestPerms, modifier = Modifier.weight(1f)) { Text("الصلاحيات") }
            OutlinedButton(onClick = onRequestDialerRole, modifier = Modifier.weight(1f)) { Text("الهاتف الافتراضي") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRequestSmsRole, modifier = Modifier.weight(1f)) { Text("الرسائل الافتراضي") }
            OutlinedButton(onClick = onRequestScreeningRole, modifier = Modifier.weight(1f)) { Text("حماية المكالمات") }
        }
        OutlinedButton(onClick = onRequestOverlayPerm, modifier = Modifier.fillMaxWidth()) {
            Text(if (hasOverlayPerm) "إذن الظهور فوق التطبيقات مفعل" else "تفعيل إذن الظهور فوق التطبيقات")
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("الخصوصية والنسخ الاحتياطي", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
        OutlinedButton(onClick = onOpenPrivacyVault, modifier = Modifier.fillMaxWidth()) { Text("القفل والخزينة السرية") }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onExportBackup, modifier = Modifier.weight(1f)) { Text("نسخ شامل لكل شيء") }
            OutlinedButton(onClick = onImportBackup, modifier = Modifier.weight(1f)) { Text("استعادة النسخة") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onExportVcf, modifier = Modifier.weight(1f)) { Text("تصدير الأسماء") }
            OutlinedButton(onClick = { showResetConfirm = true }, modifier = Modifier.weight(1f)) {
                Text("إعادة ضبط", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("إعادة ضبط الإعدادات") },
            text = { Text("هل تريد إرجاع جميع إعدادات الشكل والحجم والتبويبات إلى الوضع الافتراضي؟ لن تُحذف جهات الاتصال أو الملاحظات.") },
            confirmButton = {
                Button(onClick = { onResetSettings(); showResetConfirm = false }) { Text("إعادة الضبط") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") }
            },
        )
    }
}
