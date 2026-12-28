package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ToolsDestination
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.ui.theme.SimTwoColor
import com.example.ui.theme.TagFamily
import com.example.ui.theme.TagService
import com.example.ui.theme.TagWork

private data class ToolTile(
    val dest: ToolsDestination,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val category: String,
    val icon: ImageVector,
    val tint: Color,
)

@Composable
fun ToolsHubGrid(
    blockedCount: Int,
    pendingReminders: Int,
    duplicateCount: Int,
    activeRulesCount: Int,
    groupsCount: Int,
    notesCount: Int = 0,
    onOpen: (ToolsDestination) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    val categories = listOf("الكل", "المكالمات", "الحماية", "العملاء", "التخصيص", "النظام")

    val tiles = listOf(
        ToolTile(ToolsDestination.BLOCKLIST, "الحماية والحظر", "$blockedCount قاعدة نشطة", "سبام مزعج دولي مخفي بيضاء سوداء اختبار حزم", "الحماية", Icons.Outlined.Shield, CallMissedRed),
        ToolTile(ToolsDestination.NUMBER_TOOLS, "أدوات الأرقام والاستخراج", "استخراج وتحويل وروابط", "نص واتساب لصق رابط تحليل خصوصية", "العملاء", Icons.AutoMirrored.Outlined.TextSnippet, CallOutgoingBlue),
        ToolTile(ToolsDestination.NOTES_HUB, "ملاحظات المكالمات", "$notesCount ملاحظة محفوظة", "اتفاق متابعة تقارير بحث", "المكالمات", Icons.Outlined.NoteAlt, FavoriteGold),
        ToolTile(ToolsDestination.ANALYTICS, "الإحصائيات والباقات", "خريطة حرارية ودقائق SIM", "رسوم بيانية تقارير باقة شهري", "العملاء", Icons.Outlined.BarChart, CallOutgoingBlue),
        ToolTile(ToolsDestination.AUTOMATION, "الأتمتة الذكية", "$activeRulesCount قاعدة مفعّلة", "صلاة نوم هدوء قواعد تلقائي", "النظام", Icons.Outlined.AutoAwesome, SalmonPrimary),
        ToolTile(ToolsDestination.TEMPLATES_USSD, "الرسائل و USSD", "قوالب رد ورموز الشبكة", "بريد صوتي رسائل رفض رصيد", "المكالمات", Icons.AutoMirrored.Filled.Message, CallIncomingGreen),
        ToolTile(ToolsDestination.CRM_QUEUE, "العملاء والتذكيرات", "$pendingReminders متابعة قادمة", "مبيعات حملات قائمة اتصال CSV", "العملاء", Icons.Outlined.BusinessCenter, TagWork),
        ToolTile(ToolsDestination.GROUPS_SCRIPTS, "المجموعات والنصوص", "$groupsCount مجموعة مخصصة", "رسالة جماعية سكريبت محادثة", "العملاء", Icons.Outlined.Group, TagFamily),
        ToolTile(ToolsDestination.DRIVER_PANEL, "وضع القيادة الآمن", "أزرار ضخمة للسيارة", "سيارة سواقة بلوتوث سريع", "المكالمات", Icons.Outlined.DirectionsCar, SalmonDeep),
        ToolTile(ToolsDestination.TRAVEL_WORLD, "السفر والتوقيت العالمي", "40+ دولة وطوارئ وتجوال", "دولي تجوال وقت فرق توقيت تكلفة", "النظام", Icons.Outlined.Public, SimTwoColor),
        ToolTile(ToolsDestination.PRIVACY_VAULT, "الخصوصية والخزينة", "قفل PIN ووهمي وإخفاء", "بصمة سري قفل اخفاء خصوصية", "الحماية", Icons.Outlined.Lock, TagService),
        ToolTile(ToolsDestination.SMART_MODES, "الأوضاع الذكية والرنين", "كبار السن • رنين • مؤقت", "تباين خط حجم صامت اهتزاز إعادة اتصال", "التخصيص", Icons.Outlined.Speed, FavoriteGold),
        ToolTile(ToolsDestination.APPEARANCE, "المظهر والثيمات", "سيموني • AMOLED • سحب", "الوان خطوط كثافة لوحة دوائر", "التخصيص", Icons.Outlined.Palette, TagFamily),
        ToolTile(ToolsDestination.DIAGNOSTICS_BACKUP, "التشخيص والتشفير", "AES-256 • فلاش • TTS", "نسخ احتياطي استعادة بطارية صوت", "النظام", Icons.Outlined.Settings, Color(0xFF6B534C)),
        ToolTile(ToolsDestination.DUPLICATES_CLEANER, "تنظيف ودمج المكررات", "$duplicateCount مجموعة مكررة", "دمج تدقيق تنظيف اسماء قصيرة", "النظام", Icons.Outlined.CleaningServices, SimTwoColor),
        ToolTile(ToolsDestination.EMERGENCY_CARD, "بطاقة الطوارئ SOS", "بيانات طبية وأرقام عاجلة", "دم حساسية دواء طوارئ", "الحماية", Icons.Outlined.HealthAndSafety, CallMissedRed),
        ToolTile(ToolsDestination.MY_CARD_QR, "بطاقتي الشخصية vCard", "مشاركة بطاقة ونمط مرئي", "كرت بطاقة باركود vcf", "العملاء", Icons.Outlined.QrCode2, SalmonPrimary),
        ToolTile(ToolsDestination.CALL_PREVIEW, "معاينة شاشة الاتصال", "تجربة الثيم والآلة الحاسبة", "تجربة مكالمة رنين شاشة", "التخصيص", Icons.Outlined.PhoneInTalk, CallIncomingGreen),
        ToolTile(ToolsDestination.FEATURE_CATALOG, "دليل المزايا التفاعلي", "خريطة شاملة والوصول السريع", "قائمة ميزات 700 دليل", "النظام", Icons.Outlined.Checklist, SalmonDeep),
    )

    val filtered = remember(search, selectedCategory, tiles) {
        tiles.filter { tile ->
            val catOk = selectedCategory == "الكل" || tile.category == selectedCategory
            val qOk = search.isBlank() ||
                tile.title.contains(search, true) ||
                tile.subtitle.contains(search, true) ||
                tile.keywords.contains(search, true)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            "الأدوات",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            "كل المزايا الاحترافية مرتّبة حسب الفئة",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث في الأدوات (فلاش، تشفير، قيادة...)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 10.dp),
        ) {
            lazyItems(categories) { cat ->
                val selected = selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(filtered, key = { it.dest.name }) { tile ->
                Card(
                    onClick = { onOpen(tile.dest) },
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tile.tint.copy(alpha = 0.14f),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(tile.icon, contentDescription = tile.title, tint = tile.tint, modifier = Modifier.size(23.dp))
                            }
                        }
                        Text(
                            tile.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            tile.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ToolsSubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                }
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            trailing?.invoke()
        }
        Spacer(Modifier.height(4.dp))
        content()
    }
}
