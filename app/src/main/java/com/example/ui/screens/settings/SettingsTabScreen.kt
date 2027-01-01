package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.ContactEntry
import com.example.data.model.ToolsDestination
import com.example.system.FakeCallReceiver
import com.example.system.FloatingPreviewMode
import com.example.system.FloatingPreviewOverlay

@Composable
fun SettingsTabScreen(
    settings: AppSettings,
    hasContactsPerm: Boolean,
    hasCallLogPerm: Boolean,
    hasCallPhonePerm: Boolean,
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean = false,
    isScreeningHolder: Boolean,
    hasOverlayPerm: Boolean = false,
    quickReplies: List<String> = emptyList(),
    messagesTelemetry: MessagesTelemetry = MessagesTelemetry(),
    allContacts: List<ContactEntry> = emptyList(),
    onRequestOverlayPerm: () -> Unit = {},
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPinTab: (AppTab) -> Unit,
    onAddTag: (String) -> Unit,
    onRenameTag: (String, String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onSaveQuickRejectReplies: (List<String>) -> Unit = {},
    onUnpinAllThreads: () -> Unit = {},
    onClearAllQuickSlots: () -> Unit = {},
    onOpenCallPreview: () -> Unit,
    onOpenPrivacyVault: () -> Unit,
    onOpenBlocklist: () -> Unit = {},
    onOpenSpeedDial: () -> Unit = {},
    onOpenNotesHub: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onOpenToolsDestination: (ToolsDestination) -> Unit = {},
    onClearCallLogs: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onRequestPerms: () -> Unit,
    onRequestDialerRole: () -> Unit,
    onRequestSmsRole: () -> Unit = {},
    onRequestScreeningRole: () -> Unit,
    onTestFlash: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportVcf: () -> Unit,
    onResetSettings: () -> Unit,
) {
    val context = LocalContext.current
    val backStack = rememberSaveable(
        saver = listSaver(
            save = { list -> list.map { it.name } },
            restore = { saved ->
                saved.mapNotNull { name -> runCatching { SettingsRoute.valueOf(name) }.getOrNull() }
                    .ifEmpty { listOf(SettingsRoute.MAIN) }
                    .toMutableStateList()
            },
        ),
    ) { mutableStateListOf(SettingsRoute.MAIN) }
    val routeStateHolder = rememberSaveableStateHolder()
    val currentRoute = backStack.lastOrNull() ?: SettingsRoute.MAIN
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var openPreviewSection by remember { mutableStateOf<FloatingPreviewMode?>(null) }
    val isFloatingShowing by FloatingPreviewOverlay.isShowing.collectAsStateWithLifecycle()
    val cardCorner = settings.cardCornerRadiusDp.coerceIn(12, 28).dp

    var isNavigatingForward by remember { mutableStateOf(true) }

    fun navigate(route: SettingsRoute) {
        if (backStack.lastOrNull() != route) {
            isNavigatingForward = true
            backStack.add(route)
        }
    }

    fun goBack() {
        if (backStack.size > 1) {
            isNavigatingForward = false
            val popped = backStack.removeAt(backStack.lastIndex)
            routeStateHolder.removeState(popped.name)
        }
    }

    BackHandler(enabled = backStack.size > 1 || searchQuery.isNotBlank()) {
        if (backStack.size > 1) goBack() else searchQuery = ""
    }

    fun openFloatingFor(section: FloatingPreviewMode) {
        openPreviewSection = section
        if (hasOverlayPerm) {
            FloatingPreviewOverlay.show(
                context = context,
                mode = section,
                settings = settings,
                onClose = { openPreviewSection = null },
                onAnswerStyleChanged = if (section == FloatingPreviewMode.INCALL) {
                    { style -> onUpdateSettings { it.copy(answerStyle = style, answerStyleConfirmed = true) } }
                } else {
                    null
                },
            )
        }
    }

    LaunchedEffect(settings) { FloatingPreviewOverlay.updateSettings(settings) }
    LaunchedEffect(hasOverlayPerm, openPreviewSection) {
        val target = openPreviewSection
        if (hasOverlayPerm && target != null && !isFloatingShowing) {
            FloatingPreviewOverlay.show(
                context = context,
                mode = target,
                settings = settings,
                onClose = { openPreviewSection = null },
                onAnswerStyleChanged = if (target == FloatingPreviewMode.INCALL) {
                    { style -> onUpdateSettings { it.copy(answerStyle = style, answerStyleConfirmed = true) } }
                } else {
                    null
                },
            )
        }
    }
    LaunchedEffect(currentRoute) {
        if (
            currentRoute != SettingsRoute.KEYPAD &&
            currentRoute != SettingsRoute.APPEARANCE
        ) {
            openPreviewSection = null
            FloatingPreviewOverlay.hide()
        }
    }
    DisposableEffect(Unit) { onDispose { FloatingPreviewOverlay.hide() } }

    val searchIndex = remember { buildSettingsSearchIndex() }

    Surface(modifier = Modifier.fillMaxSize(), color = settingsScreenBg()) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                val dir = if (isNavigatingForward) -1 else 1
                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { w -> dir * (w / 5) } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { w -> -dir * (w / 8) } + fadeOut(tween(120)))
            },
            label = "settings_nav",
        ) { route ->
            routeStateHolder.SaveableStateProvider(key = route.name) {
                when (route) {
                SettingsRoute.MAIN -> SettingsMainHomePage(
                    settings = settings,
                    isDefaultDialer = isDefaultDialer,
                    isScreeningHolder = isScreeningHolder,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    searchIndex = searchIndex,
                    onNavigate = ::navigate,
                    onOpenToolsDestination = onOpenToolsDestination,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALLS -> CallsHubPage(onBack = ::goBack, onNavigate = ::navigate)
                SettingsRoute.ANSWER_STYLE -> AnswerStylePickerPage(
                    settings = settings,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                    onTryNow = onOpenCallPreview,
                )
                SettingsRoute.RINGTONE_VIBRATION -> RingtoneVibrationPage(
                    settings = settings,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                    onTestFlash = onTestFlash,
                    onShowMessage = onShowMessage,
                )
                SettingsRoute.CALL_SCREEN -> CallScreenSettingsPage(
                    settings = settings,
                    onOpenIncoming = { navigate(SettingsRoute.CALL_SCREEN_INCOMING) },
                    onOpenActive = { navigate(SettingsRoute.CALL_SCREEN_ACTIVE) },
                    onOpenOutgoing = { navigate(SettingsRoute.CALL_SCREEN_OUTGOING) },
                    onOpenCallPreview = onOpenCallPreview,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALL_SCREEN_INCOMING -> IncomingCallAppearancePage(
                    settings = settings,
                    onBack = ::goBack,
                    onOpenAnswerStyle = { navigate(SettingsRoute.ANSWER_STYLE) },
                    onOpenQuickReject = { navigate(SettingsRoute.QUICK_REJECT_REPLIES) },
                    onShowMessage = onShowMessage,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALL_SCREEN_ACTIVE -> ActiveCallAppearancePage(
                    settings = settings,
                    hasOverlayPerm = hasOverlayPerm,
                    onRequestOverlayPerm = onRequestOverlayPerm,
                    onOpenButtonOrder = { navigate(SettingsRoute.CALL_BUTTON_ORDER) },
                    onShowMessage = onShowMessage,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALL_SCREEN_OUTGOING -> OutgoingCallAppearancePage(
                    settings = settings,
                    onShowMessage = onShowMessage,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALL_BUTTON_ORDER -> CallButtonOrderPage(
                    settings = settings,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.RECENTS_CALLING -> RecentsAndCallingPage(
                    settings = settings,
                    cornerDp = cardCorner,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CONTACTS_SETTINGS -> ContactsSettingsPage(
                    settings = settings,
                    cornerDp = cardCorner,
                    onAddTag = onAddTag,
                    onRenameTag = onRenameTag,
                    onDeleteTag = onDeleteTag,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.KEYPAD -> KeypadSettingsPage(
                    settings = settings,
                    cornerDp = cardCorner,
                    hasOverlayPerm = hasOverlayPerm,
                    isFloatingShowing = isFloatingShowing && openPreviewSection == FloatingPreviewMode.KEYPAD,
                    onShowFloating = { openFloatingFor(FloatingPreviewMode.KEYPAD) },
                    onHideFloating = { openPreviewSection = null; FloatingPreviewOverlay.hide() },
                    onRequestOverlayPerm = onRequestOverlayPerm,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.TOOLS_SIMS -> ToolsAndSimsPage(
                    settings = settings,
                    cornerDp = cardCorner,
                    onOpenFakeCall = { navigate(SettingsRoute.FAKE_CALL) },
                    onOpenMessagesSettings = { navigate(SettingsRoute.MESSAGES_SETTINGS) },
                    onOpenSpeedDial = onOpenSpeedDial,
                    onOpenCallRecordings = { onOpenToolsDestination(ToolsDestination.CALL_RECORDINGS) },
                    onClearCallLogs = onClearCallLogs,
                    onShowMessage = onShowMessage,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.MESSAGES_SETTINGS -> MessagesSettingsPage(
                    settings = settings,
                    isDefaultSmsApp = isDefaultSms,
                    telemetry = messagesTelemetry,
                    showBack = true,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                    onRequestDefaultSms = onRequestSmsRole,
                    onUnpinAllThreads = onUnpinAllThreads,
                    onClearAllQuickSlots = onClearAllQuickSlots,
                    onShowMessage = onShowMessage,
                )
                SettingsRoute.CALL_RECORDINGS -> CallRecordingsPage(
                    settings = settings,
                    allContacts = allContacts,
                    onUpdateSettings = onUpdateSettings,
                    onBack = ::goBack,
                    onShowMessage = onShowMessage,
                )
                SettingsRoute.FAKE_CALL -> FakeCallPage(
                    onBack = ::goBack,
                    onSchedule = { name, phone, delaySec ->
                        FakeCallReceiver.schedule(context, name, phone, delaySec)
                        onShowMessage("تمت جدولة المكالمة الوهمية بعد $delaySec ثانية")
                        goBack()
                    },
                )
                SettingsRoute.QUICK_REJECT_REPLIES -> QuickRejectRepliesPage(
                    initialReplies = quickReplies,
                    onBack = ::goBack,
                    onSave = { list ->
                        onSaveQuickRejectReplies(list)
                        onShowMessage("تم حفظ ردود الرفض السريعة")
                    },
                )
                SettingsRoute.APPEARANCE -> AppearanceSettingsPage(
                    settings = settings,
                    cornerDp = cardCorner,
                    hasOverlayPerm = hasOverlayPerm,
                    isFloatingShowing = isFloatingShowing && openPreviewSection == FloatingPreviewMode.CONTACTS,
                    onShowFloating = { openFloatingFor(FloatingPreviewMode.CONTACTS) },
                    onHideFloating = { openPreviewSection = null; FloatingPreviewOverlay.hide() },
                    onRequestOverlayPerm = onRequestOverlayPerm,
                    onPinTab = onPinTab,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.CALL_BLOCKING -> CallBlockingEntryPage(
                    settings = settings,
                    onBack = ::goBack,
                    onOpenBlocklist = onOpenBlocklist,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.OTHER_APPS -> OtherAppsCallsPage(
                    settings = settings,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                )
                SettingsRoute.SYSTEM -> SystemAndAboutPage(
                    settings = settings,
                    cornerDp = cardCorner,
                    hasContactsPerm = hasContactsPerm,
                    hasCallLogPerm = hasCallLogPerm,
                    hasCallPhonePerm = hasCallPhonePerm,
                    isDefaultDialer = isDefaultDialer,
                    isDefaultSms = isDefaultSms,
                    isScreeningHolder = isScreeningHolder,
                    hasOverlayPerm = hasOverlayPerm,
                    onBack = ::goBack,
                    onUpdateSettings = onUpdateSettings,
                    onOpenPrivacyVault = onOpenPrivacyVault,
                    onOpenDiagnostics = onOpenDiagnostics,
                    onRequestPerms = onRequestPerms,
                    onRequestOverlayPerm = onRequestOverlayPerm,
                    onRequestDialerRole = onRequestDialerRole,
                    onRequestSmsRole = onRequestSmsRole,
                    onRequestScreeningRole = onRequestScreeningRole,
                    onExportBackup = onExportBackup,
                    onImportBackup = onImportBackup,
                    onExportVcf = onExportVcf,
                    onResetSettings = onResetSettings,
                )
            }
            }
        }
    }
}

