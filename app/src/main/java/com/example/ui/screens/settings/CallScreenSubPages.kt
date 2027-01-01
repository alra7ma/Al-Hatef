package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings

@Composable
private fun CallAppearancePreviewScaffold(
    title: String,
    subtitle: String,
    previewMode: VivoCallPreviewMode,
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    content: LazyListScope.(onShowPreview: () -> Unit) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.onSizeChanged { headerHeightPx = it.height }) {
                        SettingsPageHeader(
                            title = title,
                            subtitle = subtitle,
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
            content { previewVisible = true }
        }
        VivoV25eCallFloatingPreviewHost(
            mode = previewMode,
            settings = settings,
            visible = previewVisible,
            initialScale = previewScale,
            initialOffsetYDp = initialOffsetYDp,
            listState = listState,
            onDismiss = { previewVisible = false },
            onRestore = { previewVisible = true },
            onSelectAnswerStyle = { style -> onUpdateSettings { it.copy(answerStyle = style, answerStyleConfirmed = true) } },
        )
    }
}

@Composable
internal fun IncomingCallAppearancePage(
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenAnswerStyle: () -> Unit,
    onOpenQuickReject: () -> Unit,
    onShowMessage: (String) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    CallAppearancePreviewScaffold(
        title = "المكالمة الواردة ومظهرها",
        subtitle = "خلفية الرنين، طريقة الرد، أزرار الرنين، والخصوصية على شاشة القفل",
        previewMode = VivoCallPreviewMode.INCOMING,
        settings = settings,
        onBack = onBack,
        onUpdateSettings = onUpdateSettings,
    ) { onShowPreview ->
        item {
            IncomingAnswerStyleStepSection(
                settings = settings,
                onOpenAnswerStyle = onOpenAnswerStyle,
                onOpenQuickReject = onOpenQuickReject,
                onUpdateSettings = onUpdateSettings,
            )
        }
        if (settings.answerStyleConfirmed) {
            item {
                AnswerStyleSpecificSettingsSection(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )
            }
            item {
                SettingsSectionHeader("خلفية المكالمة الواردة")
                SingleCallBgPickerCard(
                    title = "اختر خلفية الرنين",
                    selectedStyle = settings.inCallIncomingBgStyle.ifBlank { settings.inCallBgStyle },
                    customUri = settings.inCallIncomingBgUri,
                    onSelectPreset = { key ->
                        onUpdateSettings { it.copy(inCallIncomingBgStyle = key, inCallIncomingBgUri = "") }
                    },
                    onPickedImageUri = { uri ->
                        onUpdateSettings { it.copy(inCallIncomingBgStyle = "CUSTOM_IMAGE", inCallIncomingBgUri = uri) }
                        onShowMessage("تم تعيين خلفية المكالمات الواردة")
                    },
                    onReset = {
                        onUpdateSettings { it.copy(inCallIncomingBgStyle = "", inCallIncomingBgUri = "") }
                    },
                    onShowMessage = onShowMessage,
                    onPreview = onShowPreview,
                )
            }
            item {
                SettingsSectionHeader("أزرار شاشة الرنين")
                SettingsGroupedCard {
                    SettingsToggleItem("إظهار زر الرد برسالة", icon = Icons.AutoMirrored.Filled.Message, iconColor = SettingsBadgeColors.Slate, checked = !settings.answerHideMsgBtn, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerHideMsgBtn = !v) }
                    }
                    SettingsToggleItem("إظهار زر تذكير", icon = Icons.Default.AccessAlarm, iconColor = SettingsBadgeColors.Amber, checked = settings.answerShowRemindBtn, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(answerShowRemindBtn = v) }
                    }
                    SettingsToggleItem("إظهار زر إسكات", icon = Icons.Default.NotificationsOff, iconColor = SettingsBadgeColors.Indigo, checked = settings.answerShowSilenceBtn, showDividerAfter = false) { v ->
                        onUpdateSettings { it.copy(answerShowSilenceBtn = v) }
                    }
                }
            }
            item {
                SettingsSectionHeader("التأثيرات وعنوان الشاشة وكتم الرنين")
                SettingsGroupedCard {
                    SettingsToggleItem("عرض كلمة مكالمة واردة بالأعلى", "إظهار عبارة «مكالمة واردة» أعلى شاشة الرنين", icon = Icons.Default.Visibility, iconColor = SettingsBadgeColors.Indigo, checked = settings.showIncomingTopLabel, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(showIncomingTopLabel = v) }
                    }
                    SettingsToggleItem("حركة المكالمة الواردة", "يتوهج زر الرد ويلمع شريط السحب أثناء الرنين", icon = Icons.Default.AutoAwesome, iconColor = SettingsBadgeColors.Green, checked = settings.incomingCallAnimation, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(incomingCallAnimation = v) }
                    }
                    SettingsToggleItem("كتم الرنين بزر الصوت", "تفعيل الصامت عند الضغط على زر رفع أو خفض الصوت", icon = Icons.AutoMirrored.Filled.VolumeOff, iconColor = SettingsBadgeColors.Blue, checked = settings.volumeKeySilence, showDividerAfter = false) { v ->
                        onUpdateSettings { it.copy(volumeKeySilence = v) }
                    }
                }
            }
            item {
                SettingsSectionHeader("الخصوصية على شاشة القفل")
                SettingsGroupedCard {
                    SettingsToggleItem("إخفاء بيانات المتصل على شاشة القفل", icon = Icons.Default.VisibilityOff, iconColor = SettingsBadgeColors.Slate, checked = settings.hideCallerOnLockscreen, showDividerAfter = true) { v ->
                        onUpdateSettings { it.copy(hideCallerOnLockscreen = v) }
                    }
                    SettingsToggleItem("تمويه شاشة المكالمة عند قفل الهاتف", icon = Icons.Default.Security, iconColor = SettingsBadgeColors.Indigo, checked = settings.lockScreenPrivacyBlur, showDividerAfter = false) { v ->
                        onUpdateSettings { it.copy(lockScreenPrivacyBlur = v) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ActiveCallAppearancePage(
    settings: AppSettings,
    hasOverlayPerm: Boolean,
    onRequestOverlayPerm: () -> Unit,
    onOpenButtonOrder: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    CallAppearancePreviewScaffold(
        title = "المكالمة الجارية ومظهرها",
        subtitle = "خلفية المكالمة المتصلة، المؤقت، وأزرار التحكم مع معاينة حية",
        previewMode = VivoCallPreviewMode.ACTIVE,
        settings = settings,
        onBack = onBack,
        onUpdateSettings = onUpdateSettings,
    ) { onShowPreview ->
        item {
            SettingsSectionHeader("خلفية المكالمة الجارية")
            SingleCallBgPickerCard(
                title = "اختر خلفية المكالمة المتصلة",
                selectedStyle = settings.inCallActiveBgStyle.ifBlank { settings.inCallIncomingBgStyle.ifBlank { settings.inCallBgStyle } },
                customUri = settings.inCallActiveBgUri,
                onSelectPreset = { key ->
                    onUpdateSettings { it.copy(inCallActiveBgStyle = key, inCallActiveBgUri = "") }
                },
                onPickedImageUri = { uri ->
                    onUpdateSettings { it.copy(inCallActiveBgStyle = "CUSTOM_IMAGE", inCallActiveBgUri = uri) }
                    onShowMessage("تم تعيين خلفية المكالمة الجارية")
                },
                onReset = {
                    onUpdateSettings { it.copy(inCallActiveBgStyle = "", inCallActiveBgUri = "") }
                },
                onShowMessage = onShowMessage,
                onPreview = onShowPreview,
            )
        }
        item {
            SettingsSectionHeader("أزرار شاشة المكالمة")
            SettingsGroupedCard {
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
                SettingsDropdownItem(
                    title = "موضع أزرار المكالمة",
                    subtitle = "تحريك أزرار المكالمة أقرب إلى الحافة السفلية",
                    icon = Icons.Default.ArrowDownward,
                    iconColor = SettingsBadgeColors.Amber,
                    selectedValue = settings.inCallButtonsPosition,
                    options = listOf("DEFAULT" to "افتراضي", "LOWER" to "أسفل", "BOTTOM" to "الأسفل"),
                    showDividerAfter = true,
                    onSelect = { v -> onUpdateSettings { it.copy(inCallButtonsPosition = v) } },
                )
                SettingsToggleItem("إظهار أزرار التنقل أثناء المكالمات", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Blue, checked = settings.inCallShowNavButtons, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(inCallShowNavButtons = v) }
                }
            }
        }
        item {
            SettingsSectionHeader("أحجام الأزرار والأدوات")
            SettingsGroupedCard {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsIntSliderRow("حجم أزرار التحكم", settings.inCallButtonSizeDp, 48..84, "dp") { v ->
                        onUpdateSettings { it.copy(inCallButtonSizeDp = v) }
                    }
                    SettingsIntSliderRow("حجم زر إنهاء المكالمة", settings.inCallEndButtonSizeDp, 56..98, "dp") { v ->
                        onUpdateSettings { it.copy(inCallEndButtonSizeDp = v) }
                    }
                }
                SettingsRowDivider()
                SettingsToggleItem("عرض كلمة مكالمة جارية بالأعلى", "إظهار عبارة «مكالمة جارية» أعلى شاشة المكالمة المتصلة", icon = Icons.Default.Visibility, iconColor = SettingsBadgeColors.Indigo, checked = settings.showActiveTopLabel, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(showActiveTopLabel = v) }
                }
                SettingsToggleItem("إظهار مؤقت المكالمة", icon = Icons.Default.Timer, iconColor = SettingsBadgeColors.Green, checked = settings.inCallShowTimer, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallShowTimer = v) }
                }
                SettingsToggleItem("إظهار زر الملاحظة", icon = Icons.AutoMirrored.Filled.Message, iconColor = SettingsBadgeColors.Amber, checked = settings.inCallShowNoteButton, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallShowNoteButton = v) }
                }
                SettingsToggleItem("إظهار زر الكشاف", icon = Icons.Default.AutoAwesome, iconColor = SettingsBadgeColors.Orange, checked = settings.inCallShowTorchButton, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallShowTorchButton = v) }
                }
                SettingsToggleItem("إظهار الآلة الحاسبة", icon = Icons.Default.Dialpad, iconColor = SettingsBadgeColors.Teal, checked = settings.inCallShowCalcButton, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallShowCalcButton = v) }
                }
                SettingsToggleItem("إظهار نص المكالمة الجاهز", icon = Icons.Default.Receipt, iconColor = SettingsBadgeColors.Indigo, checked = settings.inCallShowScriptButton, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(inCallShowScriptButton = v) }
                }
            }
        }
        item {
            SettingsSectionHeader("السلوك أثناء المكالمة")
            SettingsGroupedCard {
                SettingsToggleItem("فقاعة المكالمة فوق التطبيقات", "فقاعة عائمة تعيدك إلى المكالمة مع مكبر الصوت والكتم", icon = Icons.Default.PictureInPictureAlt, iconColor = SettingsBadgeColors.Green, checked = settings.inCallBubbleEnabled, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallBubbleEnabled = v) }
                    if (v && !hasOverlayPerm) onRequestOverlayPerm()
                }
                SettingsToggleItem("إطفاء الشاشة عند الأذن", "استخدام مستشعر القرب أثناء المكالمات", icon = Icons.Default.Sensors, iconColor = SettingsBadgeColors.Teal, checked = settings.inCallProximityScreenOff, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(inCallProximityScreenOff = v) }
                }
                SettingsToggleItem("مكبر الصوت تلقائياً عند الإبعاد عن الأذن", icon = Icons.Default.Visibility, iconColor = SettingsBadgeColors.Blue, checked = settings.autoSpeakerOnMove, showDividerAfter = true) { v ->
                    onUpdateSettings { it.copy(autoSpeakerOnMove = v) }
                }
                SettingsToggleItem("إبقاء الهاتف عموديًا", "لن تدور الشاشة عند إمالة الهاتف", icon = Icons.Default.ScreenLockPortrait, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallPortraitLock, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(inCallPortraitLock = v) }
                }
            }
        }
    }
}

