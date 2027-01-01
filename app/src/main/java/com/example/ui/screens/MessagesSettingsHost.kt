package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.QuickReplyEntity
import com.example.data.model.AppSettings
import com.example.data.prefs.SmsExtrasState
import com.example.system.ScheduledSmsStore
import com.example.system.SmsThreadSummary
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.screens.settings.MessagesSettingsPage
import com.example.ui.screens.settings.buildMessagesTelemetry

@Composable
internal fun MessagesHeaderSimPill(
    settings: AppSettings,
    onUpdateSmsSim: (Int) -> Unit,
) {
    val simColor = when (settings.defaultSmsSim) {
        1 -> simColorFor(settings.sim1ColorHex, 1)
        2 -> simColorFor(settings.sim2ColorHex, 2)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val simIcon = when (settings.defaultSmsSim) {
        1 -> simIconFor(settings.sim1IconName)
        2 -> simIconFor(settings.sim2IconName)
        else -> simIconFor("SIM")
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = when (settings.defaultSmsSim) {
            1, 2 -> simColor.copy(alpha = 0.16f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        onClick = { onUpdateSmsSim((settings.defaultSmsSim + 1) % 3) },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("messages_sim_switcher"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(simIcon, contentDescription = "شريحة الرسائل", modifier = Modifier.size(15.dp), tint = simColor)
            Text(
                text = when (settings.defaultSmsSim) {
                    1 -> settings.sim1Label.take(10)
                    2 -> settings.sim2Label.take(10)
                    else -> "تلقائي"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = simColor,
            )
        }
    }
}

@Composable
internal fun MessagesSettingsOverlayHost(
    context: Context,
    settings: AppSettings,
    isDefaultSmsApp: Boolean,
    smsThreads: List<SmsThreadSummary>,
    smsExtras: SmsExtrasState,
    quickReplies: List<QuickReplyEntity>,
    draftNumber: String,
    draftBody: String,
    showAddTemplate: Boolean,
    showScheduledDialog: Boolean,
    onSetShowAddTemplate: (Boolean) -> Unit,
    onSetShowScheduledDialog: (Boolean) -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRequestDefaultSms: () -> Unit,
    onExportSmsBackup: () -> Unit,
    onAddQuickReply: (title: String, body: String, category: String) -> Unit,
    onDeleteQuickReply: (Long) -> Unit,
    onUnpinAllThreads: () -> Unit,
    onClearAllQuickSlots: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val scheduledCount = remember(showScheduledDialog) {
        runCatching { ScheduledSmsStore(context).loadAll().size }.getOrDefault(0)
    }
    val telemetry = remember(smsThreads, smsExtras, quickReplies, scheduledCount) {
        buildMessagesTelemetry(
            threads = smsThreads,
            extras = smsExtras,
            templateCount = quickReplies.size,
            scheduledCount = scheduledCount,
        )
    }
    MessagesSettingsPage(
        settings = settings,
        isDefaultSmsApp = isDefaultSmsApp,
        telemetry = telemetry,
        quickReplies = quickReplies,
        showBack = true,
        onBack = onBack,
        onUpdateSettings = onUpdateSettings,
        onRequestDefaultSms = onRequestDefaultSms,
        onOpenScheduledSms = { onSetShowScheduledDialog(true) },
        onExportSmsBackup = onExportSmsBackup,
        onAddTemplateClick = { onSetShowAddTemplate(true) },
        onDeleteTemplate = onDeleteQuickReply,
        onUnpinAllThreads = onUnpinAllThreads,
        onClearAllQuickSlots = onClearAllQuickSlots,
        onShowMessage = onShowMessage,
    )
    if (showAddTemplate) {
        AddMessageTemplateDialog(
            onDismiss = { onSetShowAddTemplate(false) },
            onSave = { title, body, cat ->
                onAddQuickReply(title, body, cat)
                onSetShowAddTemplate(false)
            },
        )
    }
    if (showScheduledDialog) {
        SmsScheduledDialog(
            initialAddress = draftNumber,
            initialBody = draftBody,
            defaultSim = settings.defaultSmsSim,
            sim1Label = settings.sim1Label,
            sim2Label = settings.sim2Label,
            onDismiss = { onSetShowScheduledDialog(false) },
            onShowMessage = onShowMessage,
        )
    }
}
