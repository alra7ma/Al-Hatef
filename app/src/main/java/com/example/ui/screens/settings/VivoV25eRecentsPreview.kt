package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.system.FloatingPreviewData
import com.example.data.model.CallFilter
import com.example.data.model.SwipeAction
import com.example.data.model.formatLastNameFirst
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.FavoriteGold
import com.example.util.ArabicPhoneUtils

private data class SampleRecentsItem(
    val id: Long,
    val dayLabel: String,
    val name: String?,
    val number: String,
    val direction: CallDirection,
    val durationSec: Long,
    val exactTime: String,
    val relativeTime: String,
    val simSlot: Int,
    val isPinned: Boolean = false,
    val isStarred: Boolean = false,
    val isSaved: Boolean = true,
    val note: String = "",
    val avatarColor: Color,
    val dayBucket: Int,
)

private val SAMPLE_RECENTS = listOf(
    SampleRecentsItem(1L, "اليوم", "أحمد محمد قطب", "01022360003", CallDirection.MISSED, 0L, "09:38 ص", "منذ 3 د", 1, isPinned = true, isStarred = true, note = "متابعة طلب الألوميتال", avatarColor = Color(0xFFE07A5F), dayBucket = 0),
    SampleRecentsItem(2L, "اليوم", "أحمد محمد قطب", "01022360003", CallDirection.MISSED, 0L, "09:21 ص", "منذ 20 د", 1, isPinned = true, isStarred = true, avatarColor = Color(0xFFE07A5F), dayBucket = 0),
    SampleRecentsItem(3L, "اليوم", "سارة محمود علي", "01122334455", CallDirection.INCOMING, 185L, "08:54 ص", "منذ 47 د", 2, avatarColor = Color(0xFF00897B), dayBucket = 0),
    SampleRecentsItem(4L, "اليوم", null, "01255667788", CallDirection.OUTGOING, 42L, "08:12 ص", "منذ ساعة", 1, isSaved = false, avatarColor = Color(0xFF3949AB), dayBucket = 0),
    SampleRecentsItem(5L, "أمس", "أحمد محمد قطب", "01022360003", CallDirection.OUTGOING, 250L, "07:45 م", "أمس", 1, avatarColor = Color(0xFFE07A5F), dayBucket = 1),
    SampleRecentsItem(6L, "أمس", "محمد حسن إبراهيم", "01544332211", CallDirection.INCOMING, 96L, "04:15 م", "أمس", 2, avatarColor = Color(0xFFFB8C00), dayBucket = 1),
    SampleRecentsItem(7L, "أمس", null, "01099887766", CallDirection.BLOCKED, 0L, "01:10 م", "أمس", 1, isSaved = false, avatarColor = Color(0xFF546E7A), dayBucket = 1),
)

private val PREVIEW_FILTERS = listOf(
    CallFilter.ALL,
    CallFilter.MISSED,
    CallFilter.INCOMING,
    CallFilter.OUTGOING,
    CallFilter.UNSAVED,
    CallFilter.PINNED,
    CallFilter.BLOCKED,
)

@Composable
internal fun VivoV25eRecentsPreview(
    settings: AppSettings,
    scale: Float = 1f,
    interactive: Boolean = true,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier,
) {
    VivoV25ePhoneShell(
        scale = scale,
        showLabel = showLabel,
        labelText = "معاينة السجل • Vivo V25e (20:9)",
        modifier = modifier,
    ) {
        VivoRecentsViewportContent(
            settings = settings,
            interactive = interactive,
        )
    }
}

