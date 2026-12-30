package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactEntry
import com.example.system.SmsMessageItem
import com.example.system.SmsThreadSummary
import com.example.ui.components.ContactAvatar
import com.example.ui.components.CopyableText
import com.example.ui.components.LtrPhoneText
import com.example.util.ArabicPhoneUtils

@Composable
internal fun SmsInboxThreadsList(
    modifier: Modifier,
    threads: List<SmsThreadSummary>,
    contacts: List<ContactEntry>,
    showAvatars: Boolean,
    avatarDp: Dp,
    cardCorner: Dp,
    onOpenThread: (String) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        itemsIndexed(threads, key = { idx, it -> "sms_${idx}_${it.threadId}_${it.address}" }) { _, thread ->
            val matched = remember(thread.address, contacts) {
                contacts.firstOrNull {
                    ArabicPhoneUtils.numbersMatch(it.primaryNumber, thread.address) ||
                        it.numbers.any { n -> ArabicPhoneUtils.numbersMatch(n.number, thread.address) }
                }
            }
            val title = matched?.displayName ?: thread.address
            Card(
                onClick = { onOpenThread(thread.address) },
                shape = RoundedCornerShape(cardCorner),
                colors = CardDefaults.cardColors(
                    containerColor = if (thread.unreadCount > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (showAvatars) ContactAvatar(title, matched?.photoUri, size = avatarDp)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (thread.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                ArabicPhoneUtils.formatRelativeTime(thread.lastDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (thread.isOutgoingLast) "أنت: ${thread.lastBody}" else thread.lastBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (thread.unreadCount > 0) {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
                            Text(
                                "${thread.unreadCount}",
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
}

@Composable
internal fun SmsConversationThreadScreen(
    address: String,
    contactName: String?,
    photoUri: String?,
    messages: List<SmsMessageItem>,
    simSlot: Int,
    showSimPickerPerMsg: Boolean = true,
    sim1Label: String = "SIM 1",
    sim2Label: String = "SIM 2",
    onBack: () -> Unit,
    onCall: (String) -> Unit,
    onSend: (address: String, body: String, simSlot: Int) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val simPrefs = remember { context.getSharedPreferences("alhatef_sms_thread_sim", android.content.Context.MODE_PRIVATE) }
    var threadSim by remember(address, simSlot) {
        androidx.compose.runtime.mutableIntStateOf(simPrefs.getInt(address, simSlot))
    }
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    var scrolledForAddress by remember(address) { mutableStateOf<String?>(null) }
    var unreadAnchorId by remember(address) { mutableStateOf<Long?>(null) }
    var lastSeenCount by remember(address) { mutableIntStateOf(0) }

    val orderedMessages = remember(messages) {
        messages.sortedWith(compareBy<SmsMessageItem> { it.date }.thenBy { it.id })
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

    Column(modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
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
                CopyableText(contactName ?: address, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                if (contactName != null) LtrPhoneText(address, style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = { onCall(address) }) {
                Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary)
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            itemsIndexed(orderedMessages, key = { idx, it -> "msg_${idx}_${it.id}" }) { _, msg ->
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isOutgoing) Arrangement.Start else Arrangement.End,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (msg.isOutgoing) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                CopyableText(msg.body, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    ArabicPhoneUtils.formatDateTime(msg.date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("اكتب رسالتك...") },
                maxLines = 4,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.weight(1f),
            )
            if (showSimPickerPerMsg) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = {
                        val next = when (threadSim) { 1 -> 2; 2 -> 0; else -> 1 }
                        threadSim = next
                        simPrefs.edit().putInt(address, next).apply()
                    },
                ) {
                    Text(
                        text = when (threadSim) { 1 -> sim1Label.take(4); 2 -> sim2Label.take(4); else -> "SIM" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                onClick = {
                    if (draft.isNotBlank()) {
                        onSend(address, draft, threadSim)
                        draft = ""
                    }
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "إرسال",
                    tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Spacer(Modifier.width(2.dp))
        }
    }
}
