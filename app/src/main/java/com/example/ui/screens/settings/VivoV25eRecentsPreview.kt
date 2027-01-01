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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.SwipeAction
import com.example.data.model.visibleRecentsFilters
import com.example.system.FloatingPreviewData
import com.example.ui.theme.CallIncomingGreen
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay

internal data class SampleRecentsItem(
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
    val photoUri: String? = null,
)

private val PREVIEW_FILTERS = listOf(
    CallFilter.ALL,
    CallFilter.MISSED,
    CallFilter.INCOMING,
    CallFilter.OUTGOING,
    CallFilter.UNSAVED,
    CallFilter.PINNED,
    CallFilter.STARRED,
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
        VivoRecentsViewportContent(settings = settings, interactive = interactive)
    }
}

@Composable
internal fun VivoRecentsViewportContent(
    settings: AppSettings,
    interactive: Boolean,
    extraSessionLogs: List<CallLogEntry> = emptyList(),
    onSelectTab: ((Int) -> Unit)? = null,
    onStartCall: ((name: String?, number: String) -> Unit)? = null,
    onSimulateIncoming: ((name: String?, number: String?) -> Unit)? = null,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val clipboard = LocalClipboardManager.current
    val realLogs by FloatingPreviewData.callLogs.collectAsStateWithLifecycle()
    val combinedLogs = remember(extraSessionLogs, realLogs) {
        if (extraSessionLogs.isEmpty()) realLogs else (extraSessionLogs + realLogs).take(FloatingPreviewData.MAX_PREVIEW_ITEMS)
    }
    val previewSource = remember(combinedLogs) {
        val palette = listOf(Color(0xFFE07A5F), Color(0xFF00897B), Color(0xFF3949AB), Color(0xFFFB8C00), Color(0xFF546E7A))
        combinedLogs.mapIndexed { idx, log ->
            val dayLbl = ArabicPhoneUtils.formatDayHeader(log.timestamp)
            val bucket = if (dayLbl == "اليوم") 0 else if (dayLbl == "أمس") 1 else 2
            SampleRecentsItem(
                id = log.id,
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
                photoUri = log.photoUri,
            )
        }
    }
    var activeFilter by remember { mutableStateOf(CallFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDetail by remember { mutableStateOf<SampleRecentsItem?>(null) }
    var miniPadExpanded by remember(settings.recentsKeepKeypadOpen) { mutableStateOf(settings.recentsKeepKeypadOpen) }
    var miniPadInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1800L)
            feedback = null
        }
    }

    val grouped = remember(previewSource, activeFilter, searchQuery, settings.groupCallLog, settings.groupCallsByPerson) {
        val q = searchQuery.trim()
        val filtered = previewSource.filter { item ->
            val matchesQuery = q.isEmpty() || ArabicPhoneUtils.matchesQuery(q, item.name.orEmpty(), item.number, item.note)
            val matchesFilter = when (activeFilter) {
                CallFilter.ALL -> true
                CallFilter.MISSED -> item.direction == CallDirection.MISSED
                CallFilter.INCOMING -> item.direction == CallDirection.INCOMING
                CallFilter.OUTGOING -> item.direction == CallDirection.OUTGOING
                CallFilter.UNSAVED -> !item.isSaved
                CallFilter.PINNED -> item.isPinned
                CallFilter.STARRED -> item.isStarred
                CallFilter.BLOCKED -> item.direction == CallDirection.BLOCKED || item.direction == CallDirection.REJECTED
                else -> true
            }
            matchesQuery && matchesFilter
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

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        VivoV25eStatusBar(isDark = isDark)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("سجل المكالمات", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                        if (settings.recentsShowCountHeader) Text("$totalCount مكالمة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (onSimulateIncoming != null) {
                        Surface(
                            onClick = { if (interactive) onSimulateIncoming(null, null) },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.CallReceived, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                Text("واردة", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                LaunchedEffect(settings.recentsShowSearchBar) { if (!settings.recentsShowSearchBar) searchQuery = "" }
                if (settings.recentsShowSearchBar) Surface(
                    shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (settings.recentsShowSearchIcon) Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (settings.recentsShowSearchHint && searchQuery.isEmpty()) Text("ابحث في السجل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            BasicTextField(value = searchQuery, onValueChange = { if (interactive) searchQuery = it }, singleLine = true, enabled = interactive, textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp), cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth())
                        }
                        if (settings.recentsShowSearchClear && searchQuery.isNotEmpty()) Icon(Icons.Default.Close, contentDescription = "مسح البحث", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp).clickable { searchQuery = "" })
                    }
                }

                val visibleFilters = remember(settings.recentsHiddenFiltersCsv) {
                    val allowed = settings.visibleRecentsFilters().toSet()
                    PREVIEW_FILTERS.filter { it in allowed }
                }
                LaunchedEffect(visibleFilters) { if (activeFilter !in visibleFilters) activeFilter = CallFilter.ALL }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(visibleFilters, key = { it.name }) { f ->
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

                if (previewSource.isEmpty()) {
                    PreviewEmptyStateCard(
                        icon = Icons.Default.History,
                        title = "لا توجد مكالمات في سجلك حالياً",
                        subtitle = "عندما تتوفر مكالمات على هاتفك أو تجري/تستقبل مكالمة داخل المعاينة ستظهر هنا فوراً.",
                        primaryActionLabel = if (onSimulateIncoming != null) "تجربة مكالمة واردة" else null,
                        onPrimaryAction = onSimulateIncoming?.let { cb -> { cb(null, null) } },
                        secondaryActionLabel = if (onSelectTab != null) "فتح لوحة الأرقام" else null,
                        onSecondaryAction = onSelectTab?.let { cb -> { cb(2) } },
                        modifier = Modifier.weight(1f),
                    )
                } else if (grouped.isEmpty()) {
                    PreviewEmptyStateCard(
                        icon = Icons.Default.Search,
                        title = "لا توجد نتائج مطابقة",
                        subtitle = "جرّب تغيير الفلتر أو مسح نص البحث.",
                        primaryActionLabel = "عرض الكل",
                        onPrimaryAction = { activeFilter = CallFilter.ALL; searchQuery = "" },
                        modifier = Modifier.weight(1f),
                    )
                } else {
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
                            itemsIndexed(itemsOfDay, key = { idx, pair -> "rec_${dayLabel}_${idx}_${pair.first.id}" }) { _, (item, count) ->
                                PreviewCallLogCard(
                                    item = item,
                                    count = count,
                                    settings = settings,
                                    interactive = interactive,
                                    onCardClick = {
                                        if (settings.recentsTapAction == "CALL") {
                                            onStartCall?.invoke(item.name, item.number)
                                                ?: run { feedback = "اتصال بـ ${item.name ?: item.number}" }
                                        } else {
                                            selectedDetail = item
                                        }
                                    },
                                    onAvatarClick = { selectedDetail = item },
                                    onCallClick = {
                                        if (settings.recentsTapAction == "CALL") selectedDetail = item
                                        else onStartCall?.invoke(item.name, item.number)
                                            ?: run { feedback = "اتصال بـ ${item.name ?: item.number}" }
                                    },
                                    onSwipeAction = { action ->
                                        when (action) {
                                            SwipeAction.CALL -> onStartCall?.invoke(item.name, item.number)
                                                ?: run { feedback = "اتصال بـ ${item.name ?: item.number}" }
                                            SwipeAction.COPY -> {
                                                clipboard.setText(AnnotatedString(item.number))
                                                feedback = "تم نسخ ${item.number}"
                                            }
                                            else -> feedback = "${action.labelAr}: ${item.name ?: item.number}"
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                if (settings.recentsKeepKeypadOpen || (interactive && miniPadExpanded)) {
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
                                    modifier = Modifier.minimumInteractiveComponentSize().clickable(enabled = interactive) { miniPadExpanded = !miniPadExpanded }.padding(4.dp),
                                )
                                if (miniPadInput.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(ArabicPhoneUtils.formatLtr(miniPadInput), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Icon(
                                            Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "حذف",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp).clickable { miniPadInput = miniPadInput.dropLast(1) },
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = interactive) {
                                            val num = miniPadInput.ifBlank { previewSource.firstOrNull()?.number.orEmpty() }
                                            if (num.isNotBlank()) {
                                                onStartCall?.invoke(null, num) ?: run { feedback = "اتصال بـ $num" }
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen, modifier = Modifier.size(19.dp))
                                }
                            }
                            if (miniPadExpanded) {
                                listOf("123", "456", "789", "*0#").forEach { rowStr ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        rowStr.forEach { d ->
                                            Surface(
                                                onClick = { if (interactive && miniPadInput.length < 15) miniPadInput += d },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                modifier = Modifier.weight(1f).height(42.dp),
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

            if (settings.recentsShowKeypadFab && !settings.recentsKeepKeypadOpen) {
                FloatingActionButton(
                    onClick = { if (interactive) miniPadExpanded = !miniPadExpanded },
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp).size(48.dp),
                ) {
                    Icon(Icons.Default.Dialpad, contentDescription = "إظهار لوحة الأرقام", modifier = Modifier.size(22.dp))
                }
            }

            val detail = selectedDetail
            if (detail != null) {
                PreviewCallLogDetailOverlay(
                    detail = detail,
                    onDismiss = { selectedDetail = null },
                    onCall = { selectedDetail = null; onStartCall?.invoke(detail.name, detail.number) ?: run { feedback = "اتصال بـ ${detail.name ?: detail.number}" } },
                    onSimulateIncoming = onSimulateIncoming?.let { cb -> { selectedDetail = null; cb(detail.name, detail.number) } },
                    onCopy = { clipboard.setText(AnnotatedString(detail.number)); selectedDetail = null; feedback = "تم نسخ ${detail.number}" },
                )
            }

            if (feedback != null) {
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.9f), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)) {
                    Text(feedback.orEmpty(), color = MaterialTheme.colorScheme.inverseOnSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }

        VivoV25eBottomNavBar(selectedTabIndex = 1, isDark = isDark, onSelectTab = onSelectTab)
    }
}
