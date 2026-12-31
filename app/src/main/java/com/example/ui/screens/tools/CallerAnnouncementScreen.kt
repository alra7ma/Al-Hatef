package com.example.ui.screens.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.call.CallerAnnouncementHelper
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppIconBadgeShape
import com.example.ui.components.appCardBorder
import com.example.ui.components.appFilterChipColors
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.SimTwoColor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CallerAnnouncementScreen(
    settings: AppSettings,
    allContacts: List<ContactEntry> = emptyList(),
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTestSpeak: (phrase: String, speechRate: Float, pitch: Float) -> Unit,
    onStopSpeak: () -> Unit,
    onBack: () -> Unit,
) {
    DisposableEffect(Unit) {
        onDispose { onStopSpeak() }
    }

    val previewPhrase = remember(
        settings.announcePrefix,
        settings.announceSpeakSimName,
        settings.announceSpeakTagOrOrg,
        settings.sim1Label,
        settings.hideCallerOnLockscreen,
    ) {
        CallerAnnouncementHelper.formatPreviewPhrase(settings)
    }

    val rateFormatted = remember(settings.announceSpeechRate) {
        val tenths = (settings.announceSpeechRate * 10f).roundToInt() / 10f
        "$tenths× • ${CallerAnnouncementHelper.speechRateLabel(settings.announceSpeechRate)}"
    }
    val pitchFormatted = remember(settings.announcePitch) {
        val tenths = (settings.announcePitch * 10f).roundToInt() / 10f
        "$tenths× • ${CallerAnnouncementHelper.pitchLabel(settings.announcePitch)}"
    }

    ToolsSubScreenScaffold(title = stringResource(R.string.announce_screen_title), onBack = onBack) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            item {
                Card(
                    shape = AppCardShape,
                    border = appCardBorder(alpha = if (settings.announceCallerEnabled) 0.6f else 0.35f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (settings.announceCallerEnabled) {
                            CallIncomingGreen.copy(alpha = 0.09f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = AppIconBadgeShape,
                            color = CallIncomingGreen.copy(alpha = if (settings.announceCallerEnabled) 0.2f else 0.1f),
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = if (settings.announceCallerEnabled) CallIncomingGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                stringResource(R.string.announce_master_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (settings.announceCallerEnabled) {
                                    "مفعّل • يظهر هذا القسم في الأدوات بكل إعداداته"
                                } else {
                                    "معطّل • عند التفعيل سيظهر القسم في الأدوات"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.announceCallerEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(announceCallerEnabled = v) } },
                            modifier = Modifier.testTag("announce_master_switch"),
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = settings.announceCallerEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Preview & Live Test Card
                        AnnounceCard(title = "معاينة وتجربة النطق", icon = Icons.AutoMirrored.Filled.VolumeUp) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        "سيتم نطق العبارة التالية:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        "«$previewPhrase»",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            if (settings.hideCallerOnLockscreen) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Security,
                                        contentDescription = null,
                                        tint = CallBlockedAmber,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        "خصوصية شاشة القفل مفعّلة: سيُنطق «مكالمة واردة» بدون الاسم لحماية خصوصيتك.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        onTestSpeak(
                                            previewPhrase,
                                            settings.announceSpeechRate,
                                            settings.announcePitch,
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CallIncomingGreen),
                                    modifier = Modifier.weight(1f).testTag("announce_test_btn"),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تجربة النطق", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onStopSpeak,
                                    modifier = Modifier.testTag("announce_stop_btn"),
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("إيقاف")
                                }
                            }
                        }

                        // Phrasing & Repeat Card
                        AnnounceCard(title = "العبارة والتكرار والتوقيت", icon = Icons.Default.RecordVoiceOver) {
                            Text(
                                "المقدمة قبل الاسم",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                CallerAnnouncementHelper.prefixOptions.forEach { opt ->
                                    FilterChip(
                                        selected = settings.announcePrefix == opt.value,
                                        onClick = { onUpdateSettings { it.copy(announcePrefix = opt.value) } },
                                        label = { Text(opt.labelAr) },
                                        colors = appFilterChipColors(),
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            AnnounceSwitchRow(
                                icon = Icons.Default.SimCard,
                                tint = SimTwoColor,
                                title = "ذكر اسم الشريحة",
                                subtitle = "مثال: على ${settings.sim1Label.ifBlank { "الشريحة 1" }}",
                                checked = settings.announceSpeakSimName,
                            ) { v -> onUpdateSettings { it.copy(announceSpeakSimName = v) } }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            AnnounceSwitchRow(
                                icon = Icons.AutoMirrored.Filled.Label,
                                tint = FavoriteGold,
                                title = stringResource(R.string.announce_speak_tag_title),
                                subtitle = stringResource(R.string.announce_speak_tag_subtitle),
                                checked = settings.announceSpeakTagOrOrg,
                            ) { v -> onUpdateSettings { it.copy(announceSpeakTagOrOrg = v) } }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Text(
                                "عدد مرات النطق",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1 to "مرة واحدة", 2 to "مرتان", 3 to "3 مرات").forEach { (count, label) ->
                                    FilterChip(
                                        selected = settings.announceRepeatCount == count,
                                        onClick = { onUpdateSettings { it.copy(announceRepeatCount = count) } },
                                        label = { Text(label) },
                                        colors = appFilterChipColors(),
                                        modifier = Modifier.testTag("announce_repeat_$count"),
                                    )
                                }
                            }
                            AnimatedVisibility(visible = settings.announceRepeatCount > 1) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "الفاصل بين التكرارات",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CallerAnnouncementHelper.repeatIntervalOptionsSec.forEach { sec ->
                                            FilterChip(
                                                selected = settings.announceRepeatIntervalSec == sec,
                                                onClick = { onUpdateSettings { it.copy(announceRepeatIntervalSec = sec) } },
                                                label = { Text("$sec ث") },
                                                colors = appFilterChipColors(),
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Text(
                                "التأخير قبل بدء النطق",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CallerAnnouncementHelper.delayOptionsSec.forEach { sec ->
                                    FilterChip(
                                        selected = settings.announceDelaySec == sec,
                                        onClick = { onUpdateSettings { it.copy(announceDelaySec = sec) } },
                                        label = { Text(if (sec == 0) "فوراً" else "$sec ث") },
                                        colors = appFilterChipColors(),
                                    )
                                }
                            }
                        }

                        // Voice Tuning Card
                        AnnounceCard(
                            title = "سرعة ونبرة الصوت",
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            trailing = {
                                TextButton(
                                    onClick = {
                                        onUpdateSettings {
                                            it.copy(announceSpeechRate = 1.0f, announcePitch = 1.0f)
                                        }
                                    },
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("افتراضي")
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("سرعة النطق", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(rateFormatted, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = settings.announceSpeechRate.coerceIn(0.7f, 1.4f),
                                onValueChange = { v ->
                                    val snapped = (v * 10f).roundToInt() / 10f
                                    onUpdateSettings { it.copy(announceSpeechRate = snapped) }
                                },
                                valueRange = 0.7f..1.4f,
                                steps = 6,
                                modifier = Modifier.testTag("announce_rate_slider"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("نبرة الصوت", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(pitchFormatted, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = settings.announcePitch.coerceIn(0.8f, 1.3f),
                                onValueChange = { v ->
                                    val snapped = (v * 10f).roundToInt() / 10f
                                    onUpdateSettings { it.copy(announcePitch = snapped) }
                                },
                                valueRange = 0.8f..1.3f,
                                steps = 4,
                                modifier = Modifier.testTag("announce_pitch_slider"),
                            )
                        }

                        // Conditions & Rules Card
                        AnnounceCard(title = "شروط وقواعد النطق", icon = Icons.Default.Security) {
                            AnnounceSwitchRow(
                                icon = Icons.Default.PersonOff,
                                tint = CallOutgoingBlue,
                                title = "نطق الأرقام غير المسجلة",
                                subtitle = "إيقاف هذا الخيار يقصر النطق على جهات الاتصال المحفوظة فقط",
                                checked = settings.announceUnknownCallers,
                            ) { v -> onUpdateSettings { it.copy(announceUnknownCallers = v) } }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            AnnounceSwitchRow(
                                icon = Icons.Default.NotificationsOff,
                                tint = CallBlockedAmber,
                                title = "إيقاف النطق في وضع الصامت والاهتزاز",
                                subtitle = "يحترم وضع الرنين الحالي للجهاز تلقائياً",
                                checked = settings.announceRespectSilent,
                            ) { v -> onUpdateSettings { it.copy(announceRespectSilent = v) } }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            AnnounceSwitchRow(
                                icon = Icons.Default.Headset,
                                tint = CallIncomingGreen,
                                title = "النطق عند توصيل سماعة فقط",
                                subtitle = "ينطق فقط عند وجود سماعة سلكية أو بلوتوث متصلة",
                                checked = settings.announceHeadsetOnly,
                            ) { v -> onUpdateSettings { it.copy(announceHeadsetOnly = v) } }
                        }

                        CallerAnnouncementExceptionsCard(
                            settings = settings,
                            allContacts = allContacts,
                            onUpdateSettings = onUpdateSettings,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnounceCard(
    title: String,
    icon: ImageVector,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        shape = AppCardShape,
        border = appCardBorder(alpha = 0.45f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun AnnounceSwitchRow(
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = AppIconBadgeShape,
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
