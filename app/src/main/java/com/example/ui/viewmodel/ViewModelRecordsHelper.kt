package com.example.ui.viewmodel

import android.Manifest
import com.example.data.local.AlHatefDao
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.BlockedRuleEntity
import com.example.data.local.CallLogFlagEntity
import com.example.data.local.CallNoteEntity
import com.example.data.local.CallScriptEntity
import com.example.data.local.CampaignItemEntity
import com.example.data.local.ContactMetaEntity
import com.example.data.local.CustomGroupEntity
import com.example.data.local.EmergencyCardEntity
import com.example.data.local.LocalContactEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SpeedDialEntity
import com.example.data.local.UssdCodeEntity
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntry
import com.example.data.model.CrmStage
import com.example.data.repository.PhoneRepository
import com.example.util.ArabicPhoneUtils
import com.example.util.TelecomHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ViewModelRecordsHelper(
    private val scope: CoroutineScope,
    private val dao: AlHatefDao,
    private val repo: PhoneRepository,
    private val telecom: TelecomHelper,
    private val onMessage: (String) -> Unit,
    private val onRefresh: () -> Unit,
    private val onClearSelectedContact: () -> Unit,
    private val onFilterRawLogs: (Long) -> Unit,
    private val onClearRawLogs: () -> Unit,
    private val onScheduleReminder: (ReminderEntity) -> Unit,
    private val onCancelReminder: (Long) -> Unit,
) {
    fun blockNumber(number: String, category: String, reason: String, type: String, isWhitelist: Boolean) {
        val clean = ArabicPhoneUtils.cleanDialInput(number)
        if (clean.isBlank()) return
        scope.launch {
            val dup = dao.dumpBlockedRules().any { it.pattern == clean && it.ruleType == type && it.isWhitelist == isWhitelist }
            if (dup) {
                onMessage("هذه القاعدة موجودة بالفعل")
                return@launch
            }
            dao.upsertBlockedRule(
                BlockedRuleEntity(pattern = clean, ruleType = type, category = category, reason = reason, isWhitelist = isWhitelist)
            )
            onMessage(if (isWhitelist) "تمت الإضافة للقائمة البيضاء" else "تم حظر الرقم بنجاح")
        }
    }

    fun deleteBlockRule(id: Long) {
        scope.launch {
            dao.deleteBlockedRule(id)
            onMessage("تم حذف القاعدة")
        }
    }

    fun toggleBlockRule(rule: BlockedRuleEntity) {
        scope.launch { dao.upsertBlockedRule(rule.copy(isEnabled = !rule.isEnabled)) }
    }

    fun clearBlockedEvents() {
        scope.launch {
            dao.clearBlockedEvents()
            onMessage("تم مسح سجل الحظر")
        }
    }

    fun addRegionalSpamPack(packKey: String) {
        val rulesToAdd = when (packKey) {
            "EG_MARKETING" -> listOf(
                Triple("19", "PREFIX", "خطوط ساخنة وترويج"),
                Triple("16", "PREFIX", "عروض ومبيعات"),
                Triple("022", "PREFIX", "تسويق أرضي القاهرة"),
            )
            "SA_PROMO" -> listOf(
                Triple("9200", "PREFIX", "مراكز اتصال ترويجية"),
                Triple("800", "PREFIX", "أرقام مجانية تسويقية"),
            )
            "UAE_PROMO" -> listOf(
                Triple("800", "PREFIX", "مبيعات الإمارات"),
                Triple("600", "PREFIX", "مراكز خدمات وترويج"),
            )
            "INTL_SCAM" -> listOf(
                Triple("+224", "COUNTRY", "مكالمات دولية مشبوهة"),
                Triple("+247", "COUNTRY", "مكالمات دولية مشبوهة"),
                Triple("+882", "COUNTRY", "أرقام أقمار صناعية مكلفة"),
            )
            else -> emptyList()
        }
        scope.launch {
            rulesToAdd.forEach { (pat, type, cat) ->
                dao.upsertBlockedRule(BlockedRuleEntity(pattern = pat, ruleType = type, category = cat, reason = "حزمة حماية جاهزة"))
            }
            onMessage("تمت إضافة ${rulesToAdd.size} قواعد حماية")
        }
    }

    fun addContact(
        name: String,
        phone: String,
        secondary: String,
        email: String,
        org: String,
        jobTitle: String,
        address: String,
        birthday: String,
        notes: String,
        tag: String,
        photoUri: String?,
        saveToSystem: Boolean,
        expiresInHours: Int,
    ) {
        val cleanPhone = ArabicPhoneUtils.cleanDialInput(phone)
        if (name.isBlank() || cleanPhone.isBlank()) {
            onMessage("الاسم ورقم الهاتف مطلوبان")
            return
        }
        scope.launch {
            val savedToSystem = if (saveToSystem && expiresInHours <= 0 && photoUri.isNullOrBlank() && secondary.isBlank() &&
                telecom.hasPermission(Manifest.permission.WRITE_CONTACTS)
            ) {
                repo.insertSystemContact(
                    name = name.trim(),
                    phone = cleanPhone,
                    email = email.trim(),
                    org = org.trim(),
                    jobTitle = jobTitle.trim(),
                    address = address.trim(),
                    birthday = birthday.trim(),
                )
            } else false
            if (!savedToSystem) {
                val exp = if (expiresInHours > 0) System.currentTimeMillis() + expiresInHours * 3_600_000L else 0L
                dao.upsertLocalContact(
                    LocalContactEntity(
                        displayName = name.trim(),
                        phoneNumber = cleanPhone,
                        secondaryNumber = ArabicPhoneUtils.cleanDialInput(secondary),
                        email = email.trim(),
                        organization = org.trim(),
                        jobTitle = jobTitle.trim(),
                        address = address.trim(),
                        birthday = birthday.trim(),
                        notes = notes.trim(),
                        tag = tag,
                        photoUri = photoUri,
                        expiresAt = exp,
                    )
                )
            }
            if (tag.isNotBlank() || notes.isNotBlank() || org.isNotBlank() || birthday.isNotBlank() || jobTitle.isNotBlank()) {
                val key = ArabicPhoneUtils.digitsOnly(cleanPhone).takeLast(9)
                if (key.isNotEmpty()) {
                    val prev = dao.getContactMeta(key) ?: ContactMetaEntity(normalizedNumber = key)
                    dao.upsertContactMeta(
                        prev.copy(
                            customTag = tag.ifBlank { prev.customTag },
                            notes = notes.trim().ifBlank { prev.notes },
                            company = org.trim().ifBlank { prev.company },
                            jobTitle = jobTitle.trim().ifBlank { prev.jobTitle },
                            birthday = birthday.trim().ifBlank { prev.birthday },
                            updatedAt = System.currentTimeMillis(),
                        )
                    )
                }
            }
            onRefresh()
            onMessage("تم حفظ جهة الاتصال")
        }
    }

    fun deleteLocalContact(id: Long) {
        scope.launch {
            if (id < 0) {
                dao.deleteLocalContact(-id)
                onClearSelectedContact()
                onMessage("تم حذف جهة الاتصال المحلية")
            }
        }
    }

    fun saveContactMeta(
        number: String,
        tag: String?,
        notes: String?,
        preferredSim: Int?,
        crmStage: CrmStage?,
        dealValue: String?,
        rating: Int?,
        isArchived: Boolean?,
        isVaulted: Boolean?,
        isEmergency: Boolean?,
        isLocked: Boolean?,
        birthday: String?,
        periodicDays: Int?,
    ) {
        val key = ArabicPhoneUtils.digitsOnly(number).takeLast(9)
        if (key.isEmpty()) return
        scope.launch {
            val prev = dao.getContactMeta(key) ?: ContactMetaEntity(normalizedNumber = key)
            dao.upsertContactMeta(
                prev.copy(
                    customTag = tag ?: prev.customTag,
                    notes = notes ?: prev.notes,
                    preferredSim = preferredSim ?: prev.preferredSim,
                    crmStage = crmStage?.name ?: prev.crmStage,
                    dealValue = dealValue ?: prev.dealValue,
                    rating = rating ?: prev.rating,
                    isArchived = isArchived ?: prev.isArchived,
                    isVaulted = isVaulted ?: prev.isVaulted,
                    isEmergencyAllowed = isEmergency ?: prev.isEmergencyAllowed,
                    isLocked = isLocked ?: prev.isLocked,
                    birthday = birthday ?: prev.birthday,
                    periodicContactDays = periodicDays ?: prev.periodicContactDays,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            onMessage("تم تحديث البيانات")
        }
    }

    fun toggleCallPin(log: CallLogEntry) {
        val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9).ifEmpty { "id_${log.id}" }
        scope.launch {
            val cur = dao.getCallLogFlag(key) ?: CallLogFlagEntity(key)
            dao.upsertCallLogFlag(cur.copy(isPinned = !cur.isPinned, updatedAt = System.currentTimeMillis()))
        }
    }

    fun toggleCallStar(log: CallLogEntry) {
        val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9).ifEmpty { "id_${log.id}" }
        scope.launch {
            val cur = dao.getCallLogFlag(key) ?: CallLogFlagEntity(key)
            dao.upsertCallLogFlag(cur.copy(isStarred = !cur.isStarred, updatedAt = System.currentTimeMillis()))
        }
    }

    fun markCallbackDone(log: CallLogEntry, done: Boolean) {
        val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9).ifEmpty { "id_${log.id}" }
        scope.launch {
            val cur = dao.getCallLogFlag(key) ?: CallLogFlagEntity(key)
            dao.upsertCallLogFlag(cur.copy(callbackDone = done, updatedAt = System.currentTimeMillis()))
            onMessage(if (done) "تم وضع علامة تمت المعاودة" else "تمت إعادة المكالمة للمتابعة")
        }
    }

    fun markAllMissedDone(currentLogs: List<CallLogEntry>) {
        scope.launch {
            withContext(Dispatchers.IO) {
                val seenKeys = HashSet<String>()
                val now = System.currentTimeMillis()
                val ctx = currentCoroutineContext()
                currentLogs.forEachIndexed { idx, log ->
                    if ((idx and 255) == 0) ctx.ensureActive()
                    if (log.direction != CallDirection.MISSED || log.callbackDone) return@forEachIndexed
                    val key = ArabicPhoneUtils.digitsOnly(log.number).takeLast(9)
                    if (key.isNotEmpty() && seenKeys.add(key)) {
                        val cur = dao.getCallLogFlag(key) ?: CallLogFlagEntity(key)
                        dao.upsertCallLogFlag(cur.copy(callbackDone = true, updatedAt = now))
                    }
                }
            }
            onMessage("تم تحديد كل المكالمات الفائتة كمقروءة")
        }
    }

    fun deleteCallLog(log: CallLogEntry) {
        scope.launch {
            if (repo.deleteSystemCallLogById(log.id)) {
                onFilterRawLogs(log.id)
                onMessage("تم حذف المكالمة من السجل")
            } else {
                onMessage("يلزم منح صلاحية تعديل السجل لحذف المكالمة")
            }
        }
    }

    fun clearAllCallLogs() {
        scope.launch {
            if (repo.clearAllSystemCallLogs()) {
                onClearRawLogs()
                onMessage("تم مسح سجل المكالمات")
            } else {
                onMessage("يلزم صلاحية تعديل سجل المكالمات")
            }
        }
    }

    fun addCallNote(number: String, note: String, outcome: String) {
        val norm = ArabicPhoneUtils.normalizeNumberForMatch(number)
        if (note.isBlank() || norm.isBlank()) return
        scope.launch {
            dao.insertCallNote(
                CallNoteEntity(
                    normalizedNumber = norm,
                    outcome = outcome,
                    note = note.trim(),
                )
            )
            onMessage("تم حفظ الملاحظة")
        }
    }

    fun deleteCallNote(id: Long) { scope.launch { dao.deleteCallNote(id) } }

    fun clearAllCallNotes() {
        scope.launch {
            dao.clearCallNotes()
            onMessage("تم مسح جميع ملاحظات المكالمات")
        }
    }

    fun addReminder(
        contactName: String,
        phone: String,
        title: String,
        dueAt: Long,
        priority: String,
        repeatRule: String = "NONE",
        preferredSim: Int = 0,
    ) {
        val cleanPhone = ArabicPhoneUtils.cleanDialInput(phone)
        if (cleanPhone.isBlank()) {
            onMessage("أدخل رقم هاتف صالح للتذكير")
            return
        }
        val safeDueAt = dueAt.coerceAtLeast(System.currentTimeMillis() + 10_000L)
        scope.launch {
            val entity = ReminderEntity(
                contactName = contactName.trim().ifBlank { cleanPhone },
                phoneNumber = cleanPhone,
                title = title.trim().ifBlank { "معاودة الاتصال" },
                dueAt = safeDueAt,
                priority = priority,
                repeatRule = repeatRule,
                preferredSim = preferredSim.coerceIn(0, 2),
            )
            val newId = dao.upsertReminder(entity)
            onScheduleReminder(entity.copy(id = newId))
            onMessage("تم جدولة تذكير الاتصال: ${ArabicPhoneUtils.formatDateTime(safeDueAt)}")
        }
    }

    fun toggleReminderDone(reminder: ReminderEntity) {
        val nextDone = !reminder.isDone
        scope.launch {
            dao.setReminderDone(reminder.id, nextDone)
            if (nextDone) {
                onCancelReminder(reminder.id)
            } else if (reminder.dueAt > System.currentTimeMillis()) {
                onScheduleReminder(reminder.copy(isDone = false))
            }
        }
    }

    fun deleteReminder(id: Long) {
        scope.launch {
            onCancelReminder(id)
            dao.deleteReminder(id)
        }
    }

    fun setSpeedDial(page: Int, slot: Int, label: String, phone: String) {
        val cleanPhone = ArabicPhoneUtils.cleanDialInput(phone)
        if (cleanPhone.isBlank()) {
            onMessage("أدخل رقم هاتف صالح للاختصار")
            return
        }
        scope.launch {
            dao.upsertSpeedDial(SpeedDialEntity("${page}_$slot", page, slot, label.trim().ifBlank { cleanPhone }, cleanPhone))
            onMessage("تم حفظ اختصار الطلب السريع ($slot)")
        }
    }

    fun deleteSpeedDial(slotKey: String) { scope.launch { dao.deleteSpeedDial(slotKey) } }

    fun deleteSpeedDialPage(pageToDelete: Int) {
        scope.launch {
            withContext(Dispatchers.IO + NonCancellable) {
                val shifted = dao.dumpSpeedDial().mapNotNull { entry ->
                    when {
                        entry.page < pageToDelete -> entry
                        entry.page > pageToDelete -> (entry.page - 1).let { p -> entry.copy(slotKey = "${p}_${entry.slot}", page = p) }
                        else -> null
                    }
                }
                dao.clearSpeedDial()
                shifted.forEach { dao.upsertSpeedDial(it) }
            }
        }
    }

    fun addQuickReply(title: String, body: String, category: String) {
        if (title.isBlank() || body.isBlank()) return
        scope.launch {
            dao.upsertQuickReply(QuickReplyEntity(title = title.trim(), body = body.trim(), category = category))
            onMessage("تمت إضافة القالب")
        }
    }

    fun deleteQuickReply(id: Long) { scope.launch { dao.deleteQuickReply(id) } }

    fun saveQuickRejectReplies(bodies: List<String>) {
        scope.launch {
            val existing = dao.dumpQuickReplies().filter { it.category == "رفض" }
            existing.forEach { dao.deleteQuickReply(it.id) }
            val cleaned = bodies.map { it.trim() }.filter { it.isNotEmpty() }.take(3)
            if (cleaned.isNotEmpty()) {
                dao.insertQuickReplies(
                    cleaned.mapIndexed { idx, body ->
                        QuickReplyEntity(title = "رد سريع ${idx + 1}", body = body, category = "رفض")
                    }
                )
            }
        }
    }

    fun addUssdCode(title: String, code: String, carrier: String) {
        if (title.isBlank() || code.isBlank()) return
        scope.launch {
            dao.upsertUssdCode(UssdCodeEntity(title = title.trim(), code = code.trim(), carrier = carrier.trim().ifBlank { "عام" }))
            onMessage("تم حفظ الرمز السريع")
        }
    }

    fun deleteUssdCode(id: Long) { scope.launch { dao.deleteUssdCode(id) } }

    fun addAutomationRule(title: String, triggerType: String, triggerValue: String, actionType: String, actionValue: String) {
        if (title.isBlank()) return
        scope.launch {
            dao.upsertAutomationRule(
                AutomationRuleEntity(
                    title = title.trim(),
                    triggerType = triggerType,
                    triggerValue = triggerValue,
                    actionType = actionType,
                    actionValue = actionValue,
                )
            )
            onMessage("تم إنشاء القاعدة الذكية")
        }
    }

    fun toggleAutomationRule(rule: AutomationRuleEntity) {
        scope.launch { dao.setAutomationRuleEnabled(rule.id, !rule.isEnabled) }
    }

    fun deleteAutomationRule(id: Long) { scope.launch { dao.deleteAutomationRule(id) } }

    fun addCampaignItem(name: String, phone: String, campaignName: String) {
        val cleanPhone = ArabicPhoneUtils.cleanDialInput(phone)
        if (cleanPhone.isBlank()) return
        val cleanName = name.trim().ifBlank { cleanPhone }
        val cleanCampaign = campaignName.trim().ifBlank { "حملة المتابعة" }
        scope.launch {
            dao.upsertCampaignItem(CampaignItemEntity(campaignName = cleanCampaign, contactName = cleanName, phoneNumber = cleanPhone))
            onMessage("تمت الإضافة لقائمة الاتصال")
        }
    }

    fun updateCampaignStatus(item: CampaignItemEntity, status: String, note: String) {
        scope.launch {
            dao.upsertCampaignItem(
                item.copy(status = status, attempts = item.attempts + 1, note = note, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun deleteCampaignItem(id: Long) { scope.launch { dao.deleteCampaignItem(id) } }

    fun saveEmergencyCard(card: EmergencyCardEntity) {
        scope.launch {
            dao.upsertEmergencyCard(card)
            onMessage("تم حفظ بطاقة الطوارئ الطبية")
        }
    }

    fun addCustomGroup(name: String, colorHex: String, preferredSim: Int) {
        if (name.isBlank()) return
        scope.launch {
            dao.upsertCustomGroup(CustomGroupEntity(name = name.trim(), colorHex = colorHex, preferredSim = preferredSim))
            onMessage("تم إنشاء المجموعة")
        }
    }

    fun deleteCustomGroup(id: Long) { scope.launch { dao.deleteCustomGroup(id) } }

    fun addCallScript(title: String, body: String, category: String) {
        if (title.isBlank() || body.isBlank()) return
        scope.launch {
            dao.upsertCallScript(CallScriptEntity(title = title.trim(), body = body.trim(), category = category))
            onMessage("تم حفظ نص المكالمة")
        }
    }

    fun deleteCallScript(id: Long) { scope.launch { dao.deleteCallScript(id) } }
}
