package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings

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
        OutlinedButton(onClick = onTestFlash, modifier = Modifier.fillMaxWidth()) { Text("تجربة الفلاش") }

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
