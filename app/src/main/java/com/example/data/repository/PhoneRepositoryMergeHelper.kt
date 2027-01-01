package com.example.data.repository

import com.example.data.local.ContactMetaEntity
import com.example.data.local.LocalContactEntity
import com.example.data.model.ContactEntry
import com.example.data.model.CrmStage
import com.example.data.model.PhoneNumberItem
import com.example.util.ArabicPhoneUtils

internal fun mergeContactsWithMeta(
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
            id = -lc.id,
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
