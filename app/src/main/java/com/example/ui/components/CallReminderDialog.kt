package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactEntry
import java.util.Calendar

private const val PRESET_EVENING = -1L
private const val PRESET_TOMORROW_MORNING = -2L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CallReminderDialog(
    initialName: String = "",
    initialPhone: String = "",
    initialTitle: String = "",
    contacts: List<ContactEntry> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String, title: String, dueAt: Long) -> Unit = { _, _, _, _ -> },
    onConfirmExtended: ((
        name: String,
        phone: String,
        title: String,
        dueAt: Long,
        priority: String,
        repeatRule: String,
        preferredSim: Int,
    ) -> Unit)? = null,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var title by remember { mutableStateOf(initialTitle) }
    var dueAt by remember { mutableLongStateOf(System.currentTimeMillis() + 3_600_000L) }
    var selectedPresetKey by remember { mutableStateOf("HOUR") }
    var priority by remember { mutableStateOf("عادي") }
    var repeatRule by remember { mutableStateOf("NONE") }
    var preferredSim by remember { mutableIntStateOf(0) }
    var showContactPicker by remember { mutableStateOf(false) }
    var pendingMultiNumberContact by remember { mutableStateOf<ContactEntry?>(null) }
    var showSelectedCallerCard by remember { mutableStateOf(initialName.isNotBlank() && initialPhone.isNotBlank()) }

    val timePresets = remember {
        listOf(
            Triple("15M", "بعد 15 د", 15 * 60_000L),
            Triple("30M", "بعد 30 د", 30 * 60_000L),
            Triple("HOUR", "بعد ساعة", 60 * 60_000L),
            Triple("3H", "بعد 3 ساعات", 3 * 60 * 60_000L),
            Triple("EVE", "المساء 6 م", PRESET_EVENING),
            Triple("TMR", "غداً 9 ص", PRESET_TOMORROW_MORNING),
        )
    }
    val reasonPresets = remember {
        listOf(
            "معاودة الاتصال",
            "متابعة عميل",
            "اجتماع",
            "تأكيد طلب",
            "موعد عائلي",
            "مهمة عاجلة",
        )
    }

    fun applyPreset(key: String, offset: Long) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedPresetKey = key
        val now = System.currentTimeMillis()
        dueAt = when (offset) {
            PRESET_EVENING -> Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 18)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now + 60_000L) add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            PRESET_TOMORROW_MORNING -> Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            else -> now + offset
        }
    }

    fun pickDate() {
        val cal = Calendar.getInstance().apply { timeInMillis = dueAt }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = dueAt
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                dueAt = updated.timeInMillis
                selectedPresetKey = ""
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 60_000L
        }.show()
    }

    fun pickTime() {
        val cal = Calendar.getInstance().apply { timeInMillis = dueAt }
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = dueAt
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (updated.timeInMillis <= System.currentTimeMillis()) {
                    updated.add(Calendar.DAY_OF_YEAR, 1)
                }
                dueAt = updated.timeInMillis
                selectedPresetKey = ""
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false,
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.AccessAlarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "جدولة تذكير بالاتصال",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "حدد الرقم والموعد وسننبّهك بزر اتصال مباشر",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("reminder_close_button"),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق")
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // Scrollable Body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Caller Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = appCardBorder(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "بيانات المتصل",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            if (contacts.isNotEmpty()) {
                                TextButton(
                                    onClick = { showContactPicker = true },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("reminder_pick_contact_button"),
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("من الأسماء")
                                }
                            }
                        }

                        if (showSelectedCallerCard && name.isNotBlank() && phone.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = name.trim().firstOrNull()?.uppercase() ?: "؟",
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        LtrPhoneText(phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = { showSelectedCallerCard = false },
                                        modifier = Modifier.testTag("reminder_edit_caller_button"),
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "تغيير الرقم", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("رقم الهاتف *") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reminder_phone_input"),
                            )
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("اسم الشخص (اختياري)") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reminder_name_input"),
                            )
                        }
                    }
                }

                // Reason & Notes Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = appCardBorder(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "سبب الاتصال",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            reasonPresets.forEach { preset ->
                                FilterChip(
                                    selected = title == preset,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        title = if (title == preset) "" else preset
                                    },
                                    label = { Text(preset) },
                                    colors = appFilterChipColors(),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = { Text("أضف ملاحظة أو سبب الاتصال (اختياري)...") },
                            leadingIcon = { Icon(Icons.Outlined.EditNote, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reminder_reason_input"),
                        )
                    }
                }

                // Smart Time Selection Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = appCardBorder(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "الموعد والاختيار السريع",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            timePresets.forEach { (key, label, offset) ->
                                FilterChip(
                                    selected = selectedPresetKey == key,
                                    onClick = { applyPreset(key, offset) },
                                    label = { Text(label) },
                                    colors = appFilterChipColors(),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("reminder_preset_${key.lowercase()}"),
                                )
                            }
                        }
                        ReminderDateAndTimeCards(
                            dueAt = dueAt,
                            onPickDate = ::pickDate,
                            onPickTime = ::pickTime,
                        )
                    }
                }

                // Priority, Repeat & SIM Options
                ReminderPriorityRepeatSimSection(
                    priority = priority,
                    repeatRule = repeatRule,
                    preferredSim = preferredSim,
                    onPriorityChange = { priority = it },
                    onRepeatChange = { repeatRule = it },
                    onSimChange = { preferredSim = it },
                )
            }

            // Sticky Full-Width Bottom Action Bar
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    enabled = phone.isNotBlank(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val finalTitle = title.trim().ifBlank { "معاودة الاتصال" }
                        if (onConfirmExtended != null) {
                            onConfirmExtended(name, phone, finalTitle, dueAt, priority, repeatRule, preferredSim)
                        } else {
                            onConfirm(name, phone, finalTitle, dueAt)
                        }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("reminder_save_button"),
                ) {
                    Icon(Icons.Default.AlarmOn, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("حفظ التذكير", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("reminder_cancel_button"),
                ) {
                    Text("إلغاء", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }

    if (showContactPicker) {
        ReminderQuickContactPickerDialog(
            contacts = contacts,
            onPick = { picked ->
                if (hasMultipleNumbers(picked)) {
                    showContactPicker = false
                    pendingMultiNumberContact = picked
                } else {
                    name = picked.displayName
                    phone = picked.primaryNumber
                    showSelectedCallerCard = true
                    showContactPicker = false
                }
            },
            onDismiss = { showContactPicker = false },
        )
    }

    pendingMultiNumberContact?.let { multi ->
        PhoneNumberPickerSheet(
            contact = multi,
            action = ContactNumberAction.SELECT,
            onPickNumber = { chosen ->
                name = multi.displayName
                phone = chosen
                showSelectedCallerCard = true
                pendingMultiNumberContact = null
            },
            onDismiss = { pendingMultiNumberContact = null },
        )
    }
}
