package com.example.data.prefs

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.util.ArabicPhoneUtils
import java.util.concurrent.Executors

object ContactRingtoneStore {
    private const val PREFS_NAME = "alhatef_contact_ringtones"
    private val syncExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "contact-ringtone-sync").apply { isDaemon = true }
    }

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
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (uri.isBlank()) {
            prefs.edit().remove(keyFor(phoneNumber)).apply()
        } else {
            prefs.edit().putString(keyFor(phoneNumber), uri).apply()
        }
        syncExecutor.execute { syncToSystemContact(appCtx, phoneNumber, uri) }
    }

    private fun syncToSystemContact(context: Context, phoneNumber: String, uri: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        runCatching {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber),
            )
            context.contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup.CONTACT_ID),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val contactId = cursor.getLong(0)
                    val contactUri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId.toString())
                    val values = ContentValues().apply {
                        if (uri.isBlank()) putNull(ContactsContract.Contacts.CUSTOM_RINGTONE)
                        else put(ContactsContract.Contacts.CUSTOM_RINGTONE, uri)
                    }
                    context.contentResolver.update(contactUri, values, null, null)
                }
            }
        }
    }
}
