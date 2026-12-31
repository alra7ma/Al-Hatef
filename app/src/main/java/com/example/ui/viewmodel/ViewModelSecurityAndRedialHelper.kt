package com.example.ui.viewmodel

import com.example.AlHatefApp
import com.example.call.CallManager
import com.example.data.model.AppSettings
import com.example.util.ArabicPhoneUtils
import com.example.util.PinSecurityHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class ViewModelPinSecurityHelper(
    private val app: AlHatefApp,
    private val settingsProvider: () -> AppSettings,
    private val onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    private val onMessage: (String) -> Unit,
    private val onLockStateChanged: (isLocked: Boolean, isRecentsUnlocked: Boolean, isDecoyMode: Boolean) -> Unit,
) {
    fun remainingLockoutSec(): Int = PinSecurityHelper.remainingLockoutSec(app)

    fun verifyPin(pin: String): Boolean {
        val s = settingsProvider()
        if (s.appPinHash.isBlank()) {
            onLockStateChanged(false, true, false)
            return true
        }
        val lockRem = PinSecurityHelper.remainingLockoutSec(app)
        if (lockRem > 0) {
            onMessage("محاولات خاطئة متكررة — انتظر $lockRem ثانية")
            return false
        }
        val isMain = PinSecurityHelper.verifyPinHash(pin, s.appPinHash)
        val isDecoy = !isMain && s.decoyPinHash.isNotBlank() && PinSecurityHelper.verifyPinHash(pin, s.decoyPinHash)
        if (isMain || isDecoy) {
            PinSecurityHelper.resetGuard(app)
            if (isMain && PinSecurityHelper.needsUpgrade(s.appPinHash)) {
                onUpdateSettings { it.copy(appPinHash = PinSecurityHelper.hashPin(pin)) }
            }
            if (isDecoy && PinSecurityHelper.needsUpgrade(s.decoyPinHash)) {
                onUpdateSettings { it.copy(decoyPinHash = PinSecurityHelper.hashPin(pin)) }
            }
            onLockStateChanged(false, true, isDecoy)
            return true
        }
        val nextLock = PinSecurityHelper.recordFailure(app)
        if (nextLock > 0) {
            onMessage("محاولات خاطئة متكررة — انتظر $nextLock ثانية")
        }
        return false
    }

    fun verifyMainPin(pin: String): Boolean {
        val s = settingsProvider()
        if (s.appPinHash.isBlank()) return true
        val lockRem = PinSecurityHelper.remainingLockoutSec(app)
        if (lockRem > 0) {
            onMessage("محاولات خاطئة متكررة — انتظر $lockRem ثانية")
            return false
        }
        val ok = PinSecurityHelper.verifyPinHash(pin, s.appPinHash)
        if (ok) {
            PinSecurityHelper.resetGuard(app)
            if (PinSecurityHelper.needsUpgrade(s.appPinHash)) {
                onUpdateSettings { it.copy(appPinHash = PinSecurityHelper.hashPin(pin)) }
            }
            return true
        }
        val nextLock = PinSecurityHelper.recordFailure(app)
        if (nextLock > 0) {
            onMessage("محاولات خاطئة متكررة — انتظر $nextLock ثانية")
        }
        return false
    }

    fun lockNow() {
        val s = settingsProvider()
        if (s.pinEnabled && s.appPinHash.isNotBlank()) {
            onLockStateChanged(!s.lockRecentsOnly, false, false)
        }
    }

    fun setAppPin(pin: String, decoyPin: String = "") {
        if (pin.length in 1..3 || decoyPin.length in 1..3) {
            onMessage("رمز الحماية يجب أن يتكون من 4 أرقام على الأقل")
            return
        }
        val existingDecoy = settingsProvider().decoyPinHash
        val sameAsDecoy = (decoyPin.length >= 4 && pin == decoyPin) ||
            (decoyPin.isBlank() && PinSecurityHelper.verifyPinHash(pin, existingDecoy))
        if (pin.length >= 4 && sameAsDecoy) {
            onMessage("الرمز الوهمي يجب أن يختلف عن الرمز الحقيقي")
            return
        }
        val enabled = pin.length >= 4
        if (!enabled) {
            onLockStateChanged(false, false, false)
            PinSecurityHelper.resetGuard(app)
        }
        onUpdateSettings {
            it.copy(
                pinEnabled = enabled,
                appPinHash = if (enabled) PinSecurityHelper.hashPin(pin) else "",
                decoyPinHash = when {
                    !enabled -> ""
                    decoyPin.length >= 4 -> PinSecurityHelper.hashPin(decoyPin)
                    else -> it.decoyPinHash
                },
            )
        }
        onMessage(if (enabled) "تم تفعيل رمز الحماية" else "تم إلغاء قفل التطبيق")
    }
}

