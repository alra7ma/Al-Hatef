package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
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
                        subtitle = "اختر بين عرض البطاقة أو الاتصال المباشر فوراً",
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
