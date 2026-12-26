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

private data class KeypadKey(
    val digit: Char,
    val lettersEn: String,
    val lettersAr: String,
)

private val KEYPAD_ROWS = listOf(
    listOf(
        KeypadKey('1', "مهملات/بريد", "∞"),
        KeypadKey('2', "ABC", "أ ب ت ث"),
        KeypadKey('3', "DEF", "ج ح خ د"),
    ),
    listOf(
        KeypadKey('4', "GHI", "ر ز س ش"),
        KeypadKey('5', "JKL", "ص ض ط ظ"),
        KeypadKey('6', "MNO", "ع غ ف ق"),
    ),
    listOf(
        KeypadKey('7', "PQRS", "ك ل م ن"),
        KeypadKey('8', "TUV", "ه و"),
        KeypadKey('9', "WXYZ", "ي ى"),
    ),
    listOf(
        KeypadKey('*', "", ""),
        KeypadKey('0', "+", ""),
        KeypadKey('#', "", ""),
    ),
)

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
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                onClick = {
                    allClips.firstOrNull()?.let { onReplaceInput(it) }
                    onDismissClipboard()
                },
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (allClips.size > 1) "${allClips.size} أرقام منسوخة في الحافظة" else "رقم منسوخ في الحافظة",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (allClips.size == 1) {
                                LtrPhoneText(allClips[0], color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        IconButton(onClick = onDismissClipboard) {
                            Icon(Icons.Outlined.Close, contentDescription = "إغلاق", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (allClips.size > 1) {
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(allClips, key = { it }) { clipNum ->
                                androidx.compose.material3.FilterChip(
                                    selected = false,
                                    onClick = {
                                        onReplaceInput(clipNum)
                                        onDismissClipboard()
                                    },
                                    label = { LtrPhoneText(clipNum) },
                                )
                            }
                        }
                    }
                }
            }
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

        // Digits Grid (always LTR inside RTL app so 1-2-3 stays standard phone layout!)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = keypadWidthModifier.widthIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(if (settings.compactDensity) 8.dp else 12.dp),
            ) {
                KEYPAD_ROWS.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        row.forEach { key ->
                            val sd = if (key.digit in '1'..'9') speedMap[key.digit.digitToInt()] else null
                            val keyShape = when (settings.keypadStyle) {
                                KeypadStyle.CIRCLE -> CircleShape
                                KeypadStyle.ROUNDED -> RoundedCornerShape(22.dp)
                                KeypadStyle.MINIMAL -> RoundedCornerShape(12.dp)
                            }
                            val bg = when (settings.keypadStyle) {
                                KeypadStyle.MINIMAL -> Color.Transparent
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val btnH = when {
                                settings.elderlyMode -> 74.dp
                                settings.compactDensity -> 56.dp
                                else -> 66.dp
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp)
                                    .height(btnH)
                                    .clip(keyShape)
                                    .background(bg)
                                    .combinedClickable(
                                        onClick = { onAppend(key.digit) },
                                        onLongClick = {
                                            when {
                                                key.digit == '0' -> onAppend('+')
                                                key.digit == '1' && settings.voicemailSim1.isNotBlank() -> onCall(settings.voicemailSim1, 1)
                                                sd != null -> onCall(sd.phoneNumber, settings.defaultSim)
                                            }
                                        },
                                    )
                                    .testTag("keypad_btn_${key.digit}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = key.digit.toString(),
                                        fontSize = if (settings.elderlyMode) 30.sp else 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (sd != null) {
                                        Text(
                                            text = sd.label.take(7),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                        )
                                    } else if (key.lettersAr.isNotEmpty() || key.lettersEn.isNotEmpty()) {
                                        Text(
                                            text = if (key.digit == '0') "+" else if (key.digit == '1') "بريد" else key.lettersEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Call Action Row (Dual SIM or Single Luxury Salmon Pill)
        Row(
            modifier = keypadWidthModifier.widthIn(max = 420.dp).padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (sims.size >= 2) {
                Button(
                    onClick = { onCall(input, 1) },
                    modifier = Modifier.weight(1f).height(58.dp).padding(horizontal = 4.dp).testTag("call_sim1_button"),
                    shape = RoundedCornerShape(30.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = SimOneColor),
                ) {
                    Icon(Icons.Default.SimCard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(settings.sim1Label.take(10), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onCall(input, 2) },
                    modifier = Modifier.weight(1f).height(58.dp).padding(horizontal = 4.dp).testTag("call_sim2_button"),
                    shape = RoundedCornerShape(30.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = SimTwoColor),
                ) {
                    Icon(Icons.Default.SimCard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(settings.sim2Label.take(10), fontWeight = FontWeight.Bold)
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 160.dp, height = 62.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.linearGradient(listOf(SalmonPrimary, SalmonDeep))
                        )
                        .clickable { onCall(input, 1) }
                        .testTag("call_primary_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Call, contentDescription = "اتصال", tint = Color.White, modifier = Modifier.size(26.dp))
                        Text("اتصال", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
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
