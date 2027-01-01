package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.system.SmsBodySearchHit
import com.example.system.SmsSearchEngine
import com.example.system.SmsSearchScope
import com.example.ui.components.ContactAvatar
import com.example.ui.components.appFilterChipColors
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.util.ArabicPhoneUtils

@Composable
internal fun SmsSearchControlsStrip(
    query: String,
    activeScope: SmsSearchScope,
    isScanning: Boolean,
    threadCount: Int,
    messageHitCount: Int,
    totalScanned: Int,
    history: List<String>,
    onSelectScope: (SmsSearchScope) -> Unit,
    onPickHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    val searchActive = query.isNotBlank() || activeScope != SmsSearchScope.ALL
    val chipColors = appFilterChipColors()

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Smart search scope chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(SmsSearchScope.entries, key = { it.name }) { scope ->
                val leadIcon = when (scope) {
                    SmsSearchScope.UNREAD -> Icons.Default.MarkEmailUnread
                    SmsSearchScope.STARRED -> Icons.Default.Star
                    SmsSearchScope.OTP_CODES -> Icons.Default.Password
                    SmsSearchScope.LINKS -> Icons.Default.Link
                    else -> null
                }
                FilterChip(
                    selected = activeScope == scope,
                    onClick = { onSelectScope(scope) },
                    leadingIcon = leadIcon?.let { ic ->
                        { Icon(ic, contentDescription = null, modifier = Modifier.size(15.dp)) }
                    },
                    label = {
                        Text(
                            scope.labelAr,
                            fontWeight = if (activeScope == scope) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = chipColors,
                    modifier = Modifier.testTag("sms_search_scope_${scope.name.lowercase()}"),
                )
            }
        }

        // Recent search history pills when query is blank
        AnimatedVisibility(visible = query.isBlank() && history.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "عمليات البحث الأخيرة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    TextButton(onClick = onClearHistory, modifier = Modifier.testTag("sms_clear_search_history")) {
                        Text("مسح", style = MaterialTheme.typography.labelSmall)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(history, key = { "hist_$it" }) { term ->
                        FilterChip(
                            selected = false,
                            onClick = { onPickHistory(term) },
                            label = { Text(term, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onRemoveHistory(term) },
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "حذف $term",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = chipColors,
                        )
                    }
                }
            }
        }

        // Thin live scan indicator
        AnimatedVisibility(visible = isScanning) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            )
        }

        // Live telemetry summary row when search is active
        AnimatedVisibility(visible = searchActive && !isScanning) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val summary = buildString {
                    append("$threadCount محادثة")
                    if (messageHitCount > 0) append(" • $messageHitCount رسالة مطابقة")
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (totalScanned > 0) {
                    Text(
                        text = "فحص $totalScanned رسالة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SmsMessageHitCard(
    hit: SmsBodySearchHit,
    contact: ContactEntry?,
    query: String,
    settings: AppSettings,
    showAvatars: Boolean,
    avatarDp: Dp,
    cardCorner: Dp,
    onOpenThread: (String) -> Unit,
) {
    val title = contact?.displayName ?: ArabicPhoneUtils.formatLtr(hit.address)
    val highlighted = SmsSearchEngine.buildHighlightedSnippet(
        text = hit.body,
        rawQuery = query,
        highlightBg = MaterialTheme.colorScheme.primaryContainer,
        highlightFg = MaterialTheme.colorScheme.primary,
        maxChars = 150,
    )
    Surface(
        onClick = { onOpenThread(hit.address) },
        shape = RoundedCornerShape(cardCorner),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("sms_hit_card_${hit.messageId}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showAvatars) {
                ContactAvatar(title, contact?.photoUri, size = (avatarDp - 6.dp).coerceAtLeast(32.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = ArabicPhoneUtils.formatRelativeTime(hit.date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = highlighted,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (settings.sms.showSimBadges && hit.simSlot in 1..2) {
                        val c = simColorFor(
                            if (hit.simSlot == 1) settings.sim1ColorHex else settings.sim2ColorHex,
                            hit.simSlot,
                        )
                        val ic = simIconFor(if (hit.simSlot == 1) settings.sim1IconName else settings.sim2IconName)
                        Icon(ic, contentDescription = "SIM ${hit.simSlot}", tint = c, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}
