package com.example.call

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.OutcomeReceiver
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.CallEndpointException
import android.telecom.InCallService
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
    private var primaryCallRef: WeakReference<Call>? = null
    @Volatile private var availableEndpoints: List<Any> = emptyList()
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
        if (inCallService == null) {
            availableEndpoints = emptyList()
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun onAvailableEndpointsChanged(endpoints: List<CallEndpoint>) {
        availableEndpoints = endpoints
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun onEndpointChanged(endpoint: CallEndpoint) {
        _state.update {
            it.copy(
                isSpeaker = endpoint.endpointType == CallEndpoint.TYPE_SPEAKER,
                isBluetooth = endpoint.endpointType == CallEndpoint.TYPE_BLUETOOTH,
            )
        }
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
        _state.update { cur ->
            val matchesActive = cur.hasCall && (cur.number == cleanNum || ArabicPhoneUtils.numbersMatch(cur.number, cleanNum))
            val matchesEnded = cur.endedSummaryNumber != null && (cur.endedSummaryNumber == cleanNum || ArabicPhoneUtils.numbersMatch(cur.endedSummaryNumber, cleanNum))
            if (!matchesActive && !matchesEnded) cur
            else cur.copy(
                callerName = if (matchesActive && cleanName.isNotBlank()) cleanName else cur.callerName,
                callerPhotoUri = if (matchesActive && !photoUri.isNullOrBlank()) photoUri else cur.callerPhotoUri,
                endedSummaryName = if (matchesEnded && cleanName.isNotBlank()) cleanName else cur.endedSummaryName,
            )
        }
    }

    fun updateSimSlot(slot: Int) {
        if (slot !in 0..2) return
        _state.update { cur ->
            if (cur.hasCall && cur.simSlot != slot) cur.copy(simSlot = slot) else cur
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        _state.update { cur ->
            cur.copy(
                isMuted = audioState.isMuted,
                isSpeaker = audioState.route == CallAudioState.ROUTE_SPEAKER,
                isBluetooth = audioState.route == CallAudioState.ROUTE_BLUETOOTH,
            )
        }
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
        val svc = service ?: return
        val target = if (enabled) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val desiredType = if (enabled) CallEndpoint.TYPE_SPEAKER else CallEndpoint.TYPE_EARPIECE
            val typed = availableEndpoints.filterIsInstance<CallEndpoint>()
            val endpoint = typed.firstOrNull { it.endpointType == desiredType }
                ?: if (!enabled) typed.firstOrNull { it.endpointType == CallEndpoint.TYPE_WIRED_HEADSET } else null
            if (endpoint != null) {
                val dispatched = runCatching {
                    svc.requestCallEndpointChange(
                        endpoint,
                        ContextCompat.getMainExecutor(svc),
                        object : OutcomeReceiver<Void, CallEndpointException> {
                            override fun onResult(result: Void?) = Unit
                            override fun onError(error: CallEndpointException) {
                                if (_state.value.hasCall && !_state.value.isBluetooth) {
                                    @Suppress("DEPRECATION")
                                    runCatching { svc.setAudioRoute(target) }
                                }
                            }
                        },
                    )
                    true
                }.getOrDefault(false)
                if (dispatched) return
            }
        }
        @Suppress("DEPRECATION")
        runCatching { svc.setAudioRoute(target) }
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
        val ref = WeakReference(c)
        dtmfCallRef = ref
        val stopTask = Runnable { runCatching { ref.get()?.stopDtmfTone() } }
        pendingStopDtmf = stopTask
        mainHandler.postDelayed(stopTask, 120L)
    }

    fun clearEndedSummary() {
        if (!_state.value.hasCall) {
            resolvedNumber = ""
            resolvedName = ""
            resolvedPhotoUri = null
        }
        _state.update { it.copy(endedSummaryNumber = null, endedSummaryName = null, endedDurationSec = 0L) }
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
            primaryCallRef = null
            availableEndpoints = emptyList()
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
        val primaryChanged = primaryCallRef?.get() !== primary
        primaryCallRef = WeakReference(primary)
        val details = runCatching { primary.details }.getOrNull()
        val st = stateOf(primary)
        val rawNum = details?.handle?.schemeSpecificPart.orEmpty()
        val num = rawNum.ifBlank { "رقم مخفي" }
        val (resName, resPhoto) = matchResolved(rawNum)
        val name = details?.callerDisplayName.orEmpty().ifBlank { resName }
        val liveCalls = liveCallsList()
        val other = liveCalls.firstOrNull { it != primary }
        val canMerge = liveCalls.size >= 2 && (details?.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) == true)
        _state.update { cur ->
            cur.copy(
                hasCall = true,
                number = num,
                callerName = name,
                callerPhotoUri = resPhoto,
                callState = st,
                isIncoming = st == Call.STATE_RINGING,
                isHeld = st == Call.STATE_HOLDING,
                simSlot = if (primaryChanged) 0 else cur.simSlot,
                connectedAtMillis = details?.connectTimeMillis ?: 0L,
                callCount = liveCalls.size,
                secondaryNumber = runCatching { other?.details?.handle?.schemeSpecificPart.orEmpty() }.getOrDefault(""),
                canConference = canMerge,
                endedSummaryNumber = null,
            )
        }
    }
}
