package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.data.model.formatLastNameFirst
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.FavoriteGold
import com.example.util.ArabicPhoneUtils

@Composable
internal fun PreviewCallLogCard(
    item: SampleRecentsItem,
    count: Int,
    settings: AppSettings,
) {
    val cardCorner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
    val rowVert = if (settings.compactDensity) (settings.listRowPaddingDp - 3).coerceAtLeast(5).dp else settings.listRowPaddingDp.coerceIn(6, 22).dp
    val avatarDp = settings.avatarSizeDp.coerceIn(32, 64).dp
    val rawName = item.name?.let { if (settings.recentsLastNameFirst) formatLastNameFirst(it) else it }
    val countSuffix = if (settings.recentsShowCallCount && count > 1) " ($count)" else ""
    val carrierHint = remember(item.number, settings.recentsShowCarrierName) {
        if (settings.recentsShowCarrierName) ArabicPhoneUtils.detectCarrierHint(item.number) else ""
    }
    val (dirIcon, dirTint) = when (item.direction) {
        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived to CallIncomingGreen
        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade to CallOutgoingBlue
        CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed to CallMissedRed
        CallDirection.REJECTED, CallDirection.BLOCKED -> Icons.Default.Block to CallBlockedAmber
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = rowVert),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (settings.showAvatars) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier.size(avatarDp).clip(CircleShape).background(item.avatarColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (rawName ?: item.number).take(1),
                            fontSize = (avatarDp.value * 0.36f).coerceIn(12f, 22f).sp,
                            fontWeight = FontWeight.Bold,
                            color = item.avatarColor,
                        )
                    }
                    if (item.isStarred) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = FavoriteGold,
                            modifier = Modifier.align(Alignment.BottomEnd).size(13.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (item.isPinned) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                    }
                    Text(
                        text = (rawName ?: item.number) + countSuffix,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (settings.recentsLighterNames) FontWeight.Normal else FontWeight.SemiBold,
                        ),
                        color = if (item.direction == CallDirection.MISSED) CallMissedRed else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(dirIcon, contentDescription = null, tint = dirTint, modifier = Modifier.size(14.dp))
                    if (settings.showNumbersInList && item.name != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(item.number, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Text(item.relativeTime, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    if (carrierHint.isNotBlank()) {
                        Text("• $carrierHint", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                    }
                }
                if (settings.recentsShowDuration || (settings.recentsShowSimBadge && item.simSlot in 1..2)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (settings.recentsShowDuration && item.durationSec > 0L) {
                            Text(ArabicPhoneUtils.formatDuration(item.durationSec), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        if (settings.recentsShowSimBadge && item.simSlot in 1..2) {
                            val simColor = simColorFor(if (item.simSlot == 1) settings.sim1ColorHex else settings.sim2ColorHex, item.simSlot)
                            val simIcon = simIconFor(if (item.simSlot == 1) settings.sim1IconName else settings.sim2IconName)
                            Surface(shape = RoundedCornerShape(6.dp), color = simColor.copy(alpha = 0.16f)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(simIcon, contentDescription = null, tint = simColor, modifier = Modifier.size(10.dp))
                                    Text(
                                        text = item.simSlot.toString(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = simColor,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                if (item.note.isNotBlank()) {
                    Text(item.note, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val timeText = if (settings.recentsShowTimeForOlder && item.dayBucket > 0) "${item.dayLabel} ${item.exactTime}" else item.exactTime
                Text(timeText, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                if (settings.recentsTapAction == "CALL") {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                } else {
                    Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
internal fun VivoV25eRecentsFloatingPreviewHost(
    settings: AppSettings,
    visible: Boolean,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    initialScale: Float = VIVO_DEFAULT_IN_APP_SCALE,
    initialOffsetYDp: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    VivoV25eDraggablePreviewHost(
        visible = visible,
        onDismiss = onDismiss,
        onRestore = onRestore,
        modifier = modifier,
        restoreLabel = "معاينة السجل",
        onToggleSystemFloating = null,
        initialScale = initialScale,
        initialOffsetYDp = initialOffsetYDp,
    ) { scale ->
        VivoV25eRecentsPreview(
            settings = settings,
            scale = scale,
            interactive = true,
            showLabel = false,
        )
    }
}
