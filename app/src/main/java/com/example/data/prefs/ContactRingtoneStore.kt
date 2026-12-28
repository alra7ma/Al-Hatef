package com.example.data.prefs

import android.content.Context
import com.example.util.ArabicPhoneUtils

object ContactRingtoneStore {
    private const val PREFS_NAME = "alhatef_contact_ringtones"

    private fun keyFor(phoneNumber: String): String {
        val digits = ArabicPhoneUtils.digitsOnly(phoneNumber)
        return if (digits.length >= 9) digits.takeLast(9) else digits.ifBlank { phoneNumber.trim() }
    }

    fun getRingtoneUri(context: Context, phoneNumber: String): String {
        if (phoneNumber.isBlank()) return ""
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(keyFor(phoneNumber), "").orEmpty()
    }

    fun setRingtoneUri(context: Context, phoneNumber: String, uri: String) {
        if (phoneNumber.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (uri.isBlank()) {
            prefs.edit().remove(keyFor(phoneNumber)).apply()
        } else {
            prefs.edit().putString(keyFor(phoneNumber), uri).apply()
        }
    }
}
