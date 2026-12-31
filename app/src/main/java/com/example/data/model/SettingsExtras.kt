package com.example.data.model

enum class AnswerStyle(val labelAr: String, val subtitleAr: String) {
    SLIDE("مرّر للرد", "اسحب المقبض للرد. يعمل والهاتف مقفل أو لا."),
    BUTTONS("أزرار الرد", "المس رفض أو رد – دون سحب."),
    BIG_BUTTONS("أزرار كبيرة", "أزرار بعرض الشاشة – أسهل أثناء القيادة."),
    DUAL_SLIDERS("شريطا تمرير", "واحد للرد وآخر للرفض."),
    SWIPE_UP_DOWN("اسحب لأعلى أو لأسفل", "اسحب للأعلى للرد أو للأسفل للرفض."),
    CIRCLE_DRAG("اسحب الدائرة", "اسحب الدائرة نحو الرد أو الرفض."),
    SIDE_SWIPE("السحب الجانبي", "اسحب أفقياً بين الرد والرفض."),
    EMPTY_CIRCLE("اسحب الدائرة الفارغة", "حلقة خفيفة تسحبها نحو الإجراء."),
    DUAL_TRACKS("مساران", "مسار أخضر للرد وآخر أحمر للرفض."),
    CENTER_TRACKS("مساران في المنتصف", "المساران متقابلان من وسط الشاشة."),
    CIRCLE_BUTTONS("أزرار دائرية", "أزرار دائرية كبيرة للرد والرفض."),
}

enum class AnswerStyleGroup(val labelAr: String, val descriptionAr: String) {
    SINGLE_SLIDER("شريط تمرير مفرد", "مقبض واحد للسحب نحو الرد مع زر رفض واضح أسفله."),
    DUAL_SLIDERS("شريطان أو مساران", "مسار مستقل للرد وآخر للرفض لتقليل اللمس الخاطئ."),
    VERTICAL_SWIPE("سحب رأسي", "حركة لأعلى للرد ولأسفل للرفض بيد واحدة."),
    CIRCLE_DRAG("سحب أفقي ثنائي الاتجاه", "مقبض مركزي أو حلقة تسحبها نحو الرد أو الرفض."),
    ROUND_BUTTONS("أزرار دائرية", "لمس مباشر على أزرار دائرية واضحة للرد والرفض."),
    BIG_BUTTONS("أزرار عريضة كبيرة", "مساحة لمس كبيرة مثالية أثناء القيادة."),
}

/** True when the answer control itself already provides an explicit Reject/Decline action. */
fun AnswerStyle.hasBuiltInReject(): Boolean = this != AnswerStyle.SLIDE

/** Maps each of the 11 answer styles to its tailored settings group. */
fun AnswerStyle.settingsGroup(): AnswerStyleGroup = when (this) {
    AnswerStyle.SLIDE -> AnswerStyleGroup.SINGLE_SLIDER
    AnswerStyle.DUAL_SLIDERS, AnswerStyle.DUAL_TRACKS, AnswerStyle.CENTER_TRACKS -> AnswerStyleGroup.DUAL_SLIDERS
    AnswerStyle.SWIPE_UP_DOWN -> AnswerStyleGroup.VERTICAL_SWIPE
    AnswerStyle.CIRCLE_DRAG, AnswerStyle.SIDE_SWIPE, AnswerStyle.EMPTY_CIRCLE -> AnswerStyleGroup.CIRCLE_DRAG
    AnswerStyle.BUTTONS, AnswerStyle.CIRCLE_BUTTONS -> AnswerStyleGroup.ROUND_BUTTONS
    AnswerStyle.BIG_BUTTONS -> AnswerStyleGroup.BIG_BUTTONS
}

fun AnswerStyle.supportsHandleColor(): Boolean = when (this) {
    AnswerStyle.SLIDE,
    AnswerStyle.SWIPE_UP_DOWN,
    AnswerStyle.CIRCLE_DRAG,
    AnswerStyle.SIDE_SWIPE,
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
