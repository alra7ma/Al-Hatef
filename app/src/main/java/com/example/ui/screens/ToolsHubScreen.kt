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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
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
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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

    val tiles = listOf(
        ToolTile(ToolsDestination.BLOCKLIST, "الحماية والحظر", "$blockedCount قاعدة نشطة", "سبام مزعج دولي مخفي بيضاء سوداء اختبار حزم", Icons.Outlined.Shield, CallMissedRed),
        ToolTile(ToolsDestination.NUMBER_TOOLS, "أدوات الأرقام والاستخراج", "استخراج وتحويل وروابط", "نص واتساب لصق رابط تحليل خصوصية", Icons.Outlined.TextSnippet, CallOutgoingBlue),
        ToolTile(ToolsDestination.NOTES_HUB, "ملاحظات المكالمات", "$notesCount ملاحظة محفوظة", "اتفاق متابعة تقارير بحث", Icons.Outlined.NoteAlt, FavoriteGold),
        ToolTile(ToolsDestination.ANALYTICS, "الإحصائيات والباقات", "خريطة حرارية ودقائق SIM", "رسوم بيانية تقارير باقة شهري", Icons.Outlined.BarChart, CallOutgoingBlue),
        ToolTile(ToolsDestination.AUTOMATION, "الأتمتة الذكية", "$activeRulesCount قاعدة مفعّلة", "صلاة نوم هدوء قواعد تلقائي", Icons.Outlined.AutoAwesome, SalmonPrimary),
        ToolTile(ToolsDestination.TEMPLATES_USSD, "الرسائل و USSD", "قوالب رد ورموز الشبكة", "بريد صوتي رسائل رفض رصيد", Icons.AutoMirrored.Filled.Message, CallIncomingGreen),
        ToolTile(ToolsDestination.CRM_QUEUE, "العملاء والتذكيرات", "$pendingReminders متابعة قادمة", "مبيعات حملات قائمة اتصال CSV", Icons.Outlined.BusinessCenter, TagWork),
        ToolTile(ToolsDestination.GROUPS_SCRIPTS, "المجموعات والنصوص", "$groupsCount مجموعة مخصصة", "رسالة جماعية سكريبت محادثة", Icons.Outlined.Group, TagFamily),
        ToolTile(ToolsDestination.DRIVER_PANEL, "وضع القيادة الآمن", "أزرار ضخمة للسيارة", "سيارة سواقة بلوتوث سريع", Icons.Outlined.DirectionsCar, SalmonDeep),
        ToolTile(ToolsDestination.TRAVEL_WORLD, "السفر والتوقيت العالمي", "40+ دولة وطوارئ وتجوال", "دولي تجوال وقت فرق توقيت تكلفة", Icons.Outlined.Public, SimTwoColor),
        ToolTile(ToolsDestination.PRIVACY_VAULT, "الخصوصية والخزينة", "قفل PIN ووهمي وإخفاء", "بصمة سري قفل اخفاء خصوصية", Icons.Outlined.Lock, TagService),
        ToolTile(ToolsDestination.SMART_MODES, "الأوضاع الذكية والرنين", "كبار السن • رنين • مؤقت", "تباين خط حجم صامت اهتزاز إعادة اتصال", Icons.Outlined.Speed, FavoriteGold),
        ToolTile(ToolsDestination.APPEARANCE, "المظهر والثيمات", "سيموني • AMOLED • سحب", "الوان خطوط كثافة لوحة دوائر", Icons.Outlined.Palette, TagFamily),
        ToolTile(ToolsDestination.DIAGNOSTICS_BACKUP, "التشخيص والتشفير", "AES-256 • فلاش • TTS", "نسخ احتياطي استعادة بطارية صوت", Icons.Outlined.Settings, Color(0xFF6B534C)),
        ToolTile(ToolsDestination.DUPLICATES_CLEANER, "تنظيف ودمج المكررات", "$duplicateCount مجموعة مكررة", "دمج تدقيق تنظيف اسماء قصيرة", Icons.Outlined.CleaningServices, SimTwoColor),
        ToolTile(ToolsDestination.EMERGENCY_CARD, "بطاقة الطوارئ SOS", "بيانات طبية وأرقام عاجلة", "دم حساسية دواء طوارئ", Icons.Outlined.HealthAndSafety, CallMissedRed),
        ToolTile(ToolsDestination.MY_CARD_QR, "بطاقتي الشخصية vCard", "مشاركة بطاقة ونمط مرئي", "كرت بطاقة باركود vcf", Icons.Outlined.QrCode2, SalmonPrimary),
        ToolTile(ToolsDestination.CALL_PREVIEW, "معاينة شاشة الاتصال", "تجربة الثيم والآلة الحاسبة", "تجربة مكالمة رنين شاشة", Icons.Outlined.PhoneInTalk, CallIncomingGreen),
        ToolTile(ToolsDestination.FEATURE_CATALOG, "دليل المزايا التفاعلي", "خريطة شاملة والوصول السريع", "قائمة ميزات 700 دليل", Icons.Outlined.Checklist, SalmonDeep),
    )

    val filtered = remember(search, tiles) {
        if (search.isBlank()) tiles
        else tiles.filter {
            it.title.contains(search, true) || it.subtitle.contains(search, true) || it.keywords.contains(search, true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Text(
            "الأدوات والإعدادات المتقدمة",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
        )
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("ابحث في جميع الميزات والإعدادات (مثال: فلاش، تشفير، قيادة)...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "مسح")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(filtered, key = { it.dest.name }) { tile ->
                Card(
                    onClick = { onOpen(tile.dest) },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                                Icon(tile.icon, contentDescription = tile.title, tint = tile.tint, modifier = Modifier.size(24.dp))
                            }
                        }
                        Text(tile.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(tile.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
