package com.example.data.repository

import android.content.ContentProviderOperation
import android.content.Context
import android.provider.CallLog
import android.provider.ContactsContract
import com.example.data.local.AlHatefDao
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BlockedRuleEntity
import com.example.data.local.CallLogFlagEntity
import com.example.data.local.CallNoteEntity
import com.example.data.local.CallScriptEntity
import com.example.data.local.CampaignItemEntity
import com.example.data.local.ContactMetaEntity
import com.example.data.local.EmergencyCardEntity
import com.example.data.local.LocalContactEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SpeedDialEntity
import com.example.data.local.UssdCodeEntity
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntry
import com.example.data.model.CallStats
import com.example.data.model.ContactEntry
import com.example.data.model.CrmStage
import com.example.data.model.PhoneNumberItem
import com.example.util.ArabicPhoneUtils
import com.example.util.TelecomHelper
import com.example.util.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Calendar

class PhoneRepository(
    private val context: Context,
    val dao: AlHatefDao,
    private val telecomHelper: TelecomHelper,
) {

    suspend fun seedDefaultsIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.countQuickReplies() == 0) {
            dao.insertQuickReplies(
                listOf(
                    QuickReplyEntity(title = "سأتصل بك لاحقاً", body = "أنا مشغول الآن، سأعاود الاتصال بك في أقرب وقت إن شاء الله.", category = "عام", isDefault = true),
                    QuickReplyEntity(title = "أنا في اجتماع", body = "أنا حالياً في اجتماع، يمكنك إرسال رسالة وسأرد عليك فور انتهائي.", category = "عمل", isDefault = true),
                    QuickReplyEntity(title = "أنا أقود الآن", body = "أنا أقود السيارة حالياً، سأتواصل معك بمجرد وصولي.", category = "قيادة", isDefault = true),
                    QuickReplyEntity(title = "في الصلاة", body = "أنا في الصلاة الآن، سأعاود الاتصال بك بعد قليل.", category = "شخصي", isDefault = true),
                    QuickReplyEntity(title = "أرسل رسالة", body = "لا أستطيع الرد على المكالمات حالياً، فضلاً أرسل لي رسالة هنا أو على واتساب.", category = "عام", isDefault = false),
                    QuickReplyEntity(title = "متابعة عميل", body = "أهلاً {name}، شكراً لتواصلك معنا. سأراجع تفاصيل طلبك وأعاود الاتصال بك اليوم.", category = "أعمال", isDefault = false),
                    QuickReplyEntity(title = "Call you back", body = "Sorry, I can't talk right now. I'll call you back shortly.", category = "عام", language = "en", isDefault = false),
                )
            )
        }
        if (dao.countUssdCodes() == 0) {
            dao.insertUssdCodes(
                listOf(
                    UssdCodeEntity(title = "الاستعلام عن الرصيد", code = "*868*1#", carrier = "فودافون مصر", description = "عرض الرصيد المتبقي"),
                    UssdCodeEntity(title = "معرفة رقمي", code = "*878#", carrier = "فودافون مصر", description = "إظهار رقم الخط"),
                    UssdCodeEntity(title = "باقات فليكس", code = "*880#", carrier = "فودافون مصر", description = "إدارة الباقة والمتبقي"),
                    UssdCodeEntity(title = "الاستعلام عن الرصيد", code = "*555#", carrier = "إي آند / اتصالات", description = "معرفة الرصيد الحالي"),
                    UssdCodeEntity(title = "معرفة الرصيد", code = "*100*3#", carrier = "أورنج مصر", description = "عرض الرصيد"),
                    UssdCodeEntity(title = "استعلام الرصيد", code = "*550#", carrier = "WE مصر", description = "معرفة الرصيد والدقائق"),
                    UssdCodeEntity(title = "استعلام الرصيد", code = "*166#", carrier = "STC السعودية", description = "عرض الرصيد المتبقي"),
                    UssdCodeEntity(title = "إلغاء تحويل المكالمات", code = "##002#", carrier = "عام", description = "إلغاء جميع تحويلات المكالمات"),
                    UssdCodeEntity(title = "معرفة رقم IMEI", code = "*#06#", carrier = "عام", description = "إظهار الرقم التسلسلي للهاتف"),
                )
            )
        }
        if (dao.countAutomationRules() == 0) {
            dao.insertAutomationRules(
                listOf(
                    AutomationRuleEntity(title = "هدوء وقت النوم للعائلة فقط", triggerType = "TIME_WINDOW", triggerValue = "23:00-07:00", actionType = "SILENCE_EXCEPT_FAMILY", actionValue = "كتم غير العائلة والمفضلة", isEnabled = false),
                    AutomationRuleEntity(title = "ساعات العمل على الشريحة 2", triggerType = "GROUP", triggerValue = "عمل", actionType = "USE_SIM2", actionValue = "استخدام SIM 2 تلقائياً", isEnabled = false),
                    AutomationRuleEntity(title = "فلاش الكاميرا للمفضلة فقط", triggerType = "GROUP", triggerValue = "المفضلة", actionType = "FLASH_VIP", actionValue = "تشغيل التنبيه الضوئي", isEnabled = false),
                    AutomationRuleEntity(title = "نطق اسم المتصل عند السماعة", triggerType = "BLUETOOTH", triggerValue = "متصل", actionType = "ANNOUNCE", actionValue = "قراءة اسم المتصل صوتياً", isEnabled = false),
                    AutomationRuleEntity(title = "تذكير بمتابعة مكالمات العمل الفائتة", triggerType = "MISSED_REPEAT", triggerValue = "عمل", actionType = "REMIND", actionValue = "إضافة لمهام المعاودة", isEnabled = true),
                )
            )
        }
        if (dao.countCallScripts() == 0) {
            dao.insertCallScripts(
                listOf(
                    CallScriptEntity(title = "مكالمة متابعة عميل", body = "السلام عليكم، أتواصل معكم بخصوص طلبكم الأخير. هل الوقت مناسب لمراجعة التفاصيل وتأكيد الموعد؟", category = "مبيعات"),
                    CallScriptEntity(title = "عرض سعر / خدمة جديدة", body = "أهلاً بكم، لدينا عرض مناسب لاحتياجاتكم هذا الأسبوع. أستطيع إرسال التفاصيل كاملة عبر واتساب الآن.", category = "مبيعات"),
                    CallScriptEntity(title = "تأكيد موعد", body = "تحية طيبة، أؤكد معكم موعدنا المحدد غداً إن شاء الله. هل يوجد أي تعديل مطلوب؟", category = "تنظيم"),
                )
            )
        }
        dao.purgeExpiredLocalContacts(System.currentTimeMillis())
    }

    suspend fun loadSystemContacts(): List<ContactEntry> = withContext(Dispatchers.IO) {
        if (!telecomHelper.hasContactsPermission()) return@withContext emptyList()
        val map = LinkedHashMap<Long, MutableContactBuilder>()
        val ctx = currentCoroutineContext()
        suspendRunCatching {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.TYPE,
                ContactsContract.CommonDataKinds.Phone.LABEL,
                ContactsContract.CommonDataKinds.Phone.IS_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
                ContactsContract.CommonDataKinds.Phone.STARRED,
            )
            context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val typeCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.TYPE)
                val labelCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LABEL)
                val primaryCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.IS_PRIMARY)
                val superPrimaryCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY)
                val photoCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val thumbCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                val starCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.STARRED)
                var rowIdx = 0
                while (cursor.moveToNext()) {
                    if ((++rowIdx and 255) == 0) ctx.ensureActive()
                    val cid = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol).orEmpty().ifBlank { "بدون اسم" }
                    val num = cursor.getString(numCol).orEmpty()
                    val typeInt = cursor.getInt(typeCol)
                    val customLabel = cursor.getString(labelCol).orEmpty().trim()
                    val isFlaggedPrimary = cursor.getInt(superPrimaryCol) == 1 || cursor.getInt(primaryCol) == 1
                    val photo = cursor.getString(photoCol)?.takeIf { it.isNotBlank() }
                        ?: cursor.getString(thumbCol)?.takeIf { it.isNotBlank() }
                    val starred = cursor.getInt(starCol) == 1
                    val typeLabel = when (typeInt) {
                        ContactsContract.CommonDataKinds.Phone.TYPE_CUSTOM -> customLabel.ifBlank { "مخصص" }
                        ContactsContract.CommonDataKinds.Phone.TYPE_HOME -> "منزل"
                        ContactsContract.CommonDataKinds.Phone.TYPE_WORK -> "عمل"
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE -> "موبايل"
                        ContactsContract.CommonDataKinds.Phone.TYPE_WORK_MOBILE -> "عمل (موبايل)"
                        ContactsContract.CommonDataKinds.Phone.TYPE_MAIN -> "رئيسي"
                        ContactsContract.CommonDataKinds.Phone.TYPE_FAX_HOME,
                        ContactsContract.CommonDataKinds.Phone.TYPE_FAX_WORK -> "فاكس"
                        else -> customLabel.ifBlank { "أخرى" }
                    }
                    val builder = map.getOrPut(cid) {
                        MutableContactBuilder(
                            id = cid,
                            displayName = name,
                            photoUri = photo,
                            isStarred = starred,
                        )
                    }
                    val cleaned = ArabicPhoneUtils.cleanDialInput(num)
                    if (cleaned.isNotBlank()) {
                        val existingIdx = builder.numbers.indexOfFirst { ArabicPhoneUtils.numbersMatch(it.number, cleaned) }
                        if (existingIdx < 0) {
                            builder.numbers += PhoneNumberItem(cleaned, typeLabel, isFlaggedPrimary)
                        } else if (isFlaggedPrimary && !builder.numbers[existingIdx].isPrimary) {
                            builder.numbers[existingIdx] = builder.numbers[existingIdx].copy(isPrimary = true)
                        }
                    }
                }
            }
        }
        map.values.mapNotNull { b ->
            if (b.numbers.isEmpty()) return@mapNotNull null
            val sortedNumbers = b.numbers
                .sortedByDescending { it.isPrimary }
                .let { list ->
                    if (list.any { it.isPrimary }) list
                    else list.mapIndexed { idx, item -> if (idx == 0) item.copy(isPrimary = true) else item }
                }
            val first = sortedNumbers.first().number
            ContactEntry(
                id = b.id,
                displayName = b.displayName,
                primaryNumber = first,
                numbers = sortedNumbers,
                photoUri = b.photoUri,
                isStarred = b.isStarred,
            )
        }
    }

    suspend fun loadSystemCallLogs(): List<CallLogEntry> = withContext(Dispatchers.IO) {
        if (!telecomHelper.hasCallLogPermission()) return@withContext emptyList()
        var result = ArrayList<CallLogEntry>(0)
        val sims = telecomHelper.getSimCards()
        val simSlotCache = HashMap<String, Int>(8)
        val countryCache = HashMap<String, com.example.data.model.CountryCodeEntry>(512)
        val ctx = currentCoroutineContext()
        suspendRunCatching {
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION,
                CallLog.Calls.PHONE_ACCOUNT_ID,
            )
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                result = ArrayList(1024)
                val idCol = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numCol = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameCol = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeCol = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durCol = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                val accCol = cursor.getColumnIndexOrThrow(CallLog.Calls.PHONE_ACCOUNT_ID)
                var count = 0
                while (cursor.moveToNext() && count < MAX_CALL_LOG_ENTRIES) {
                    count++
                    if ((count and 1023) == 0) ctx.ensureActive()
                    val id = cursor.getLong(idCol)
                    val num = cursor.getString(numCol).orEmpty()
                    val name = cursor.getString(nameCol)
                    val type = cursor.getInt(typeCol)
                    val date = cursor.getLong(dateCol)
                    val dur = cursor.getLong(durCol).coerceAtLeast(0L)
                    val accId = cursor.getString(accCol).orEmpty()
                    val slot = simSlotCache.getOrPut(accId) {
                        val exact = sims.indexOfFirst { it.subscriptionId >= 0 && accId == it.subscriptionId.toString() }
                        val idx = if (exact >= 0) exact else sims.indexOfFirst {
                            it.subscriptionId >= 10 && accId.contains(it.subscriptionId.toString())
                        }
                        if (idx >= 0) sims[idx].slot else 0
                    }
                    val direction = when (type) {
                        CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                        CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                        CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
                        CallLog.Calls.BLOCKED_TYPE -> CallDirection.BLOCKED
                        CallLog.Calls.VOICEMAIL_TYPE -> CallDirection.INCOMING
                        CallLog.Calls.ANSWERED_EXTERNALLY_TYPE -> CallDirection.INCOMING
                        else -> CallDirection.INCOMING
                    }
                    val cachedCountry = countryCache[num]
                    val country = when {
                        cachedCountry === NO_COUNTRY_SENTINEL -> null
                        cachedCountry != null -> cachedCountry
                        else -> ArabicPhoneUtils.detectCountry(num).also { detected ->
                            if (countryCache.size < 4096) countryCache[num] = detected ?: NO_COUNTRY_SENTINEL
                        }
                    }
                    result.add(
                        CallLogEntry(
                            id = id,
                            number = num.ifBlank { "رقم مخفي" },
                            cachedName = name?.takeIf { it.isNotBlank() },
                            direction = direction,
                            timestamp = date,
                            durationSec = dur,
                            simSlot = slot,
                            countryName = country?.nameAr.orEmpty(),
                            countryFlag = country?.flag.orEmpty(),
                        )
                    )
                }
            }
        }
        result
    }

    suspend fun deleteSystemCallLogById(id: Long): Boolean = withContext(Dispatchers.IO) {
        if (!telecomHelper.hasPermission(android.Manifest.permission.WRITE_CALL_LOG)) return@withContext false
        runCatching {
            context.contentResolver.delete(CallLog.Calls.CONTENT_URI, "${CallLog.Calls._ID} = ?", arrayOf(id.toString())) > 0
        }.getOrDefault(false)
    }

    suspend fun clearAllSystemCallLogs(): Boolean = withContext(Dispatchers.IO) {
        if (!telecomHelper.hasPermission(android.Manifest.permission.WRITE_CALL_LOG)) return@withContext false
        runCatching {
            context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null) >= 0
        }.getOrDefault(false)
    }

    suspend fun insertSystemContact(
        name: String, phone: String, email: String = "", org: String = "",
        jobTitle: String = "", address: String = "", birthday: String = "",
    ): Boolean =
        withContext(Dispatchers.IO) {
            if (!telecomHelper.hasPermission(android.Manifest.permission.WRITE_CONTACTS)) return@withContext false
            runCatching {
                val ops = arrayListOf<ContentProviderOperation>()
                ops += ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
                ops += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
                    .build()
                ops += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    .build()
                if (email.isNotBlank()) {
                    ops += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, email)
                        .build()
                }
                if (org.isNotBlank() || jobTitle.isNotBlank()) {
                    ops += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Organization.COMPANY, org)
                        .withValue(ContactsContract.CommonDataKinds.Organization.TITLE, jobTitle)
                        .build()
                }
                if (address.isNotBlank()) {
                    ops += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS, address)
                        .build()
                }
                if (birthday.isNotBlank()) {
                    ops += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Event.START_DATE, birthday)
                        .withValue(ContactsContract.CommonDataKinds.Event.TYPE, ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY)
                        .build()
                }
                context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                true
            }.getOrDefault(false)
        }

    fun computeStats(logs: List<CallLogEntry>, homeCode: String): CallStats {
        if (logs.isEmpty()) return CallStats()
        var incoming = 0
        var outgoing = 0
        var missed = 0
        var blocked = 0
        var intl = 0
        var totalDur = 0L
        var sim1Dur = 0L
        var sim2Dur = 0L
        var prevMonthDur = 0L
        val weekly = IntArray(7)
        val hourly = IntArray(24)
        val byContact = HashMap<String, ContactAcc>()
        val intlCache = HashMap<String, Boolean>(512)

        val now = Calendar.getInstance()
        val curMonth = now.get(Calendar.MONTH)
        val curYear = now.get(Calendar.YEAR)
        val cal = Calendar.getInstance()

        for (entry in logs) {
            when (entry.direction) {
                CallDirection.INCOMING -> incoming++
                CallDirection.OUTGOING -> outgoing++
                CallDirection.MISSED -> missed++
                CallDirection.REJECTED, CallDirection.BLOCKED -> blocked++
            }
            val isIntl = intlCache.getOrElse(entry.number) {
                ArabicPhoneUtils.isInternationalNumber(entry.number, homeCode).also {
                    if (intlCache.size < 4096) intlCache[entry.number] = it
                }
            }
            if (isIntl) intl++
            val safeDur = entry.durationSec.coerceAtLeast(0L)
            totalDur += safeDur
            if (entry.simSlot == 1) sim1Dur += safeDur
            if (entry.simSlot == 2) sim2Dur += safeDur

            cal.timeInMillis = entry.timestamp
            val dayIdx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
            weekly[dayIdx]++
            hourly[cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)]++

            val m = cal.get(Calendar.MONTH)
            val y = cal.get(Calendar.YEAR)
            if ((y == curYear && m == curMonth - 1) || (curMonth == 0 && y == curYear - 1 && m == 11)) {
                prevMonthDur += safeDur
            }

            val label = entry.cachedName?.takeIf { it.isNotBlank() } ?: entry.number
            val acc = byContact.getOrPut(label) { ContactAcc() }
            acc.count++
            acc.duration += safeDur
        }

        val top = byContact.entries
            .sortedByDescending { it.value.count }
            .take(10)
            .map { it.key to (it.value.count to it.value.duration) }

        val denom = (incoming + missed).coerceAtLeast(1)
        val answerRate = ((incoming * 100) / denom).coerceIn(0, 100)

        return CallStats(
            totalCalls = logs.size,
            incomingCalls = incoming,
            outgoingCalls = outgoing,
            missedCalls = missed,
            blockedCalls = blocked,
            totalDurationSec = totalDur,
            sim1DurationSec = sim1Dur,
            sim2DurationSec = sim2Dur,
            internationalCalls = intl,
            weeklyCounts = weekly.toList(),
            hourlyCounts = hourly.toList(),
            topContacts = top,
            prevMonthDurationSec = prevMonthDur,
            answeredRatePercent = answerRate,
        )
    }

    fun findDuplicateContacts(contacts: List<ContactEntry>): List<List<ContactEntry>> {
        val byDigits = mutableMapOf<String, MutableList<ContactEntry>>()
        contacts.forEach { c ->
            val key = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
            if (key.length >= 7) {
                byDigits.getOrPut(key) { mutableListOf() }.add(c)
            }
        }
        return byDigits.values.filter { it.size > 1 }
    }

    fun mergeWithMeta(
        systemContacts: List<ContactEntry>,
        localContacts: List<LocalContactEntity>,
        metaList: List<ContactMetaEntity>,
    ): List<ContactEntry> {
        val metaMap = HashMap<String, ContactMetaEntity>(metaList.size)
        for (m in metaList) {
            val k = ArabicPhoneUtils.digitsOnly(m.normalizedNumber).takeLast(9)
            if (k.isNotEmpty()) {
                val prev = metaMap[k]
                if (prev == null || m.updatedAt >= prev.updatedAt) metaMap[k] = m
            }
        }
        val localMapped = localContacts.map { lc ->
            val nums = buildList {
                add(PhoneNumberItem(lc.phoneNumber, "موبايل", true))
                if (lc.secondaryNumber.isNotBlank()) add(PhoneNumberItem(lc.secondaryNumber, "بديل", false))
            }
            ContactEntry(
                id = -lc.id, // negative ID distinguishes local contacts cleanly
                displayName = lc.displayName,
                primaryNumber = lc.phoneNumber,
                numbers = nums,
                photoUri = lc.photoUri,
                isStarred = lc.isStarred,
                email = lc.email,
                organization = lc.organization,
                jobTitle = lc.jobTitle,
                address = lc.address,
                birthday = lc.birthday,
                notes = lc.notes,
                isLocalOnly = true,
                customTag = lc.tag,
            )
        }
        return (systemContacts + localMapped).map { c ->
            val key = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
            val meta = if (key.isNotEmpty()) metaMap[key] else null
            if (meta != null) {
                c.copy(
                    customTag = meta.customTag.ifBlank { c.customTag },
                    notes = meta.notes.ifBlank { c.notes },
                    preferredSim = meta.preferredSim,
                    crmStage = runCatching { CrmStage.valueOf(meta.crmStage) }.getOrDefault(CrmStage.NONE),
                    dealValue = meta.dealValue,
                    rating = meta.rating,
                    organization = meta.company.ifBlank { c.organization },
                    jobTitle = meta.jobTitle.ifBlank { c.jobTitle },
                    birthday = meta.birthday.ifBlank { c.birthday },
                    isArchived = meta.isArchived,
                    isVaulted = meta.isVaulted,
                    isEmergencyAllowed = meta.isEmergencyAllowed,
                    isLocked = meta.isLocked,
                    periodicDays = meta.periodicContactDays,
                )
            } else c
        }.sortedBy { it.displayName }
    }

    private class ContactAcc(var count: Int = 0, var duration: Long = 0L)

    private data class MutableContactBuilder(
        val id: Long,
        val displayName: String,
        val photoUri: String?,
        val isStarred: Boolean,
        val numbers: MutableList<PhoneNumberItem> = mutableListOf(),
    )

    companion object {
        const val MAX_CALL_LOG_ENTRIES = 100_000
        private val NO_COUNTRY_SENTINEL = com.example.data.model.CountryCodeEntry("", "", "", 0.0, "")
    }
}
