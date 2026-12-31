package com.example

import com.example.data.model.ToolsDestination
import com.example.ui.screens.tools.buildToolTiles
import com.example.ui.screens.tools.campaignStatusLabelAr
import com.example.ui.screens.tools.filterToolTiles
import com.example.ui.screens.tools.groupToolsIntoSections
import com.example.ui.screens.tools.parsePinnedToolNames
import com.example.ui.screens.tools.togglePinnedToolSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolsHubStateTest {

    @Test
    fun buildToolTiles_setsAttentionBadgesAndSubtitles() {
        val tiles = buildToolTiles(
            pendingReminders = 3,
            duplicateCount = 2,
            activeRulesCount = 4,
            notesCount = 5,
            quickRepliesCount = 6,
            ussdCount = 7,
        )
        assertEquals(8, tiles.size)
        val crm = tiles.first { it.dest == ToolsDestination.CRM_QUEUE }
        val dup = tiles.first { it.dest == ToolsDestination.DUPLICATES_CLEANER }
        val notes = tiles.first { it.dest == ToolsDestination.NOTES_HUB }
        val templates = tiles.first { it.dest == ToolsDestination.TEMPLATES_USSD }
        assertEquals(3, crm.attentionCount)
        assertEquals(2, dup.attentionCount)
        assertTrue(notes.subtitle.contains("5"))
        assertTrue(templates.subtitle.contains("6") && templates.subtitle.contains("7"))
    }

    @Test
    fun filterToolTiles_supportsArabicNormalization() {
        val tiles = buildToolTiles(0, 0, 0, 0)
        val byNoHamza = filterToolTiles(tiles, "اتمته")
        assertTrue(byNoHamza.any { it.dest == ToolsDestination.AUTOMATION })

        val byCategory = filterToolTiles(tiles, "البيانات")
        assertEquals(2, byCategory.size)

        val noMatch = filterToolTiles(tiles, "كلمة_غير_موجودة_123")
        assertTrue(noMatch.isEmpty())
    }

    @Test
    fun groupToolsIntoSections_floatsPinnedFirstWithoutDuplicates() {
        val tiles = buildToolTiles(0, 0, 0, 0)
        val sections = groupToolsIntoSections(tiles, setOf(ToolsDestination.MY_CARD_QR.name, ToolsDestination.ANALYTICS.name))
        assertEquals("أدواتك المثبتة", sections.first().title)
        assertEquals(2, sections.first().tiles.size)
        val allGrouped = sections.flatMap { it.tiles }
        assertEquals(tiles.size, allGrouped.size)
        assertEquals(tiles.size, allGrouped.map { it.dest }.toSet().size)
    }

    @Test
    fun toggleAndParsePinnedTools_sanitizesUnknownEntries() {
        val parsed = parsePinnedToolNames(setOf("NOTES_HUB", "UNKNOWN_DEST", "AUTOMATION"))
        assertEquals(setOf("NOTES_HUB", "AUTOMATION"), parsed)
        val removed = togglePinnedToolSet(parsed, "NOTES_HUB")
        assertEquals(setOf("AUTOMATION"), removed)
        val added = togglePinnedToolSet(removed, "CRM_QUEUE")
        assertEquals(setOf("AUTOMATION", "CRM_QUEUE"), added)
    }

    @Test
    fun campaignStatusLabelAr_localizesKnownStatuses() {
        assertEquals("قيد الانتظار", campaignStatusLabelAr("PENDING"))
        assertEquals("تم الرد", campaignStatusLabelAr("ANSWERED"))
        assertEquals("لم يرد", campaignStatusLabelAr("no_answer"))
        assertEquals("مكتمل", campaignStatusLabelAr("DONE"))
    }
}
