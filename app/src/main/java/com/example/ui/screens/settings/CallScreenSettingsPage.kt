package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.call.CALL_BG_PRESETS
import com.example.call.resolveCallBgColors
import com.example.data.model.AppSettings
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppIconBadgeShape
import com.example.ui.components.AppPillShape
import com.example.ui.components.appCardBorder
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.SalmonPrimary

@Composable
internal fun CallScreenSettingsPage(
    settings: AppSettings,
    onOpenIncoming: () -> Unit,
    onOpenActive: () -> Unit,
    onOpenOutgoing: () -> Unit,
    onOpenCallPreview: () -> Unit,
    onOpenButtonOrder: () -> Unit,
    onOpenAnswerStyle: () -> Unit,
    onOpenQuickReject: () -> Unit,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val incomingBg = settings.inCallIncomingBgStyle.ifBlank { settings.inCallBgStyle }
    val activeBg = settings.inCallActiveBgStyle.ifBlank { incomingBg }
    val outgoingBg = settings.inCallOutgoingBgStyle.ifBlank { settings.inCallBgStyle }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsPageHeader(
                title = "شاشة المكالمة والخلفيات",
                subtitle = "اختر القسم لتخصيص الخلفية والمظهر مع معاينة احترافية حية لكل حالة",
                showBack = true,
                onBack = onBack,
            )
        }
        item {
            SettingsSectionHeader("أقسام شاشة المكالمة (3 أقسام)")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CallScreenSectionCard(
                    title = "المكالمة الواردة ومظهرها",
                    subtitle = "خلفية الرنين، طريقة الرد (${settings.answerStyle.labelAr})، والأزرار السريعة",
                    badgeText = "معاينة واردة",
                    icon = Icons.AutoMirrored.Filled.CallReceived,
                    accentColor = CallIncomingGreen,
                    bgStyleKey = incomingBg,
                    onClick = onOpenIncoming,
                )
                CallScreenSectionCard(
                    title = "المكالمة الجارية ومظهرها",
                    subtitle = "خلفية الاتصال، المؤقت، ترتيب وأحجام الأزرار، والفقاعة العائمة",
                    badgeText = "معاينة جارية",
                    icon = Icons.Default.PhoneInTalk,
                    accentColor = SalmonPrimary,
                    bgStyleKey = activeBg,
                    onClick = onOpenActive,
                )
                CallScreenSectionCard(
                    title = "المكالمة الصادرة ومظهرها",
                    subtitle = "خلفية الاتصال الصادر، مظهر المتصل، وملخص ما بعد المكالمة",
                    badgeText = "معاينة صادرة",
                    icon = Icons.AutoMirrored.Filled.CallMade,
                    accentColor = CallOutgoingBlue,
                    bgStyleKey = outgoingBg,
                    onClick = onOpenOutgoing,
                )
            }
        }
        item {
            SettingsSectionHeader("الخلفية الافتراضية المشتركة")
            SettingsGroupedCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "تُستخدم تلقائياً لأي قسم لا يملك خلفية خاصة به.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CALL_BG_PRESETS, key = { "default_${it.first}" }) { (key, label) ->
                            val isSelected = settings.inCallBgStyle == key
                            val colors = resolveCallBgColors(key)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onUpdateSettings { it.copy(inCallBgStyle = key) } }
                                    .padding(2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 54.dp, height = 66.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.verticalGradient(colors))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) settingsAccent() else Color.White.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(14.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, contentDescription = "مختار", tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            SettingsSectionHeader("اختصارات سريعة")
            SettingsGroupedCard {
                SettingsNavRow(
                    title = "نمط الرد على المكالمات",
                    subtitle = "11 طريقة مختلفة للرد والرفض",
                    valueText = settings.answerStyle.labelAr,
                    icon = Icons.Default.TouchApp,
                    iconColor = SettingsBadgeColors.Green,
                    showDividerAfter = true,
                    onClick = onOpenAnswerStyle,
                )
                SettingsNavRow(
                    title = "ترتيب أزرار شاشة المكالمة",
                    subtitle = "نقل الأزرار للأعلى أو للأسفل",
                    icon = Icons.Default.Tune,
                    iconColor = SettingsBadgeColors.Amber,
                    showDividerAfter = true,
                    onClick = onOpenButtonOrder,
                )
                SettingsNavRow(
                    title = "ردود الرفض السريعة",
                    subtitle = "رسائل جاهزة تُرسل عند الرفض",
                    icon = Icons.AutoMirrored.Filled.Message,
                    iconColor = SettingsBadgeColors.Blue,
                    showDividerAfter = false,
                    onClick = onOpenQuickReject,
                )
            }
        }
        item {
            Button(
                onClick = onOpenCallPreview,
                shape = AppPillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = settingsAccent(),
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("معاينة شاشة المكالمة بملء الشاشة", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CallScreenSectionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    accentColor: Color,
    bgStyleKey: String,
    onClick: () -> Unit,
) {
    val swatchColors = resolveCallBgColors(bgStyleKey)
    Surface(
        onClick = onClick,
        shape = AppCardShape,
        color = settingsCardBg(),
        border = appCardBorder(alpha = 0.45f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 64.dp)
                    .clip(AppIconBadgeShape)
                    .background(Brush.verticalGradient(swatchColors))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), AppIconBadgeShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
                Spacer(Modifier.height(1.dp))
                Surface(
                    shape = AppPillShape,
                    color = accentColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "فتح $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
