package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.model.ContactEntry
import com.example.ui.screens.buildHighlightedNumber
import com.example.ui.screens.buildHighlightedText
import com.example.ui.screens.snippetAroundMatch
import com.example.ui.viewmodel.matchKeypadItems
import com.example.util.ArabicPhoneUtils
import com.example.util.TruePhoneT9
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlHatefTruePhoneT9Test {

    private fun contact(
        id: Long,
        name: String,
        number: String = "010000000$id",
        org: String = "",
        notes: String = "",
        starred: Boolean = false,
    ) = ContactEntry(
        id = id,
        displayName = name,
        primaryNumber = number,
        organization = org,
        notes = notes,
        isStarred = starred,
    )

    @Test
    fun `hamza on waw and ya map to key 3 like True Phone`() {
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('ؤ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('ئ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('أ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('إ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('آ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('ا'))
    }

    @Test
    fun `query 868538688 matches all True Phone screenshot examples`() {
        val names = listOf(
            "محمد أسامة الجمل",
            ". محمد الحلبي. ماما كير",
            ". محمد الحوفي .. المتحدة للحاجة الساقعة",
            "والدة محمد أسامة الجمل",
        )
        for (name in names) {
            val match = TruePhoneT9.matchSingle(name, "868538688")
            assertTrue("Expected 868538688 to match '$name'", match.matched)
            assertEquals("Expected 9 highlighted indices for '$name'", 9, match.indices.size)
            assertTrue(
                "Indices must be strictly increasing for '$name'",
                match.indices.toList().zipWithNext().all { (a, b) -> a < b },
            )
        }
    }

    @Test
    fun `query 8685977 matches single field and cross field True Phone examples`() {
        val latif = TruePhoneT9.matchContactFields(
            displayName = ". محمد عبد اللطيف عمارة 27",
            secondaryFields = listOf("هيام عبد الفضيل"),
            rawQueryDigits = "8685977",
        )
        assertTrue("Expected cross-field match for محمد عبد اللطيف + هيام", latif.matched)
        assertTrue(latif.nameIndices.isNotEmpty())
        assertTrue(latif.secondaryIndices.isNotEmpty())
        assertEquals("هيام عبد الفضيل", latif.matchedSecondary)

        val nasser = TruePhoneT9.matchContactFields(
            displayName = ". محمد عبد الناصر المحامي",
            secondaryFields = listOf("تبع محمد عبد الوهاب - من أبو بكر هنخلي"),
            rawQueryDigits = "8685977",
        )
        assertTrue("Expected match for محمد عبد الناصر + notes", nasser.matched)
        assertTrue(nasser.nameIndices.isNotEmpty())
        assertEquals(7, nasser.nameIndices.size + nasser.secondaryIndices.size)

        val directNames = listOf(
            "الأسطى محمد غنيم",
            "محمد سعيد. حجر فرعوني",
            "محمد عبده غنيمي",
        )
        for (name in directNames) {
            val match = TruePhoneT9.matchContactFields(name, emptyList(), "8685977")
            assertTrue("Expected 8685977 to match '$name'", match.matched)
            assertEquals(7, match.nameIndices.size)
        }
    }

    @Test
    fun `unrelated gibberish does not match`() {
        val res = TruePhoneT9.matchSingle("كريم يوسف حسن", "99999")
        assertFalse(res.matched)
        val cross = TruePhoneT9.matchContactFields("أحمد علي", listOf("شركة النور"), "292929")
        assertFalse(cross.matched)
    }

    @Test
    fun `matchKeypadItems ranks exact number prefix above contiguous T9 and call count breaks ties`() {
        val cExactNum = contact(1, "خالد محمود", number = "8685600111")
        val cContiguous = contact(2, "محمد حسن", number = "01222222222")
        val cJumped = contact(3, "محمد أسامة حسن", number = "01111111111")
        val cJumpedLow = contact(4, "محمد أسامة حسان", number = "01555555555")
        val counts = mapOf("111111111" to 20, "555555555" to 2)

        val items = matchKeypadItems("86856", listOf(cJumpedLow, cJumped, cContiguous, cExactNum), counts)
        assertEquals(cExactNum.id, items[0].contact.id)
        assertEquals("86856", items[0].numberMatchQuery)
        assertEquals(cContiguous.id, items[1].contact.id)
        assertEquals(5, items[1].nameHighlightIndices.size)
        assertEquals(cJumped.id, items[2].contact.id)
    }

    @Test
    fun `highlight builders and snippet trimmer preserve exact spans`() {
        val name = "محمد أسامة الجمل"
        val indices = intArrayOf(0, 1, 2, 3, 11, 12, 13, 14, 15)
        val annotated = buildHighlightedText(name, indices, Color.Cyan)
        assertEquals(name, annotated.text)
        assertEquals(2, annotated.spanStyles.size)

        val numAnnotated = buildHighlightedNumber("+20 01022360003", "2236", Color.Cyan)
        assertTrue(numAnnotated.spanStyles.isNotEmpty())
        val firstSpan = numAnnotated.spanStyles.first()
        assertEquals("2236", numAnnotated.text.substring(firstSpan.start, firstSpan.end))

        val longNote = "ملاحظة طويلة جداً عن تبع محمد عبد الوهاب من أبو بكر هنخلي للتواصل السريع"
        val matchPos = longNote.indexOf("الوهاب")
        val noteIdx = intArrayOf(matchPos, matchPos + 1, matchPos + 2)
        val (snippet, shifted) = snippetAroundMatch(longNote, noteIdx, maxLen = 32)
        assertTrue(snippet.length <= 44)
        assertTrue(shifted.isNotEmpty())
        assertEquals(longNote[matchPos], snippet[shifted.first()])
    }

    @Test
    fun `ta marbuta matches both key 2 and key 7 in True Phone T9`() {
        assertTrue(TruePhoneT9.matchSingle("فاطمة", "83982").matched)
        assertTrue(TruePhoneT9.matchSingle("فاطمة", "83987").matched)
    }
}
