package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.system.FloatingPreviewData
import com.example.ui.components.appFilterChipColors
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.CallIncomingGreen
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay

private data class SampleContactPreviewItem(
    val name: String,
    val number: String,
    val tint: Color,
    val tag: String,
)

@Composable
internal fun VivoV25eContactsPreview(
    settings: AppSettings,
    scale: Float = 1f,
    showLabel: Boolean = false,
    interactive: Boolean = true,
    viewportWidthDp: Dp = VIVO_VIEWPORT_W_DP,
    viewportHeightDp: Dp = VIVO_VIEWPORT_H_DP,
) {
    VivoV25ePhoneShell(
        scale = scale,
        showLabel = showLabel,
        labelText = "معاينة الأسماء",
        viewportWidthDp = viewportWidthDp,
        viewportHeightDp = viewportHeightDp,
    ) {
        VivoContactsViewportContent(settings = settings, interactive = interactive)
    }
}

@Composable
internal fun VivoContactsViewportContent(
    settings: AppSettings,
    interactive: Boolean,
    onSelectTab: ((Int) -> Unit)? = null,
    onStartCall: ((name: String?, number: String) -> Unit)? = null,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val corner = settings.cardCornerRadiusDp.coerceIn(8, 28).dp
    val avatarSize = settings.avatarSizeDp.coerceIn(32, 60).dp
    val rowPadV = (if (settings.compactDensity) settings.listRowPaddingDp - 3 else settings.listRowPaddingDp).coerceIn(5, 18).dp
    val realContacts by FloatingPreviewData.contacts.collectAsStateWithLifecycle()
    val tags = remember(settings.customTagsCsv) { settings.customTags() }
    var activeTag by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var localGridOverride by remember(settings.showContactGrid) { mutableStateOf(settings.showContactGrid) }
    var selectedContact by remember { mutableStateOf<SampleContactPreviewItem?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1800L)
            feedback = null
        }
    }

    val samples = remember(realContacts, tags) {
        val tints = AvatarColors.take(5)
        if (realContacts.isNotEmpty()) {
            realContacts.take(FloatingPreviewData.MAX_PREVIEW_ITEMS).mapIndexed { idx, c ->
                val tagName = tags.getOrNull(idx % tags.size.coerceAtLeast(1)).orEmpty()
                SampleContactPreviewItem(c.displayName, c.primaryNumber, tints[idx % tints.size], tagName)
            }
        } else {
            listOf(
                SampleContactPreviewItem("أحمد محمد قطب", "01022360003", tints[0], tags.getOrNull(0).orEmpty()),
                SampleContactPreviewItem("سارة محمود", "01122334455", tints[1], tags.getOrNull(1).orEmpty()),
                SampleContactPreviewItem("محمد حسن", "01255667788", tints[2], tags.getOrNull(0).orEmpty()),
                SampleContactPreviewItem("يوسف علي", "01544332211", tints[3], tags.getOrNull(2).orEmpty()),
                SampleContactPreviewItem("فاطمة أحمد", "01099887766", tints[4], tags.getOrNull(1).orEmpty()),
                SampleContactPreviewItem("عمر خالد", "01211447788", tints[0], tags.getOrNull(2).orEmpty()),
            )
        }
    }

    val displayed = remember(samples, activeTag, searchQuery) {
        val q = searchQuery.trim()
        val byTag = if (activeTag == null) samples else samples.filter { it.tag == activeTag }.ifEmpty { samples }
        if (q.isEmpty()) byTag else byTag.filter { it.name.contains(q, ignoreCase = true) || it.number.contains(q) }
    }

    fun handleContactTap(item: SampleContactPreviewItem) {
        if (settings.contactsTapAction == "CALL") {
            onStartCall?.invoke(item.name, item.number) ?: run { feedback = "اتصال بـ ${item.name}" }
        } else {
            selectedContact = item
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            VivoV25eStatusBar(isDark = isDark)
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (settings.compactDensity) 5.dp else 7.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("جهات الاتصال", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Text("${displayed.size} جهة اتصال", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).clickable(enabled = interactive) { localGridOverride = !localGridOverride },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (localGridOverride) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                contentDescription = "تبديل العرض",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).clickable(enabled = interactive) { feedback = "إضافة جهة اتصال (معاينة)" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = "إضافة", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Live interactive search pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text("ابحث في جهات الاتصال", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { if (interactive) searchQuery = it },
                                singleLine = true,
                                enabled = interactive,
                                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "مسح البحث",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp).clickable { searchQuery = "" },
                            )
                        }
                    }
                }

                if (tags.isNotEmpty()) {
                    val chipColors = appFilterChipColors()
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp), contentPadding = PaddingValues(vertical = 1.dp)) {
                        item {
                            FilterChip(
                                selected = activeTag == null,
                                onClick = { if (interactive) activeTag = null },
                                label = { Text("الكل", fontSize = 11.sp, maxLines = 1) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                                modifier = Modifier.height(28.dp),
                            )
                        }
                        items(tags, key = { it }) { tag ->
                            FilterChip(
                                selected = activeTag == tag,
                                onClick = { if (interactive) activeTag = if (activeTag == tag) null else tag },
                                label = { Text(tag, fontSize = 11.sp, maxLines = 1) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = chipColors,
                                modifier = Modifier.height(28.dp),
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (settings.compactDensity) 5.dp else 7.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                    if (settings.showMyCardInContacts) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(corner),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(corner))
                                    .clickable(enabled = interactive) { feedback = "بطاقتي الشخصية (معاينة)" },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = rowPadV),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(avatarSize).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(avatarSize * 0.55f))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("بطاقتي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        val nameLine = settings.myCardName.ifBlank { "أضف معلوماتك الشخصية" }
                                        val sub = if (settings.myCardPhone.isNotBlank() && settings.myCardName.isNotBlank()) {
                                            "$nameLine • ${ArabicPhoneUtils.formatLtr(settings.myCardPhone)}"
                                        } else nameLine
                                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    if (localGridOverride) {
                        val cols = settings.contactGridColumns.coerceIn(2, 4)
                        items(displayed.chunked(cols), key = { row -> row.joinToString("_") { "${it.name}_${it.number}" } }) { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowItems.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(corner),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(corner))
                                            .clickable(enabled = interactive) { handleContactTap(item) },
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = rowPadV),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (settings.showAvatars) {
                                                val gridAvatar = (avatarSize * if (cols >= 4) 0.72f else 0.88f).coerceIn(26.dp, 46.dp)
                                                Box(
                                                    modifier = Modifier.size(gridAvatar).clip(CircleShape).background(item.tint.copy(alpha = 0.2f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(item.name.take(1), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = item.tint)
                                                }
                                            }
                                            Text(item.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                                            if (settings.contactsShowNumber && cols <= 3) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Text(item.number, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                                repeat(cols - rowItems.size) { Box(modifier = Modifier.weight(1f)) }
                            }
                        }
                    } else {
                        items(displayed, key = { "${it.name}_${it.number}" }) { item ->
                            Surface(
                                shape = RoundedCornerShape(corner),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(corner))
                                    .clickable(enabled = interactive) { handleContactTap(item) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = rowPadV),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (settings.showAvatars) {
                                        Box(
                                            modifier = Modifier.size(avatarSize).clip(CircleShape).background(item.tint.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(item.name.take(1), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = item.tint)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (settings.contactsShowNumber) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(item.number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = interactive) {
                                                if (settings.contactsTapAction == "CALL") selectedContact = item
                                                else onStartCall?.invoke(item.name, item.number) ?: run { feedback = "اتصال بـ ${item.name}" }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (settings.contactsTapAction == "CALL") Icons.Default.Info else Icons.Default.Call,
                                            contentDescription = if (settings.contactsTapAction == "CALL") "تفاصيل" else "اتصال",
                                            tint = if (settings.contactsTapAction == "CALL") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            VivoV25eBottomNavBar(selectedTabIndex = 3, isDark = isDark, onSelectTab = onSelectTab)
        }

        val detail = selectedContact
        if (detail != null) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable { selectedContact = null },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp).clip(CircleShape).background(detail.tint.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(detail.name.take(1), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = detail.tint)
                        }
                        Text(detail.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(ArabicPhoneUtils.formatLtr(detail.number), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = {
                                    selectedContact = null
                                    onStartCall?.invoke(detail.name, detail.number) ?: run { feedback = "اتصال بـ ${detail.name}" }
                                },
                                shape = RoundedCornerShape(50),
                                color = CallIncomingGreen,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("اتصال", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                            }
                            Surface(
                                onClick = { selectedContact = null },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("إغلاق", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = feedback != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 78.dp),
        ) {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.9f)) {
                Text(feedback.orEmpty(), color = MaterialTheme.colorScheme.inverseOnSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
internal fun VivoV25eContactsFloatingPreviewHost(
    settings: AppSettings,
    visible: Boolean,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    initialScale: Float = VIVO_DEFAULT_PREVIEW_SLOT_SCALE,
    initialOffsetYDp: Dp = 88.dp,
    listState: LazyListState? = null,
    modifier: Modifier = Modifier,
) {
    VivoV25eDraggablePreviewHost(
        visible = visible,
        onDismiss = onDismiss,
        onRestore = onRestore,
        modifier = modifier,
        restoreLabel = "معاينة الأسماء",
        initialScale = initialScale,
        initialOffsetYDp = initialOffsetYDp,
        listState = listState,
    ) { scale ->
        VivoV25eInteractivePhone(
            settings = settings,
            initialTab = 3,
            scale = scale,
            interactive = true,
            showLabel = false,
        )
    }
}
