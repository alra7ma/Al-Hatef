package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.system.SmsSearchEngine
import com.example.system.SmsThreadSummary
import com.example.ui.components.ContactAvatar
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.components.tapOrLongPress750
import com.example.util.ArabicPhoneUtils

@Composable
internal fun SmsInboxThreadCard(
    thread: SmsThreadSummary,
    threadKey: String,
    matched: ContactEntry?,
    isSelected: Boolean,
    isPinned: Boolean,
    isArch: Boolean,
    isUnread: Boolean,
    isSearching: Boolean,
    inSelection: Boolean,
    matchCount: Int,
    searchQuery: String,
    settings: AppSettings,
    showAvatars: Boolean,
    avatarDp: Dp,
    cardCorner: Dp,
    rowPadV: Dp,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val title = matched?.displayName ?: ArabicPhoneUtils.formatLtr(thread.address)
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.secondaryContainer
        isUnread -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val baseSnippet = when {
        thread.isLastFailed -> "فشل الإرسال: ${thread.lastBody}"
        thread.isOutgoingLast && settings.sms.showSenderPrefix -> "أنت: ${thread.lastBody}"
        else -> thread.lastBody
    }
    val snippetText = SmsSearchEngine.buildHighlightedSnippet(
        text = baseSnippet,
        rawQuery = searchQuery,
        highlightBg = MaterialTheme.colorScheme.primaryContainer,
        highlightFg = MaterialTheme.colorScheme.primary,
    )
    val titleText = SmsSearchEngine.buildHighlightedSnippet(
        text = title,
        rawQuery = searchQuery,
        highlightBg = MaterialTheme.colorScheme.primaryContainer,
        highlightFg = MaterialTheme.colorScheme.primary,
    )
    Surface(
        shape = RoundedCornerShape(cardCorner),
        color = bgColor,
        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cardCorner))
            .tapOrLongPress750(
                onClick = onClick,
                onLongPress = onLongPress,
            )
            .testTag("sms_thread_card_$threadKey"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = rowPadV),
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
                            text = titleText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isSearching && isArch) {
                            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                                Text(
                                    "مؤرشفة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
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
                        text = snippetText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (thread.isLastFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = settings.sms.previewLines.coerceIn(1, 3),
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (settings.sms.showSimBadges && thread.lastSimSlot in 1..2) {
                        val c = simColorFor(
                            if (thread.lastSimSlot == 1) settings.sim1ColorHex else settings.sim2ColorHex,
                            thread.lastSimSlot,
                        )
                        val ic = simIconFor(if (thread.lastSimSlot == 1) settings.sim1IconName else settings.sim2IconName)
                        Icon(ic, contentDescription = "SIM ${thread.lastSimSlot}", tint = c, modifier = Modifier.size(14.dp))
                    }
                }
            }
            if (isSearching && matchCount > 0) {
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "$matchCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            } else if (isUnread) {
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
