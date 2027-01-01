package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomGroupEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.TelegramBrandIcon
import com.example.ui.components.WhatsAppBrandIcon
import com.example.ui.components.WhatsAppBusinessBrandIcon

@Composable
internal fun MessageComposeSection(
    modifier: Modifier,
    draftNumber: String,
    draftBody: String,
    quickReplies: List<QuickReplyEntity>,
    settings: AppSettings,
    cardCorner: Dp,
    onDraftNumberChange: (String) -> Unit,
    onDraftBodyChange: (String) -> Unit,
    onSendSms: (number: String, body: String, simSlot: Int) -> Unit,
    onOpenWhatsApp: (number: String, body: String, business: Boolean) -> Unit,
    onOpenTelegram: (number: String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    topChrome: (@Composable () -> Unit)? = null,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 6.dp),
    ) {
        if (topChrome != null) {
            item(key = "msg_compose_chrome") { topChrome() }
        }
        item {
            Card(
                shape = RoundedCornerShape(cardCorner),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftNumber,
                        onValueChange = onDraftNumberChange,
                        label = { Text("رقم المستلم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("messages_recipient_input"),
                    )
                    OutlinedTextField(
                        value = draftBody,
                        onValueChange = onDraftBodyChange,
                        label = { Text("نص الرسالة") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("messages_body_input"),
                    )
                    if (settings.sms.showCharCounter) {
                        SmsSegmentCounterBar(text = draftBody)
                    }
                    if (quickReplies.isNotEmpty()) {
                        Text("إدراج قالب سريع:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickReplies, key = { it.id }) { qr ->
                                FilterChip(
                                    selected = draftBody == qr.body,
                                    onClick = { onDraftBodyChange(qr.body) },
                                    label = { Text(qr.title) },
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onSendSms(draftNumber, draftBody, settings.defaultSmsSim) },
                        enabled = draftNumber.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("messages_send_sms_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when (settings.defaultSmsSim) {
                                1 -> "إرسال SMS عبر ${settings.sim1Label}"
                                2 -> "إرسال SMS عبر ${settings.sim2Label}"
                                else -> "إرسال رسالة SMS"
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { onOpenWhatsApp(draftNumber, draftBody, false) },
                            enabled = draftNumber.isNotBlank(),
                            modifier = Modifier.size(48.dp),
                        ) {
                            WhatsAppBrandIcon(size = 30.dp, contentDescription = "واتساب")
                        }
                        IconButton(
                            onClick = { onOpenWhatsApp(draftNumber, draftBody, true) },
                            enabled = draftNumber.isNotBlank(),
                            modifier = Modifier.size(48.dp),
                        ) {
                            WhatsAppBusinessBrandIcon(size = 30.dp, contentDescription = "واتساب للأعمال")
                        }
                        IconButton(
                            onClick = { onOpenTelegram(draftNumber) },
                            enabled = draftNumber.isNotBlank(),
                            modifier = Modifier.size(48.dp),
                        ) {
                            TelegramBrandIcon(size = 30.dp, contentDescription = "تيليجرام")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { if (draftBody.isNotBlank()) onCopy(draftBody) },
                            enabled = draftBody.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("نسخ النص")
                        }
                        OutlinedButton(
                            onClick = { if (draftBody.isNotBlank()) onShare(draftBody) },
                            enabled = draftBody.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("مشاركة")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MessageTemplatesAndGroupSection(
    modifier: Modifier,
    contacts: List<ContactEntry>,
    quickReplies: List<QuickReplyEntity>,
    customGroups: List<CustomGroupEntity>,
    selectedNumbers: SnapshotStateList<String>,
    draftBody: String,
    defaultSmsSim: Int,
    cardCorner: Dp,
    onSendGroupSms: (numbers: List<String>, body: String, simSlot: Int) -> Unit,
    onUseTemplate: (String) -> Unit,
    onShowAddTemplate: () -> Unit,
    onCopy: (String) -> Unit,
    onDeleteQuickReply: (Long) -> Unit,
    topChrome: (@Composable () -> Unit)? = null,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 6.dp),
    ) {
        if (topChrome != null) {
            item(key = "msg_templates_chrome") { topChrome() }
        }
        item {
            Card(
                shape = RoundedCornerShape(cardCorner),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("إرسال جماعي (${selectedNumbers.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        if (selectedNumbers.isNotEmpty()) {
                            TextButton(onClick = { selectedNumbers.clear() }) { Text("مسح الاختيار") }
                        }
                    }
                    if (customGroups.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(customGroups, key = { it.id }) { grp ->
                                val members = contacts.filter { it.customTag == grp.name }.map { it.primaryNumber }
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        members.forEach { n -> if (n !in selectedNumbers) selectedNumbers.add(n) }
                                    },
                                    label = { Text("${grp.name} (${members.size})") },
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onSendGroupSms(selectedNumbers.toList(), draftBody, defaultSmsSim) },
                        enabled = selectedNumbers.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("فتح رسالة جماعية في تطبيق الرسائل")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("قوالب الرسائل الجاهزة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TextButton(onClick = onShowAddTemplate) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("قالب جديد")
                }
            }
        }

        items(quickReplies, key = { it.id }) { qr ->
            Card(
                shape = RoundedCornerShape(cardCorner),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                onClick = { onUseTemplate(qr.body) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(qr.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(qr.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onCopy(qr.body) }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onDeleteQuickReply(qr.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (contacts.isNotEmpty()) {
            item {
                Text(
                    "اختر مستلمين للإرسال الجماعي",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
            items(contacts.filter { !it.isVaulted && !it.isArchived }.take(30), key = { "grp_sel_${it.id}" }) { c ->
                val checked = c.primaryNumber in selectedNumbers
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = {
                        if (checked) selectedNumbers.remove(c.primaryNumber) else selectedNumbers.add(c.primaryNumber)
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (checked) selectedNumbers.remove(c.primaryNumber) else selectedNumbers.add(c.primaryNumber)
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            LtrPhoneText(c.primaryNumber, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AddMessageTemplateDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, body: String, category: String) -> Unit,
) {
    var tplTitle by remember { mutableStateOf("") }
    var tplBody by remember { mutableStateOf("") }
    var tplCategory by remember { mutableStateOf("عام") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة قالب رسالة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = tplTitle, onValueChange = { tplTitle = it }, label = { Text("عنوان القالب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tplBody, onValueChange = { tplBody = it }, label = { Text("نص الرسالة") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tplCategory, onValueChange = { tplCategory = it }, label = { Text("التصنيف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = tplTitle.isNotBlank() && tplBody.isNotBlank(),
                onClick = { onSave(tplTitle, tplBody, tplCategory.ifBlank { "عام" }) },
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
internal fun MessageRecipientCard(
    displayName: String,
    number: String,
    subtitle: String,
    photoUri: String?,
    showAvatars: Boolean,
    showNumber: Boolean,
    avatarSizeDp: Dp,
    rowVertDp: Dp,
    cardCornerDp: Dp,
    onSms: () -> Unit,
    onWhatsApp: () -> Unit,
    onTelegram: () -> Unit,
    onSelectForCompose: () -> Unit,
) {
    Card(
        onClick = onSelectForCompose,
        shape = RoundedCornerShape(cardCornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = rowVertDp, bottom = rowVertDp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showAvatars) {
                ContactAvatar(displayName, photoUri, size = avatarSizeDp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (showNumber) {
                    LtrPhoneText(number, style = MaterialTheme.typography.bodySmall)
                }
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                IconButton(onClick = onSms, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Sms, contentDescription = "رسالة SMS", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onWhatsApp, modifier = Modifier.size(48.dp)) {
                    WhatsAppBrandIcon(size = 20.dp)
                }
                IconButton(onClick = onTelegram, modifier = Modifier.size(48.dp)) {
                    TelegramBrandIcon(size = 20.dp)
                }
            }
        }
    }
}
