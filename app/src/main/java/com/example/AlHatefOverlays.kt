package com.example

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ContactEntry
import com.example.data.repository.ContactEditorHelper
import com.example.system.FloatingPreviewOverlay
import com.example.ui.components.LtrPhoneText
import com.example.ui.screens.ContactDetailSheet
import com.example.ui.viewmodel.AlHatefViewModel
import com.example.util.ArabicPhoneUtils

internal class OverlayPermissionState(
    val hasPermission: Boolean,
    val request: () -> Unit,
    val armChainPrompt: () -> Unit,
    val launchIfArmed: () -> Unit,
)

@Composable
internal fun rememberOverlayPermissionState(context: Context): OverlayPermissionState {
    val appCtx = remember(context) { context.applicationContext }
    var hasOverlay by remember { mutableStateOf(FloatingPreviewOverlay.canDrawOverlays(appCtx)) }
    var armed by remember { mutableStateOf(false) }
    val overlayLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        hasOverlay = FloatingPreviewOverlay.canDrawOverlays(appCtx)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlay = FloatingPreviewOverlay.canDrawOverlays(appCtx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val requestOverlay: () -> Unit = {
        runCatching { overlayLauncher.launch(FloatingPreviewOverlay.createOverlayPermissionIntent(appCtx)) }
    }
    return OverlayPermissionState(
        hasPermission = hasOverlay,
        request = requestOverlay,
        armChainPrompt = { armed = true },
        launchIfArmed = {
            if (armed) {
                armed = false
                if (!FloatingPreviewOverlay.canDrawOverlays(appCtx)) {
                    requestOverlay()
                }
            }
        },
    )
}

@Composable
internal fun AlHatefOverlays(
    viewModel: AlHatefViewModel,
    selectedContact: ContactEntry?,
    availableTags: List<String>,
    defaultSmsSim: Int,
    pendingConfirm: Pair<String, Int>?,
    redialCountdown: Pair<String, Int>?,
    lockedContactPrompt: ContactEntry?,
    showWhatsApp: Boolean = true,
    showWhatsAppBiz: Boolean = true,
    showTelegram: Boolean = true,
    onAddReminder: (String, String, String, Long) -> Unit,
) {
    selectedContact?.let { contact ->
        val ctx = LocalContext.current
        val writePermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.showMessage(
                if (granted) "تم منح صلاحية تعديل جهات الاتصال — اضغط حفظ"
                else "لم يتم منح الصلاحية، يمكنك التعديل من تطبيق جهات الاتصال"
            )
        }
        ContactDetailSheet(
            contact = contact,
            availableTags = availableTags,
            showWhatsApp = showWhatsApp,
            showWhatsAppBiz = showWhatsAppBiz,
            showTelegram = showTelegram,
            onDismiss = { viewModel.openContactDetail(null) },
            onCall = { num, sim -> viewModel.requestCall(num, sim) },
            onWhatsApp = { num, biz -> viewModel.telecom.openWhatsApp(num, business = biz) },
            onTelegram = { viewModel.telecom.openTelegram(it) },
            onSms = { viewModel.telecom.openSms(it, simSlot = defaultSmsSim) },
            onEmail = { viewModel.telecom.openEmail(it) },
            onMaps = { viewModel.telecom.openMaps(it) },
            onCopy = {
                viewModel.telecom.copyToClipboard("phone", it)
                viewModel.showMessage("تم نسخ الرقم")
            },
            onShare = { viewModel.telecom.shareText(contact.displayName, it) },
            onBlock = { viewModel.blockNumber(it) },
            onDeleteLocal = { viewModel.deleteLocalContact(it) },
            onAddReminder = onAddReminder,
            onSaveMeta = { num, tag, notes, sim, stage, deal, rating, arch, vault, bday, locked, pDays ->
                viewModel.saveContactMeta(
                    number = num, tag = tag, notes = notes, preferredSim = sim,
                    crmStage = stage, dealValue = deal, rating = rating, isArchived = arch,
                    isVaulted = vault, isLocked = locked, birthday = bday, periodicDays = pDays,
                )
            },
            onToggleEmergency = { num, allowed -> viewModel.saveContactMeta(num, isEmergency = allowed) },
            onLoadEditDetails = { viewModel.loadContactEditDetails(it) },
            onUpdateContact = { target, draft, cb -> viewModel.updateContact(target, draft, cb) },
            onOpenSystemEdit = { target ->
                val intent = ContactEditorHelper.buildSystemEditContactIntent(ctx, target.id)
                if (intent != null) {
                    runCatching { ctx.startActivity(intent) }
                        .onFailure { viewModel.showMessage("تعذر فتح تطبيق جهات الاتصال") }
                }
            },
            onRequestWriteContacts = { writePermLauncher.launch(Manifest.permission.WRITE_CONTACTS) },
        )
    }

    pendingConfirm?.let { (number, _) ->
        val allContacts by viewModel.allContacts.collectAsStateWithLifecycle()
        val matchedName = remember(number, allContacts) {
            allContacts.firstOrNull { c ->
                ArabicPhoneUtils.numbersMatch(c.primaryNumber, number) ||
                    c.numbers.any { ArabicPhoneUtils.numbersMatch(it.number, number) }
            }?.displayName?.takeIf { it.isNotBlank() }
        }
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingCall() },
            title = { Text("تأكيد إجراء المكالمة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (matchedName != null) {
                        Text("هل تريد الاتصال بـ:")
                        Text(
                            text = matchedName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        LtrPhoneText(
                            number = number,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text("هل تريد الاتصال بالرقم التالي؟")
                        LtrPhoneText(number, style = MaterialTheme.typography.titleMedium)
                    }
                }
            },
            confirmButton = { Button(onClick = { viewModel.confirmPendingCall() }) { Text("نعم، اتصال") } },
            dismissButton = { TextButton(onClick = { viewModel.dismissPendingCall() }) { Text("إلغاء") } },
        )
    }

    redialCountdown?.let { (number, secLeft) ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelAutoRedial() },
            title = { Text("إعادة اتصال تلقائية") },
            text = {
                Column {
                    Text("سيتم الاتصال تلقائياً بعد $secLeft ثانية:")
                    LtrPhoneText(number, style = MaterialTheme.typography.titleMedium)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.cancelAutoRedial()
                    viewModel.requestCall(number)
                }) { Text("اتصال الآن") }
            },
            dismissButton = { TextButton(onClick = { viewModel.cancelAutoRedial() }) { Text("إلغاء") } },
        )
    }

    lockedContactPrompt?.let { lockedContact ->
        var pinInput by remember(lockedContact.id) { mutableStateOf("") }
        var wrongPin by remember(lockedContact.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { viewModel.dismissLockedContactPrompt() },
            title = { Text("بطاقة مقفولة — ${lockedContact.displayName}") },
            text = {
                Column {
                    Text("أدخل رمز الحماية (PIN) لعرض تفاصيل جهة الاتصال:")
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it.filter(Char::isDigit).take(4)
                            wrongPin = false
                        },
                        label = { Text("رمز PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = wrongPin,
                    )
                    if (wrongPin) {
                        Text("الرمز غير صحيح", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = pinInput.length == 4,
                    onClick = { if (!viewModel.unlockContactWithPin(pinInput)) wrongPin = true },
                ) { Text("فتح") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissLockedContactPrompt() }) { Text("إلغاء") }
            },
        )
    }
}
