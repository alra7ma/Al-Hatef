package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.WifiCalling3
import androidx.compose.ui.graphics.vector.ImageVector

data class CallButtonIconOption(
    val key: String,
    val labelAr: String,
    val icon: ImageVector,
)

val CALL_BUTTON_ICON_OPTIONS: List<CallButtonIconOption> = listOf(
    CallButtonIconOption("PHONE", "سماعة", Icons.Default.Call),
    CallButtonIconOption("PHONE_IN_TALK", "مكالمة نشطة", Icons.Default.PhoneInTalk),
    CallButtonIconOption("CALL_MADE", "صادر", Icons.AutoMirrored.Filled.CallMade),
    CallButtonIconOption("HEADSET_MIC", "سماعة رأس", Icons.Default.HeadsetMic),
    CallButtonIconOption("WIFI_CALLING", "اتصال ذكي", Icons.Default.WifiCalling3),
)

val CALL_BUTTON_ICON_KEYS: Set<String> = CALL_BUTTON_ICON_OPTIONS.map { it.key }.toSet()

fun callButtonIconFor(key: String): ImageVector =
    CALL_BUTTON_ICON_OPTIONS.firstOrNull { it.key == key }?.icon ?: Icons.Default.Call
