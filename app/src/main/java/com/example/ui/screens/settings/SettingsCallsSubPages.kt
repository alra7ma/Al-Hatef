package com.example.ui.screens.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.call.SimRingtonePlayer
import com.example.data.model.AppSettings
import com.example.ui.components.simColorFor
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
                SettingsNavRow("الرد", subtitle = "نمط الرد، الرد برسالة، التذكير، والإسكات", icon = Icons.Default.TouchApp, iconColor = SettingsBadgeColors.Green, showDividerAfter = true) {
                    onNavigate(SettingsRoute.ANSWERING)
                }
                SettingsNavRow("النغمة والاهتزاز", subtitle = "نغمة الرنين، الاهتزاز، وميض الفلاش", icon = Icons.Default.NotificationsActive, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true) {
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
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val previewScale = VIVO_DEFAULT_PREVIEW_SLOT_SCALE
    val previewSlotHeightDp = rememberVivoPreviewSlotHeightDp(previewScale)
    val initialOffsetYDp = remember(headerHeightPx, density) {
        if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } + 8.dp else 88.dp
    }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.onSizeChanged { headerHeightPx = it.height }) {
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
                    AnimatedVisibility(visible = previewVisible) {
                        Spacer(modifier = Modifier.fillMaxWidth().height(previewSlotHeightDp))
                    }
                }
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
                        showDividerAfter = false,
                        onClick = onOpenAnswerStyle,
                    )
                }
            }
            item {
                AnswerStyleSpecificSettingsSection(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )
            }
            item {
                SettingsSectionHeader("أثناء الرنين والراحة")
                SettingsGroupedCard {
                    SettingsToggleItem("إظهار زر الرد برسالة", icon = Icons.AutoMirrored.Filled.Message, iconColor = SettingsBadgeColors.Slate, checked = !settings.answerHideMsgBtn, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerHideMsgBtn = !v) }
                    }
                    SettingsToggleItem("إظهار زر تذكير", icon = Icons.Default.AccessAlarm, iconColor = SettingsBadgeColors.Amber, checked = settings.answerShowRemindBtn, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerShowRemindBtn = v) }
                    }
                    SettingsToggleItem("إظهار زر إسكات", icon = Icons.Default.NotificationsOff, iconColor = SettingsBadgeColors.Indigo, checked = settings.answerShowSilenceBtn, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerShowSilenceBtn = v) }
                    }
                    SettingsToggleItem("إظهار اسم الدولة والعلم", icon = Icons.Default.Public, iconColor = SettingsBadgeColors.Teal, checked = settings.inCallShowCountryBadge, showDividerAfter = false) { v ->
                        onUpdateSettings { it.copy(inCallShowCountryBadge = v) }
                    }
                }
            }
        }
        VivoV25eCallFloatingPreviewHost(
            mode = VivoCallPreviewMode.INCOMING,
            settings = settings,
            visible = previewVisible,
            initialScale = previewScale,
            initialOffsetYDp = initialOffsetYDp,
            listState = listState,
            onDismiss = { previewVisible = false },
            onRestore = { previewVisible = true },
            onSelectAnswerStyle = { style -> onUpdateSettings { it.copy(answerStyle = style) } },
        )
    }
}

