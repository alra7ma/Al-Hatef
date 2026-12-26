package com.example.ui.viewmodel

import com.example.data.local.CallLogFlagEntity
import com.example.data.local.CallNoteEntity
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import com.example.util.ArabicPhoneUtils

internal fun enrichCallLogs(
    logs: List<CallLogEntry>,
    contacts: List<ContactEntry>,
    flags: List<CallLogFlagEntity>,
    notes: List<CallNoteEntity>,
    isDecoy: Boolean,
): List<CallLogEntry> {
    if (isDecoy) return emptyList()
    val contactsBySuffix = HashMap<String, ContactEntry>(contacts.size * 2)
    for (c in contacts) {
        val primaryKey = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
        if (primaryKey.length >= 7) contactsBySuffix.putIfAbsent(primaryKey, c)
        for (n in c.numbers) {
            val altKey = ArabicPhoneUtils.digitsOnly(n.number).takeLast(9)
            if (altKey.length >= 7) contactsBySuffix.putIfAbsent(altKey, c)
        }
    }
    val flagMap = flags.associateBy { it.callKey }
    val noteMap = notes.groupBy { ArabicPhoneUtils.digitsOnly(it.normalizedNumber).takeLast(9) }
    return logs.map { log ->
        val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
        val matched = if (key.length >= 7) {
            contactsBySuffix[key]
        } else {
            contacts.firstOrNull { ArabicPhoneUtils.numbersMatch(it.primaryNumber, log.number) }
        }
        val flag = flagMap[key] ?: flagMap[log.id.toString()]
        val latestNote = noteMap[key]?.firstOrNull()?.note.orEmpty()
        log.copy(
            cachedName = matched?.displayName ?: log.cachedName,
            isSaved = matched != null,
            isPinned = flag?.isPinned == true,
            isStarred = flag?.isStarred == true,
            callbackDone = flag?.callbackDone == true,
            note = latestNote,
        )
    }
}

internal fun matchKeypadContacts(
    query: String,
    contacts: List<ContactEntry>,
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
            val numDigits = ArabicPhoneUtils.digitsOnly(c.primaryNumber)
            val normName = ArabicPhoneUtils.normalizeArabicText(c.displayName)
            val wordInitialsT9 = normName.split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .mapNotNull { ArabicPhoneUtils.charToT9Digit(it.first()) }
                .joinToString("")
            val score = when {
                qDigits.isNotEmpty() && numDigits.startsWith(qDigits) -> 100
                qDigits.isNotEmpty() && ArabicPhoneUtils.toT9(c.displayName).startsWith(qDigits) -> 92
                qDigits.length in 2..6 && wordInitialsT9.startsWith(qDigits) -> 88
                qDigits.isNotEmpty() && ArabicPhoneUtils.toT9(c.displayName).contains(qDigits) -> 80
                qDigits.isNotEmpty() && numDigits.contains(qDigits) -> 70
                else -> 50
            } + (if (c.isStarred) 15 else 0) + (if (c.preferredSim in 1..2) 3 else 0)
            c to score
        }
        .sortedByDescending { it.second }
        .take(6)
        .map { it.first }
        .toList()
}
