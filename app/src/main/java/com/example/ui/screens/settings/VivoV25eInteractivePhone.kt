package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AnswerStyle
import com.example.data.model.AppSettings
import com.example.system.FloatingPreviewData
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.FavoriteGold

internal data class PreviewCallSession(
    val mode: VivoCallPreviewMode,
    val callerName: String,
    val callerNumber: String,
    val simSlot: Int = 1,
)

/**
 * Full interactive Vivo V25e mini-phone replica.
 * Supports browsing all 5 tabs (المفضلة، السجل، الأرقام، الأسماء، الإعدادات) and launching or
 * receiving live interactive calls seamlessly inside the same phone shell.
 */
@Composable
fun VivoV25eInteractivePhone(
    settings: AppSettings,
    initialTab: Int = 2,
    initialCallMode: VivoCallPreviewMode? = null,
    scale: Float = 1f,
    interactive: Boolean = true,
    showLabel: Boolean = false,
    labelText: String = "معاينة حية • Vivo V25e",
    onSelectAnswerStyle: ((AnswerStyle) -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewportWidthDp: Dp = VIVO_VIEWPORT_W_DP,
    viewportHeightDp: Dp = VIVO_VIEWPORT_H_DP,
) {
    val realLogs by FloatingPreviewData.callLogs.collectAsStateWithLifecycle()
    val realContacts by FloatingPreviewData.contacts.collectAsStateWithLifecycle()
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var activeCall by remember(initialCallMode) {
        mutableStateOf(
            initialCallMode?.let { mode ->
                val (name, num, _) = FloatingPreviewData.pickCallerSample(realLogs, realContacts)
                PreviewCallSession(mode = mode, callerName = name, callerNumber = num)
            },
        )
    }

    fun startCall(mode: VivoCallPreviewMode, name: String? = null, number: String? = null, simSlot: Int = 1) {
        val sample = FloatingPreviewData.pickCallerSample(realLogs, realContacts)
        val resolvedNumber = number?.takeIf { it.isNotBlank() } ?: sample.second
        val resolvedName = name?.takeIf { it.isNotBlank() }
            ?: realContacts.firstOrNull { it.primaryNumber.endsWith(resolvedNumber.takeLast(8)) }?.displayName
            ?: resolvedNumber
        activeCall = PreviewCallSession(mode = mode, callerName = resolvedName, callerNumber = resolvedNumber, simSlot = simSlot)
    }

    VivoV25ePhoneShell(
        scale = scale,
        showLabel = showLabel,
        labelText = labelText,
        modifier = modifier,
        viewportWidthDp = viewportWidthDp,
        viewportHeightDp = viewportHeightDp,
    ) {
        val screenKey = activeCall?.let { "call_${it.mode.name}_${it.callerNumber}" } ?: "tab_$selectedTab"
        AnimatedContent(
            targetState = screenKey,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180))) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.98f, animationSpec = tween(140)))
            },
            label = "vivo_phone_screen_switch",
        ) { key ->
            val call = activeCall
            if (key.startsWith("call_") && call != null) {
                when (call.mode) {
                    VivoCallPreviewMode.INCOMING -> VivoIncomingCallViewport(
                        settings = settings,
                        interactive = interactive,
                        callerNameOverride = call.callerName,
                        callerNumberOverride = call.callerNumber,
                        onSelectAnswerStyle = onSelectAnswerStyle,
                        onCloseToPhone = { activeCall = null },
                        onReceiveNewCall = { startCall(VivoCallPreviewMode.INCOMING) },
                        onOpenKeypad = { activeCall = null; selectedTab = 2 },
                    )
                    VivoCallPreviewMode.ACTIVE -> VivoConnectedCallViewport(
                        settings = settings,
                        interactive = interactive,
                        isActiveMode = true,
                        callerNameOverride = call.callerName,
                        callerNumberOverride = call.callerNumber,
                        onCloseToPhone = { activeCall = null },
                        onReceiveNewCall = { startCall(VivoCallPreviewMode.INCOMING) },
                        onOpenContacts = { activeCall = null; selectedTab = 3 },
                    )
                    VivoCallPreviewMode.OUTGOING -> VivoConnectedCallViewport(
                        settings = settings,
                        interactive = interactive,
                        isActiveMode = false,
                        callerNameOverride = call.callerName,
                        callerNumberOverride = call.callerNumber,
                        onCloseToPhone = { activeCall = null },
                        onReceiveNewCall = { startCall(VivoCallPreviewMode.INCOMING) },
                        onOpenContacts = { activeCall = null; selectedTab = 3 },
                    )
                }
            } else {
                when (selectedTab) {
                    0 -> VivoFavoritesViewportContent(
                        settings = settings,
                        interactive = interactive,
                        onSelectTab = { if (interactive) selectedTab = it },
                        onStartCall = { name, num -> if (interactive) startCall(VivoCallPreviewMode.OUTGOING, name, num) },
                        onSimulateIncoming = { if (interactive) startCall(VivoCallPreviewMode.INCOMING) },
                    )
                    1 -> VivoRecentsViewportContent(
                        settings = settings,
                        interactive = interactive,
                        onSelectTab = { if (interactive) selectedTab = it },
                        onStartCall = { name, num -> if (interactive) startCall(VivoCallPreviewMode.OUTGOING, name, num) },
                    )
                    2 -> VivoKeypadViewportContent(
                        settings = settings,
                        interactive = interactive,
                        onSelectTab = { if (interactive) selectedTab = it },
                        onStartCall = { name, num, sim -> if (interactive) startCall(VivoCallPreviewMode.OUTGOING, name, num, sim) },
                        onSimulateIncoming = { if (interactive) startCall(VivoCallPreviewMode.INCOMING) },
                    )
                    3 -> VivoContactsViewportContent(
                        settings = settings,
                        interactive = interactive,
                        onSelectTab = { if (interactive) selectedTab = it },
                        onStartCall = { name, num -> if (interactive) startCall(VivoCallPreviewMode.OUTGOING, name, num) },
                    )
                    else -> VivoQuickSettingsViewportContent(
                        settings = settings,
                        interactive = interactive,
                        onSelectTab = { if (interactive) selectedTab = it },
                        onSimulateIncoming = { if (interactive) startCall(VivoCallPreviewMode.INCOMING) },
                        onSimulateActive = { if (interactive) startCall(VivoCallPreviewMode.ACTIVE) },
                        onSimulateOutgoing = { if (interactive) startCall(VivoCallPreviewMode.OUTGOING) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VivoFavoritesViewportContent(
    settings: AppSettings,
    interactive: Boolean,
    onSelectTab: (Int) -> Unit,
    onStartCall: (String, String) -> Unit,
    onSimulateIncoming: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val realContacts by FloatingPreviewData.contacts.collectAsStateWithLifecycle()
    val corner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
    val favorites = remember(realContacts) {
        val starred = realContacts.filter { it.isStarred }
        val source = if (starred.isNotEmpty()) starred else realContacts.take(6)
        if (source.isNotEmpty()) {
            source.mapIndexed { idx, c -> Triple(c.displayName, c.primaryNumber, AvatarColors[idx % AvatarColors.size]) }
        } else {
            listOf(
                Triple("أحمد محمد قطب", "01022360003", AvatarColors[0]),
                Triple("سارة محمود", "01122334455", AvatarColors[1]),
                Triple("محمد حسن", "01255667788", AvatarColors[2]),
                Triple("فاطمة أحمد", "01099887766", AvatarColors[3]),
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        VivoV25eStatusBar(isDark = isDark)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("المفضلة", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Text("${favorites.size} جهة مفضلة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    onClick = onSimulateIncoming,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.CallReceived, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text("تجربة واردة", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(favorites, key = { "${it.first}_${it.second}" }) { (name, number, tint) ->
                    Surface(
                        shape = RoundedCornerShape(corner),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(corner))
                            .clickable(enabled = interactive) { onStartCall(name, number) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(tint.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(name.take(1), fontWeight = FontWeight.Bold, color = tint)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = FavoriteGold, modifier = Modifier.size(13.dp))
                                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                            Box(
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "اتصال", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        VivoV25eBottomNavBar(selectedTabIndex = 0, isDark = isDark, onSelectTab = onSelectTab)
    }
}

@Composable
private fun VivoQuickSettingsViewportContent(
    settings: AppSettings,
    interactive: Boolean,
    onSelectTab: (Int) -> Unit,
    onSimulateIncoming: () -> Unit,
    onSimulateActive: () -> Unit,
    onSimulateOutgoing: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val corner = settings.cardCornerRadiusDp.coerceIn(10, 26).dp
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        VivoV25eStatusBar(isDark = isDark)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Column {
                    Text("محاكي الهاتف الحي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("جرّب المكالمات والتبويبات كما في هاتفك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Surface(
                shape = RoundedCornerShape(corner),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختبار شاشات المكالمة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = onSimulateIncoming,
                        enabled = interactive,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("استقبال مكالمة واردة", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSimulateActive,
                        enabled = interactive,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("فتح شاشة مكالمة جارية", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSimulateOutgoing,
                        enabled = interactive,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("إجراء مكالمة صادرة", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(corner),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("تنقل سريع", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("استعمل الشريط السفلي للتنقل بين المفضلة والسجل (30 إجراء) ولوحة الأرقام وجهات الاتصال (30 اسم).", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                }
            }
            Spacer(Modifier.weight(1f))
        }
        VivoV25eBottomNavBar(selectedTabIndex = 4, isDark = isDark, onSelectTab = onSelectTab)
    }
}
