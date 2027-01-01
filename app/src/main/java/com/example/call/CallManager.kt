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
import java.util.WeakHashMap
import java.util.concurrent.CopyOnWriteArrayList

data class ConferenceParticipantUi(
    val id: String,
    val number: String,
    val name: String,
    val canSeparate: Boolean,
)

enum class MergeAttemptResult {
    SUCCESS,
    NOT_ENOUGH_CALLS,
    DIFFERENT_SIMS,
    NOT_SUPPORTED,
}

data class ActiveCallUiState(
    val hasCall: Boolean = false,
    val number: String = "",
    val callerName: String = "",
    val callerPhotoUri: String? = null,
    val callState: Int = Call.STATE_NEW,
    val isIncoming: Boolean = false,
    val simSlot: Int = 0,
    val secondarySimSlot: Int = 0,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false,
    val isHeld: Boolean = false,
    val isBluetooth: Boolean = false,
    val connectedAtMillis: Long = 0L,
    val callCount: Int = 0,
    val secondaryNumber: String = "",
    val secondaryName: String = "",
    val canConference: Boolean = false,
    val isConference: Boolean = false,
    val canSwap: Boolean = false,
    val conferenceParticipants: List<ConferenceParticipantUi> = emptyList(),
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
    private val callSimSlots = WeakHashMap<Call, Int>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingStopDtmf: Runnable? = null
    private var dtmfCallRef: WeakReference<Call>? = null
    private var simSlotResolver: ((Call) -> Int)? = null
    @Volatile private var availableEndpoints: List<Any> = emptyList()
    @Volatile private var lastCallRejectedByUser = false
    @Volatile private var resolvedNumber: String = ""
    @Volatile private var resolvedName: String = ""
    @Volatile private var resolvedPhotoUri: String? = null
    private val resolvedCache = java.util.concurrent.ConcurrentHashMap<String, Pair<String, String?>>()

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            syncState(endedCall = if (state == Call.STATE_DISCONNECTED) call else null)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            syncState()
        }

        override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: MutableList<Call>) {
            syncState()
        }

        override fun onChildrenChanged(call: Call, children: MutableList<Call>) {
            syncState()
        }

        override fun onParentChanged(call: Call, parent: Call?) {
            syncState()
        }
    }

    fun attachService(inCallService: InCallService?, slotResolver: ((Call) -> Int)? = null) {
        serviceRef = inCallService?.let { WeakReference(it) }
        simSlotResolver = if (inCallService != null) slotResolver else null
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
        val slot = runCatching { simSlotResolver?.invoke(call) ?: 0 }.getOrDefault(0)
        if (slot in 1..2) synchronized(callSimSlots) { callSimSlots[call] = slot }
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
        synchronized(callSimSlots) { callSimSlots.remove(call) }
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
            val key = ArabicPhoneUtils.normalizeNumberForMatch(cleanNum).ifBlank { cleanNum }
            resolvedCache[key] = cleanName to resolvedPhotoUri
        }
        syncState()
    }

    fun updateSimSlot(slot: Int, targetCall: Call? = null) {
        if (slot !in 0..2) return
        val target = targetCall ?: primaryCall()
        if (target != null && slot in 1..2) {
            synchronized(callSimSlots) { callSimSlots[target] = slot }
        }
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

    fun swapCalls(): Boolean {
        val top = topLevelLiveCalls()
        if (top.size < 2) {
            val conf = top.firstOrNull { isConferenceCall(it) } ?: return false
            return runCatching { conf.swapConference(); true }.getOrDefault(false)
        }
        val held = top.firstOrNull { stateOf(it) == Call.STATE_HOLDING }
        val active = top.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
        if (active == null && held == null) return false
        return runCatching {
            active?.hold()
            held?.unhold()
            true
        }.getOrDefault(false)
    }

    fun mergeConference(): MergeAttemptResult {
        val top = topLevelLiveCalls()
        val existingConf = top.firstOrNull { isConferenceCall(it) }
        if (existingConf != null && runCatching { existingConf.details?.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) == true }.getOrDefault(false)) {
            if (runCatching { existingConf.mergeConference(); true }.getOrDefault(false)) return MergeAttemptResult.SUCCESS
        }
        if (top.size < 2) return MergeAttemptResult.NOT_ENOUGH_CALLS
        val primary = primaryCall() ?: return MergeAttemptResult.NOT_ENOUGH_CALLS
        val other = top.firstOrNull { it !== primary } ?: return MergeAttemptResult.NOT_ENOUGH_CALLS
        val pSlot = resolveSlot(primary)
        val oSlot = resolveSlot(other)
        if (pSlot in 1..2 && oSlot in 1..2 && pSlot != oSlot) {
            return MergeAttemptResult.DIFFERENT_SIMS
        }
        val pConfList = runCatching { primary.conferenceableCalls }.getOrDefault(emptyList())
        val oConfList = runCatching { other.conferenceableCalls }.getOrDefault(emptyList())
        val tried = when {
            pConfList.contains(other) -> runCatching { primary.conference(other); true }.getOrDefault(false)
            oConfList.contains(primary) -> runCatching { other.conference(primary); true }.getOrDefault(false)
            runCatching { primary.details?.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) == true }.getOrDefault(false) ->
                runCatching { primary.mergeConference(); true }.getOrDefault(false)
            runCatching { other.details?.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) == true }.getOrDefault(false) ->
                runCatching { other.mergeConference(); true }.getOrDefault(false)
            else -> runCatching { primary.conference(other); true }.getOrDefault(false)
        }
        return if (tried) MergeAttemptResult.SUCCESS else MergeAttemptResult.NOT_SUPPORTED
    }

    fun splitParticipant(participantId: String): Boolean {
        val target = findConferenceChild(participantId) ?: return false
        return runCatching { target.splitFromConference(); true }.getOrDefault(false)
    }

    fun disconnectParticipant(participantId: String): Boolean {
        val target = findConferenceChild(participantId) ?: return false
        return runCatching { target.disconnect(); true }.getOrDefault(false)
    }

    fun sendDtmf(digit: Char) {
        val live = topLevelLiveCalls()
        val c = live.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
            ?: live.firstOrNull { stateOf(it) != Call.STATE_RINGING }
            ?: primaryCall()
            ?: return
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
            resolvedCache.clear()
        }
        _state.update { it.copy(endedSummaryNumber = null, endedSummaryName = null, endedDurationSec = 0L) }
    }

    private fun isAlive(call: Call): Boolean {
        val st = stateOf(call)
        return st != Call.STATE_DISCONNECTED && st != Call.STATE_DISCONNECTING
    }

    private fun topLevelLiveCalls(): List<Call> = calls.filter {
        isAlive(it) && runCatching { it.parent == null }.getOrDefault(true)
    }

    private fun isConferenceCall(call: Call): Boolean = runCatching {
        call.details?.hasProperty(Call.Details.PROPERTY_CONFERENCE) == true || call.children.isNotEmpty()
    }.getOrDefault(false)

    private fun findConferenceChild(participantId: String): Call? = calls.firstOrNull {
        isAlive(it) && runCatching { it.parent != null }.getOrDefault(false) && System.identityHashCode(it).toString() == participantId
    }

    private fun resolveSlot(call: Call): Int {
        val cached = synchronized(callSimSlots) { callSimSlots[call] ?: 0 }
        if (cached in 1..2) return cached
        val fresh = runCatching { simSlotResolver?.invoke(call) ?: 0 }.getOrDefault(0)
        if (fresh in 1..2) synchronized(callSimSlots) { callSimSlots[call] = fresh }
        return fresh
    }

    private fun primaryCall(): Call? {
        val liveCalls = topLevelLiveCalls().ifEmpty { calls.filter(::isAlive) }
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
        if (num.isBlank()) return "" to null
        val key = ArabicPhoneUtils.normalizeNumberForMatch(num).ifBlank { num }
        resolvedCache[key]?.let { return it }
        if (resolvedNumber.isBlank()) return "" to null
        return if (num == resolvedNumber || ArabicPhoneUtils.numbersMatch(num, resolvedNumber)) {
            resolvedName to resolvedPhotoUri
        } else "" to null
    }

    private fun syncState(endedCall: Call? = null, fallbackNum: String = "", fallbackName: String = "", fallbackDur: Long = 0L) {
        val primary = primaryCall()
        if (primary == null) {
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
        val details = runCatching { primary.details }.getOrNull()
        val st = stateOf(primary)
        val rawNum = details?.handle?.schemeSpecificPart.orEmpty()
        val isConf = isConferenceCall(primary)
        val children = if (isConf) runCatching { primary.children.filter(::isAlive) }.getOrDefault(emptyList()) else emptyList()
        val participants = children.map { ch ->
            val chNum = runCatching { ch.details?.handle?.schemeSpecificPart.orEmpty() }.getOrDefault("")
            val (chResName, _) = matchResolved(chNum)
            val chName = runCatching { ch.details?.callerDisplayName.orEmpty() }.getOrDefault("").ifBlank { chResName }
            val canSep = runCatching { ch.details?.can(Call.Details.CAPABILITY_SEPARATE_FROM_CONFERENCE) == true }.getOrDefault(true)
            ConferenceParticipantUi(
                id = System.identityHashCode(ch).toString(),
                number = chNum.ifBlank { "رقم مخفي" },
                name = chName,
                canSeparate = canSep,
            )
        }
        val (resName, resPhoto) = matchResolved(rawNum)
        val num = when {
            isConf && rawNum.isBlank() -> participants.joinToString(" • ") { it.name.ifBlank { it.number } }.ifBlank { "مكالمة جماعية" }
            rawNum.isNotBlank() -> rawNum
            else -> "رقم مخفي"
        }
        val name = when {
            isConf -> "مكالمة جماعية (${participants.size.coerceAtLeast(2)})"
            else -> details?.callerDisplayName.orEmpty().ifBlank { resName }
        }
        val topCalls = topLevelLiveCalls()
        val other = topCalls.firstOrNull { it !== primary }
        val otherRawNum = runCatching { other?.details?.handle?.schemeSpecificPart.orEmpty() }.getOrDefault("")
        val (otherResName, _) = matchResolved(otherRawNum)
        val otherName = runCatching { other?.details?.callerDisplayName.orEmpty() }.getOrDefault("").ifBlank { otherResName }
        val canMerge = if (topCalls.size >= 2 && other != null) {
            val pConf = runCatching { primary.conferenceableCalls.contains(other) }.getOrDefault(false)
            val oConf = runCatching { other.conferenceableCalls.contains(primary) }.getOrDefault(false)
            val pCap = details?.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) == true
            val oCap = runCatching { other.details?.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) == true }.getOrDefault(false)
            val sameSim = resolveSlot(primary).let { ps ->
                val os = resolveSlot(other)
                ps !in 1..2 || os !in 1..2 || ps == os
            }
            sameSim && (pConf || oConf || pCap || oCap)
        } else {
            isConf && details?.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) == true
        }
        val canSwap = topCalls.size >= 2 || (isConf && details?.can(Call.Details.CAPABILITY_SWAP_CONFERENCE) == true)
        val pSlot = resolveSlot(primary)
        val oSlot = other?.let(::resolveSlot) ?: 0
        _state.update { cur ->
            cur.copy(
                hasCall = true,
                number = num,
                callerName = name,
                callerPhotoUri = if (isConf) null else resPhoto,
                callState = st,
                isIncoming = st == Call.STATE_RINGING,
                isHeld = st == Call.STATE_HOLDING,
                simSlot = if (pSlot in 1..2) pSlot else cur.simSlot,
                secondarySimSlot = oSlot,
                connectedAtMillis = details?.connectTimeMillis ?: 0L,
                callCount = topCalls.size,
                secondaryNumber = otherRawNum,
                secondaryName = otherName,
                canConference = canMerge,
                isConference = isConf,
                canSwap = canSwap,
                conferenceParticipants = participants,
                endedSummaryNumber = null,
            )
        }
    }
}
