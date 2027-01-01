package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.model.ContactEntry
import com.example.data.model.CrmStage
import com.example.data.prefs.ContactRingtoneStore
import com.example.data.repository.ContactEditDraft
import com.example.data.repository.ContactEditResult
import com.example.data.repository.ContactEditorHelper
import com.example.data.repository.LoadedSystemContactDetails
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppPillShape
import com.example.ui.components.CallReminderDialog
import com.example.ui.components.ContactAvatar
import com.example.ui.components.ContactNumberAction
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.PhoneNumberPickerSheet
import com.example.ui.components.TelegramBrandIcon
import com.example.ui.components.VisualCardMatrix
import com.example.ui.components.WhatsAppBrandIcon
import com.example.ui.components.WhatsAppBusinessBrandIcon
import com.example.ui.components.appCardBorder
import com.example.ui.components.distinctValidNumbers
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppBusinessGreen
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ArabicPhoneUtils
import com.example.util.SystemSettingsHelper
import com.example.util.VcfCsvBackupUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailSheet(
    contact: ContactEntry,
    availableTags: List<String> = ArabicPhoneUtils.PRESET_TAGS,
    showWhatsApp: Boolean = true,
    showWhatsAppBiz: Boolean = true,
    showTelegram: Boolean = true,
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
    onAddReminder: (String, String, String, Long) -> Unit = { _, _, _, _ -> },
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
    onToggleEmergency: (String, Boolean) -> Unit = { _, _ -> },
    onLoadEditDetails: suspend (ContactEntry) -> LoadedSystemContactDetails = { LoadedSystemContactDetails(ContactEditorHelper.draftFromContactEntry(it)) },
    onUpdateContact: (ContactEntry, ContactEditDraft, (ContactEditResult) -> Unit) -> Unit = { _, _, cb -> cb(ContactEditResult.Failed) },
    onOpenSystemEdit: (ContactEntry) -> Unit = {},
    onRequestWriteContacts: () -> Unit = {},
) {
    var note by remember(contact.id) { mutableStateOf(contact.notes) }
    var tag by remember(contact.id) { mutableStateOf(contact.customTag) }
    var stage by remember(contact.id) { mutableStateOf(contact.crmStage) }
    var dealVal by remember(contact.id) { mutableStateOf(contact.dealValue) }
    var rating by remember(contact.id) { mutableIntStateOf(contact.rating) }
    var sim by remember(contact.id) { mutableIntStateOf(contact.preferredSim) }
    var periodicDays by remember(contact.id) { mutableIntStateOf(contact.periodicDays) }
    var showQr by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var pendingNumberAction by remember { mutableStateOf<ContactNumberAction?>(null) }
    val allNumbers = remember(contact.id, contact.numbers, contact.primaryNumber) { distinctValidNumbers(contact) }
    val ctx = LocalContext.current

    fun dispatchNumberAction(action: ContactNumberAction, number: String) {
        when (action) {
            ContactNumberAction.CALL -> onCall(number, sim)
            ContactNumberAction.SMS -> onSms(number)
            ContactNumberAction.WHATSAPP -> onWhatsApp(number, false)
            ContactNumberAction.WHATSAPP_BIZ -> onWhatsApp(number, true)
            ContactNumberAction.TELEGRAM -> onTelegram(number)
            ContactNumberAction.SELECT -> onCall(number, sim)
        }
    }

    fun requestNumberAction(action: ContactNumberAction) {
        if (allNumbers.size > 1) pendingNumberAction = action
        else dispatchNumberAction(action, allNumbers.firstOrNull()?.number ?: contact.primaryNumber)
    }
    var contactToneUri by remember(contact.primaryNumber) { mutableStateOf(ContactRingtoneStore.getRingtoneUri(ctx, contact.primaryNumber)) }
    val toneTitle = remember(contactToneUri) {
        if (contactToneUri.isBlank()) "الافتراضية" else SystemSettingsHelper.getRingtoneTitle(ctx, contactToneUri)
    }
    val tonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val next = uri?.toString().orEmpty()
            ContactRingtoneStore.setRingtoneUri(ctx, contact.primaryNumber, next)
            contactToneUri = next
        }
    }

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
                IconButton(
                    onClick = { showEditSheet = true },
                    modifier = Modifier.testTag("contact_detail_edit_icon"),
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "تعديل جهة الاتصال", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { showQr = !showQr }) {
                    Icon(Icons.Default.QrCode2, contentDescription = "رمز QR", tint = MaterialTheme.colorScheme.primary)
                }
            }

            if (showQr) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    VisualCardMatrix(VcfCsvBackupUtils.buildVCard(contact), modifier = Modifier.size(180.dp))
                    Text("نمط مرئي للبطاقة — استخدم زر المشاركة لإرسال vCard", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DetailCircleAction(Icons.Default.Call, "اتصال", CallIncomingGreen) { requestNumberAction(ContactNumberAction.CALL) }
                if (showWhatsApp) DetailBrandAction("واتساب", WhatsAppGreen, { requestNumberAction(ContactNumberAction.WHATSAPP) }) {
                    WhatsAppBrandIcon(size = 26.dp, contentDescription = "واتساب")
                }
                if (showWhatsAppBiz) DetailBrandAction("أعمال", WhatsAppBusinessGreen, { requestNumberAction(ContactNumberAction.WHATSAPP_BIZ) }) {
                    WhatsAppBusinessBrandIcon(size = 26.dp, contentDescription = "واتساب للأعمال")
                }
                DetailCircleAction(Icons.Outlined.Sms, "رسالة", MaterialTheme.colorScheme.primary) { requestNumberAction(ContactNumberAction.SMS) }
                if (showTelegram) DetailBrandAction("تيليجرام", TelegramBlue, { requestNumberAction(ContactNumberAction.TELEGRAM) }) {
                    TelegramBrandIcon(size = 26.dp, contentDescription = "تيليجرام")
                }
            }

            if (allNumbers.size > 1) {
                Card(shape = AppCardShape, border = appCardBorder(alpha = 0.45f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("جميع الأرقام (${allNumbers.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        allNumbers.forEach { n ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (n.isPrimary) "${n.typeLabel} • الأساسي" else n.typeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (n.isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    LtrPhoneText(n.number, style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onCopy(n.number) }) { Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { onSms(n.number) }) { Icon(Icons.Outlined.Sms, contentDescription = "رسالة", modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { onCall(n.number, sim) }) { Icon(Icons.Default.Call, contentDescription = "اتصال", tint = CallIncomingGreen) }
                                }
                            }
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = { showEditSheet = true },
                shape = AppPillShape,
                modifier = Modifier.fillMaxWidth().testTag("contact_detail_edit_btn"),
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تعديل الاسم والأرقام والبيانات", fontWeight = FontWeight.Bold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showReminderDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.AccessAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تذكير بالاتصال")
                }
                OutlinedButton(onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "نغمة ${contact.displayName}")
                        if (contactToneUri.isNotBlank()) runCatching { contactToneUri.toUri() }.getOrNull()?.let { putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, it) }
                    }
                    runCatching { tonePicker.launch(intent) }
                }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(toneTitle, maxLines = 1)
                }
            }
            if (contactToneUri.isNotBlank()) {
                TextButton(onClick = { ContactRingtoneStore.setRingtoneUri(ctx, contact.primaryNumber, ""); contactToneUri = "" }) {
                    Text("إعادة نغمة الرنين للافتراضية")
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

            Text("الشريحة الافتراضية لهذا الشخص", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "تلقائي", 1 to "SIM 1", 2 to "SIM 2").forEach { (s, label) ->
                    FilterChip(selected = sim == s, onClick = { sim = s }, label = { Text(label) })
                }
            }

            Text("تذكير بالتواصل الدوري", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(0 to "بدون", 3 to "كل 3 أيام", 7 to "أسبوعياً", 14 to "كل أسبوعين", 30 to "شهرياً"), key = { it.first }) { (d, lbl) ->
                    FilterChip(selected = periodicDays == d, onClick = { periodicDays = d }, label = { Text(lbl) })
                }
            }

            Text("الوسم والتصنيف", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(availableTags, key = { it }) { t ->
                    FilterChip(selected = tag == t, onClick = { tag = if (tag == t) "" else t }, label = { Text(t) })
                }
            }

            Text("حالة العميل / المتابعة", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CrmStage.entries, key = { it.name }) { st ->
                    FilterChip(selected = stage == st, onClick = { stage = st }, label = { Text(st.labelAr) })
                }
            }
            OutlinedTextField(value = dealVal, onValueChange = { dealVal = it }, label = { Text("قيمة الطلب / الملاحظة المالية") }, singleLine = true, modifier = Modifier.fillMaxWidth())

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

            OutlinedButton(
                onClick = { onToggleEmergency(contact.primaryNumber, !contact.isEmergencyAllowed); onDismiss() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (contact.isEmergencyAllowed) "إلغاء استثناء الطوارئ أثناء الهدوء" else "السماح بالرنين أثناء الهدوء والصلاة (طوارئ)")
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

    if (showReminderDialog) {
        CallReminderDialog(
            initialName = contact.displayName,
            initialPhone = contact.primaryNumber,
            contacts = listOf(contact),
            onDismiss = { showReminderDialog = false },
            onConfirm = onAddReminder,
        )
    }
    pendingNumberAction?.let { action ->
        PhoneNumberPickerSheet(
            contact = contact,
            action = action,
            onPickNumber = { number -> dispatchNumberAction(action, number) },
            onCopyNumber = onCopy,
            onDismiss = { pendingNumberAction = null },
        )
    }
    if (showEditSheet) {
        EditContactSheet(
            contact = contact,
            availableTags = availableTags,
            onLoadDetails = onLoadEditDetails,
            onSave = { draft, cb -> onUpdateContact(contact, draft, cb) },
            onOpenSystemEdit = { onOpenSystemEdit(contact) },
            onRequestWritePermission = onRequestWriteContacts,
            onDismiss = { showEditSheet = false },
        )
    }
}