@Composable
internal fun OutgoingCallAppearancePage(
    settings: AppSettings,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    CallAppearancePreviewScaffold(
        title = "المكالمة الصادرة ومظهرها",
        subtitle = "خلفية الاتصال الصادر، مظهر المتصل، وشاشة ما بعد المكالمة",
        previewMode = VivoCallPreviewMode.OUTGOING,
        settings = settings,
        onBack = onBack,
        onUpdateSettings = onUpdateSettings,
    ) { onShowPreview ->
        item {
            SettingsSectionHeader("خلفية المكالمة الصادرة")
            SingleCallBgPickerCard(
                title = "اختر خلفية الاتصال الصادر",
                selectedStyle = settings.inCallOutgoingBgStyle.ifBlank { settings.inCallBgStyle },
                customUri = settings.inCallOutgoingBgUri,
                onSelectPreset = { key ->
                    onUpdateSettings { it.copy(inCallOutgoingBgStyle = key, inCallOutgoingBgUri = "") }
                },
                onPickedImageUri = { uri ->
                    onUpdateSettings { it.copy(inCallOutgoingBgStyle = "CUSTOM_IMAGE", inCallOutgoingBgUri = uri) }
                    onShowMessage("تم تعيين خلفية المكالمات الصادرة")
                },
                onReset = {
                    onUpdateSettings { it.copy(inCallOutgoingBgStyle = "", inCallOutgoingBgUri = "") }
                },
                onShowMessage = onShowMessage,
                onPreview = onShowPreview,
            )
        }
        item {
            SettingsSectionHeader("ما بعد انتهاء المكالمة")
            SettingsGroupedCard {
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
                SettingsToggleItem("اهتزاز عند انتهاء المكالمة", icon = Icons.Default.CallEnd, iconColor = SettingsBadgeColors.Red, checked = settings.disconnectVibrate, showDividerAfter = false) { v ->
                    onUpdateSettings { it.copy(disconnectVibrate = v) }
                }
            }
        }
    }
}

