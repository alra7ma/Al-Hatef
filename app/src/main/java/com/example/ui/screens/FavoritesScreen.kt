package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.EmergencyCardEntity
import com.example.data.local.SpeedDialEntity
import com.example.data.model.AppSettings
import com.example.data.model.CallLogEntry
import com.example.data.model.CallStats
import com.example.data.model.ContactEntry
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppScreenHeader
import com.example.ui.components.ContactAvatar
import com.example.ui.components.ContactNumberAction
import com.example.ui.components.CopyableText
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.PhoneNumberPickerSheet
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.appCardBorder
import com.example.ui.components.hasMultipleNumbers
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.FavoriteGold
import com.example.util.ArabicPhoneUtils

@Composable
fun FavoritesScreen(
    contacts: List<ContactEntry>,
    callLogs: List<CallLogEntry> = emptyList(),
    speedDial: List<SpeedDialEntity>,
    stats: CallStats,
    emergencyCard: EmergencyCardEntity?,
    settings: AppSettings,
    onCall: (String, Int) -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
    onSaveSpeedDial: (Int, Int, String, String) -> Unit,
    onDeleteSpeedDial: (String) -> Unit = {},
    onOpenEmergency: () -> Unit,
    onAddFavoritePage: () -> Unit = {},
    onRenameFavoritePage: (Int, String) -> Unit = { _, _ -> },
    onDeleteFavoritePage: (Int) -> Unit = {},
    onToggleFavorite: (ContactEntry, Boolean) -> Unit = { _, _ -> },
) {
    val favorites = remember(contacts) { contacts.filter { it.isStarred && !it.isVaulted && !it.isArchived } }
    val birthdays = remember(contacts) { contacts.filter { it.birthday.isNotBlank() } }
    val pageNames = remember(settings.favoritePagesCount, settings.favoritePageNamesCsv) { settings.favoritePageNames() }
    val maxPages = pageNames.size
    var speedPage by remember { mutableIntStateOf(1) }
    LaunchedEffect(maxPages) {
        if (speedPage > maxPages) speedPage = maxPages
        if (speedPage < 1) speedPage = 1
    }
    val speedMap = remember(speedDial, speedPage) { speedDial.filter { it.page == speedPage }.associateBy { it.slot } }
    val contactsByName = remember(contacts) { contacts.associateBy { it.displayName } }
    val contactsBySuffix = remember(contacts) {
        val m = HashMap<String, ContactEntry>(contacts.size * 2)
        for (c in contacts) {
            val k = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
            if (k.length >= 7) m.putIfAbsent(k, c)
        }
        m
    }
    val topNumbersByLabel = remember(stats.topContacts, callLogs) {
        val needed = stats.topContacts.take(6).mapTo(HashSet()) { it.first }
        val out = HashMap<String, String>(needed.size)
        if (needed.isNotEmpty()) {
            for (log in callLogs) {
                val n = log.cachedName
                if (n != null && n in needed && n !in out) {
                    out[n] = log.number
                    if (out.size == needed.size) break
                }
            }
        }
        out
    }

    var editingSlot by remember { mutableIntStateOf(-1) }
    var sdLabel by remember { mutableStateOf("") }
    var sdPhone by remember { mutableStateOf("") }
    var renamingPage by remember { mutableIntStateOf(-1) }
    var deletingPage by remember { mutableIntStateOf(-1) }
    var showFavoritePicker by remember { mutableStateOf(false) }
    var numberPickerContact by remember { mutableStateOf<ContactEntry?>(null) }

    val dueReconnect = remember(contacts, callLogs) {
        val periodicContacts = contacts.filter { it.periodicDays > 0 }
        if (periodicContacts.isEmpty()) return@remember emptyList()
        val periodicSuffixes = HashSet<String>(periodicContacts.size * 2)
        for (c in periodicContacts) {
            val k = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
            if (k.length >= 7) periodicSuffixes.add(k)
        }
        val now = System.currentTimeMillis()
        val lastCallBySuffix = HashMap<String, Long>(periodicSuffixes.size * 2)
        if (periodicSuffixes.isNotEmpty()) {
            var isDesc = true
            var prevTs = Long.MAX_VALUE
            for (log in callLogs) {
                if (log.timestamp > prevTs) isDesc = false
                prevTs = log.timestamp
                val k = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
                if (k.length >= 7 && k in periodicSuffixes) {
                    val prev = lastCallBySuffix[k] ?: 0L
                    if (log.timestamp > prev) lastCallBySuffix[k] = log.timestamp
                    if (isDesc && lastCallBySuffix.size == periodicSuffixes.size) break
                }
            }
        }
        periodicContacts.filter { c ->
            val k = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
            val last = if (k.length >= 7) lastCallBySuffix[k] ?: 0L else 0L
            (now - last) >= c.periodicDays * 86_400_000L
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 92.dp),
    ) {
        item(key = "fav_header") {
            AppScreenHeader(
                title = "المفضلة",
                subtitle = "الأشخاص الأقرب والطلب السريع",
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FavoriteGold.copy(alpha = 0.16f),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = FavoriteGold, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }

        // SOS Banner
        item(key = "fav_sos") {
            Card(
                onClick = onOpenEmergency,
                shape = AppCardShape,
                border = appCardBorder(alpha = 0.35f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = CallMissedRed.copy(alpha = 0.10f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(shape = RoundedCornerShape(14.dp), color = CallMissedRed, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.LocalHospital, contentDescription = null, tint = Color.White)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("بطاقة الطوارئ الطبية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (emergencyCard?.contact1Phone?.isNotBlank() == true) "جهة الطوارئ: ${emergencyCard.contact1Name}"
                            else "أضف فصيلة الدم وأرقام العائلة للطوارئ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (emergencyCard?.contact1Phone?.isNotBlank() == true) {
                        Button(
                            onClick = { onCall(emergencyCard.contact1Phone, 0) },
                            colors = ButtonDefaults.buttonColors(containerColor = CallMissedRed),
                        ) { Text("اتصال") }
                    }
                }
            }
        }

        // Favorites Cards
        if (favorites.isNotEmpty()) {
            item(key = "fav_section_hdr") { SectionHeaderRow("جهات الاتصال المفضلة (${favorites.size})") }
            item(key = "fav_cards_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favorites, key = { it.id }) { c ->
                        Card(
                            onClick = { if (hasMultipleNumbers(c)) numberPickerContact = c else onCall(c.primaryNumber, c.preferredSim) },
                            modifier = Modifier.width(if (settings.elderlyMode) 152.dp else 124.dp),
                            shape = AppCardShape,
                            border = appCardBorder(alpha = 0.4f),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                ContactAvatar(
                                    name = c.displayName,
                                    photoUri = c.photoUri,
                                    size = if (settings.elderlyMode) 68.dp else 54.dp,
                                    isStarred = true,
                                )
                                CopyableText(
                                    text = c.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                LtrPhoneText(
                                    number = c.primaryNumber,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                extraNumbersLabel(c.numbers.size)?.let { lbl ->
                                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                }
                                Surface(
                                    onClick = { onOpenContact(c) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text(
                                        text = "التفاصيل",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                    item(key = "fav_add_card") {
                        AddFavoriteCard(
                            elderlyMode = settings.elderlyMode,
                            onClick = { showFavoritePicker = true },
                        )
                    }
                }
            }
        } else {
            item(key = "fav_section_hdr_empty") { SectionHeaderRow("جهات الاتصال المفضلة") }
            item(key = "fav_empty") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AddFavoriteCard(
                        elderlyMode = settings.elderlyMode,
                        onClick = { showFavoritePicker = true },
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "لا توجد مفضلة بعد",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "اضغط على المربع لاختيار أقرب الأشخاص إليك وإضافتهم للاتصال بلمسة واحدة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Most Contacted
        if (stats.topContacts.isNotEmpty()) {
            item(key = "top_hdr") { SectionHeaderRow("الأكثر تواصلاً") }
            item(key = "top_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(stats.topContacts.take(6), key = { idx, item -> "top_${idx}_${item.first}" }) { _, (label, pair) ->
                        val matchedContact = contactsByName[label] ?: topNumbersByLabel[label]?.let { num ->
                            val k = ArabicPhoneUtils.digitsOnly(num).takeLast(9)
                            if (k.length >= 7) contactsBySuffix[k] else null
                        }
                        val fallbackPhone = remember(label) { ArabicPhoneUtils.looksLikePhoneNumber(label) ?: label }
                        val resolvedNumber = matchedContact?.primaryNumber ?: topNumbersByLabel[label] ?: fallbackPhone
                        val resolvedSim = matchedContact?.preferredSim ?: settings.defaultSim
                        val looksLikePhone = remember(label) { ArabicPhoneUtils.looksLikePhoneNumber(label) != null }
                        Card(
                            onClick = { onCall(resolvedNumber, resolvedSim) },
                            shape = RoundedCornerShape(18.dp),
                            border = appCardBorder(alpha = 0.35f),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.width(172.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ContactAvatar(label, matchedContact?.photoUri, size = 38.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    if (looksLikePhone) {
                                        LtrPhoneText(label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    } else {
                                        CopyableText(label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("${pair.first} مكالمة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Birthdays
        if (birthdays.isNotEmpty()) {
            item(key = "bd_hdr") { SectionHeaderRow("أعياد الميلاد والمناسبات") }
            items(birthdays, key = { "bd_${it.id}" }) { c ->
                Card(
                    onClick = { onOpenContact(c) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 0.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContactAvatar(c.displayName, c.photoUri, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            CopyableText(c.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("التاريخ: ${ArabicPhoneUtils.formatLtr(c.birthday)}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { if (hasMultipleNumbers(c)) numberPickerContact = c else onCall(c.primaryNumber, c.preferredSim) }) {
                            Icon(Icons.Default.Call, contentDescription = "تهنئة", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Periodic reconnect reminders
        if (dueReconnect.isNotEmpty()) {
            item(key = "rc_hdr") { SectionHeaderRow("حان وقت التواصل معهم (${dueReconnect.size})") }
            items(dueReconnect, key = { "rc_${it.id}" }) { c ->
                Card(
                    onClick = { if (hasMultipleNumbers(c)) numberPickerContact = c else onCall(c.primaryNumber, c.preferredSim) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 0.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("تذكير كل ${c.periodicDays} أيام", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { if (hasMultipleNumbers(c)) numberPickerContact = c else onCall(c.primaryNumber, c.preferredSim) }) {
                            Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        favoritesSpeedDialItems(
            pageNames = pageNames,
            speedPage = speedPage,
            speedMap = speedMap,
            contactsBySuffix = contactsBySuffix,
            settings = settings,
            onSelectPage = { speedPage = it },
            onAddPage = {
                onAddFavoritePage()
                speedPage = (maxPages + 1).coerceAtMost(10)
            },
            onRequestRenamePage = { renamingPage = it },
            onRequestDeletePage = { deletingPage = it },
            onCall = onCall,
            onEditSlot = { slot, existing ->
                editingSlot = slot
                sdLabel = existing?.label.orEmpty()
                sdPhone = existing?.phoneNumber.orEmpty()
            },
        )

        item(key = "fav_spacer") { Spacer(Modifier.height(12.dp)) }
    }

    if (renamingPage in 1..maxPages) {
        RenameFavoritePageDialog(
            pageNum = renamingPage,
            initialName = pageNames.getOrNull(renamingPage - 1) ?: "صفحة $renamingPage",
            onDismiss = { renamingPage = -1 },
            onSave = { newName ->
                onRenameFavoritePage(renamingPage, newName)
                renamingPage = -1
            },
        )
    }

    if (deletingPage in 1..maxPages && maxPages > 1) {
        val countOnPage = remember(speedDial, deletingPage) { speedDial.count { it.page == deletingPage } }
        DeleteFavoritePageDialog(
            pageNum = deletingPage,
            pageName = pageNames.getOrNull(deletingPage - 1) ?: "صفحة $deletingPage",
            shortcutCount = countOnPage,
            onDismiss = { deletingPage = -1 },
            onConfirm = {
                val target = deletingPage
                deletingPage = -1
                if (speedPage >= target) speedPage = (speedPage - 1).coerceAtLeast(1)
                onDeleteFavoritePage(target)
            },
        )
    }

    if (editingSlot in 1..9) {
        val existingKey = "${speedPage}_$editingSlot"
        SpeedDialEditorDialog(
            pageName = pageNames.getOrNull(speedPage - 1) ?: "صفحة $speedPage",
            slot = editingSlot,
            hasExisting = speedMap[editingSlot] != null,
            initialLabel = sdLabel,
            initialPhone = sdPhone,
            contacts = contacts,
            onDismiss = { editingSlot = -1 },
            onSave = { lbl, ph ->
                onSaveSpeedDial(speedPage, editingSlot, lbl, ph)
                editingSlot = -1
            },
            onDelete = {
                onDeleteSpeedDial(existingKey)
                editingSlot = -1
            },
        )
    }

    if (showFavoritePicker) {
        AddFavoriteContactPickerDialog(
            contacts = contacts,
            onToggleFavorite = onToggleFavorite,
            onDismiss = { showFavoritePicker = false },
        )
    }
    numberPickerContact?.let { picked ->
        PhoneNumberPickerSheet(
            contact = picked,
            action = ContactNumberAction.CALL,
            onPickNumber = { number -> onCall(number, picked.preferredSim) },
            onDismiss = { numberPickerContact = null },
        )
    }
}
