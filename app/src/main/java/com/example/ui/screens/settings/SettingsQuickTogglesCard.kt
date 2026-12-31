package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import com.example.data.model.AppSettings
import kotlin.math.roundToInt

@Composable
internal fun SettingsQuickTogglesCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenCallerAnnouncement: () -> Unit = {},
) {
    SettingsSectionHeader("ميزات سريعة")
    SettingsGroupedCard {
        SettingsToggleItem(
            title = "تفعيل الصامت عند قلب الهاتف",
            subtitle = "قلب الهاتف على وجهه يكتم صوت الرنين فوراً",
            icon = Icons.Default.ScreenRotation,
            iconColor = SettingsBadgeColors.Purple,
            checked = settings.flipToSilence,
            showDividerAfter = true,
        ) { v ->
            onUpdateSettings { it.copy(flipToSilence = v) }
        }
        SettingsToggleItem(
            title = "وضع الجيب",
            subtitle = "تجاهل اللمسات غير المقصودة حين يكون الهاتف في جيبك",
            icon = Icons.Default.Sensors,
            iconColor = SettingsBadgeColors.Orange,
            checked = settings.pocketModeEnabled,
            showDividerAfter = true,
        ) { v ->
            onUpdateSettings { it.copy(pocketModeEnabled = v) }
        }
        SettingsToggleItem(
            title = "نطق اسم المتصل",
            subtitle = if (settings.announceCallerEnabled) {
                "مفعّل • يظهر الآن قسمه المخصص في تبويب الأدوات"
            } else {
                "عند التفعيل سيظهر قسمه المخصص في تبويب الأدوات"
            },
            icon = Icons.Default.RecordVoiceOver,
            iconColor = SettingsBadgeColors.Emerald,
            checked = settings.announceCallerEnabled,
            showDividerAfter = true,
        ) { v ->
            onUpdateSettings { it.copy(announceCallerEnabled = v) }
        }
        AnimatedVisibility(
            visible = settings.announceCallerEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            val rateText = (settings.announceSpeechRate * 10f).roundToInt() / 10f
            val repeatText = when (settings.announceRepeatCount.coerceIn(1, 3)) {
                2 -> "مرتان"
                3 -> "3 مرات"
                else -> "مرة واحدة"
            }
            SettingsNavRow(
                title = "إعدادات نطق اسم المتصل",
                subtitle = "في الأدوات • $repeatText • السرعة ${rateText}×",
                valueText = "الأدوات",
                icon = Icons.Default.Tune,
                iconColor = SettingsBadgeColors.Emerald,
                showDividerAfter = true,
                onClick = onOpenCallerAnnouncement,
            )
        }
        SettingsToggleItem(
            title = "إظهار بطاقتي أعلى جهات الاتصال",
            subtitle = "عرض بطاقة معلوماتك الشخصية أعلى تبويب الأسماء",
            icon = Icons.Default.Badge,
            iconColor = SettingsBadgeColors.Blue,
            checked = settings.showMyCardInContacts,
            showDividerAfter = false,
        ) { v ->
            onUpdateSettings { it.copy(showMyCardInContacts = v) }
        }
    }
}
