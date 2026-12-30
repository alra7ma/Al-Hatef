package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.model.ContactEntry
import com.example.data.model.PhoneNumberItem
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
        jobTitle: String = "",
        email: String = "",
        address: String = "",
        notes: String = "",
        tag: String = "",
        birthday: String = "",
        accountName: String = "",
        dealValue: String = "",
        numbers: List<PhoneNumberItem> = emptyList(),
        starred: Boolean = false,
    ) = ContactEntry(
        id = id,
        displayName = name,
        primaryNumber = number,
        numbers = numbers,
        organization = org,
        jobTitle = jobTitle,
        email = email,
        address = address,
        notes = notes,
        customTag = tag,
        birthday = birthday,
        accountName = accountName,
        dealValue = dealValue,
        isStarred = starred,
    )

    @Test
    fun `hamza on waw and ya map to key 3`() {
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('ؤ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('ئ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('أ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('إ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('آ'))
        assertEquals('3', ArabicPhoneUtils.charToT9Digit('ا'))
    }

    @Test
    fun `word start only rejects mid-word matches and incomplete earlier words`() {
        // "محمد" = 8685, "حسن" = 647
        // Mid-word "حمد" (685) inside "محمد" must NOT match
        assertFalse(TruePhoneT9.matchSingle("محمد حسن", "685").matched)
        // Incomplete first word "محم" (868) followed by "حسن" (647) must NOT match
        assertFalse(TruePhoneT9.matchSingle("محمد حسن", "868647").matched)
        // Incomplete first word "مح" (86) followed by "أحمد" (3685) must NOT match
        assertFalse(TruePhoneT9.matchSingle("محمد أحمد", "863685").matched)
        // Complete first word "محمد" (8685) followed by prefix of second word "حس" (64) MUST match
        val ok = TruePhoneT9.matchSingle("محمد حسن", "868564")
        assertTrue(ok.matched)
        assertEquals(6, ok.indices.size)
        // Same word cannot be used twice
        assertFalse(TruePhoneT9.matchSingle("محمد", "86858685").matched)
    }

    @Test
    fun `definite article AL is optional when starting a word`() {
        // "الجمل" = 38688 (with ال) or 688 (without ال)
        // "محمد" = 8685
        val withAl = TruePhoneT9.matchSingle("محمد الجمل", "868538688")
        assertTrue(withAl.matched)
        assertEquals(9, withAl.indices.size)

        val withoutAl = TruePhoneT9.matchSingle("محمد الجمل", "8685688")
        assertTrue(withoutAl.matched)
        assertEquals(7, withoutAl.indices.size)

        val withoutAlPrefix = TruePhoneT9.matchSingle("محمد الجمل", "68")
        assertTrue(withoutAlPrefix.matched)
        assertEquals(listOf(7, 8), withoutAlPrefix.indices.toList())
    }

    @Test
    fun `cross field any order allows jumping between fields and back`() {
        // Name: "محمد علي" -> "محمد"=8685, "علي"=987
        // Org: "الرحمة" -> "رحمة"=5682 (without ال)
        // Jump: Name("محمد"=8685) -> Org("رحمة"=5682) -> back to Name("علي"=987)
        val res = TruePhoneT9.matchContactFields(
            displayName = "محمد علي",
            secondaryFields = listOf("الرحمة"),
            rawQueryDigits = "86855682987",
        )
        assertTrue(res.matched)
        assertEquals(7, res.nameIndices.size) // محمد (4) + علي (3)
        assertEquals(4, res.secondaryIndices.size) // رحمة (4)
        assertEquals("الرحمة", res.matchedSecondary)

        // Reverse order: Org first then Name
        val rev = TruePhoneT9.matchContactFields(
            displayName = "محمد علي",
            secondaryFields = listOf("الرحمة"),
            rawQueryDigits = "56828685",
        )
        assertTrue(rev.matched)
        assertEquals(4, rev.nameIndices.size)
        assertEquals(4, rev.secondaryIndices.size)
    }

    @Test
    fun `matchKeypadItems searches email, address, tag, jobTitle, birthday, accountName, dealValue and number labels`() {
        // "ahmed" = 24633, "gmail" = 46245, "cairo" = 22476
        val cEmail = contact(1, "سالم", email = "ahmed@gmail.com")
        // "مهندس" = 87754, "مدني" = 8577
        val cJob = contact(2, "طارق", jobTitle = "مهندس مدني")
        // "القاهرة" without ال = "قاهرة" = 83752
        val cAddr = contact(3, "كريم", address = "القاهرة الجديدة")
        // "عائلة" = 93382
        val cTag = contact(4, "يوسف", tag = "عائلة")
        // label "منزل" = 8758
        val cLabel = contact(5, "ناصر", numbers = listOf(PhoneNumberItem("01234567890", "منزل")))
        val cBday = contact(6, "هشام", birthday = "1995-07-12")
        val cAcct = contact(7, "عمر", accountName = "work@company.com")
        val cDeal = contact(8, "زياد", dealValue = "45000")

        assertTrue(matchKeypadItems("2463346245", listOf(cEmail)).any { it.contact.id == 1L })
        assertTrue(matchKeypadItems("8775485", listOf(cJob)).any { it.contact.id == 2L })
        assertTrue(matchKeypadItems("83752", listOf(cAddr)).any { it.contact.id == 3L })
        assertTrue(matchKeypadItems("93382", listOf(cTag)).any { it.contact.id == 4L })
        assertTrue(matchKeypadItems("8758", listOf(cLabel)).any { it.contact.id == 5L })
        assertTrue(matchKeypadItems("1995", listOf(cBday)).any { it.contact.id == 6L })
        assertTrue(matchKeypadItems("26672", listOf(cAcct)).any { it.contact.id == 7L })
        assertTrue(matchKeypadItems("45000", listOf(cDeal)).any { it.contact.id == 8L })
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
    fun `ta marbuta matches both key 2 and key 7`() {
        assertTrue(TruePhoneT9.matchSingle("فاطمة", "83982").matched)
        assertTrue(TruePhoneT9.matchSingle("فاطمة", "83987").matched)
    }

    @Test
    fun `unrelated gibberish does not match`() {
        assertFalse(TruePhoneT9.matchSingle("كريم يوسف حسن", "99999").matched)
        assertFalse(TruePhoneT9.matchContactFields("أحمد علي", listOf("شركة النور"), "292929").matched)
    }
}