internal class ViewModelRedialController(
    private val scope: CoroutineScope,
    private val settingsProvider: () -> AppSettings,
    private val onExecuteCall: (String, Int) -> Unit,
) {
    private val _redialCountdown = MutableStateFlow<Pair<String, Int>?>(null)
    val redialCountdown: StateFlow<Pair<String, Int>?> = _redialCountdown.asStateFlow()

    private var redialJob: Job? = null
    private var redialSimSlot: Int = 0

    fun start(number: String, simSlot: Int) {
        val settings = settingsProvider()
        val clean = ArabicPhoneUtils.cleanDialInput(number, settings.convertEasternDigits)
        if (clean.isBlank()) return
        val interval = settings.autoRedialIntervalSec.coerceIn(5, 60)
        val attempts = settings.autoRedialAttempts.coerceIn(1, 20)
        redialJob?.cancel()
        redialSimSlot = simSlot
        redialJob = scope.launch {
            for (attempt in 1..attempts) {
                for (sec in interval downTo 1) {
                    _redialCountdown.value = clean to sec
                    delay(1000)
                }
                _redialCountdown.value = null
                onExecuteCall(clean, redialSimSlot)
                if (attempt < attempts) {
                    delay(5000)
                    while (CallManager.state.value.hasCall) delay(1000)
                    if (CallManager.state.value.endedDurationSec > 0L) break
                }
            }
        }
    }

    fun cancel() {
        redialJob?.cancel()
        redialJob = null
        _redialCountdown.value = null
    }
}

internal class ViewModelNavBackStack(
    private val selectedTab: () -> com.example.data.model.AppTab,
    private val toolsDest: () -> com.example.data.model.ToolsDestination,
    private val onApply: (com.example.data.model.AppTab, com.example.data.model.ToolsDestination) -> Unit,
    private val onMarkStartTabApplied: () -> Unit,
) {
    private data class NavEntry(
        val tab: com.example.data.model.AppTab,
        val toolsDest: com.example.data.model.ToolsDestination = com.example.data.model.ToolsDestination.HUB,
    )

    private val stack = ArrayDeque<NavEntry>()

    private fun pushIfDifferent(targetTab: com.example.data.model.AppTab, targetDest: com.example.data.model.ToolsDestination) {
        val current = NavEntry(selectedTab(), toolsDest())
        val target = NavEntry(targetTab, targetDest)
        if (current != target && stack.lastOrNull() != current) {
            stack.addLast(current)
            if (stack.size > 32) stack.removeFirst()
        }
    }

    fun setTab(tab: com.example.data.model.AppTab) {
        onMarkStartTabApplied()
        pushIfDifferent(tab, com.example.data.model.ToolsDestination.HUB)
        onApply(tab, com.example.data.model.ToolsDestination.HUB)
    }

    fun openTools(dest: com.example.data.model.ToolsDestination) {
        onMarkStartTabApplied()
        pushIfDifferent(com.example.data.model.AppTab.TOOLS, dest)
        onApply(com.example.data.model.AppTab.TOOLS, dest)
    }

    fun goBack(): Boolean {
        val prev = stack.removeLastOrNull() ?: return false
        onApply(prev.tab, prev.toolsDest)
        return true
    }

    fun resetToTab(tab: com.example.data.model.AppTab) {
        onMarkStartTabApplied()
        stack.clear()
        onApply(tab, com.example.data.model.ToolsDestination.HUB)
    }

    fun goBackFromTools(): Boolean {
        if (selectedTab() == com.example.data.model.AppTab.TOOLS && toolsDest() != com.example.data.model.ToolsDestination.HUB) {
            val prev = stack.removeLastOrNull()
            if (prev != null) onApply(prev.tab, prev.toolsDest)
            else onApply(selectedTab(), com.example.data.model.ToolsDestination.HUB)
            return true
        }
        return goBack()
    }
}

