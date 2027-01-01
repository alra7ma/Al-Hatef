package com.example.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.ui.components.appCardBorder

private fun tabIconsFor(tab: AppTab): Pair<ImageVector, ImageVector> = when (tab) {
    AppTab.FAVORITES -> Icons.Filled.Star to Icons.Outlined.StarOutline
    AppTab.RECENTS -> Icons.Filled.Call to Icons.Outlined.Call
    AppTab.CONTACTS -> Icons.Filled.People to Icons.Outlined.People
    AppTab.KEYPAD -> Icons.Filled.Dialpad to Icons.Filled.Dialpad
    AppTab.MESSAGES -> Icons.Filled.Sms to Icons.Outlined.Sms
    AppTab.TOOLS -> Icons.Filled.GridView to Icons.Outlined.GridView
    AppTab.SETTINGS -> Icons.Filled.Settings to Icons.Outlined.Settings
}

private fun tabColorFor(tab: AppTab): Color = when (tab) {
    AppTab.FAVORITES -> SettingsBadgeColors.Amber
    AppTab.RECENTS -> SettingsBadgeColors.Blue
    AppTab.CONTACTS -> SettingsBadgeColors.Coral
    AppTab.KEYPAD -> SettingsBadgeColors.Green
    AppTab.MESSAGES -> SettingsBadgeColors.Indigo
    AppTab.TOOLS -> SettingsBadgeColors.Purple
    AppTab.SETTINGS -> SettingsBadgeColors.Slate
}

