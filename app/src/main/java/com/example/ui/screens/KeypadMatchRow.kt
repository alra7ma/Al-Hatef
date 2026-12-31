package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.components.ContactAvatar
import com.example.ui.components.WhatsAppBrandIcon
import com.example.ui.components.appCardBorder
import com.example.ui.viewmodel.KeypadMatchItem
import com.example.util.ArabicPhoneUtils

internal fun buildHighlightedText(
    text: String,
    indices: IntArray,
    highlightColor: Color,
): AnnotatedString {
    if (text.isEmpty() || indices.isEmpty()) return AnnotatedString(text)
    val style = SpanStyle(color = highlightColor, fontWeight = FontWeight.ExtraBold)
    return buildAnnotatedString {
        append(text)
        var runStart = -1
        var runEnd = -1
        for (rawIdx in indices) {
            if (rawIdx !in text.indices) continue
            if (runStart < 0) {
                runStart = rawIdx
                runEnd = rawIdx + 1
            } else if (rawIdx == runEnd) {
                runEnd++
            } else if (rawIdx > runEnd) {
                addStyle(style, runStart, runEnd)
                runStart = rawIdx
                runEnd = rawIdx + 1
            }
        }
        if (runStart >= 0) addStyle(style, runStart, runEnd)
    }
}

internal fun buildHighlightedNumber(
    number: String,
    queryDigits: String,
    highlightColor: Color,
): AnnotatedString {
    if (number.isEmpty() || queryDigits.isEmpty()) return AnnotatedString(number)
    val digitPositions = ArrayList<Int>(number.length)
    val onlyDigits = StringBuilder(number.length)
    for (i in number.indices) {
        val ch = number[i]
        val mapped = when (ch) {
            in '٠'..'٩' -> ('0' + (ch - '٠'))
            in '۰'..'۹' -> ('0' + (ch - '۰'))
            else -> ch
        }
        if (mapped in '0'..'9') {
            digitPositions.add(i)
            onlyDigits.append(mapped)
        }
    }
    val startDigit = onlyDigits.indexOf(queryDigits)
    if (startDigit < 0) return AnnotatedString(number)
    val matchedIndices = IntArray(queryDigits.length) { digitPositions[startDigit + it] }
    return buildHighlightedText(number, matchedIndices, highlightColor)
}

internal fun snippetAroundMatch(
    text: String,
    indices: IntArray,
    maxLen: Int = 52,
): Pair<String, IntArray> {
    if (text.length <= maxLen || indices.isEmpty()) return text to indices
    val first = indices.first().coerceIn(0, text.lastIndex)
    var start = (first - 14).coerceAtLeast(0)
    if (start > 0) {
        val prevSpace = text.lastIndexOf(' ', start)
        if (prevSpace in (start - 10) until start) start = prevSpace + 1
    }
    var end = (start + maxLen).coerceAtMost(text.length)
    if (end < text.length) {
        val nextSpace = text.indexOf(' ', end)
        if (nextSpace in end..(end + 8)) end = nextSpace
    }
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < text.length) "…" else ""
    val slice = prefix + text.substring(start, end) + suffix
    val shift = prefix.length - start
    val shifted = IntArray(indices.size)
    var outCount = 0
    for (idx in indices) {
        if (idx in start until end) shifted[outCount++] = idx + shift
    }
    return slice to if (outCount == shifted.size) shifted else shifted.copyOf(outCount)
}

@Composable
internal fun KeypadMatchRow(
    item: KeypadMatchItem,
    onClick: () -> Unit,
    onWhatsApp: () -> Unit,
    onCall: () -> Unit,
) {
    val contact = item.contact
    val highlightColor = MaterialTheme.colorScheme.primary
    val nameText = remember(contact.displayName, item.nameHighlightIndices, highlightColor) {
        buildHighlightedText(contact.displayName, item.nameHighlightIndices, highlightColor)
    }
    val numberText = remember(contact.primaryNumber, item.numberMatchQuery, highlightColor) {
        val formatted = ArabicPhoneUtils.formatLtr(contact.primaryNumber)
        buildHighlightedNumber(formatted, item.numberMatchQuery, highlightColor)
    }
    val secondaryPair = remember(item.secondaryText, item.secondaryHighlightIndices, highlightColor) {
        if (item.secondaryText.isBlank()) {
            null
        } else {
            val (snippet, shiftedIdx) = snippetAroundMatch(item.secondaryText, item.secondaryHighlightIndices)
            buildHighlightedText(snippet, shiftedIdx, highlightColor)
        }
    }
    val hasSecondaryHighlights = item.secondaryHighlightIndices.isNotEmpty()

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = appCardBorder(alpha = 0.35f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 0.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ContactAvatar(
                contact.displayName,
                contact.photoUri,
                size = 40.dp,
                isStarred = contact.isStarred,
                tag = contact.customTag,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nameText,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = numberText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!hasSecondaryHighlights && secondaryPair != null) {
                        Text(
                            text = "• ${item.secondaryText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (hasSecondaryHighlights && secondaryPair != null) {
                    Text(
                        text = secondaryPair,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((-14).dp),
            ) {
                IconButton(onClick = onWhatsApp) {
                    WhatsAppBrandIcon(size = 21.dp)
                }
                IconButton(onClick = onCall) {
                    Icon(
                        Icons.Default.Call,
                        contentDescription = "اتصال",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}
