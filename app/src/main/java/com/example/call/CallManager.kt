package com.example.call

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.CopyOnWriteArrayList

data class ActiveCallUiState(
    val hasCall: Boolean = false,
    val number: String = "",
    val callerName: String = "",
    val callerPhotoUri: String? = null,
    val callState: Int = Call.STATE_NEW,
    val isIncoming: Boolean = false,
    val simSlot: Int = 0,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false,
    val isHeld: Boolean = false,
    val isBluetooth: Boolean = false,
    val connectedAtMillis: Long = 0L,
    val callCount: Int = 0,
    val secondaryNumber: String = "",
    val canConference: Boolean = false,
    val endedSummaryNumber: String? = null,
    val endedSummaryName: String? = null,
    val endedDurationSec: Long = 0L,
)

object CallManager {
    private val _state = MutableStateFlow(ActiveCallUiState())
    val state: StateFlow<ActiveCallUiState> = _state.asStateFlow()

    private var serviceRef: WeakReference<InCallService>? = null
    private val service: InCallService? get() = serviceRef?.get()
    private val calls = CopyOnWriteArrayList<Call>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingStopDtmf: Runnable? = null
    private var dtmfCallRef: WeakReference<Call>? = null
    @Volatile private var lastCallRejectedByUser = false
    @Volatile private var resolvedNumber: String = ""
    @Volatile private var resolvedName: String = ""
    @Volatile private var resolvedPhotoUri: String? = null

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
            runCatching { call.registerCallback(callback) }
        }
        lastCallRejectedByUser = false
        syncState()
    }

    fun onCallRemoved(call: Call) {
        val connectTime = runCatching { call.details?.connectTimeMillis ?: 0L }.getOrDefault(0L)
        val dur = if (connectTime > 0) {
            ((System.currentTimeMillis() - connectTime) / 1000L).coerceAtLeast(0L)
        } else 0L
        val num = runCatching { call.details?.handle?.schemeSpecificPart.orEmpty() }.getOrDefault("")
        val name = runCatching { call.details?.callerDisplayName.orEmpty() }.getOrDefault("")
        runCatching { call.unregisterCallback(callback) }
        calls.remove(call)
        if (calls.isEmpty() || dtmfCallRef?.get() === call) {
            pendingStopDtmf?.let { mainHandler.removeCallbacks(it) }
            pendingStopDtmf = null
            dtmfCallRef = null
        }
        syncState(endedCall = call, fallbackNum = num, fallbackName = name, fallbackDur = dur)
    }

    fun updateResolvedCaller(number: String, name: String, photoUri: String? = null) {
        val cleanNum = number.trim()
        val cleanName = name.trim()
        if (cleanNum.isBlank()) return
        if (cleanName.isNotBlank()) {
            resolvedNumber = cleanNum
            resolvedName = cleanName
            resolvedPhotoUri = photoUri?.takeIf { it.isNotBlank() }
        }
        val cur = _state.value
        val matchesActive = cur.hasCall && (cur.number == cleanNum || ArabicPhoneUtils.numbersMatch(cur.number, cleanNum))
        val matchesEnded = cur.endedSummaryNumber != null && (cur.endedSummaryNumber == cleanNum || ArabicPhoneUtils.numbersMatch(cur.endedSummaryNumber, cleanNum))
        if (matchesActive || matchesEnded) {
            _state.value = cur.copy(
                callerName = if (matchesActive && cleanName.isNotBlank()) cleanName else cur.callerName,
                callerPhotoUri = if (matchesActive && !photoUri.isNullOrBlank()) photoUri else cur.callerPhotoUri,
                endedSummaryName = if (matchesEnded && cleanName.isNotBlank()) cleanName else cur.endedSummaryName,
            )
        }
    }

    fun updateSimSlot(slot: Int) {
        if (slot !in 0..2) return
        val cur = _state.value
        if (cur.hasCall && cur.simSlot != slot) {
            _state.value = cur.copy(simSlot = slot)
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        _state.value = _state.value.copy(
            isMuted = audioState.isMuted,
            isSpeaker = audioState.route == CallAudioState.ROUTE_SPEAKER,
            isBluetooth = audioState.route == CallAudioState.ROUTE_BLUETOOTH,
        )
    }

    fun answer() {
        runCatching { primaryCall()?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY) }
    }

    fun rejectOrHangup() {
        val c = primaryCall() ?: return
        val callState = stateOf(c)
        runCatching {
            if (callState == Call.STATE_RINGING) {
                lastCallRejectedByUser = true
                c.reject(false, null)
            } else {
                c.disconnect()
            }
        }
    }

    fun rejectWithMessage(msg: String): Boolean {
        val c = primaryCall() ?: return false
        return runCatching {
            lastCallRejectedByUser = true
            c.reject(true, msg)
            true
        }.getOrDefault(false)
    }

    fun consumeRejectedFlag(): Boolean {
        val rejected = lastCallRejectedByUser
        lastCallRejectedByUser = false
        return rejected
    }

    fun toggleMute() {
        runCatching { service?.setMuted(!_state.value.isMuted) }
    }

    fun toggleSpeaker() {
        setSpeaker(!_state.value.isSpeaker)
    }

    fun setSpeaker(enabled: Boolean) {
        if (!_state.value.hasCall || _state.value.isBluetooth || _state.value.isSpeaker == enabled) return
        val target = if (enabled) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        @Suppress("DEPRECATION")
        runCatching { service?.setAudioRoute(target) }
    }

    fun toggleHold() {
        val c = primaryCall() ?: return
        runCatching { if (_state.value.isHeld) c.unhold() else c.hold() }
    }

    fun swapCalls() {
        if (calls.size < 2) return
        val held = calls.firstOrNull { stateOf(it) == Call.STATE_HOLDING }
        val active = calls.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
        runCatching { active?.hold() }
        runCatching { held?.unhold() }
    }

    fun mergeConference() {
        val c = primaryCall() ?: return
        val other = calls.firstOrNull { it != c } ?: return
        runCatching { c.conference(other) }
    }

    fun sendDtmf(digit: Char) {
        val c = primaryCall() ?: return
        pendingStopDtmf?.let {
            mainHandler.removeCallbacks(it)
            it.run()
        }
        runCatching { c.playDtmfTone(digit) }
        dtmfCallRef = WeakReference(c)
        val stopTask = Runnable { runCatching { c.stopDtmfTone() } }
        pendingStopDtmf = stopTask
        mainHandler.postDelayed(stopTask, 120L)
    }

    fun clearEndedSummary() {
        if (!_state.value.hasCall) {
            resolvedNumber = ""
            resolvedName = ""
            resolvedPhotoUri = null
        }
        _state.value = _state.value.copy(endedSummaryNumber = null, endedSummaryName = null, endedDurationSec = 0L)
    }

    private fun liveCallsList(): List<Call> = calls.filter {
        val st = stateOf(it)
        st != Call.STATE_DISCONNECTED && st != Call.STATE_DISCONNECTING
    }

    private fun primaryCall(): Call? {
        val liveCalls = liveCallsList()
        return liveCalls.firstOrNull { stateOf(it) == Call.STATE_RINGING }
            ?: liveCalls.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
            ?: liveCalls.firstOrNull { stateOf(it) == Call.STATE_DIALING || stateOf(it) == Call.STATE_CONNECTING }
            ?: liveCalls.firstOrNull()
    }

    private fun stateOf(call: Call): Int =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) call.details?.state ?: Call.STATE_NEW
            else @Suppress("DEPRECATION") call.state
        }.getOrDefault(Call.STATE_NEW)

    private fun matchResolved(num: String): Pair<String, String?> {
        if (num.isBlank() || resolvedNumber.isBlank()) return "" to null
        return if (num == resolvedNumber || ArabicPhoneUtils.numbersMatch(num, resolvedNumber)) {
            resolvedName to resolvedPhotoUri
        } else {
            "" to null
        }
    }

    private fun syncState(endedCall: Call? = null, fallbackNum: String = "", fallbackName: String = "", fallbackDur: Long = 0L) {
        val primary = primaryCall()
        if (primary == null) {
            val endNum = fallbackNum.ifBlank { runCatching { endedCall?.details?.handle?.schemeSpecificPart.orEmpty() }.getOrDefault("") }
            val (resName, _) = matchResolved(endNum)
            val endName = fallbackName
                .ifBlank { runCatching { endedCall?.details?.callerDisplayName.orEmpty() }.getOrDefault("") }
                .ifBlank { resName }
            _state.value = ActiveCallUiState(
                hasCall = false,
                endedSummaryNumber = endNum.ifBlank { null },
                endedSummaryName = endName.ifBlank { null },
                endedDurationSec = fallbackDur,
            )
            return
        }
        val details = runCatching { primary.details }.getOrNull()
        val st = stateOf(primary)
        val rawNum = details?.handle?.schemeSpecificPart.orEmpty()
        val num = rawNum.ifBlank { "رقم مخفي" }
        val (resName, resPhoto) = matchResolved(rawNum)
        val name = details?.callerDisplayName.orEmpty().ifBlank { resName }
        val liveCalls = liveCallsList()
        val other = liveCalls.firstOrNull { it != primary }
        val canMerge = liveCalls.size >= 2 && (details?.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) == true)
        _state.value = _state.value.copy(
            hasCall = true,
            number = num,
            callerName = name,
            callerPhotoUri = resPhoto,
            callState = st,
            isIncoming = st == Call.STATE_RINGING,
            isHeld = st == Call.STATE_HOLDING,
            connectedAtMillis = details?.connectTimeMillis ?: 0L,
            callCount = liveCalls.size,
            secondaryNumber = runCatching { other?.details?.handle?.schemeSpecificPart.orEmpty() }.getOrDefault(""),
            canConference = canMerge,
            endedSummaryNumber = null,
        )
    }
}
