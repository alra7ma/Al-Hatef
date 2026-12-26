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
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.SwipeAction
import com.example.ui.components.ContactAvatar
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
    hasPermission: Boolean,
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
) {
    var detailLog by remember { mutableStateOf<CallLogEntry?>(null) }
    var noteText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = remember(logs, filter, query, settings.homeCountryCode, settings.groupCallLog) {
        val base = logs.filter { log ->
            val matchFilter = when (filter) {
                CallFilter.ALL -> true
                CallFilter.MISSED -> log.direction == CallDirection.MISSED
                CallFilter.NEEDS_CALLBACK -> log.direction == CallDirection.MISSED && !log.callbackDone
                CallFilter.INCOMING -> log.direction == CallDirection.INCOMING
                CallFilter.OUTGOING -> log.direction == CallDirection.OUTGOING
                CallFilter.UNSAVED -> !log.isSaved
                CallFilter.BLOCKED -> log.direction == CallDirection.BLOCKED || log.direction == CallDirection.REJECTED
                CallFilter.INTERNATIONAL -> ArabicPhoneUtils.isInternationalNumber(log.number, settings.homeCountryCode)
                CallFilter.PINNED -> log.isPinned
                CallFilter.STARRED -> log.isStarred
            }
            val matchQ = ArabicPhoneUtils.matchesQuery(query, log.cachedName.orEmpty(), log.number, log.note)
            matchFilter && matchQ
        }
        val ordered = base.sortedWith(compareByDescending<CallLogEntry> { it.isPinned }.thenByDescending { it.timestamp })
        if (!settings.groupCallLog) ordered else {
            val groupedMap = LinkedHashMap<String, CallLogEntry>(ordered.size)
            val counts = HashMap<String, Int>(ordered.size)
            for (entry in ordered) {
                val dayKey = "${ArabicPhoneUtils.formatDayHeader(entry.timestamp)}_${ArabicPhoneUtils.digitsOnly(entry.number).takeLast(9)}_${entry.direction}"
                val prev = counts[dayKey] ?: 0
                counts[dayKey] = prev + 1
                if (prev == 0) groupedMap[dayKey] = entry
            }
            groupedMap.entries.map { (key, entry) ->
                val c = counts[key] ?: 1
                if (c > 1) entry.copy(count = c) else entry
            }
        }
    }

    val unreturnedMissed = remember(logs) { logs.count { it.direction == CallDirection.MISSED && !it.callbackDone } }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("سجل المكالمات", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                if (unreturnedMissed > 0) {
                    Text(
                        "لديك $unreturnedMissed مكالمة فائتة تحتاج معاودة",
                        style = MaterialTheme.typography.bodySmall,
                        color = CallMissedRed,
                    )
                }
            }
            Row {
                if (unreturnedMissed > 0) {
                    IconButton(onClick = onMarkAllMissedDone) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "تحديد الكل كمقروء", tint = CallIncomingGreen)
                    }
                }
                IconButton(onClick = onExportCsv) {
                    Icon(Icons.Default.FileDownload, contentDescription = "تصدير CSV")
                }
                if (logs.isNotEmpty()) {
                    IconButton(onClick = { showClearConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "مسح السجل", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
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

        // Search
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("ابحث بالاسم أو الرقم أو الملاحظة...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        )

        // Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            items(CallFilter.entries) { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { onFilterChange(f) },
                    label = { Text(f.labelAr) },
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyCallsIllustration(
                title = if (!hasPermission) "بانتظار صلاحية السجل" else "لا توجد مكالمات مطابقة",
                subtitle = if (!hasPermission) "بعد منح الصلاحية ستظهر مكالماتك هنا منظمة حسب اليوم والنوع."
                else "جرّب تغيير الفلتر أو البحث بكلمة أخرى.",
                actionLabel = if (!hasPermission) "منح الصلاحية" else null,
                onAction = if (!hasPermission) onRequestPermission else null,
                modifier = Modifier.weight(1f),
            )
        } else {
            val groupedByDay = remember(filtered) { filtered.groupBy { ArabicPhoneUtils.formatDayHeader(it.timestamp) } }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                groupedByDay.forEach { (dayLabel, itemsOfDay) ->
                    item(key = "hdr_$dayLabel") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(dayLabel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text("${itemsOfDay.size} مكالمة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(itemsOfDay, key = { it.id }) { log ->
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
                            onClick = { detailLog = log },
                            onCallClick = { onCall(log.number, log.simSlot) },
                        )
                    }
                }
            }
        }
    }

    detailLog?.let { log ->
        val callerStats = remember(log.number, logs) {
            val matching = logs.filter { ArabicPhoneUtils.numbersMatch(it.number, log.number) }
            Triple(
                matching.size,
                matching.count { it.direction == CallDirection.MISSED },
                matching.sumOf { it.durationSec },
            )
        }
        ModalBottomSheet(onDismissRequest = { detailLog = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ContactAvatar(log.cachedName ?: log.number, size = 54.dp, isStarred = log.isStarred)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.cachedName ?: "رقم غير مسجل", style = MaterialTheme.typography.titleLarge)
                        LtrPhoneText(log.number, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${ArabicPhoneUtils.formatExactTime(log.timestamp)} • ${ArabicPhoneUtils.formatDuration(log.durationSec)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Per-caller history summary
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${callerStats.first}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("مكالمة", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${callerStats.second}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CallMissedRed)
                            Text("فائتة", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(ArabicPhoneUtils.formatDuration(callerStats.third), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("إجمالي التحدث", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Quick actions
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = { onCall(log.number, log.simSlot); detailLog = null }) {
                        Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen)
                    }
                    IconButton(onClick = { onWhatsApp(log.number); detailLog = null }) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "واتساب", tint = WhatsAppGreen)
                    }
                    IconButton(onClick = { onSms(log.number); detailLog = null }) {
                        Icon(Icons.Outlined.Sms, contentDescription = "رسالة")
                    }
                    IconButton(onClick = { onCopy(log.number) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ")
                    }
                    IconButton(onClick = { onTogglePin(log) }) {
                        Icon(if (log.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin, contentDescription = "تثبيت", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onToggleStar(log) }) {
                        Icon(if (log.isStarred) Icons.Default.Star else Icons.Outlined.StarOutline, contentDescription = "تمييز بنجمة", tint = FavoriteGold)
                    }
                }

                if (log.direction == CallDirection.MISSED) {
                    OutlinedButton(
                        onClick = { onMarkCallbackDone(log, !log.callbackDone); detailLog = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (log.callbackDone) "إعادة إلى قائمة المعاودة" else "وضع علامة تمت المعاودة")
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("أضف ملاحظة على هذه المكالمة") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (noteText.isNotBlank()) {
                                onAddNote(log.number, noteText)
                                noteText = ""
                            }
                            detailLog = null
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("حفظ الملاحظة") }
                    OutlinedButton(
                        onClick = {
                            onAddReminder(log.cachedName ?: log.number, log.number, "معاودة الاتصال", System.currentTimeMillis() + 3_600_000L)
                            detailLog = null
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.AccessAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تذكير ساعة")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onBlock(log.number); detailLog = null },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Block, contentDescription = null, tint = CallMissedRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حظر", color = CallMissedRed)
                    }
                    OutlinedButton(
                        onClick = { onDeleteLog(log); detailLog = null },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حذف")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableCallLogRow(
    log: CallLogEntry,
    settings: AppSettings,
    onAction: (SwipeAction) -> Unit,
    onClick: () -> Unit,
    onCallClick: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (settings.swipeRightAction != SwipeAction.NONE) onAction(settings.swipeRightAction)
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (settings.swipeLeftAction != SwipeAction.NONE) onAction(settings.swipeLeftAction)
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = settings.swipeRightAction != SwipeAction.NONE,
        enableDismissFromEndToStart = settings.swipeLeftAction != SwipeAction.NONE,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val color by animateColorAsState(
                targetValue = when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> CallIncomingGreen
                    SwipeToDismissBoxValue.EndToStart -> WhatsAppGreen
                    else -> Color.Transparent
                },
                label = "swipe_bg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(color)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                val label = if (dir == SwipeToDismissBoxValue.StartToEnd) settings.swipeRightAction.labelAr else settings.swipeLeftAction.labelAr
                if (dir != SwipeToDismissBoxValue.Settled) {
                    Text(label, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        content = {
            Card(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = if (settings.compactDensity) 8.dp else 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (settings.showAvatars) {
                        ContactAvatar(log.cachedName ?: log.number, size = 44.dp, isStarred = log.isStarred)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (log.isPinned) {
                                Icon(Icons.Default.PushPin, contentDescription = "مثبت", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = (log.cachedName ?: log.number) + if (log.count > 1) " (${log.count})" else "",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (log.direction == CallDirection.MISSED && !log.callbackDone) CallMissedRed else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val (dirIcon, dirTint) = when (log.direction) {
                                CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived to CallIncomingGreen
                                CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade to CallOutgoingBlue
                                CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed to CallMissedRed
                                CallDirection.REJECTED, CallDirection.BLOCKED -> Icons.Default.Block to CallBlockedAmber
                            }
                            Icon(dirIcon, contentDescription = null, tint = dirTint, modifier = Modifier.size(15.dp))
                            if (settings.showNumbersInList && log.cachedName != null) {
                                LtrPhoneText(log.number, style = MaterialTheme.typography.bodySmall)
                            } else {
                                Text(ArabicPhoneUtils.formatRelativeTime(log.timestamp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (log.simSlot in 1..2) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = (if (log.simSlot == 1) SimOneColor else SimTwoColor).copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = "SIM ${log.simSlot}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (log.simSlot == 1) SimOneColor else SimTwoColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        if (log.note.isNotBlank()) {
                            Text(log.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(ArabicPhoneUtils.formatExactTime(log.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = onCallClick) {
                            Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                        }
                    }
                }
            }
        }
    )
}
