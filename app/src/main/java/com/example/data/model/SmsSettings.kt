package com.example.data.model

/**
 * Grouped SMS & messaging preferences extracted from [AppSettings] so the top-level
 * settings data class stays safely below the JVM 255-parameter constructor slot limit.
 */
data class SmsSettings(
    val showSimBadges: Boolean = true,
    val showSearchBar: Boolean = true,
    val showPinnedRow: Boolean = true,
    val showArchiveChip: Boolean = true,
    val showSenderPrefix: Boolean = true,
    val previewLines: Int = 2,
    val showDayHeaders: Boolean = true,
    val showStarButtons: Boolean = true,
    val showCharCounter: Boolean = true,
    val hideNotificationContent: Boolean = false,
    val signatureEnabled: Boolean = false,
    val signatureText: String = "",
    val defaultMode: String = "AUTO",
)
