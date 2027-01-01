package com.example.ui.screens.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.CallDirection
import com.example.data.model.SwipeAction
import kotlin.math.roundToInt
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
    interactive: Boolean = false,
    onCardClick: (() -> Unit)? = null,
    onCallClick: (() -> Unit)? = null,
    onAvatarClick: (() -> Unit)? = null,
    onSwipeAction: ((SwipeAction) -> Unit)? = null,
) {
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 64.dp.toPx() }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var isSwiping by remember { mutableStateOf(false) }
    val smoothOffset by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = if (isSwiping) snap() else spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium),
        label = "preview_card_swipe",
    )
    val swipeRightEnabled = interactive && settings.swipeRightAction != SwipeAction.NONE && (settings.swipeRightAction != SwipeAction.CALL || settings.swipeCallBackEnabled)
    val swipeLeftEnabled = interactive && settings.swipeLeftAction != SwipeAction.NONE && (settings.swipeLeftAction != SwipeAction.CALL || settings.swipeCallBackEnabled)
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

    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(cardCorner))) {
        if (smoothOffset > 6f && swipeRightEnabled) {
            Box(
                modifier = Modifier.matchParentSize().background(CallIncomingGreen.copy(alpha = 0.86f)).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(settings.swipeRightAction.labelAr, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        } else if (smoothOffset < -6f && swipeLeftEnabled) {
            Box(
                modifier = Modifier.matchParentSize().background(CallOutgoingBlue.copy(alpha = 0.86f)).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(settings.swipeLeftAction.labelAr, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(smoothOffset.roundToInt(), 0) }
                .then(
                    if (swipeRightEnabled || swipeLeftEnabled) {
                        Modifier.pointerInput(swipeRightEnabled, swipeLeftEnabled, item.id) {
                            detectHorizontalDragGestures(
                                onDragStart = { isSwiping = true },
                                onDragEnd = {
                                    isSwiping = false
                                    if (dragOffsetX > swipeThresholdPx && swipeRightEnabled) onSwipeAction?.invoke(settings.swipeRightAction)
                                    else if (dragOffsetX < -swipeThresholdPx && swipeLeftEnabled) onSwipeAction?.invoke(settings.swipeLeftAction)
                                    dragOffsetX = 0f
                                },
                                onDragCancel = { isSwiping = false; dragOffsetX = 0f },
                                onHorizontalDrag = { change, delta ->
                                    val maxRight = if (swipeRightEnabled) swipeThresholdPx * 1.4f else 0f
                                    val maxLeft = if (swipeLeftEnabled) -swipeThresholdPx * 1.4f else 0f
                                    val next = (dragOffsetX + delta).coerceIn(maxLeft, maxRight)
                                    if (next != dragOffsetX) {
                                        change.consume()
                                        dragOffsetX = next
                                    }
                                },
                            )
                        }
                    } else Modifier,
                )
                .then(if (interactive && onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier),
            shape = RoundedCornerShape(cardCorner),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = rowVert),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (settings.showAvatars) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .then(if (interactive && onAvatarClick != null) Modifier.clickable(onClick = onAvatarClick) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    PreviewContactAvatar(
                        photoUri = item.photoUri,
                        label = (rawName ?: item.number).take(1),
                        size = avatarDp,
                        bgColor = item.avatarColor.copy(alpha = 0.22f),
                        contentColor = item.avatarColor,
                        fontSize = (avatarDp.value * 0.36f).coerceIn(12f, 22f).sp,
                    )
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .then(
                            if (interactive && onCallClick != null) Modifier.clickable(onClick = onCallClick) else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (settings.recentsTapAction == "CALL") {
                        Icon(Icons.Default.Info, contentDescription = "تفاصيل", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        }
    }
}

@Composable
internal fun PreviewCallLogDetailOverlay(
    detail: SampleRecentsItem,
    onDismiss: () -> Unit,
    onCall: () -> Unit,
    onSimulateIncoming: (() -> Unit)? = null,
    onCopy: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PreviewContactAvatar(
                    photoUri = detail.photoUri,
                    label = (detail.name ?: detail.number).take(1),
                    size = 52.dp,
                    bgColor = detail.avatarColor.copy(alpha = 0.22f),
                    contentColor = detail.avatarColor,
                    fontSize = 20.sp,
                )
                Text(detail.name ?: detail.number, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(ArabicPhoneUtils.formatLtr(detail.number), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${detail.dayLabel} • ${detail.exactTime} • ${ArabicPhoneUtils.formatDuration(detail.durationSec)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (detail.note.isNotBlank()) {
                    Text(detail.note, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onCall,
                        shape = RoundedCornerShape(50),
                        color = CallIncomingGreen,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("اتصال", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp), maxLines = 1, textAlign = TextAlign.Center)
                    }
                    if (onCopy != null) {
                        Surface(
                            onClick = onCopy,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("نسخ", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp), maxLines = 1, textAlign = TextAlign.Center)
                        }
                    }
                }
                if (onSimulateIncoming != null) {
                    Surface(
                        onClick = onSimulateIncoming,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("تجربة مكالمة واردة منه", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(vertical = 9.dp), maxLines = 1, textAlign = TextAlign.Center)
                    }
                }
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("إغلاق", fontWeight = FontWeight.SemiBold, fontSize = 11.sp, modifier = Modifier.padding(vertical = 8.dp), maxLines = 1, textAlign = TextAlign.Center)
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
    initialScale: Float = VIVO_DEFAULT_PREVIEW_SLOT_SCALE,
    initialOffsetYDp: Dp = 88.dp,
    listState: LazyListState? = null,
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
        listState = listState,
    ) { scale ->
        VivoV25eInteractivePhone(
            settings = settings,
            initialTab = 1,
            scale = scale,
            interactive = true,
            showLabel = false,
        )
    }
}
