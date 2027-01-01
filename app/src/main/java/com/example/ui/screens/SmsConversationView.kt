package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.prefs.planStarredDeletion
import com.example.system.SmsMessageItem
import com.example.system.SmsSearchEngine
import com.example.ui.components.CollapsingHeaderColumn
import com.example.ui.components.ContactAvatar
import com.example.ui.components.CopyableText
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.components.tapOrLongPress750
import com.example.ui.theme.FavoriteGold
import com.example.util.ArabicPhoneUtils

@Composable
internal fun SmsConversationThreadScreen(
    address: String,
    contactName: String?,
    photoUri: String?,
    messages: List<SmsMessageItem>,
    starredIds: Set<Long>,
    simSlot: Int,
    settings: AppSettings,
    showSimPickerPerMsg: Boolean = true,
    sim1Label: String = "SIM 1",
    sim2Label: String = "SIM 2",
    onBack: () -> Unit,
    onCall: (String) -> Unit,
    onSend: (address: String, body: String, simSlot: Int) -> Unit,
    onRetryFailed: (failedId: Long, address: String, body: String, simSlot: Int) -> Unit = { _, a, b, s -> onSend(a, b, s) },
    onToggleStarMessage: (Long) -> Unit,
    onSetStarredForMessages: (Collection<Long>, Boolean) -> Unit,
    onDeleteMessages: (Collection<Long>) -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onForwardText: (String) -> Unit,
) {
    val context = LocalContext.current
    val simPrefs = remember { context.getSharedPreferences("alhatef_sms_thread_sim", android.content.Context.MODE_PRIVATE) }
    var threadSim by remember(address, simSlot) {
        mutableIntStateOf(simPrefs.getInt(address, simSlot))
    }
    var draft by remember { mutableStateOf("") }
    val selectedIds = remember(address) { mutableStateListOf<Long>() }
    var showStarredDeleteDialog by remember { mutableStateOf(false) }
    var searchOpen by remember(address) { mutableStateOf(false) }
    var threadQuery by remember(address) { mutableStateOf("") }
    var activeMatchIdx by remember(address) { mutableIntStateOf(0) }
    val inSelection = selectedIds.isNotEmpty()
    val canCall = remember(address) { ArabicPhoneUtils.isDialableAddress(address) }
    val canReply = remember(address) { ArabicPhoneUtils.isSmsReplyableAddress(address) }

    BackHandler(enabled = inSelection || searchOpen) {
        if (inSelection) selectedIds.clear() else { searchOpen = false; threadQuery = "" }
    }

    val listState = rememberLazyListState()
    var scrolledForAddress by remember(address) { mutableStateOf<String?>(null) }
    var unreadAnchorId by remember(address) { mutableStateOf<Long?>(null) }
    var lastSeenCount by remember(address) { mutableIntStateOf(0) }

    val orderedMessages = remember(messages) {
        messages.sortedWith(compareBy<SmsMessageItem> { it.date }.thenBy { it.id })
    }
    val dayHeaders = remember(orderedMessages) {
        orderedMessages.map { ArabicPhoneUtils.formatDayHeader(it.date) }
    }
    val matchIndices = remember(orderedMessages, threadQuery) {
        val toks = SmsSearchEngine.tokenize(threadQuery)
        if (toks.isEmpty()) emptyList() else orderedMessages.mapIndexedNotNull { idx, m ->
            val norm = SmsSearchEngine.normalizeForSearch(m.body)
            if (toks.all { it in norm }) idx else null
        }
    }
    LaunchedEffect(matchIndices, activeMatchIdx) {
        if (matchIndices.isNotEmpty()) {
            val safe = activeMatchIdx.coerceIn(0, matchIndices.lastIndex)
            if (safe != activeMatchIdx) activeMatchIdx = safe
            listState.animateScrollToItem(matchIndices[safe])
        }
    }

    LaunchedEffect(address, orderedMessages) {
        if (orderedMessages.isEmpty()) return@LaunchedEffect
        if (scrolledForAddress != address) {
            val firstUnreadIdx = orderedMessages.indexOfFirst { !it.isOutgoing && !it.read }
            unreadAnchorId = if (firstUnreadIdx >= 0) orderedMessages[firstUnreadIdx].id else null
            val targetIdx = if (firstUnreadIdx >= 0) firstUnreadIdx else orderedMessages.lastIndex
            listState.scrollToItem(targetIdx)
            scrolledForAddress = address
            lastSeenCount = orderedMessages.size
        } else if (orderedMessages.size > lastSeenCount) {
            listState.animateScrollToItem(orderedMessages.lastIndex)
            lastSeenCount = orderedMessages.size
        } else {
            lastSeenCount = orderedMessages.size
        }
    }

    fun toggleSelect(id: Long) {
        if (id in selectedIds) selectedIds.remove(id) else selectedIds.add(id)
    }

    val selectedBodies by remember(orderedMessages) {
        derivedStateOf {
            if (selectedIds.isEmpty()) "" else {
                val idSet = selectedIds.toSet()
                orderedMessages.filter { it.id in idSet }.joinToString("\n\n") { it.body }
            }
        }
    }
    val allSelectedStarred by remember(starredIds) {
        derivedStateOf { selectedIds.isNotEmpty() && selectedIds.all { it in starredIds } }
    }

    if (showStarredDeleteDialog) {
        val plan = planStarredDeletion(selectedIds, starredIds)
        SmsStarredDeleteDialog(
            onDismiss = { showStarredDeleteDialog = false },
            onDeleteAll = {
                showStarredDeleteDialog = false
                val target = selectedIds.toList()
                selectedIds.clear()
                onDeleteMessages(target)
            },
            onDeleteExceptStarred = {
                showStarredDeleteDialog = false
                selectedIds.clear()
                onDeleteMessages(plan.nonStarredIds)
            },
        )
    }

    CollapsingHeaderColumn(
        modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 12.dp, vertical = 6.dp),
        collapseEnabled = !inSelection && !searchOpen,
        header = {
            if (!inSelection) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                    ContactAvatar(contactName ?: address, photoUri, size = 38.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        CopyableText(contactName ?: ArabicPhoneUtils.formatLtr(address), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        if (contactName != null) {
                            LtrPhoneText(address, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) threadQuery = "" }) {
                        Icon(Icons.Default.Search, contentDescription = "بحث داخل المحادثة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (canCall) {
                        IconButton(onClick = { onCall(address) }) {
                            Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        pinnedAfterHeader = {
            if (inSelection) {
                SmsSelectionActionHeader(
                    selectedCount = selectedIds.size,
                    allStarred = allSelectedStarred,
                    showStarAction = true,
                    onToggleStar = { onSetStarredForMessages(selectedIds.toList(), !allSelectedStarred) },
                    onClose = { selectedIds.clear() },
                )
            } else if (searchOpen) {
                SmsInThreadSearchBar(
                    query = threadQuery,
                    matchCount = matchIndices.size,
                    activeMatchIdx = activeMatchIdx.coerceIn(0, (matchIndices.size - 1).coerceAtLeast(0)),
                    onQueryChange = { threadQuery = it; activeMatchIdx = 0 },
                    onPrevMatch = {
                        if (matchIndices.isNotEmpty()) {
                            activeMatchIdx = if (activeMatchIdx <= 0) matchIndices.lastIndex else activeMatchIdx - 1
                        }
                    },
                    onNextMatch = {
                        if (matchIndices.isNotEmpty()) {
                            activeMatchIdx = (activeMatchIdx + 1) % matchIndices.size
                        }
                    },
                    onClose = { searchOpen = false; threadQuery = "" },
                )
            }
        },
        content = {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
            itemsIndexed(orderedMessages, key = { _, it -> "msg_${it.id}_${it.date}" }) { index, msg ->
                val dayLabel = dayHeaders[index]
                val showDayHeader = index == 0 || dayHeaders[index - 1] != dayLabel
                val isSelected = msg.id in selectedIds
                val isStarred = msg.id in starredIds
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (settings.sms.showDayHeaders && showDayHeader && dayLabel.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    if (unreadAnchorId != null && msg.id == unreadAnchorId) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "رسائل غير مقروءة",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    val bubbleAndMeta: @Composable (Modifier) -> Unit = { colMod ->
                        Column(
                            modifier = colMod,
                            horizontalAlignment = if (msg.isOutgoing) Alignment.Start else Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.secondaryContainer
                                    msg.isOutgoing -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .tapOrLongPress750(
                                        onClick = { if (inSelection) toggleSelect(msg.id) },
                                        onLongPress = { toggleSelect(msg.id) },
                                    ),
                            ) {
                                Text(
                                    text = SmsSearchEngine.buildHighlightedSnippet(
                                        text = msg.body,
                                        rawQuery = if (searchOpen) threadQuery else "",
                                        highlightBg = MaterialTheme.colorScheme.tertiaryContainer,
                                        highlightFg = MaterialTheme.colorScheme.onTertiaryContainer,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                            // Compact SIM badge/icon + exact time hugging the bottom of the bubble
                            val simTint = when (msg.simSlot) {
                                1 -> simColorFor(settings.sim1ColorHex, 1)
                                2 -> simColorFor(settings.sim2ColorHex, 2)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val simIcon = when (msg.simSlot) {
                                1 -> simIconFor(settings.sim1IconName)
                                2 -> simIconFor(settings.sim2IconName)
                                else -> simIconFor("SIM")
                            }
                            val simText = when (msg.simSlot) {
                                1 -> "1"
                                2 -> "2"
                                else -> "—"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 6.dp),
                            ) {
                                if (settings.sms.showSimBadges) {
                                    Icon(simIcon, contentDescription = "شريحة $simText", tint = simTint, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = if (msg.simSlot in 1..2) "SIM $simText" else "SIM",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = simTint,
                                    )
                                }
                                Text(
                                    text = ArabicPhoneUtils.formatExactTime(msg.date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (msg.isPending) {
                                    Text("• جارٍ الإرسال", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (msg.isFailed && canReply) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onRetryFailed(msg.id, msg.address, msg.body, threadSim) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = "فشل الإرسال", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                    Text("فشل الإرسال • إعادة المحاولة", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    val starButton: @Composable () -> Unit = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onToggleStarMessage(msg.id) },
                        ) {
                            Icon(
                                imageVector = if (isStarred) Icons.Default.Star else Icons.Outlined.StarOutline,
                                contentDescription = if (isStarred) "إزالة النجمة" else "تمييز بنجمة",
                                tint = if (isStarred) FavoriteGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isOutgoing) Arrangement.Start else Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (msg.isOutgoing) {
                            bubbleAndMeta(Modifier.weight(1f, fill = false))
                            if (settings.sms.showStarButtons) starButton()
                        } else {
                            if (settings.sms.showStarButtons) starButton()
                            bubbleAndMeta(Modifier.weight(1f, fill = false))
                        }
                    }
                }
            }
        }

        if (inSelection) {
            SmsMessagesBottomSelectionBar(
                onSelectAll = {
                    if (selectedIds.size == orderedMessages.size) selectedIds.clear()
                    else {
                        selectedIds.clear()
                        selectedIds.addAll(orderedMessages.map { it.id })
                    }
                },
                onShare = {
                    if (selectedBodies.isNotBlank()) onShareText(selectedBodies)
                    selectedIds.clear()
                },
                onCopy = {
                    if (selectedBodies.isNotBlank()) onCopyText(selectedBodies)
                    selectedIds.clear()
                },
                onDelete = {
                    val plan = planStarredDeletion(selectedIds, starredIds)
                    if (plan.containsStarred) {
                        showStarredDeleteDialog = true
                    } else {
                        val target = selectedIds.toList()
                        selectedIds.clear()
                        onDeleteMessages(target)
                    }
                },
                onForward = {
                    if (selectedBodies.isNotBlank()) onForwardText(selectedBodies)
                    selectedIds.clear()
                },
            )
        } else if (!canReply) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "لا يمكن الرد على هذا المرسل أو الاتصال به",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            SmsConversationComposerBar(
                draft = draft,
                threadSim = threadSim,
                settings = settings,
                showSimPickerPerMsg = showSimPickerPerMsg,
                sim1Label = sim1Label,
                sim2Label = sim2Label,
                onDraftChange = { draft = it },
                onCycleSim = {
                    val next = when (threadSim) { 1 -> 2; 2 -> 0; else -> 1 }
                    threadSim = next
                    simPrefs.edit().putInt(address, next).apply()
                },
                onSend = {
                    onSend(address, draft, threadSim)
                    draft = ""
                },
            )
        }
            }
        },
    )
}
