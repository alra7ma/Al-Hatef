package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactEntry
import com.example.data.repository.ContactEditDraft
import com.example.data.repository.ContactEditResult
import com.example.data.repository.ContactEditorHelper
import com.example.data.repository.EditablePhoneItem
import com.example.data.repository.LoadedSystemContactDetails
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppInputShape
import com.example.ui.components.AppPillShape
import com.example.ui.components.ContactAvatar
import com.example.ui.components.appCardBorder
import com.example.ui.components.appFilterChipColors
import com.example.ui.theme.CallMissedRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditContactSheet(
    contact: ContactEntry,
    availableTags: List<String>,
    onLoadDetails: suspend (ContactEntry) -> LoadedSystemContactDetails,
    onSave: (ContactEditDraft, (ContactEditResult) -> Unit) -> Unit,
    onOpenSystemEdit: () -> Unit,
    onRequestWritePermission: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var loading by remember(contact.id) { mutableStateOf(!contact.isLocalOnly) }
    var saving by remember { mutableStateOf(false) }
    var isReadOnlyAccount by remember(contact.id) { mutableStateOf(false) }
    var showPermissionPrompt by remember { mutableStateOf(false) }
    var saveErrorMessage by remember(contact.id) { mutableStateOf<String?>(null) }
    var accountName by remember(contact.id) { mutableStateOf(contact.accountName) }

    val initialDraft = remember(contact.id) { ContactEditorHelper.draftFromContactEntry(contact) }
    var name by remember(contact.id) { mutableStateOf(initialDraft.displayName) }
    val phones = remember(contact.id) {
        mutableStateListOf<EditablePhoneItem>().apply { addAll(initialDraft.phones) }
    }
    var email by remember(contact.id) { mutableStateOf(initialDraft.email) }
    var org by remember(contact.id) { mutableStateOf(initialDraft.organization) }
    var job by remember(contact.id) { mutableStateOf(initialDraft.jobTitle) }
    var address by remember(contact.id) { mutableStateOf(initialDraft.address) }
    var birthday by remember(contact.id) { mutableStateOf(initialDraft.birthday) }
    var notes by remember(contact.id) { mutableStateOf(initialDraft.notes) }
    var tag by remember(contact.id) { mutableStateOf(initialDraft.tag) }
    var photoUri by remember(contact.id) { mutableStateOf(initialDraft.photoUri) }
    var photoChanged by remember(contact.id) { mutableStateOf(false) }
    var showMoreFields by remember(contact.id) {
        mutableStateOf(
            initialDraft.email.isNotBlank() ||
                initialDraft.organization.isNotBlank() ||
                initialDraft.jobTitle.isNotBlank() ||
                initialDraft.address.isNotBlank() ||
                initialDraft.birthday.isNotBlank()
        )
    }

    LaunchedEffect(contact.id) {
        if (!contact.isLocalOnly) {
            val loaded = onLoadDetails(contact)
            val d = loaded.draft
            name = d.displayName
            phones.clear()
            phones.addAll(d.phones)
            email = d.email
            org = d.organization
            job = d.jobTitle
            address = d.address
            birthday = d.birthday
            notes = d.notes
            tag = d.tag
            isReadOnlyAccount = loaded.isReadOnly
            accountName = loaded.accountName
            if (d.email.isNotBlank() || d.organization.isNotBlank() || d.jobTitle.isNotBlank() ||
                d.address.isNotBlank() || d.birthday.isNotBlank()
            ) {
                showMoreFields = true
            }
            loading = false
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            photoUri = uri.toString()
            photoChanged = true
        }
    }

    val hasValidInput = name.isNotBlank() && phones.any { it.number.isNotBlank() }

    fun submitSave() {
        if (!hasValidInput || saving) return
        saving = true
        saveErrorMessage = null
        val draft = ContactEditDraft(
            displayName = name,
            phones = phones.toList(),
            email = email,
            organization = org,
            jobTitle = job,
            address = address,
            birthday = birthday,
            notes = notes,
            tag = tag,
            photoUri = photoUri,
            photoChanged = photoChanged,
        )
        onSave(draft) { result ->
            saving = false
            when (result) {
                ContactEditResult.Success -> onDismiss()
                ContactEditResult.ReadOnlyAccount -> {
                    isReadOnlyAccount = true
                    saveErrorMessage = null
                }
                ContactEditResult.PermissionMissing -> {
                    showPermissionPrompt = true
                    saveErrorMessage = null
                }
                ContactEditResult.InvalidInput -> {
                    saveErrorMessage = "الاسم ورقم هاتف صحيح مطلوبان"
                }
                ContactEditResult.Failed -> {
                    saveErrorMessage = ContactEditorHelper.lastFailureReasonAr
                        .ifBlank { "تعذر حفظ التعديلات. جرّب فتحها في تطبيق جهات اتصال الهاتف." }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق")
                }
                Text(
                    text = "تعديل جهة الاتصال",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
                TextButton(
                    onClick = ::submitSave,
                    enabled = hasValidInput && !saving && !loading,
                    modifier = Modifier.testTag("edit_contact_save_top"),
                ) {
                    Text("حفظ", fontWeight = FontWeight.Bold)
                }
            }

            if (isReadOnlyAccount) {
                Surface(shape = AppCardShape, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), border = appCardBorder(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("جهة الاتصال مرتبطة بحساب للقراءة فقط${if (accountName.isNotBlank()) " ($accountName)" else ""}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        OutlinedButton(onClick = onOpenSystemEdit, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("التعديل في تطبيق جهات اتصال الهاتف")
                        }
                    }
                }
            }

            if (showPermissionPrompt) {
                Surface(shape = AppCardShape, color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("يلزم منح صلاحية تعديل جهات الاتصال", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showPermissionPrompt = false; onRequestWritePermission() }) { Text("منح الصلاحية", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            saveErrorMessage?.let { err ->
                Surface(shape = AppCardShape, color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth().testTag("edit_contact_error_banner")) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        if (!contact.isLocalOnly) {
                            TextButton(onClick = onOpenSystemEdit) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("التعديل في تطبيق جهات اتصال الهاتف", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Photo picker header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ContactAvatar(name.ifBlank { contact.displayName }, photoUri, size = 62.dp, isStarred = contact.isStarred, tag = tag)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        },
                        shape = AppPillShape,
                        modifier = Modifier.testTag("edit_contact_pick_photo"),
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri.isNullOrBlank()) "إضافة صورة" else "تغيير الصورة")
                    }
                    if (!photoUri.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                photoUri = null
                                photoChanged = true
                            },
                        ) {
                            Text("إزالة الصورة", color = CallMissedRed)
                        }
                    }
                }
            }

            if (loading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("جاري تحميل كل البيانات...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; saveErrorMessage = null },
                label = { Text("الاسم الكامل *") },
                isError = name.isBlank(),
                singleLine = true,
                shape = AppInputShape,
                modifier = Modifier.fillMaxWidth().testTag("edit_contact_name"),
            )

            // Multiple phone numbers section
            Surface(
                shape = AppCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = appCardBorder(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "أرقام الهاتف",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    phones.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedTextField(
                                value = item.number,
                                onValueChange = { next ->
                                    phones[index] = item.copy(number = next)
                                    saveErrorMessage = null
                                },
                                label = { Text(if (index == 0) "الرقم الأساسي *" else "رقم إضافي") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = AppInputShape,
                                modifier = Modifier.weight(1f).testTag("edit_contact_phone_$index"),
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val nextType = ContactEditorHelper.nextPhoneType(item.type)
                                    phones[index] = item.copy(
                                        type = nextType,
                                        labelAr = ContactEditorHelper.phoneTypeLabelAr(nextType),
                                    )
                                },
                                label = { Text(item.labelAr) },
                                shape = AppPillShape,
                                colors = appFilterChipColors(),
                            )
                            if (phones.size > 1) {
                                IconButton(
                                    onClick = { phones.removeAt(index) },
                                    modifier = Modifier.testTag("edit_contact_remove_phone_$index"),
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "حذف الرقم",
                                        tint = CallMissedRed,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = { phones.add(EditablePhoneItem("")) },
                        modifier = Modifier.testTag("edit_contact_add_phone"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إضافة رقم آخر", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات") },
                shape = AppInputShape,
                modifier = Modifier.fillMaxWidth().testTag("edit_contact_notes"),
            )

            Text("الوسم والتصنيف", style = MaterialTheme.typography.labelLarge)
            val chipColors = appFilterChipColors()
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(availableTags, key = { it }) { t ->
                    FilterChip(
                        selected = tag == t,
                        onClick = { tag = if (tag == t) "" else t },
                        label = { Text(t) },
                        shape = AppPillShape,
                        border = null,
                        colors = chipColors,
                    )
                }
            }

            TextButton(
                onClick = { showMoreFields = !showMoreFields },
                modifier = Modifier.fillMaxWidth().testTag("edit_contact_toggle_more"),
            ) {
                Icon(
                    if (showMoreFields) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (showMoreFields) "إخفاء التفاصيل الإضافية" else "إضافة تفاصيل أخرى (شركة، بريد، عنوان...)")
            }

            AnimatedVisibility(visible = showMoreFields) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = org, onValueChange = { org = it }, label = { Text("الشركة / الجهة") }, singleLine = true, shape = AppInputShape, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = job, onValueChange = { job = it }, label = { Text("المسمى الوظيفي") }, singleLine = true, shape = AppInputShape, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), shape = AppInputShape, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, singleLine = true, shape = AppInputShape, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = birthday, onValueChange = { birthday = it }, label = { Text("تاريخ الميلاد (DD/MM)") }, singleLine = true, shape = AppInputShape, modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = ::submitSave,
                enabled = hasValidInput && !saving && !loading,
                shape = AppPillShape,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("edit_contact_save_btn"),
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("حفظ التعديلات", fontWeight = FontWeight.Bold)
            }

            if (!contact.isLocalOnly && !isReadOnlyAccount) {
                TextButton(
                    onClick = onOpenSystemEdit,
                    modifier = Modifier.fillMaxWidth().testTag("edit_contact_open_system"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("فتح في تطبيق جهات اتصال الهاتف")
                }
            }
        }
    }
}
