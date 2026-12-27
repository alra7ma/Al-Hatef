package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import kotlin.math.roundToInt

private enum class SettingsSectionFilter(val labelAr: String) {
    ALL("الكل"),
    ESSENTIALS("الأساسيات والشرائح"),
    DESIGN("التصميم والمعاينة"),
    NAVIGATION("التبويبات والوسوم"),
    GESTURES("الإيماءات والصلاة"),
    SYSTEM("الأمان والنسخ الكامل"),
}

@Composable
fun SettingsTabScreen(
    settings: AppSettings,
    hasContactsPerm: Boolean,
    hasCallLogPerm: Boolean,
    hasCallPhonePerm: Boolean,
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean = false,
    isScreeningHolder: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPinTab: (AppTab) -> Unit,
    onAddTag: (String) -> Unit,
    onRenameTag: (String, String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onOpenCallPreview: () -> Unit,
    onOpenPrivacyVault: () -> Unit,
    onRequestPerms: () -> Unit,
    onRequestDialerRole: () -> Unit,
    onRequestSmsRole: () -> Unit = {},
    onRequestScreeningRole: () -> Unit,
    onTestFlash: () -> Unit,
    onTestTts: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportVcf: () -> Unit,
    onResetSettings: () -> Unit,
) {
    var activeFilter by remember { mutableStateOf(SettingsSectionFilter.ALL) }
    val cardCorner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp

    fun shows(target: SettingsSectionFilter): Boolean =
        activeFilter == SettingsSectionFilter.ALL || activeFilter == target

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Text(
            text = "الإعدادات والتحكم الكامل",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            items(SettingsSectionFilter.entries) { f ->
                FilterChip(
                    selected = activeFilter == f,
                    onClick = { activeFilter = f },
                    label = { Text(f.labelAr) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (activeFilter == SettingsSectionFilter.ALL) {
                item(key = "quick_tips") {
                    Surface(
                        shape = RoundedCornerShape(cardCorner),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(Icons.Outlined.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("اختصارات الضغط المطول (ثانيتان)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("• اضغط مطولاً ثانيتين على أي تبويب بالأسفل لتحريكه وتغيير ترتيبه.", style = MaterialTheme.typography.bodySmall)
                                Text("• اضغط مطولاً ثانيتين على أي نص داخل التطبيق لنسخه فوراً.", style = MaterialTheme.typography.bodySmall)
                                Text("• اضغط مطولاً ثانيتين على زر # في لوحة الأرقام لتفعيل وضع الصلاة (صامت مؤقت).", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            if (shows(SettingsSectionFilter.ESSENTIALS)) {
                item(key = "sim_calls") {
                    SettingsSimAndCallsCard(settings, cardCorner, isDefaultDialer, isDefaultSms, onUpdateSettings, onRequestDialerRole, onRequestSmsRole)
                }
            }
            if (shows(SettingsSectionFilter.DESIGN)) {
                item(key = "keypad_cfg") {
                    SettingsKeypadCustomizerCard(settings, cardCorner, onUpdateSettings)
                }
                item(key = "incall_cfg") {
                    SettingsInCallCustomizerCard(settings, cardCorner, onUpdateSettings, onOpenCallPreview)
                }
                item(key = "appearance_cfg") {
                    SettingsAppearanceCard(settings, cardCorner, onUpdateSettings)
                }
            }
            if (shows(SettingsSectionFilter.NAVIGATION)) {
                item(key = "tabs_mgr") {
                    SettingsTabsManagerCard(settings, cardCorner, onUpdateSettings, onPinTab)
                }
                item(key = "tags_mgr") {
                    SettingsTagsManagerCard(settings, cardCorner, onAddTag, onRenameTag, onDeleteTag)
                }
            }
            if (shows(SettingsSectionFilter.GESTURES)) {
                item(key = "swipe_cfg") {
                    SettingsSwipeCard(settings, cardCorner, onUpdateSettings)
                }
            }
            if (shows(SettingsSectionFilter.SYSTEM)) {
                item(key = "system_cfg") {
                    SettingsSoundSecurityBackupCard(
                        settings = settings,
                        cornerDp = cardCorner,
                        hasContactsPerm = hasContactsPerm,
                        hasCallLogPerm = hasCallLogPerm,
                        hasCallPhonePerm = hasCallPhonePerm,
                        isDefaultDialer = isDefaultDialer,
                        isDefaultSms = isDefaultSms,
                        isScreeningHolder = isScreeningHolder,
                        onUpdateSettings = onUpdateSettings,
                        onOpenPrivacyVault = onOpenPrivacyVault,
                        onRequestPerms = onRequestPerms,
                        onRequestDialerRole = onRequestDialerRole,
                        onRequestSmsRole = onRequestSmsRole,
                        onRequestScreeningRole = onRequestScreeningRole,
                        onTestFlash = onTestFlash,
                        onTestTts = onTestTts,
                        onExportBackup = onExportBackup,
                        onImportBackup = onImportBackup,
                        onExportVcf = onExportVcf,
                        onResetSettings = onResetSettings,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsSectionCard(
    title: String,
    subtitle: String? = null,
    cornerDp: Dp,
    icon: ImageVector? = null,
    initiallyExpanded: Boolean = true,
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (icon != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(8.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "طي القسم" else "توسيع القسم",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun SettingsIntSliderRow(
    label: String,
    value: Int,
    range: IntRange,
    unit: String = "",
    onValueChange: (Int) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (unit.isNotEmpty()) "$value $unit" else "$value",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
        )
    }
}
