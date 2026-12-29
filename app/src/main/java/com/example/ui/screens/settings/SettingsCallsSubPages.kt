package com.example.ui.screens.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.model.AppSettings
import com.example.util.SystemSettingsHelper

@Composable
internal fun CallsHubPage(
    onBack: () -> Unit,
    onNavigate: (SettingsRoute) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SettingsPageHeader(title = "المكالمات", subtitle = "اختر القسم لتنظيم تجربة الاتصال", showBack = true, onBack = onBack) }
        item {
            SettingsSectionHeader("الرد وشاشة المكالمة")
            SettingsGroupedCard {
                SettingsNavRow("الرد", subtitle = "نمط الرد، الشريط، الإسكات، والقلب للكتم", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Green, showDividerAfter = true) {
                    onNavigate(SettingsRoute.ANSWERING)
                }
                SettingsNavRow("النغمة والاهتزاز", subtitle = "نغمة الرنين، الاهتزاز، الوميض ونطق الاسم", icon = Icons.Default.NotificationsActive, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true) {
                    onNavigate(SettingsRoute.RINGTONE_VIBRATION)
                }
                SettingsNavRow("شاشة المكالمة", subtitle = "خلفيات الواردة والصادرة، الصورة والأزرار مع معاينة Vivo V25e حية", icon = Icons.Default.Smartphone, iconColor = SettingsBadgeColors.Indigo, showDividerAfter = false) {
                    onNavigate(SettingsRoute.CALL_SCREEN)
                }
            }
        }
        item {
            SettingsSectionHeader("السجل ولوحة الأرقام والأدوات")
            SettingsGroupedCard {
                SettingsNavRow("سجل المكالمات ومظهره", subtitle = "تجميع المكالمات، التفاصيل، السحب والأحجام مع معاينة Vivo V25e حية", icon = Icons.Default.History, iconColor = SettingsBadgeColors.Teal, showDividerAfter = true) {
                    onNavigate(SettingsRoute.RECENTS_CALLING)
                }
                SettingsNavRow("لوحة الأرقام ومظهرها", subtitle = "تخصيص الأزرار والأحرف والشرائح والصوت مع معاينة Vivo V25e حية", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Blue, showDividerAfter = true) {
                    onNavigate(SettingsRoute.KEYPAD)
                }
                SettingsNavRow("الأدوات وشرائح SIM", subtitle = "التسجيل، الاتصال السريع، ردود الرفض والشرائح", icon = Icons.Default.Build, iconColor = SettingsBadgeColors.Slate, showDividerAfter = false) {
                    onNavigate(SettingsRoute.TOOLS_SIMS)
                }
            }
        }
    }
}

