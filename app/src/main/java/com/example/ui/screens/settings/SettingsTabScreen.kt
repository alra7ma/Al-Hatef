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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.system.FloatingPreviewMode
import com.example.system.FloatingPreviewOverlay
import kotlin.math.roundToInt

private enum class SettingsSectionFilter(val labelAr: String) {
    ALL("الكل"),
    ESSENTIALS("الأساسيات والشرائح"),
    DESIGN("التصميم والمعاينة"),
    NAVIGATION("التبويبات والوسوم"),
    GESTURES("الإيماءات والصلاة"),
    SYSTEM("الأمان والنسخ الكامل"),
}

private enum class SettingsSectionId(val filter: SettingsSectionFilter) {
    SIM_CALLS(SettingsSectionFilter.ESSENTIALS),
    KEYPAD_CFG(SettingsSectionFilter.DESIGN),
    INCALL_CFG(SettingsSectionFilter.DESIGN),
    APPEARANCE_CFG(SettingsSectionFilter.DESIGN),
    TABS_MGR(SettingsSectionFilter.NAVIGATION),
    TAGS_MGR(SettingsSectionFilter.NAVIGATION),
    SWIPE_CFG(SettingsSectionFilter.GESTURES),
    SYSTEM_CFG(SettingsSectionFilter.SYSTEM),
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
    hasOverlayPerm: Boolean = false,
    onRequestOverlayPerm: () -> Unit = {},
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
    val context = LocalContext.current
    var activeFilter by remember { mutableStateOf(SettingsSectionFilter.ALL) }
    // Keep strictly ONE settings section expanded at a time.
    var expandedSection by remember { mutableStateOf<SettingsSectionId?>(SettingsSectionId.SIM_CALLS) }
    var openPreviewSection by remember { mutableStateOf<FloatingPreviewMode?>(null) }
    val isFloatingShowing by FloatingPreviewOverlay.isShowing.collectAsStateWithLifecycle()
    val cardCorner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp

    fun shows(target: SettingsSectionFilter): Boolean =
        activeFilter == SettingsSectionFilter.ALL || activeFilter == target

    fun openFloatingFor(section: FloatingPreviewMode) {
        openPreviewSection = section
        if (hasOverlayPerm) {
            FloatingPreviewOverlay.show(
                context = context,
                mode = section,
                settings = settings,
                onClose = { openPreviewSection = null },
            )
        }
    }

    fun onSectionToggled(id: SettingsSectionId, isOpen: Boolean) {
        if (isOpen) {
            expandedSection = id
            when (id) {
                SettingsSectionId.KEYPAD_CFG -> openFloatingFor(FloatingPreviewMode.KEYPAD)
                SettingsSectionId.INCALL_CFG -> openFloatingFor(FloatingPreviewMode.INCALL)
                SettingsSectionId.APPEARANCE_CFG -> openFloatingFor(FloatingPreviewMode.CONTACTS)
                else -> {
                    openPreviewSection = null
                    FloatingPreviewOverlay.hide()
                }
            }
        } else if (expandedSection == id) {
            expandedSection = null
            if (id == SettingsSectionId.KEYPAD_CFG ||
                id == SettingsSectionId.INCALL_CFG ||
                id == SettingsSectionId.APPEARANCE_CFG
            ) {
                openPreviewSection = null
                FloatingPreviewOverlay.hide()
            }
        }
    }

    LaunchedEffect(settings) {
        FloatingPreviewOverlay.updateSettings(settings)
    }

    LaunchedEffect(activeFilter) {
        val current = expandedSection
        if (current != null && !shows(current.filter)) {
            expandedSection = null
        }
        if (!shows(SettingsSectionFilter.DESIGN)) {
            openPreviewSection = null
            FloatingPreviewOverlay.hide()
        }
    }

