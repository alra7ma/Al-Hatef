package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppTab
import com.example.data.model.ToolsDestination
import com.example.system.AlHatefWidgetProvider
import com.example.system.FloatingPreviewOverlay
import com.example.system.SmsDeliverReceiver
import com.example.ui.theme.AlHatefTheme
import com.example.ui.viewmodel.AlHatefViewModel
import com.example.util.ArabicPhoneUtils

class MainActivity : ComponentActivity() {
    private val viewModel: AlHatefViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleDialIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            AlHatefTheme(
                themeMode = settings.themeMode,
                fontScale = settings.fontScale,
                highContrast = settings.highContrast,
                elderlyMode = settings.elderlyMode,
            ) {
                AlHatefRoot(
                    app = application as AlHatefApp,
                    viewModel = viewModel,
                    onExitApp = { finish() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDialIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkClipboard()
        viewModel.refreshSmsAndRoles()
    }

    override fun onDestroy() {
        if (isFinishing) FloatingPreviewOverlay.hide()
        super.onDestroy()
    }

    private fun handleDialIntent(intent: Intent?) {
        if (intent == null) return
        val target = intent.getStringExtra(AlHatefWidgetProvider.EXTRA_START_TARGET)
        val smsAddrExtra = intent.getStringExtra(SmsDeliverReceiver.EXTRA_SMS_ADDRESS)
        if (target == "EMERGENCY") {
            viewModel.openTools(ToolsDestination.EMERGENCY_CARD)
        } else if (!target.isNullOrBlank()) {
            runCatching { AppTab.valueOf(target) }.getOrNull()?.let { tab ->
                viewModel.setTab(tab)
            }
        }
        if (!smsAddrExtra.isNullOrBlank()) {
            viewModel.setTab(AppTab.MESSAGES)
            viewModel.openSmsThread(smsAddrExtra)
        }
        when (intent.action) {
            Intent.ACTION_DIAL, Intent.ACTION_VIEW, Intent.ACTION_SENDTO, Intent.ACTION_SEND -> {
                val scheme = intent.data?.scheme?.lowercase().orEmpty()
                if (scheme in listOf("sms", "smsto", "mms", "mmsto")) {
                    val addr = android.net.Uri.decode(intent.data?.encodedSchemeSpecificPart?.substringBefore("?").orEmpty())
                    viewModel.setTab(AppTab.MESSAGES)
                    if (addr.isNotBlank()) viewModel.openSmsThread(addr)
                } else if (scheme == "tel" || intent.action == Intent.ACTION_DIAL) {
                    val number = intent.data?.schemeSpecificPart.orEmpty()
                    if (number.isNotBlank()) {
                        viewModel.updateDialInput(number)
                        viewModel.setTab(AppTab.KEYPAD)
                    }
                }
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
                ArabicPhoneUtils.looksLikePhoneNumber(text)?.let { num ->
                    viewModel.updateDialInput(num)
                    viewModel.setTab(AppTab.KEYPAD)
                }
            }
        }
    }
}
