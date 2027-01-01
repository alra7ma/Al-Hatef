package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactEntry
import com.example.data.model.PhoneNumberItem
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppBusinessGreen
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ArabicPhoneUtils

enum class ContactNumberAction(val labelAr: String) {
    CALL("اختر رقماً للاتصال"),
    SMS("اختر رقماً لإرسال رسالة"),
    WHATSAPP("اختر رقماً لواتساب"),
    WHATSAPP_BIZ("اختر رقماً لواتساب للأعمال"),
    TELEGRAM("اختر رقماً لتيليجرام"),
    SELECT("اختر أحد الأرقام"),
}

fun distinctValidNumbers(contact: ContactEntry): List<PhoneNumberItem> {
    val result = mutableListOf<PhoneNumberItem>()
    for (item in contact.numbers) {
        val cleaned = item.number.trim()
        if (cleaned.isNotBlank() && result.none { ArabicPhoneUtils.numbersMatch(it.number, cleaned) }) {
            result += item.copy(number = cleaned)
        }
    }
    if (result.isEmpty() && contact.primaryNumber.isNotBlank()) {
        result += PhoneNumberItem(contact.primaryNumber.trim(), "موبايل", true)
    }
    return result
}

fun hasMultipleNumbers(contact: ContactEntry): Boolean = distinctValidNumbers(contact).size > 1

private fun actionVisual(action: ContactNumberAction, fallbackTint: Color): Pair<ImageVector, Color> = when (action) {
    ContactNumberAction.CALL -> Icons.Default.Call to CallIncomingGreen
    ContactNumberAction.SMS -> Icons.Outlined.Sms to fallbackTint
    ContactNumberAction.WHATSAPP -> Icons.AutoMirrored.Filled.Chat to WhatsAppGreen
    ContactNumberAction.WHATSAPP_BIZ -> Icons.AutoMirrored.Filled.Chat to WhatsAppBusinessGreen
    ContactNumberAction.TELEGRAM -> Icons.AutoMirrored.Filled.Send to TelegramBlue
    ContactNumberAction.SELECT -> Icons.Default.Phone to fallbackTint
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneNumberPickerSheet(
    contact: ContactEntry,
    action: ContactNumberAction = ContactNumberAction.CALL,
    onPickNumber: (String) -> Unit,
    onCopyNumber: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val numbers = remember(contact.id, contact.numbers, contact.primaryNumber) { distinctValidNumbers(contact) }
    val (actionIcon, actionColor) = actionVisual(action, MaterialTheme.colorScheme.primary)
    val countLabel = if (numbers.size == 2) "رقمان" else "${numbers.size} أرقام"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ContactAvatar(
                    name = contact.displayName,
                    photoUri = contact.photoUri,
                    size = 50.dp,
                    isStarred = contact.isStarred,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = contact.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = action.labelAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                numbers.forEachIndexed { idx, item ->
                    Surface(
                        onClick = {
                            onDismiss()
                            onPickNumber(item.number)
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = appCardBorder(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .testTag("number_picker_item_$idx"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = actionColor.copy(alpha = 0.14f),
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = actionIcon,
                                        contentDescription = null,
                                        tint = actionColor,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                LtrPhoneText(
                                    number = item.number,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = item.typeLabel.ifBlank { "موبايل" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                        )
                                    }
                                    if (item.isPrimary) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                text = "الأساسي",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (onCopyNumber != null) {
                                IconButton(
                                    onClick = { onCopyNumber(item.number) },
                                    modifier = Modifier.testTag("number_picker_copy_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "نسخ الرقم",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