@Composable
internal fun CallCallerAppearanceCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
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
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsIntSliderRow("حجم صورة/رمز المتصل", settings.inCallAvatarSizeDp, 72..160, "dp") { v ->
                onUpdateSettings { it.copy(inCallAvatarSizeDp = v) }
            }
            SettingsIntSliderRow("حجم اسم المتصل", settings.inCallNameSizeSp, 20..44, "sp") { v ->
                onUpdateSettings { it.copy(inCallNameSizeSp = v) }
            }
            SettingsIntSliderRow("حجم رقم المتصل", settings.inCallNumberSizeSp, 13..26, "sp") { v ->
                onUpdateSettings { it.copy(inCallNumberSizeSp = v) }
            }
        }
        SettingsRowDivider()
        SettingsToggleItem("إظهار الرقم تحت الاسم في شاشة المكالمة", "يظهر رقم جهة الاتصال المحفوظة تحت الاسم أثناء المكالمة", icon = Icons.Default.Visibility, iconColor = SettingsBadgeColors.Blue, checked = settings.inCallShowNumberUnderName, showDividerAfter = true) { v ->
            onUpdateSettings { it.copy(inCallShowNumberUnderName = v) }
        }
        SettingsToggleItem("إظهار اسم الدولة والعلم", icon = Icons.Default.Public, iconColor = SettingsBadgeColors.Teal, checked = settings.inCallShowCountryBadge, showDividerAfter = true) { v ->
            onUpdateSettings { it.copy(inCallShowCountryBadge = v) }
        }
        SettingsToggleItem("إخفاء الصورة الرمزية فوق الصورة", "عند امتلاء صورة شاشة الاتصال، لا تُرسم الدائرة فوقها", icon = Icons.Default.HideImage, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallHideAvatarOverPhoto, showDividerAfter = true) { v ->
            onUpdateSettings { it.copy(inCallHideAvatarOverPhoto = v) }
        }
        SettingsToggleItem("شريط داكن أسفل الأزرار", "يعتّم الصورة خلف أزرار الاتصال لتبقى مقروءة", icon = Icons.Default.ViewAgenda, iconColor = SettingsBadgeColors.Slate, checked = settings.inCallDarkScrimBehindButtons, showDividerAfter = false) { v ->
            onUpdateSettings { it.copy(inCallDarkScrimBehindButtons = v) }
        }
    }
}
