package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.data.model.SwipeAction
import com.example.ui.components.AppCardShape
import com.example.ui.components.ContactAvatar
import com.example.ui.components.ContactNumberAction
import com.example.ui.components.CopyableText
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.PhoneNumberPickerSheet
import com.example.ui.components.appCardBorder
import com.example.ui.components.hasMultipleNumbers
import com.example.ui.components.tagColorFor

internal fun extraNumbersLabel(totalNumbers: Int): String? {
    val extra = totalNumbers - 1
    return when {
        extra <= 0 -> null
        extra == 1 -> "وغيره"
        else -> "وغيره ($extra)"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContactListRow(
    contact: ContactEntry,
    settings: AppSettings,
    onOpenContact: (ContactEntry) -> Unit,
    onCall: (String, Int) -> Unit,
    onSwipeAction: (ContactEntry, SwipeAction) -> Unit = { _, _ -> },
) {
    val cardCorner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
    val rowVert = if (settings.compactDensity) (settings.listRowPaddingDp - 3).coerceAtLeast(5).dp
    else settings.listRowPaddingDp.coerceIn(6, 22).dp
    val avatarDp = settings.avatarSizeDp.coerceIn(32, 64).dp
    val extraLabel = extraNumbersLabel(contact.numbers.size)
    var showNumberPicker by remember { mutableStateOf(false) }

    val triggerCall = {
        if (hasMultipleNumbers(contact)) showNumberPicker = true
        else onCall(contact.primaryNumber, contact.preferredSim)
    }

    val dismissState = rememberSwipeToDismissBoxState()
    val latestOnSwipe by rememberUpdatedState(onSwipeAction)
    val latestSettings by rememberUpdatedState(settings)
    val latestContact by rememberUpdatedState(contact)
    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                if (latestSettings.contactsSwipeRightAction != SwipeAction.NONE) {
                    latestOnSwipe(latestContact, latestSettings.contactsSwipeRightAction)
                }
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.EndToStart -> {
                if (latestSettings.contactsSwipeLeftAction != SwipeAction.NONE) {
                    latestOnSwipe(latestContact, latestSettings.contactsSwipeLeftAction)
                }
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    val canSwipe = contact.primaryNumber.isNotBlank()
    val allowStart = canSwipe && settings.contactsSwipeRightAction != SwipeAction.NONE
    val allowEnd = canSwipe && settings.contactsSwipeLeftAction != SwipeAction.NONE

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = allowStart,
        enableDismissFromEndToStart = allowEnd,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val action = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> settings.contactsSwipeRightAction
                SwipeToDismissBoxValue.EndToStart -> settings.contactsSwipeLeftAction
                SwipeToDismissBoxValue.Settled -> SwipeAction.NONE
            }
            val bgColor by animateColorAsState(
                targetValue = swipeActionColor(action),
                label = "contact_swipe_bg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cardCorner))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                if (dir != SwipeToDismissBoxValue.Settled && action != SwipeAction.NONE) {
                    Text(action.labelAr, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        content = {
            Card(
                onClick = {
                    if (settings.contactsTapAction == "CALL") triggerCall()
                    else onOpenContact(contact)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(cardCorner),
                border = appCardBorder(alpha = 0.35f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 0.dp, top = rowVert, bottom = rowVert),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (settings.showAvatars) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onOpenContact(contact) }
                                .semantics { contentDescription = "تفاصيل ${contact.displayName}" }
                                .testTag("contact_avatar_details"),
                            contentAlignment = Alignment.Center,
                        ) {
                            ContactAvatar(
                                contact.displayName,
                                contact.photoUri,
                                size = avatarDp,
                                isStarred = contact.isStarred,
                                tag = contact.customTag,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CopyableText(
                                contact.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (contact.customTag.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = tagColorFor(contact.customTag).copy(alpha = 0.16f),
                                ) {
                                    CopyableText(
                                        contact.customTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tagColorFor(contact.customTag),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        if (settings.contactsShowNumber && settings.showNumbersInList) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LtrPhoneText(
                                    contact.primaryNumber,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (extraLabel != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.testTag("contact_extra_numbers_badge"),
                                    ) {
                                        Text(
                                            text = extraLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (contact.organization.isNotBlank() || contact.jobTitle.isNotBlank()) {
                            CopyableText(
                                listOf(contact.jobTitle, contact.organization).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    if (settings.contactsTapAction == "CALL") {
                        IconButton(onClick = { onOpenContact(contact) }) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = "تفاصيل جهة الاتصال",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        IconButton(onClick = triggerCall) {
                            Icon(
                                Icons.Default.Call,
                                contentDescription = if (extraLabel != null) "اختيار رقم للاتصال" else "اتصال",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        },
    )

    if (showNumberPicker) {
        PhoneNumberPickerSheet(
            contact = contact,
            action = ContactNumberAction.CALL,
            onPickNumber = { number -> onCall(number, contact.preferredSim) },
            onDismiss = { showNumberPicker = false },
        )
    }
}

@Composable
internal fun ContactGridCard(
    contact: ContactEntry,
    settings: AppSettings,
    onCardClick: () -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
) {
    Card(
        onClick = onCardClick,
        shape = AppCardShape,
        border = appCardBorder(alpha = 0.45f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onOpenContact(contact) }
                    .semantics { contentDescription = "تفاصيل ${contact.displayName}" }
                    .testTag("contact_avatar_details"),
                contentAlignment = Alignment.Center,
            ) {
                ContactAvatar(
                    contact.displayName,
                    contact.photoUri,
                    size = 62.dp,
                    isStarred = contact.isStarred,
                    tag = contact.customTag,
                )
            }
            CopyableText(contact.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (settings.contactsShowNumber) {
                val extraLabel = extraNumbersLabel(contact.numbers.size)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LtrPhoneText(contact.primaryNumber, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f, fill = false))
                    if (extraLabel != null) {
                        Text(
                            text = extraLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
