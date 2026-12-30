package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.data.model.CrmStage
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppScreenHeader
import com.example.ui.components.AppSearchPill
import com.example.ui.components.appCardBorder
import com.example.ui.components.appFilterChipColors
import com.example.ui.components.ContactAvatar
import com.example.ui.components.CopyableText
import com.example.ui.components.EmptyCallsIllustration
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.PermissionRequestBanner
import com.example.ui.components.VisualCardMatrix
import com.example.ui.components.tagColorFor
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.viewmodel.contactCallCount
import com.example.util.ArabicPhoneUtils
import com.example.util.VcfCsvBackupUtils
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
    contacts: List<ContactEntry>,
    callCounts: Map<String, Int> = emptyMap(),
    hasPermission: Boolean,
    query: String,
    selectedTag: String,
    duplicateCount: Int,
    settings: AppSettings,
    onRequestPermission: () -> Unit,
    onQueryChange: (String) -> Unit,
    onTagSelect: (String) -> Unit,
    onToggleGrid: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
    onCall: (String, Int) -> Unit,
    onWhatsApp: (String) -> Unit,
    onAddContact: (String, String, String, String, String, String, String, String, String, String, String?, Int) -> Unit,
    onExportVcf: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenMyCard: () -> Unit = {},
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filtered = remember(contacts, callCounts, query, selectedTag, showArchived) {
        val base = contacts.filter { c ->
            !c.isVaulted &&
                (if (showArchived) c.isArchived else !c.isArchived) &&
                (selectedTag.isBlank() || c.customTag == selectedTag) &&
                (ArabicPhoneUtils.matchesQuery(query, c.displayName, c.primaryNumber, "${c.notes} ${c.organization} ${c.jobTitle} ${c.customTag}") ||
                    c.numbers.any { ArabicPhoneUtils.matchesQuery(query, "", it.number) })
        }
        if (query.isNotBlank()) {
            base.sortedWith(
                compareByDescending<ContactEntry> { contactCallCount(it, callCounts) }
                    .thenBy { it.displayName }
            )
        } else base
    }

    val letterIndexMap = remember(filtered) {
        val m = mutableMapOf<String, Int>()
        filtered.forEachIndexed { idx, c ->
            val letter = ArabicPhoneUtils.normalizeSortLetter(c.displayName)
            if (letter !in m) m[letter] = idx
        }
        m
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        AppScreenHeader(
            title = if (showArchived) "الأرشيف" else "جهات الاتصال",
            subtitle = "${filtered.size} جهة اتصال",
        ) {
            if (duplicateCount > 0) {
                IconButton(onClick = onOpenDuplicates) {
                    Icon(Icons.Outlined.CleaningServices, contentDescription = "تنظيف المكررات", tint = MaterialTheme.colorScheme.primary)
                }
            }
            IconButton(onClick = { showArchived = !showArchived }) {
                Icon(Icons.Outlined.Archive, contentDescription = "الأرشيف", tint = if (showArchived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onToggleGrid) {
                Icon(if (settings.showContactGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView, contentDescription = "تغيير العرض")
            }
            IconButton(onClick = { showAddSheet = true }) {
                Icon(Icons.Default.Add, contentDescription = "إضافة جهة اتصال", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("contacts_open_settings")) {
                Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (!hasPermission) {
            PermissionRequestBanner(
                title = "مزامنة أسماء الهاتف",
                description = "امنح صلاحية جهات الاتصال لعرضها وتنظيمها والبحث فيها بـ T9 العربي",
                buttonLabel = "تفعيل",
                onGrant = onRequestPermission,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }

        AppSearchPill(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = null,
            clearContentDescription = "مسح",
            modifier = Modifier.padding(vertical = 4.dp),
        )

        val customTags = remember(settings.customTagsCsv) { settings.customTags() }
        val chipColors = appFilterChipColors()
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
            items(customTags) { tag ->
                val selected = selectedTag == tag
                FilterChip(
                    selected = selected,
                    onClick = { onTagSelect(tag) },
                    label = { Text(tag, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = chipColors,
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = onExportVcf,
                    label = { Text("تصدير VCF") },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = chipColors,
                )
            }
        }

        if (settings.showMyCardInContacts && !showArchived && query.isBlank()) {
            Card(
                onClick = onOpenMyCard,
                shape = AppCardShape,
                border = appCardBorder(alpha = 0.55f),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .testTag("contacts_my_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "بطاقتي",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        val summary = settings.myCardName.ifBlank { "أضف معلوماتك الشخصية" }
                        Text(
                            text = if (settings.myCardPhone.isNotBlank() && settings.myCardName.isNotBlank()) "$summary • ${settings.myCardPhone}" else summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "فتح بطاقتي",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyCallsIllustration(
                title = "لا توجد جهات اتصال",
                subtitle = "اضغط على زر + لإضافة جهة اتصال جديدة أو امنح صلاحية الوصول للأسماء.",
                actionLabel = "إضافة جهة اتصال",
                onAction = { showAddSheet = true },
                modifier = Modifier.weight(1f),
            )
        } else if (settings.showContactGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(settings.contactGridColumns.coerceIn(2, 4)),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                items(filtered, key = { it.id }) { contact ->
                    Card(
                        onClick = {
                            if (settings.contactsTapAction == "CALL") onCall(contact.primaryNumber, contact.preferredSim)
                            else onOpenContact(contact)
                        },
                        shape = AppCardShape,
                        border = appCardBorder(alpha = 0.45f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ContactAvatar(contact.displayName, contact.photoUri, size = 62.dp, isStarred = contact.isStarred, tag = contact.customTag)
                            CopyableText(contact.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (settings.contactsShowNumber) {
                                LtrPhoneText(contact.primaryNumber, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        } else {
            Row(modifier = Modifier.weight(1f)) {
                // Quick Arabic Letter Index Strip (first child in RTL => right edge of screen)
                val availableLetters = remember(letterIndexMap) { ArabicPhoneUtils.ARABIC_ALPHABET.filter { it in letterIndexMap } }
                if (availableLetters.size > 3) {
                    val latestLetters by rememberUpdatedState(availableLetters)
                    val latestIndexMap by rememberUpdatedState(letterIndexMap)
                    val jumpToOffset: (Float, Float) -> Unit = { yPx, totalHeightPx ->
                        val letters = latestLetters
                        if (letters.isNotEmpty() && totalHeightPx > 0f) {
                            val idx = ((yPx / totalHeightPx) * letters.size)
                                .toInt()
                                .coerceIn(0, letters.lastIndex)
                            latestIndexMap[letters[idx]]?.let { targetIdx ->
                                scope.launch { listState.scrollToItem(targetIdx) }
                            }
                        }
                    }
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(22.dp)
                            .padding(end = 4.dp, top = 4.dp, bottom = 4.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    jumpToOffset(offset.y, size.height.toFloat())
                                }
                            }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures { change, _ ->
                                    change.consume()
                                    jumpToOffset(change.position.y, size.height.toFloat())
                                }
                            },
                    ) {
                        val slotDp = ((maxHeight / availableLetters.size)).value
                        val letterSizeSp = (slotDp * 0.68f).coerceIn(7.5f, 10.5f).sp
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            availableLetters.forEach { letter ->
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = letter,
                                        style = TextStyle(
                                            fontSize = letterSizeSp,
                                            lineHeight = letterSizeSp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        val cardCorner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
                        val rowVert = if (settings.compactDensity) (settings.listRowPaddingDp - 3).coerceAtLeast(5).dp else settings.listRowPaddingDp.coerceIn(6, 22).dp
                        val avatarDp = settings.avatarSizeDp.coerceIn(32, 64).dp
                        Card(
                            onClick = {
                                if (settings.contactsTapAction == "CALL") onCall(contact.primaryNumber, contact.preferredSim)
                                else onOpenContact(contact)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(cardCorner),
                            border = appCardBorder(alpha = 0.35f),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = rowVert, bottom = rowVert),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (settings.showAvatars) {
                                    ContactAvatar(contact.displayName, contact.photoUri, size = avatarDp, isStarred = contact.isStarred, tag = contact.customTag)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CopyableText(
                                            contact.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (contact.customTag.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = tagColorFor(contact.customTag).copy(alpha = 0.16f),
                                            ) {
                                                CopyableText(
                                                    contact.customTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tagColorFor(contact.customTag),
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (settings.contactsShowNumber && settings.showNumbersInList) {
                                        LtrPhoneText(contact.primaryNumber, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (contact.organization.isNotBlank() || contact.jobTitle.isNotBlank()) {
                                        CopyableText(
                                            listOf(contact.jobTitle, contact.organization).filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (settings.contactsTapAction == "CALL") {
                                    IconButton(onClick = { onOpenContact(contact) }) {
                                        Icon(Icons.Default.Info, contentDescription = "تفاصيل جهة الاتصال", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                                    }
                                } else {
                                    IconButton(onClick = { onCall(contact.primaryNumber, contact.preferredSim) }) {
                                        Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddContactDialog(
            availableTags = settings.customTags(),
            onDismiss = { showAddSheet = false },
            onSave = { name, phone, sec, email, org, job, addr, bday, note, tag, photo, expHrs ->
                onAddContact(name, phone, sec, email, org, job, addr, bday, note, tag, photo, expHrs)
                showAddSheet = false
            },
        )
    }
}