@Composable
internal fun AnsweringPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenAnswerStyle: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    var previewVisible by remember { mutableStateOf(true) }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                SettingsPageHeader(
                    title = "الرد",
                    subtitle = "تخصيص طريقة الرد والسحب وسلوك الهاتف أثناء الرنين",
                    showBack = true,
                    onBack = onBack,
                    trailingAction = {
                        VivoSingleCallPreviewToggle(
                            previewVisible = previewVisible,
                            onToggle = { previewVisible = !previewVisible },
                        )
                    },
                )
            }
            item {
                SettingsSectionHeader("طريقة الرد الأساسية")
                SettingsGroupedCard {
                    SettingsNavRow(
                        title = "نمط الرد",
                        subtitle = "11 طريقة مختلفة للرد والرفض",
                        valueText = settings.answerStyle.labelAr,
                        icon = Icons.Default.TouchApp,
                        iconColor = SettingsBadgeColors.Green,
                        showDividerAfter = true,
                        onClick = onOpenAnswerStyle,
                    )
                    SettingsDropdownItem(
                        title = "حجم شريط الرد",
                        icon = Icons.Default.Swipe,
                        iconColor = SettingsBadgeColors.Indigo,
                        selectedValue = settings.answerBarSize,
                        options = listOf("NORMAL" to "عادي", "LARGE" to "كبير"),
                        showDividerAfter = false,
                        onSelect = { v -> onUpdateSettings { it.copy(answerBarSize = v) } },
                    )
                }
            }
            item {
                SettingsSectionHeader("تخصيص المقبض والسحب")
                SettingsGroupedCard {
                    SettingsToggleItem("مقبض الرد الأخضر", icon = Icons.Default.Swipe, iconColor = SettingsBadgeColors.Green, checked = settings.answerGreenHandle, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerGreenHandle = v) }
                    }
                    SettingsToggleItem("مقبض الرد الذهبي", icon = Icons.Default.Palette, iconColor = SettingsBadgeColors.Amber, checked = settings.answerGoldHandle, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerGoldHandle = v) }
                    }
                    SettingsToggleItem("نمط هواوي: أزرار سماعة", icon = Icons.Default.Smartphone, iconColor = SettingsBadgeColors.Red, checked = settings.answerHuaweiStyle, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerHuaweiStyle = v) }
                    }
                    SettingsToggleItem("مسار منقط للحلقة", icon = Icons.Default.RadioButtonChecked, iconColor = SettingsBadgeColors.Coral, checked = settings.answerDottedRingTrack, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerDottedRingTrack = v) }
                    }
                    SettingsToggleItem("يجب أن تصل الدائرة إلى الزر", "لا يتم الرد أو الرفض إلا عند الوصول للزر الأخضر أو الأحمر", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Teal, checked = settings.answerCircleMustReachBtn, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerCircleMustReachBtn = v) }
                    }
                    SettingsToggleItem("سحب أطول للدائرة", "مسافة سحب إضافية لمنع الرد العرضي", icon = Icons.Default.SwapVert, iconColor = SettingsBadgeColors.Blue, checked = settings.answerLongerCircleDrag, showDividerAfter = false) { v ->
                        onUpdateSettings { it.copy(answerLongerCircleDrag = v) }
                    }
                }
            }
            item {
                SettingsSectionHeader("أثناء الرنين والراحة")
                SettingsGroupedCard {
                    SettingsToggleItem("زر الإسكات", icon = Icons.Default.NotificationsOff, iconColor = SettingsBadgeColors.Indigo, checked = settings.answerShowSilenceBtn, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerShowSilenceBtn = v) }
                    }
                    SettingsToggleItem("إخفاء زر الرسالة في المكالمات", icon = Icons.AutoMirrored.Filled.Message, iconColor = SettingsBadgeColors.Slate, checked = settings.answerHideMsgBtn, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerHideMsgBtn = v) }
                    }
                    SettingsToggleItem("اقلب للكتم", "قلب الهاتف على وجهه يكتم صوت الرنين فوراً", icon = Icons.Default.ScreenRotation, iconColor = SettingsBadgeColors.Purple, checked = settings.flipToSilence, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(flipToSilence = v) }
                    }
                    SettingsToggleItem("وضع الجيب", "تجاهل اللمسات غير المقصودة حين يكون الهاتف في جيبك", icon = Icons.Default.Sensors, iconColor = SettingsBadgeColors.Orange, checked = settings.pocketModeEnabled, showDividerAfter = false) { v ->
                        onUpdateSettings { it.copy(pocketModeEnabled = v) }
                    }
                }
            }
        }
        VivoV25eCallFloatingPreviewHost(
            mode = VivoCallPreviewMode.INCOMING,
            settings = settings,
            visible = previewVisible,
            onDismiss = { previewVisible = false },
            onRestore = { previewVisible = true },
        )
    }
}

