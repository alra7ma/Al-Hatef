package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.model.SimInfo
import com.example.system.PrayerModeHelper
import com.example.ui.components.appCardBorder
import com.example.ui.components.ContactAvatar
import com.example.ui.components.CopyableText
import com.example.ui.components.DefaultDialerPromptBanner
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.WhatsAppBrandIcon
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
    isDefaultDialer: Boolean = true,
    onRequestDialerRole: () -> Unit = {},
    onActivatePrayerMode: (Int) -> Unit = {},
    onRestorePrayerMode: () -> Unit = {},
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
    onOpenSettings: () -> Unit = {},
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showPrayerDialog by remember { mutableStateOf(false) }
    var prayerBannerTick by remember { mutableIntStateOf(0) }
    var newName by remember { mutableStateOf("") }
    val activeSim = settings.defaultSim
    @Suppress("UNUSED_EXPRESSION")
    sims
    val country = remember(input) { ArabicPhoneUtils.detectCountry(input) }
    val carrier = remember(input) { ArabicPhoneUtils.detectCarrierHint(input) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) prayerBannerTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val prayerActive = remember(prayerBannerTick) { PrayerModeHelper.isActive(context) }
    val prayerRemMin = remember(prayerBannerTick, prayerActive) { PrayerModeHelper.remainingMinutes(context) }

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
        // Compact top bar (USSD shortcut on right, Settings on top-left in RTL)
        if (input.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (settings.keypadShowUssdButton) {
                    IconButton(onClick = onOpenUssd, modifier = Modifier.testTag("open_ussd_button")) {
                        Icon(Icons.Outlined.Tag, contentDescription = "رموز USSD", tint = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("keypad_open_settings")) {
                    Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (!isDefaultDialer && input.isEmpty()) {
            DefaultDialerPromptBanner(
                onSetDefault = onRequestDialerRole,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        AnimatedVisibility(visible = prayerActive) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.NotificationsOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "وضع الصلاة مفعّل • متبقي $prayerRemMin د",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            onRestorePrayerMode()
                            prayerBannerTick++
                        },
                    ) {
                        Text("إلغاء وإعادة الصوت", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Clipboard Auto-detect Chip (single or multi-number picker!)
        AnimatedVisibility(visible = settings.keypadShowPasteButton && clipboardPhone != null && input.isEmpty()) {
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
                            border = appCardBorder(alpha = 0.35f),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ContactAvatar(contact.displayName, contact.photoUri, size = 40.dp, isStarred = contact.isStarred, tag = contact.customTag)
                                Column(modifier = Modifier.weight(1f)) {
                                    CopyableText(contact.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val hint = contact.organization.ifBlank { contact.customTag }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        LtrPhoneText(contact.primaryNumber, style = MaterialTheme.typography.bodySmall)
                                        if (hint.isNotBlank()) {
                                            CopyableText("• $hint", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                IconButton(onClick = { onWhatsApp(contact.primaryNumber) }) {
                                    WhatsAppBrandIcon(size = 22.dp)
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
                @Suppress("UNUSED_EXPRESSION")
                onAutoRedial
                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                        val isCompact = maxWidth < 340.dp
                        val labelStyle = if (isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium
                        val iconSz = if (isCompact) 16.dp else 18.dp
                        val pad = PaddingValues(horizontal = if (isCompact) 6.dp else 10.dp, vertical = 8.dp)
                        val actions = listOf<Triple<String, String?, () -> Unit>>(
                            Triple("حفظ الرقم", "keypad_add_contact") { showAddDialog = true },
                            Triple("واتساب", "keypad_whatsapp") { onWhatsApp(input) },
                            Triple("رسالة", null) { onSms(input) },
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)) {
                            actions.forEachIndexed { idx, (label, tag, action) ->
                                OutlinedButton(
                                    onClick = action,
                                    contentPadding = pad,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).let { if (tag != null) it.testTag(tag) else it },
                                ) {
                                    when (idx) {
                                        0 -> Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(iconSz))
                                        1 -> WhatsAppBrandIcon(size = iconSz, contentDescription = null)
                                        else -> Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(iconSz))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text(label, style = labelStyle, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (input.startsWith("+") || input.startsWith("00")) {
                        TextButton(onClick = { onReplaceInput(ArabicPhoneUtils.togglePlusAnd00(input)) }) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تحويل بين + و 00")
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
                    if (input.isNotEmpty() && settings.keypadShowCopyButton) {
                        IconButton(onClick = { onCopy(input) }, modifier = Modifier.align(Alignment.Center)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val baseDialSp = settings.dialNumberSizeSp.coerceIn(22, 46)
                    Text(
                        text = input.ifEmpty { " " },
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontSize = when {
                                input.length > 14 -> (baseDialSp - 12).coerceAtLeast(18).sp
                                input.length > 10 -> (baseDialSp - 6).coerceAtLeast(22).sp
                                settings.elderlyMode -> (baseDialSp + 4).coerceAtMost(48).sp
                                else -> baseDialSp.sp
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
            if (settings.keypadShowCarrierBadge && (country != null || carrier.isNotBlank())) {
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

        KeypadGridSection(
            settings = settings,
            speedDial = speedDial,
            onAppend = onAppend,
            onReplaceInput = onReplaceInput,
            onCall = { num -> onCall(num, activeSim) },
            onHashTwoSecLongPress = {
                if (prayerActive) {
                    onRestorePrayerMode()
                    prayerBannerTick++
                } else if (settings.prayerModeDurationMin <= 0) {
                    showPrayerDialog = true
                } else {
                    onActivatePrayerMode(settings.prayerModeDurationMin)
                    prayerBannerTick++
                }
            },
        )

        Spacer(Modifier.height(12.dp))

        if (settings.keypadDualSimCallButtons) {
            KeypadDualSimCallRow(
                hasInput = input.isNotBlank(), lastCallNumber = settings.lastCallNumber,
                heightDp = settings.callButtonHeightDp, settings = settings,
                onCallSim = { simSlot ->
                    val target = input.ifBlank { settings.lastCallNumber }
                    if (target.isNotBlank()) { if (input.isBlank()) onReplaceInput(target) else onCall(target, simSlot) }
                },
            )
        } else {
            KeypadCallActionButton(
                hasInput = input.isNotBlank(), lastCallNumber = settings.lastCallNumber,
                heightDp = settings.callButtonHeightDp, widthPercent = settings.callButtonWidthPercent,
                activeSim = activeSim, settings = settings,
                onClick = {
                    val target = input.ifBlank { settings.lastCallNumber }
                    if (target.isNotBlank()) { if (input.isBlank()) onReplaceInput(target) else onCall(target, activeSim) }
                },
            )
        }
    }

    if (showPrayerDialog) {
        val durations = listOf(15, 20, 30, 45, 60, 90)
        AlertDialog(
            onDismissRequest = { showPrayerDialog = false },
            title = { Text("تفعيل وضع الصلاة (صامت مؤقت)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر مدة كتم الصوت قبل إعادته تلقائياً:", style = MaterialTheme.typography.bodySmall)
                    durations.chunked(3).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowItems.forEach { mins ->
                                OutlinedButton(
                                    onClick = {
                                        onActivatePrayerMode(mins)
                                        prayerBannerTick++
                                        showPrayerDialog = false
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("$mins د", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPrayerDialog = false }) { Text("إلغاء") }
            },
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
                Button(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        onAddContact(newName, input)
                        newName = ""
                        showAddDialog = false
                    },
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            },
        )
    }
}
