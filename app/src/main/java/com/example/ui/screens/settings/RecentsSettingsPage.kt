package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.AppTab
import com.example.data.model.AppThemeMode
import com.example.data.model.SwipeAction

/**
 * Unified hub consolidating every Recents / Call Log setting in one place.
 * Automatically opens an interactive, draggable, pinch-to-zoom Vivo V25e (9:20) live preview
 * of the Recents tab upon entering and automatically closes it upon exiting.
 */
@Composable
internal fun RecentsAndCallingPage(
    settings: AppSettings,
    cornerDp: Dp,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    // Auto-open the Vivo V25e Recents preview when entering this page; it closes automatically on exit.
    var previewVisible by remember { mutableStateOf(true) }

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
                    title = "سجل المكالمات ومظهره",
                    subtitle = "كل إعدادات التجميع والتفاصيل والسحب والأحجام في مكان واحد",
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

            // 1. Tap behavior, start tab, safety & privacy lock
            item {
                SettingsSectionHeader("سلوك الضغط وفتح التطبيق والحماية")
                SettingsGroupedCard {
                    SettingsDropdownItem(
                        title = "عند الضغط على جهة اتصال في السجل",
                        subtitle = "اختر بين عرض التفاصيل أو الاتصال المباشر فوراً",
                        icon = Icons.Default.TouchApp,
                        iconColor = SettingsBadgeColors.Green,
                        selectedValue = settings.recentsTapAction,
                        options = listOf("DETAILS" to "عرض التفاصيل", "CALL" to "الاتصال المباشر"),
                        showDividerAfter = true,
                        onSelect = { v -> onUpdateSettings { it.copy(recentsTapAction = v) } },
                    )
                    SettingsDropdownItem(
                        title = "عند الضغط على جهة اتصال في الأسماء",
                        subtitle = "اختر بين عرض جهة الاتصال أو الاتصال المباشر فوراً",
                        icon = Icons.Default.People,
                        iconColor = SettingsBadgeColors.Indigo,
                        selectedValue = settings.contactsTapAction,
                        options = listOf("DETAILS" to "عرض جهة الاتصال", "CALL" to "الاتصال المباشر"),
                        showDividerAfter = true,
                        onSelect = { v -> onUpdateSettings { it.copy(contactsTapAction = v) } },
                    )
                    SettingsDropdownItem(
                        title = "فتح الهاتف على",
                        subtitle = "علامة التبويب التي يعرضها التطبيق عند التشغيل",
                        icon = Icons.Default.Home,
                        iconColor = SettingsBadgeColors.Blue,
                        selectedValue = settings.startTab,
                        options = AppTab.entries.filter { it != AppTab.SETTINGS }.map { it to it.labelAr },
                        showDividerAfter = true,
                        onSelect = { v -> onUpdateSettings { it.copy(startTab = v) } },
                    )
                    SettingsToggleItem(
                        title = "التأكيد قبل الاتصال",
                        subtitle = "يسأل أولاً حتى لا تجري لمسة عابرة اتصالاً",
                        icon = Icons.Default.PhoneInTalk,
                        iconColor = SettingsBadgeColors.Amber,
                        checked = settings.confirmBeforeCall,
                        showDividerAfter = true,
                    ) { v -> onUpdateSettings { it.copy(confirmBeforeCall = v) } }
                    SettingsToggleItem(
                        title = "تذكير بالمكالمات الفائتة",
                        subtitle = "يذكّرك الهاتف مرة واحدة خلال 60 دقيقة",
                        icon = Icons.Default.AccessAlarm,
                        iconColor = SettingsBadgeColors.Orange,
                        checked = settings.missedCallReminder60Min,
                        showDividerAfter = true,
                    ) { v -> onUpdateSettings { it.copy(missedCallReminder60Min = v) } }
                    SettingsToggleItem(
                        title = "قفل سجل المكالمات فقط",
                        subtitle = "يترك لوحة الأرقام متاحة للطوارئ عند تفعيل القفل",
                        icon = Icons.Default.Lock,
                        iconColor = SettingsBadgeColors.Purple,
                        checked = settings.lockRecentsOnly,
                        showDividerAfter = false,
                    ) { v -> onUpdateSettings { it.copy(lockRecentsOnly = v) } }
                }
            }

            // 2. Grouping & Row Details
            item {
                SettingsSectionHeader("التجميع وتفاصيل كل صف")
                SettingsGroupedCard {
                    SettingsToggleItem(
                        title = "تجميع المتكررة في نفس اليوم",
                        subtitle = "يدمج المكالمات المتتالية لنفس الرقم ونفس النوع",
                        icon = Icons.Default.History,
                        iconColor = SettingsBadgeColors.Blue,
                        checked = settings.groupCallLog,
                        showDividerAfter = true,
                    ) { v -> onUpdateSettings { it.copy(groupCallLog = v) } }
                    SettingsToggleItem(
                        title = "تجميع المكالمات حسب الشخص",
                        subtitle = "صف واحد لكل شخص عبر الأيام، الأحدث أولاً",
                        icon = Icons.Default.Group,
                        iconColor = SettingsBadgeColors.Teal,
                        checked = settings.groupCallsByPerson,
                        showDividerAfter = true,
                    ) { v -> onUpdateSettings { it.copy(groupCallsByPerson = v) } }
                    SettingsToggleItem("عدد المكالمات بجانب الاسم", icon = Icons.Default.Numbers, iconColor = SettingsBadgeColors.Indigo, checked = settings.recentsShowCallCount, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(recentsShowCallCount = v) }
                    }
                    SettingsToggleItem("إظهار الصور الرمزية", icon = Icons.Default.Person, iconColor = SettingsBadgeColors.Coral, checked = settings.showAvatars, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(showAvatars = v) }
                    }
                    SettingsToggleItem("إظهار الرقم تحت الاسم", icon = Icons.Default.Call, iconColor = SettingsBadgeColors.Green, checked = settings.showNumbersInList, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(showNumbersInList = v) }
                    }
                    SettingsToggleItem("الاسم الأخير أولاً في السجل", icon = Icons.Default.SortByAlpha, iconColor = SettingsBadgeColors.Purple, checked = settings.recentsLastNameFirst, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(recentsLastNameFirst = v) }
                    }
                    SettingsToggleItem("أسماء أخف في السجل", icon = Icons.Default.FormatColorText, iconColor = SettingsBadgeColors.Slate, checked = settings.recentsLighterNames, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(recentsLighterNames = v) }
                    }
                    SettingsToggleItem("أسماء الشبكة في السجل", icon = Icons.Default.Badge, iconColor = SettingsBadgeColors.Indigo, checked = settings.recentsShowCarrierName, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(recentsShowCarrierName = v) }
                    }
                    SettingsToggleItem("مدة المكالمة في السجل", icon = Icons.Default.Timer, iconColor = SettingsBadgeColors.Green, checked = settings.recentsShowDuration, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(recentsShowDuration = v) }
                    }
                    SettingsToggleItem("اليوم والوقت للمكالمات الأقدم", icon = Icons.Default.Schedule, iconColor = SettingsBadgeColors.Amber, checked = settings.recentsShowTimeForOlder, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(recentsShowTimeForOlder = v) }
                    }
                    SettingsToggleItem("شارة الشريحة ولونها في السجل", icon = Icons.Default.SimCard, iconColor = SettingsBadgeColors.Teal, checked = settings.recentsShowSimBadge, showDividerAfter = false) { v ->
                        onUpdateSettings { it.copy(recentsShowSimBadge = v) }
                    }
                }
            }

            // 3. Appearance, Theme & Sizing (all live-reflected on Vivo V25e)
            item {
                SettingsSectionHeader("المظهر والأحجام والكثافة")
                SettingsSectionCard(
                    title = "المظهر والأبعاد",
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsSwitchRow(
                        label = "كثافة مضغوطة (مساحات أقل)",
                        subtitle = "تعرض عدداً أكبر من المكالمات على الشاشة",
                        checked = settings.compactDensity,
                    ) { v -> onUpdateSettings { it.copy(compactDensity = v) } }
                    SettingsIntSliderRow("حجم الصورة الدائرية", settings.avatarSizeDp, 32..64, "dp") { v ->
                        onUpdateSettings { it.copy(avatarSizeDp = v) }
                    }
                    SettingsIntSliderRow("المسافة العمودية لكل صف", settings.listRowPaddingDp, 6..22, "dp") { v ->
                        onUpdateSettings { it.copy(listRowPaddingDp = v) }
                    }
                    SettingsIntSliderRow("استدارة بطاقات المكالمات", settings.cardCornerRadiusDp, 8..28, "dp") { v ->
                        onUpdateSettings { it.copy(cardCornerRadiusDp = v) }
                    }
                }
            }

            // 4. Swipe Actions & Delete Safety
            item {
                SettingsSectionHeader("السحب يميناً ويساراً والحذف")
                SettingsSectionCard(
                    title = "إجراءات السحب",
                    cornerDp = cornerDp,
                    icon = Icons.Default.Swipe,
                    showHeader = false,
                ) {
                    Text("عند السحب لليمين (بداية السطر):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SwipeAction.entries) { action ->
                            val sel = settings.swipeRightAction == action
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdateSettings { it.copy(swipeRightAction = action) } },
                                label = { Text(action.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                            )
                        }
                    }
                    Text("عند السحب لليسار (نهاية السطر):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = settingsAccent())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SwipeAction.entries) { action ->
                            val sel = settings.swipeLeftAction == action
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdateSettings { it.copy(swipeLeftAction = action) } },
                                label = { Text(action.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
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
                    SettingsSwitchRow("اسحب المكالمة لمعاودة الاتصال", settings.swipeCallBackEnabled) { v ->
                        onUpdateSettings { it.copy(swipeCallBackEnabled = v) }
                    }
                    SettingsSwitchRow(
                        label = "تأكيد الحذف بالسحب",
                        subtitle = "السؤال قبل حذف أي مكالمة من السجل",
                        checked = settings.confirmSwipeDelete,
                    ) { v -> onUpdateSettings { it.copy(confirmSwipeDelete = v) } }
                }
            }

            // 5. Keypad Integration inside Recents
            item {
                SettingsSectionHeader("التكامل مع لوحة الأرقام داخل السجل")
                SettingsGroupedCard {
                    SettingsToggleItem(
                        title = "زر لوحة المفاتيح العائم في السجل",
                        subtitle = "زر دائري عائم أسفل الشاشة لفتح اللوحة سريعاً",
                        icon = Icons.Default.Dialpad,
                        iconColor = SettingsBadgeColors.Blue,
                        checked = settings.recentsShowKeypadFab,
                        showDividerAfter = true,
                    ) { v -> onUpdateSettings { it.copy(recentsShowKeypadFab = v) } }
                    SettingsToggleItem(
                        title = "إبقاء لوحة الأرقام مفتوحة أسفل السجل",
                        subtitle = "تبقى مصغرة في الأسفل مع زر لطيّها وإظهارها",
                        icon = Icons.Default.Keyboard,
                        iconColor = SettingsBadgeColors.Teal,
                        checked = settings.recentsKeepKeypadOpen,
                        showDividerAfter = false,
                    ) { v -> onUpdateSettings { it.copy(recentsKeepKeypadOpen = v) } }
                }
            }
        }

        // Auto-opened, draggable, pinch-to-zoom Vivo V25e Recents live preview
        VivoV25eRecentsFloatingPreviewHost(
            settings = settings,
            visible = previewVisible,
            onDismiss = { previewVisible = false },
            onRestore = { previewVisible = true },
        )
    }
}
