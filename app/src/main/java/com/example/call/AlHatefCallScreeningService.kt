package com.example.call

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.AlHatefApp
import com.example.data.local.BlockedEventEntity
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.runBlocking
import java.util.concurrent.ConcurrentHashMap

class AlHatefCallScreeningService : CallScreeningService() {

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

        val blockDecision: Pair<Boolean, Boolean> = runBlocking {
            val settings = app.preferences.current()
            val dao = app.database.dao()
            val rules = dao.getEnabledBlockedRules()

            val now = System.currentTimeMillis()
            // Prune stale timestamps older than 5 minutes to prevent unbounded growth
            recentCallTimestamps.entries.removeIf { now - it.value > 300_000L }

            // Whitelist always passes without silencing
            val whitelisted = rules.any { it.isWhitelist && ArabicPhoneUtils.evaluateRuleMatch(it.pattern, it.ruleType, rawNumber) }
            if (whitelisted) return@runBlocking false to false

            val silentNotif = settings.silentBlockReject

            // Hidden/private check
            if (isHidden && settings.blockHiddenNumbers) {
                dao.insertBlockedEvent(BlockedEventEntity(number = "رقم مخفي", reason = "حظر الأرقام المخفية"))
                return@runBlocking true to silentNotif
            }

            // International check
            if (settings.blockInternational && ArabicPhoneUtils.isInternationalNumber(normalized, settings.homeCountryCode)) {
                dao.insertBlockedEvent(BlockedEventEntity(number = rawNumber, reason = "حظر المكالمات الدولية"))
                return@runBlocking true to silentNotif
            }

            // Explicit user blacklist rules always win (cannot be bypassed by repeat calls)
            val matched = rules.firstOrNull { !it.isWhitelist && ArabicPhoneUtils.evaluateRuleMatch(it.pattern, it.ruleType, rawNumber) }
            if (matched != null) {
                dao.incrementBlockHit(matched.id)
                dao.insertBlockedEvent(BlockedEventEntity(number = rawNumber, reason = matched.category.ifBlank { matched.reason }))
                return@runBlocking true to silentNotif
            }

            // Repeat caller bypass: non-hidden callers calling twice within 3 minutes
            // bypass unknown-number blocking and quiet/time-window silencing
            val isRepeatBypass = if (digits.isNotBlank()) {
                val prevCall = recentCallTimestamps.put(digits, now) ?: 0L
                settings.repeatCallerBypass && prevCall > 0L && (now - prevCall) < 180_000L
            } else false
            if (isRepeatBypass) return@runBlocking false to false

            // Unknown (not in contacts) check
            if (settings.blockUnknownNumbers && !isHidden && app.telecomHelper.hasContactsPermission()) {
                val isSaved = isNumberInSystemContacts(rawNumber)
                if (!isSaved) {
                    dao.insertBlockedEvent(BlockedEventEntity(number = rawNumber, reason = "حظر الأرقام غير المسجلة"))
                    return@runBlocking true to silentNotif
                }
            }

            // Focus / Prayer quiet mode or enabled TIME_WINDOW automation rules: silence ringtone
            val quietActive = settings.focusQuietUntilMillis > now
            val autoRuleSilence = dao.getEnabledAutomationRules().any { rule ->
                (rule.triggerType == "TIME_WINDOW" || rule.triggerType == "TIME_RANGE") &&
                    ArabicPhoneUtils.isCurrentTimeInRange(rule.triggerValue)
            }
            val outsideBusinessHours = if (settings.businessHoursEnabled) {
                !ArabicPhoneUtils.isCurrentTimeInRange(
                    "${settings.businessStartHour.toString().padStart(2, '0')}:00-${settings.businessEndHour.toString().padStart(2, '0')}:00"
                )
            } else false
            false to (quietActive || autoRuleSilence || outsideBusinessHours)
        }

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
        respondToCall(callDetails, response)
    }

    private fun isNumberInSystemContacts(number: String): Boolean {
        return runCatching {
            val uri = android.net.Uri.withAppendedPath(
                android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                android.net.Uri.encode(number),
            )
            contentResolver.query(uri, arrayOf(android.provider.ContactsContract.PhoneLookup._ID), null, null, null)?.use { c ->
                c.moveToFirst()
            } ?: false
        }.getOrDefault(true)
    }

    companion object {
        private val recentCallTimestamps = ConcurrentHashMap<String, Long>()
    }
}
