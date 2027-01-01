package com.example.system

import com.example.data.model.AppSettings

/**
 * Pure telecom helper for computing GSM-7 vs UCS-2 (Unicode/Arabic) SMS segment counts
 * and resetting only SMS-scoped preferences without altering calls, contacts, or theme.
 */
data class SmsSegmentInfo(
    val charCount: Int,
    val segmentCount: Int,
    val remainingInSegment: Int,
    val perSegmentLimit: Int,
    val isUnicode: Boolean,
) {
    val encodingLabel: String get() = if (isUnicode) "Unicode (عربي)" else "GSM-7"
}

object SmsSettingsHelper {
    private val GSM_EXTENDED = setOf('^', '{', '}', '\\', '[', '~', ']', '|', '€')
    private const val GSM_BASIC =
        "@£\$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?¡ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà"

    fun computeSegments(text: String): SmsSegmentInfo {
        if (text.isEmpty()) {
            return SmsSegmentInfo(0, 0, 160, 160, isUnicode = false)
        }
        var isUnicode = false
        var gsmLength = 0
        for (ch in text) {
            when {
                ch in GSM_BASIC -> gsmLength += 1
                ch in GSM_EXTENDED -> gsmLength += 2
                else -> {
                    isUnicode = true
                    break
                }
            }
        }
        return if (isUnicode) {
            val count = text.length
            val single = 70
            val multi = 67
            if (count <= single) {
                SmsSegmentInfo(count, 1, single - count, single, isUnicode = true)
            } else {
                val segs = (count + multi - 1) / multi
                SmsSegmentInfo(count, segs, segs * multi - count, multi, isUnicode = true)
            }
        } else {
            val single = 160
            val multi = 153
            if (gsmLength <= single) {
                SmsSegmentInfo(gsmLength, 1, single - gsmLength, single, isUnicode = false)
            } else {
                val segs = (gsmLength + multi - 1) / multi
                SmsSegmentInfo(gsmLength, segs, segs * multi - gsmLength, multi, isUnicode = false)
            }
        }
    }

    fun applySignature(body: String, settings: AppSettings): String {
        val sig = settings.sms.signatureText.trim()
        if (!settings.sms.signatureEnabled || sig.isEmpty() || body.isBlank()) return body
        if (body.trimEnd().endsWith(sig)) return body
        return "${body.trimEnd()}\n$sig"
    }

    fun resetOnlySmsSettings(current: AppSettings): AppSettings = current.copy(
        defaultSmsSim = 0,
        smsShowSimPickerPerMsg = true,
        smsChatBubbleNotifs = false,
        sms = com.example.data.model.SmsSettings(),
    )
}
