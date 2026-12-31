package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings

@Composable
internal fun CallScreenSettingsPage(
    settings: AppSettings,
    cornerDp: Dp,
    hasOverlayPerm: Boolean,
    isFloatingShowing: Boolean,
    onShowFloating: () -> Unit,
    onHideFloating: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
    onOpenCallPreview: () -> Unit,
    onOpenButtonOrder: () -> Unit,
    onOpenAnswerStyle: () -> Unit = {},
    onOpenQuickReject: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    var showAdvanced by remember { mutableStateOf(false) }
    var previewVisible by remember { mutableStateOf(true) }
    var previewMode by remember { mutableStateOf(VivoCallPreviewMode.INCOMING) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                SettingsPageHeader(
                    title = "شاشة المكالمة",
                    subtitle = "الخلفيات، طرق الرد، الأزرار وسلوك ما بعد المكالمة مع معاينة Vivo V25e حية",
                    showBack = true,
                    onBack = onBack,
                    trailingAction = {
                        VivoCallPreviewModeToggleBar(
                            previewVisible = previewVisible,
                            activeMode = previewMode,
                            onSelectMode = { mode ->
                                if (previewVisible && previewMode == mode) {
                                    previewVisible = false
                                } else {
                                    previewMode = mode
                                    previewVisible = true
                                }
                            },
                        )
                    },
                )
            }
            item {
                SettingsSectionHeader("الرد والرفض السريع")
                SettingsGroupedCard {
                    SettingsNavRow(
                        title = "طريقة الرد على المكالمات",
                        subtitle = "اختر من بين 11 طريقة للرد والرفض",
                        valueText = settings.answerStyle.labelAr,
                        icon = Icons.Default.TouchApp,
                        iconColor = SettingsBadgeColors.Green,
                        showDividerAfter = true,
                        onClick = onOpenAnswerStyle,
                    )
                    SettingsNavRow(
                        title = "ردود الرفض السريعة الجاهزة",
                        subtitle = "رسائل معدّة مسبقاً تُرسل عند رفض المكالمة",
                        icon = Icons.AutoMirrored.Filled.Message,
                        iconColor = SettingsBadgeColors.Blue,
                        showDividerAfter = false,
                        onClick = onOpenQuickReject,
                    )
                }
            }
            item {
                SettingsSectionHeader("خلفيات المكالمات")
                CallBackgroundSettingsCard(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onShowMessage = onShowMessage,
                    onPreviewIncoming = {
                        previewMode = VivoCallPreviewMode.INCOMING
                        previewVisible = true
                    },
                    onPreviewOutgoing = {
                        previewMode = VivoCallPreviewMode.OUTGOING
                        previewVisible = true
                    },
                )
            }
            item {
                SettingsSectionHeader("تخطيط الشاشة والأزرار")
                SettingsGroupedCard {
                    SettingsDropdownItem(
                        title = "حجم صورة المتصل",
                        icon = Icons.Default.AccountCircle,
                        iconColor = SettingsBadgeColors.Indigo,
                        selectedValue = settings.inCallPhotoSize,
                        options = listOf("NORMAL" to "عادي", "LARGE" to "كبير", "XLARGE" to "كبير جدًا"),
                        showDividerAfter = true,
                        onSelect = { v -> onUpdateSettings { it.copy(inCallPhotoSize = v) } },
                    )
                    SettingsToggleItem("إظهار الرقم تحت الاسم", "يظهر رقم جهة الاتصال المحفوظة تحت الاسم", icon = Icons.Default.Visibility, iconColor = SettingsBadgeColors.Blue, checked = settings.inCallShowNumberUnderName, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallShowNumberUnderName = v) }
                    }
                    SettingsToggleItem("حافة زجاجية لأزرار المكالمة", icon = Icons.Default.AutoAwesome, iconColor = SettingsBadgeColors.Purple, checked = settings.inCallGlassBorder, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallGlassBorder = v) }
                    }
                    SettingsToggleItem("زر إنهاء المكالمة ضمن صف الأزرار", icon = Icons.Default.CallEnd, iconColor = SettingsBadgeColors.Red, checked = settings.inCallEndInButtonRow, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallEndInButtonRow = v) }
                    }
                    SettingsToggleItem("إخفاء زر جهات الاتصال", icon = Icons.Default.People, iconColor = SettingsBadgeColors.Teal, checked = settings.inCallHideContactsBtn, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallHideContactsBtn = v) }
                    }
                    SettingsToggleItem("إعادة ترتيب أزرار شاشة المكالمة", icon = Icons.Default.SwapVert, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallReorderButtons, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallReorderButtons = v) }
                    }
                    SettingsNavRow("ترتيب الأزرار", subtitle = "انقل كل زر للأعلى أو للأسفل وتحقق من المعاينة.", icon = Icons.Default.Tune, iconColor = SettingsBadgeColors.Amber, showDividerAfter = true, onClick = onOpenButtonOrder)
                    SettingsToggleItem("إظهار أزرار التنقل أثناء المكالمات", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Blue, checked = settings.inCallShowNavButtons, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallShowNavButtons = v) }
                    }
                    SettingsDropdownItem(
                        title = "موضع أزرار المكالمة",
                        subtitle = "تحريك أزرار المكالمة أقرب إلى الحافة السفلية",
                        icon = Icons.Default.ArrowDownward,
                        iconColor = SettingsBadgeColors.Amber,
                        selectedValue = settings.inCallButtonsPosition,
                        options = listOf("DEFAULT" to "افتراضي", "LOWER" to "أسفل", "BOTTOM" to "الأسفل"),
                        showDividerAfter = false,
                        onSelect = { v -> onUpdateSettings { it.copy(inCallButtonsPosition = v) } },
                    )
                }
            }
            item {
                SettingsSectionHeader("السلوك وما بعد المكالمة")
                SettingsGroupedCard {
                    SettingsToggleItem("فقاعة المكالمة فوق التطبيقات", "فقاعة عائمة تعيدك إلى المكالمة مع مكبر الصوت والكتم", icon = Icons.Default.PictureInPictureAlt, iconColor = SettingsBadgeColors.Green, checked = settings.inCallBubbleEnabled, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallBubbleEnabled = v) }
                        if (v && !hasOverlayPerm) onRequestOverlayPerm()
                    }
                    SettingsToggleItem("إطفاء الشاشة عند الأذن", "استخدام مستشعر القرب أثناء المكالمات", icon = Icons.Default.Sensors, iconColor = SettingsBadgeColors.Teal, checked = settings.inCallProximityScreenOff, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallProximityScreenOff = v) }
                    }
                    SettingsToggleItem("إبقاء الهاتف عموديًا", "لن تدور الشاشة عند إمالة الهاتف", icon = Icons.Default.ScreenLockPortrait, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallPortraitLock, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallPortraitLock = v) }
                    }
                    SettingsToggleItem("ملخص المكالمة", "بعد المكالمة: مدتها مع زرّي معاودة الاتصال والرسالة", icon = Icons.Default.Receipt, iconColor = SettingsBadgeColors.Indigo, checked = settings.showPostCallSummary, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(showPostCallSummary = v) }
                    }
                    SettingsDropdownItem(
                        title = "بقاء شاشة انتهاء المكالمة",
                        subtitle = "المدة التي تبقى فيها شاشة «انتهت المكالمة» قبل الإغلاق",
                        icon = Icons.Default.Timer,
                        iconColor = SettingsBadgeColors.Orange,
                        selectedValue = settings.inCallEndScreenDurationSec,
                        options = listOf(1 to "ثانية واحدة (افتراضي)", 3 to "3 ثوانٍ", 5 to "5 ثوانٍ", -1 to "حتى ألمس الشاشة"),
                        showDividerAfter = true,
                        onSelect = { v -> onUpdateSettings { it.copy(inCallEndScreenDurationSec = v) } },
                    )
                    SettingsToggleItem("زرا «معاودة الاتصال» و«إغلاق» بعد المكالمة", icon = Icons.Default.Replay, iconColor = SettingsBadgeColors.Green, checked = settings.inCallPostCallButtons, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallPostCallButtons = v) }
                    }
                    SettingsToggleItem("إخفاء الصورة الرمزية فوق الصورة", "عند امتلاء صورة شاشة الاتصال، لا تُرسم الدائرة فوقها", icon = Icons.Default.HideImage, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallHideAvatarOverPhoto, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(inCallHideAvatarOverPhoto = v) }
                    }
                    SettingsToggleItem("شريط داكن أسفل الأزرار", "يعتّم الصورة خلف أزرار الاتصال لتبقى مقروءة", icon = Icons.Default.ViewAgenda, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallDarkScrimBehindButtons, showDividerAfter = false) { v ->
                        onUpdateSettings { it.copy(inCallDarkScrimBehindButtons = v) }
                    }
                }
            }
            item {
                SettingsExpandableSectionCard(
                    title = "خيارات متقدمة",
                    subtitle = "الألوان والأحجام والخصوصية والمعاينة المباشرة",
                    icon = Icons.Default.Layers,
                    iconColor = SettingsBadgeColors.Purple,
                    expanded = showAdvanced,
                    onToggle = { showAdvanced = !showAdvanced },
                ) {
                    SettingsInCallCustomizerCard(
                        settings = settings,
                        cornerDp = cornerDp,
                        expanded = true,
                        onExpandedChange = {},
                        hasOverlayPerm = hasOverlayPerm,
                        isFloatingShowing = isFloatingShowing,
                        onShowFloating = onShowFloating,
                        onHideFloating = onHideFloating,
                        onRequestOverlayPerm = onRequestOverlayPerm,
                        onUpdateSettings = onUpdateSettings,
                        onOpenCallPreview = onOpenCallPreview,
                        showHeader = false,
                    )
                }
            }
        }

        VivoV25eCallFloatingPreviewHost(
            mode = previewMode,
            settings = settings,
            visible = previewVisible,
            onDismiss = { previewVisible = false },
            onRestore = { previewVisible = true },
            onSelectAnswerStyle = { style -> onUpdateSettings { it.copy(answerStyle = style) } },
            hasOverlayPerm = hasOverlayPerm,
            isSystemFloatingShowing = isFloatingShowing,
            onToggleSystemFloating = {
                when {
                    !hasOverlayPerm -> onRequestOverlayPerm()
                    isFloatingShowing -> onHideFloating()
                    else -> {
                        previewVisible = false
                        onShowFloating()
                    }
                }
            },
        )
    }
}
