package com.example.call

import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

data class ActiveCallUiState(
    val hasCall: Boolean = false,
    val number: String = "",
    val callerName: String = "",
    val callState: Int = Call.STATE_NEW,
    val isIncoming: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false,
    val isHeld: Boolean = false,
    val isBluetooth: Boolean = false,
    val connectedAtMillis: Long = 0L,
    val callCount: Int = 0,
    val secondaryNumber: String = "",
    val canConference: Boolean = false,
    val endedSummaryNumber: String? = null,
    val endedDurationSec: Long = 0L,
)

object CallManager {
    private val _state = MutableStateFlow(ActiveCallUiState())
    val state: StateFlow<ActiveCallUiState> = _state.asStateFlow()

    private var serviceRef: WeakReference<InCallService>? = null
    private val service: InCallService? get() = serviceRef?.get()
    private val calls = mutableListOf<Call>()

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            syncState(endedCall = if (state == Call.STATE_DISCONNECTED) call else null)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            syncState()
        }
    }

    fun attachService(inCallService: InCallService?) {
        serviceRef = inCallService?.let { WeakReference(it) }
    }

    fun onCallAdded(call: Call) {
        if (!calls.contains(call)) {
            calls.add(call)
            call.registerCallback(callback)
        }
        syncState()
    }

    fun onCallRemoved(call: Call) {
        val dur = if (call.details.connectTimeMillis > 0) {
            ((System.currentTimeMillis() - call.details.connectTimeMillis) / 1000L).coerceAtLeast(0L)
        } else 0L
        val num = call.details.handle?.schemeSpecificPart.orEmpty()
        call.unregisterCallback(callback)
        calls.remove(call)
        syncState(endedCall = call, fallbackNum = num, fallbackDur = dur)
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        _state.value = _state.value.copy(
            isMuted = audioState.isMuted,
            isSpeaker = audioState.route == CallAudioState.ROUTE_SPEAKER,
            isBluetooth = audioState.route == CallAudioState.ROUTE_BLUETOOTH,
        )
    }

    fun answer() {
        primaryCall()?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrHangup() {
        val c = primaryCall() ?: return
        val callState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) c.details.state else @Suppress("DEPRECATION") c.state
        if (callState == Call.STATE_RINGING) {
            c.reject(false, null)
        } else {
            c.disconnect()
        }
    }

    fun rejectWithMessage(msg: String) {
        val c = primaryCall() ?: return
        c.reject(true, msg)
    }

    fun toggleMute() {
        service?.setMuted(!_state.value.isMuted)
    }

    fun toggleSpeaker() {
        val target = if (_state.value.isSpeaker) CallAudioState.ROUTE_EARPIECE else CallAudioState.ROUTE_SPEAKER
        @Suppress("DEPRECATION")
        service?.setAudioRoute(target)
    }

    fun toggleHold() {
        val c = primaryCall() ?: return
        if (_state.value.isHeld) c.unhold() else c.hold()
    }

    fun swapCalls() {
        if (calls.size < 2) return
        val held = calls.firstOrNull { stateOf(it) == Call.STATE_HOLDING }
        val active = calls.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
        active?.hold()
        held?.unhold()
    }

    fun mergeConference() {
        val c = primaryCall() ?: return
        val other = calls.firstOrNull { it != c } ?: return
        runCatching { c.conference(other) }
    }

    fun sendDtmf(digit: Char) {
        primaryCall()?.playDtmfTone(digit)
        primaryCall()?.stopDtmfTone()
    }

    fun clearEndedSummary() {
        _state.value = _state.value.copy(endedSummaryNumber = null, endedDurationSec = 0L)
    }

    private fun primaryCall(): Call? =
        calls.firstOrNull { stateOf(it) == Call.STATE_RINGING }
            ?: calls.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
            ?: calls.firstOrNull { stateOf(it) == Call.STATE_DIALING || stateOf(it) == Call.STATE_CONNECTING }
            ?: calls.firstOrNull()

    private fun stateOf(call: Call): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) call.details.state else @Suppress("DEPRECATION") call.state

    private fun syncState(endedCall: Call? = null, fallbackNum: String = "", fallbackDur: Long = 0L) {
        val primary = primaryCall()
        if (primary == null) {
            val endNum = fallbackNum.ifBlank { endedCall?.details?.handle?.schemeSpecificPart.orEmpty() }
            _state.value = ActiveCallUiState(
                hasCall = false,
                endedSummaryNumber = endNum.ifBlank { null },
                endedDurationSec = fallbackDur,
            )
            return
        }
        val st = stateOf(primary)
        val num = primary.details.handle?.schemeSpecificPart.orEmpty().ifBlank { "رقم مخفي" }
        val name = primary.details.callerDisplayName.orEmpty().ifBlank { "" }
        val other = calls.firstOrNull { it != primary }
        val canMerge = calls.size >= 2 && primary.details.can(Call.Details.CAPABILITY_MERGE_CONFERENCE)
        _state.value = _state.value.copy(
            hasCall = true,
            number = num,
            callerName = name,
            callState = st,
            isIncoming = st == Call.STATE_RINGING,
            isHeld = st == Call.STATE_HOLDING,
            connectedAtMillis = primary.details.connectTimeMillis,
            callCount = calls.size,
            secondaryNumber = other?.details?.handle?.schemeSpecificPart.orEmpty(),
            canConference = canMerge,
            endedSummaryNumber = null,
        )
    }
}
