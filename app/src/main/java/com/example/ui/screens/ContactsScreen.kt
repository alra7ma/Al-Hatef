package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.data.model.CrmStage
import com.example.ui.components.ContactAvatar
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
import com.example.util.ArabicPhoneUtils
import com.example.util.VcfCsvBackupUtils
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
    contacts: List<ContactEntry>,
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
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filtered = remember(contacts, query, selectedTag, showArchived) {
        contacts.filter { c ->
            !c.isVaulted &&
                (if (showArchived) c.isArchived else !c.isArchived) &&
                (selectedTag.isBlank() || c.customTag == selectedTag) &&
                ArabicPhoneUtils.matchesQuery(query, c.displayName, c.primaryNumber, "${c.notes} ${c.organization} ${c.jobTitle} ${c.customTag}")
        }
    }

    val letterIndexMap = remember(filtered) {
        val m = mutableMapOf<String, Int>()
        filtered.forEachIndexed { idx, c ->
            val letter = ArabicPhoneUtils.normalizeSortLetter(c.displayName)
            if (letter !in m) m[letter] = idx
        }
        m
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(if (showArchived) "الأرشيف" else "جهات الاتصال", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${filtered.size} جهة اتصال", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                if (duplicateCount > 0) {
                    IconButton(onClick = onOpenDuplicates) {
                        Icon(Icons.Outlined.CleaningServices, contentDescription = "تنظيف المكررات", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = { showArchived = !showArchived }) {
                    Icon(Icons.Outlined.Archive, contentDescription = "الأرشيف", tint = if (showArchived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onToggleGrid) {
                    Icon(if (settings.showContactGrid) Icons.Default.ViewList else Icons.Default.GridView, contentDescription = "تغيير العرض")
                }
                IconButton(onClick = { showAddSheet = true }) {
                    Icon(Icons.Default.Add, contentDescription = "إضافة جهة اتصال", tint = MaterialTheme.colorScheme.primary)
                }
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

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("ابحث بالاسم أو الرقم أو المهنة أو الملاحظة...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "مسح")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
            items(ArabicPhoneUtils.PRESET_TAGS) { tag ->
                FilterChip(
                    selected = selectedTag == tag,
                    onClick = { onTagSelect(tag) },
                    label = { Text(tag) },
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = onExportVcf,
                    label = { Text("تصدير VCF") },
                )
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
                        onClick = { onOpenContact(contact) },
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ContactAvatar(contact.displayName, contact.photoUri, size = 62.dp, isStarred = contact.isStarred, tag = contact.customTag)
                            Text(contact.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                            LtrPhoneText(contact.primaryNumber, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        } else {
            Row(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        Card(
                            onClick = { onOpenContact(contact) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = if (settings.compactDensity) 8.dp else 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (settings.showAvatars) {
                                    ContactAvatar(contact.displayName, contact.photoUri, size = 44.dp, isStarred = contact.isStarred, tag = contact.customTag)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(contact.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (contact.customTag.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = tagColorFor(contact.customTag).copy(alpha = 0.16f),
                                            ) {
                                                Text(
                                                    contact.customTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tagColorFor(contact.customTag),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (settings.showNumbersInList) {
                                        LtrPhoneText(contact.primaryNumber, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (contact.organization.isNotBlank() || contact.jobTitle.isNotBlank()) {
                                        Text(
                                            listOf(contact.jobTitle, contact.organization).filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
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

                // Quick Arabic Letter Index Strip
                val availableLetters = remember(letterIndexMap) { ArabicPhoneUtils.ARABIC_ALPHABET.filter { it in letterIndexMap } }
                if (availableLetters.size > 3) {
                    Column(
                        modifier = Modifier.fillMaxHeight().padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        availableLetters.forEach { letter ->
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        letterIndexMap[letter]?.let { idx ->
                                            scope.launch { listState.animateScrollToItem(idx) }
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddContactDialog(
            onDismiss = { showAddSheet = false },
            onSave = { name, phone, sec, email, org, job, addr, bday, note, tag, photo, expHrs ->
                onAddContact(name, phone, sec, email, org, job, addr, bday, note, tag, photo, expHrs)
                showAddSheet = false
            },
        )
    }
}

@Composable
private fun AddContactDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String, String, String?, Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var secondary by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var org by remember { mutableStateOf("") }
    var job by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var birthday by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var isTemp by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        photoUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("جهة اتصال جديدة") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ContactAvatar(name.ifBlank { "جديد" }, photoUri?.toString(), size = 50.dp)
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اختيار صورة")
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الكامل *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = secondary, onValueChange = { secondary = it }, label = { Text("رقم بديل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = org, onValueChange = { org = it }, label = { Text("الشركة / الجهة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = job, onValueChange = { job = it }, label = { Text("المهنة / المسمى الوظيفي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = birthday, onValueChange = { birthday = it }, label = { Text("تاريخ الميلاد (DD/MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظات قابلة للبحث") }, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ArabicPhoneUtils.PRESET_TAGS) { t ->
                        FilterChip(selected = tag == t, onClick = { tag = if (tag == t) "" else t }, label = { Text(t) })
                    }
                }
                FilterChip(
                    selected = isTemp,
                    onClick = { isTemp = !isTemp },
                    label = { Text("رقم مؤقت (يُحذف بعد 48 ساعة)") },
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(name, phone, secondary, email, org, job, address, birthday, note, tag, photoUri?.toString(), if (isTemp) 48 else 0)
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailSheet(
    contact: ContactEntry,
    onDismiss: () -> Unit,
    onCall: (String, Int) -> Unit,
    onWhatsApp: (String, Boolean) -> Unit,
    onTelegram: (String) -> Unit,
    onSms: (String) -> Unit,
    onEmail: (String) -> Unit,
    onMaps: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onBlock: (String) -> Unit,
    onDeleteLocal: (Long) -> Unit,
    onSaveMeta: (
        number: String,
        tag: String?,
        notes: String?,
        preferredSim: Int?,
        crmStage: CrmStage?,
        dealValue: String?,
        rating: Int?,
        isArchived: Boolean?,
        isVaulted: Boolean?,
        birthday: String?,
        isLocked: Boolean?,
        periodicDays: Int?,
    ) -> Unit,
) {
    var note by remember(contact.id) { mutableStateOf(contact.notes) }
    var tag by remember(contact.id) { mutableStateOf(contact.customTag) }
    var stage by remember(contact.id) { mutableStateOf(contact.crmStage) }
    var dealVal by remember(contact.id) { mutableStateOf(contact.dealValue) }
    var rating by remember(contact.id) { mutableIntStateOf(contact.rating) }
    var sim by remember(contact.id) { mutableIntStateOf(contact.preferredSim) }
    var periodicDays by remember(contact.id) { mutableIntStateOf(contact.periodicDays) }
    var showQr by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ContactAvatar(contact.displayName, contact.photoUri, size = 68.dp, isStarred = contact.isStarred, tag = tag)
                Column(modifier = Modifier.weight(1f)) {
                    Text(contact.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (contact.jobTitle.isNotBlank() || contact.organization.isNotBlank()) {
                        Text(
                            listOf(contact.jobTitle, contact.organization).filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LtrPhoneText(contact.primaryNumber, style = MaterialTheme.typography.titleSmall)
                }
                IconButton(onClick = { showQr = !showQr }) {
                    Icon(Icons.Default.QrCode2, contentDescription = "رمز QR", tint = MaterialTheme.colorScheme.primary)
                }
            }

            if (showQr) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    VisualCardMatrix(VcfCsvBackupUtils.buildVCard(contact), modifier = Modifier.size(180.dp))
                    Text("امسح أو شارك بطاقة جهة الاتصال", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Primary Quick Actions
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DetailCircleAction(Icons.Default.Call, "اتصال", CallIncomingGreen) { onCall(contact.primaryNumber, sim) }
                DetailCircleAction(Icons.AutoMirrored.Filled.Chat, "واتساب", WhatsAppGreen) { onWhatsApp(contact.primaryNumber, false) }
                DetailCircleAction(Icons.AutoMirrored.Filled.Chat, "أعمال", Color(0xFF1E7E4C)) { onWhatsApp(contact.primaryNumber, true) }
                DetailCircleAction(Icons.Outlined.Sms, "رسالة", MaterialTheme.colorScheme.primary) { onSms(contact.primaryNumber) }
                DetailCircleAction(Icons.AutoMirrored.Filled.Chat, "تيليجرام", TelegramBlue) { onTelegram(contact.primaryNumber) }
            }

            // Extra Numbers
            if (contact.numbers.size > 1) {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("جميع الأرقام", style = MaterialTheme.typography.titleSmall)
                        contact.numbers.forEach { n ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(n.typeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    LtrPhoneText(n.number, style = MaterialTheme.typography.bodyMedium)
                                }
                                Row {
                                    IconButton(onClick = { onCopy(n.number) }) { Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { onCall(n.number, sim) }) { Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary) }
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onShare(VcfCsvBackupUtils.buildVCard(contact)) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("مشاركة")
                }
                if (contact.email.isNotBlank()) {
                    OutlinedButton(onClick = { onEmail(contact.email) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("بريد")
                    }
                }
                if (contact.address.isNotBlank()) {
                    OutlinedButton(onClick = { onMaps(contact.address) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("الخرائط")
                    }
                }
            }

            // Preferred SIM
            Text("الشريحة الافتراضية لهذا الشخص", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "تلقائي", 1 to "SIM 1", 2 to "SIM 2").forEach { (s, label) ->
                    FilterChip(selected = sim == s, onClick = { sim = s }, label = { Text(label) })
                }
            }

            // Periodic Contact Reminder
            Text("تذكير بالتواصل الدوري", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(0 to "بدون", 3 to "كل 3 أيام", 7 to "أسبوعياً", 14 to "كل أسبوعين", 30 to "شهرياً")) { (d, lbl) ->
                    FilterChip(selected = periodicDays == d, onClick = { periodicDays = d }, label = { Text(lbl) })
                }
            }

            // Tag selector
            Text("الوسم والتصنيف", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ArabicPhoneUtils.PRESET_TAGS) { t ->
                    FilterChip(selected = tag == t, onClick = { tag = if (tag == t) "" else t }, label = { Text(t) })
                }
            }

            // Mini CRM
            Text("حالة العميل / المتابعة", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CrmStage.entries) { st ->
                    FilterChip(selected = stage == st, onClick = { stage = st }, label = { Text(st.labelAr) })
                }
            }
            OutlinedTextField(value = dealVal, onValueChange = { dealVal = it }, label = { Text("قيمة الطلب / الملاحظة المالية") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            // Star Rating
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("تقييم التعامل:", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                (1..5).forEach { star ->
                    IconButton(onClick = { rating = star }) {
                        Icon(Icons.Default.Star, contentDescription = "$star نجوم", tint = if (star <= rating) FavoriteGold else MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظات (تظهر أثناء المكالمة وتُبحث)") }, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    onSaveMeta(contact.primaryNumber, tag, note, sim, stage, dealVal, rating, null, null, null, null, periodicDays)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("حفظ التعديلات والملاحظات") }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSaveMeta(contact.primaryNumber, null, null, null, null, null, null, !contact.isArchived, null, null, null, null); onDismiss() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (contact.isArchived) "إلغاء الأرشفة" else "أرشفة")
                }
                OutlinedButton(
                    onClick = { onSaveMeta(contact.primaryNumber, null, null, null, null, null, null, null, !contact.isVaulted, null, null, null); onDismiss() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (contact.isVaulted) "إخراج من الخزينة" else "إخفاء بالخزينة")
                }
            }

            OutlinedButton(
                onClick = { onSaveMeta(contact.primaryNumber, null, null, null, null, null, null, null, null, null, !contact.isLocked, null); onDismiss() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (contact.isLocked) "إلغاء قفل البطاقة" else "قفل تفاصيل هذه الجهة")
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onBlock(contact.primaryNumber); onDismiss() }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Block, contentDescription = null, tint = CallMissedRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("حظر الرقم", color = CallMissedRed)
                }
                if (contact.isLocalOnly) {
                    OutlinedButton(onClick = { onDeleteLocal(contact.id) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حذف")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DetailCircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
