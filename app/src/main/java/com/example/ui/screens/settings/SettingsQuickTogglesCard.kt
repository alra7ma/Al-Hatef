package com.example.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.runtime.Composable
import com.example.data.model.AppSettings

@Composable
internal fun SettingsQuickTogglesCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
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
            subtitle = "نطق اسم أو رقم المتصل بالعربية أثناء الرنين",
            icon = Icons.Default.RecordVoiceOver,
            iconColor = SettingsBadgeColors.Emerald,
            checked = settings.announceCallerEnabled,
            showDividerAfter = true,
        ) { v ->
            onUpdateSettings { it.copy(announceCallerEnabled = v) }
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
