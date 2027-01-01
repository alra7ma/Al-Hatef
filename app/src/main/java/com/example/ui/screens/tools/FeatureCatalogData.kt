package com.example.ui.screens.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.ToolsDestination
import com.example.ui.theme.CallBlockedAmber
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.ui.theme.CallOutgoingBlue
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.ui.theme.SimTwoColor
import com.example.ui.theme.TagWork

internal enum class CatalogFilter(val label: String) {
    ALL("الكل"),
    LOCAL("منفذة محلياً"),
    CALLS("تواصل ومكالمات"),
    CUSTOM("تخصيص ومعاينات"),
    LIMITS("قيود النظام/السحابة"),
}

internal data class CatalogShortcut(
    val label: String,
    val dest: ToolsDestination,
)

internal data class CatalogGroup(
    val id: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val tint: Color,
    val category: CatalogFilter,
    val isOfflineReady: Boolean,
    val primaryDest: ToolsDestination? = null,
    val shortcuts: List<CatalogShortcut> = emptyList(),
    val items: List<String>,
)

internal fun buildUpdatedFeatureCatalog(): List<CatalogGroup> = listOf(
    CatalogGroup(
        id = "dialer_t9",
        title = "لوحة الاتصال والبحث الذكي T9",
        summary = "محرك بحث عربي متكامل على أسلوب True Phone وتخصيص كامل للشرائح والأزرار",
        icon = Icons.Default.Dialpad,
        tint = CallOutgoingBlue,
        category = CatalogFilter.CALLS,
        isOfflineReady = true,
        items = listOf(
            "بحث T9 مطوّر يقفز بين الكلمات عبر جميع الحقول (الاسم، الشركة، المسمى الوظيفي، الملاحظات، البريد، العنوان، الوسم، تسميات الأرقام، تاريخ الميلاد، الحساب، وقيمة الصفقة)",
            "تجاهل «ال / أل / إل / آل» والمحارف الخفية (BiDi / ZWJ) مع مطابقة حروف نوكيا 1110/1280 العربية (ؤ/ئ وة وهـ وک/ی) وتمييز الأحرف المطابقة",
            "ترتيب النتائج حسب طبقة المطابقة والأكثر اتصالاً مع رفع سقف النتائج إلى 300 نتيجة",
            "تحويل الأرقام العربية الشرقية (٠١٢٣) تلقائياً واكتشاف الأرقام المنسوخة في الحافظة",
            "أوضاع لوحة الأرقام (دائري / مربع ناعم / مسطح)، وضع اليد الواحدة يميناً ويساراً، و5 رموز لزر الاتصال",
            "زر اتصال مستقل لكل شريحة (SIM 1 / SIM 2) مع تبديل الترتيب والمحاذاة (يمين / وسط / يسار) ونمط اتصال بالضغط أو السحب",
            "ضبط قوة الاهتزاز، نغمات DTMF، وإظهار أزرار النسخ واللصق وشارة الشبكة ورموز USSD",
            "إعادة اتصال آخر رقم فوراً عند الضغط على زر الاتصال والحقل فارغ",
            "وضع الصلاة بالضغط المطول ثانيتين على (#) لمدة محددة أو بالسؤال كل مرة",
            "زر عائم (FAB) للوحة الأرقام في المفضلة والسجل والأسماء أو إبقائها مفتوحة أسفل السجل",
        ),
    ),
    CatalogGroup(
        id = "live_previews",
        title = "المعاينات الحية والتفاعلية العائمة",
        summary = "معاينة هاتف تفاعلية ببياناتك الفعلية تثبت أعلى الشاشة أثناء التمرير أو فوق التطبيقات",
        icon = Icons.Default.Smartphone,
        tint = SalmonPrimary,
        category = CatalogFilter.CUSTOM,
        isOfflineReady = true,
        primaryDest = ToolsDestination.CALL_PREVIEW,
        items = listOf(
            "معاينات هاتف تفاعلية داخل الإعدادات لشاشات لوحة الأرقام والسجل والأسماء والمكالمات الواردة والجارية والصادرة",
            "عرض السجل الفعلي وجهات الاتصال الحقيقية للمستخدم داخل المعاينات مع تجربة الاتصال والرد والرفض والكتابة",
            "انتقال سلس للأعلى مع التمرير وتثبيت المعاينة أعلى الشاشة بحيث يمر المحتوى من تحتها دون حجب",
            "وضع المعاينة العائمة فوق التطبيقات الأخرى (SYSTEM_ALERT_WINDOW) مع سحب وتكبير وتصغير انسيابي بالإصبع",
        ),
    ),
    CatalogGroup(
        id = "call_screen_tts",
        title = "شاشة المكالمة وأنماط الرد ونطق المتصل",
        summary = "8 أنماط للرد وخلفيات مستقلة ونطق عربي للمتصل وفقاعة عائمة أثناء التحدث",
        icon = Icons.Default.PhoneInTalk,
        tint = CallIncomingGreen,
        category = CatalogFilter.CALLS,
        isOfflineReady = true,
        primaryDest = ToolsDestination.CALLER_ANNOUNCEMENT,
        shortcuts = listOf(CatalogShortcut("معاينة المكالمة", ToolsDestination.CALL_PREVIEW)),
        items = listOf(
            "واجهة InCallService مخصصة مع 8 أنماط للرد (مرّر للرد، مساران، مساران بالمنتصف، سحب الدائرة، أوبو، آيفون، أزرار دائرية، أزرار كبيرة) وتخصيص لكل نمط",
            "خلفيات مستقلة للمكالمة الواردة والجارية والصادرة (أنماط مدمجة أو صورة من المعرض) مع تعتيم خلف الأزرار",
            "نطق اسم المتصل بالعربية (TTS) مع التكرار والسرعة والنبرة والتأخير وقوائم VIP وعدم النطق والسماعة فقط وتبديله من الإعدادات السريعة",
            "نغمة رنين مستقلة لكل شريحة (SIM 1 / SIM 2) ولكل جهة اتصال، وميض الفلاش عند الرنين واهتزاز قوي",
            "كتم الصوت، مكبر الصوت، تعليق، تبديل ودمج، فصل زر إضافة مكالمة عن جهات الاتصال، وإعادة ترتيب الأزرار",
            "لوحة DTMF، آلة حاسبة مدمجة، نصوص محادثة جاهزة، تدوين ملاحظة فورية، وتشغيل الكشاف أثناء المكالمة",
            "الفقاعة العائمة للمكالمة الجارية، وضع الجيب، قلب الهاتف لكتم الرنين (85%)، الكتم بزر الصوت، والمكبر التلقائي عند الإبعاد",
            "خصوصية شاشة القفل (إخفاء أو تمويه المتصل)، تخصيص مدة شاشة الإنهاء، ملخص ما بعد المكالمة، ردود الرفض السريعة، وجدولة مكالمة وهمية",
        ),
    ),
    CatalogGroup(
        id = "call_recording",
        title = "تسجيل المكالمات ومكتبة الصوتيات",
        summary = "استوديو تسجيل تلقائي ويدوي بصيغ متعددة ومجلد SAF خارجي ومشغل متكامل",
        icon = Icons.Default.Mic,
        tint = CallMissedRed,
        category = CatalogFilter.CALLS,
        isOfflineReady = true,
        primaryDest = ToolsDestination.CALL_RECORDINGS,
        items = listOf(
            "التسجيل اليدوي والتلقائي للمكالمات الواردة والصادرة بأوضاع (إيقاف / الكل / محددة فقط / الكل باستثناء)",
            "اختيار مصدر الصوت الرسمي (تلقائي / المكالمة / الاتصال / التعرف / الميكروفون) وتفعيل مكبر الصوت تلقائياً أثناء التسجيل",
            "صيغ متعددة (M4A / WAV / AAC / AMR / 3GP) وجودة وأحادي أو ستيريو وتأخير بدء التسجيل ونمط تسمية الملفات",
            "الحفظ في مجلد خارجي مخصص عبر SAF مع عودة آمنة للمجلد الداخلي ومشاركة التسجيلات عبر FileProvider",
            "مشغل صوتي بشريط تقديم وتحكم بالسرعة وبحث وفلاتر تاريخ واحتفاظ تلقائي بالملفات",
        ),
    ),
    CatalogGroup(
        id = "sms_messaging",
        title = "الرسائل النصية (SMS) المتكاملة",
        summary = "دعم التطبيق الافتراضي مع شريحة لكل رسالة وتحديد متعدد وجدولة وبحث وتصدير",
        icon = Icons.Default.Forum,
        tint = SimTwoColor,
        category = CatalogFilter.CALLS,
        isOfflineReady = true,
        items = listOf(
            "دعم دور تطبيق الرسائل الافتراضي مع مبدّل اختيار شريحة SIM لكل رسالة وفقاعات دردشة للإشعارات",
            "محادثات مرتبة تصاعدياً ومجمّعة حسب اليوم مع التمرير التلقائي لبداية غير المقروء أو أحدث رسالة",
            "تتبع حالة الإرسال والرسائل الفاشلة مع زر إعادة المحاولة الفوري وإشعار صريح عند وصول رسائل MMS",
            "تحديد متعدد بالضغط المطول (750ms) مع حماية الرسائل المميزة بنجمة، و6 إجراءات سريعة لصندوق الوارد",
            "6 خانات مستلمين مثبتين قابلة للتخصيص والترتيب وعرض الصور الشخصية",
            "جدولة الرسائل عبر AlarmManager، البحث داخل نصوص المحادثات، وتصدير نسخة الرسائل بصيغة JSON",
        ),
    ),
    CatalogGroup(
        id = "recents_contacts_favs",
        title = "سجل المكالمات والمفضلة وجهات الاتصال",
        summary = "سعة 100,000 سجل و9 فلاتر و10 صفحات مفضلة وصور بكاش LRU وبطاقتي الشخصية",
        icon = Icons.Default.History,
        tint = TagWork,
        category = CatalogFilter.CALLS,
        isOfflineReady = true,
        shortcuts = listOf(CatalogShortcut("بطاقتي الشخصية", ToolsDestination.MY_CARD_QR)),
        items = listOf(
            "قراءة سريعة حتى 100,000 سجل مكالمات مع 9 فلاتر (الكل، الفائتة، الواردة، الصادرة، غير مسجلة، المحظورة، دولية، المثبتة، المميزة)",
            "تجميع حسب اليوم والاتجاه أو حسب الشخص مع إظهار المدة والعداد والشريحة واسم الشبكة والاسم الأخير أولاً",
            "إيماءات سحب قابلة للتخصيص يميناً ويساراً (اتصال، رسالة، واتساب، نسخ، حظر، إيقاف) مع تأكيد السحب للحذف",
            "تخصيص إجراء الضغط (التفاصيل أو الاتصال المباشر) وتذكير بالمكالمات الفائتة خلال 60 دقيقة وتصدير CSV",
            "صفحات المفضلة والطلب السريع (صفحتان افتراضياً وحتى 10 صفحات عبر +) مع إعادة التسمية والحذف واختيار جهة الاتصال",
            "عرض قائمة أو شبكة أعمدة مع شارة «وغيره» للأرقام المتعددة، فهرس حروف عربي يميناً، وصور جهات اتصال بكاش LRU سريع",
            "بطاقة «بطاقتي الشخصية» أعلى الأسماء مع معاينة حية ونسخ ومشاركة وQR / vCard، واختصارات WhatsApp وBusiness وTelegram",
        ),
    ),
    CatalogGroup(
        id = "blocking_shield",
        title = "الحماية وفحص وحظر المكالمات",
        summary = "CallScreeningService فعلية بقوائم سوداء وبيضاء واستثناء طوارئ ومختبر قواعد",
        icon = Icons.Default.Block,
        tint = CallBlockedAmber,
        category = CatalogFilter.CALLS,
        isOfflineReady = true,
        primaryDest = ToolsDestination.BLOCKLIST,
        items = listOf(
            "خدمة CallScreeningService فعلية على مستوى النظام تعمل خارج الخيط الرئيسي",
            "قائمة سوداء وبيضاء بأنماط: مطابق / بادئة / يحتوي / ينتهي / مفتاح دولة مع عزل BiDi واضح للأنماط",
            "حظر الأرقام المخفية والدولية وغير المسجلة في جهات الاتصال مع خيار الرفض الصامت",
            "حزم بادئات إزعاج إقليمية جاهزة واستثناء المتصل المكرر للطوارئ (مرتين خلال 3 دقائق)",
            "مختبر قواعد الحظر الفوري، وسجل المحظورات مع السبب وعداد الإصابة وتقليم تلقائي لأحدث 500 سجل",
        ),
    ),
    CatalogGroup(
        id = "tools_crm_automation",
        title = "الأدوات والعملاء والتذكيرات والأتمتة",
        summary = "تبويب أدوات منظّم مع تثبيت المفضلة وCRM وملاحظات وUSSD وقواعد الوقت",
        icon = Icons.Default.BusinessCenter,
        tint = FavoriteGold,
        category = CatalogFilter.CALLS,
        isOfflineReady = true,
        primaryDest = ToolsDestination.CRM_QUEUE,
        shortcuts = listOf(
            CatalogShortcut("الملاحظات", ToolsDestination.NOTES_HUB),
            CatalogShortcut("الرسائل وUSSD", ToolsDestination.TEMPLATES_USSD),
            CatalogShortcut("الأتمتة الذكية", ToolsDestination.AUTOMATION),
        ),
        items = listOf(
            "تبويب أدوات مقسّم لأقسام واضحة مع تثبيت الأدوات المفضلة وشريط متابعة آخر أداة وشارات التنبيه وبحث مطبّع عربياً",
            "إدارة العملاء (CRM) ومراحل الصفقة والتقييم بالنجوم، وقائمة اتصال تسلسلية (Call Queue) باستيراد CSV",
            "تذكيرات معاودة الاتصال بإشعارات فعلية ومركز ملاحظات المكالمات مع البحث والمشاركة وتأكيد المسح",
            "قوالب الردود السريعة ورموز الشبكة (USSD) الجاهزة مع النسخ والمشاركة ومنع التكرار",
            "قواعد الأتمتة الذكية (هدوء الصلاة وساعات العمل) مع شارة «نشطة الآن» وعدّاد حي لوضع الهدوء",
        ),
    ),
    CatalogGroup(
        id = "analytics_travel_utils",
        title = "الإحصائيات والتنظيف والسفر والطوارئ",
        summary = "رسوم بيانية وباقات الشرائح ودمج المكررات ودليل 40+ دولة وبطاقة الطوارئ",
        icon = Icons.Default.Analytics,
        tint = CallOutgoingBlue,
        category = CatalogFilter.CUSTOM,
        isOfflineReady = true,
        primaryDest = ToolsDestination.ANALYTICS,
        shortcuts = listOf(
            CatalogShortcut("دمج المكررات", ToolsDestination.DUPLICATES_CLEANER),
            CatalogShortcut("السفر والعالم", ToolsDestination.TRAVEL_WORLD),
            CatalogShortcut("أدوات الأرقام", ToolsDestination.NUMBER_TOOLS),
            CatalogShortcut("بطاقة الطوارئ", ToolsDestination.EMERGENCY_CARD),
        ),
        items = listOf(
            "مخطط دائري وتوزيع أسبوعي وخريطة حرارية لنشاط المكالمات 24 ساعة مع حالة فارغة واضحة",
            "تتبع استهلاك دقائق SIM 1 و SIM 2 وتاريخ التجديد ونسب وتنبيهات الاستهلاك ومقارنة بالشهر السابق",
            "تنظيف ودمج جهات الاتصال المكررة والقصيرة بأمان دون فقدان أي حقل إضافي",
            "دليل 40+ دولة ومفاتيح اتصال وتوقيت عالمي وحاسبة تكلفة التجوال واتصال الطوارئ المباشر",
            "استخراج الأرقام من النصوص وروابط واتساب المباشرة والمجموعات المخصصة ونصوص المكالمات",
            "بطاقة الطوارئ الطبية SOS وبطاقتي الشخصية vCard / QR ووضع القيادة الآمن وكبار السن",
        ),
    ),
    CatalogGroup(
        id = "themes_privacy_backup",
        title = "المظهر والخصوصية والنسخ الاحتياطي",
        summary = "8 سمات ألوان وقفل PBKDF2 مع رمز وهمي ونسخ احتياطي مشفر تلقائي عبر SAF",
        icon = Icons.Default.Palette,
        tint = SalmonDeep,
        category = CatalogFilter.CUSTOM,
        isOfflineReady = true,
        primaryDest = ToolsDestination.APPEARANCE,
        shortcuts = listOf(
            CatalogShortcut("الخزينة والقفل", ToolsDestination.PRIVACY_VAULT),
            CatalogShortcut("التشخيص والنسخ", ToolsDestination.DIAGNOSTICS_BACKUP),
            CatalogShortcut("وضع القيادة", ToolsDestination.DRIVER_PANEL),
        ),
        items = listOf(
            "8 سمات ألوان (سيموني فاتح وداكن، AMOLED أسود، حسب النظام، زمردي، بحري، ليلي ذهبي، ألوان ديناميكية) مع تباين عالٍ وكثافة مدمجة",
            "تخصيص الخط وحجم الصور الرمزية وتباعد الصفوف والزوايا وتخصيص أسماء وألوان وأيقونات الشريحتين",
            "ترتيب وإخفاء التبويبات بالضغط المطول ثانيتين، تبويب البداية، نسخ أي نص بالضغط المطول ثانيتين، واختصارات الشاشة الرئيسية والودجت",
            "قفل التطبيق برمز PIN مشفّر (PBKDF2 مملّح مع قفل تصاعدي للمحاولات)، رمز وهمي معزول بالكامل، خزينة الإخفاء، وقفل السجل فقط",
            "نسخ احتياطي شامل JSON مشفّر بـ AES-256-GCM (PBKDF2-HMAC-SHA256) ومجلد حفظ مخصص عبر SAF وجدولة نسخ تلقائي يومي/أسبوعي/شهري",
            "استيراد وتصدير VCF وCSV دون صلاحيات تخزين واسعة، رحلة ترحيب لتعيين الأدوار الافتراضية، وشاشة تشخيص الصلاحيات والبطارية",
        ),
    ),
    CatalogGroup(
        id = "os_cloud_limits",
        title = "قيود نظام أندرويد والمزايا السحابية",
        summary = "قدرات تعتمد على خوادم خارجية أو تقيّدها سياسات نظام أندرويد وشركات الاتصالات",
        icon = Icons.Default.CloudOff,
        tint = CallBlockedAmber,
        category = CatalogFilter.LIMITS,
        isOfflineReady = false,
        items = listOf(
            "كشف هوية المتصل العالمي عبر قاعدة بيانات جماعية متجددة (يتطلب خادماً سحابياً)",
            "التقاط صوت الطرف الآخر أثناء تسجيل المكالمات (مقيّد بسياسات أندرويد الحديثة وبعض الشركات المصنّعة؛ لذا وُفّرت خيارات مصادر الصوت ومكبر الصوت التلقائي)",
            "المزامنة السحابية اللحظية بين عدة أجهزة وحسابات (يتطلب استضافة سحابية)",
            "التحويل الصوتي الفوري والترجمة الحية للمكالمات عبر السحابة",
            "تفعيل eSIM / VoLTE / Wi-Fi Calling المباشر (صلاحيات حصرية لشركات الاتصالات والنظام)",
        ),
    ),
)
