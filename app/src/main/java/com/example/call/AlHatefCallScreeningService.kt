package com.example.call

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import com.example.AlHatefApp
import com.example.data.local.BlockedEventEntity
import com.example.util.ArabicPhoneUtils
import com.example.util.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

class AlHatefCallScreeningService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            callDetails.callDirection != Call.Details.DIRECTION_INCOMING
        ) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val app = application as? AlHatefApp
        if (app == null) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val rawNumber = callDetails.handle?.schemeSpecificPart.orEmpty()
        val isHidden = rawNumber.isBlank()
        val normalized = ArabicPhoneUtils.normalizeNumberForMatch(rawNumber)
        val digits = ArabicPhoneUtils.digitsOnly(rawNumber)

        // Screen off the main thread with a bounded timeout so Android's 5s SLA never stalls or ANRs.
        serviceScope.launch {
            val blockDecision: Pair<Boolean, Boolean> = withTimeoutOrNull(4_000L) {
                suspendRunCatching { evaluateCall(app, rawNumber, isHidden, normalized, digits) }
                    .getOrDefault(false to false)
            } ?: (false to false)

            val response = when {
                blockDecision.first -> CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(blockDecision.second)
                    .build()
                blockDecision.second && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> CallResponse.Builder()
                    .setSilenceCall(true)
                    .build()
                else -> CallResponse.Builder().build()
            }
            runCatching { respondToCall(callDetails, response) }
        }
    }

    private suspend fun evaluateCall(
        app: AlHatefApp,
        rawNumber: String,
        isHidden: Boolean,
        normalized: String,
        digits: String,
    ): Pair<Boolean, Boolean> {
        val settings = app.preferences.current()
        val dao = app.database.dao()
        val rules = dao.getEnabledBlockedRules()

        val now = System.currentTimeMillis()
        // Prune stale timestamps older than 5 minutes and cap map size against spam floods.
        recentCallTimestamps.entries.removeIf { now - it.value > 300_000L }
        if (recentCallTimestamps.size > MAX_RECENT_CACHE) {
            val oldest = recentCallTimestamps.entries.minByOrNull { it.value }?.key
            if (oldest != null) recentCallTimestamps.remove(oldest)
        }

        // Whitelist always passes without silencing
        val whitelisted = rules.any { it.isWhitelist && ArabicPhoneUtils.evaluateRuleMatch(it.pattern, it.ruleType, rawNumber) }
        if (whitelisted) return false to false

        val silentNotif = settings.silentBlockReject

        if (isHidden && settings.blockHiddenNumbers) {
            recordBlockedEvent(dao, "رقم مخفي", "حظر الأرقام المخفية")
            return true to silentNotif
        }

        if (settings.blockInternational && ArabicPhoneUtils.isInternationalNumber(normalized, settings.homeCountryCode)) {
            recordBlockedEvent(dao, rawNumber, "حظر المكالمات الدولية")
            return true to silentNotif
        }

        // Explicit user blacklist rules always win (cannot be bypassed by repeat calls)
        val matched = rules.firstOrNull { !it.isWhitelist && ArabicPhoneUtils.evaluateRuleMatch(it.pattern, it.ruleType, rawNumber) }
        if (matched != null) {
            dao.incrementBlockHit(matched.id)
            recordBlockedEvent(dao, rawNumber, matched.category.ifBlank { matched.reason })
            return true to silentNotif
        }

        // Repeat caller bypass: non-hidden callers calling twice within 3 minutes
        val isRepeatBypass = if (settings.repeatCallerBypass && digits.isNotBlank()) {
            val repeatKey = if (digits.length >= 7) digits.takeLast(9) else digits
            val prevCall = recentCallTimestamps.put(repeatKey, now) ?: 0L
            prevCall > 0L && (now - prevCall) < 180_000L
        } else false
        if (isRepeatBypass) return false to false

        if (settings.blockUnknownNumbers && !isHidden && app.telecomHelper.hasContactsPermission()) {
            val suffixKey = digits.takeLast(9)
            val inLocal = suffixKey.length >= 7 && dao.findLocalContactsBySuffix(digits.takeLast(7)).any {
                ArabicPhoneUtils.digitsOnly(it.phoneNumber).takeLast(9) == suffixKey ||
                    (it.secondaryNumber.isNotBlank() && ArabicPhoneUtils.digitsOnly(it.secondaryNumber).takeLast(9) == suffixKey)
            }
            if (!inLocal && !isNumberInSystemContacts(rawNumber)) {
                recordBlockedEvent(dao, rawNumber, "حظر الأرقام غير المسجلة")
                return true to silentNotif
            }
        }

        // Focus / Prayer quiet mode, business hours, and enabled TIME_WINDOW SILENCE rules (family/emergency bypass)
        val callerMeta = if (digits.isNotBlank()) dao.getContactMeta(digits.takeLast(9)) else null
        val isFamilyOrEmergency = callerMeta != null &&
            (callerMeta.isEmergencyAllowed || callerMeta.customTag.contains("عائلة"))
        val autoRuleSilence = dao.getEnabledAutomationRules().any { rule ->
            ArabicPhoneUtils.doesRuleSilenceCall(rule.triggerType, rule.triggerValue, rule.actionType, isFamilyOrEmergency)
        }
        val shouldSilence = shouldSilenceIncomingCall(
            focusQuietUntilMillis = settings.focusQuietUntilMillis,
            nowMillis = now,
            businessHoursEnabled = settings.businessHoursEnabled,
            businessStartHour = settings.businessStartHour,
            businessEndHour = settings.businessEndHour,
            autoRuleSilence = autoRuleSilence,
            isFamilyOrEmergency = isFamilyOrEmergency,
        )
        return false to shouldSilence
    }

    private suspend fun recordBlockedEvent(
        dao: com.example.data.local.AlHatefDao,
        number: String,
        reason: String,
    ) {
        dao.insertBlockedEvent(BlockedEventEntity(number = number, reason = reason))
        dao.pruneOldBlockedEvents()
    }

    private fun isNumberInSystemContacts(number: String): Boolean {
        return try {
            val uri = android.net.Uri.withAppendedPath(
                android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                android.net.Uri.encode(number),
            )
            contentResolver.query(uri, arrayOf(android.provider.ContactsContract.PhoneLookup._ID), null, null, null)?.use { c ->
                c.moveToFirst()
            } ?: false
        } catch (e: SecurityException) {
            Log.w("AlHatefCallScreening", "Contacts permission unavailable during screening lookup", e)
            true
        } catch (e: Exception) {
            Log.w("AlHatefCallScreening", "Unexpected error during contacts lookup", e)
            true
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val MAX_RECENT_CACHE = 256
        private val recentCallTimestamps = ConcurrentHashMap<String, Long>()
    }
}

internal fun shouldSilenceIncomingCall(
    focusQuietUntilMillis: Long,
    nowMillis: Long,
    businessHoursEnabled: Boolean,
    businessStartHour: Int,
    businessEndHour: Int,
    autoRuleSilence: Boolean,
    isFamilyOrEmergency: Boolean,
): Boolean {
    if (autoRuleSilence) return true
    if (isFamilyOrEmergency) return false
    val quietActive = focusQuietUntilMillis > nowMillis
    val outsideBusiness = ArabicPhoneUtils.isOutsideBusinessHours(businessHoursEnabled, businessStartHour, businessEndHour)
    return quietActive || outsideBusiness
}
