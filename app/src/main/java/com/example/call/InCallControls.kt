package com.example.call

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.SwapCalls
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.InCallActionKey
import com.example.data.model.parseInCallButtonOrder
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.SalmonDeep
import com.example.util.ArabicPhoneUtils

@Composable
internal fun PostCallSummaryCard(
    endedNum: String,
    endedName: String? = null,
    durationSec: Long,
    quickNote: String,
    showPostCallButtons: Boolean = true,
    onQuickNoteChange: (String) -> Unit,
    onCallBack: (() -> Unit)? = null,
    onOpenWhatsApp: () -> Unit,
    onAddReminder: () -> Unit,
    onSaveAndClose: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.CallEnd, contentDescription = null, tint = SalmonDeep, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(12.dp))
                Text("انتهت المكالمة", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                if (!endedName.isNullOrBlank() && endedName != endedNum) {
                    Text(endedName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Text(ArabicPhoneUtils.formatLtr(endedNum), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("المدة: ${ArabicPhoneUtils.formatDuration(durationSec)}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showPostCallButtons && onCallBack != null) {
                        Button(onClick = onCallBack, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (durationSec == 0L) "معاودة" else "اتصال")
                        }
                    }
                    OutlinedButton(onClick = onOpenWhatsApp, modifier = Modifier.weight(1f)) { Text("واتساب") }
                    OutlinedButton(onClick = onAddReminder, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.AccessAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تذكير")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = quickNote,
                    onValueChange = onQuickNoteChange,
                    label = { Text("ملاحظة سريعة بعد المكالمة") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onSaveAndClose, modifier = Modifier.weight(1f)) { Text("حفظ وإغلاق") }
                    if (showPostCallButtons) {
                        OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) { Text("إغلاق") }
                    }
                }
            }
        }
    }
}

