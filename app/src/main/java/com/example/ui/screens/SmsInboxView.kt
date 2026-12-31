package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.data.prefs.SmsExtrasState
import com.example.data.prefs.smsThreadKey
import com.example.system.SmsArchiveHelper
import com.example.system.SmsThreadSummary
import com.example.ui.components.AppSearchPill
import com.example.ui.components.ContactAvatar
import com.example.ui.components.appFilterChipColors
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.components.tapOrLongPress750
import com.example.util.ArabicPhoneUtils
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun SmsInboxThreadsList(
    modifier: Modifier,
    threads: List<SmsThreadSummary>,
    contacts: List<ContactEntry>,
    extras: SmsExtrasState,
    settings: AppSettings,
    showAvatars: Boolean,
    avatarDp: Dp,
    cardCorner: Dp,
    onOpenThread: (String) -> Unit,
    onBlockNumbers: (Collection<String>) -> Unit,
    onCheckStarredInThreads: suspend (Collection<String>) -> Int,
    onDeleteThreads: (addresses: Collection<String>, includeStarred: Boolean) -> Unit,
    onArchiveThreads: (addresses: Collection<String>, archive: Boolean) -> Unit,
    onPinThreads: (addresses: Collection<String>, pin: Boolean) -> Unit,
    onMarkThreadsUnread: (addresses: Collection<String>) -> Unit,
    onSaveQuickSlot: (index: Int, name: String, phone: String, photoUri: String) -> Unit,
    onSwapQuickSlots: (fromIndex: Int, toIndex: Int) -> Unit,
    onClearQuickSlot: (index: Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showArchived by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var bodyMatchedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    val selectedKeys = remember { mutableStateListOf<String>() }
    var showStarredDeleteDialog by remember { mutableStateOf(false) }
    val inSelection = selectedKeys.isNotEmpty()

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            bodyMatchedKeys = emptySet()
            return@LaunchedEffect
        }
        delay(220L)
        bodyMatchedKeys = SmsArchiveHelper.searchThreadKeysByBody(context, q)
    }

    BackHandler(enabled = inSelection) { selectedKeys.clear() }

    val pinnedRank = remember(extras.pinnedThreadKeys) {
        extras.pinnedThreadKeys.withIndex().associate { it.value to it.index }
    }
    val archivedCount = remember(threads, extras.archivedThreadKeys) {
        threads.count { smsThreadKey(it.address) in extras.archivedThreadKeys }
    }
    val contactByKey = remember(contacts) {
        val map = HashMap<String, ContactEntry>(contacts.size * 2)
        for (c in contacts) {
            val primaryKey = smsThreadKey(c.primaryNumber)
            if (primaryKey.isNotEmpty()) map.putIfAbsent(primaryKey, c)
            for (n in c.numbers) {
                val numKey = smsThreadKey(n.number)
                if (numKey.isNotEmpty()) map.putIfAbsent(numKey, c)
            }
        }
        map
    }
    val displayedThreads = remember(threads, contactByKey, extras.archivedThreadKeys, pinnedRank, showArchived, searchQuery, bodyMatchedKeys) {
        val q = searchQuery.trim()
        val paired = ArrayList<Pair<String, SmsThreadSummary>>(threads.size)
        for (t in threads) {
            val key = smsThreadKey(t.address)
            if ((key in extras.archivedThreadKeys) != showArchived) continue
            if (q.isNotBlank()) {
                val name = contactByKey[key]?.displayName.orEmpty()
                if (!ArabicPhoneUtils.matchesQuery(q, name, t.address, t.lastBody) && key !in bodyMatchedKeys) continue
            }
            paired.add(key to t)
        }
        paired.sortWith(
            compareBy<Pair<String, SmsThreadSummary>> { pinnedRank[it.first] ?: Int.MAX_VALUE }
                .thenByDescending { it.second.lastDate },
        )
        paired.map { it.second }
    }

    fun toggleSelect(key: String) {
        if (key in selectedKeys) selectedKeys.remove(key) else selectedKeys.add(key)
    }

    val selectedAddresses = displayedThreads
        .filter { smsThreadKey(it.address) in selectedKeys }
        .map { it.address }
    val isPinnedAll = selectedKeys.isNotEmpty() && selectedKeys.all { it in pinnedRank }

    if (showStarredDeleteDialog) {
        SmsStarredDeleteDialog(
            onDismiss = { showStarredDeleteDialog = false },
            onDeleteAll = {
                showStarredDeleteDialog = false
                val target = selectedAddresses.toList()
                selectedKeys.clear()
                onDeleteThreads(target, true)
            },
            onDeleteExceptStarred = {
                showStarredDeleteDialog = false
                val target = selectedAddresses.toList()
                selectedKeys.clear()
                onDeleteThreads(target, false)
            },
        )
    }

    Column(modifier = modifier) {
        if (inSelection) {
            SmsSelectionActionHeader(
                selectedCount = selectedKeys.size,
                onClose = { selectedKeys.clear() },
            )
        } else {
            AppSearchPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "ابحث بالاسم أو الرقم أو داخل نص الرسائل...",
                modifier = Modifier.padding(bottom = 6.dp).testTag("sms_inbox_search"),
            )
            SmsPinnedRecipientsRow(
                slots = extras.quickSlots,
                contacts = contacts,
                onOpenThread = onOpenThread,
                onSaveSlot = onSaveQuickSlot,
                onSwapSlots = onSwapQuickSlots,
                onClearSlot = onClearQuickSlot,
            )
            if (archivedCount > 0 || showArchived) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = !showArchived; selectedKeys.clear() },
                        leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (showArchived) "عرض الوارد" else "المؤرشفة ($archivedCount)") },
                        shape = RoundedCornerShape(50),
                        border = null,
                        colors = appFilterChipColors(),
                        modifier = Modifier.testTag("sms_archive_toggle_chip"),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            itemsIndexed(displayedThreads, key = { _, it -> "sms_${it.threadId}_${it.address}" }) { _, thread ->
                val threadKey = smsThreadKey(thread.address)
                val isSelected = threadKey in selectedKeys
                val isPinned = threadKey in pinnedRank
                val isUnread = thread.unreadCount > 0 || threadKey in extras.unreadOverrideKeys
                val matched = contactByKey[threadKey]
                val title = matched?.displayName ?: ArabicPhoneUtils.formatLtr(thread.address)
                val bgColor = when {
                    isSelected -> MaterialTheme.colorScheme.secondaryContainer
                    isUnread -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                Surface(
                    shape = RoundedCornerShape(cardCorner),
                    color = bgColor,
                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(cardCorner))
                        .tapOrLongPress750(
                            onClick = {
                                if (inSelection) toggleSelect(threadKey) else onOpenThread(thread.address)
                            },
                            onLongPress = { toggleSelect(threadKey) },
                        )
                        .testTag("sms_thread_card_$threadKey"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "محدد",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(avatarDp),
                            )
                        } else if (showAvatars) {
                            ContactAvatar(title, matched?.photoUri, size = avatarDp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (isPinned) {
                                        Icon(
                                            Icons.Default.PushPin,
                                            contentDescription = "مثبتة",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    ArabicPhoneUtils.formatRelativeTime(thread.lastDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = when {
                                        thread.isLastFailed -> "فشل الإرسال: ${thread.lastBody}"
                                        thread.isOutgoingLast -> "أنت: ${thread.lastBody}"
                                        else -> thread.lastBody
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (thread.isLastFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (thread.lastSimSlot in 1..2) {
                                    val c = simColorFor(
                                        if (thread.lastSimSlot == 1) settings.sim1ColorHex else settings.sim2ColorHex,
                                        thread.lastSimSlot,
                                    )
                                    val ic = simIconFor(if (thread.lastSimSlot == 1) settings.sim1IconName else settings.sim2IconName)
                                    Icon(ic, contentDescription = "SIM ${thread.lastSimSlot}", tint = c, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        if (isUnread) {
                            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
                                Text(
                                    text = if (thread.unreadCount > 0) "${thread.unreadCount}" else "•",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (inSelection) {
            SmsInboxSelectionActionBar(
                isPinnedAll = isPinnedAll,
                isArchivedView = showArchived,
                onSelectAll = {
                    val allKeys = displayedThreads.map { smsThreadKey(it.address) }
                    if (selectedKeys.size == allKeys.size) selectedKeys.clear()
                    else {
                        selectedKeys.clear()
                        selectedKeys.addAll(allKeys)
                    }
                },
                onBlock = {
                    val targets = selectedAddresses.toList()
                    selectedKeys.clear()
                    onBlockNumbers(targets)
                },
                onDelete = {
                    val targets = selectedAddresses.toList()
                    scope.launch {
                        val starredCount = onCheckStarredInThreads(targets)
                        if (starredCount > 0) {
                            showStarredDeleteDialog = true
                        } else {
                            selectedKeys.clear()
                            onDeleteThreads(targets, true)
                        }
                    }
                },
                onArchive = {
                    val targets = selectedAddresses.toList()
                    selectedKeys.clear()
                    onArchiveThreads(targets, !showArchived)
                },
                onPin = {
                    val targets = selectedAddresses.toList()
                    val shouldPin = !isPinnedAll
                    selectedKeys.clear()
                    onPinThreads(targets, shouldPin)
                },
                onMarkUnread = {
                    val targets = selectedAddresses.toList()
                    selectedKeys.clear()
                    onMarkThreadsUnread(targets)
                },
            )
        }
    }
}
