package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FavoriteGold

@Composable
internal fun SmsStarredDeleteDialog(
    onDeleteAll: () -> Unit,
    onDeleteExceptStarred: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأكيد الحذف", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                text = "هذه الرسائل تحتوي على رسائل مميزة بنجمة، هل تود حذفها؟",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) { Text("لا") }
                    TextButton(onClick = onDeleteAll) {
                        Text("نعم", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = onDeleteExceptStarred) {
                    Text("حذف الكل ما عدا المميزة", fontWeight = FontWeight.Bold)
                }
            }
        },
    )
}

@Composable
internal fun SmsSelectionActionHeader(
    selectedCount: Int,
    allStarred: Boolean = false,
    showStarAction: Boolean = false,
    onToggleStar: () -> Unit = {},
    onClose: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "إلغاء التحديد")
                }
                Text(
                    text = "تم تحديد $selectedCount",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            if (showStarAction) {
                IconButton(onClick = onToggleStar, modifier = Modifier.testTag("sms_selection_star_toggle")) {
                    Icon(
                        if (allStarred) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (allStarred) "إزالة النجمة" else "تمييز بنجمة",
                        tint = if (allStarred) FavoriteGold else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SmsMessagesBottomSelectionBar(
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onForward: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmsBarActionItem(Icons.Default.SelectAll, "تحديد الكل", onClick = onSelectAll, modifier = Modifier.weight(1f).testTag("sms_msg_select_all"))
            SmsBarActionItem(Icons.Default.Share, "مشاركة", onClick = onShare, modifier = Modifier.weight(1f).testTag("sms_msg_share"))
            SmsBarActionItem(Icons.Default.ContentCopy, "نسخ", onClick = onCopy, modifier = Modifier.weight(1f).testTag("sms_msg_copy"))
            SmsBarActionItem(Icons.Default.Delete, "حذف", tint = MaterialTheme.colorScheme.error, onClick = onDelete, modifier = Modifier.weight(1f).testTag("sms_msg_delete"))
            SmsBarActionItem(Icons.AutoMirrored.Filled.Send, "إرسال", tint = MaterialTheme.colorScheme.primary, onClick = onForward, modifier = Modifier.weight(1f).testTag("sms_msg_forward"))
        }
    }
}

@Composable
internal fun SmsInboxSelectionActionBar(
    isPinnedAll: Boolean,
    isArchivedView: Boolean,
    onSelectAll: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit,
    onArchive: () -> Unit,
    onPin: () -> Unit,
    onMarkUnread: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SmsBarActionItem(Icons.Default.SelectAll, "تحديد الكل", onClick = onSelectAll, modifier = Modifier.weight(1f).testTag("sms_inbox_select_all"))
                SmsBarActionItem(Icons.Default.Block, "حظر", tint = MaterialTheme.colorScheme.error, onClick = onBlock, modifier = Modifier.weight(1f).testTag("sms_inbox_block"))
                SmsBarActionItem(Icons.Default.Delete, "حذف", tint = MaterialTheme.colorScheme.error, onClick = onDelete, modifier = Modifier.weight(1f).testTag("sms_inbox_delete"))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SmsBarActionItem(Icons.Default.Archive, if (isArchivedView) "إلغاء الأرشفة" else "أرشفة", onClick = onArchive, modifier = Modifier.weight(1f).testTag("sms_inbox_archive"))
                SmsBarActionItem(Icons.Default.PushPin, if (isPinnedAll) "إلغاء التثبيت" else "تثبيت بالأعلى", tint = MaterialTheme.colorScheme.primary, onClick = onPin, modifier = Modifier.weight(1f).testTag("sms_inbox_pin"))
                SmsBarActionItem(Icons.Default.MarkEmailUnread, "تحديد كغير مقروءة", onClick = onMarkUnread, modifier = Modifier.weight(1f).testTag("sms_inbox_mark_unread"))
            }
        }
    }
}

@Composable
private fun SmsBarActionItem(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
