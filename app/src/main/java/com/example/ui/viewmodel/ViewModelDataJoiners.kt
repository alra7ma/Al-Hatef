package com.example.ui.viewmodel

import com.example.data.local.CallLogFlagEntity
import com.example.data.local.CallNoteEntity
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.util.ArabicPhoneUtils

internal fun buildCallCountsBySuffix(logs: List<CallLogEntry>): Map<String, Int> {
    if (logs.isEmpty()) return emptyMap()
    val map = HashMap<String, Int>(minOf(logs.size, 2048))
    val suffixCache = HashMap<String, String>(512)
    for (log in logs) {
        val key = suffixCache[log.number] ?: ArabicPhoneUtils.digitsOnly(log.number).takeLast(9).also {
            if (suffixCache.size < 4096) suffixCache[log.number] = it
        }
        if (key.length >= 7) {
            map[key] = (map[key] ?: 0) + 1
        }
    }
    return map
}

internal fun enrichCallLogs(
    logs: List<CallLogEntry>,
    contacts: List<ContactEntry>,
    flags: List<CallLogFlagEntity>,
    notes: List<CallNoteEntity>,
    isDecoy: Boolean,
): List<CallLogEntry> {
    if (isDecoy || logs.isEmpty()) return emptyList()
    val contactsBySuffix = HashMap<String, ContactEntry>(contacts.size * 2)
    val shortContacts = ArrayList<ContactEntry>()
    for (c in contacts) {
        val primaryDigits = ArabicPhoneUtils.digitsOnly(c.primaryNumber)
        val primaryKey = primaryDigits.takeLast(9)
        if (primaryKey.length >= 7) {
            contactsBySuffix.putIfAbsent(primaryKey, c)
        } else if (primaryDigits.isNotEmpty()) {
            shortContacts.add(c)
        }
        for (n in c.numbers) {
            val altKey = ArabicPhoneUtils.digitsOnly(n.number).takeLast(9)
            if (altKey.length >= 7) contactsBySuffix.putIfAbsent(altKey, c)
        }
    }
    val flagMap = flags.associateBy { it.callKey }
    val noteMap = HashMap<String, String>(minOf(notes.size, 512))
    for (n in notes) {
        val noteKey = ArabicPhoneUtils.digitsOnly(n.normalizedNumber).takeLast(9)
        if (noteKey.isNotEmpty() && n.note.isNotEmpty()) {
            noteMap.putIfAbsent(noteKey, n.note)
        }
    }
    val suffixCache = HashMap<String, String>(512)
    val shortMatchCache = HashMap<String, ContactEntry?>(64)
    val out = ArrayList<CallLogEntry>(logs.size)
    for (log in logs) {
        val key = suffixCache[log.number] ?: ArabicPhoneUtils.digitsOnly(log.number).takeLast(9).also {
            if (suffixCache.size < 4096) suffixCache[log.number] = it
        }
        val matched = if (key.length >= 7) {
            contactsBySuffix[key]
        } else if (shortContacts.isEmpty() || key.isEmpty()) {
            null
        } else if (shortMatchCache.containsKey(log.number)) {
            shortMatchCache[log.number]
        } else {
            shortContacts.firstOrNull { ArabicPhoneUtils.numbersMatch(it.primaryNumber, log.number) }.also {
                if (shortMatchCache.size < 512) shortMatchCache[log.number] = it
            }
        }
        val flag = if (key.isNotEmpty()) flagMap[key] else (flagMap["id_${log.id}"] ?: flagMap[log.id.toString()])
        val latestNote = if (key.isNotEmpty()) noteMap[key].orEmpty() else ""
        if (matched == null && flag == null && latestNote.isEmpty() &&
            !log.isSaved && !log.isPinned && !log.isStarred && !log.callbackDone && log.note.isEmpty()
        ) {
            out.add(log)
        } else {
            out.add(
                log.copy(
                    cachedName = matched?.displayName ?: log.cachedName,
                    isSaved = matched != null,
                    isPinned = flag?.isPinned == true,
                    isStarred = flag?.isStarred == true,
                    callbackDone = flag?.callbackDone == true,
                    note = latestNote,
                    photoUri = matched?.photoUri,
                )
            )
        }
    }
    return out
}

internal fun contactCallCount(contact: ContactEntry, callCounts: Map<String, Int>): Int {
    if (callCounts.isEmpty()) return 0
    var total = 0
    val seen = HashSet<String>()
    val pKey = ArabicPhoneUtils.digitsOnly(contact.primaryNumber).takeLast(9)
    if (pKey.length >= 7 && seen.add(pKey)) total += callCounts[pKey] ?: 0
    for (n in contact.numbers) {
        val k = ArabicPhoneUtils.digitsOnly(n.number).takeLast(9)
        if (k.length >= 7 && seen.add(k)) total += callCounts[k] ?: 0
    }
    return total
}

data class KeypadMatchItem(
    val contact: ContactEntry,
    val nameHighlightIndices: IntArray = IntArray(0),
    val secondaryText: String = "",
    val secondaryHighlightIndices: IntArray = IntArray(0),
    val numberMatchQuery: String = "",
) {
    override fun equals(other: Any?): Boolean =
        other is KeypadMatchItem &&
            contact == other.contact &&
            secondaryText == other.secondaryText &&
            numberMatchQuery == other.numberMatchQuery &&
            nameHighlightIndices.contentEquals(other.nameHighlightIndices) &&
            secondaryHighlightIndices.contentEquals(other.secondaryHighlightIndices)

    override fun hashCode(): Int {
        var r = contact.hashCode()
        r = 31 * r + nameHighlightIndices.contentHashCode()
        r = 31 * r + secondaryText.hashCode()
        r = 31 * r + secondaryHighlightIndices.contentHashCode()
        r = 31 * r + numberMatchQuery.hashCode()
        return r
    }
}

