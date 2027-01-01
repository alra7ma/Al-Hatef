package com.example.data.model

enum class AnswerStyle(val labelAr: String, val subtitleAr: String) {
    CIRCLE_BUTTONS("أزرار دائرية", "أزرار دائرية كبيرة للرد والرفض."),
    BIG_BUTTONS("أزرار كبيرة", "أزرار بعرض الشاشة – أسهل أثناء القيادة."),
    CIRCLE_DRAG("اسحب الدائرة", "اسحب الدائرة نحو الرد أو الرفض (ممتلئة أو فارغة)."),
    DUAL_TRACKS("مساران", "مسار أخضر للرد وآخر أحمر للرفض."),
    CENTER_TRACKS("مساران في المنتصف", "المساران متقابلان من وسط الشاشة."),
    OPPO_STYLE("نمط أوبو", "اسحب للأعلى للرد أو للرفض مع أسهم نابضة."),
    IPHONE_STYLE("نمط آيفون", "شريط تمرير زجاجي بنص لامع وتصميم آيفون."),
    SLIDE("مرّر للرد", "اسحب المقبض للرد. يعمل والهاتف مقفل أو لا."),
}

enum class AnswerStyleGroup(val labelAr: String, val descriptionAr: String) {
    SINGLE_SLIDER("شريط تمرير مفرد", "مقبض واحد للسحب نحو الرد مع زر رفض واضح أسفله."),
    DUAL_SLIDERS("شريطان أو مساران", "مسار مستقل للرد وآخر للرفض لتقليل اللمس الخاطئ."),
    CIRCLE_DRAG("سحب أفقي ثنائي الاتجاه", "مقبض مركزي أو حلقة تسحبها نحو الرد أو الرفض."),
    OPPO_VERTICAL("سحب عمودي بأسلوب أوبو", "مساران عموديان للأعلى مع أسهم متحركة للرد والرفض."),
    IPHONE_SLIDER("شريط تمرير بأسلوب آيفون", "كبسولة زجاجية بنص لامع متدرج وزر رفض دائري أنيق."),
    ROUND_BUTTONS("أزرار دائرية", "لمس مباشر على أزرار دائرية واضحة للرد والرفض."),
    BIG_BUTTONS("أزرار عريضة كبيرة", "مساحة لمس كبيرة مثالية أثناء القيادة."),
}

/** True when the answer control itself already provides an explicit Reject/Decline action. */
fun AnswerStyle.hasBuiltInReject(): Boolean =
    this != AnswerStyle.SLIDE && this != AnswerStyle.IPHONE_STYLE

/** Maps each of the 8 answer styles to its tailored settings group. */
fun AnswerStyle.settingsGroup(): AnswerStyleGroup = when (this) {
    AnswerStyle.SLIDE -> AnswerStyleGroup.SINGLE_SLIDER
    AnswerStyle.DUAL_TRACKS, AnswerStyle.CENTER_TRACKS -> AnswerStyleGroup.DUAL_SLIDERS
    AnswerStyle.CIRCLE_DRAG -> AnswerStyleGroup.CIRCLE_DRAG
    AnswerStyle.OPPO_STYLE -> AnswerStyleGroup.OPPO_VERTICAL
    AnswerStyle.IPHONE_STYLE -> AnswerStyleGroup.IPHONE_SLIDER
    AnswerStyle.CIRCLE_BUTTONS -> AnswerStyleGroup.ROUND_BUTTONS
    AnswerStyle.BIG_BUTTONS -> AnswerStyleGroup.BIG_BUTTONS
}

fun AnswerStyle.supportsHandleColor(): Boolean = when (this) {
    AnswerStyle.SLIDE,
    AnswerStyle.CIRCLE_DRAG,
    AnswerStyle.IPHONE_STYLE,
    -> true
    else -> false
}

enum class InCallActionKey(val labelAr: String) {
    MUTE("كتم"),
    KEYPAD("لوحة الأرقام"),
    SPEAKER("الصوت"),
    ADD("إضافة مكالمة"),
    HOLD("تعليق"),
    CONTACTS("جهات الاتصال"),
}

const val DEFAULT_INCALL_BTN_ORDER_CSV = "MUTE,KEYPAD,SPEAKER,ADD,HOLD,CONTACTS"

fun parseInCallButtonOrder(csv: String): List<InCallActionKey> {
    val parsed = csv.split(",")
        .mapNotNull { raw -> runCatching { InCallActionKey.valueOf(raw.trim()) }.getOrNull() }
        .distinct()
        .toMutableList()
    for (k in InCallActionKey.entries) {
        if (k !in parsed) parsed.add(k)
    }
    return parsed
}

private val WHITESPACE_REGEX = Regex("\\s+")

fun formatLastNameFirst(displayName: String): String {
    val trimmed = displayName.trim()
    val parts = trimmed.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
    if (parts.size < 2) return trimmed
    return "${parts.last()} ${parts.dropLast(1).joinToString(" ")}"
}

val FIXED_RECENTS_FILTERS: Set<CallFilter> = setOf(
    CallFilter.ALL,
    CallFilter.MISSED,
    CallFilter.INCOMING,
    CallFilter.OUTGOING,
)

fun AppSettings.hiddenRecentsFilters(): Set<CallFilter> = recentsHiddenFiltersCsv
    .split(",")
    .mapNotNull { raw -> runCatching { CallFilter.valueOf(raw.trim()) }.getOrNull() }
    .filter { it !in FIXED_RECENTS_FILTERS }
    .toSet()

fun AppSettings.visibleRecentsFilters(): List<CallFilter> {
    val hidden = hiddenRecentsFilters()
    return CallFilter.entries.filter { it in FIXED_RECENTS_FILTERS || it !in hidden }
}

fun AppSettings.hiddenContactsFilterTags(): Set<String> = contactsHiddenFilterTagsCsv
    .split(",")
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .toSet()

fun AppSettings.visibleContactsFilterTags(): List<String> {
    if (!contactsShowFilterBar) return emptyList()
    val hidden = hiddenContactsFilterTags()
    return customTags().filter { it !in hidden }
}
