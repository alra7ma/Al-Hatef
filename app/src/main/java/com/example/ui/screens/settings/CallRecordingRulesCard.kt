package com.example.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.call.AutoRecordMode
import com.example.call.CallRecordingPolicy
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.ui.components.appFilterChipColors
import com.example.util.ArabicPhoneUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AutoCallRecordRulesCard(
    settings: AppSettings,
    allContacts: List<ContactEntry>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val activeMode = remember(settings.autoCallRecordMode) {
        AutoRecordMode.fromKey(settings.autoCallRecordMode)
    }
    val includeList = remember(settings.autoRecordIncludeCsv) {
        CallRecordingPolicy.parseNumberList(settings.autoRecordIncludeCsv)
    }
    val excludeList = remember(settings.autoRecordExcludeCsv) {
        CallRecordingPolicy.parseNumberList(settings.autoRecordExcludeCsv)
    }

    var activeListTab by remember(activeMode) {
        mutableStateOf(if (activeMode == AutoRecordMode.ALL_EXCEPT) "EXCLUDE" else "INCLUDE")
    }
    val isIncludeTab = activeListTab == "INCLUDE"
    val rawList = if (isIncludeTab) settings.autoRecordIncludeCsv else settings.autoRecordExcludeCsv
    val oppositeRaw = if (isIncludeTab) settings.autoRecordExcludeCsv else settings.autoRecordIncludeCsv
    val savedNumbers = if (isIncludeTab) includeList else excludeList
    val oppositeNumbers = if (isIncludeTab) excludeList else includeList

    var manualNumber by remember { mutableStateOf("") }
    var listSearch by remember { mutableStateOf("") }
    var showContactPicker by remember { mutableStateOf(false) }
    var confirmClearList by remember { mutableStateOf(false) }

    val contactLookup = remember(allContacts) {
        val map = HashMap<String, ContactEntry>(allContacts.size * 2)
        allContacts.forEach { c ->
            val pKey = ArabicPhoneUtils.digitsOnly(c.primaryNumber).takeLast(9)
            if (pKey.isNotEmpty()) map.putIfAbsent(pKey, c)
            c.numbers.forEach { n ->
                val k = ArabicPhoneUtils.digitsOnly(n.number).takeLast(9)
                if (k.isNotEmpty()) map.putIfAbsent(k, c)
            }
        }
        map
    }

    val filteredSaved = remember(savedNumbers, listSearch, contactLookup) {
        if (listSearch.isBlank()) savedNumbers
        else savedNumbers.filter { num ->
            val name = contactLookup[ArabicPhoneUtils.digitsOnly(num).takeLast(9)]?.displayName.orEmpty()
            ArabicPhoneUtils.matchesQuery(listSearch, name, num)
        }
    }

    fun updatePair(nextTarget: String, nextOpposite: String) {
        onUpdateSettings {
            if (isIncludeTab) it.copy(autoRecordIncludeCsv = nextTarget, autoRecordExcludeCsv = nextOpposite)
            else it.copy(autoRecordExcludeCsv = nextTarget, autoRecordIncludeCsv = nextOpposite)
        }
    }

    fun addManualNumber() {
        val clean = manualNumber.trim()
        if (ArabicPhoneUtils.digitsOnly(clean).isEmpty()) {
            onShowMessage("أدخل رقم هاتف صحيحاً أولاً")
            return
        }
        val movedFromOpp = CallRecordingPolicy.isNumberInList(oppositeRaw, clean)
        val (nextTarget, nextOpp) = CallRecordingPolicy.applyBatchSelection(
            targetRaw = rawList,
            oppositeRaw = oppositeRaw,
            selectedNumbers = listOf(clean),
            addMode = true,
        )
        updatePair(nextTarget, nextOpp)
        manualNumber = ""
        onShowMessage(
            when {
                movedFromOpp && isIncludeTab -> "تم نقل الرقم من «المستثنين» إلى «التسجيل فقط»"
                movedFromOpp -> "تم نقل الرقم من «التسجيل فقط» إلى «المستثنين»"
                isIncludeTab -> "تمت إضافة الرقم إلى قائمة التسجيل فقط"
                else -> "تمت إضافة الرقم إلى قائمة المستثنين"
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGroupedCard {
            AutoRecordMode.entries.forEachIndexed { idx, mode ->
                val selected = activeMode == mode
                val onPick = {
                    onUpdateSettings { it.copy(autoCallRecordMode = mode.key) }
                    if (mode == AutoRecordMode.ONLY_LISTED) activeListTab = "INCLUDE"
                    if (mode == AutoRecordMode.ALL_EXCEPT) activeListTab = "EXCLUDE"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { onPick() }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("auto_record_mode_${mode.key}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RadioButton(selected = selected, onClick = onPick)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val badgeSuffix = when (mode) {
                            AutoRecordMode.ONLY_LISTED -> if (includeList.isNotEmpty()) " (${includeList.size})" else ""
                            AutoRecordMode.ALL_EXCEPT -> if (excludeList.isNotEmpty()) " (${excludeList.size})" else ""
                            else -> ""
                        }
                        Text(
                            text = "${mode.labelAr}$badgeSuffix",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) settingsAccent() else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = mode.subtitleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (selected) {
                        Icon(Icons.Default.Check, contentDescription = "محدد", tint = settingsAccent(), modifier = Modifier.size(18.dp))
                    }
                }
                if (idx < AutoRecordMode.entries.lastIndex) SettingsRowDivider()
            }
        }

        SettingsGroupedCard {
            SettingsToggleItem(
                title = "تسجيل المكالمات الواردة",
                subtitle = "تطبيق قاعدة التسجيل التلقائي على المكالمات التي تستقبلها",
                icon = Icons.AutoMirrored.Filled.CallReceived,
                iconColor = SettingsBadgeColors.Green,
                checked = settings.autoRecordIncoming,
                showDividerAfter = true,
            ) { v -> onUpdateSettings { it.copy(autoRecordIncoming = v) } }

            SettingsToggleItem(
                title = "تسجيل المكالمات الصادرة",
                subtitle = "تطبيق قاعدة التسجيل التلقائي على المكالمات التي تجريها",
                icon = Icons.AutoMirrored.Filled.CallMade,
                iconColor = SettingsBadgeColors.Blue,
                checked = settings.autoRecordOutgoing,
                showDividerAfter = true,
            ) { v -> onUpdateSettings { it.copy(autoRecordOutgoing = v) } }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = SettingsBadgeColors.Indigo, modifier = Modifier.size(18.dp))
                    Text("تأخير بدء التسجيل بعد الرد", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "فوري", 1 to "1 ثانية", 2 to "2 ثانية", 3 to "3 ثوانٍ").forEach { (sec, label) ->
                        FilterChip(
                            selected = settings.callRecordingDelaySec == sec,
                            onClick = { onUpdateSettings { it.copy(callRecordingDelaySec = sec) } },
                            label = { Text(label) },
                            colors = appFilterChipColors(),
                            modifier = Modifier.testTag("rec_delay_$sec"),
                        )
                    }
                }
            }
        }

        CallRecordingDualListCard(
            activeMode = activeMode,
            isIncludeTab = isIncludeTab,
            includeCount = includeList.size,
            excludeCount = excludeList.size,
            savedNumbers = savedNumbers,
            filteredSaved = filteredSaved,
            contactLookup = contactLookup,
            manualNumber = manualNumber,
            listSearch = listSearch,
            onSelectTab = { activeListTab = it; listSearch = "" },
            onActivateListMode = { targetMode ->
                onUpdateSettings { it.copy(autoCallRecordMode = targetMode.key) }
                onShowMessage("تم تفعيل: ${targetMode.labelAr}")
            },
            onOpenMultiPicker = { showContactPicker = true },
            onManualNumberChange = { manualNumber = it },
            onAddManualNumber = ::addManualNumber,
            onListSearchChange = { listSearch = it },
            onMoveNumber = { num ->
                val (nextSrc, nextDst) = CallRecordingPolicy.moveNumberBetweenLists(rawList, oppositeRaw, num)
                updatePair(nextSrc, nextDst)
                onShowMessage(if (isIncludeTab) "تم النقل إلى قائمة المستثنين" else "تم النقل إلى قائمة التسجيل فقط")
            },
            onRemoveNumber = { num -> updatePair(CallRecordingPolicy.removeNumber(rawList, num), oppositeRaw) },
            onRequestClearList = { confirmClearList = true },
        )
    }

    if (showContactPicker) {
        MultiContactRecordingPickerDialog(
            isIncludeList = isIncludeTab,
            contacts = allContacts,
            initialSelectedNumbers = savedNumbers,
            oppositeListNumbers = oppositeNumbers,
            onDismiss = { showContactPicker = false },
            onSaveSelection = { selectedList ->
                val (nextTarget, nextOpp) = CallRecordingPolicy.applyBatchSelection(
                    targetRaw = rawList,
                    oppositeRaw = oppositeRaw,
                    selectedNumbers = selectedList,
                    addMode = false,
                )
                updatePair(nextTarget, nextOpp)
                showContactPicker = false
                onShowMessage(
                    if (isIncludeTab) "تم حفظ ${selectedList.size} جهة في قائمة التسجيل فقط"
                    else "تم حفظ ${selectedList.size} جهة في قائمة المستثنين",
                )
            },
        )
    }

    if (confirmClearList) {
        ConfirmClearRecordingListDialog(
            isIncludeTab = isIncludeTab,
            count = if (isIncludeTab) includeList.size else excludeList.size,
            onDismiss = { confirmClearList = false },
            onConfirm = {
                updatePair("", oppositeRaw)
                confirmClearList = false
                onShowMessage("تم مسح القائمة")
            },
        )
    }
}
