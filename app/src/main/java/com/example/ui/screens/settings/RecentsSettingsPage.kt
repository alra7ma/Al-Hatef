package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.CallFilter
import com.example.data.model.SwipeAction
import com.example.data.model.hiddenRecentsFilters
import com.example.ui.components.appFilterChipColors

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
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val previewScale = VIVO_DEFAULT_PREVIEW_SLOT_SCALE
    val previewSlotHeightDp = rememberVivoPreviewSlotHeightDp(previewScale)
    val initialOffsetYDp = remember(headerHeightPx, density) {
        if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } + 8.dp else 88.dp
    }

    val chipColors = appFilterChipColors()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.onSizeChanged { headerHeightPx = it.height }) {
                        SettingsPageHeader(
                            title = "سجل المكالمات ومظهره",
                            subtitle = "تحكم كامل في التجميع والتفاصيل والسحب والأحجام مع معاينة حية",
                            showBack = true,
                            onBack = onBack,
                            trailingAction = {
                                VivoSingleCallPreviewToggle(
                                    previewVisible = previewVisible,
                                    onToggle = { previewVisible = !previewVisible },
                                )
                            },
                        )
                    }
                    AnimatedVisibility(visible = previewVisible) {
                        Spacer(modifier = Modifier.fillMaxWidth().height(previewSlotHeightDp))
                    }
                }
            }

            // 1. Tap behavior, start tab, safety & privacy lock
            item {
                SettingsSectionHeader("سلوك الضغط والتأكيد")
                SettingsGroupedCard {
                    SettingsDropdownItem(
                        title = "عند الضغط على جهة اتصال في السجل",
                        subtitle = "اختر بين عرض التفاصيل أو الاتصال المباشر (الضغط على الصورة يعرض التفاصيل دائماً)",
                        icon = Icons.Default.TouchApp,
                        iconColor = SettingsBadgeColors.Green,
                        selectedValue = settings.recentsTapAction,
                        options = listOf("DETAILS" to "عرض التفاصيل", "CALL" to "الاتصال المباشر"),
                        showDividerAfter = true,
                        onSelect = { v -> onUpdateSettings { it.copy(recentsTapAction = v) } },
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
                        showDividerAfter = false,
                    ) { v -> onUpdateSettings { it.copy(missedCallReminder60Min = v) } }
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
                    SettingsToggleItem("إظهار الرقم تحت الاسم في السجل", icon = Icons.Default.Call, iconColor = SettingsBadgeColors.Green, checked = settings.showNumbersInList, showDividerAfter = true) { v ->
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

            // 2b. Header count & search bar elements
            item {
                SettingsSectionHeader("العدد وشريط البحث أعلى السجل")
                SettingsGroupedCard {
                    SettingsToggleItem(
                        title = "إظهار عدد المكالمات أسفل العنوان",
                        icon = Icons.Default.Numbers,
                        iconColor = SettingsBadgeColors.Indigo,
                        checked = settings.recentsShowCountHeader,
                        showDividerAfter = true,
                    ) { v -> onUpdateSettings { it.copy(recentsShowCountHeader = v) } }
                    SettingsToggleItem(
                        title = "إظهار شريط البحث في السجل",
                        icon = Icons.Default.Search,
                        iconColor = SettingsBadgeColors.Blue,
                        checked = settings.recentsShowSearchBar,
                        showDividerAfter = settings.recentsShowSearchBar,
                    ) { v -> onUpdateSettings { it.copy(recentsShowSearchBar = v) } }
                    AnimatedVisibility(visible = settings.recentsShowSearchBar) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsToggleItem(
                                title = "إظهار أيقونة البحث داخل الشريط",
                                icon = Icons.Default.Search,
                                iconColor = SettingsBadgeColors.Teal,
                                checked = settings.recentsShowSearchIcon,
                                showDividerAfter = true,
                            ) { v -> onUpdateSettings { it.copy(recentsShowSearchIcon = v) } }
                            SettingsToggleItem(
                                title = "إظهار نص التلميح (ابحث في السجل)",
                                icon = Icons.Default.TextFields,
                                iconColor = SettingsBadgeColors.Purple,
                                checked = settings.recentsShowSearchHint,
                                showDividerAfter = true,
                            ) { v -> onUpdateSettings { it.copy(recentsShowSearchHint = v) } }
                            SettingsToggleItem(
                                title = "إظهار زر مسح البحث (×)",
                                icon = Icons.Default.Close,
                                iconColor = SettingsBadgeColors.Slate,
                                checked = settings.recentsShowSearchClear,
                                showDividerAfter = false,
                            ) { v -> onUpdateSettings { it.copy(recentsShowSearchClear = v) } }
                        }
                    }
                }
            }

            // 2c. Top Filter Bar Visibility (4 core filters locked in place)
            item {
                val hiddenFilters = remember(settings.recentsHiddenFiltersCsv) { settings.hiddenRecentsFilters() }
                val fixedFilters = remember { CallFilter.entries.filter { it in AppSettings.FIXED_RECENTS_FILTERS } }
                val extraFilters = remember { CallFilter.entries.filter { it !in AppSettings.FIXED_RECENTS_FILTERS } }
                SettingsSectionHeader("شريط الفلاتر أعلى السجل")
                SettingsSectionCard(title = "شريط الفلاتر", cornerDp = cornerDp, icon = Icons.Default.FilterList, showHeader = false) {
                    Text(
                        "الفلاتر الأساسية ثابتة في أماكنها ولا يمكن إخفاؤها:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = settingsAccent(),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        fixedFilters.forEach { f ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.semantics(mergeDescendants = true) {
                                    contentDescription = "${f.labelAr} ثابت ولا يمكن إخفاؤه"
                                }.testTag("recents_filter_fixed_${f.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(14.dp))
                                    Text(f.labelAr, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Text(
                        "الفلاتر الإضافية (اضغط لإظهار أو إخفاء):",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        extraFilters.forEach { f ->
                            val visible = f !in hiddenFilters
                            FilterChip(
                                selected = visible,
                                onClick = {
                                    val next = if (visible) hiddenFilters + f else hiddenFilters - f
                                    onUpdateSettings { it.copy(recentsHiddenFiltersCsv = next.joinToString(",") { item -> item.name }) }
                                },
                                leadingIcon = if (visible) ({ Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }) else null,
                                label = { Text(f.labelAr, fontWeight = if (visible) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                                modifier = Modifier.testTag("recents_filter_toggle_${f.name.lowercase()}"),
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onUpdateSettings { it.copy(recentsHiddenFiltersCsv = "") } },
                            modifier = Modifier.weight(1f).testTag("recents_filters_show_all"),
                        ) { Text("إظهار الكل") }
                        OutlinedButton(
                            onClick = { onUpdateSettings { it.copy(recentsHiddenFiltersCsv = extraFilters.joinToString(",") { item -> item.name }) } },
                            modifier = Modifier.weight(1f).testTag("recents_filters_core_only"),
                        ) { Text("الأساسية فقط") }
                    }
                }
            }

            // 3. Swipe Actions & Delete Safety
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
                        items(SwipeAction.entries, key = { "right_${it.name}" }) { action ->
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
                        items(SwipeAction.entries, key = { "left_${it.name}" }) { action ->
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

        // Auto-opened, scroll-docking, interactive Vivo V25e Recents live preview
        VivoV25eRecentsFloatingPreviewHost(
            settings = settings,
            visible = previewVisible,
            initialScale = previewScale,
            initialOffsetYDp = initialOffsetYDp,
            listState = listState,
            onDismiss = { previewVisible = false },
            onRestore = { previewVisible = true },
        )
    }
}
