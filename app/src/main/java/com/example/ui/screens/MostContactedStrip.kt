package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.ui.components.ContactAvatar
import com.example.ui.components.CopyableText
import com.example.ui.components.LtrPhoneText
import com.example.ui.components.appCardBorder
import com.example.util.ArabicPhoneUtils

@Composable
internal fun MostContactedStrip(
    topContacts: List<Pair<String, Pair<Int, Long>>>,
    contacts: List<ContactEntry>,
    callLogs: List<CallLogEntry>,
    defaultSim: Int,
    onCall: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (topContacts.isEmpty()) return
    val visible = remember(topContacts) { topContacts.take(6) }
    val contactsByName = remember(contacts) { contacts.associateBy { it.displayName } }
    val contactsBySuffix = remember(contacts) {
        val m = HashMap<String, ContactEntry>(contacts.size * 2)
        for (c in contacts) {
            val k = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
            if (k.length >= 7) m.putIfAbsent(k, c)
        }
        m
    }
    val topNumbersByLabel = remember(visible, callLogs) {
        val needed = visible.mapTo(HashSet()) { it.first }
        val out = HashMap<String, String>(needed.size)
        if (needed.isNotEmpty()) {
            for (log in callLogs) {
                val n = log.cachedName
                if (n != null && n in needed && n !in out) {
                    out[n] = log.number
                    if (out.size == needed.size) break
                }
            }
        }
        out
    }

    Column(
        modifier = modifier.fillMaxWidth().testTag("recents_most_contacted"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "الأكثر تواصلاً",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            itemsIndexed(visible, key = { idx, item -> "top_${idx}_${item.first}" }) { _, (label, pair) ->
                val matchedContact = contactsByName[label] ?: topNumbersByLabel[label]?.let { num ->
                    val k = ArabicPhoneUtils.digitsOnly(num).takeLast(9)
                    if (k.length >= 7) contactsBySuffix[k] else null
                }
                val fallbackPhone = remember(label) { ArabicPhoneUtils.looksLikePhoneNumber(label) ?: label }
                val resolvedNumber = matchedContact?.primaryNumber ?: topNumbersByLabel[label] ?: fallbackPhone
                val resolvedSim = matchedContact?.preferredSim ?: defaultSim
                val looksLikePhone = remember(label) { ArabicPhoneUtils.looksLikePhoneNumber(label) != null }
                Card(
                    onClick = { onCall(resolvedNumber, resolvedSim) },
                    shape = RoundedCornerShape(16.dp),
                    border = appCardBorder(alpha = 0.35f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.width(156.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ContactAvatar(label, matchedContact?.photoUri, size = 34.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            if (looksLikePhone) {
                                LtrPhoneText(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            } else {
                                CopyableText(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                "${pair.first} مكالمة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
