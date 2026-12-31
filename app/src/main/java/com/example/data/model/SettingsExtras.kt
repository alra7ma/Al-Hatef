package com.example.data.model

enum class AnswerStyle(val labelAr: String, val subtitleAr: String) {
    CIRCLE_BUTTONS("أزرار دائرية", "أزرار دائرية كبيرة للرد والرفض."),
    BIG_BUTTONS("أزرار كبيرة", "أزرار بعرض الشاشة – أسهل أثناء القيادة."),
    CIRCLE_DRAG("اسحب الدائرة", "اسحب الدائرة نحو الرد أو الرفض."),
    EMPTY_CIRCLE("اسحب الدائرة الفارغة", "حلقة خفيفة تسحبها نحو الإجراء."),
    DUAL_TRACKS("مساران", "مسار أخضر للرد وآخر أحمر للرفض."),
    CENTER_TRACKS("مساران في المنتصف", "المساران متقابلان من وسط الشاشة."),
    SLIDE("مرّر للرد", "اسحب المقبض للرد. يعمل والهاتف مقفل أو لا."),
}

enum class AnswerStyleGroup(val labelAr: String, val descriptionAr: String) {
    SINGLE_SLIDER("شريط تمرير مفرد", "مقبض واحد للسحب نحو الرد مع زر رفض واضح أسفله."),
    DUAL_SLIDERS("شريطان أو مساران", "مسار مستقل للرد وآخر للرفض لتقليل اللمس الخاطئ."),
    CIRCLE_DRAG("سحب أفقي ثنائي الاتجاه", "مقبض مركزي أو حلقة تسحبها نحو الرد أو الرفض."),
    ROUND_BUTTONS("أزرار دائرية", "لمس مباشر على أزرار دائرية واضحة للرد والرفض."),
    BIG_BUTTONS("أزرار عريضة كبيرة", "مساحة لمس كبيرة مثالية أثناء القيادة."),
}

/** True when the answer control itself already provides an explicit Reject/Decline action. */
fun AnswerStyle.hasBuiltInReject(): Boolean = this != AnswerStyle.SLIDE

/** Maps each of the 7 answer styles to its tailored settings group. */
fun AnswerStyle.settingsGroup(): AnswerStyleGroup = when (this) {
    AnswerStyle.SLIDE -> AnswerStyleGroup.SINGLE_SLIDER
    AnswerStyle.DUAL_TRACKS, AnswerStyle.CENTER_TRACKS -> AnswerStyleGroup.DUAL_SLIDERS
    AnswerStyle.CIRCLE_DRAG, AnswerStyle.EMPTY_CIRCLE -> AnswerStyleGroup.CIRCLE_DRAG
    AnswerStyle.CIRCLE_BUTTONS -> AnswerStyleGroup.ROUND_BUTTONS
    AnswerStyle.BIG_BUTTONS -> AnswerStyleGroup.BIG_BUTTONS
}

fun AnswerStyle.supportsHandleColor(): Boolean = when (this) {
    AnswerStyle.SLIDE,
    AnswerStyle.CIRCLE_DRAG,
    -> true
    else -> false
}

enum class InCallActionKey(val labelAr: String) {
    MUTE("كتم"),
    KEYPAD("لوحة الأرقام"),
    SPEAKER("الصوت"),
    ADD("إضافة"),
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
