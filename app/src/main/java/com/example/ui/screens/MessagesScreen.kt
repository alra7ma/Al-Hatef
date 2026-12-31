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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScheduleSend
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import com.example.data.prefs.SmsExtrasState
import com.example.system.SmsMessageItem
import com.example.system.SmsThreadSummary
import com.example.ui.components.AppScreenHeader
import com.example.ui.components.AppSearchPill
import com.example.ui.components.DefaultSmsPromptBanner
import com.example.ui.components.EmptyCallsIllustration
import com.example.ui.components.appFilterChipColors
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.viewmodel.contactCallCount
import com.example.util.ArabicPhoneUtils

@Composable
fun MessagesScreen(
    contacts: List<ContactEntry>,
    recentLogs: List<CallLogEntry>,
    callCounts: Map<String, Int> = emptyMap(),
    quickReplies: List<QuickReplyEntity>,
    customGroups: List<CustomGroupEntity>,
    smsThreads: List<SmsThreadSummary> = emptyList(),
    activeThreadAddress: String? = null,
    activeThreadMessages: List<SmsMessageItem> = emptyList(),
    smsExtras: SmsExtrasState = SmsExtrasState(),
    isDefaultSmsApp: Boolean = false,
    settings: AppSettings,
    onRequestDefaultSms: () -> Unit = {},
    onOpenThread: (String?) -> Unit = {},
    onCall: (String, Int) -> Unit = { _, _ -> },
    onUpdateSmsSim: (Int) -> Unit,
    onSendSms: (number: String, body: String, simSlot: Int) -> Unit,
    onRetryFailedSms: (failedId: Long, number: String, body: String, simSlot: Int) -> Unit = { _, n, b, s -> onSendSms(n, b, s) },
    onSendGroupSms: (numbers: List<String>, body: String, simSlot: Int) -> Unit,
    onOpenWhatsApp: (number: String, body: String, business: Boolean) -> Unit,
    onOpenTelegram: (number: String) -> Unit,
    onAddQuickReply: (title: String, body: String, category: String) -> Unit,
    onDeleteQuickReply: (Long) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onToggleStarMessage: (Long) -> Unit = {},
    onSetStarredForMessages: (Collection<Long>, Boolean) -> Unit = { _, _ -> },
    onDeleteMessages: (Collection<Long>) -> Unit = {},
    onBlockNumbers: (Collection<String>) -> Unit = {},
    onCheckStarredInThreads: suspend (Collection<String>) -> Int = { 0 },
    onDeleteThreads: (addresses: Collection<String>, includeStarred: Boolean) -> Unit = { _, _ -> },
    onArchiveThreads: (addresses: Collection<String>, archive: Boolean) -> Unit = { _, _ -> },
    onPinThreads: (addresses: Collection<String>, pin: Boolean) -> Unit = { _, _ -> },
    onMarkThreadsUnread: (addresses: Collection<String>) -> Unit = {},
    onSaveQuickSlot: (index: Int, name: String, phone: String, photoUri: String) -> Unit = { _, _, _, _ -> },
    onSwapQuickSlots: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    onClearQuickSlot: (index: Int) -> Unit = {},
    onExportSmsBackup: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
) {
    val messagesStateHolder = rememberSaveableStateHolder()
    var userPickedMode by rememberSaveable { mutableStateOf(false) }
    var mode by rememberSaveable { mutableIntStateOf(if (smsThreads.isNotEmpty()) 3 else 0) } // 3=inbox, 0=quick, 1=compose, 2=templates
    var draftNumber by rememberSaveable { mutableStateOf("") }
    var draftBody by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    if (activeThreadAddress != null) {
        val matched = remember(activeThreadAddress, contacts) {
            contacts.firstOrNull { c ->
                ArabicPhoneUtils.numbersMatch(c.primaryNumber, activeThreadAddress) ||
                    c.numbers.any { ArabicPhoneUtils.numbersMatch(it.number, activeThreadAddress) }
            }
        }
        SmsConversationThreadScreen(
            address = activeThreadAddress,
            contactName = matched?.displayName,
            photoUri = matched?.photoUri,
            messages = activeThreadMessages,
            starredIds = smsExtras.starredMessageIds,
            simSlot = settings.defaultSmsSim,
            settings = settings,
            showSimPickerPerMsg = settings.smsShowSimPickerPerMsg,
            sim1Label = settings.sim1Label,
            sim2Label = settings.sim2Label,
            onBack = { onOpenThread(null) },
            onCall = { onCall(it, settings.defaultSim) },
            onSend = onSendSms,
            onRetryFailed = onRetryFailedSms,
            onToggleStarMessage = onToggleStarMessage,
            onSetStarredForMessages = onSetStarredForMessages,
            onDeleteMessages = onDeleteMessages,
            onCopyText = onCopy,
            onShareText = onShare,
            onForwardText = { text ->
                draftBody = text
                draftNumber = ""
                userPickedMode = true
                mode = 1
                onOpenThread(null)
            },
        )
        return
    }

    LaunchedEffect(isDefaultSmsApp, smsThreads.isNotEmpty()) {
        if (smsThreads.isNotEmpty() && !userPickedMode) mode = 3
        else if (mode == 3 && !isDefaultSmsApp && smsThreads.isEmpty()) mode = 0
    }
    var showAddTemplate by remember { mutableStateOf(false) }
    var showScheduledDialog by remember { mutableStateOf(false) }
    val selectedNumbers = remember { mutableStateListOf<String>() }

    val cardCorner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
    val rowVert = if (settings.compactDensity) (settings.listRowPaddingDp - 3).coerceAtLeast(5).dp else settings.listRowPaddingDp.coerceIn(6, 22).dp
    val avatarDp = settings.avatarSizeDp.coerceIn(32, 64).dp

    val visibleContacts = remember(contacts, query, callCounts) {
        contacts.filter { c ->
            !c.isVaulted && !c.isArchived &&
                (ArabicPhoneUtils.matchesQuery(query, c.displayName, c.primaryNumber, "${c.customTag} ${c.organization}") ||
                    c.numbers.any { ArabicPhoneUtils.matchesQuery(query, "", it.number) })
        }.let { list ->
            if (query.isBlank()) list else list.sortedByDescending { contactCallCount(it, callCounts) }
        }
    }

    val recentNumbers = remember(recentLogs, contacts, query) {
        val seen = HashSet<String>(32)
        val out = ArrayList<Triple<String, String, Pair<Long, String?>>>(15)
        val hasQ = query.isNotBlank()
        for (log in recentLogs) {
            val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
            if (key.isEmpty() || !seen.add(key)) continue
            val name = log.cachedName.orEmpty().ifBlank { log.number }
            if (hasQ && !ArabicPhoneUtils.matchesQuery(query, name, log.number, "")) continue
            out.add(Triple(name, log.number, Pair(log.timestamp, log.photoUri)))
            if (out.size >= 15) break
        }
        out
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        AppScreenHeader(
            title = "الرسائل",
            subtitle = if (smsThreads.isNotEmpty()) "${smsThreads.size} محادثة" else "رسائل سريعة وقوالب جاهزة",
        ) {
            IconButton(
                onClick = { showScheduledDialog = true },
                modifier = Modifier.testTag("messages_scheduled_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ScheduleSend, contentDescription = "الرسائل المجدولة", tint = MaterialTheme.colorScheme.primary)
            }
            if (isDefaultSmsApp || smsThreads.isNotEmpty()) {
                IconButton(
                    onClick = onExportSmsBackup,
                    modifier = Modifier.testTag("messages_export_backup_btn"),
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = "نسخ الرسائل احتياطياً", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val simColor = when (settings.defaultSmsSim) {
                1 -> simColorFor(settings.sim1ColorHex, 1)
                2 -> simColorFor(settings.sim2ColorHex, 2)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val simIcon = when (settings.defaultSmsSim) {
                1 -> simIconFor(settings.sim1IconName)
                2 -> simIconFor(settings.sim2IconName)
                else -> simIconFor("SIM")
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = when (settings.defaultSmsSim) {
                    1, 2 -> simColor.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                onClick = { onUpdateSmsSim((settings.defaultSmsSim + 1) % 3) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("messages_sim_switcher"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(simIcon, contentDescription = "شريحة الرسائل", modifier = Modifier.size(15.dp), tint = simColor)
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

        if (!isDefaultSmsApp) {
            DefaultSmsPromptBanner(
                onSetDefault = onRequestDefaultSms,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        val msgChipColors = appFilterChipColors()
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
            if (isDefaultSmsApp || smsThreads.isNotEmpty()) {
                item {
                    FilterChip(
                        selected = mode == 3,
                        onClick = { userPickedMode = true; mode = 3 },
                        label = { Text("صندوق الوارد (${smsThreads.size})", fontWeight = if (mode == 3) FontWeight.Bold else FontWeight.Medium) },
                        shape = RoundedCornerShape(50),
                        border = null,
                        colors = msgChipColors,
                        modifier = Modifier.testTag("messages_tab_inbox"),
                    )
                }
            }
            item {
                FilterChip(
                    selected = mode == 0,
                    onClick = { userPickedMode = true; mode = 0 },
                    label = { Text("مراسلة سريعة", fontWeight = if (mode == 0) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = msgChipColors,
                    modifier = Modifier.testTag("messages_tab_quick"),
                )
            }
            item {
                FilterChip(
                    selected = mode == 1,
                    onClick = { userPickedMode = true; mode = 1 },
                    label = { Text("إنشاء رسالة", fontWeight = if (mode == 1) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = msgChipColors,
                    modifier = Modifier.testTag("messages_tab_compose"),
                )
            }
            item {
                FilterChip(
                    selected = mode == 2,
                    onClick = { userPickedMode = true; mode = 2 },
                    label = { Text("القوالب والجماعي (${quickReplies.size})", fontWeight = if (mode == 2) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = msgChipColors,
                    modifier = Modifier.testTag("messages_tab_templates"),
                )
            }
        }

        messagesStateHolder.SaveableStateProvider(key = "sms_mode_$mode") {
        when (mode) {
            3 -> {
                if (smsThreads.isEmpty()) {
                    EmptyCallsIllustration(
                        title = "لا توجد رسائل نصية بعد",
                        subtitle = if (isDefaultSmsApp) "ستظهر رسائلك الواردة والصادرة هنا مباشرة." else "فعّل تطبيق الهاتف كتطبيق الرسائل الافتراضي لقراءة الرسائل هنا.",
                        actionLabel = "إنشاء رسالة جديدة",
                        onAction = { mode = 1 },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    SmsInboxThreadsList(
                        modifier = Modifier.weight(1f),
                        threads = smsThreads,
                        contacts = contacts,
                        extras = smsExtras,
                        settings = settings,
                        showAvatars = settings.showAvatars,
                        avatarDp = avatarDp,
                        cardCorner = cardCorner,
                        onOpenThread = { onOpenThread(it) },
                        onBlockNumbers = onBlockNumbers,
                        onCheckStarredInThreads = onCheckStarredInThreads,
                        onDeleteThreads = onDeleteThreads,
                        onArchiveThreads = onArchiveThreads,
                        onPinThreads = onPinThreads,
                        onMarkThreadsUnread = onMarkThreadsUnread,
                        onSaveQuickSlot = onSaveQuickSlot,
                        onSwapQuickSlots = onSwapQuickSlots,
                        onClearQuickSlot = onClearQuickSlot,
                    )
                }
            }

            0 -> {
                AppSearchPill(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "ابحث بالاسم أو الرقم للمراسلة...",
                    modifier = Modifier.padding(bottom = 8.dp),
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
                            itemsIndexed(recentNumbers, key = { idx, item -> "rec_${idx}_${item.second}" }) { _, (name, num, meta) ->
                                MessageRecipientCard(
                                    displayName = name,
                                    number = num,
                                    subtitle = ArabicPhoneUtils.formatRelativeTime(meta.first),
                                    photoUri = meta.second,
                                    showAvatars = settings.showAvatars,
                                    showNumber = settings.showNumbersInList || name == num,
                                    avatarSizeDp = avatarDp,
                                    rowVertDp = rowVert,
                                    cardCornerDp = cardCorner,
                                    onSms = {
                                        if (isDefaultSmsApp) onOpenThread(num)
                                        else onSendSms(num, draftBody, settings.defaultSmsSim)
                                    },
                                    onWhatsApp = { onOpenWhatsApp(num, draftBody, false) },
                                    onTelegram = { onOpenTelegram(num) },
                                    onSelectForCompose = {
                                        if (isDefaultSmsApp) onOpenThread(num)
                                        else { draftNumber = num; mode = 1 }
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
                                    onSms = {
                                        if (isDefaultSmsApp) onOpenThread(contact.primaryNumber)
                                        else onSendSms(contact.primaryNumber, draftBody, settings.defaultSmsSim)
                                    },
                                    onWhatsApp = { onOpenWhatsApp(contact.primaryNumber, draftBody, false) },
                                    onTelegram = { onOpenTelegram(contact.primaryNumber) },
                                    onSelectForCompose = {
                                        if (isDefaultSmsApp) onOpenThread(contact.primaryNumber)
                                        else { draftNumber = contact.primaryNumber; mode = 1 }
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
    if (showScheduledDialog) {
        SmsScheduledDialog(
            initialAddress = draftNumber,
            initialBody = draftBody,
            defaultSim = settings.defaultSmsSim,
            sim1Label = settings.sim1Label,
            sim2Label = settings.sim2Label,
            onDismiss = { showScheduledDialog = false },
            onShowMessage = onShowMessage,
        )
    }
}
