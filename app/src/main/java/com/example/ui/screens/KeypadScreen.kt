package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SpeedDialEntity
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.data.model.KeypadStyle
import com.example.data.model.SimInfo
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LtrPhoneText
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.ui.theme.SimOneColor
import com.example.ui.theme.SimTwoColor
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ArabicPhoneUtils

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadScreen(
    input: String,
    matches: List<ContactEntry>,
    clipboardPhone: String?,
    clipboardPhones: List<String> = emptyList(),
    speedDial: List<SpeedDialEntity>,
    sims: List<SimInfo>,
    settings: AppSettings,
    onAppend: (Char) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onReplaceInput: (String) -> Unit,
    onCall: (String, Int) -> Unit,
    onAutoRedial: (String, Int) -> Unit = { _, _ -> },
    onWhatsApp: (String) -> Unit,
    onSms: (String) -> Unit,
    onAddContact: (String, String) -> Unit,
    onContactClick: (ContactEntry) -> Unit,
    onDismissClipboard: () -> Unit,
    onCopy: (String) -> Unit,
    onOpenUssd: () -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    val country = remember(input) { ArabicPhoneUtils.detectCountry(input) }
    val carrier = remember(input) { ArabicPhoneUtils.detectCarrierHint(input) }
    val speedMap = remember(speedDial) { speedDial.filter { it.page == 1 }.associateBy { it.slot } }

    val keypadWidthModifier = if (settings.oneHandedMode) Modifier.fillMaxWidth(0.84f) else Modifier.fillMaxWidth()
    val horizontalAlign = when {
        settings.oneHandedMode && settings.oneHandedRight -> Alignment.End
        settings.oneHandedMode && !settings.oneHandedRight -> Alignment.Start
        else -> Alignment.CenterHorizontally
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = horizontalAlign,
    ) {
        // Greeting & Quick Header
        if (input.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = ArabicPhoneUtils.greetingByHour(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "ابحث بالاسم أو الرقم باستخدام لوحة T9 العربية",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenUssd, modifier = Modifier.testTag("open_ussd_button")) {
                    Icon(Icons.Outlined.Tag, contentDescription = "رموز USSD", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Clipboard Auto-detect Chip (single or multi-number picker!)
        AnimatedVisibility(visible = clipboardPhone != null && input.isEmpty()) {
            val allClips = if (clipboardPhones.isNotEmpty()) clipboardPhones else listOfNotNull(clipboardPhone)
            KeypadClipboardBanner(
                allClips = allClips,
                onSelect = onReplaceInput,
                onDismiss = onDismissClipboard,
            )
        }

        // T9 Smart Matches List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (matches.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(matches, key = { it.id }) { contact ->
                        Card(
                            onClick = { onContactClick(contact) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ContactAvatar(contact.displayName, contact.photoUri, size = 40.dp, isStarred = contact.isStarred, tag = contact.customTag)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val hint = contact.organization.ifBlank { contact.customTag }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        LtrPhoneText(contact.primaryNumber, style = MaterialTheme.typography.bodySmall)
                                        if (hint.isNotBlank()) {
                                            Text("• $hint", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                IconButton(onClick = { onWhatsApp(contact.primaryNumber) }) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "واتساب", tint = WhatsAppGreen, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onCall(contact.primaryNumber, contact.preferredSim) }) {
                                    Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
            } else if (input.isNotBlank()) {
                // Quick Actions for Unsaved / Typed Number
                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("keypad_add_contact")) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("حفظ الرقم")
                        }
                        OutlinedButton(onClick = { onWhatsApp(input) }, modifier = Modifier.testTag("keypad_whatsapp")) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("واتساب")
                        }
                        OutlinedButton(onClick = { onSms(input) }) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("رسالة")
                        }
                    }
                    if (input.startsWith("+") || input.startsWith("00")) {
                        TextButton(onClick = { onReplaceInput(ArabicPhoneUtils.togglePlusAnd00(input)) }) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تحويل بين + و 00")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onAppend(',') }) {
                            Text("وقفة IVR (,)")
                        }
                        TextButton(onClick = { onAppend(';') }) {
                            Text("انتظار تحويل (;)")
                        }
                        TextButton(onClick = { onAutoRedial(input, settings.defaultSim) }) {
                            Text("إعادة مؤقتة")
                        }
                    }
                }
            }
        }

        // Typed Number Display
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    if (input.isNotEmpty()) {
                        IconButton(onClick = { onCopy(input) }, modifier = Modifier.align(Alignment.Center)) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "نسخ", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = input.ifEmpty { " " },
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontSize = when {
                                input.length > 14 -> 22.sp
                                input.length > 10 -> 28.sp
                                settings.elderlyMode -> 38.sp
                                else -> 34.sp
                            },
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).testTag("dial_display"),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = { onDelete() },
                            onLongClick = { onClear() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (input.isNotEmpty()) {
                        Icon(
                            Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "حذف رقم",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Live Country / World Clock / Carrier Badge
            if (country != null || carrier.isNotBlank()) {
                val localTime = country?.let { ArabicPhoneUtils.formatLocalTimeForOffset(it.utcOffsetHours) }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (localTime?.second == true) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = buildString {
                            if (country != null) append("${country.flag} ${country.nameAr}")
                            if (carrier.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(carrier)
                            }
                            if (localTime != null) {
                                append(" • ${localTime.first}")
                                if (localTime.second) append(" (ليل)")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (localTime?.second == true) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }

        KeypadDigitsGrid(
            keypadWidthModifier = keypadWidthModifier,
            speedMap = speedMap,
            settings = settings,
            onAppend = onAppend,
            onCall = onCall,
        )

        Spacer(Modifier.height(14.dp))

        KeypadCallActionRow(
            keypadWidthModifier = keypadWidthModifier,
            input = input,
            sims = sims,
            settings = settings,
            onCall = onCall,
        )
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("حفظ الرقم في الأسماء") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LtrPhoneText(input, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("الاسم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddContact(newName, input)
                    newName = ""
                    showAddDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            },
        )
    }
}
