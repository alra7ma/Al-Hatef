package com.example.ui.screens.tools

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.ToolsDestination
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.ui.theme.SimTwoColor
import com.example.ui.theme.TagWork
import com.example.util.ArabicPhoneUtils
import kotlin.math.roundToInt

internal const val TOOLS_PREFS_NAME = "alhatef_tools_prefs"
internal const val KEY_PINNED_TOOLS = "pinned_tools"
internal const val KEY_LAST_TOOL = "last_tool"

internal data class ToolTile(
    val dest: ToolsDestination,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val category: String,
    val icon: ImageVector,
    val tint: Color,
    val attentionCount: Int = 0,
)

internal data class ToolSection(
    val title: String,
    val tiles: List<ToolTile>,
)

internal val TOOLS_CATEGORY_ORDER = listOf(
    "المكالمات والمتابعة",
    "البيانات والتنظيف",
    "الأتمتة والهوية",
)

internal fun buildToolTiles(
    pendingReminders: Int,
    duplicateCount: Int,
    activeRulesCount: Int,
    notesCount: Int,
    quickRepliesCount: Int = 0,
    ussdCount: Int = 0,
    announceCallerEnabled: Boolean = false,
    announceRepeatCount: Int = 1,
    announceSpeechRate: Float = 1.0f,
): List<ToolTile> = buildList {
    add(
        ToolTile(
            dest = ToolsDestination.NOTES_HUB,
            title = "ملاحظات المكالمات",
            subtitle = if (notesCount > 0) "$notesCount ملاحظة محفوظة" else "دوّن اتفاقاتك ومتابعاتك",
            keywords = "اتفاق متابعة تقارير بحث نوت ملاحظة",
            category = "المكالمات والمتابعة",
            icon = Icons.Outlined.NoteAlt,
            tint = FavoriteGold,
        ),
    )
    add(
        ToolTile(
            dest = ToolsDestination.CALL_RECORDINGS,
            title = "تسجيل المكالمات",
            subtitle = "التسجيل التلقائي، مجلد الحفظ والتشغيل",
            keywords = "تسجيل صوت مكالمة مكالمات تلقائي مجلد حفظ تشغيل mic recording",
            category = "المكالمات والمتابعة",
            icon = Icons.Outlined.Mic,
            tint = CallMissedRed,
        ),
    )
    val rateText = ((announceSpeechRate * 10f).roundToInt() / 10f)
    val repeatText = when (announceRepeatCount.coerceIn(1, 3)) {
        2 -> "مرتان"
        3 -> "3 مرات"
        else -> "مرة واحدة"
    }
    add(
        ToolTile(
            dest = ToolsDestination.CALLER_ANNOUNCEMENT,
            title = "نطق اسم المتصل",
            subtitle = if (announceCallerEnabled) "$repeatText • السرعة ${rateText}×" else "متوقف • اضغط للتفعيل والإعداد",
            keywords = "نطق اسم متصل صوت عربية تكرار سرعة نبرة tts announce caller",
            category = "المكالمات والمتابعة",
            icon = Icons.Outlined.RecordVoiceOver,
            tint = CallIncomingGreen,
        ),
    )
    add(
        ToolTile(
            dest = ToolsDestination.CRM_QUEUE,
            title = "العملاء والتذكيرات",
            subtitle = if (pendingReminders > 0) "$pendingReminders متابعة قادمة" else "مواعيد معاودة الاتصال و CRM",
            keywords = "مبيعات حملات قائمة اتصال CSV تذكير عملاء متابعة",
            category = "المكالمات والمتابعة",
            icon = Icons.Outlined.BusinessCenter,
            tint = TagWork,
            attentionCount = pendingReminders,
        ),
    )
    add(
        ToolTile(
            dest = ToolsDestination.TEMPLATES_USSD,
            title = "الرسائل و USSD",
            subtitle = if (quickRepliesCount > 0 || ussdCount > 0) {
                "$quickRepliesCount قالب • $ussdCount رمز شبكة"
            } else {
                "قوالب رد ورموز الشبكة"
            },
            keywords = "بريد صوتي رسائل رفض رصيد اكواد رموز ussd قوالب",
            category = "المكالمات والمتابعة",
            icon = Icons.AutoMirrored.Filled.Message,
            tint = CallIncomingGreen,
        ),
    )
    add(
        ToolTile(
            dest = ToolsDestination.ANALYTICS,
            title = "الإحصائيات والباقات",
            subtitle = "خريطة حرارية ودقائق SIM",
            keywords = "رسوم بيانية تقارير باقة شهري احصائيات csv",
            category = "البيانات والتنظيف",
            icon = Icons.Outlined.BarChart,
            tint = CallOutgoingBlue,
        ),
    )
    add(
        ToolTile(
            dest = ToolsDestination.DUPLICATES_CLEANER,
            title = "تنظيف ودمج المكررات",
            subtitle = if (duplicateCount > 0) "$duplicateCount مجموعة مكررة" else "جهات اتصالك منظمة حالياً",
            keywords = "دمج تدقيق تنظيف اسماء قصيرة مكرر مكررة",
            category = "البيانات والتنظيف",
            icon = Icons.Outlined.CleaningServices,
            tint = SimTwoColor,
            attentionCount = duplicateCount,
        ),
    )
    add(
        ToolTile(
            dest = ToolsDestination.AUTOMATION,
            title = "الأتمتة الذكية",
            subtitle = if (activeRulesCount > 0) "$activeRulesCount قاعدة مفعّلة" else "هدوء الصلاة وساعات العمل",
            keywords = "صلاة نوم هدوء قواعد تلقائي اتمتة جدول كتم",
            category = "الأتمتة والهوية",
            icon = Icons.Outlined.AutoAwesome,
            tint = SalmonPrimary,
        ),
    )
    add(
        ToolTile(
            dest = ToolsDestination.MY_CARD_QR,
            title = "بطاقتي الشخصية vCard",
            subtitle = "مشاركة بطاقة ونمط مرئي",
            keywords = "كرت بطاقة باركود vcf qr شخصية واتساب",
            category = "الأتمتة والهوية",
            icon = Icons.Outlined.QrCode2,
            tint = SalmonPrimary,
        ),
    )
    add(
        ToolTile(
            dest = ToolsDestination.EMERGENCY_CARD,
            title = "بطاقة الطوارئ الطبية",
            subtitle = "فصيلة الدم وأرقام الطوارئ SOS",
            keywords = "طوارئ طبي اسعاف فصيلة دم sos emergency",
            category = "الأتمتة والهوية",
            icon = Icons.Outlined.LocalHospital,
            tint = CallMissedRed,
        ),
    )
    add(
        ToolTile(
            dest = ToolsDestination.FEATURE_CATALOG,
            title = "دليل المزايا التفاعلي",
            subtitle = "خريطة شاملة والوصول السريع",
            keywords = "قائمة ميزات دليل خريطة شرح",
            category = "الأتمتة والهوية",
            icon = Icons.Outlined.Checklist,
            tint = SalmonDeep,
        ),
    )
}