    LaunchedEffect(hasOverlayPerm, openPreviewSection) {
        val target = openPreviewSection
        if (hasOverlayPerm && target != null && !isFloatingShowing) {
            FloatingPreviewOverlay.show(
                context = context,
                mode = target,
                settings = settings,
                onClose = { openPreviewSection = null },
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { FloatingPreviewOverlay.hide() }
    }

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
                    SettingsSimAndCallsCard(
                        settings = settings,
                        cornerDp = cardCorner,
                        isDefaultDialer = isDefaultDialer,
                        isDefaultSms = isDefaultSms,
                        expanded = expandedSection == SettingsSectionId.SIM_CALLS,
                        onExpandedChange = { onSectionToggled(SettingsSectionId.SIM_CALLS, it) },
                        onUpdateSettings = onUpdateSettings,
                        onRequestDialerRole = onRequestDialerRole,
                        onRequestSmsRole = onRequestSmsRole,
                    )
                }
            }
            if (shows(SettingsSectionFilter.DESIGN)) {
                item(key = "keypad_cfg") {
                    SettingsKeypadCustomizerCard(
                        settings = settings,
                        cornerDp = cardCorner,
                        expanded = expandedSection == SettingsSectionId.KEYPAD_CFG,
                        onExpandedChange = { onSectionToggled(SettingsSectionId.KEYPAD_CFG, it) },
                        hasOverlayPerm = hasOverlayPerm,
                        isFloatingShowing = isFloatingShowing && openPreviewSection == FloatingPreviewMode.KEYPAD,
                        onShowFloating = { openFloatingFor(FloatingPreviewMode.KEYPAD) },
                        onHideFloating = {
                            openPreviewSection = null
                            FloatingPreviewOverlay.hide()
                        },
                        onRequestOverlayPerm = onRequestOverlayPerm,
                        onUpdateSettings = onUpdateSettings,
                    )
                }
                item(key = "incall_cfg") {
                    SettingsInCallCustomizerCard(
                        settings = settings,
                        cornerDp = cardCorner,
                        expanded = expandedSection == SettingsSectionId.INCALL_CFG,
                        onExpandedChange = { onSectionToggled(SettingsSectionId.INCALL_CFG, it) },
                        hasOverlayPerm = hasOverlayPerm,
                        isFloatingShowing = isFloatingShowing && openPreviewSection == FloatingPreviewMode.INCALL,
                        onShowFloating = { openFloatingFor(FloatingPreviewMode.INCALL) },
                        onHideFloating = {
                            openPreviewSection = null
                            FloatingPreviewOverlay.hide()
                        },
                        onRequestOverlayPerm = onRequestOverlayPerm,
                        onUpdateSettings = onUpdateSettings,
                        onOpenCallPreview = onOpenCallPreview,
                    )
                }
                item(key = "appearance_cfg") {
                    SettingsAppearanceCard(
                        settings = settings,
                        cornerDp = cardCorner,
                        expanded = expandedSection == SettingsSectionId.APPEARANCE_CFG,
                        onExpandedChange = { onSectionToggled(SettingsSectionId.APPEARANCE_CFG, it) },
                        hasOverlayPerm = hasOverlayPerm,
                        isFloatingShowing = isFloatingShowing && openPreviewSection == FloatingPreviewMode.CONTACTS,
                        onShowFloating = { openFloatingFor(FloatingPreviewMode.CONTACTS) },
                        onHideFloating = {
                            openPreviewSection = null
                            FloatingPreviewOverlay.hide()
                        },
                        onRequestOverlayPerm = onRequestOverlayPerm,
                        onUpdateSettings = onUpdateSettings,
                    )
                }
            }
            if (shows(SettingsSectionFilter.NAVIGATION)) {
                item(key = "tabs_mgr") {
                    SettingsTabsManagerCard(
                        settings = settings,
                        cornerDp = cardCorner,
                        expanded = expandedSection == SettingsSectionId.TABS_MGR,
                        onExpandedChange = { onSectionToggled(SettingsSectionId.TABS_MGR, it) },
                        onUpdateSettings = onUpdateSettings,
                        onPinTab = onPinTab,
                    )
                }
                item(key = "tags_mgr") {
                    SettingsTagsManagerCard(
                        settings = settings,
                        cornerDp = cardCorner,
                        expanded = expandedSection == SettingsSectionId.TAGS_MGR,
                        onExpandedChange = { onSectionToggled(SettingsSectionId.TAGS_MGR, it) },
                        onAddTag = onAddTag,
                        onRenameTag = onRenameTag,
                        onDeleteTag = onDeleteTag,
                    )
                }
            }
            if (shows(SettingsSectionFilter.GESTURES)) {
                item(key = "swipe_cfg") {
                    SettingsSwipeCard(
                        settings = settings,
                        cornerDp = cardCorner,
                        expanded = expandedSection == SettingsSectionId.SWIPE_CFG,
                        onExpandedChange = { onSectionToggled(SettingsSectionId.SWIPE_CFG, it) },
                        onUpdateSettings = onUpdateSettings,
                    )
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
                        hasOverlayPerm = hasOverlayPerm,
                        expanded = expandedSection == SettingsSectionId.SYSTEM_CFG,
                        onExpandedChange = { onSectionToggled(SettingsSectionId.SYSTEM_CFG, it) },
                        onUpdateSettings = onUpdateSettings,
                        onOpenPrivacyVault = onOpenPrivacyVault,
                        onRequestPerms = onRequestPerms,
                        onRequestOverlayPerm = onRequestOverlayPerm,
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
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var localExpanded by remember { mutableStateOf(initiallyExpanded) }
    val isExpanded = expanded ?: localExpanded
    fun toggle() {
        val next = !isExpanded
        if (onExpandedChange != null) onExpandedChange(next) else localExpanded = next
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { toggle() },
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
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "طي القسم" else "توسيع القسم",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = isExpanded) {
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
