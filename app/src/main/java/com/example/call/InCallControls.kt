package com.example.call

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapCalls
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.SalmonDeep
import com.example.util.ArabicPhoneUtils

@Composable
internal fun PostCallSummaryCard(
    endedNum: String,
    endedName: String? = null,
    durationSec: Long,
    quickNote: String,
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
                    if (onCallBack != null) {
                        Button(onClick = onCallBack, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (durationSec == 0L) "إعادة" else "اتصال")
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
                    OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) { Text("إغلاق") }
                }
            }
        }
    }
}

@Composable
internal fun InCallIncomingControls(
    onToggleQuickReply: () -> Unit,
    onRemindLater: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedButton(onClick = onToggleQuickReply) {
                Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("رد برسالة", color = Color.White)
            }
            OutlinedButton(onClick = onRemindLater) {
                Icon(Icons.Outlined.AccessAlarm, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تذكير لاحقاً", color = Color.White)
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(
                modifier = Modifier.size(76.dp).clip(CircleShape).background(CallMissedRed).clickable { CallManager.rejectOrHangup() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.CallEnd, contentDescription = "رفض", tint = Color.White, modifier = Modifier.size(34.dp)) }
            Box(
                modifier = Modifier.size(76.dp).clip(CircleShape).background(CallIncomingGreen).clickable { CallManager.answer() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.Call, contentDescription = "رد", tint = Color.White, modifier = Modifier.size(34.dp)) }
        }
    }
}

@Composable
internal fun InCallActiveControls(
    state: ActiveCallUiState,
    settings: com.example.data.model.AppSettings,
    isPreview: Boolean,
    showDtmf: Boolean,
    showNote: Boolean,
    showCalc: Boolean,
    showScript: Boolean,
    torchOn: Boolean,
    onTogglePanel: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onEnd: () -> Unit,
) {
    val btnSz = settings.inCallButtonSizeDp.coerceIn(48, 84)
    val endSz = settings.inCallEndButtonSizeDp.coerceIn(56, 98).dp
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            InCallActionButton(if (state.isMuted) Icons.Default.MicOff else Icons.Default.Mic, "كتم", state.isMuted, btnSz) {
                if (!isPreview) CallManager.toggleMute()
            }
            InCallActionButton(Icons.Default.Dialpad, "الأرقام", showDtmf, btnSz) { onTogglePanel("dtmf") }
            InCallActionButton(Icons.AutoMirrored.Filled.VolumeUp, "مكبر", state.isSpeaker, btnSz) {
                if (!isPreview) CallManager.toggleSpeaker()
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            InCallActionButton(if (state.isHeld) Icons.Default.PlayArrow else Icons.Default.Pause, if (state.isHeld) "استئناف" else "تعليق", state.isHeld, btnSz) {
                if (!isPreview) CallManager.toggleHold()
            }
            if (settings.inCallShowNoteButton) {
                InCallActionButton(Icons.Default.NoteAlt, "ملاحظة", showNote, btnSz) { onTogglePanel("note") }
            }
            if (settings.inCallShowTorchButton) {
                InCallActionButton(Icons.Default.FlashlightOn, "كشاف", torchOn, btnSz, onToggleTorch)
            }
        }
        if (settings.inCallShowCalcButton || settings.inCallShowScriptButton) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (settings.inCallShowCalcButton) {
                    FilterChip(
                        selected = showCalc,
                        onClick = { onTogglePanel("calc") },
                        label = { Text("آلة حاسبة", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Calculate, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                    )
                }
                if (settings.inCallShowScriptButton) {
                    FilterChip(
                        selected = showScript,
                        onClick = { onTogglePanel("script") },
                        label = { Text("نص المكالمة", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                    )
                }
            }
        }
        if (state.callCount >= 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { CallManager.swapCalls() }) {
                    Icon(Icons.Default.SwapCalls, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text("تبديل", color = Color.White)
                }
                if (state.canConference) {
                    OutlinedButton(onClick = { CallManager.mergeConference() }) {
                        Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text("دمج", color = Color.White)
                    }
                }
            }
        }
        Box(
            modifier = Modifier.size(endSz).clip(CircleShape).background(CallMissedRed).clickable(onClick = onEnd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.CallEnd,
                contentDescription = "إنهاء المكالمة",
                tint = Color.White,
                modifier = Modifier.size((settings.inCallEndButtonSizeDp.coerceIn(56, 98) * 0.44f).dp),
            )
        }
        if (isPreview) {
            Text("اضغط زر الإنهاء للخروج من المعاينة", color = Color(0xFFDDC5BE), style = MaterialTheme.typography.bodySmall)
        }
    }
}