@Composable
internal fun RingtoneVibrationPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTestFlash: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var showWriteSettingsDialog by remember { mutableStateOf(false) }
    var pendingTarget by remember { mutableIntStateOf(0) } // 0 = default, 1 = SIM 1, 2 = SIM 2
    var playingPreviewKey by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { SimRingtonePlayer.stop(context) }
    }

    val currentTitle = remember(settings.customRingtoneUri) {
        SystemSettingsHelper.getRingtoneTitle(context, settings.customRingtoneUri)
    }
    val sim1Name = settings.sim1Label.ifBlank { "الشريحة 1" }
    val sim2Name = settings.sim2Label.ifBlank { "الشريحة 2" }
    val sim1Title = remember(settings.sim1RingtoneUri) {
        if (settings.sim1RingtoneUri.isBlank()) "تتبع النغمة الافتراضية"
        else SystemSettingsHelper.getRingtoneTitle(context, settings.sim1RingtoneUri)
    }
    val sim2Title = remember(settings.sim2RingtoneUri) {
        if (settings.sim2RingtoneUri.isBlank()) "تتبع النغمة الافتراضية"
        else SystemSettingsHelper.getRingtoneTitle(context, settings.sim2RingtoneUri)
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
                when (pendingTarget) {
                    1 -> {
                        onUpdateSettings { it.copy(sim1RingtoneUri = uri.toString()) }
                        val applied = SystemSettingsHelper.setSimSystemRingtone(context, 1, uri)
                        onShowMessage(if (applied) "تم تعيين نغمة $sim1Name" else "تم حفظ نغمة $sim1Name داخل التطبيق")
                    }
                    2 -> {
                        onUpdateSettings { it.copy(sim2RingtoneUri = uri.toString()) }
                        val applied = SystemSettingsHelper.setSimSystemRingtone(context, 2, uri)
                        onShowMessage(if (applied) "تم تعيين نغمة $sim2Name" else "تم حفظ نغمة $sim2Name داخل التطبيق")
                    }
                    else -> {
                        onUpdateSettings { it.copy(customRingtoneUri = uri.toString()) }
                        val applied = SystemSettingsHelper.setSystemRingtone(context, uri)
                        onShowMessage(if (applied) "تم تحديث نغمة الرنين بنجاح" else "تم حفظ النغمة داخل التطبيق")
                    }
                }
            }
        }
    }

    fun openRingtonePicker(target: Int) {
        pendingTarget = target
        val currentUriStr = when (target) {
            1 -> settings.sim1RingtoneUri.ifBlank { settings.customRingtoneUri }
            2 -> settings.sim2RingtoneUri.ifBlank { settings.customRingtoneUri }
            else -> settings.customRingtoneUri
        }
        val pickerTitle = when (target) {
            1 -> "اختر نغمة $sim1Name"
            2 -> "اختر نغمة $sim2Name"
            else -> "اختر نغمة الرنين"
        }
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, pickerTitle)
            val existing = currentUriStr.takeIf { it.isNotBlank() }?.let { runCatching { it.toUri() }.getOrNull() }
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
                        openRingtonePicker(pendingTarget)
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
        item { SettingsPageHeader(title = "النغمة والاهتزاز", subtitle = "التحكم في الصوت والاهتزاز ونغمة كل شريحة", showBack = true, onBack = onBack) }
        item {
            SettingsSectionHeader("نغمة لكل شريحة")
            SettingsGroupedCard {
                SettingsNavRow(
                    title = "نغمة $sim1Name",
                    subtitle = sim1Title,
                    icon = Icons.Default.SimCard,
                    iconColor = simColorFor(settings.sim1ColorHex, 1),
                    showDividerAfter = true,
                    onClick = { openRingtonePicker(1) },
                )
                SimRingtoneQuickActions(
                    previewKey = "sim1",
                    hasCustom = settings.sim1RingtoneUri.isNotBlank(),
                    isPlaying = playingPreviewKey == "sim1" && SimRingtonePlayer.isPreviewing("sim1"),
                    onTogglePreview = {
                        val wasPlaying = playingPreviewKey == "sim1" && SimRingtonePlayer.isPreviewing("sim1")
                        SimRingtonePlayer.togglePreview(context, "sim1", settings.sim1RingtoneUri.ifBlank { settings.customRingtoneUri })
                        playingPreviewKey = if (wasPlaying) "" else "sim1"
                    },
                    onReset = {
                        if (playingPreviewKey == "sim1") {
                            SimRingtonePlayer.stop(context)
                            playingPreviewKey = ""
                        }
                        onUpdateSettings { it.copy(sim1RingtoneUri = "") }
                        onShowMessage("تم إعادة نغمة $sim1Name للافتراضية")
                    },
                )
                SettingsRowDivider()
                SettingsNavRow(
                    title = "نغمة $sim2Name",
                    subtitle = sim2Title,
                    icon = Icons.Default.SimCard,
                    iconColor = simColorFor(settings.sim2ColorHex, 2),
                    showDividerAfter = false,
                    onClick = { openRingtonePicker(2) },
                )
                SimRingtoneQuickActions(
                    previewKey = "sim2",
                    hasCustom = settings.sim2RingtoneUri.isNotBlank(),
                    isPlaying = playingPreviewKey == "sim2" && SimRingtonePlayer.isPreviewing("sim2"),
                    onTogglePreview = {
                        val wasPlaying = playingPreviewKey == "sim2" && SimRingtonePlayer.isPreviewing("sim2")
                        SimRingtonePlayer.togglePreview(context, "sim2", settings.sim2RingtoneUri.ifBlank { settings.customRingtoneUri })
                        playingPreviewKey = if (wasPlaying) "" else "sim2"
                    },
                    onReset = {
                        if (playingPreviewKey == "sim2") {
                            SimRingtonePlayer.stop(context)
                            playingPreviewKey = ""
                        }
                        onUpdateSettings { it.copy(sim2RingtoneUri = "") }
                        onShowMessage("تم إعادة نغمة $sim2Name للافتراضية")
                    },
                )
            }
        }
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
                    title = "نغمة الرنين الافتراضية",
                    subtitle = "تُستخدم تلقائياً عند عدم تعيين نغمة خاصة للشريحة أو جهة الاتصال.",
                    valueText = currentTitle,
                    icon = Icons.Default.MusicNote,
                    iconColor = SettingsBadgeColors.Red,
                    showDividerAfter = true,
                    onClick = {
                        pendingTarget = 0
                        if (!SystemSettingsHelper.canWriteSystemSettings(context)) showWriteSettingsDialog = true
                        else openRingtonePicker(0)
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
                SettingsToggleItem("حركة المكالمة الواردة", "يتوهج زر الرد ويلمع شريط السحب أثناء رنين المكالمة", icon = Icons.Default.AutoAwesome, iconColor = SettingsBadgeColors.Green, checked = settings.incomingCallAnimation, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(incomingCallAnimation = v) }
                }
            }
        }
        item {
            SettingsSectionHeader("اختبار سريع")
            SettingsGroupedCard {
                SettingsNavRow("تجربة وميض الفلاش", icon = Icons.Default.FlashOn, iconColor = SettingsBadgeColors.Orange, showDividerAfter = false, onClick = onTestFlash)
            }
        }
    }
}

@Composable
private fun SimRingtoneQuickActions(
    previewKey: String,
    hasCustom: Boolean,
    isPlaying: Boolean,
    onTogglePreview: () -> Unit,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onTogglePreview) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "إيقاف المعاينة $previewKey" else "تشغيل المعاينة $previewKey",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        TextButton(onClick = onTogglePreview) {
            Text(if (isPlaying) "إيقاف التجربة" else "تجربة النغمة")
        }
        if (hasCustom) {
            IconButton(onClick = onReset) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "إعادة النغمة للافتراضية $previewKey",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onReset) {
                Text("إعادة للافتراضية")
            }
        }
    }
}


