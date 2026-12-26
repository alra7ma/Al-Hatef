package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeMode
import com.example.data.model.SwipeAction
import kotlin.math.roundToInt

@Composable
internal fun SettingsSimAndCallsCard(
    settings: AppSettings,
    cornerDp: Dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    SettingsSectionCard(
        title = "الشرائح والاتصال والرسائل",
        subtitle = "حدد الشريحة المفضلة للاتصال والشريحة المفضلة لإرسال الرسائل.",
        cornerDp = cornerDp,
    ) {
        val simOptions = listOf(0 to "تلقائي / سؤال", 1 to settings.sim1Label.ifBlank { "الشريحة 1" }, 2 to settings.sim2Label.ifBlank { "الشريحة 2" })

        Text("الشريحة المفضلة للاتصال:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(simOptions) { (slot, label) ->
                FilterChip(
                    selected = settings.defaultSim == slot,
                    onClick = { onUpdateSettings { it.copy(defaultSim = slot) } },
                    label = { Text(label) },
                )
            }
        }

        Text("الشريحة المفضلة لإرسال الرسائل SMS:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(simOptions) { (slot, label) ->
                FilterChip(
                    selected = settings.defaultSmsSim == slot,
                    onClick = { onUpdateSettings { it.copy(defaultSmsSim = slot) } },
                    label = { Text(label) },
                )
            }
        }

        OutlinedTextField(
            value = settings.sim1Label,
            onValueChange = { v -> onUpdateSettings { it.copy(sim1Label = v) } },
            label = { Text("اسم الشريحة 1") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = settings.sim2Label,
            onValueChange = { v -> onUpdateSettings { it.copy(sim2Label = v) } },
            label = { Text("اسم الشريحة 2") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = settings.voicemailSim1,
            onValueChange = { v -> onUpdateSettings { it.copy(voicemailSim1 = v) } },
            label = { Text("رقم البريد الصوتي (ضغطة مطولة على 1)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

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
internal fun SettingsSwipeCard(
    settings: AppSettings,
    cornerDp: Dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    SettingsSectionCard(
        title = "سحب الأرقام في السجل",
        subtitle = "اختر ما يحدث عند سحب الرقم يميناً أو يساراً، أو أوقفه تماماً.",
        cornerDp = cornerDp,
    ) {
        Text("عند السحب لليمين (بداية السطر):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SwipeAction.entries) { action ->
                FilterChip(
                    selected = settings.swipeRightAction == action,
                    onClick = { onUpdateSettings { it.copy(swipeRightAction = action) } },
                    label = { Text(action.labelAr) },
                )
            }
        }
        Text("عند السحب لليسار (نهاية السطر):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SwipeAction.entries) { action ->
                FilterChip(
                    selected = settings.swipeLeftAction == action,
                    onClick = { onUpdateSettings { it.copy(swipeLeftAction = action) } },
                    label = { Text(action.labelAr) },
                )
            }
        }
        OutlinedButton(
            onClick = { onUpdateSettings { it.copy(swipeRightAction = SwipeAction.NONE, swipeLeftAction = SwipeAction.NONE) } },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("إيقاف السحب نهائياً")
        }
        SettingsSwitchRow("تجميع المكالمات المتكررة في نفس اليوم", settings.groupCallLog) { v ->
            onUpdateSettings { it.copy(groupCallLog = v) }
        }
    }
}

@Composable
internal fun SettingsAppearanceCard(
    settings: AppSettings,
    cornerDp: Dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    SettingsSectionCard(
        title = "المظهر العام وأحجام التطبيق",
        subtitle = "عدّل الألوان والخطوط والأيقونات والمسافات والزوايا في كل التطبيق.",
        cornerDp = cornerDp,
    ) {
        Text("السمة اللونية:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AppThemeMode.entries) { mode ->
                FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                    label = { Text(mode.labelAr) },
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
        SettingsSwitchRow("إظهار الصور الرمزية", settings.showAvatars) { v ->
            onUpdateSettings { it.copy(showAvatars = v) }
        }
        SettingsSwitchRow("إظهار الأرقام تحت الأسماء", settings.showNumbersInList) { v ->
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
    isScreeningHolder: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenPrivacyVault: () -> Unit,
    onRequestPerms: () -> Unit,
    onRequestDialerRole: () -> Unit,
    onRequestScreeningRole: () -> Unit,
    onTestFlash: () -> Unit,
    onTestTts: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportVcf: () -> Unit,
    onResetSettings: () -> Unit,
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    SettingsSectionCard(
        title = "الصوت والاهتزاز والأمان والنسخ الاحتياطي",
        cornerDp = cornerDp,
    ) {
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

        val permsSummary = buildString {
            append("الأسماء: ").append(if (hasContactsPerm) "✓" else "✗")
            append(" • السجل: ").append(if (hasCallLogPerm) "✓" else "✗")
            append(" • الاتصال: ").append(if (hasCallPhonePerm) "✓" else "✗")
            append(" • الافتراضي: ").append(if (isDefaultDialer) "✓" else "✗")
            append(" • الفحص: ").append(if (isScreeningHolder) "✓" else "✗")
        }
        Text(permsSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRequestPerms, modifier = Modifier.weight(1f)) { Text("الصلاحيات") }
            OutlinedButton(onClick = onRequestDialerRole, modifier = Modifier.weight(1f)) { Text("الهاتف الافتراضي") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRequestScreeningRole, modifier = Modifier.weight(1f)) { Text("حماية المكالمات") }
            OutlinedButton(onClick = onOpenPrivacyVault, modifier = Modifier.weight(1f)) { Text("القفل والخزينة") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onExportBackup, modifier = Modifier.weight(1f)) { Text("نسخ احتياطي") }
            OutlinedButton(onClick = onImportBackup, modifier = Modifier.weight(1f)) { Text("استعادة") }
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