internal fun filterToolTiles(tiles: List<ToolTile>, query: String): List<ToolTile> {
    val normQuery = ArabicPhoneUtils.normalizeArabicText(query)
    if (normQuery.isBlank()) return tiles
    return tiles.filter { tile ->
        ArabicPhoneUtils.normalizeArabicText(tile.title).contains(normQuery) ||
            ArabicPhoneUtils.normalizeArabicText(tile.subtitle).contains(normQuery) ||
            ArabicPhoneUtils.normalizeArabicText(tile.keywords).contains(normQuery) ||
            ArabicPhoneUtils.normalizeArabicText(tile.category).contains(normQuery)
    }
}

internal fun groupToolsIntoSections(
    tiles: List<ToolTile>,
    pinnedNames: Set<String>,
): List<ToolSection> {
    val sections = mutableListOf<ToolSection>()
    val pinned = tiles.filter { it.dest.name in pinnedNames }
    if (pinned.isNotEmpty()) {
        sections += ToolSection(title = "أدواتك المثبتة", tiles = pinned)
    }
    TOOLS_CATEGORY_ORDER.forEach { category ->
        val catTiles = tiles.filter { it.category == category && it.dest.name !in pinnedNames }
        if (catTiles.isNotEmpty()) {
            sections += ToolSection(title = category, tiles = catTiles)
        }
    }
    return sections
}

internal fun togglePinnedToolSet(current: Set<String>, destName: String): Set<String> =
    if (destName in current) current - destName else current + destName

internal fun parsePinnedToolNames(raw: Set<String>?): Set<String> {
    val valid = ToolsDestination.entries.mapTo(hashSetOf()) { it.name }
    return raw.orEmpty().filterTo(linkedSetOf()) { it in valid }
}

internal fun loadPinnedToolNames(context: Context): Set<String> {
    val prefs = context.getSharedPreferences(TOOLS_PREFS_NAME, Context.MODE_PRIVATE)
    return parsePinnedToolNames(prefs.getStringSet(KEY_PINNED_TOOLS, emptySet()))
}

internal fun savePinnedToolNames(context: Context, names: Set<String>) {
    val prefs = context.getSharedPreferences(TOOLS_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putStringSet(KEY_PINNED_TOOLS, names.toSet()).apply()
}

internal fun loadLastToolDestination(context: Context): ToolsDestination? {
    val prefs = context.getSharedPreferences(TOOLS_PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_LAST_TOOL, null) ?: return null
    return ToolsDestination.entries.firstOrNull { it.name == raw && it != ToolsDestination.HUB }
}

internal fun saveLastToolDestination(context: Context, dest: ToolsDestination?) {
    val prefs = context.getSharedPreferences(TOOLS_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().apply {
        if (dest == null || dest == ToolsDestination.HUB) remove(KEY_LAST_TOOL)
        else putString(KEY_LAST_TOOL, dest.name)
    }.apply()
}

internal fun campaignStatusLabelAr(status: String): String = when (status.uppercase()) {
    "ANSWERED" -> "تم الرد"
    "NO_ANSWER" -> "لم يرد"
    "DONE" -> "مكتمل"
    "PENDING" -> "قيد الانتظار"
    else -> status.ifBlank { "قيد الانتظار" }
}
