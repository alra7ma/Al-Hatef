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

fun formatLastNameFirst(displayName: String): String {
    val trimmed = displayName.trim()
    val parts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.size < 2) return trimmed
    return "${parts.last()} ${parts.dropLast(1).joinToString(" ")}"
}
