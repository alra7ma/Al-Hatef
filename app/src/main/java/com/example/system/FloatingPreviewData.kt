package com.example.system

import com.example.data.model.CallLogEntry
import com.example.data.model.ContactEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds live snapshots of the user's real call logs and contacts so floating
 * and in-settings phone previews display authentic data from the device.
 */
object FloatingPreviewData {
    const val MAX_PREVIEW_ITEMS = 100

    private val _callLogs = MutableStateFlow<List<CallLogEntry>>(emptyList())
    val callLogs: StateFlow<List<CallLogEntry>> = _callLogs.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactEntry>>(emptyList())
    val contacts: StateFlow<List<ContactEntry>> = _contacts.asStateFlow()

    fun update(logs: List<CallLogEntry>, contacts: List<ContactEntry>) {
        _callLogs.value = logs.take(MAX_PREVIEW_ITEMS)
        _contacts.value = contacts.filter { !it.isVaulted && !it.isArchived }.take(MAX_PREVIEW_ITEMS)
    }

    fun pickCallerSample(
        logs: List<CallLogEntry>,
        contacts: List<ContactEntry>,
    ): Triple<String, String, String?> {
        val log = logs.firstOrNull { it.number.isNotBlank() }
        if (log != null) {
            return Triple(
                log.cachedName?.takeIf { it.isNotBlank() } ?: log.number,
                log.number,
                log.photoUri,
            )
        }
        val contact = contacts.firstOrNull { it.primaryNumber.isNotBlank() }
        if (contact != null) {
            return Triple(contact.displayName, contact.primaryNumber, contact.photoUri)
        }
        return Triple("مكالمة تجريبية", "01000000000", null)
    }
}
