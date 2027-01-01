package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ToolsDestination
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppIconBadgeShape
import com.example.ui.components.CollapsingHeaderColumn
import com.example.ui.components.AppScreenHeader
import com.example.ui.components.AppSearchPill
import com.example.ui.components.appCardBorder
import com.example.ui.screens.tools.ToolTile
import com.example.ui.screens.tools.buildToolTiles
import com.example.ui.screens.tools.filterToolTiles
import com.example.ui.screens.tools.groupToolsIntoSections
import com.example.ui.screens.tools.loadLastToolDestination
import com.example.ui.screens.tools.loadPinnedToolNames
import com.example.ui.screens.tools.saveLastToolDestination
import com.example.ui.screens.tools.savePinnedToolNames
import com.example.ui.screens.tools.togglePinnedToolSet
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.SalmonPrimary
import com.example.ui.theme.SimTwoColor
import com.example.ui.theme.TagWork

private data class QuickStatPill(
    val label: String,
    val count: Int,
    val tint: Color,
    val dest: ToolsDestination,
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun ToolsHubGrid(
    blockedCount: Int,
    pendingReminders: Int,
    duplicateCount: Int,
    activeRulesCount: Int,
    groupsCount: Int,
    notesCount: Int = 0,
    quickRepliesCount: Int = 0,
    ussdCount: Int = 0,
    announceCallerEnabled: Boolean = false,
    announceRepeatCount: Int = 1,
    announceSpeechRate: Float = 1.0f,
    onOpen: (ToolsDestination) -> Unit,
) {
    val context = LocalContext.current
    var search by rememberSaveable { mutableStateOf("") }
    var pinnedNames by remember { mutableStateOf(loadPinnedToolNames(context)) }
    var lastTool by remember { mutableStateOf(loadLastToolDestination(context)) }

    val tiles = remember(
        pendingReminders,
        duplicateCount,
        activeRulesCount,
        notesCount,
        quickRepliesCount,
        ussdCount,
        announceCallerEnabled,
        announceRepeatCount,
        announceSpeechRate,
    ) {
        buildToolTiles(
            pendingReminders = pendingReminders,
            duplicateCount = duplicateCount,
            activeRulesCount = activeRulesCount,
            notesCount = notesCount,
            quickRepliesCount = quickRepliesCount,
            ussdCount = ussdCount,
            announceCallerEnabled = announceCallerEnabled,
            announceRepeatCount = announceRepeatCount,
            announceSpeechRate = announceSpeechRate,
        )
    }

    val filtered = remember(search, tiles) { filterToolTiles(tiles, search) }
    val sections = remember(filtered, pinnedNames) { groupToolsIntoSections(filtered, pinnedNames) }
    val lastTile = remember(lastTool, tiles) { tiles.firstOrNull { it.dest == lastTool } }

    val statPills = remember(pendingReminders, duplicateCount, notesCount, activeRulesCount) {
        listOf(
            QuickStatPill("متابعات", pendingReminders, TagWork, ToolsDestination.CRM_QUEUE),
            QuickStatPill("مكررات", duplicateCount, SimTwoColor, ToolsDestination.DUPLICATES_CLEANER),
            QuickStatPill("ملاحظات", notesCount, FavoriteGold, ToolsDestination.NOTES_HUB),
            QuickStatPill("قواعد نشطة", activeRulesCount, SalmonPrimary, ToolsDestination.AUTOMATION),
        )
    }

    fun openTool(dest: ToolsDestination) {
        lastTool = dest
        saveLastToolDestination(context, dest)
        onOpen(dest)
    }

    fun togglePin(dest: ToolsDestination) {
        val updated = togglePinnedToolSet(pinnedNames, dest.name)
        pinnedNames = updated
        savePinnedToolNames(context, updated)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
    ) {
        item(key = "tools_scroll_header", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppScreenHeader(title = "الأدوات")
                AppSearchPill(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "ابحث في الأدوات",
                    clearContentDescription = "مسح البحث",
                    modifier = Modifier.testTag("tools_search"),
                )
            }
        }
        if (search.isBlank()) {
                item(key = "stats_strip", span = { GridItemSpan(maxLineSpan) }) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(statPills, key = { it.label }) { pill ->
                            Surface(
                                onClick = { openTool(pill.dest) },
                                shape = RoundedCornerShape(14.dp),
                                color = pill.tint.copy(alpha = 0.12f),
                                border = appCardBorder(alpha = 0.25f),
                                modifier = Modifier.testTag("tools_stat_${pill.dest.name}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = pill.count.toString(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = pill.tint,
                                    )
                                    Text(
                                        text = pill.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                if (lastTile != null) {
                    item(key = "last_tool_banner", span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            onClick = { openTool(lastTile.dest) },
                            shape = AppCardShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = appCardBorder(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth().testTag("tools_last_used_banner"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "متابعة آخر أداة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    )
                                    Text(
                                        lastTile.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        lastTool = null
                                        saveLastToolDestination(context, null)
                                    },
                                    modifier = Modifier.testTag("tools_clear_last_used"),
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "إخفاء آخر أداة",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (sections.isEmpty()) {
                item(key = "empty_search", span = { GridItemSpan(maxLineSpan) }) {
                    Card(
                        shape = AppCardShape,
                        border = appCardBorder(alpha = 0.35f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                            Text("لا توجد أداة مطابقة للبحث", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { search = "" }) {
                                Text("مسح البحث")
                            }
                        }
                    }
                }
            } else {
                sections.forEach { section ->
                    item(key = "hdr_${section.title}", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (section.title == "أدواتك المثبتة") MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${section.tiles.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(section.tiles, key = { it.dest.name }) { tile ->
                        ToolTileCard(
                            tile = tile,
                            isPinned = tile.dest.name in pinnedNames,
                            onClick = { openTool(tile.dest) },
                            onTogglePin = { togglePin(tile.dest) },
                        )
                    }
                }
            }
        }
    }

@Composable
private fun ToolTileCard(
    tile: ToolTile,
    isPinned: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = AppCardShape,
        border = appCardBorder(alpha = if (isPinned) 0.7f else 0.45f),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.testTag("tool_tile_${tile.dest.name}"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Surface(
                        shape = AppIconBadgeShape,
                        color = tile.tint.copy(alpha = 0.14f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(tile.icon, contentDescription = tile.title, tint = tile.tint, modifier = Modifier.size(23.dp))
                        }
                    }
                    if (tile.attentionCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CallBlockedAmber,
                            modifier = Modifier.padding(2.dp),
                        ) {
                            Text(
                                text = tile.attentionCount.coerceAtMost(99).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("tool_pin_${tile.dest.name}"),
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) "إلغاء تثبيت ${tile.title}" else "تثبيت ${tile.title}",
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                tile.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 10.dp),
            )
            Text(
                tile.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 10.dp),
            )
        }
    }
}

@Composable
fun ToolsSubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    BackHandler(onBack = onBack)
    CollapsingHeaderColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        header = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = appCardBorder(alpha = 0.5f),
                    shadowElevation = 0.dp,
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("tools_sub_back"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                trailing?.invoke()
            }
        },
        content = {
            Spacer(Modifier.height(4.dp))
            content()
        },
    )
}