@Composable
internal fun AppearanceTabsManagerSection(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPinTab: (AppTab) -> Unit,
) {
    val orderedTabs = remember(settings.tabOrderCsv) { settings.orderedTabs() }
    val hiddenTabs = remember(settings.hiddenTabsCsv) { settings.hiddenTabs() }
    val visibleTabs = remember(orderedTabs, hiddenTabs) {
        orderedTabs.filter { it == AppTab.SETTINGS || it !in hiddenTabs }
    }
    val isDefaultLayout = settings.tabOrderCsv == AppSettings.DEFAULT_TAB_ORDER_CSV && hiddenTabs.isEmpty()

    fun moveTab(index: Int, delta: Int) {
        val target = index + delta
        if (target !in orderedTabs.indices) return
        val mutable = orderedTabs.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        onUpdateSettings { it.copy(tabOrderCsv = mutable.joinToString(",") { t -> t.name }) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsSectionHeader("الشريط السفلي والتبويبات")
            if (!isDefaultLayout) {
                TextButton(
                    onClick = {
                        onUpdateSettings {
                            it.copy(
                                tabOrderCsv = AppSettings.DEFAULT_TAB_ORDER_CSV,
                                hiddenTabsCsv = "",
                            )
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reset_tabs_button"),
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("استعادة الافتراضي", modifier = Modifier.padding(start = 4.dp))
                }
            }
        }

        // Live Interactive Bottom Navigation Bar Preview
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = appCardBorder(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "معاينة حية للشريط السفلي",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        val badgeText = if (hiddenTabs.isEmpty()) {
                            "${visibleTabs.size} ظاهرة"
                        } else {
                            "${visibleTabs.size} ظاهرة • ${hiddenTabs.size} مخفية"
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                val labelSp = when {
                    visibleTabs.size >= 7 -> 9.sp
                    visibleTabs.size == 6 -> 10.sp
                    else -> 11.sp
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    visibleTabs.forEach { tab ->
                        val (filledIcon, outlinedIcon) = tabIconsFor(tab)
                        val isStart = settings.startTab == tab
                        val pillColor by animateColorAsState(
                            targetValue = if (isStart) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            label = "preview_tab_pill_${tab.name}",
                        )
                        val tintColor by animateColorAsState(
                            targetValue = if (isStart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "preview_tab_tint_${tab.name}",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onUpdateSettings { it.copy(startTab = tab) } }
                                .padding(vertical = 4.dp)
                                .testTag("preview_nav_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(pillColor)
                                    .padding(horizontal = if (isStart) 10.dp else 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isStart) filledIcon else outlinedIcon,
                                    contentDescription = tab.labelAr,
                                    tint = tintColor,
                                    modifier = Modifier.size(if (visibleTabs.size >= 7) 18.dp else 20.dp),
                                )
                            }
                            Text(
                                text = tab.labelAr,
                                fontSize = labelSp,
                                fontWeight = if (isStart) FontWeight.Bold else FontWeight.Medium,
                                color = tintColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Text(
                    text = "اضغط على أي تبويب في المعاينة لتعيينه تبويباً افتراضياً عند فتح التطبيق",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
            }
        }

        // Reorder & Visibility Controls Card
        SettingsGroupedCard {
            orderedTabs.forEachIndexed { idx, tab ->
                val isSettingsTab = tab == AppTab.SETTINGS
                val isVisible = isSettingsTab || tab !in hiddenTabs
                val isStart = settings.startTab == tab && isVisible
                val (filledIcon, _) = tabIconsFor(tab)
                val badgeColor = tabColorFor(tab)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isVisible) 1f else 0.65f)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = badgeColor.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = filledIcon,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = tab.labelAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (isStart) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = "البداية",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            val statusText = when {
                                isSettingsTab -> "ثابت لضمان الوصول للإعدادات"
                                !isVisible -> "مخفي من الشريط السفلي"
                                isStart -> "يُفتح تلقائياً عند تشغيل التطبيق"
                                else -> "الترتيب ${idx + 1} من ${orderedTabs.size}"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isStart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = isVisible,
                            enabled = !isSettingsTab,
                            onCheckedChange = { show ->
                                if (isSettingsTab) return@Switch
                                val nextHidden = if (show) hiddenTabs - tab else hiddenTabs + tab
                                onUpdateSettings {
                                    val nextStart = if (!show && it.startTab == tab) {
                                        orderedTabs.firstOrNull { t -> t !in nextHidden } ?: AppTab.SETTINGS
                                    } else {
                                        it.startTab
                                    }
                                    it.copy(
                                        hiddenTabsCsv = nextHidden.joinToString(",") { t -> t.name },
                                        startTab = nextStart,
                                    )
                                }
                            },
                            modifier = Modifier.testTag("toggle_tab_${tab.name.lowercase()}"),
                        )
                    }

                    // Action strip: Start Tab + RTL-physical reorder arrows + Pin shortcut
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = { onUpdateSettings { it.copy(startTab = tab) } },
                                enabled = isVisible && !isStart,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("set_start_tab_${tab.name.lowercase()}"),
                            ) {
                                Icon(
                                    imageVector = if (isStart) Icons.Filled.Home else Icons.Outlined.Home,
                                    contentDescription = null,
                                    tint = if (isStart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (isStart) "تبويب البداية" else "تعيين كبداية",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isStart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Physical arrows: right moves earlier (index - 1 in RTL), left moves later (index + 1 in RTL)
                                IconButton(
                                    onClick = { moveTab(idx, -1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.testTag("move_tab_right_${tab.name.lowercase()}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "تحريك لليمين",
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { moveTab(idx, +1) },
                                    enabled = idx < orderedTabs.lastIndex,
                                    modifier = Modifier.testTag("move_tab_left_${tab.name.lowercase()}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "تحريك لليسار",
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onPinTab(tab) },
                                    modifier = Modifier.testTag("pin_tab_${tab.name.lowercase()}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = "تثبيت على الشاشة الرئيسية",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (idx < orderedTabs.lastIndex) SettingsRowDivider()
            }
        }

        // Info summary note
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "تلميح: اضغط مطولاً ثانيتين على أي تبويب في الشريط السفلي لتحريكه فوراً. صفحات المفضلة الحالية: ${settings.favoritePagesCount} / 10.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}
