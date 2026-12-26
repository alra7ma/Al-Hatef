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
        CallLogDetailSheet(
            log = log,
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
            onDeleteLog = onDeleteLog,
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
