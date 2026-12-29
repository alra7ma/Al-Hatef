package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.data.model.CallLogEntry
import com.example.data.model.SwipeAction
import com.example.ui.components.CallReminderDialog
import com.example.ui.components.appCardBorder
import com.example.ui.components.ContactAvatar
import com.example.ui.components.CopyableText
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.WhatsAppBrandIcon
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ArabicPhoneUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CallLogDetailSheet(
    log: CallLogEntry,
    allLogs: List<CallLogEntry>,
    noteText: String,
    onNoteTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onCall: (String, Int) -> Unit,
    onWhatsApp: (String) -> Unit,
    onSms: (String) -> Unit,
    onCopy: (String) -> Unit,
    onTogglePin: (CallLogEntry) -> Unit,
    onToggleStar: (CallLogEntry) -> Unit,
    onMarkCallbackDone: (CallLogEntry, Boolean) -> Unit,
    onAddNote: (String, String) -> Unit,
    onAddReminder: (String, String, String, Long) -> Unit,
    onBlock: (String) -> Unit,
    onDeleteLog: (CallLogEntry) -> Unit,
) {
    val callerStats = remember(log.number, allLogs) {
        val matching = allLogs.filter { ArabicPhoneUtils.numbersMatch(it.number, log.number) }
        Triple(
            matching.size,
            matching.count { it.direction == CallDirection.MISSED },
            matching.sumOf { it.durationSec.coerceAtLeast(0L) },
        )
    }
    var showReminderDialog by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ContactAvatar(log.cachedName ?: log.number, photoUri = log.photoUri, size = 54.dp, isStarred = log.isStarred)
                Column(modifier = Modifier.weight(1f)) {
                    CopyableText(log.cachedName ?: "رقم غير مسجل", style = MaterialTheme.typography.titleLarge)
                    LtrPhoneText(log.number, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${ArabicPhoneUtils.formatExactTime(log.timestamp)} • ${ArabicPhoneUtils.formatDuration(log.durationSec)}" +
                            if (log.countryName.isNotBlank()) " • ${log.countryFlag} ${log.countryName}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                IconButton(onClick = { onCall(log.number, log.simSlot); onDismiss() }) {
                    Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen)
                }
                IconButton(onClick = { onWhatsApp(log.number); onDismiss() }) {
                    WhatsAppBrandIcon(size = 24.dp)
                }
                IconButton(onClick = { onSms(log.number); onDismiss() }) {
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

            OutlinedTextField(
                value = noteText,
                onValueChange = onNoteTextChange,
                label = { Text("أضف ملاحظة على هذه المكالمة") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = noteText.isNotBlank(),
                    onClick = {
                        onAddNote(log.number, noteText)
                        onNoteTextChange("")
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("حفظ الملاحظة") }
                OutlinedButton(
                    onClick = { showReminderDialog = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.AccessAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تذكير بالاتصال")
                }
            }

            if (log.direction == CallDirection.MISSED || log.direction == CallDirection.REJECTED || log.callbackDone) {
                OutlinedButton(
                    onClick = { onMarkCallbackDone(log, !log.callbackDone) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (log.callbackDone) "تمت المعاودة ✓ (اضغط لإلغاء العلامة)" else "وضع علامة: تمت المعاودة")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onBlock(log.number); onDismiss() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Block, contentDescription = null, tint = CallMissedRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("حظر", color = CallMissedRed)
                }
                OutlinedButton(
                    onClick = { onDeleteLog(log); onDismiss() },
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

    if (showReminderDialog) {
        CallReminderDialog(
            initialName = log.cachedName.orEmpty(),
            initialPhone = log.number,
            onDismiss = { showReminderDialog = false },
            onConfirm = { name, phone, title, dueAt ->
                onAddReminder(name, phone, title, dueAt)
                onDismiss()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SwipeableCallLogRow(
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

    val allowStart = settings.swipeRightAction != SwipeAction.NONE &&
        (settings.swipeRightAction != SwipeAction.CALL || settings.swipeCallBackEnabled)
    val allowEnd = settings.swipeLeftAction != SwipeAction.NONE &&
        (settings.swipeLeftAction != SwipeAction.CALL || settings.swipeCallBackEnabled)

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = allowStart,
        enableDismissFromEndToStart = allowEnd,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val color by animateColorAsState(
                targetValue = when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> swipeActionColor(settings.swipeRightAction)
                    SwipeToDismissBoxValue.EndToStart -> swipeActionColor(settings.swipeLeftAction)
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
            val cardCorner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
            val rowVert = if (settings.compactDensity) (settings.listRowPaddingDp - 3).coerceAtLeast(5).dp else settings.listRowPaddingDp.coerceIn(6, 22).dp
            val avatarDp = settings.avatarSizeDp.coerceIn(32, 64).dp
            val rawName = log.cachedName?.let { if (settings.recentsLastNameFirst) com.example.data.model.formatLastNameFirst(it) else it }
            val carrierHint = remember(log.number, settings.recentsShowCarrierName) {
                if (settings.recentsShowCarrierName) ArabicPhoneUtils.detectCarrierHint(log.number) else ""
            }
            val countSuffix = if (settings.recentsShowCallCount && log.count > 1) " (${log.count})" else ""
            Card(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(cardCorner),
                border = appCardBorder(alpha = 0.35f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = rowVert),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (settings.showAvatars) {
                        ContactAvatar(log.cachedName ?: log.number, photoUri = log.photoUri, size = avatarDp, isStarred = log.isStarred)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (log.isPinned) {
                                Icon(Icons.Default.PushPin, contentDescription = "مثبت", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            }
                            CopyableText(
                                text = (rawName ?: log.number) + countSuffix,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (settings.recentsLighterNames) FontWeight.Normal else FontWeight.SemiBold
                                ),
                                color = if (log.direction == CallDirection.MISSED) CallMissedRed else MaterialTheme.colorScheme.onSurface,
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
                            if (carrierHint.isNotBlank()) {
                                Text("• $carrierHint", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                            }
                            if (settings.recentsShowDuration && log.durationSec > 0L) {
                                Text("• ${ArabicPhoneUtils.formatDuration(log.durationSec)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            if (settings.recentsShowSimBadge && log.simSlot in 1..2) {
                                val simColor = simColorFor(
                                    if (log.simSlot == 1) settings.sim1ColorHex else settings.sim2ColorHex,
                                    log.simSlot,
                                )
                                val simIcon = simIconFor(if (log.simSlot == 1) settings.sim1IconName else settings.sim2IconName)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = simColor.copy(alpha = 0.16f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(simIcon, contentDescription = null, tint = simColor, modifier = Modifier.size(11.dp))
                                        Text(
                                            text = if (log.simSlot == 1) settings.sim1Label.take(6) else settings.sim2Label.take(6),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = simColor,
                                        )
                                    }
                                }
                            }
                        }
                        if (log.note.isNotBlank()) {
                            CopyableText(log.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        val timeText = if (settings.recentsShowTimeForOlder) {
                            "${ArabicPhoneUtils.formatDayHeader(log.timestamp)} ${ArabicPhoneUtils.formatExactTime(log.timestamp)}"
                        } else {
                            ArabicPhoneUtils.formatExactTime(log.timestamp)
                        }
                        Text(timeText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        IconButton(onClick = onCallClick) {
                            if (settings.recentsTapAction == "CALL") {
                                Icon(Icons.Default.Info, contentDescription = "التفاصيل", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(21.dp))
                            } else {
                                Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                }
            }
        }
    )
}

private fun swipeActionColor(action: SwipeAction): Color = when (action) {
    SwipeAction.CALL -> CallIncomingGreen
    SwipeAction.WHATSAPP -> WhatsAppGreen
    SwipeAction.SMS, SwipeAction.COPY -> CallOutgoingBlue
    SwipeAction.BLOCK -> CallMissedRed
    SwipeAction.NONE -> Color.Transparent
}
