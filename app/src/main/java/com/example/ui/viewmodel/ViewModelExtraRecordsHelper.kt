package com.example.ui.viewmodel

import com.example.data.local.AlHatefDao
import com.example.data.local.CallScriptEntity
import com.example.data.local.CampaignItemEntity
import com.example.data.local.CustomGroupEntity
import com.example.data.local.EmergencyCardEntity
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal fun CoroutineScope.addCampaignItemRecord(
    dao: AlHatefDao,
    name: String,
    phone: String,
    campaignName: String,
    onMessage: (String) -> Unit,
) {
    val cleanPhone = ArabicPhoneUtils.cleanDialInput(phone)
    if (cleanPhone.isBlank()) return
    val cleanName = name.trim().ifBlank { cleanPhone }
    val cleanCampaign = campaignName.trim().ifBlank { "حملة المتابعة" }
    launch {
        dao.upsertCampaignItem(CampaignItemEntity(campaignName = cleanCampaign, contactName = cleanName, phoneNumber = cleanPhone))
        onMessage("تمت الإضافة لقائمة الاتصال")
    }
}

internal fun CoroutineScope.updateCampaignStatusRecord(
    dao: AlHatefDao,
    item: CampaignItemEntity,
    status: String,
    note: String,
) {
    launch {
        dao.upsertCampaignItem(
            item.copy(status = status, attempts = item.attempts + 1, note = note, updatedAt = System.currentTimeMillis())
        )
    }
}

internal fun CoroutineScope.saveEmergencyCardRecord(
    dao: AlHatefDao,
    card: EmergencyCardEntity,
    onMessage: (String) -> Unit,
) {
    launch {
        dao.upsertEmergencyCard(card)
        onMessage("تم حفظ بطاقة الطوارئ الطبية")
    }
}

internal fun CoroutineScope.addCustomGroupRecord(
    dao: AlHatefDao,
    name: String,
    colorHex: String,
    preferredSim: Int,
    onMessage: (String) -> Unit,
) {
    if (name.isBlank()) return
    launch {
        dao.upsertCustomGroup(CustomGroupEntity(name = name.trim(), colorHex = colorHex, preferredSim = preferredSim))
        onMessage("تم إنشاء المجموعة")
    }
}

internal fun CoroutineScope.addCallScriptRecord(
    dao: AlHatefDao,
    title: String,
    body: String,
    category: String,
    onMessage: (String) -> Unit,
) {
    if (title.isBlank() || body.isBlank()) return
    launch {
        dao.upsertCallScript(CallScriptEntity(title = title.trim(), body = body.trim(), category = category))
        onMessage("تم حفظ نص المكالمة")
    }
}
