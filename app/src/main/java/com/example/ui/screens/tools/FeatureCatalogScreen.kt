package com.example.ui.screens.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ToolsDestination
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppIconBadgeShape
import com.example.ui.components.appCardBorder
import com.example.ui.components.appFilterChipColors
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallOutgoingBlue
import com.example.util.ArabicPhoneUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeatureCatalogScreen(
    onOpenDestination: (ToolsDestination) -> Unit,
    onBack: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) }
    val expandedMap = remember {
        mutableStateMapOf(
            "dialer_t9" to true,
            "live_previews" to true,
        )
    }

    val catalog = remember { buildUpdatedFeatureCatalog() }
    val totalLocalFeatures = remember(catalog) {
        catalog.filter { it.isOfflineReady }.sumOf { it.items.size }
    }
    val totalLimitNotes = remember(catalog) {
        catalog.filterNot { it.isOfflineReady }.sumOf { it.items.size }
    }
    val readyGroupsCount = remember(catalog) {
        catalog.count { it.isOfflineReady }
    }

    val selectedFilter = CatalogFilter.entries.getOrElse(filterMode) { CatalogFilter.ALL }
    val normQuery = remember(search) { ArabicPhoneUtils.normalizeArabicText(search) }

    val filtered = remember(normQuery, selectedFilter, catalog) {
        catalog.filter { grp ->
            val modeOk = when (selectedFilter) {
                CatalogFilter.ALL -> true
                CatalogFilter.LOCAL -> grp.isOfflineReady
                CatalogFilter.CALLS -> grp.category == CatalogFilter.CALLS
                CatalogFilter.CUSTOM -> grp.category == CatalogFilter.CUSTOM
                CatalogFilter.LIMITS -> !grp.isOfflineReady
            }
            val textOk = normQuery.isBlank() ||
                ArabicPhoneUtils.normalizeArabicText(grp.title).contains(normQuery) ||
                ArabicPhoneUtils.normalizeArabicText(grp.summary).contains(normQuery) ||
                grp.items.any { ArabicPhoneUtils.normalizeArabicText(it).contains(normQuery) }
            modeOk && textOk
        }
    }

    val allExpanded = remember(filtered, expandedMap.toMap()) {
        filtered.isNotEmpty() && filtered.all { expandedMap[it.id] == true }
    }

    ToolsSubScreenScaffold(
        title = "دليل مزايا الهاتف",
        onBack = onBack,
        trailing = {
            if (filtered.isNotEmpty()) {
                IconButton(
                    onClick = {
                        val target = !allExpanded
                        filtered.forEach { expandedMap[it.id] = target }
                    },
                    modifier = Modifier.testTag("feature_catalog_toggle_all"),
                ) {
                    Icon(
                        imageVector = if (allExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                        contentDescription = if (allExpanded) "طي جميع الأقسام" else "توسيع جميع الأقسام",
                    )
                }
            }
        },
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "catalog_hero") {
                Card(
                    shape = AppCardShape,
                    border = appCardBorder(alpha = 0.5f),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "خريطة مزايا الهاتف المحدّثة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "تحديث شامل للبحث الذكي، التسجيل، الرسائل، والمعاينات التفاعلية العائمة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CatalogStatPill("ميزة محلية", totalLocalFeatures.toString(), CallIncomingGreen, Modifier.weight(1f))
                            CatalogStatPill("قسم جاهز", readyGroupsCount.toString(), CallOutgoingBlue, Modifier.weight(1f))
                            CatalogStatPill("قيود نظام", totalLimitNotes.toString(), CallBlockedAmber, Modifier.weight(1f))
                        }
                    }
                }
            }

            item(key = "catalog_search") {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث في المزايا (مثل: T9، تسجيل، SMS، معاينة)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(
                                onClick = { search = "" },
                                modifier = Modifier.testTag("feature_catalog_clear_search"),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("feature_catalog_search"),
                )
            }

            item(key = "catalog_filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(
                        items = CatalogFilter.entries,
                        key = { _, f -> "cat_filter_${f.name}" },
                    ) { idx, filter ->
                        val count = remember(catalog, filter) {
                            when (filter) {
                                CatalogFilter.ALL -> catalog.size
                                CatalogFilter.LOCAL -> catalog.count { it.isOfflineReady }
                                CatalogFilter.CALLS -> catalog.count { it.category == CatalogFilter.CALLS }
                                CatalogFilter.CUSTOM -> catalog.count { it.category == CatalogFilter.CUSTOM }
                                CatalogFilter.LIMITS -> catalog.count { !it.isOfflineReady }
                            }
                        }
                        FilterChip(
                            selected = filterMode == idx,
                            onClick = { filterMode = idx },
                            label = { Text("${filter.label} ($count)") },
                            colors = appFilterChipColors(),
                            modifier = Modifier.testTag("feature_catalog_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "catalog_empty") {
                    Card(
                        shape = AppCardShape,
                        border = appCardBorder(alpha = 0.45f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "لا توجد مزايا مطابقة للبحث حالياً.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            TextButton(onClick = { search = ""; filterMode = 0 }) {
                                Text("عرض جميع المزايا")
                            }
                        }
                    }
                }
            }

            itemsIndexed(filtered, key = { _, grp -> "cat_${grp.id}" }) { _, grp ->
                val isExpanded = normQuery.isNotBlank() || (expandedMap[grp.id] == true)
                val visibleItems = remember(grp.items, normQuery) {
                    if (normQuery.isBlank() ||
                        ArabicPhoneUtils.normalizeArabicText(grp.title).contains(normQuery) ||
                        ArabicPhoneUtils.normalizeArabicText(grp.summary).contains(normQuery)
                    ) {
                        grp.items
                    } else {
                        grp.items.filter { ArabicPhoneUtils.normalizeArabicText(it).contains(normQuery) }
                    }
                }
                val cardContainer = if (grp.isOfflineReady) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                }

                Card(
                    shape = AppCardShape,
                    border = appCardBorder(alpha = 0.45f),
                    colors = CardDefaults.cardColors(containerColor = cardContainer),
                    modifier = Modifier.testTag("feature_catalog_card_${grp.id}"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedMap[grp.id] = !isExpanded }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = AppIconBadgeShape,
                                color = grp.tint.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = grp.icon,
                                        contentDescription = null,
                                        tint = grp.tint,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = grp.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = grp.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (isExpanded) 3 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = (if (grp.isOfflineReady) CallIncomingGreen else CallBlockedAmber)
                                        .copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = "${visibleItems.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (grp.isOfflineReady) CallIncomingGreen else CallBlockedAmber,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isExpanded) "طي القسم" else "توسيع القسم",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                )
                                Spacer(Modifier.height(2.dp))
                                visibleItems.forEach { item ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = if (grp.isOfflineReady) Icons.Default.CheckCircle else Icons.Default.CloudOff,
                                            contentDescription = null,
                                            tint = if (grp.isOfflineReady) CallIncomingGreen else CallBlockedAmber,
                                            modifier = Modifier.padding(top = 3.dp).size(14.dp),
                                        )
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }

                                val allShortcuts = buildList {
                                    grp.primaryDest?.let { d -> add(CatalogShortcut("فتح القسم", d)) }
                                    addAll(grp.shortcuts)
                                }.distinctBy { it.dest }

                                if (allShortcuts.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(0.dp),
                                    ) {
                                        allShortcuts.forEach { shortcut ->
                                            SuggestionChip(
                                                onClick = { onOpenDestination(shortcut.dest) },
                                                icon = {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                },
                                                label = { Text(shortcut.label) },
                                                modifier = Modifier.testTag("catalog_open_${shortcut.dest.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogStatPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = tint,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
