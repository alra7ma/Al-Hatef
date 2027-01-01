package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty().ifBlank { "1.0" }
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

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        SettingsSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = "ابحث عن أي إعداد أو ميزة...",
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SettingsPageHeader(title = "الإعدادات", subtitle = "كل إعداد في مكانه الواضح دون تكرار") }
            if (query.isNotBlank()) {
            item {
                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            "لا توجد نتائج مطابقة للبحث.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { onQueryChange("") }) {
                            Text("مسح البحث")
                        }
                    }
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
                )
            }
            item {
                SettingsCallSimAndSummaryCard(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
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
                    SettingsNavRow("النغمة والاهتزاز والفلاش", "نغمة الرنين والشرائح، الاهتزاز، وميض الفلاش", icon = Icons.Default.NotificationsActive, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true) { onNavigate(SettingsRoute.RINGTONE_VIBRATION) }
                    SettingsNavRow("شاشة المكالمة والخلفيات", "خلفيات الواردة (طريقة الرد والأزرار) والجارية والصادرة ومظهر المتصل", icon = Icons.Default.PhoneInTalk, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = true) { onNavigate(SettingsRoute.CALL_SCREEN) }
                    SettingsNavRow("سجل المكالمات ومظهره", "التجميع، تفاصيل الصفوف، السحب والزر العائم", icon = Icons.Default.History, iconColor = SettingsBadgeColors.Blue, showDividerAfter = true) { onNavigate(SettingsRoute.RECENTS_CALLING) }
                    SettingsNavRow("جهات الاتصال ومظهرها", "الشبكة أو القائمة، بطاقتي، الوسوم والضغط المباشر", icon = Icons.Default.People, iconColor = SettingsBadgeColors.Coral, showDividerAfter = true) { onNavigate(SettingsRoute.CONTACTS_SETTINGS) }
                    SettingsNavRow("لوحة الأرقام ومظهرها", "الأحرف T9، زر الاتصال، ترتيب الشريحتين، الصوت ووضع الصلاة", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Teal, showDividerAfter = false) { onNavigate(SettingsRoute.KEYPAD) }
                }
            }
            item {
                SettingsSectionHeader("الرسائل والشرائح والأدوات")
                SettingsGroupedCard {
                    SettingsNavRow("شرائح SIM والرسائل والأدوات", "تسميات وألوان الشرائح، الرسائل النصية، التسجيل والمكالمة الوهمية", icon = Icons.Default.SimCard, iconColor = SettingsBadgeColors.Amber, showDividerAfter = false) { onNavigate(SettingsRoute.TOOLS_SIMS) }
                }
            }
            item {
                SettingsSectionHeader("المظهر والتنظيم")
                SettingsGroupedCard {
                    SettingsNavRow("المظهر والتبويبات", "السمة والألوان، الخطوط، الصور والكثافة، وترتيب التبويبات", icon = Icons.Default.Palette, iconColor = SettingsBadgeColors.Purple, showDividerAfter = false) { onNavigate(SettingsRoute.APPEARANCE) }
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
                SettingsSectionHeader("النظام")
                SettingsGroupedCard {
                    SettingsNavRow("النظام والخصوصية والنسخ الاحتياطي", "الصلاحيات، القفل والخزينة، النسخ الاحتياطي، التشخيص وحول التطبيق", icon = Icons.Default.Settings, iconColor = SettingsBadgeColors.Slate, showDividerAfter = false) { onNavigate(SettingsRoute.SYSTEM) }
                }
            }
        }
    }
}
}