internal fun matchKeypadContacts(
    query: String,
    contacts: List<ContactEntry>,
    callCounts: Map<String, Int> = emptyMap(),
): List<ContactEntry> = matchKeypadItems(query, contacts, callCounts).map { it.contact }

internal fun matchKeypadItems(
    query: String,
    contacts: List<ContactEntry>,
    callCounts: Map<String, Int> = emptyMap(),
): List<KeypadMatchItem> {
    if (query.isBlank()) return emptyList()
    val cleanQ = ArabicPhoneUtils.convertEasternDigits(query.trim())
    val qDigits = ArabicPhoneUtils.digitsOnly(cleanQ)
    val isDigitQuery = qDigits.isNotEmpty() && cleanQ.all { it in '0'..'9' || it.isWhitespace() || it in "-()." }
    val scored = ArrayList<ScoredKeypadItem>(32)

    for (c in contacts) {
        if (c.isArchived || c.isVaulted) continue
        val numMatched = qDigits.isNotEmpty() && (
            ArabicPhoneUtils.digitsOnly(c.primaryNumber).contains(qDigits) ||
                c.numbers.any { ArabicPhoneUtils.digitsOnly(it.number).contains(qDigits) }
            )
        val hasSecondary = c.organization.isNotBlank() || c.jobTitle.isNotBlank() || c.notes.isNotBlank() ||
            c.email.isNotBlank() || c.address.isNotBlank() || c.customTag.isNotBlank() ||
            c.birthday.isNotBlank() || c.accountName.isNotBlank() || c.dealValue.isNotBlank() ||
            c.numbers.any { it.typeLabel.isNotBlank() }
        val secondaryFields = if (hasSecondary) {
            ArrayList<String>(8).apply {
                if (c.organization.isNotBlank()) add(c.organization)
                if (c.jobTitle.isNotBlank()) add(c.jobTitle)
                if (c.notes.isNotBlank()) add(c.notes)
                if (c.email.isNotBlank()) add(c.email)
                if (c.address.isNotBlank()) add(c.address)
                if (c.customTag.isNotBlank()) add(c.customTag)
                for (n in c.numbers) {
                    if (n.typeLabel.isNotBlank() && !contains(n.typeLabel)) add(n.typeLabel)
                }
                if (c.birthday.isNotBlank()) add(c.birthday)
                if (c.accountName.isNotBlank()) add(c.accountName)
                if (c.dealValue.isNotBlank()) add(c.dealValue)
            }
        } else emptyList()
        val defaultHint = c.organization.ifBlank { c.customTag }

        val t9Match = if (isDigitQuery) {
            com.example.util.TruePhoneT9.matchContactFields(c.displayName, secondaryFields, qDigits)
        } else null
        val textMatched = if (!isDigitQuery && !numMatched) {
            val extra = if (secondaryFields.isNotEmpty()) secondaryFields.joinToString(" ") else ""
            ArabicPhoneUtils.matchesQuery(cleanQ, c.displayName, c.primaryNumber, extra)
        } else false

        if (!numMatched && t9Match?.matched != true && !textMatched) continue

        val calls = contactCallCount(c, callCounts)
        val numStartsWith = numMatched && (
            ArabicPhoneUtils.digitsOnly(c.primaryNumber).startsWith(qDigits) ||
                c.numbers.any { ArabicPhoneUtils.digitsOnly(it.number).startsWith(qDigits) }
            )
        val t9Score = if (t9Match?.matched == true) t9Match.score else 0
        val nameIdx = t9Match?.nameIndices ?: IntArray(0)
        val secIdx = t9Match?.secondaryIndices ?: IntArray(0)
        val isNameContiguous = t9Match?.matched == true && secIdx.isEmpty() && t9Match.isContiguous
        val tier = when {
            numStartsWith -> 6
            isNameContiguous && t9Score >= 1000 -> 5
            isNameContiguous -> 4
            numMatched -> 3
            t9Match?.matched == true && secIdx.isEmpty() -> 2
            t9Match?.matched == true -> 1
            else -> 0
        }
        val matchedSec = t9Match?.matchedSecondary.orEmpty()
        val item = KeypadMatchItem(
            contact = c,
            nameHighlightIndices = nameIdx,
            secondaryText = matchedSec.ifBlank { defaultHint },
            secondaryHighlightIndices = secIdx,
            numberMatchQuery = if (numMatched) qDigits else "",
        )
        scored.add(ScoredKeypadItem(item, tier, calls, c.isStarred, t9Score))
    }

    scored.sortWith(
        compareByDescending<ScoredKeypadItem> { it.tier }
            .thenByDescending { it.calls }
            .thenByDescending { it.starred }
            .thenByDescending { it.score }
    )
    return if (scored.size <= 300) scored.map { it.item } else scored.subList(0, 300).map { it.item }
}

private data class ScoredKeypadItem(
    val item: KeypadMatchItem,
    val tier: Int,
    val calls: Int,
    val starred: Boolean,
    val score: Int,
)
