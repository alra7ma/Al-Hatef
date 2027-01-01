package com.example.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.ui.components.WhatsAppBrandIcon
import com.example.ui.components.appCardBorder
import com.example.ui.components.clearContactPhotoCache
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun MyCardQrScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShare: (String) -> Unit,
    onCopy: (String) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var name by rememberSaveable { mutableStateOf(settings.myCardName) }
    var phone by rememberSaveable { mutableStateOf(settings.myCardPhone) }
    var email by rememberSaveable { mutableStateOf(settings.myCardEmail) }
    var org by rememberSaveable { mutableStateOf(settings.myCardOrg) }
    var showQr by rememberSaveable { mutableStateOf(true) }
    var hasUserEdited by rememberSaveable { mutableStateOf(false) }
    var justSaved by remember { mutableStateOf(false) }

    val currentPhotoUri by rememberUpdatedState(settings.myCardPhotoUri)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val savedUri = withContext(Dispatchers.IO) {
                    saveMyCardPhoto(context, uri, currentPhotoUri)
                }
                if (savedUri != null) {
                    clearContactPhotoCache()
                    onUpdateSettings { it.copy(myCardPhotoUri = savedUri) }
                    onShowMessage("تم تحديث صورة بطاقتك الشخصية")
                } else {
                    onShowMessage("تعذر حفظ الصورة المختارة")
                }
            }
        }
    }

    // Keep fields synced when DataStore finishes loading initially, without wiping active user typing
    LaunchedEffect(settings.myCardName, settings.myCardPhone, settings.myCardEmail, settings.myCardOrg) {
        if (!hasUserEdited) {
            name = settings.myCardName
            phone = settings.myCardPhone
            email = settings.myCardEmail
            org = settings.myCardOrg
        }
    }

    val cleanName = name.trim()
    val cleanPhone = phone.trim()
    val cleanEmail = email.trim()
    val cleanOrg = org.trim()

    val isDirty = cleanName != settings.myCardName.trim() ||
        cleanPhone != settings.myCardPhone.trim() ||
        cleanEmail != settings.myCardEmail.trim() ||
        cleanOrg != settings.myCardOrg.trim()

    fun escVCard(s: String) = s.trim()
        .replace("\\", "\\\\")
        .replace("\r", " ")
        .replace("\n", "\\n")
        .replace(";", "\\;")
        .replace(",", "\\,")

    val vcard = remember(cleanName, cleanPhone, cleanEmail, cleanOrg) {
        "BEGIN:VCARD\nVERSION:3.0\nFN:${escVCard(cleanName)}\nTEL:${escVCard(cleanPhone)}\nEMAIL:${escVCard(cleanEmail)}\nORG:${escVCard(cleanOrg)}\nEND:VCARD"
    }
    val summaryText = remember(cleanName, cleanPhone, cleanEmail, cleanOrg) {
        buildList {
            if (cleanName.isNotBlank()) add(cleanName)
            if (cleanOrg.isNotBlank()) add(cleanOrg)
            if (cleanPhone.isNotBlank()) add(cleanPhone)
            if (cleanEmail.isNotBlank()) add(cleanEmail)
        }.joinToString("\n")
    }

    fun saveCard() {
        focusManager.clearFocus()
        onUpdateSettings {
            it.copy(
                myCardName = cleanName,
                myCardPhone = cleanPhone,
                myCardEmail = cleanEmail,
                myCardOrg = cleanOrg,
            )
        }
        hasUserEdited = false
        justSaved = true
        onShowMessage("تم حفظ بيانات بطاقتك الشخصية")
    }

    ToolsSubScreenScaffold(title = "بطاقتي الشخصية", onBack = onBack) {
        LazyColumn(
            modifier = Modifier.imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Live Digital Identity Preview Card
            item {
                MyCardPreviewHeader(
                    name = cleanName,
                    phone = cleanPhone,
                    email = cleanEmail,
                    org = cleanOrg,
                    photoUri = settings.myCardPhotoUri,
                    vcard = vcard,
                    isDirty = isDirty,
                    showQr = showQr,
                    onToggleQr = { showQr = !showQr },
                    onPickPhoto = {
                        runCatching {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }.onFailure {
                            onShowMessage("تعذر فتح معرض الصور")
                        }
                    },
                    onRemovePhoto = {
                        val oldUri = settings.myCardPhotoUri
                        clearContactPhotoCache()
                        onUpdateSettings { it.copy(myCardPhotoUri = "") }
                        scope.launch(Dispatchers.IO) { deleteMyCardPhoto(context, oldUri) }
                        onShowMessage("تمت إزالة صورة بطاقتك الشخصية")
                    },
                )
            }

            // 2. Basic Info Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = appCardBorder(alpha = 0.35f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "المعلومات الأساسية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; hasUserEdited = true; justSaved = false },
                            label = { Text("الاسم الكامل") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            trailingIcon = if (name.isNotEmpty()) {
                                { IconButton(onClick = { name = ""; hasUserEdited = true; justSaved = false }) { Icon(Icons.Default.Close, contentDescription = "مسح الاسم") } }
                            } else null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier.fillMaxWidth().testTag("my_card_name_input"),
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it; hasUserEdited = true; justSaved = false },
                                label = { Text("رقم الهاتف") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                trailingIcon = if (phone.isNotEmpty()) {
                                    { IconButton(onClick = { phone = ""; hasUserEdited = true; justSaved = false }) { Icon(Icons.Default.Close, contentDescription = "مسح الرقم") } }
                                } else null,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier.fillMaxWidth().testTag("my_card_phone_input"),
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; hasUserEdited = true; justSaved = false },
                                label = { Text("البريد الإلكتروني") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                trailingIcon = if (email.isNotEmpty()) {
                                    { IconButton(onClick = { email = ""; hasUserEdited = true; justSaved = false }) { Icon(Icons.Default.Close, contentDescription = "مسح البريد") } }
                                } else null,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier.fillMaxWidth().testTag("my_card_email_input"),
                            )
                        }
                    }
                }
            }

            // 3. Work & Visibility Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = appCardBorder(alpha = 0.35f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "العمل والظهور",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        OutlinedTextField(
                            value = org,
                            onValueChange = { org = it; hasUserEdited = true; justSaved = false },
                            label = { Text("الشركة / النشاط") },
                            leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                            trailingIcon = if (org.isNotEmpty()) {
                                { IconButton(onClick = { org = ""; hasUserEdited = true; justSaved = false }) { Icon(Icons.Default.Close, contentDescription = "مسح العمل") } }
                            } else null,
                            minLines = 1,
                            maxLines = 2,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { saveCard() }),
                            modifier = Modifier.fillMaxWidth().testTag("my_card_org_input"),
                        )
                    }
                }
            }

            // 4. Primary Save & Share Actions
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { saveCard() },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("my_card_save_button"),
                    ) {
                        Icon(
                            if (justSaved && !isDirty) Icons.Default.CheckCircle else Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                isDirty -> "حفظ التعديلات"
                                justSaved -> "تم الحفظ بنجاح"
                                else -> "حفظ البطاقة"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onShare(vcard) },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("my_card_share_vcard"),
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مشاركة vCard", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                if (summaryText.isNotBlank()) onCopy(summaryText)
                                else onShowMessage("أضف بيانات البطاقة أولاً")
                            },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("my_card_copy_button"),
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("نسخ البيانات", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    val waLink = ArabicPhoneUtils.buildWhatsAppUrl(cleanPhone)
                    if (waLink.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onShare("تواصل معي مباشرة عبر واتساب:\n$cleanName\n$waLink") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("my_card_share_whatsapp"),
                        ) {
                            WhatsAppBrandIcon(size = 18.dp, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("مشاركة رابط واتساب المباشر لبطاقتي", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (isDirty) {
                        Spacer(Modifier.height(2.dp))
                        TextButton(
                            onClick = {
                                focusManager.clearFocus()
                                name = settings.myCardName
                                phone = settings.myCardPhone
                                email = settings.myCardEmail
                                org = settings.myCardOrg
                                hasUserEdited = false
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text("التراجع عن التعديلات")
                        }
                    }
                }
            }
        }
    }
}

