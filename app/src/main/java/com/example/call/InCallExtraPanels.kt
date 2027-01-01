package com.example.call

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.SimInfo
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.util.ArabicPhoneUtils

private val ExtraPanelBg = Color(0xFF2E1D18)

@Composable
internal fun InCallCompactCallerBar(
    displayTitle: String,
    simSlot: Int,
    settings: AppSettings,
    elapsedSec: Long,
    showTimer: Boolean,
    onClosePanel: () -> Unit,
) {
    val simColor = when (simSlot) {
        1 -> simColorFor(settings.sim1ColorHex, 1)
        2 -> simColorFor(settings.sim2ColorHex, 2)
        else -> Color(0xFFFFC9B9)
    }
    val simLabel = when (simSlot) {
        1 -> settings.sim1Label.ifBlank { "الشريحة 1" }
        2 -> settings.sim2Label.ifBlank { "الشريحة 2" }
        else -> ""
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.28f),
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(SalmonPrimary, SalmonDeep))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ArabicPhoneUtils.initialsOf(displayTitle),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showTimer) {
                        Text(
                            text = ArabicPhoneUtils.formatLtr(ArabicPhoneUtils.formatTimerClock(elapsedSec)),
                            color = Color(0xFFFFC2B0),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                    if (simLabel.isNotBlank()) {
                        Text(
                            text = simLabel,
                            color = simColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            IconButton(
                onClick = onClosePanel,
                modifier = Modifier.testTag("incall_compact_close_panel"),
            ) {
                Icon(Icons.Default.Close, contentDescription = "إغلاق اللوحة", tint = Color.White)
            }
        }
    }
}

@Composable
internal fun InCallAddCallPanel(
    settings: AppSettings,
    sims: List<SimInfo>,
    defaultSimSlot: Int,
    onPlaceCall: (number: String, simSlot: Int) -> Unit,
    onOpenContacts: () -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var selectedSim by remember(defaultSimSlot) {
        mutableIntStateOf(if (defaultSimSlot in 1..2) defaultSimSlot else settings.defaultSim.coerceIn(1, 2))
    }
    val sim1Label = sims.firstOrNull { it.slot == 1 }?.displayName?.ifBlank { settings.sim1Label } ?: settings.sim1Label.ifBlank { "الشريحة 1" }
    val sim2Label = sims.firstOrNull { it.slot == 2 }?.displayName?.ifBlank { settings.sim2Label } ?: settings.sim2Label.ifBlank { "الشريحة 2" }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("incall_add_call_panel"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ExtraPanelBg),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.AddIcCall, contentDescription = null, tint = Color(0xFFFFC9B9), modifier = Modifier.size(18.dp))
                    Text("إضافة مكالمة ثانية", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color(0xFFFFC9B9))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(1 to sim1Label, 2 to sim2Label).forEach { (slot, label) ->
                    val tint = if (slot == 1) simColorFor(settings.sim1ColorHex, 1) else simColorFor(settings.sim2ColorHex, 2)
                    FilterChip(
                        selected = selectedSim == slot,
                        onClick = { selectedSim = slot },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            labelColor = Color.White,
                            selectedContainerColor = tint.copy(alpha = 0.34f),
                            selectedLabelColor = Color.White,
                        ),
                        leadingIcon = {
                            Icon(
                                simIconFor(if (slot == 1) settings.sim1IconName else settings.sim2IconName),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f).testTag("incall_add_sim_$slot"),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (input.isBlank()) "أدخل الرقم للاتصال..." else ArabicPhoneUtils.formatLtr(input),
                        color = if (input.isBlank()) Color(0xFFDDC5BE) else Color.White,
                        fontSize = if (input.isBlank()) 15.sp else 22.sp,
                        fontWeight = if (input.isBlank()) FontWeight.Normal else FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    if (input.isNotEmpty()) {
                        IconButton(onClick = { input = input.dropLast(1) }) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "حذف", tint = Color.White)
                        }
                    }
                }
            }
            val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'), listOf('*', '0', '#'))
            rows.forEach { r ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    r.forEach { d ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { input += d },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(d.toString(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenContacts,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.People, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("الأسماء", color = Color.White, maxLines = 1)
                }
                Button(
                    onClick = { if (input.isNotBlank()) onPlaceCall(input, selectedSim) },
                    enabled = input.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CallIncomingGreen),
                    modifier = Modifier.weight(1.3f).testTag("incall_add_dial_btn"),
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اتصال الآن")
                }
            }
        }
    }
}