@Composable
internal fun RingtoneVibrationPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTestFlash: () -> Unit,
    onTestTts: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var showWriteSettingsDialog by remember { mutableStateOf(false) }
    val currentTitle = remember(settings.customRingtoneUri) {
        SystemSettingsHelper.getRingtoneTitle(context, settings.customRingtoneUri)
    }

    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri != null) {
                onUpdateSettings { it.copy(customRingtoneUri = uri.toString()) }
                val applied = SystemSettingsHelper.setSystemRingtone(context, uri)
                onShowMessage(if (applied) "تم تحديث نغمة الرنين بنجاح" else "تم حفظ النغمة داخل التطبيق")
            }
        }
    }

    fun openRingtonePicker() {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "اختر نغمة الرنين")
            val existing = settings.customRingtoneUri.takeIf { it.isNotBlank() }?.let { runCatching { it.toUri() }.getOrNull() }
                ?: runCatching { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE) }.getOrNull()
            if (existing != null) putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
        }
        runCatching { ringtonePicker.launch(intent) }
            .onFailure { onShowMessage("تعذر فتح منتقي النغمات على هذا الجهاز") }
    }

    if (showWriteSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showWriteSettingsDialog = false },
            title = { Text("نغمة الرنين") },
            text = { Text("لتغيير نغمة الهاتف، اسمح لـ الهاتف بتعديل إعدادات النظام في الشاشة التالية.") },
            confirmButton = {
                TextButton(onClick = {
                    showWriteSettingsDialog = false
                    SystemSettingsHelper.openWriteSettings(context)
                }) { Text("فتح الإعدادات") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showWriteSettingsDialog = false }) { Text("إلغاء") }
                    TextButton(onClick = {
                        showWriteSettingsDialog = false
                        openRingtonePicker()
                    }) { Text("للتطبيق فقط") }
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SettingsPageHeader(title = "النغمة والاهتزاز", subtitle = "التحكم في الصوت والاهتزاز وتنبيهات الرنين", showBack = true, onBack = onBack) }
        item {
            SettingsSectionHeader("الصوت والاهتزاز")
            SettingsGroupedCard {
                if (!settings.hideVibrationTip) {
                    SettingsTipCard(
                        title = "نصيحة: اهتزاز رنين أقوى",
                        body = "فعّل الاهتزاز القوي أدناه لتشعر بالمكالمة الواردة أكثر.",
                        onDismiss = { onUpdateSettings { it.copy(hideVibrationTip = true) } },
                    )
                }
                SettingsNavRow(
                    title = "نغمة الرنين",
                    subtitle = "يمكن لكل جهة اتصال نغمتها الخاصة، من بطاقتها.",
                    valueText = currentTitle,
                    icon = Icons.Default.MusicNote,
                    iconColor = SettingsBadgeColors.Red,
                    showDividerAfter = true,
                    onClick = {
                        if (!SystemSettingsHelper.canWriteSystemSettings(context)) showWriteSettingsDialog = true
                        else openRingtonePicker()
                    },
                )
                SettingsToggleItem("اهتزاز قوي", icon = Icons.Default.Vibration, iconColor = SettingsBadgeColors.Amber, checked = settings.strongRingVibration, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(strongRingVibration = v) }
                    if (v) SystemSettingsHelper.vibrateStrongRingPulse(context)
                }
                SettingsToggleItem("اهتزاز عند الرد", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Teal, checked = settings.connectVibrate, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(connectVibrate = v) }
                }
            }
        }
        item {
            SettingsSectionHeader("التنبيهات البصرية والصوتية")
            SettingsGroupedCard {
                SettingsToggleItem("وميض عند الرنين", icon = Icons.Default.FlashOn, iconColor = SettingsBadgeColors.Orange, checked = settings.flashAlertEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(flashAlertEnabled = v) }
                }
                SettingsToggleItem("حركة المكالمة الواردة", "يتوهج زر الرد ويلمع شريط السحب أثناء رنين المكالمة", icon = Icons.Default.AutoAwesome, iconColor = SettingsBadgeColors.Green, checked = settings.incomingCallAnimation, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(incomingCallAnimation = v) }
                }
                SettingsToggleItem("نطق اسم المتصل", icon = Icons.Default.RecordVoiceOver, iconColor = SettingsBadgeColors.Emerald, checked = settings.announceCallerEnabled, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(announceCallerEnabled = v) }
                }
            }
        }
        item {
            SettingsSectionHeader("اختبار سريع")
            SettingsGroupedCard {
                SettingsNavRow("تجربة وميض الفلاش", icon = Icons.Default.FlashOn, iconColor = SettingsBadgeColors.Orange, showDividerAfter = true, onClick = onTestFlash)
                SettingsNavRow("تجربة نطق اسم المتصل", icon = Icons.Default.RecordVoiceOver, iconColor = SettingsBadgeColors.Emerald, showDividerAfter = false, onClick = onTestTts)
            }
        }
    }
}