@Composable
private fun VivoRecentsViewportContent(
    settings: AppSettings,
    interactive: Boolean,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val realLogs by FloatingPreviewData.callLogs.collectAsState()
    val previewSource = remember(realLogs) {
        if (realLogs.isEmpty()) SAMPLE_RECENTS
        else {
            val palette = listOf(Color(0xFFE07A5F), Color(0xFF00897B), Color(0xFF3949AB), Color(0xFFFB8C00), Color(0xFF546E7A))
            realLogs.take(10).mapIndexed { idx, log ->
                val dayLbl = ArabicPhoneUtils.formatDayHeader(log.timestamp)
                val bucket = if (dayLbl == "اليوم") 0 else if (dayLbl == "أمس") 1 else 2
                SampleRecentsItem(
                    id = log.id.takeIf { it != 0L } ?: (idx + 1).toLong(),
                    dayLabel = dayLbl,
                    name = log.cachedName?.takeIf { it.isNotBlank() },
                    number = log.number,
                    direction = log.direction,
                    durationSec = log.durationSec,
                    exactTime = ArabicPhoneUtils.formatExactTime(log.timestamp),
                    relativeTime = ArabicPhoneUtils.formatRelativeTime(log.timestamp),
                    simSlot = log.simSlot,
                    isPinned = log.isPinned,
                    isStarred = log.isStarred,
                    isSaved = log.isSaved,
                    note = log.note,
                    avatarColor = palette[idx % palette.size],
                    dayBucket = bucket,
                )
            }
        }
    }
    var activeFilter by remember { mutableStateOf(CallFilter.ALL) }
    var miniPadExpanded by remember(settings.recentsKeepKeypadOpen) { mutableStateOf(settings.recentsKeepKeypadOpen) }
    var miniPadInput by remember { mutableStateOf("") }

    val grouped = remember(previewSource, activeFilter, settings.groupCallLog, settings.groupCallsByPerson) {
        val filtered = previewSource.filter { item ->
            when (activeFilter) {
                CallFilter.ALL -> true
                CallFilter.MISSED -> item.direction == CallDirection.MISSED
                CallFilter.INCOMING -> item.direction == CallDirection.INCOMING
                CallFilter.OUTGOING -> item.direction == CallDirection.OUTGOING
                CallFilter.UNSAVED -> !item.isSaved
                CallFilter.PINNED -> item.isPinned
                CallFilter.BLOCKED -> item.direction == CallDirection.BLOCKED || item.direction == CallDirection.REJECTED
                else -> true
            }
        }
        val merged: List<Pair<SampleRecentsItem, Int>> = if (!settings.groupCallLog && !settings.groupCallsByPerson) {
            filtered.map { it to 1 }
        } else {
            val map = LinkedHashMap<String, Pair<SampleRecentsItem, Int>>()
            for (item in filtered) {
                val key = if (settings.groupCallsByPerson) item.number else "${item.dayBucket}_${item.number}_${item.direction.ordinal}"
                val prev = map[key]
                map[key] = if (prev == null) item to 1 else prev.first to (prev.second + 1)
            }
            map.values.toList()
        }
        val byDay = LinkedHashMap<String, MutableList<Pair<SampleRecentsItem, Int>>>()
        for (pair in merged) {
            val header = if (activeFilter != CallFilter.PINNED && pair.first.isPinned) "المثبتة" else pair.first.dayLabel
            byDay.getOrPut(header) { mutableListOf() }.add(pair)
        }
        byDay
    }

    val totalCount = grouped.values.sumOf { it.size }
    val swipeRightActive = settings.swipeRightAction != SwipeAction.NONE && (settings.swipeRightAction != SwipeAction.CALL || settings.swipeCallBackEnabled)
    val swipeLeftActive = settings.swipeLeftAction != SwipeAction.NONE && (settings.swipeLeftAction != SwipeAction.CALL || settings.swipeCallBackEnabled)

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        VivoV25eStatusBar(isDark = isDark)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                // Header mirroring real RecentsScreen
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("سجل المكالمات", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                        Text("$totalCount مكالمة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(34.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                        }
                        Box(Modifier.size(34.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                // Pill search bar replica
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text("ابحث في السجل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Interactive filter chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(PREVIEW_FILTERS) { f ->
                        val sel = activeFilter == f
                        FilterChip(
                            selected = sel,
                            onClick = { if (interactive) activeFilter = f },
                            label = { Text(f.labelAr, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                            shape = RoundedCornerShape(50),
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }

                // Subtle live swipe indicator strip
                if (swipeRightActive || swipeLeftActive) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Swipe, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            val parts = buildList {
                                if (swipeRightActive) add("يمين: ${settings.swipeRightAction.labelAr}")
                                if (swipeLeftActive) add("يسار: ${settings.swipeLeftAction.labelAr}")
                            }
                            Text(parts.joinToString("  •  "), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Grouped call log rows
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    grouped.forEach { (dayLabel, itemsOfDay) ->
                        item(key = "hdr_$dayLabel") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(dayLabel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text("${itemsOfDay.size} مكالمة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        items(itemsOfDay, key = { "rec_${it.first.id}" }) { (item, count) ->
                            PreviewCallLogCard(item = item, count = count, settings = settings)
                        }
                    }
                }

                // Docked expandable mini keypad replica when enabled
                if (settings.recentsKeepKeypadOpen) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (miniPadExpanded) "إخفاء لوحة الأرقام ▼" else "إظهار لوحة الأرقام ▲",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable(enabled = interactive) { miniPadExpanded = !miniPadExpanded }.padding(4.dp),
                                )
                                if (miniPadInput.isNotBlank()) {
                                    Text(miniPadInput, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Icon(Icons.Default.Call, contentDescription = null, tint = CallIncomingGreen, modifier = Modifier.size(18.dp))
                            }
                            if (miniPadExpanded) {
                                listOf("123", "456", "789", "*0#").forEach { rowStr ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        rowStr.forEach { d ->
                                            Surface(
                                                onClick = { if (interactive && miniPadInput.length < 12) miniPadInput += d },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                modifier = Modifier.weight(1f).height(34.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(d.toString(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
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

            // Floating Dialpad FAB replica
            if (settings.recentsShowKeypadFab && !settings.recentsKeepKeypadOpen) {
                FloatingActionButton(
                    onClick = {},
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp).size(48.dp),
                ) {
                    Icon(Icons.Default.Dialpad, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
        }

        VivoV25eBottomNavBar(selectedTabIndex = 1, isDark = isDark)
    }
}

@Composable
private fun PreviewCallLogCard(
    item: SampleRecentsItem,
    count: Int,
    settings: AppSettings,
) {
    val cardCorner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
    val rowVert = if (settings.compactDensity) (settings.listRowPaddingDp - 3).coerceAtLeast(5).dp else settings.listRowPaddingDp.coerceIn(6, 22).dp
    val avatarDp = settings.avatarSizeDp.coerceIn(32, 64).dp
    val rawName = item.name?.let { if (settings.recentsLastNameFirst) formatLastNameFirst(it) else it }
    val countSuffix = if (settings.recentsShowCallCount && count > 1) " ($count)" else ""
    val carrierHint = remember(item.number, settings.recentsShowCarrierName) {
        if (settings.recentsShowCarrierName) ArabicPhoneUtils.detectCarrierHint(item.number) else ""
    }
    val (dirIcon, dirTint) = when (item.direction) {
        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived to CallIncomingGreen
        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade to CallOutgoingBlue
        CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed to CallMissedRed
        CallDirection.REJECTED, CallDirection.BLOCKED -> Icons.Default.Block to CallBlockedAmber
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = rowVert),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (settings.showAvatars) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier.size(avatarDp).clip(CircleShape).background(item.avatarColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (rawName ?: item.number).take(1),
                            fontSize = (avatarDp.value * 0.36f).coerceIn(12f, 22f).sp,
                            fontWeight = FontWeight.Bold,
                            color = item.avatarColor,
                        )
                    }
                    if (item.isStarred) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = FavoriteGold,
                            modifier = Modifier.align(Alignment.BottomEnd).size(13.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (item.isPinned) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                    }
                    Text(
                        text = (rawName ?: item.number) + countSuffix,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (settings.recentsLighterNames) FontWeight.Normal else FontWeight.SemiBold,
                        ),
                        color = if (item.direction == CallDirection.MISSED) CallMissedRed else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(dirIcon, contentDescription = null, tint = dirTint, modifier = Modifier.size(14.dp))
                    if (settings.showNumbersInList && item.name != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(item.number, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Text(item.relativeTime, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    if (carrierHint.isNotBlank()) {
                        Text("• $carrierHint", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                    }
                }
                if (settings.recentsShowDuration || (settings.recentsShowSimBadge && item.simSlot in 1..2)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (settings.recentsShowDuration && item.durationSec > 0L) {
                            Text(ArabicPhoneUtils.formatDuration(item.durationSec), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        if (settings.recentsShowSimBadge && item.simSlot in 1..2) {
                            val simColor = simColorFor(if (item.simSlot == 1) settings.sim1ColorHex else settings.sim2ColorHex, item.simSlot)
                            val simIcon = simIconFor(if (item.simSlot == 1) settings.sim1IconName else settings.sim2IconName)
                            Surface(shape = RoundedCornerShape(6.dp), color = simColor.copy(alpha = 0.16f)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(simIcon, contentDescription = null, tint = simColor, modifier = Modifier.size(10.dp))
                                    Text(
                                        text = item.simSlot.toString(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = simColor,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                if (item.note.isNotBlank()) {
                    Text(item.note, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val timeText = if (settings.recentsShowTimeForOlder && item.dayBucket > 0) "${item.dayLabel} ${item.exactTime}" else item.exactTime
                Text(timeText, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                if (settings.recentsTapAction == "CALL") {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                } else {
                    Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
internal fun VivoV25eRecentsFloatingPreviewHost(
    settings: AppSettings,
    visible: Boolean,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    initialScale: Float = VIVO_DEFAULT_IN_APP_SCALE,
    initialOffsetYDp: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    VivoV25eDraggablePreviewHost(
        visible = visible,
        onDismiss = onDismiss,
        onRestore = onRestore,
        modifier = modifier,
        restoreLabel = "معاينة السجل",
        onToggleSystemFloating = null,
        initialScale = initialScale,
        initialOffsetYDp = initialOffsetYDp,
    ) { scale ->
        VivoV25eRecentsPreview(
            settings = settings,
            scale = scale,
            interactive = true,
            showLabel = false,
        )
    }
}
