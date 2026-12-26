package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomGroupEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.model.AppSettings
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.ui.components.EmptyCallsIllustration
import com.example.ui.theme.SimOneColor
import com.example.ui.theme.SimTwoColor
import com.example.util.ArabicPhoneUtils

@Composable
fun MessagesScreen(
    contacts: List<ContactEntry>,
    recentLogs: List<CallLogEntry>,
    quickReplies: List<QuickReplyEntity>,
    customGroups: List<CustomGroupEntity>,
    settings: AppSettings,
    onUpdateSmsSim: (Int) -> Unit,
    onSendSms: (number: String, body: String, simSlot: Int) -> Unit,
    onSendGroupSms: (numbers: List<String>, body: String, simSlot: Int) -> Unit,
    onOpenWhatsApp: (number: String, body: String, business: Boolean) -> Unit,
    onOpenTelegram: (number: String) -> Unit,
    onAddQuickReply: (title: String, body: String, category: String) -> Unit,
    onDeleteQuickReply: (Long) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = quick list, 1 = compose, 2 = templates & group
    var query by remember { mutableStateOf("") }
    var draftNumber by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }
    var showAddTemplate by remember { mutableStateOf(false) }
    val selectedNumbers = remember { mutableStateListOf<String>() }

    val cardCorner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
    val rowVert = if (settings.compactDensity) (settings.listRowPaddingDp - 3).coerceAtLeast(5).dp else settings.listRowPaddingDp.coerceIn(6, 22).dp
    val avatarDp = settings.avatarSizeDp.coerceIn(32, 64).dp

    val visibleContacts = remember(contacts, query) {
        contacts.filter { c ->
            !c.isVaulted && !c.isArchived &&
                ArabicPhoneUtils.matchesQuery(query, c.displayName, c.primaryNumber, "${c.customTag} ${c.organization}")
        }
    }

    val recentNumbers = remember(recentLogs, query) {
        val seen = HashSet<String>()
        recentLogs.mapNotNull { log ->
            val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
            if (key.isEmpty() || !seen.add(key)) return@mapNotNull null
            val name = log.cachedName.orEmpty().ifBlank { log.number }
            if (!ArabicPhoneUtils.matchesQuery(query, name, log.number, "")) return@mapNotNull null
            Triple(name, log.number, log.timestamp)
        }.take(15)
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "الرسائل",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            val simColor = when (settings.defaultSmsSim) {
                1 -> SimOneColor
                2 -> SimTwoColor
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = when (settings.defaultSmsSim) {
                    1 -> SimOneColor.copy(alpha = 0.16f)
                    2 -> SimTwoColor.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                onClick = { onUpdateSmsSim((settings.defaultSmsSim + 1) % 3) },
                modifier = Modifier.testTag("messages_sim_switcher"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Default.SimCard,
                        contentDescription = "شريحة الرسائل",
                        modifier = Modifier.size(15.dp),
                        tint = simColor,
                    )
                    Text(
                        text = when (settings.defaultSmsSim) {
                            1 -> settings.sim1Label.take(10)
                            2 -> settings.sim2Label.take(10)
                            else -> "تلقائي"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = simColor,
                    )
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 6.dp)) {
            item {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    label = { Text("مراسلة سريعة") },
                    modifier = Modifier.testTag("messages_tab_quick"),
                )
            }
            item {
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    label = { Text("إنشاء رسالة") },
                    modifier = Modifier.testTag("messages_tab_compose"),
                )
            }
            item {
                FilterChip(
                    selected = mode == 2,
                    onClick = { mode = 2 },
                    label = { Text("القوالب والجماعي (${quickReplies.size})") },
                    modifier = Modifier.testTag("messages_tab_templates"),
                )
            }
        }

        when (mode) {
            0 -> {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = null,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(cardCorner),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                )

                if (recentNumbers.isEmpty() && visibleContacts.isEmpty()) {
                    EmptyCallsIllustration(
                        title = "لا توجد أرقام جاهزة للمراسلة",
                        subtitle = "استخدم تبويب «إنشاء رسالة» لإدخال رقم مباشرة أو اختر قالباً جاهزاً.",
                        actionLabel = "إنشاء رسالة جديدة",
                        onAction = { mode = 1 },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        if (recentNumbers.isNotEmpty()) {
                            item(key = "hdr_recent") {
                                Text(
                                    "آخر الأرقام",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                            }
                            items(recentNumbers, key = { "rec_${it.second}" }) { (name, num, ts) ->
                                MessageRecipientCard(
                                    displayName = name,
                                    number = num,
                                    subtitle = ArabicPhoneUtils.formatRelativeTime(ts),
                                    photoUri = null,
                                    showAvatars = settings.showAvatars,
                                    showNumber = settings.showNumbersInList || name == num,
                                    avatarSizeDp = avatarDp,
                                    rowVertDp = rowVert,
                                    cardCornerDp = cardCorner,
                                    onSms = { onSendSms(num, draftBody, settings.defaultSmsSim) },
                                    onWhatsApp = { onOpenWhatsApp(num, draftBody, false) },
                                    onTelegram = { onOpenTelegram(num) },
                                    onSelectForCompose = {
                                        draftNumber = num
                                        mode = 1
                                    },
                                )
                            }
                        }

                        if (visibleContacts.isNotEmpty()) {
                            item(key = "hdr_contacts") {
                                Text(
                                    "جهات الاتصال (${visibleContacts.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                )
                            }
                            items(visibleContacts, key = { "cnt_${it.id}" }) { contact ->
                                MessageRecipientCard(
                                    displayName = contact.displayName,
                                    number = contact.primaryNumber,
                                    subtitle = contact.customTag.ifBlank { contact.organization },
                                    photoUri = contact.photoUri,
                                    showAvatars = settings.showAvatars,
                                    showNumber = settings.showNumbersInList,
                                    avatarSizeDp = avatarDp,
                                    rowVertDp = rowVert,
                                    cardCornerDp = cardCorner,
                                    onSms = { onSendSms(contact.primaryNumber, draftBody, settings.defaultSmsSim) },
                                    onWhatsApp = { onOpenWhatsApp(contact.primaryNumber, draftBody, false) },
                                    onTelegram = { onOpenTelegram(contact.primaryNumber) },
                                    onSelectForCompose = {
                                        draftNumber = contact.primaryNumber
                                        mode = 1
                                    },
                                )
                            }
                        }
                    }
                }
            }

            1 -> MessageComposeSection(
                modifier = Modifier.weight(1f),
                draftNumber = draftNumber,
                draftBody = draftBody,
                quickReplies = quickReplies,
                settings = settings,
                cardCorner = cardCorner,
                onDraftNumberChange = { draftNumber = it },
                onDraftBodyChange = { draftBody = it },
                onSendSms = onSendSms,
                onOpenWhatsApp = onOpenWhatsApp,
                onOpenTelegram = onOpenTelegram,
                onCopy = onCopy,
                onShare = onShare,
            )

            else -> MessageTemplatesAndGroupSection(
                modifier = Modifier.weight(1f),
                contacts = contacts,
                quickReplies = quickReplies,
                customGroups = customGroups,
                selectedNumbers = selectedNumbers,
                draftBody = draftBody,
                defaultSmsSim = settings.defaultSmsSim,
                cardCorner = cardCorner,
                onSendGroupSms = onSendGroupSms,
                onUseTemplate = {
                    draftBody = it
                    mode = 1
                },
                onShowAddTemplate = { showAddTemplate = true },
                onCopy = onCopy,
                onDeleteQuickReply = onDeleteQuickReply,
            )
        }
    }

    if (showAddTemplate) {
        AddMessageTemplateDialog(
            onDismiss = { showAddTemplate = false },
            onSave = { title, body, cat ->
                onAddQuickReply(title, body, cat)
                showAddTemplate = false
            },
        )
    }
}
