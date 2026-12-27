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
    val noteMap = notes.groupBy { ArabicPhoneUtils.digitsOnly(it.normalizedNumber).takeLast(9) }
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
        val flag = flagMap[key] ?: flagMap[log.id.toString()]
        val latestNote = noteMap[key]?.firstOrNull()?.note.orEmpty()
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

internal fun matchKeypadContacts(
    query: String,
    contacts: List<ContactEntry>,
    callCounts: Map<String, Int> = emptyMap(),
): List<ContactEntry> {
    if (query.isBlank()) return emptyList()
    val cleanQ = ArabicPhoneUtils.convertEasternDigits(query.trim())
    val qDigits = ArabicPhoneUtils.digitsOnly(cleanQ)
    return contacts.asSequence()
        .filter { c ->
            !c.isArchived && !c.isVaulted &&
                ArabicPhoneUtils.matchesQuery(query, c.displayName, c.primaryNumber, "${c.notes} ${c.organization} ${c.jobTitle} ${c.customTag}")
        }
        .map { c ->
            val calls = contactCallCount(c, callCounts)
            val numDigits = ArabicPhoneUtils.digitsOnly(c.primaryNumber)
            val normName = ArabicPhoneUtils.normalizeArabicText(c.displayName)
            val wordInitialsT9 = normName.split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .mapNotNull { ArabicPhoneUtils.charToT9Digit(it.first()) }
                .joinToString("")
            val relevance = when {
                qDigits.isNotEmpty() && numDigits.startsWith(qDigits) -> 100
                qDigits.isNotEmpty() && ArabicPhoneUtils.toT9(c.displayName).startsWith(qDigits) -> 92
                qDigits.length in 2..6 && wordInitialsT9.startsWith(qDigits) -> 88
                qDigits.isNotEmpty() && ArabicPhoneUtils.toT9(c.displayName).contains(qDigits) -> 80
                qDigits.isNotEmpty() && numDigits.contains(qDigits) -> 70
                else -> 50
            } + (if (c.isStarred) 15 else 0) + (if (c.preferredSim in 1..2) 3 else 0)
            Triple(c, calls, relevance)
        }
        // Rank primarily by call count in call log descending, then by match relevance!
        .sortedWith(compareByDescending<Triple<ContactEntry, Int, Int>> { it.second }.thenByDescending { it.third })
        .take(10)
        .map { it.first }
        .toList()
}
