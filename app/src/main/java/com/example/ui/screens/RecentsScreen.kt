package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Calendar
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.data.model.SwipeAction
import com.example.data.model.visibleRecentsFilters
import com.example.ui.components.AppScreenHeader
import com.example.ui.components.AppSearchPill
import com.example.ui.components.appFilterChipColors
import com.example.ui.components.ContactAvatar
import com.example.ui.components.DefaultDialerPromptBanner
import com.example.ui.components.EmptyCallsIllustration
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.PermissionRequestBanner
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.SimOneColor
import com.example.ui.theme.SimTwoColor
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ArabicPhoneUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentsScreen(
    logs: List<CallLogEntry>,
    topContacts: List<Pair<String, Pair<Int, Long>>> = emptyList(),
    contacts: List<ContactEntry> = emptyList(),
    hasPermission: Boolean,
    isDefaultDialer: Boolean = true,
    onRequestDialerRole: () -> Unit = {},
    filter: CallFilter,
    query: String,
    settings: AppSettings,
    onRequestPermission: () -> Unit,
    onFilterChange: (CallFilter) -> Unit,
    onQueryChange: (String) -> Unit,
    onCall: (String, Int) -> Unit,
    onWhatsApp: (String) -> Unit,
    onSms: (String) -> Unit,
    onCopy: (String) -> Unit,
    onBlock: (String) -> Unit,
    onTogglePin: (CallLogEntry) -> Unit,
    onToggleStar: (CallLogEntry) -> Unit,
    onMarkCallbackDone: (CallLogEntry, Boolean) -> Unit,
    onDeleteLog: (CallLogEntry) -> Unit,
    onAddNote: (String, String) -> Unit,
    onAddReminder: (String, String, String, Long) -> Unit,
    onClearAll: () -> Unit,
    onExportCsv: () -> Unit,
    onMarkAllMissedDone: () -> Unit = {},
    onOpenKeypad: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    var detailLog by remember { mutableStateOf<CallLogEntry?>(null) }
    var noteText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var pendingDeleteLog by remember { mutableStateOf<CallLogEntry?>(null) }
    var miniPadExpanded by remember(settings.recentsKeepKeypadOpen) { mutableStateOf(settings.recentsKeepKeypadOpen) }
    var miniPadInput by remember { mutableStateOf("") }

    val effectiveQuery = if (settings.recentsShowSearchBar) query else ""
    val hasQuery = effectiveQuery.isNotBlank()
    LaunchedEffect(settings.recentsShowSearchBar) { if (!settings.recentsShowSearchBar && query.isNotEmpty()) onQueryChange("") }
    val visibleFilters = remember(settings.recentsHiddenFiltersCsv) { settings.visibleRecentsFilters() }
    val effectiveFilter = if (filter in visibleFilters) filter else CallFilter.ALL
    LaunchedEffect(filter, visibleFilters) { if (filter !in visibleFilters) onFilterChange(CallFilter.ALL) }
    val groupedByDay by produceState(
        initialValue = emptyMap<String, List<CallLogEntry>>(),
        logs, effectiveFilter, effectiveQuery, settings.homeCountryCode, settings.groupCallLog, settings.groupCallsByPerson,
    ) {
        value = withContext(Dispatchers.Default) {
            val cal = Calendar.getInstance()
            val dayLabelCache = HashMap<Int, String>(128)
            fun dayBucketFor(ts: Long): Int {
                cal.timeInMillis = ts
                return cal.get(Calendar.YEAR) * 400 + cal.get(Calendar.DAY_OF_YEAR)
            }
            fun dayLabelFor(ts: Long): String {
                val bucket = dayBucketFor(ts)
                return dayLabelCache.getOrPut(bucket) { ArabicPhoneUtils.formatDayHeader(ts) }
            }

            val base = ArrayList<CallLogEntry>(minOf(logs.size, 1024))
            val pinned = ArrayList<CallLogEntry>()
            val intlCache = HashMap<String, Boolean>(512)
            var isSortedDesc = true
            var prevTs = Long.MAX_VALUE
            var prevPinnedTs = Long.MAX_VALUE
            for (i in logs.indices) {
                if ((i and 2047) == 0) coroutineContext.ensureActive()
                val log = logs[i]
                val matchFilter = when (effectiveFilter) {
                    CallFilter.ALL -> true
                    CallFilter.MISSED -> log.direction == CallDirection.MISSED
                    CallFilter.INCOMING -> log.direction == CallDirection.INCOMING
                    CallFilter.OUTGOING -> log.direction == CallDirection.OUTGOING
                    CallFilter.UNSAVED -> !log.isSaved
                    CallFilter.BLOCKED -> log.direction == CallDirection.BLOCKED || log.direction == CallDirection.REJECTED
                    CallFilter.INTERNATIONAL -> intlCache[log.number]
                        ?: ArabicPhoneUtils.isInternationalNumber(log.number, settings.homeCountryCode).also {
                            if (intlCache.size < 4096) intlCache[log.number] = it
                        }
                    CallFilter.PINNED -> log.isPinned
                    CallFilter.STARRED -> log.isStarred
                }
                if (!matchFilter) continue
                if (hasQuery && !ArabicPhoneUtils.matchesQuery(effectiveQuery, log.cachedName.orEmpty(), log.number, log.note)) continue
                if (log.isPinned) {
                    if (log.timestamp > prevPinnedTs) isSortedDesc = false
                    prevPinnedTs = log.timestamp
                    pinned.add(log)
                } else {
                    if (log.timestamp > prevTs) isSortedDesc = false
                    prevTs = log.timestamp
                    base.add(log)
                }
            }
            val ordered = if (isSortedDesc) {
                if (pinned.isEmpty()) base else ArrayList<CallLogEntry>(pinned.size + base.size).apply {
                    addAll(pinned)
                    addAll(base)
                }
            } else {
                pinned.sortByDescending { it.timestamp }
                base.sortByDescending { it.timestamp }
                ArrayList<CallLogEntry>(pinned.size + base.size).apply {
                    addAll(pinned)
                    addAll(base)
                }
            }
            val finalEntries = if (!settings.groupCallLog && !settings.groupCallsByPerson) {
                ordered
            } else {
                val groupedMap = LinkedHashMap<String, CallLogEntry>(minOf(ordered.size, 2048))
                val counts = HashMap<String, Int>(minOf(ordered.size, 2048))
                val suffixCache = HashMap<String, String>(512)
                for (i in ordered.indices) {
                    if ((i and 2047) == 0) coroutineContext.ensureActive()
                    val entry = ordered[i]
                    val bucket = dayBucketFor(entry.timestamp)
                    val suffix = suffixCache[entry.number] ?: ArabicPhoneUtils.digitsOnly(entry.number).takeLast(9).also {
                        if (suffixCache.size < 4096) suffixCache[entry.number] = it
                    }
                    val groupKey = if (settings.groupCallsByPerson) suffix else "${bucket}_${suffix}_${entry.direction.ordinal}"
                    val prev = counts[groupKey] ?: 0
                    counts[groupKey] = prev + 1
                    if (prev == 0) groupedMap[groupKey] = entry
                }
                groupedMap.entries.map { (key, entry) ->
                    val c = counts[key] ?: 1
                    if (c > 1) entry.copy(count = c) else entry
                }
            }
            val byDay = LinkedHashMap<String, MutableList<CallLogEntry>>()
            for (i in finalEntries.indices) {
                if ((i and 2047) == 0) coroutineContext.ensureActive()
                val entry = finalEntries[i]
                val label = if (effectiveFilter != CallFilter.PINNED && entry.isPinned) "المثبتة" else dayLabelFor(entry.timestamp)
                byDay.getOrPut(label) { mutableListOf() }.add(entry)
            }
            byDay
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        AppScreenHeader(
            title = "سجل المكالمات",
            subtitle = if (settings.recentsShowCountHeader) "${logs.size} مكالمة" else null,
        ) {
            IconButton(onClick = onExportCsv) { Icon(Icons.Default.FileDownload, contentDescription = "تصدير CSV") }
            if (logs.isNotEmpty()) IconButton(onClick = { showClearConfirm = true }) { Icon(Icons.Default.Delete, contentDescription = "مسح السجل", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("recents_open_settings")) { Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        if (!isDefaultDialer) {
            DefaultDialerPromptBanner(
                onSetDefault = onRequestDialerRole,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }

        if (!hasPermission) {
            PermissionRequestBanner(
                title = "عرض سجل المكالمات الحقيقي",
                description = "امنح صلاحية قراءة سجل المكالمات لعرض المكالمات الواردة والفائتة والإحصائيات",
                buttonLabel = "تفعيل",
                onGrant = onRequestPermission,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }

        if (settings.recentsShowSearchBar) {
            AppSearchPill(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = "ابحث في السجل",
                showLeadingIcon = settings.recentsShowSearchIcon,
                showPlaceholder = settings.recentsShowSearchHint,
                showClearButton = settings.recentsShowSearchClear,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        if (topContacts.isNotEmpty() && effectiveQuery.isBlank()) {
            MostContactedStrip(topContacts, contacts, logs, settings.defaultSim, onCall, Modifier.padding(top = 4.dp, bottom = 2.dp))
        }

        // Filter Chips
        val recentsChipColors = appFilterChipColors()
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            items(visibleFilters, key = { it.name }) { f ->
                val selected = effectiveFilter == f
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(f) },
                    label = { Text(f.labelAr, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = recentsChipColors,
                )
            }
        }

        if (groupedByDay.isEmpty()) {
            EmptyCallsIllustration(
                title = if (!hasPermission) "بانتظار صلاحية السجل" else "لا توجد مكالمات مطابقة",
                subtitle = if (!hasPermission) "بعد منح الصلاحية ستظهر مكالماتك هنا منظمة حسب اليوم والنوع."
                else "جرّب تغيير الفلتر أو البحث بكلمة أخرى.",
                actionLabel = if (!hasPermission) "منح الصلاحية" else null,
                onAction = if (!hasPermission) onRequestPermission else null,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                groupedByDay.forEach { (dayLabel, itemsOfDay) ->
                    item(key = "hdr_$dayLabel") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(dayLabel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${itemsOfDay.size} مكالمة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(itemsOfDay, key = { "log_${it.id}" }) { log ->
                        SwipeableCallLogRow(
                            log = log,
                            settings = settings,
                            onAction = { action ->
                                when (action) {
                                    SwipeAction.CALL -> onCall(log.number, log.simSlot)
                                    SwipeAction.SMS -> onSms(log.number)
                                    SwipeAction.WHATSAPP -> onWhatsApp(log.number)
                                    SwipeAction.COPY -> onCopy(log.number)
                                    SwipeAction.BLOCK -> onBlock(log.number)
                                    SwipeAction.NONE -> Unit
                                }
                            },
                            onClick = { if (settings.recentsTapAction == "CALL") onCall(log.number, log.simSlot) else detailLog = log },
                            onAvatarClick = { detailLog = log },
                            onCallClick = { if (settings.recentsTapAction == "CALL") detailLog = log else onCall(log.number, log.simSlot) },
                        )
                    }
                }
            }
        }
        if (settings.recentsKeepKeypadOpen) {
            RecentsMiniKeypad(
                input = miniPadInput,
                expanded = miniPadExpanded,
                vibrateEnabled = settings.keypadForceVibrate || settings.keypadVibrate,
                vibrateStrength = settings.keypadVibrationStrength,
                forceVibrate = settings.keypadForceVibrate,
                onToggleExpanded = { miniPadExpanded = !miniPadExpanded },
                onDigit = { miniPadInput += it },
                onBackspace = { miniPadInput = miniPadInput.dropLast(1) },
                onCall = {
                    val target = miniPadInput.ifBlank { settings.lastCallNumber }
                    if (target.isNotBlank()) onCall(target, settings.defaultSim)
                },
            )
        }
    }
    if (settings.recentsShowKeypadFab && !settings.recentsKeepKeypadOpen) {
        androidx.compose.material3.FloatingActionButton(
            onClick = onOpenKeypad,
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
        ) {
            Icon(
                androidx.compose.material.icons.Icons.Default.Dialpad,
                contentDescription = "فتح لوحة الأرقام",
            )
        }
    }
    }

    detailLog?.let { log ->
        val liveLog = logs.firstOrNull { it.id == log.id } ?: log
        CallLogDetailSheet(
            log = liveLog,
            allLogs = logs,
            noteText = noteText,
            onNoteTextChange = { noteText = it },
            onDismiss = { detailLog = null },
            onCall = onCall,
            onWhatsApp = onWhatsApp,
            onSms = onSms,
            onCopy = onCopy,
            onTogglePin = onTogglePin,
            onToggleStar = onToggleStar,
            onMarkCallbackDone = onMarkCallbackDone,
            onAddNote = onAddNote,
            onAddReminder = onAddReminder,
            onBlock = onBlock,
            onDeleteLog = { target ->
                if (settings.confirmSwipeDelete) pendingDeleteLog = target else onDeleteLog(target)
            },
        )
    }

    pendingDeleteLog?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLog = null },
            title = { Text("تأكيد الحذف") },
            text = { Text("هل تريد حذف هذا السجل (${target.cachedName ?: target.number})؟") },
            confirmButton = {
                Button(onClick = { onDeleteLog(target); pendingDeleteLog = null }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteLog = null }) { Text("إلغاء") }
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("مسح سجل المكالمات") },
            text = { Text("هل أنت متأكد من مسح جميع مكالمات السجل؟") },
            confirmButton = {
                Button(onClick = { onClearAll(); showClearConfirm = false }) { Text("نعم، مسح الكل") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("إلغاء") }
            },
        )
    }
}

@Composable
private fun RecentsMiniKeypad(
    input: String,
    expanded: Boolean,
    vibrateEnabled: Boolean,
    vibrateStrength: Int,
    forceVibrate: Boolean,
    onToggleExpanded: () -> Unit,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onCall: () -> Unit,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Surface(
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onToggleExpanded) {
                    Text(if (expanded) "إخفاء لوحة الأرقام ▼" else "إظهار لوحة الأرقام ▲")
                }
                if (input.isNotBlank()) {
                    LtrPhoneText(input, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onBackspace) { Icon(Icons.Default.Close, contentDescription = "حذف") }
                }
                IconButton(onClick = onCall) { Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen) }
            }
            if (expanded) {
                listOf("123", "456", "789", "*0#").forEach { rowStr ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowStr.forEach { d ->
                            Surface(
                                onClick = {
                                    if (vibrateEnabled) {
                                        com.example.util.SystemSettingsHelper.vibrateWithStrength(ctx, vibrateStrength, forceVibrate)
                                    }
                                    onDigit(d)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(d.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
