package com.example.data.prefs

import android.content.Context
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

const val SMS_QUICK_SLOTS_COUNT = 6

data class SmsQuickSlot(
    val index: Int,
    val name: String = "",
    val phone: String = "",
    val photoUri: String = "",
) {
    val isEmpty: Boolean get() = name.isBlank() && phone.isBlank()
}

data class SmsExtrasState(
    val starredMessageIds: Set<Long> = emptySet(),
    val pinnedThreadKeys: List<String> = emptyList(),
    val archivedThreadKeys: Set<String> = emptySet(),
    val unreadOverrideKeys: Set<String> = emptySet(),
    val quickSlots: List<SmsQuickSlot> = defaultEmptyQuickSlots(),
)

data class StarredDeletePlan(
    val containsStarred: Boolean,
    val starredCount: Int,
    val nonStarredIds: List<Long>,
)

fun defaultEmptyQuickSlots(): List<SmsQuickSlot> =
    List(SMS_QUICK_SLOTS_COUNT) { SmsQuickSlot(index = it) }

fun smsThreadKey(address: String): String =
    ArabicPhoneUtils.digitsOnly(address).takeLast(9).ifBlank { address.trim() }

fun planStarredDeletion(selectedIds: Collection<Long>, starredIds: Set<Long>): StarredDeletePlan {
    val distinct = selectedIds.distinct()
    val nonStarred = distinct.filterNot { it in starredIds }
    val starredCount = distinct.size - nonStarred.size
    return StarredDeletePlan(
        containsStarred = starredCount > 0,
        starredCount = starredCount,
        nonStarredIds = nonStarred,
    )
}

internal fun encodeQuickSlotsJson(slots: List<SmsQuickSlot>): String {
    val arr = JSONArray()
    slots.take(SMS_QUICK_SLOTS_COUNT).forEachIndexed { idx, slot ->
        arr.put(
            JSONObject().apply {
                put("i", idx)
                put("n", slot.name)
                put("p", slot.phone)
                put("u", slot.photoUri)
            },
        )
    }
    return arr.toString()
}

internal fun decodeQuickSlotsJson(raw: String?): List<SmsQuickSlot> {
    if (raw.isNullOrBlank()) return defaultEmptyQuickSlots()
    val base = MutableList(SMS_QUICK_SLOTS_COUNT) { SmsQuickSlot(index = it) }
    runCatching {
        val arr = JSONArray(raw)
        for (idx in 0 until minOf(arr.length(), SMS_QUICK_SLOTS_COUNT)) {
            val obj = arr.optJSONObject(idx) ?: continue
            val slotIdx = obj.optInt("i", idx).coerceIn(0, SMS_QUICK_SLOTS_COUNT - 1)
            base[slotIdx] = SmsQuickSlot(
                index = slotIdx,
                name = obj.optString("n", ""),
                phone = obj.optString("p", ""),
                photoUri = obj.optString("u", ""),
            )
        }
    }
    return base
}

class SmsExtrasStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadFromPrefs())
    val state: StateFlow<SmsExtrasState> = _state.asStateFlow()

    private fun loadFromPrefs(): SmsExtrasState {
        val starred = prefs.getStringSet(KEY_STARRED, emptySet())
            .orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()
        val pinned = prefs.getString(KEY_PINNED, "")
            .orEmpty()
            .split('\n')
            .filter { it.isNotBlank() }
        val archived = prefs.getStringSet(KEY_ARCHIVED, emptySet())
            .orEmpty()
            .toSet()
        val unread = prefs.getStringSet(KEY_UNREAD, emptySet())
            .orEmpty()
            .toSet()
        val slots = decodeQuickSlotsJson(prefs.getString(KEY_SLOTS, null))
        return SmsExtrasState(
            starredMessageIds = starred,
            pinnedThreadKeys = pinned,
            archivedThreadKeys = archived,
            unreadOverrideKeys = unread,
            quickSlots = slots,
        )
    }

    private fun commit(next: SmsExtrasState) {
        _state.value = next
        prefs.edit()
            .putStringSet(KEY_STARRED, next.starredMessageIds.map { it.toString() }.toSet())
            .putString(KEY_PINNED, next.pinnedThreadKeys.joinToString("\n"))
            .putStringSet(KEY_ARCHIVED, next.archivedThreadKeys)
            .putStringSet(KEY_UNREAD, next.unreadOverrideKeys)
            .putString(KEY_SLOTS, encodeQuickSlotsJson(next.quickSlots))
            .apply()
    }

    fun toggleStar(messageId: Long): Boolean {
        val cur = _state.value
        val nextSet = cur.starredMessageIds.toMutableSet()
        val nowStarred = if (nextSet.contains(messageId)) {
            nextSet.remove(messageId)
            false
        } else {
            nextSet.add(messageId)
            true
        }
        commit(cur.copy(starredMessageIds = nextSet))
        return nowStarred
    }

    fun setStarredForAll(messageIds: Collection<Long>, starred: Boolean) {
        if (messageIds.isEmpty()) return
        val cur = _state.value
        val nextSet = cur.starredMessageIds.toMutableSet()
        if (starred) nextSet.addAll(messageIds) else nextSet.removeAll(messageIds.toSet())
        commit(cur.copy(starredMessageIds = nextSet))
    }

    fun removeStarredIds(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        val cur = _state.value
        val nextSet = cur.starredMessageIds - ids.toSet()
        if (nextSet.size != cur.starredMessageIds.size) {
            commit(cur.copy(starredMessageIds = nextSet))
        }
    }

    fun togglePinThread(address: String): Boolean {
        val key = smsThreadKey(address)
        if (key.isBlank()) return false
        val cur = _state.value
        val next = cur.pinnedThreadKeys.toMutableList()
        val pinned = if (key in next) {
            next.remove(key)
            false
        } else {
            next.add(0, key)
            true
        }
        commit(cur.copy(pinnedThreadKeys = next))
        return pinned
    }

    fun pinThreads(addresses: Collection<String>, pin: Boolean) {
        val keys = addresses.map(::smsThreadKey).filter { it.isNotBlank() }.distinct()
        if (keys.isEmpty()) return
        val cur = _state.value
        val next = cur.pinnedThreadKeys.toMutableList()
        if (pin) {
            for (k in keys.asReversed()) {
                next.remove(k)
                next.add(0, k)
            }
        } else {
            next.removeAll(keys.toSet())
        }
        commit(cur.copy(pinnedThreadKeys = next))
    }

    fun toggleArchiveThread(address: String): Boolean {
        val key = smsThreadKey(address)
        if (key.isBlank()) return false
        val cur = _state.value
        val next = cur.archivedThreadKeys.toMutableSet()
        val archived = if (next.contains(key)) {
            next.remove(key)
            false
        } else {
            next.add(key)
            true
        }
        commit(cur.copy(archivedThreadKeys = next))
        return archived
    }

    fun archiveThreads(addresses: Collection<String>, archive: Boolean) {
        val keys = addresses.map(::smsThreadKey).filter { it.isNotBlank() }.toSet()
        if (keys.isEmpty()) return
        val cur = _state.value
        val next = if (archive) cur.archivedThreadKeys + keys else cur.archivedThreadKeys - keys
        commit(cur.copy(archivedThreadKeys = next))
    }

    fun setUnreadOverride(address: String, unread: Boolean) {
        val key = smsThreadKey(address)
        if (key.isBlank()) return
        val cur = _state.value
        val next = if (unread) cur.unreadOverrideKeys + key else cur.unreadOverrideKeys - key
        if (next != cur.unreadOverrideKeys) {
            commit(cur.copy(unreadOverrideKeys = next))
        }
    }

    fun saveQuickSlot(index: Int, name: String, phone: String, photoUri: String) {
        if (index !in 0 until SMS_QUICK_SLOTS_COUNT) return
        val cur = _state.value
        val next = cur.quickSlots.toMutableList()
        next[index] = SmsQuickSlot(index = index, name = name.trim(), phone = phone.trim(), photoUri = photoUri.trim())
        commit(cur.copy(quickSlots = next))
    }

    fun swapQuickSlots(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in 0 until SMS_QUICK_SLOTS_COUNT || toIndex !in 0 until SMS_QUICK_SLOTS_COUNT || fromIndex == toIndex) return
        val cur = _state.value
        val next = cur.quickSlots.toMutableList()
        val a = next[fromIndex]
        val b = next[toIndex]
        next[fromIndex] = b.copy(index = fromIndex)
        next[toIndex] = a.copy(index = toIndex)
        commit(cur.copy(quickSlots = next))
    }

    fun clearQuickSlot(index: Int) {
        saveQuickSlot(index, "", "", "")
    }

    fun clearAllQuickSlots() {
        val cur = _state.value
        commit(cur.copy(quickSlots = defaultEmptyQuickSlots()))
    }

    fun unpinAllThreads() {
        val cur = _state.value
        if (cur.pinnedThreadKeys.isNotEmpty()) {
            commit(cur.copy(pinnedThreadKeys = emptyList()))
        }
    }

    companion object {
        private const val PREFS_NAME = "alhatef_sms_extras"
        private const val KEY_STARRED = "starred_msg_ids"
        private const val KEY_PINNED = "pinned_thread_keys"
        private const val KEY_ARCHIVED = "archived_thread_keys"
        private const val KEY_UNREAD = "unread_override_keys"
        private const val KEY_SLOTS = "quick_recipient_slots_json"
    }
}