@Composable
fun InCallActiveControls(
    state: ActiveCallUiState,
    settings: AppSettings,
    isPreview: Boolean,
    showDtmf: Boolean,
    showNote: Boolean,
    showCalc: Boolean,
    showScript: Boolean,
    showAddCall: Boolean = false,
    showSimSwitch: Boolean = false,
    showConference: Boolean = false,
    torchOn: Boolean,
    isRecording: Boolean = false,
    onToggleRecord: () -> Unit = {},
    onTogglePanel: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onOpenContacts: () -> Unit = {},
    onAddCall: () -> Unit = { onTogglePanel("add_call") },
    onSwapCalls: () -> Unit = { CallManager.swapCalls() },
    onMergeCalls: () -> Unit = { CallManager.mergeConference() },
    onToggleMutePreview: () -> Unit = {},
    onToggleSpeakerPreview: () -> Unit = {},
    onToggleHoldPreview: () -> Unit = {},
    showPreviewExitHint: Boolean = true,
    compactPreview: Boolean = false,
    onEnd: () -> Unit,
) {
    val rawBtnSz = settings.inCallButtonSizeDp.coerceIn(48, 84)
    val rawEndSz = settings.inCallEndButtonSizeDp.coerceIn(56, 98)
    val btnSz = if (compactPreview) rawBtnSz.coerceAtMost(50) else rawBtnSz
    val endSz = (if (compactPreview) rawEndSz.coerceAtMost(62) else rawEndSz).dp
    val rowSpacing = if (compactPreview) 8.dp else 12.dp
    val containerVertPad = if (compactPreview) 10.dp else 12.dp
    val glassMod = if (settings.inCallGlassBorder) {
        Modifier.border(1.2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
    } else Modifier
    val scrimColor = if (settings.inCallDarkScrimBehindButtons) Color.Black.copy(alpha = 0.32f) else Color.Transparent

    val orderedKeys = remember(settings.inCallReorderButtons, settings.inCallButtonOrderCsv, settings.inCallHideContactsBtn) {
        val base = if (settings.inCallReorderButtons) parseInCallButtonOrder(settings.inCallButtonOrderCsv) else parseInCallButtonOrder("")
        if (settings.inCallHideContactsBtn) base.filter { it != InCallActionKey.CONTACTS } else base
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(scrimColor)
            .then(glassMod)
            .padding(vertical = containerVertPad, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(rowSpacing),
    ) {
        orderedKeys.chunked(3).forEach { rowKeys ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                rowKeys.forEach { key ->
                    when (key) {
                        InCallActionKey.MUTE -> InCallActionButton(if (state.isMuted) Icons.Default.MicOff else Icons.Default.Mic, "كتم", state.isMuted, btnSz) {
                            if (isPreview) onToggleMutePreview() else CallManager.toggleMute()
                        }
                        InCallActionKey.KEYPAD -> InCallActionButton(Icons.Default.Dialpad, "الأرقام", showDtmf, btnSz) { onTogglePanel("dtmf") }
                        InCallActionKey.SPEAKER -> InCallActionButton(Icons.AutoMirrored.Filled.VolumeUp, "مكبر", state.isSpeaker, btnSz) {
                            if (isPreview) onToggleSpeakerPreview() else CallManager.toggleSpeaker()
                        }
                        InCallActionKey.ADD -> InCallActionButton(Icons.Default.AddIcCall, "إضافة مكالمة", showAddCall, btnSz) { onAddCall() }
                        InCallActionKey.HOLD -> InCallActionButton(if (state.isHeld) Icons.Default.PlayArrow else Icons.Default.Pause, if (state.isHeld) "استئناف" else "تعليق", state.isHeld, btnSz) {
                            if (isPreview) onToggleHoldPreview() else CallManager.toggleHold()
                        }
                        InCallActionKey.CONTACTS -> InCallActionButton(Icons.Default.People, "جهات الاتصال", false, btnSz) { onOpenContacts() }
                    }
                }
            }
        }
        if (settings.inCallShowNoteButton || settings.inCallShowTorchButton || settings.inCallEndInButtonRow) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                if (settings.inCallShowNoteButton) {
                    InCallActionButton(Icons.Default.NoteAlt, "ملاحظة", showNote, btnSz) { onTogglePanel("note") }
                }
                if (settings.inCallShowTorchButton) {
                    InCallActionButton(Icons.Default.FlashlightOn, "كشاف", torchOn, btnSz, onToggleTorch)
                }
                if (settings.inCallEndInButtonRow) {
                    Box(
                        modifier = Modifier.size(btnSz.dp).clip(CircleShape).background(CallMissedRed).clickable(onClick = onEnd),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "إنهاء المكالمة", tint = Color.White, modifier = Modifier.size((btnSz * 0.45f).dp))
                    }
                }
            }
        }
        val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = Color.White.copy(alpha = 0.14f),
            labelColor = Color.White,
            iconColor = Color.White,
            selectedContainerColor = Color.White.copy(alpha = 0.30f),
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = isRecording,
                onClick = onToggleRecord,
                colors = chipColors,
                label = { Text(if (isRecording) "إيقاف التسجيل" else "تسجيل") },
                leadingIcon = {
                    Icon(
                        if (isRecording) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = null,
                        tint = if (isRecording) CallMissedRed else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
            if (settings.inCallShowCalcButton) {
                FilterChip(
                    selected = showCalc,
                    onClick = { onTogglePanel("calc") },
                    colors = chipColors,
                    label = { Text("حاسبة") },
                    leadingIcon = { Icon(Icons.Default.Calculate, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("incall_chip_calc"),
                )
            }
            val simChipText = when (state.simSlot) {
                1 -> settings.sim1Label.ifBlank { "الشريحة 1" }
                2 -> settings.sim2Label.ifBlank { "الشريحة 2" }
                else -> "الشريحة"
            }
            FilterChip(
                selected = showSimSwitch,
                onClick = { onTogglePanel("sim_switch") },
                colors = chipColors,
                label = { Text(simChipText) },
                leadingIcon = { Icon(Icons.Default.SimCard, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("incall_chip_sim"),
            )
            if (settings.inCallShowScriptButton) {
                FilterChip(
                    selected = showScript,
                    onClick = { onTogglePanel("script") },
                    colors = chipColors,
                    label = { Text("نص المكالمة") },
                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                )
            }
        }
        if (state.callCount >= 2 || state.isConference) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.callCount >= 2 || state.canSwap) {
                    OutlinedButton(
                        onClick = onSwapCalls,
                        modifier = Modifier.testTag("incall_btn_swap"),
                    ) {
                        Icon(Icons.Default.SwapCalls, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تبديل", color = Color.White)
                    }
                }
                if (state.callCount >= 2) {
                    OutlinedButton(
                        onClick = onMergeCalls,
                        modifier = Modifier.testTag("incall_btn_merge"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.CallMerge,
                            contentDescription = null,
                            tint = if (state.canConference) Color.White else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("دمج", color = if (state.canConference) Color.White else Color.White.copy(alpha = 0.72f))
                    }
                }
                if (state.isConference) {
                    OutlinedButton(
                        onClick = { onTogglePanel("conference") },
                        modifier = Modifier.testTag("incall_btn_manage_conf"),
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = if (showConference) Color(0xFFFFC9B9) else Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("المشاركون (${state.conferenceParticipants.size.coerceAtLeast(2)})", color = Color.White)
                    }
                }
            }
        }
        if (!settings.inCallEndInButtonRow) {
            Box(
                modifier = Modifier.size(endSz).clip(CircleShape).background(CallMissedRed).clickable(onClick = onEnd),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.CallEnd,
                    contentDescription = "إنهاء المكالمة",
                    tint = Color.White,
                    modifier = Modifier.size((endSz.value * 0.44f).dp),
                )
            }
        }
        if (isPreview && showPreviewExitHint) {
            Text("اضغط زر الإنهاء للخروج من المعاينة", color = Color(0xFFDDC5BE), style = MaterialTheme.typography.bodySmall)
        }
    }
}
