package com.example.util

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.data.model.SimInfo
import kotlinx.coroutines.delay
import java.util.Locale

class TelecomHelper(private val context: Context) {

    private var toneGenerator: ToneGenerator? = null
    private val ttsLock = Any()
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingTtsText: String? = null
    private var cachedTorchCameraId: String? = null
    private var torchLookedUp = false
    private var cachedVibrator: Vibrator? = null
    private var vibratorLookedUp = false

    fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun hasContactsPermission(): Boolean = hasPermission(Manifest.permission.READ_CONTACTS)
    fun hasCallLogPermission(): Boolean = hasPermission(Manifest.permission.READ_CALL_LOG)
    fun hasCallPhonePermission(): Boolean = hasPermission(Manifest.permission.CALL_PHONE)
    fun hasCameraPermission(): Boolean = hasPermission(Manifest.permission.CAMERA)
    fun hasNotificationsPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasPermission(Manifest.permission.POST_NOTIFICATIONS)

    fun isDefaultDialer(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            rm?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            val tm = context.getSystemService(TelecomManager::class.java)
            tm?.defaultDialerPackage == context.packageName
        }
    }

    fun isCallScreeningHolder(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
        } else false

    fun createRequestDefaultDialerIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                rm.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else null
        } else {
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
            }
        }
    }

    fun createRequestCallScreeningIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            } else null
        } else null
    }

    fun isDefaultSmsApp(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            android.provider.Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
        }

    fun createRequestDefaultSmsIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_SMS)) {
                rm.createRequestRoleIntent(RoleManager.ROLE_SMS)
            } else null
        } else {
            Intent(android.provider.Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
                putExtra(android.provider.Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
            }
        }
    }

    fun hasSmsPermissions(): Boolean =
        hasPermission(Manifest.permission.READ_SMS) && hasPermission(Manifest.permission.SEND_SMS)

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun getSimCards(): List<SimInfo> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return listOf(
                SimInfo(1, "الشريحة 1", "غير مفعّلة"),
                SimInfo(2, "الشريحة 2", "غير مفعّلة"),
            )
        }
        return try {
            val sm = context.getSystemService(SubscriptionManager::class.java)
            val list = sm?.activeSubscriptionInfoList.orEmpty()
            if (list.isEmpty()) {
                listOf(SimInfo(1, "الشريحة 1", "الشبكة الأساسية"))
            } else {
                list.mapIndexed { idx, info ->
                    val simNumber = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val hasPhoneNumPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.READ_PHONE_NUMBERS,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPhoneNumPerm) {
                            try {
                                sm.getPhoneNumber(info.subscriptionId)
                            } catch (_: SecurityException) {
                                ""
                            }
                        } else ""
                    } else {
                        @Suppress("DEPRECATION")
                        info.number.orEmpty()
                    }
                    SimInfo(
                        slot = info.simSlotIndex + 1,
                        displayName = info.displayName?.toString().orEmpty().ifBlank { "الشريحة ${idx + 1}" },
                        carrierName = info.carrierName?.toString().orEmpty(),
                        number = simNumber,
                        subscriptionId = info.subscriptionId,
                    )
                }
            }
        } catch (_: SecurityException) {
            listOf(SimInfo(1, "الشريحة 1", "غير متاح"))
        } catch (_: Exception) {
            listOf(SimInfo(1, "الشريحة 1", "غير متاح"))
        }
    }

    fun placeCall(rawNumber: String, simSlot: Int = 0): Boolean {
        if (!ArabicPhoneUtils.isDialableAddress(rawNumber)) {
            Toast.makeText(context, "هذا المرسل لا يحتوي على رقم هاتف قابل للاتصال", Toast.LENGTH_SHORT).show()
            return false
        }
        val cleaned = ArabicPhoneUtils.cleanDialInput(rawNumber)
        if (cleaned.isBlank()) return false
        val uri = "tel:${Uri.encode(cleaned)}".toUri()
        return try {
            val canDirectCall = hasCallPhonePermission()
            val intent = Intent(if (canDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (canDirectCall && simSlot in 1..2) {
                    val handle = findPhoneAccountHandle(simSlot)
                    if (handle != null) {
                        putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
                    }
                }
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر بدء الاتصال بهذا الرقم", Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun findPhoneAccountHandle(simSlot: Int): PhoneAccountHandle? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return null
        return runCatching {
            val tm = context.getSystemService(TelecomManager::class.java) ?: return null
            val handles = tm.callCapablePhoneAccounts
            val subInfo = context.getSystemService(SubscriptionManager::class.java)
                ?.activeSubscriptionInfoList?.firstOrNull { it.simSlotIndex + 1 == simSlot }
            if (subInfo != null) {
                val subId = subInfo.subscriptionId.takeIf { it >= 0 }?.toString()
                val iccId = subInfo.iccId.orEmpty()
                handles.firstOrNull { (subId != null && it.id == subId) || (iccId.isNotBlank() && it.id.contains(iccId)) }
                    ?: handles.getOrNull((simSlot - 1).coerceAtLeast(0))
            } else {
                handles.getOrNull((simSlot - 1).coerceAtLeast(0))
            }
        }.getOrNull()
    }

    fun openSms(number: String, body: String = "", simSlot: Int = 0) {
        if (!ArabicPhoneUtils.isSmsReplyableAddress(number)) {
            Toast.makeText(context, "لا يمكن الرد برسالة نصية على هذا المرسل", Toast.LENGTH_SHORT).show()
            return
        }
        val cleaned = ArabicPhoneUtils.cleanDialInput(number)
        val intent = Intent(Intent.ACTION_SENDTO, "smsto:${Uri.encode(cleaned)}".toUri()).apply {
            if (body.isNotBlank()) putExtra("sms_body", body)
            attachSmsSimExtras(this, simSlot)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "لا يوجد تطبيق رسائل متاح", Toast.LENGTH_SHORT).show() }
    }

    fun openGroupSms(numbers: List<String>, body: String = "", simSlot: Int = 0) {
        val cleaned = numbers.map { ArabicPhoneUtils.cleanDialInput(it) }.filter { it.isNotBlank() }.distinct()
        if (cleaned.isEmpty()) {
            Toast.makeText(context, "لا توجد أرقام في هذه المجموعة", Toast.LENGTH_SHORT).show()
            return
        }
        val joined = cleaned.joinToString(";")
        val intent = Intent(Intent.ACTION_SENDTO, "smsto:${Uri.encode(joined)}".toUri()).apply {
            if (body.isNotBlank()) putExtra("sms_body", body)
            attachSmsSimExtras(this, simSlot)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "لا يوجد تطبيق رسائل متاح", Toast.LENGTH_SHORT).show() }
    }

    private fun attachSmsSimExtras(intent: Intent, simSlot: Int) {
        if (simSlot !in 1..2) return
        val slotIndex = simSlot - 1
        val simInfo = getSimCards().firstOrNull { it.slot == simSlot }
        val subId = simInfo?.subscriptionId ?: -1
        intent.putExtra("com.android.phone.extra.slot", slotIndex)
        intent.putExtra("sim_slot", slotIndex)
        intent.putExtra("slot_id", slotIndex)
        intent.putExtra("simSlot", slotIndex)
        if (subId >= 0) {
            intent.putExtra("subscription_id", subId)
            intent.putExtra("android.telephony.extra.SUBSCRIPTION_INDEX", subId)
            intent.putExtra("sms_sub_id", subId)
        }
    }

    fun openWhatsApp(number: String, message: String = "", business: Boolean = false) {
        val d = ArabicPhoneUtils.digitsOnly(number)
        if (d.length < 7) {
            Toast.makeText(context, "الرقم غير صالح لواتساب", Toast.LENGTH_SHORT).show()
            return
        }
        val intl = ArabicPhoneUtils.buildWhatsAppUrl(number, message).substringAfter("https://wa.me/")
        val pkg = if (business) "com.whatsapp.w4b" else "com.whatsapp"
        val directUri = if (message.isNotBlank()) {
            "whatsapp://send?phone=${intl.substringBefore("?")}&text=${Uri.encode(message)}".toUri()
        } else {
            "whatsapp://send?phone=${intl.substringBefore("?")}".toUri()
        }
        val direct = Intent(Intent.ACTION_VIEW, directUri).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(direct) }.isSuccess) return
        val fallbackUrl = ArabicPhoneUtils.buildWhatsAppUrl(number, message)
        val started = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUrl.toUri()).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
        if (!started) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                Toast.makeText(context, "تطبيق واتساب غير مثبت", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openTelegram(number: String) {
        val d = ArabicPhoneUtils.normalizeNumberForMatch(number)
        if (d.count(Char::isDigit) < 7) { Toast.makeText(context, "الرقم غير صالح لتيليجرام", Toast.LENGTH_SHORT).show(); return }
        val cleanPhone = d.removePrefix("+")
        val direct = Intent(Intent.ACTION_VIEW, "tg://resolve?phone=${Uri.encode(cleanPhone)}".toUri()).apply {
            setPackage("org.telegram.messenger")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(direct) }.isSuccess) return
        val url = "https://t.me/${Uri.encode(d)}"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(context, "تطبيق تيليجرام غير مثبت", Toast.LENGTH_SHORT).show()
        }
    }

    fun openEmail(email: String) {
        val trimmed = email.trim()
        if (trimmed.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_SENDTO, "mailto:${Uri.encode(trimmed)}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(context, "لا يوجد تطبيق بريد متاح", Toast.LENGTH_SHORT).show()
        }
    }

    fun openMaps(address: String) {
        if (address.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, "geo:0,0?q=${Uri.encode(address)}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(context, "تعذر فتح الخرائط", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareText(title: String, content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readClipboardPhone(): String? {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        val text = clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        return ArabicPhoneUtils.looksLikePhoneNumber(text)
    }

    fun readAllClipboardPhones(): List<String> {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return emptyList()
        val clip = cm.primaryClip ?: return emptyList()
        if (clip.itemCount == 0) return emptyList()
        val text = clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        return ArabicPhoneUtils.extractAllPhoneNumbers(text)
    }

    fun getRingerMode(): Int {
        return runCatching {
            val am = context.getSystemService(AudioManager::class.java)
            am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
    }

    fun setRingerMode(mode: Int): Boolean {
        val nm = context.getSystemService(android.app.NotificationManager::class.java)
        if (mode == AudioManager.RINGER_MODE_SILENT && nm != null && !nm.isNotificationPolicyAccessGranted) {
            openDndSettings()
            return false
        }
        return runCatching {
            val am = context.getSystemService(AudioManager::class.java) ?: return false
            am.ringerMode = mode
            true
        }.getOrDefault(false)
    }

    fun openDndSettings() {
        runCatching {
            val intent = Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "تعذر فتح إعدادات عدم الإزعاج", Toast.LENGTH_SHORT).show()
        }
    }

    fun playDtmfTone(symbol: Char, enabled: Boolean) {
        if (!enabled) return
        val tone = when (symbol) {
            '0' -> ToneGenerator.TONE_DTMF_0
            '1' -> ToneGenerator.TONE_DTMF_1
            '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3
            '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5
            '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7
            '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        runCatching {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, 55)
            }
            toneGenerator?.startTone(tone, 80)
        }
    }

    fun vibrateTap(enabled: Boolean, strong: Boolean = false) {
        if (!enabled) return
        runCatching {
            if (!vibratorLookedUp) {
                vibratorLookedUp = true
                cachedVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
            }
            val vib = cachedVibrator ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ms = if (strong) 45L else 18L
                vib.vibrate(VibrationEffect.createOneShot(ms, if (strong) VibrationEffect.DEFAULT_AMPLITUDE else 95))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(if (strong) 45L else 18L)
            }
        }
    }

    private fun resolveTorchCameraId(cm: CameraManager): String? {
        if (!torchLookedUp) {
            val found = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            cachedTorchCameraId = found
            torchLookedUp = true
        }
        return cachedTorchCameraId
    }

    suspend fun blinkFlash(times: Int = 3) {
        val cm = context.getSystemService(CameraManager::class.java) ?: return
        val camId = runCatching { resolveTorchCameraId(cm) }.getOrNull() ?: return
        try {
            repeat(times) {
                runCatching { cm.setTorchMode(camId, true) }
                delay(180)
                runCatching { cm.setTorchMode(camId, false) }
                delay(180)
            }
        } finally {
            runCatching { cm.setTorchMode(camId, false) }
        }
    }

    fun setTorch(on: Boolean): Boolean = runCatching {
        val cm = context.getSystemService(CameraManager::class.java) ?: return false
        val camId = resolveTorchCameraId(cm) ?: return false
        cm.setTorchMode(camId, on)
        true
    }.getOrDefault(false)

    private var pendingTtsRate = 1.0f
    private var pendingTtsPitch = 1.0f

    fun speakArabic(
        text: String,
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
    ) = synchronized(ttsLock) {
        val safeRate = speechRate.coerceIn(0.5f, 2.0f)
        val safePitch = pitch.coerceIn(0.5f, 2.0f)
        if (tts == null) {
            pendingTtsText = text
            pendingTtsRate = safeRate
            pendingTtsPitch = safePitch
            tts = TextToSpeech(context.applicationContext) { status ->
                synchronized(ttsLock) {
                    ttsReady = status == TextToSpeech.SUCCESS
                    if (ttsReady) {
                        runCatching { tts?.language = Locale.forLanguageTag("ar") }
                        val queued = pendingTtsText; pendingTtsText = null
                        val r = pendingTtsRate
                        val p = pendingTtsPitch
                        if (!queued.isNullOrBlank()) {
                            runCatching {
                                tts?.setSpeechRate(r)
                                tts?.setPitch(p)
                            }
                            tts?.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "alhatef_announce")
                        }
                    } else { pendingTtsText = null; runCatching { tts?.shutdown() }; tts = null }
                }
            }
        } else if (ttsReady) {
            runCatching {
                tts?.setSpeechRate(safeRate)
                tts?.setPitch(safePitch)
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "alhatef_announce")
        } else {
            pendingTtsText = text
            pendingTtsRate = safeRate
            pendingTtsPitch = safePitch
        }
    }

    fun stopSpeaking() = synchronized(ttsLock) {
        pendingTtsText = null
        runCatching { tts?.stop() }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        synchronized(ttsLock) {
            pendingTtsText = null
            ttsReady = false
            runCatching { tts?.shutdown() }
            tts = null
        }
    }
}