private fun saveMyCardPhoto(context: Context, sourceUri: Uri, previousUri: String): String? = runCatching {
    val maxPx = 720
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    val largest = maxOf(bounds.outWidth, bounds.outHeight)
    while (largest / (sample * 2) >= maxPx) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = context.contentResolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        ?: return null
    val scaled = if (maxOf(decoded.width, decoded.height) > maxPx) {
        val ratio = maxPx.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
        Bitmap.createScaledBitmap(decoded, (decoded.width * ratio).toInt().coerceAtLeast(1), (decoded.height * ratio).toInt().coerceAtLeast(1), true)
    } else decoded
    val outFile = File(context.filesDir, "my_card_photo_${System.currentTimeMillis()}.jpg")
    FileOutputStream(outFile).use { scaled.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    if (scaled !== decoded) decoded.recycle()
    scaled.recycle()
    deleteMyCardPhoto(context, previousUri)
    Uri.fromFile(outFile).toString()
}.getOrNull()

private fun deleteMyCardPhoto(context: Context, photoUri: String) {
    if (photoUri.isBlank()) return
    runCatching {
        val parsed = Uri.parse(photoUri)
        if (parsed.scheme != "file") return
        val path = parsed.path ?: return
        val file = File(path)
        val root = context.filesDir.canonicalPath + File.separator
        if (file.canonicalPath.startsWith(root) && file.name.startsWith("my_card_photo_")) {
            file.delete()
        }
    }
}
