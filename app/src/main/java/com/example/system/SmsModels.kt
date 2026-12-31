package com.example.system

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class SmsThreadSummary(
    val threadId: Long,
    val address: String,
    val lastBody: String,
    val lastDate: Long,
    val messageCount: Int,
    val unreadCount: Int,
    val isOutgoingLast: Boolean,
    val lastSimSlot: Int = 0,
    val isLastFailed: Boolean = false,
)

data class SmsMessageItem(
    val id: Long,
    val address: String,
    val body: String,
    val date: Long,
    val isOutgoing: Boolean,
    val read: Boolean,
    val simSlot: Int = 0,
    val messageType: Int = 0,
) {
    val isFailed: Boolean get() = messageType == TYPE_FAILED
    val isPending: Boolean get() = messageType == TYPE_OUTBOX || messageType == TYPE_QUEUED

    companion object {
        const val TYPE_INBOX = 1
        const val TYPE_SENT = 2
        const val TYPE_OUTBOX = 4
        const val TYPE_FAILED = 5
        const val TYPE_QUEUED = 6
    }
}

object SmsEvents {
    private val _refresh = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val refresh = _refresh.asSharedFlow()
    fun notifyChanged() { _refresh.tryEmit(Unit) }
}
