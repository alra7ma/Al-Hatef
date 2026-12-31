package com.example.system

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

internal fun smsAddressKey(address: String): String {
    val trimmed = address.trim()
    if (trimmed.isEmpty()) return ""
    if (trimmed.any { it.isLetter() }) {
        return trimmed.lowercase(Locale.ROOT)
    }
    val digits = ArabicPhoneUtils.digitsOnly(trimmed)
    return when {
        digits.length >= 9 -> digits.takeLast(9)
        digits.isNotEmpty() -> digits
        else -> trimmed.lowercase(Locale.ROOT)
    }
}

class WapPushDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    SmsDeliverReceiver.CHANNEL_ID,
                    "الرسائل النصية SMS",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "إشعارات الرسائل النصية والوسائط الواردة"
                },
            )
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, "MESSAGES")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pi = PendingIntent.getActivity(
            context,
            MMS_NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, SmsDeliverReceiver.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phone)
            .setContentTitle("وصلت رسالة وسائط (MMS)")
            .setContentText("عرض رسائل الوسائط غير مدعوم حالياً داخل التطبيق — يرجى فتح تطبيق الرسائل لدى المشغّل.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("وصلت رسالة وسائط (MMS). عرض محتوى الوسائط غير مدعوم حالياً داخل التطبيق، يمكنك عرضها عبر خدمة/تطبيق المشغّل."),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm.notify(MMS_NOTIF_ID, notif) }
    }

    companion object {
        private const val MMS_NOTIF_ID = 7400
    }
}

class SmsSentStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SMS_SENT_STATUS) return
        val status = resultCode
        val uriString = intent.getStringExtra(EXTRA_SMS_URI).orEmpty()
        val address = intent.getStringExtra(EXTRA_SMS_ADDRESS).orEmpty()
        val body = intent.getStringExtra(EXTRA_SMS_BODY).orEmpty()
        val isLastPart = intent.getBooleanExtra(EXTRA_IS_LAST_PART, true)
        val appCtx = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_500L) {
                    val uri = uriString.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    if (status == Activity.RESULT_OK) {
                        if (isLastPart && uri != null) {
                            runCatching {
                                val cv = ContentValues().apply { put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT) }
                                appCtx.contentResolver.update(uri, cv, null, null)
                            }
                            SmsEvents.notifyChanged()
                        }
                    } else {
                        if (uri != null) {
                            runCatching {
                                val cv = ContentValues().apply { put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_FAILED) }
                                appCtx.contentResolver.update(uri, cv, null, null)
                            }
                        }
                        showFailedNotification(appCtx, address, body, status)
                        SmsEvents.notifyChanged()
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun showFailedNotification(context: Context, address: String, body: String, code: Int) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    SmsDeliverReceiver.CHANNEL_ID,
                    "الرسائل النصية SMS",
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
        }
        val reason = when (code) {
            SmsManager.RESULT_ERROR_NO_SERVICE -> "لا توجد تغطية شبكة"
            SmsManager.RESULT_ERROR_RADIO_OFF -> "الشبكة متوقفة (وضع الطيران)"
            SmsManager.RESULT_ERROR_NULL_PDU -> "خطأ في صيغة الرسالة"
            SmsManager.RESULT_ERROR_GENERIC_FAILURE -> "تعذّر الإرسال من الشبكة"
            else -> "فشل إرسال الرسالة"
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, "MESSAGES")
            if (address.isNotBlank()) putExtra(SmsDeliverReceiver.EXTRA_SMS_ADDRESS, address)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val notifId = ((address.hashCode() and 0x0FFFFFFF) + 20_000)
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = if (address.isNotBlank()) "تعذّر إرسال الرسالة إلى $address" else "تعذّر إرسال الرسالة"
        val text = if (body.isNotBlank()) "$reason • $body" else reason
        val notif = NotificationCompat.Builder(context, SmsDeliverReceiver.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_phone)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm.notify(notifId, notif) }
    }

    companion object {
        const val ACTION_SMS_SENT_STATUS = "com.example.ACTION_SMS_SENT_STATUS"
        const val EXTRA_SMS_URI = "extra_sms_uri"
        const val EXTRA_SMS_ADDRESS = "extra_sms_address"
        const val EXTRA_SMS_BODY = "extra_sms_body"
        const val EXTRA_IS_LAST_PART = "extra_is_last_part"
    }
}
