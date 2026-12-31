package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ToolsDestination

@Composable
internal fun SettingsMainHomePage(
    settings: AppSettings,
    isDefaultDialer: Boolean,
    isScreeningHolder: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    searchIndex: List<SettingsSearchEntry>,
    onNavigate: (SettingsRoute) -> Unit,
    onOpenToolsDestination: (ToolsDestination) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val context = LocalContext.current
    var showAboutDialog by remember { mutableStateOf(false) }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty().ifBlank { "1.0" }
    }
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("حول تطبيق الهاتف", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "الهاتف • الإصدار $versionName\n\n" +
                        "تطبيق اتصال وإدارة مكالمات عربي متكامل يعمل محلياً بالكامل على جهازك لحماية خصوصيتك.\n\n" +
                        "جميع المزايا والأدوات والتخصيصات مفعّلة بالكامل ومجانية تماماً بدون إعلانات أو اشتراكات.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("حسناً") }
            },
        )
    }

    val filtered = remember(query, searchIndex) { filterSettingsSearchEntries(searchIndex, query) }
    val shortTheme = remember(settings.themeMode) {
        when (settings.themeMode.name) {
            "SALMON_LIGHT" -> "سيموني"
            "SALMON_DARK" -> "داكن"
            "AMOLED" -> "AMOLED"
            "SYSTEM" -> "النظام"
            "EMERALD" -> "زمردي"
            "OCEAN" -> "بحري"
            "ROYAL_GOLD" -> "ذهبي"
            else -> "ديناميكي"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SettingsPageHeader(title = "الإعدادات", subtitle = "كل إعداد في مكانه الواضح دون تكرار") }
        item { SettingsSearchBar(query = query, onQueryChange = onQueryChange, placeholder = "ابحث عن أي إعداد أو ميزة...") }
        if (query.isNotBlank()) {
            item {
                if (filtered.isEmpty()) {
                    Text(
                        "لا توجد نتائج مطابقة للبحث.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                    )
                } else {
                    SettingsSectionHeader("نتائج البحث (${filtered.size})")
                    SettingsGroupedCard {
                        filtered.forEachIndexed { idx, entry ->
                            SettingsNavRow(
                                title = entry.title,
                                subtitle = entry.subtitle,
                                valueText = entry.category,
                                icon = entry.icon,
                                iconColor = entry.color,
                                showDividerAfter = idx < filtered.lastIndex,
                                onClick = {
                                    onQueryChange("")
                                    val toolsTarget = entry.targetToolsDest
                                    if (toolsTarget != null) onOpenToolsDestination(toolsTarget)
                                    else onNavigate(entry.route)
                                },
                            )
                        }
                    }
                }
            }
        } else {
            item {
                SettingsHeroSummaryCard(
                    versionName = versionName,
                    isDefaultDialer = isDefaultDialer,
                    isScreeningHolder = isScreeningHolder,
                    themeLabel = shortTheme,
                    onOpenSystem = { onNavigate(SettingsRoute.SYSTEM) },
                    onOpenBlocking = { onNavigate(SettingsRoute.CALL_BLOCKING) },
                    onOpenAppearance = { onNavigate(SettingsRoute.APPEARANCE) },
                )
            }
            item {
                SettingsQuickTogglesCard(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onOpenCallerAnnouncement = { onOpenToolsDestination(ToolsDestination.CALLER_ANNOUNCEMENT) },
                )
            }
            item {
                SettingsSectionHeader("المكالمات وشاشة الاتصال")
                SettingsGroupedCard {
                    SettingsNavRow("الرد على المكالمات", "نمط الرد، الرد برسالة، تذكير، إسكات", icon = Icons.Default.Call, iconColor = SettingsBadgeColors.Green, showDividerAfter = true) { onNavigate(SettingsRoute.ANSWERING) }
                    SettingsNavRow("النغمة والاهتزاز والفلاش", "نغمة الرنين، الاهتزاز، وميض الفلاش", icon = Icons.Default.NotificationsActive, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true) { onNavigate(SettingsRoute.RINGTONE_VIBRATION) }
                    SettingsNavRow("شاشة المكالمة والخلفيات", "الواردة، الجارية، والصادرة مع معاينة خاصة لكل حالة", icon = Icons.Default.PhoneInTalk, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true) { onNavigate(SettingsRoute.CALL_SCREEN) }
                    SettingsNavRow("سجل المكالمات ومظهره", "التجميع، التفاصيل، السحب، والزر العائم مع معاينة حية", icon = Icons.Default.History, iconColor = SettingsBadgeColors.Blue, showDividerAfter = true) { onNavigate(SettingsRoute.RECENTS_CALLING) }
                    SettingsNavRow("جهات الاتصال ومظهرها", "العرض الشبكي أو القائمة، بطاقتي، الوسوم والأحجام مع معاينة حية", icon = Icons.Default.People, iconColor = SettingsBadgeColors.Coral, showDividerAfter = true) { onNavigate(SettingsRoute.CONTACTS_SETTINGS) }
                    SettingsNavRow("لوحة الأرقام ومظهرها", "رمز زر الاتصال، أزرار الشريحتين، الأحرف T9 مع معاينة حية", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Teal, showDividerAfter = false) { onNavigate(SettingsRoute.KEYPAD) }
                }
            }
            item {
                SettingsSectionHeader("الرسائل والشرائح والأدوات")
                SettingsGroupedCard {
                    SettingsNavRow("شرائح SIM والرسائل والأدوات", "الشريحة الرئيسية، التسميات والألوان، الرسائل والمكالمة الوهمية", icon = Icons.Default.SimCard, iconColor = SettingsBadgeColors.Amber, showDividerAfter = false) { onNavigate(SettingsRoute.TOOLS_SIMS) }
                }
            }
            item {
                SettingsSectionHeader("المظهر والتنظيم")
                SettingsGroupedCard {
                    SettingsNavRow("المظهر والتبويبات والوسوم", "السمة والألوان، الخطوط، سلوك الأسماء، تبويب البداية والوسوم", icon = Icons.Default.Palette, iconColor = SettingsBadgeColors.Purple, showDividerAfter = false) { onNavigate(SettingsRoute.APPEARANCE) }
                }
            }
            item {
                SettingsSectionHeader("الحماية والتواصل")
                SettingsGroupedCard {
                    SettingsNavRow("حظر المكالمات", "قائمة الحظر، فحص الإزعاج، المخفية والدولية", icon = Icons.Default.Block, iconColor = SettingsBadgeColors.Red, showDividerAfter = true) { onNavigate(SettingsRoute.CALL_BLOCKING) }
                    SettingsNavRow("تطبيقات التواصل الأخرى", "اختصارات واتساب وواتساب أعمال وتيليجرام", icon = Icons.Default.Apps, iconColor = SettingsBadgeColors.Teal, showDividerAfter = false) { onNavigate(SettingsRoute.OTHER_APPS) }
                }
            }
            item {
                SettingsSectionHeader("النظام والمعلومات")
                SettingsGroupedCard {
                    SettingsNavRow("النظام والخصوصية والنسخ الاحتياطي", "الصلاحيات، القفل والخزينة، النسخ الاحتياطي والتشخيص", icon = Icons.Default.Settings, iconColor = SettingsBadgeColors.Slate, showDividerAfter = true) { onNavigate(SettingsRoute.SYSTEM) }
                    SettingsNavRow("حول تطبيق الهاتف", "الإصدار $versionName • جميع المميزات مجانية بالكامل", icon = Icons.Default.Info, iconColor = SettingsBadgeColors.Blue, showDividerAfter = false) { showAboutDialog = true }
                }
            }
        }
    }
}
