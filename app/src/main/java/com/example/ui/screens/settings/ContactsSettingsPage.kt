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
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.SwipeAction
import com.example.data.model.hiddenContactsFilterTags
import com.example.ui.components.AppInputShape
import com.example.ui.components.appFilterChipColors

/**
 * Full-control Contacts appearance hub with an auto-opened, draggable,
 * pinch-to-zoom Vivo V25e live preview positioned cleanly below the header.
 */
@Composable
internal fun ContactsSettingsPage(
    settings: AppSettings,
    cornerDp: Dp,
    onAddTag: (String) -> Unit,
    onRenameTag: (String, String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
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
                            title = "جهات الاتصال ومظهرها",
                            subtitle = "تحكم كامل في العرض، الشبكة، بطاقتي، الوسوم والأحجام مع معاينة حية",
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

            item {
                SettingsSectionHeader("نمط العرض والتخطيط")
                SettingsGroupedCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "طريقة عرض جهات الاتصال",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !settings.showContactGrid,
                                onClick = { onUpdateSettings { it.copy(showContactGrid = false) } },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null) },
                                label = { Text("قائمة", fontWeight = FontWeight.Bold) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                            )
                            FilterChip(
                                selected = settings.showContactGrid,
                                onClick = { onUpdateSettings { it.copy(showContactGrid = true) } },
                                leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null) },
                                label = { Text("شبكة", fontWeight = FontWeight.Bold) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                            )
                        }
                        AnimatedVisibility(visible = settings.showContactGrid) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "عدد الأعمدة في الشبكة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = settingsAccent(),
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(2, 3, 4).forEach { cols ->
                                        FilterChip(
                                            selected = settings.contactGridColumns == cols,
                                            onClick = { onUpdateSettings { it.copy(contactGridColumns = cols) } },
                                            label = { Text("$cols أعمدة", fontWeight = FontWeight.Bold) },
                                            shape = RoundedCornerShape(50),
                                            border = null,
                                            colors = chipColors,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsSectionHeader("سلوك الضغط ومحتوى كل صف")
                SettingsGroupedCard {
                    SettingsDropdownItem(
                        title = "عند الضغط على جهة اتصال",
                        subtitle = "اختر بين عرض البطاقة أو الاتصال المباشر (الضغط على الصورة يعرض التفاصيل دائماً)",
                        icon = Icons.Default.TouchApp,
                        iconColor = SettingsBadgeColors.Green,
                        selectedValue = settings.contactsTapAction,
                        options = listOf("DETAILS" to "عرض جهة الاتصال", "CALL" to "الاتصال المباشر"),
                        showDividerAfter = true,
                        onSelect = { v -> onUpdateSettings { it.copy(contactsTapAction = v) } },
                    )
                    SettingsToggleItem(
                        title = "إظهار الرقم تحت الاسم في الأسماء",
                        icon = Icons.Default.Call,
                        iconColor = SettingsBadgeColors.Blue,
                        checked = settings.contactsShowNumber,
                        showDividerAfter = false,
                    ) { v -> onUpdateSettings { it.copy(contactsShowNumber = v) } }
                }
            }

            item {
                SettingsSectionHeader("السحب يميناً ويساراً")
                SettingsSectionCard(
                    title = "إجراءات سحب الرقم",
                    cornerDp = cornerDp,
                    icon = Icons.Default.Swipe,
                    showHeader = false,
                ) {
                    Text(
                        "عند السحب لليمين (بداية السطر):",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = settingsAccent(),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SwipeAction.entries, key = { "c_right_${it.name}" }) { action ->
                            val sel = settings.contactsSwipeRightAction == action
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdateSettings { it.copy(contactsSwipeRightAction = action) } },
                                label = { Text(action.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                                modifier = Modifier.testTag("contacts_swipe_right_${action.name.lowercase()}"),
                            )
                        }
                    }
                    Text(
                        "عند السحب لليسار (نهاية السطر):",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = settingsAccent(),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SwipeAction.entries, key = { "c_left_${it.name}" }) { action ->
                            val sel = settings.contactsSwipeLeftAction == action
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdateSettings { it.copy(contactsSwipeLeftAction = action) } },
                                label = { Text(action.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                                modifier = Modifier.testTag("contacts_swipe_left_${action.name.lowercase()}"),
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    contactsSwipeRightAction = SwipeAction.NONE,
                                    contactsSwipeLeftAction = SwipeAction.NONE,
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("contacts_swipe_disable_all"),
                    ) {
                        Text("إيقاف السحب نهائياً")
                    }
                }
            }

            item {
                SettingsSectionHeader("العدد، شريط البحث وفهرس الحروف")
                SettingsGroupedCard {
                    SettingsToggleItem(
                        title = "إظهار عدد جهات الاتصال أسفل العنوان",
                        icon = Icons.Default.Numbers,
                        iconColor = SettingsBadgeColors.Indigo,
                        checked = settings.contactsShowCountHeader,
                        showDividerAfter = true,
                    ) { v -> onUpdateSettings { it.copy(contactsShowCountHeader = v) } }
                    SettingsToggleItem(
                        title = "إظهار فهرس الحروف العربية الجانبي",
                        subtitle = "شريط الحروف العمودي للتنقل السريع بين الأسماء",
                        icon = Icons.Default.SortByAlpha,
                        iconColor = SettingsBadgeColors.Orange,
                        checked = settings.contactsShowLetterIndex,
                        showDividerAfter = true,
                    ) { v -> onUpdateSettings { it.copy(contactsShowLetterIndex = v) } }
                    SettingsToggleItem(
                        title = "إظهار شريط البحث في الأسماء",
                        icon = Icons.Default.Search,
                        iconColor = SettingsBadgeColors.Blue,
                        checked = settings.contactsShowSearchBar,
                        showDividerAfter = settings.contactsShowSearchBar,
                    ) { v -> onUpdateSettings { it.copy(contactsShowSearchBar = v) } }
                    AnimatedVisibility(visible = settings.contactsShowSearchBar) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsToggleItem(
                                title = "إظهار أيقونة البحث داخل الشريط",
                                icon = Icons.Default.Search,
                                iconColor = SettingsBadgeColors.Teal,
                                checked = settings.contactsShowSearchIcon,
                                showDividerAfter = true,
                            ) { v -> onUpdateSettings { it.copy(contactsShowSearchIcon = v) } }
                            SettingsToggleItem(
                                title = "إظهار نص التلميح (ابحث في جهات الاتصال)",
                                icon = Icons.Default.TextFields,
                                iconColor = SettingsBadgeColors.Purple,
                                checked = settings.contactsShowSearchHint,
                                showDividerAfter = true,
                            ) { v -> onUpdateSettings { it.copy(contactsShowSearchHint = v) } }
                            SettingsToggleItem(
                                title = "إظهار زر مسح البحث (×)",
                                icon = Icons.Default.Close,
                                iconColor = SettingsBadgeColors.Slate,
                                checked = settings.contactsShowSearchClear,
                                showDividerAfter = false,
                            ) { v -> onUpdateSettings { it.copy(contactsShowSearchClear = v) } }
                        }
                    }
                }
            }

            item {
                val allTags = remember(settings.customTagsCsv) { settings.customTags() }
                val hiddenTags = remember(settings.contactsHiddenFilterTagsCsv) { settings.hiddenContactsFilterTags() }
                SettingsSectionHeader("شريط الوسوم والفلاتر أعلى الأسماء")
                SettingsSectionCard(title = "شريط الوسوم", cornerDp = cornerDp, icon = Icons.Default.FilterList, showHeader = false) {
                    SettingsSwitchRow(
                        label = "إظهار شريط الوسوم أعلى الأسماء",
                        subtitle = "عند إيقافه يختفي الشريط تماماً دون حذف وسوم جهات الاتصال",
                        checked = settings.contactsShowFilterBar,
                    ) { v -> onUpdateSettings { it.copy(contactsShowFilterBar = v) } }
                    AnimatedVisibility(visible = settings.contactsShowFilterBar) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Text(
                                "اختر العناصر الظاهرة في الشريط:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = settingsAccent(),
                            )
                            if (allTags.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    allTags.forEach { tag ->
                                        val visible = tag !in hiddenTags
                                        FilterChip(
                                            selected = visible,
                                            onClick = {
                                                val next = if (visible) hiddenTags + tag else hiddenTags - tag
                                                onUpdateSettings { it.copy(contactsHiddenFilterTagsCsv = next.joinToString(",")) }
                                            },
                                            leadingIcon = if (visible) ({ Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }) else null,
                                            label = { Text(tag, fontWeight = if (visible) FontWeight.Bold else FontWeight.Medium) },
                                            shape = RoundedCornerShape(50),
                                            border = null,
                                            colors = chipColors,
                                            modifier = Modifier.testTag("contacts_filter_tag_toggle_$tag"),
                                        )
                                    }
                                }
                            }
                            SettingsSwitchRow(
                                label = "إظهار زر تصدير VCF في الشريط",
                                checked = settings.contactsShowExportVcfChip,
                            ) { v -> onUpdateSettings { it.copy(contactsShowExportVcfChip = v) } }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onUpdateSettings { it.copy(contactsHiddenFilterTagsCsv = "", contactsShowExportVcfChip = true) } },
                                    modifier = Modifier.weight(1f).testTag("contacts_filters_show_all"),
                                ) { Text("إظهار الكل") }
                                OutlinedButton(
                                    onClick = { onUpdateSettings { it.copy(contactsHiddenFilterTagsCsv = allTags.joinToString(","), contactsShowExportVcfChip = false) } },
                                    modifier = Modifier.weight(1f).testTag("contacts_filters_hide_all"),
                                ) { Text("إخفاء الكل") }
                            }
                        }
                    }
                }
            }

            item {
                SettingsSectionHeader("بطاقتي الشخصية")
                SettingsGroupedCard {
                    SettingsToggleItem(
                        title = "إظهار بطاقتي أعلى الأسماء",
                        subtitle = "عرض بطاقة معلوماتك الشخصية في بداية القائمة",
                        icon = Icons.Default.Badge,
                        iconColor = SettingsBadgeColors.Indigo,
                        checked = settings.showMyCardInContacts,
                        showDividerAfter = settings.showMyCardInContacts,
                    ) { v -> onUpdateSettings { it.copy(showMyCardInContacts = v) } }
                    AnimatedVisibility(visible = settings.showMyCardInContacts) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = settings.myCardName,
                                onValueChange = { v -> onUpdateSettings { it.copy(myCardName = v) } },
                                label = { Text("اسمي") },
                                singleLine = true,
                                shape = AppInputShape,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = settings.myCardPhone,
                                onValueChange = { v -> onUpdateSettings { it.copy(myCardPhone = v) } },
                                label = { Text("رقمي") },
                                singleLine = true,
                                shape = AppInputShape,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item {
                SettingsTagsManagerCard(
                    settings = settings,
                    cornerDp = cornerDp,
                    initiallyExpanded = false,
                    onAddTag = onAddTag,
                    onRenameTag = onRenameTag,
                    onDeleteTag = onDeleteTag,
                )
            }
        }

        VivoV25eContactsFloatingPreviewHost(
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
