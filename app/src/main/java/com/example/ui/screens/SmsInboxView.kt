package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.data.prefs.SmsExtrasState
import com.example.data.prefs.smsThreadKey
import com.example.system.SmsDeepSearchResult
import com.example.system.SmsSearchEngine
import com.example.system.SmsSearchHistoryStore
import com.example.system.SmsSearchScope
import com.example.system.SmsThreadSummary
import com.example.ui.components.AppSearchPill
import com.example.ui.components.EmptyCallsIllustration
import com.example.ui.components.appFilterChipColors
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
    topChrome: (@Composable () -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val historyStore = remember(context) { SmsSearchHistoryStore(context) }
    var searchHistory by remember { mutableStateOf(historyStore.load()) }
    var showArchived by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchScope by remember { mutableStateOf(SmsSearchScope.ALL) }
    var deepResult by remember { mutableStateOf(SmsDeepSearchResult()) }
    var isScanning by remember { mutableStateOf(false) }
    val selectedKeys = remember { mutableStateListOf<String>() }
    var showStarredDeleteDialog by remember { mutableStateOf(false) }
    val inSelection = selectedKeys.isNotEmpty()
    val isSearching = searchQuery.isNotBlank() || searchScope != SmsSearchScope.ALL

    LaunchedEffect(searchQuery, searchScope, extras.starredMessageIds) {
        val q = searchQuery.trim()
        val needsDeep =
            q.length >= 2 ||
                searchScope == SmsSearchScope.STARRED ||
                searchScope == SmsSearchScope.OTP_CODES ||
                searchScope == SmsSearchScope.LINKS
        if (!needsDeep) {
            deepResult = SmsDeepSearchResult()
            isScanning = false
            return@LaunchedEffect
        }
        isScanning = true
        delay(if (q.isNotEmpty()) 140L else 20L)
        deepResult = SmsSearchEngine.deepSearch(context, q, searchScope, extras.starredMessageIds)
        isScanning = false
        if (q.length >= 2) {
            searchHistory = historyStore.add(q)
        }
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
    val displayedThreads = remember(
        threads,
        contactByKey,
        extras.archivedThreadKeys,
        extras.unreadOverrideKeys,
        pinnedRank,
        showArchived,
        searchQuery,
        searchScope,
        deepResult,
    ) {
        val q = searchQuery.trim()
        val qNorm = SmsSearchEngine.normalizeForSearch(q)
        val qDigits = SmsSearchEngine.normalizeDigitsToAscii(q)
        val paired = ArrayList<Pair<String, SmsThreadSummary>>(threads.size)
        for (t in threads) {
            val key = smsThreadKey(t.address)
            val isArch = key in extras.archivedThreadKeys
            // When actively searching, include archived matches so nothing stays hidden!
            if (!isSearching && isArch != showArchived) continue
            if (searchScope == SmsSearchScope.UNREAD && t.unreadCount <= 0 && key !in extras.unreadOverrideKeys) continue
            if (searchScope == SmsSearchScope.STARRED || searchScope == SmsSearchScope.OTP_CODES || searchScope == SmsSearchScope.LINKS) {
                if (key !in deepResult.matchedThreadKeys) continue
            }
            if (q.isNotBlank()) {
                val contact = contactByKey[key]
                val nameMatch = contact != null && SmsSearchEngine.normalizeForSearch(contact.displayName).contains(qNorm)
                val phoneMatch = SmsSearchEngine.normalizeDigitsToAscii(t.address).contains(qDigits) ||
                    (contact?.numbers?.any { SmsSearchEngine.normalizeDigitsToAscii(it.number).contains(qDigits) } == true)
                val snippetMatch = SmsSearchEngine.normalizeForSearch(t.lastBody).contains(qNorm)
                val bodyMatch = key in deepResult.matchedThreadKeys
                if (!nameMatch && !phoneMatch && !snippetMatch && !bodyMatch) continue
            }
            paired.add(key to t)
        }
        paired.sortWith(
            compareBy<Pair<String, SmsThreadSummary>> { pinnedRank[it.first] ?: Int.MAX_VALUE }
                .thenByDescending { deepResult.matchCountByThread[it.first] ?: 0 }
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
    val rowPadV = if (settings.compactDensity) 7.dp else 10.dp
    val showThreadsSection = searchScope != SmsSearchScope.MESSAGES
    val showMessageHitsSection =
        isSearching && searchScope != SmsSearchScope.THREADS && deepResult.messageHits.isNotEmpty()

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
        } else if (settings.sms.showSearchBar) {
            AppSearchPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "ابحث بالاسم أو الرقم أو داخل الرسائل أو الأكواد...",
                modifier = Modifier.padding(bottom = 4.dp).testTag("sms_inbox_search"),
            )
        }

        val noMatches = isSearching && !isScanning &&
            (!showThreadsSection || displayedThreads.isEmpty()) && !showMessageHitsSection

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            if (!inSelection) {
                item(key = "sms_inbox_scroll_header") {
                    Column {
                        topChrome?.invoke()
                        if (settings.sms.showSearchBar) {
                            SmsSearchControlsStrip(
                                query = searchQuery,
                                activeScope = searchScope,
                                isScanning = isScanning,
                                threadCount = displayedThreads.size,
                                messageHitCount = deepResult.messageHits.size,
                                totalScanned = deepResult.totalScanned,
                                history = searchHistory,
                                onSelectScope = { searchScope = it },
                                onPickHistory = { searchQuery = it },
                                onRemoveHistory = { searchHistory = historyStore.remove(it) },
                                onClearHistory = { searchHistory = historyStore.clear() },
                            )
                        }
                        if (!isSearching && settings.sms.showPinnedRow) {
                            SmsPinnedRecipientsRow(
                                slots = extras.quickSlots,
                                contacts = contacts,
                                onOpenThread = onOpenThread,
                                onSaveSlot = onSaveQuickSlot,
                                onSwapSlots = onSwapQuickSlots,
                                onClearSlot = onClearQuickSlot,
                            )
                        }
                        if (!isSearching && settings.sms.showArchiveChip && (archivedCount > 0 || showArchived)) {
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
                }
            }

            if (noMatches) {
                item(key = "sms_inbox_no_matches") {
                    EmptyCallsIllustration(
                        title = "لا توجد نتائج مطابقة",
                        subtitle = "جرّب كلمة أقصر أو غيّر نطاق البحث إلى «الأكواد» أو «الروابط» أو «الكل».",
                        actionLabel = "مسح البحث",
                        onAction = {
                            searchQuery = ""
                            searchScope = SmsSearchScope.ALL
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                }
            } else {
                if (showThreadsSection && displayedThreads.isNotEmpty()) {
                    if (isSearching && showMessageHitsSection) {
                        item(key = "hdr_threads") {
                            Text(
                                "المحادثات (${displayedThreads.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                    itemsIndexed(displayedThreads, key = { _, it -> "sms_${it.threadId}_${it.address}" }) { _, thread ->
                        val threadKey = smsThreadKey(thread.address)
                        SmsInboxThreadCard(
                            thread = thread,
                            threadKey = threadKey,
                            matched = contactByKey[threadKey],
                            isSelected = threadKey in selectedKeys,
                            isPinned = threadKey in pinnedRank,
                            isArch = threadKey in extras.archivedThreadKeys,
                            isUnread = thread.unreadCount > 0 || threadKey in extras.unreadOverrideKeys,
                            isSearching = isSearching,
                            inSelection = inSelection,
                            matchCount = deepResult.matchCountByThread[threadKey] ?: 0,
                            searchQuery = searchQuery,
                            settings = settings,
                            showAvatars = showAvatars,
                            avatarDp = avatarDp,
                            cardCorner = cardCorner,
                            rowPadV = rowPadV,
                            onClick = { if (inSelection) toggleSelect(threadKey) else onOpenThread(thread.address) },
                            onLongPress = { toggleSelect(threadKey) },
                        )
                    }
                }
                if (showMessageHitsSection) {
                    item(key = "hdr_hits") {
                        Text(
                            "الرسائل المطابقة (${deepResult.messageHits.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        )
                    }
                    items(deepResult.messageHits, key = { "hit_${it.messageId}" }) { hit ->
                        SmsMessageHitCard(
                            hit = hit,
                            contact = contactByKey[hit.threadKey],
                            query = searchQuery,
                            settings = settings,
                            showAvatars = showAvatars,
                            avatarDp = avatarDp,
                            cardCorner = cardCorner,
                            onOpenThread = onOpenThread,
                        )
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
