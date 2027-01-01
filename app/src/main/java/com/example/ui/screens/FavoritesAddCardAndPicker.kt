package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactEntry
import com.example.ui.components.AppCardShape
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LtrPhoneText
import com.example.ui.theme.FavoriteGold
import com.example.util.ArabicPhoneUtils

@Composable
internal fun AddFavoriteCard(
    elderlyMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardWidth = if (elderlyMode) 152.dp else 124.dp
    val minHeight = if (elderlyMode) 196.dp else 174.dp
    val iconBadgeSize = if (elderlyMode) 64.dp else 54.dp

    Card(
        onClick = onClick,
        modifier = modifier
            .width(cardWidth)
            .heightIn(min = minHeight)
            .testTag("add_favorite_card"),
        shape = AppCardShape,
        border = BorderStroke(1.2.dp, FavoriteGold.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            Surface(
                shape = CircleShape,
                color = FavoriteGold.copy(alpha = 0.18f),
                modifier = Modifier.size(iconBadgeSize),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "إضافة إلى المفضلة",
                        tint = FavoriteGold,
                        modifier = Modifier.size(if (elderlyMode) 32.dp else 28.dp),
                    )
                }
            }
            Text(
                text = "إضافة للمفضلة",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "اختر اسماً",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun AddFavoriteContactPickerDialog(
    contacts: List<ContactEntry>,
    onToggleFavorite: (ContactEntry, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val eligibleContacts = remember(contacts) {
        contacts.filter { !it.isVaulted && !it.isArchived }
    }
    val filteredContacts = remember(eligibleContacts, query) {
        val normQuery = ArabicPhoneUtils.normalizeArabicText(query.trim())
        val digitQuery = ArabicPhoneUtils.digitsOnly(query)
        val matched = if (normQuery.isBlank() && digitQuery.isBlank()) {
            eligibleContacts
        } else {
            eligibleContacts.filter { c ->
                val normName = ArabicPhoneUtils.normalizeArabicText(c.displayName)
                val phoneDigits = ArabicPhoneUtils.digitsOnly(c.primaryNumber)
                (normQuery.isNotBlank() && normName.contains(normQuery)) ||
                    (digitQuery.isNotBlank() && phoneDigits.contains(digitQuery))
            }
        }
        matched.sortedWith(compareBy<ContactEntry> { it.isStarred }.thenBy { it.displayName })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "إضافة أسماء إلى المفضلة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث بالاسم أو الرقم...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorite_picker_search"),
                )
                if (filteredContacts.isEmpty()) {
                    Text(
                        text = if (eligibleContacts.isEmpty()) "لا توجد جهات اتصال متاحة بعد" else "لا توجد نتائج مطابقة للبحث",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                    ) {
                        items(filteredContacts, key = { it.id }) { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { onToggleFavorite(contact, !contact.isStarred) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ContactAvatar(
                                    name = contact.displayName,
                                    photoUri = contact.photoUri,
                                    size = 40.dp,
                                    isStarred = contact.isStarred,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    LtrPhoneText(
                                        number = contact.primaryNumber,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleFavorite(contact, !contact.isStarred) },
                                    modifier = Modifier.testTag("favorite_picker_toggle_${contact.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (contact.isStarred) Icons.Default.Star else Icons.Outlined.StarOutline,
                                        contentDescription = if (contact.isStarred) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                                        tint = if (contact.isStarred) FavoriteGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("favorite_picker_done_button"),
            ) {
                Text("تم", fontWeight = FontWeight.Bold)
            }
        },
    )
}
