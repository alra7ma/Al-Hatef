package com.example.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.ToolsDestination
import com.example.util.ArabicPhoneUtils
import java.util.Locale

internal data class SettingsSearchEntry(
    val title: String,
    val category: String,
    val subtitle: String,
    val keywords: String,
    val route: SettingsRoute,
    val icon: ImageVector,
    val color: Color,
    val targetToolsDest: ToolsDestination? = null,
)

internal fun buildSettingsSearchIndex(): List<SettingsSearchEntry> = listOf(
    // Answering & Ringtone
    SettingsSearchEntry("نمط الرد", "المكالمات", "اختيار نمط الرد من بين 8 أشكال للمكالمات الواردة", "نمط الرد أزرار شريط دوائر دائرة فارغة أوبو آيفون ايفون تمرير answer style empty circle oppo coloros iphone ios", SettingsRoute.ANSWER_STYLE, Icons.Default.Swipe, SettingsBadgeColors.Green),
    SettingsSearchEntry("النغمة والاهتزاز", "المكالمات", "نغمة كل شريحة، الاهتزاز عند الرنين، وميض الفلاش", "نغمة رنين اهتزاز عند الرنين فلاش وميض صوت شريحة تجربة مكالمة كاملة ringtone vibration sim", SettingsRoute.RINGTONE_VIBRATION, Icons.Default.NotificationsActive, SettingsBadgeColors.Amber),
    SettingsSearchEntry("نغمة لكل شريحة", "المكالمات", "تخصيص نغمة رنين مستقلة للشريحة 1 والشريحة 2", "نغمة شريحة 1 شريحة 2 رنين مخصص sim1 sim2 ringtone", SettingsRoute.RINGTONE_VIBRATION, Icons.Default.SimCard, SettingsBadgeColors.Blue),
    SettingsSearchEntry("نطق اسم المتصل", "الأدوات", "قسم مخصص في الأدوات (التكرار، السرعة، النبرة، الشروط)", "نطق اسم متصل صوت tts announce caller ادوات", SettingsRoute.MAIN, Icons.Default.RecordVoiceOver, SettingsBadgeColors.Emerald, targetToolsDest = ToolsDestination.CALLER_ANNOUNCEMENT),
    SettingsSearchEntry("تفعيل الصامت عند قلب الهاتف", "ميزات سريعة", "قلب الهاتف على وجهه بنسبة 85% تقريباً يكتم الرنين", "قلب صامت كتم رنين 85 flip silence", SettingsRoute.MAIN, Icons.Default.ScreenRotation, SettingsBadgeColors.Purple),
    SettingsSearchEntry("كتم الرنين بزر الصوت", "ميزات سريعة", "تفعيل الصامت عند الضغط على زر رفع أو خفض الصوت", "كتم صامت زر الصوت رفع خفض رنين volume key silence", SettingsRoute.CALL_SCREEN_INCOMING, Icons.Default.NotificationsOff, SettingsBadgeColors.Blue),
    SettingsSearchEntry("وضع الجيب", "ميزات سريعة", "تجاهل اللمسات غير المقصودة حين يكون الهاتف في جيبك", "وضع الجيب جيب لمسات عرضية pocket mode", SettingsRoute.MAIN, Icons.Default.Sensors, SettingsBadgeColors.Orange),
    SettingsSearchEntry("وميض الفلاش عند الرنين", "المكالمات", "تشغيل فلاش الكاميرا عند وصول مكالمة", "فلاش وميض كاميرا رنين flash alert", SettingsRoute.RINGTONE_VIBRATION, Icons.Default.FlashOn, SettingsBadgeColors.Orange),

    // Call Screen
    SettingsSearchEntry("شاشة المكالمة والخلفيات", "المكالمات", "مقسمة إلى 3 أقسام: الواردة، الجارية، والصادرة مع معاينة لكل حالة", "شاشة مكالمة خلفية واردة جارية صادرة صورة أزرار معاينة vivo v25e in call", SettingsRoute.CALL_SCREEN, Icons.Default.PhoneInTalk, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("مظهر المتصل (مشترك لجميع المكالمات)", "المكالمات", "حجم الصورة والاسم والرقم وإظهار شارة الدولة", "مظهر متصل صورة اسم رقم دولة avatar photo caller appearance", SettingsRoute.CALL_SCREEN, Icons.Default.PhoneInTalk, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("المكالمة الواردة ومظهرها", "المكالمات", "خلفية الرنين، طريقة الرد، أزرار الرنين، حركة الظهور، والخصوصية على شاشة القفل", "مكالمة واردة رنين خلفية الرد على المكالمات سحب مقبض هواوي إسكات رسالة تذكير حركة خصوصية شاشة قفل تمويه incoming call answer remind lockscreen blur", SettingsRoute.CALL_SCREEN_INCOMING, Icons.Default.PhoneInTalk, SettingsBadgeColors.Green),
    SettingsSearchEntry("عرض كلمة مكالمة واردة بالأعلى", "المكالمات", "إظهار أو إخفاء عبارة مكالمة واردة أعلى شاشة الرنين", "عرض كلمة مكالمة واردة بالأعلى عنوان شاشة الرنين incoming top label", SettingsRoute.CALL_SCREEN_INCOMING, Icons.Default.PhoneInTalk, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("المكالمة الجارية ومظهرها", "المكالمات", "خلفية الاتصال، المؤقت، ترتيب وأحجام الأزرار، والفقاعة العائمة", "مكالمة جارية متصلة مؤقت أزرار فقاعة كشاف ملاحظة مكبر تلقائي active ongoing call speaker", SettingsRoute.CALL_SCREEN_ACTIVE, Icons.Default.PhoneInTalk, SettingsBadgeColors.Orange),
    SettingsSearchEntry("عرض كلمة مكالمة جارية بالأعلى", "المكالمات", "إظهار أو إخفاء عبارة مكالمة جارية أعلى شاشة المكالمة المتصلة", "عرض كلمة مكالمة جارية بالأعلى عنوان شاشة المكالمة active top label", SettingsRoute.CALL_SCREEN_ACTIVE, Icons.Default.PhoneInTalk, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("المكالمة الصادرة ومظهرها", "المكالمات", "خلفية الاتصال الصادر وملخص ما بعد المكالمة واهتزاز الإنهاء", "مكالمة صادرة اتصال خارج ملخص بعد المكالمة اهتزاز إنهاء outgoing post call", SettingsRoute.CALL_SCREEN_OUTGOING, Icons.Default.PhoneInTalk, SettingsBadgeColors.Blue),
    SettingsSearchEntry("ترتيب أزرار المكالمة", "المكالمات", "إعادة ترتيب كتم الصوت ولوحة الأرقام والتعليق ومكبر الصوت", "ترتيب أزرار شاشة المكالمة كتم تعليق مكبر button order", SettingsRoute.CALL_BUTTON_ORDER, Icons.Default.PhoneInTalk, SettingsBadgeColors.Teal),
    SettingsSearchEntry("شاشة ملخص المكالمة", "الاتصال وملخص المكالمة", "تفعيل أو إيقاف ملخص المكالمة وخياراته (متوفرة في الإعدادات الرئيسية)", "ملخص بعد المكالمة شاشة ملخص المكالمة إنهاء مدة أزرار post call summary", SettingsRoute.MAIN, Icons.Default.Security, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("خصوصية شاشة القفل", "المكالمات", "إخفاء أو تمويه بيانات المتصل عندما يكون الهاتف مقفلاً", "قفل تمويه إخفاء متصل خصوصية lockscreen blur privacy", SettingsRoute.CALL_SCREEN_INCOMING, Icons.Default.Lock, SettingsBadgeColors.Purple),
    SettingsSearchEntry("ردود الرفض السريعة", "المكالمات", "تخصيص الرسائل الجاهزة عند رفض مكالمة واردة", "ردود رفض سريعة رسائل جاهزة quick reject reply", SettingsRoute.QUICK_REJECT_REPLIES, Icons.Default.Forum, SettingsBadgeColors.Blue),

    // Recents
    SettingsSearchEntry("سجل المكالمات ومظهره", "السجل", "تجميع المكالمات، العدد، شريط البحث والفلاتر، التفاصيل، والسحب مع معاينة حية", "سجل الأخيرة مكالمات مظهر كثافة حجم صورة عدد شريط بحث أيقونة تلميح فلاتر إخفاء معاينة vivo v25e recents call log search", SettingsRoute.RECENTS_CALLING, Icons.Default.History, SettingsBadgeColors.Blue),
    SettingsSearchEntry("عند الضغط في سجل المكالمات", "السجل", "اختيار عرض التفاصيل أو الاتصال المباشر فوراً", "ضغط سجل مكالمة مباشرة تفاصيل tap action call details", SettingsRoute.RECENTS_CALLING, Icons.Default.TouchApp, SettingsBadgeColors.Green),
    SettingsSearchEntry("التأكيد قبل الاتصال", "السجل", "طلب تأكيد قبل إجراء المكالمة لمنع اللمس العرضي", "تأكيد قبل الاتصال لمس confirm before call", SettingsRoute.RECENTS_CALLING, Icons.Default.PhoneInTalk, SettingsBadgeColors.Amber),
    SettingsSearchEntry("تذكير بالمكالمات الفائتة", "السجل", "إشعار تذكير مرة واحدة خلال 60 دقيقة", "تذكير مكالمة فائتة missed call reminder", SettingsRoute.RECENTS_CALLING, Icons.Default.AccessAlarm, SettingsBadgeColors.Orange),
    SettingsSearchEntry("إجراءات السحب في السجل", "السجل", "تخصيص السحب لليمين واليسار أو إيقافه", "سحب يمين يسار سجل swipe", SettingsRoute.RECENTS_CALLING, Icons.Default.Swipe, SettingsBadgeColors.Teal),
    SettingsSearchEntry("زر لوحة المفاتيح العائم في السجل", "السجل", "إظهار زر عائم أو إبقاء لوحة الأرقام مفتوحة أسفل السجل", "زر عائم لوحة مفاتيح مفتوحة سجل fab recents keypad", SettingsRoute.RECENTS_CALLING, Icons.Default.Keyboard, SettingsBadgeColors.Teal),

    // Keypad
    SettingsSearchEntry("لوحة الأرقام ومظهرها", "لوحة الأرقام", "الأزرار والأحرف العربية T9 والأبعاد مع معاينة حية", "لوحة أرقام مظهر أحرف t9 حجم خط ارتفاع صفوف معاينة vivo v25e keypad dialpad", SettingsRoute.KEYPAD, Icons.Default.Dialpad, SettingsBadgeColors.Teal),
    SettingsSearchEntry("رمز زر الاتصال", "لوحة الأرقام", "الاختيار بين 5 رموز مختلفة لزر الاتصال", "رمز أيقونة زر الاتصال خمس 5 سماعة icon call button", SettingsRoute.KEYPAD, Icons.Default.Call, SettingsBadgeColors.Green),
    SettingsSearchEntry("زر اتصال مستقل لكل شريحة", "لوحة الأرقام", "إظهار زرّي اتصال على لوحة الأرقام وتبديل ترتيبهما", "زر اتصال شريحة مزدوجة شريحتين تبديل dual sim", SettingsRoute.KEYPAD, Icons.Default.SimCard, SettingsBadgeColors.Blue),
    SettingsSearchEntry("وضع اليد الواحدة", "لوحة الأرقام", "تقريب الأزرار لليمين أو اليسار لسهولة الاستخدام بإبهام واحد", "يد واحدة يمين يسار إبهام one handed", SettingsRoute.KEYPAD, Icons.Default.PhoneAndroid, SettingsBadgeColors.Coral),
    SettingsSearchEntry("نغمات واهتزاز لوحة الأرقام", "لوحة الأرقام", "تشغيل نغمات الأزرار وضبط قوة الاهتزاز", "نغمات صوت اهتزاز قوة أزرار dtmf vibrate sound", SettingsRoute.KEYPAD, Icons.Default.Vibration, SettingsBadgeColors.Amber),
    SettingsSearchEntry("نغمات أثناء المكالمة", "لوحة الأرقام", "إصدار نقرة صوتية لكل زر أثناء المكالمة النشطة", "نغمات أثناء المكالمة tones", SettingsRoute.KEYPAD, Icons.Default.MusicNote, SettingsBadgeColors.Orange),
    SettingsSearchEntry("زر النسخ واللصق وشارة الدولة", "لوحة الأرقام", "إظهار النسخ واللصق من الحافظة وشارة الشبكة ورموز USSD", "نسخ لصق حافظة دولة شبكة توقيت ussd", SettingsRoute.KEYPAD, Icons.Default.ContentPaste, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("وضع الصلاة بالضغط المطول على #", "لوحة الأرقام", "كتم الصوت مؤقتاً عند الضغط المطول ثانيتين على رمز الشباك", "وضع صلاة صامت مؤقت شباك # prayer mode", SettingsRoute.KEYPAD, Icons.Default.NotificationsOff, SettingsBadgeColors.Purple),

    // Tools, SIMs & SMS
    SettingsSearchEntry("شرائح SIM والرسائل والأدوات", "الأدوات والشرائح", "الشريحة الرئيسية، تسميات وألوان الشرائح، الرسائل، التسجيل", "شريحة شرائح sim تسميات ألوان رسائل sms أدوات tools", SettingsRoute.TOOLS_SIMS, Icons.Default.SimCard, SettingsBadgeColors.Amber),
    SettingsSearchEntry("تحديد شريحة الاتصال", "الاتصال وملخص المكالمة", "اختيار شريحة 1 أو شريحة 2 أو اسأل كل مرة", "تحديد شريحة الاتصال شريحة 1 شريحة 2 اسأل كل مرة رئيسية مفضلة اتصال رسائل default sim", SettingsRoute.MAIN, Icons.Default.SimCard, SettingsBadgeColors.Blue),
    SettingsSearchEntry("تسميات وألوان وأيقونات الشرائح", "الأدوات والشرائح", "تخصيص اسم ولون وأيقونة الشريحة 1 والشريحة 2 والبريد الصوتي", "اسم شريحة لون أيقونة بريد صوتي voicemail", SettingsRoute.TOOLS_SIMS, Icons.Default.Palette, SettingsBadgeColors.Teal),
    SettingsSearchEntry("إعدادات وإشعارات الرسائل النصية", "الرسائل النصية", "الشريحة، البحث الذكي، المعاينة، عدّاد القطع، التوقيع، والخصوصية", "رسائل sms إشعارات دردشة افتراضي notifications بحث اكواد روابط توقيع عداد خصوصية", SettingsRoute.MESSAGES_SETTINGS, Icons.Default.Forum, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("التسجيل ومكان حفظ التسجيلات", "الأدوات", "التسجيل التلقائي، الصيغ والجودة، قوائم التسجيل والاستثناء، المجلد والتشغيل", "تسجيل صوت مكبر مكالمات مجلد حفظ مصدر خط صيغة جودة wav m4a aac amr 3gp استثناء مستثنين محددة فقط نجمة حماية recordings folder source format quality ادوات", SettingsRoute.CALL_RECORDINGS, Icons.Default.Mic, SettingsBadgeColors.Red, targetToolsDest = ToolsDestination.CALL_RECORDINGS),
    SettingsSearchEntry("مكالمة وهمية", "الأدوات والشرائح", "جدولة مكالمة واردة وهمية في الوقت المناسب", "مكالمة وهمية مزيفة جدولة fake call", SettingsRoute.FAKE_CALL, Icons.Default.FiberManualRecord, SettingsBadgeColors.Orange),
    SettingsSearchEntry("مسح سجل المكالمات", "الأدوات والشرائح", "حذف جميع سجلات المكالمات من الجهاز", "مسح حذف سجل مكالمات clear call log", SettingsRoute.TOOLS_SIMS, Icons.Default.History, SettingsBadgeColors.Red),

    // Appearance, Tabs, Tags & Contacts behavior
    SettingsSearchEntry("جهات الاتصال ومظهرها", "جهات الاتصال", "العرض الشبكي أو القائمة، العدد، شريط البحث والوسوم، فهرس الحروف، السحب، بطاقتي، وطريقة النقر", "جهات اتصال أسماء عرض شبكي قائمة أعمدة سحب يمين يسار صورة عدد شريط بحث أيقونة تلميح فهرس الحروف فلاتر وسوم إخفاء تصدير vcf بطاقتي معاينة vivo v25e contacts swipe search", SettingsRoute.CONTACTS_SETTINGS, Icons.Default.People, SettingsBadgeColors.Coral),
    SettingsSearchEntry("المظهر والسمة والألوان", "المظهر والتنظيم", "السمة الفاتحة أو الداكنة، الخط، الكثافة، الصور الرمزية والأحجام", "مظهر سمة ألوان داكن فاتح أسود خط حجم بطاقة كثافة صور رمزية حواف theme font dark light amoled compact avatar", SettingsRoute.APPEARANCE, Icons.Default.Palette, SettingsBadgeColors.Purple),
    SettingsSearchEntry("إظهار الصور الرمزية والكثافة والأحجام", "المظهر والتنظيم", "التحكم الموحّد في إظهار الصور وحجمها وتباعد الصفوف والانحناء", "صور رمزية كثافة مدمج تباعد صفوف انحناء زوايا avatar density padding radius", SettingsRoute.APPEARANCE, Icons.Default.Palette, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("إظهار بطاقتي أعلى جهات الاتصال", "جهات الاتصال", "عرض بطاقة معلوماتك الشخصية وصورتها أعلى تبويب الأسماء", "بطاقتي شخصية صورة أسماء my card photo", SettingsRoute.CONTACTS_SETTINGS, Icons.Default.Badge, SettingsBadgeColors.Blue),
    SettingsSearchEntry("عند الضغط أو السحب على جهة اتصال", "جهات الاتصال", "فتح البطاقة أو الاتصال المباشر، وإجراءات السحب يميناً ويساراً", "ضغط أسماء جهات اتصال تفاصيل اتصال مباشر سحب يمين يسار صورة contacts tap swipe", SettingsRoute.CONTACTS_SETTINGS, Icons.Default.People, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("ترتيب التبويبات وتبويب البداية", "المظهر والتنظيم", "تخصيص التبويب الافتراضي عند فتح الهاتف وترتيب وإخفاء التبويبات", "تبويب بداية فتح التطبيق ترتيب إخفاء شريط سفلي start tab order", SettingsRoute.APPEARANCE, Icons.Default.ViewCarousel, SettingsBadgeColors.Teal),
    SettingsSearchEntry("إدارة الوسوم والتصنيفات", "جهات الاتصال", "إضافة وتعديل وحذف وسوم جهات الاتصال", "وسوم تصنيفات مجموعات tags labels", SettingsRoute.CONTACTS_SETTINGS, Icons.AutoMirrored.Filled.Label, SettingsBadgeColors.Orange),

    // Blocking & Other Apps
    SettingsSearchEntry("حظر المكالمات", "الحماية", "قائمة الحظر، المخفية، غير المسجلة، الدولية والرفض الصامت", "حظر إزعاج مخفي دولي غير مسجل رفض صامت قائمة spam block", SettingsRoute.CALL_BLOCKING, Icons.Default.Block, SettingsBadgeColors.Red),
    SettingsSearchEntry("مكالمات من تطبيقات أخرى", "التواصل", "اختصارات WhatsApp وWhatsApp Business وTelegram", "واتساب واتس تيليجرام تطبيقات أخرى whatsapp telegram", SettingsRoute.OTHER_APPS, Icons.Default.Apps, SettingsBadgeColors.Teal),

    // System, Security & Backup
    SettingsSearchEntry("النظام والخصوصية والنسخ الاحتياطي", "النظام", "القفل، الصلاحيات، الأدوار، النسخ الاحتياطي وإعادة الضبط", "نظام خصوصية صلاحيات أدوار تشخيص نسخ استعادة system backup", SettingsRoute.SYSTEM, Icons.Default.Settings, SettingsBadgeColors.Slate),
    SettingsSearchEntry("قفل سجل المكالمات فقط", "النظام", "ترك لوحة الأرقام متاحة للطوارئ عند تفعيل رمز القفل", "قفل سجل رمز حماية pin طوارئ خزينة lock recents vault", SettingsRoute.SYSTEM, Icons.Default.Lock, SettingsBadgeColors.Purple),
    SettingsSearchEntry("القفل والخزينة السرية", "النظام", "إعداد رمز الحماية PIN والرمز الوهمي والأسماء المخفية", "خزينة سرية قفل رمز pin vault", SettingsRoute.SYSTEM, Icons.Default.Security, SettingsBadgeColors.Slate),
    SettingsSearchEntry("النسخ الاحتياطي واستعادة البيانات", "النظام", "تصدير واستعادة نسخة شاملة وتصدير جهات الاتصال VCF", "نسخ احتياطي استعادة تصدير vcf json backup restore", SettingsRoute.SYSTEM, Icons.Default.ContentCopy, SettingsBadgeColors.Blue),
    SettingsSearchEntry("مكان حفظ النسخ الاحتياطية والنسخ التلقائي", "النظام", "تحديد مجلد النسخ وجدولة نسخ يومي أو أسبوعي أو شهري", "مجلد نسخ تلقائي يومي أسبوعي شهري backup folder auto schedule", SettingsRoute.SYSTEM, Icons.Default.Restore, SettingsBadgeColors.Emerald),
    SettingsSearchEntry("اكتشاف الأرقام في الحافظة تلقائياً", "النظام", "فحص الحافظة لإظهار الأرقام المنسوخة بسرعة", "حافظة اكتشاف تلقائي clipboard", SettingsRoute.SYSTEM, Icons.Default.ContentPaste, SettingsBadgeColors.Indigo),
    SettingsSearchEntry("إعادة ضبط الإعدادات", "النظام", "إرجاع جميع الإعدادات إلى الوضع الافتراضي دون حذف الأسماء", "إعادة ضبط افتراضي reset", SettingsRoute.SYSTEM, Icons.Default.Restore, SettingsBadgeColors.Red),
    SettingsSearchEntry("حول الهاتف", "النظام", "معلومات الإصدار وحالة التطبيق وتشخيص الصلاحيات", "حول تطبيق اصدار معلومات تشخيص about version", SettingsRoute.SYSTEM, Icons.Default.Settings, SettingsBadgeColors.Slate),
)

private val SETTINGS_SEARCH_WS_REGEX = Regex("\\s+")

internal fun filterSettingsSearchEntries(
    entries: List<SettingsSearchEntry>,
    rawQuery: String,
): List<SettingsSearchEntry> {
    val normQ = ArabicPhoneUtils.normalizeArabicText(rawQuery.trim().lowercase(Locale.ROOT))
    if (normQ.isBlank()) return emptyList()
    val tokens = normQ.split(SETTINGS_SEARCH_WS_REGEX).filter { it.isNotBlank() }
    val scored = ArrayList<Pair<SettingsSearchEntry, Int>>()
    for (e in entries) {
        val haystack = ArabicPhoneUtils.normalizeArabicText("${e.title} ${e.category} ${e.subtitle} ${e.keywords}".lowercase(Locale.ROOT))
        if (!tokens.all { haystack.contains(it) }) continue
        val titleNorm = ArabicPhoneUtils.normalizeArabicText(e.title.lowercase(Locale.ROOT))
        val score = when {
            titleNorm == normQ -> 4
            titleNorm.startsWith(normQ) -> 3
            titleNorm.contains(normQ) -> 2
            else -> 1
        }
        scored.add(e to score)
    }
    return scored.sortedByDescending { it.second }.map { it.first }
}
