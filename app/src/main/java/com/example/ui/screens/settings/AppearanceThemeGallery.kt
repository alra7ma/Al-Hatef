package com.example.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Elderly
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeMode
import com.example.ui.components.appCardBorder
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmoledSurfaceHigh
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamSurfaceHigh
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OceanPrimary
import com.example.ui.theme.OceanSoft
import com.example.ui.theme.RoyalGoldDark
import com.example.ui.theme.RoyalGoldPrimary
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.ui.theme.SalmonPrimaryDark
import com.example.ui.theme.SalmonSoft
import com.example.util.ArabicPhoneUtils
import kotlin.math.roundToInt

private data class ThemeSwatchColors(
    val bg: Color,
    val card: Color,
    val accent: Color,
    val secondary: Color,
    val isSystemSplit: Boolean = false,
    val isDynamicGradient: Boolean = false,
)

private fun swatchFor(mode: AppThemeMode): ThemeSwatchColors = when (mode) {
    AppThemeMode.SALMON_LIGHT -> ThemeSwatchColors(CreamBackground, CreamSurfaceHigh, SalmonDeep, SalmonPrimary)
    AppThemeMode.SALMON_DARK -> ThemeSwatchColors(ObsidianBackground, ObsidianSurfaceHigh, SalmonPrimaryDark, SalmonPrimary)
    AppThemeMode.AMOLED -> ThemeSwatchColors(AmoledBlack, AmoledSurfaceHigh, SalmonPrimaryDark, SalmonPrimary)
    AppThemeMode.SYSTEM -> ThemeSwatchColors(CreamBackground, CreamSurfaceHigh, SalmonDeep, ObsidianBackground, isSystemSplit = true)
    AppThemeMode.EMERALD -> ThemeSwatchColors(Color(0xFFF6FCF9), EmeraldSoft, EmeraldPrimary, Color(0xFF2CA58D))
    AppThemeMode.OCEAN -> ThemeSwatchColors(Color(0xFFF6F9FE), OceanSoft, OceanPrimary, Color(0xFF3C82CF))
    AppThemeMode.ROYAL_GOLD -> ThemeSwatchColors(Color(0xFF12100B), Color(0xFF2B2519), RoyalGoldDark, RoyalGoldPrimary)
    AppThemeMode.DYNAMIC -> ThemeSwatchColors(CreamBackground, SalmonSoft, SalmonDeep, OceanPrimary, isDynamicGradient = true)
}

@Composable
internal fun AppearanceThemeGallerySection(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsSectionHeader("السمة اللونية")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(AppThemeMode.entries, key = { it.name }) { mode ->
                val selected = settings.themeMode == mode
                val swatch = swatchFor(mode)
                val borderColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    label = "theme_border_${mode.name}",
                )
                Surface(
                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .width(110.dp)
                        .testTag("theme_swatch_${mode.name.lowercase()}"),
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    when {
                                        swatch.isSystemSplit -> Modifier.background(
                                            Brush.linearGradient(
                                                0.0f to CreamBackground,
                                                0.5f to CreamBackground,
                                                0.5f to ObsidianBackground,
                                                1.0f to ObsidianBackground,
                                            )
                                        )
                                        swatch.isDynamicGradient -> Modifier.background(
                                            Brush.linearGradient(listOf(SalmonSoft, OceanSoft, EmeraldSoft))
                                        )
                                        else -> Modifier.background(swatch.bg)
                                    }
                                )
                                .padding(7.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(swatch.accent),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(42.dp)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(swatch.card),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(swatch.card),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.68f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(swatch.secondary.copy(alpha = 0.5f)),
                                )
                            }
                            if (selected) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(20.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "مختار",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = mode.labelAr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.heightIn(min = 34.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppearanceTypographyAndSizesSection(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val previewRadius = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
    val previewAvatar = settings.avatarSizeDp.coerceIn(32, 64).dp
    val previewPad = settings.listRowPaddingDp.coerceIn(6, 22).dp
    val fontPct = (settings.fontScale * 100).roundToInt()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsSectionHeader("الخط وأحجام العناصر")
        SettingsGroupedCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(previewRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                    border = appCardBorder(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = previewPad),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (settings.showAvatars) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(previewAvatar),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "أ",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontSize = (settings.avatarSizeDp * 0.36f).sp,
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "معاينة فورية للخط والبطاقة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = ArabicPhoneUtils.formatLtr("01012345678"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("مقياس الخط العام", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "$fontPct%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
                Slider(
                    value = settings.fontScale,
                    onValueChange = { v -> onUpdateSettings { it.copy(fontScale = v.coerceIn(0.8f, 1.4f)) } },
                    valueRange = 0.8f..1.4f,
                    modifier = Modifier.testTag("appearance_font_scale_slider"),
                )
                SettingsIntSliderRow("حجم الصورة الدائرية في القوائم", settings.avatarSizeDp, 32..64, "dp") { v ->
                    onUpdateSettings { it.copy(avatarSizeDp = v) }
                }
                SettingsIntSliderRow("المسافة العمودية لصفوف القوائم", settings.listRowPaddingDp, 6..22, "dp") { v ->
                    onUpdateSettings { it.copy(listRowPaddingDp = v) }
                }
                SettingsIntSliderRow("استدارة البطاقات ومربعات البحث", settings.cardCornerRadiusDp, 8..28, "dp") { v ->
                    onUpdateSettings { it.copy(cardCornerRadiusDp = v) }
                }
            }
        }
    }
}

@Composable
internal fun AppearanceComfortModesSection(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsSectionHeader("أوضاع القراءة والراحة")
        SettingsGroupedCard {
            SettingsToggleItem(
                title = "إظهار الصور الرمزية",
                icon = Icons.Default.AccountCircle,
                iconColor = SettingsBadgeColors.Indigo,
                checked = settings.showAvatars,
                showDividerAfter = true,
            ) { v -> onUpdateSettings { it.copy(showAvatars = v) } }
            SettingsToggleItem(
                title = "كثافة مضغوطة",
                subtitle = "مساحات أقل لعرض عدد أكبر من الصفوف",
                icon = Icons.Default.ViewCompact,
                iconColor = SettingsBadgeColors.Blue,
                checked = settings.compactDensity,
                showDividerAfter = true,
            ) { v -> onUpdateSettings { it.copy(compactDensity = v) } }
            SettingsToggleItem(
                title = "تباين عالٍ لسهولة القراءة",
                icon = Icons.Default.Contrast,
                iconColor = SettingsBadgeColors.Slate,
                checked = settings.highContrast,
                showDividerAfter = true,
            ) { v -> onUpdateSettings { it.copy(highContrast = v) } }
            SettingsToggleItem(
                title = "وضع كبار السن",
                subtitle = "أزرار وخطوط أكبر لتصفح مريح",
                icon = Icons.Default.Elderly,
                iconColor = SettingsBadgeColors.Green,
                checked = settings.elderlyMode,
                showDividerAfter = true,
            ) { v -> onUpdateSettings { it.copy(elderlyMode = v) } }
            SettingsToggleItem(
                title = "وضع القيادة",
                subtitle = "تكبير أزرار الاتصال لتقليل التشتيت",
                icon = Icons.Default.DirectionsCar,
                iconColor = SettingsBadgeColors.Orange,
                checked = settings.driverMode,
                showDividerAfter = false,
            ) { v -> onUpdateSettings { it.copy(driverMode = v) } }
        }
    }
    Spacer(Modifier.height(4.dp))
}