@Composable
internal fun InCallSimSwitchPanel(
    currentSimSlot: Int,
    number: String,
    settings: AppSettings,
    sims: List<SimInfo>,
    onRedialWithSim: (targetSimSlot: Int) -> Unit,
    onAddCallWithSim: (targetSimSlot: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val simEntries = remember(sims, settings.sim1Label, settings.sim2Label) {
        val slots = sims.map { it.slot }.filter { it in 1..2 }.distinct().sorted()
        val effectiveSlots = if (slots.size >= 2) slots else listOf(1, 2)
        effectiveSlots.map { slot ->
            val info = sims.firstOrNull { it.slot == slot }
            val fallbackLabel = if (slot == 1) settings.sim1Label.ifBlank { "الشريحة 1" } else settings.sim2Label.ifBlank { "الشريحة 2" }
            Triple(slot, info?.displayName?.ifBlank { fallbackLabel } ?: fallbackLabel, info?.carrierName.orEmpty())
        }
    }
    val canRedial = ArabicPhoneUtils.isDialableAddress(number)

    Card(
        modifier = Modifier.fillMaxWidth().testTag("incall_sim_switch_panel"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ExtraPanelBg),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.SimCard, contentDescription = null, tint = Color(0xFFFFC9B9), modifier = Modifier.size(18.dp))
                    Text("تغيير شريحة SIM", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color(0xFFFFC9B9))
                }
            }
            Text(
                text = "لا يسمح نظام Android بتبديل شريحة مكالمة متصلة دون إعادة الاتصال. اختر الشريحة المطلوبة لإنهاء المكالمة الحالية ومعاودة الاتصال فوراً أو فتح مكالمة إضافية.",
                color = Color(0xFFDDC5BE),
                style = MaterialTheme.typography.bodySmall,
            )
            simEntries.forEach { (slot, label, carrier) ->
                val isCurrent = currentSimSlot == slot
                val tint = if (slot == 1) simColorFor(settings.sim1ColorHex, 1) else simColorFor(settings.sim2ColorHex, 2)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) tint.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                simIconFor(if (slot == 1) settings.sim1IconName else settings.sim2IconName),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (carrier.isNotBlank()) {
                                    Text(carrier, color = Color(0xFFDDC5BE), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (isCurrent) {
                                Surface(shape = RoundedCornerShape(50), color = tint.copy(alpha = 0.35f)) {
                                    Text("الحالية", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                        }
                        if (!isCurrent && canRedial) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onRedialWithSim(slot) },
                                    colors = ButtonDefaults.buttonColors(containerColor = tint),
                                    modifier = Modifier.weight(1.2f).testTag("incall_switch_redial_sim_$slot"),
                                ) {
                                    Text("إنهاء وإعادة الاتصال", maxLines = 1, color = Color.White, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { onAddCallWithSim(slot) },
                                    modifier = Modifier.weight(1f).testTag("incall_switch_second_sim_$slot"),
                                ) {
                                    Text("مكالمة إضافية", maxLines = 1, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InCallConferencePanel(
    participants: List<ConferenceParticipantUi>,
    onSplit: (String) -> Unit,
    onDisconnect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("incall_conference_panel"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ExtraPanelBg),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = Color(0xFFFFC9B9), modifier = Modifier.size(18.dp))
                    Text("إدارة المكالمة الجماعية (${participants.size})", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color(0xFFFFC9B9))
                }
            }
            if (participants.isEmpty()) {
                Text("جارٍ تحديث المشاركين من الشبكة...", color = Color(0xFFDDC5BE), style = MaterialTheme.typography.bodySmall)
            } else {
                participants.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name.ifBlank { p.number }, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (p.name.isNotBlank()) {
                                    Text(ArabicPhoneUtils.formatLtr(p.number), color = Color(0xFFDDC5BE), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (p.canSeparate) {
                                IconButton(onClick = { onSplit(p.id) }) {
                                    Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = "فصل عن المكالمة الجماعية", tint = Color(0xFFFFC9B9))
                                }
                            }
                            IconButton(onClick = { onDisconnect(p.id) }) {
                                Icon(Icons.Default.CallEnd, contentDescription = "إنهاء هذا الطرف", tint = CallMissedRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
