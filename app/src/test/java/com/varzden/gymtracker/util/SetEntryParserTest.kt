package com.varzden.gymtracker.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SetEntryParserTest {

    @Test
    fun `parses weight with dot or comma decimal separator`() {
        assertEquals(82.5, SetEntryParser.parseWeight("82.5"))
        assertEquals(82.5, SetEntryParser.parseWeight("82,5"))
        assertEquals(80.0, SetEntryParser.parseWeight(" 80 "))
    }

    @Test
    fun `rejects non-positive or non-numeric weight`() {
        assertNull(SetEntryParser.parseWeight(""))
        assertNull(SetEntryParser.parseWeight("abc"))
        assertNull(SetEntryParser.parseWeight("0"))
        assertNull(SetEntryParser.parseWeight("-5"))
        assertNull(SetEntryParser.parseWeight("NaN"))
    }

    @Test
    fun `parses sets as a positive integer`() {
        assertEquals(4, SetEntryParser.parseSets("4"))
        assertNull(SetEntryParser.parseSets("0"))
        assertNull(SetEntryParser.parseSets("4.5"))
        assertNull(SetEntryParser.parseSets(""))
    }

    @Test
    fun `parse keeps reps as trimmed free text`() {
        val entry = SetEntryParser.parse("80", "4", " 8-10 ")
        assertEquals(80.0, entry.weightKg)
        assertEquals(4, entry.sets)
        assertEquals("8-10", entry.reps)
    }

    @Test
    fun `entry with nothing usable is empty`() {
        assertTrue(SetEntryParser.parse("", "", "   ").isEmpty)
        assertTrue(SetEntryParser.parse("x", "y", "").isEmpty)
    }

    @Test
    fun `formats whole weights without decimals`() {
        assertEquals("80", SetEntryParser.formatWeight(80.0, Locale.ENGLISH))
        assertEquals("82.5", SetEntryParser.formatWeight(82.5, Locale.ENGLISH))
        assertEquals("100", SetEntryParser.formatWeight(100.0, Locale.ENGLISH))
        assertEquals("1000", SetEntryParser.formatWeight(1000.0, Locale.ENGLISH))
        assertEquals("21.25", SetEntryParser.formatWeight(21.25, Locale.ENGLISH))
    }

    @Test
    fun `formats weights with the decimal separator of the locale`() {
        assertEquals("82,5", SetEntryParser.formatWeight(82.5, CROATIAN))
        assertEquals("80", SetEntryParser.formatWeight(80.0, CROATIAN))
        assertEquals("1000", SetEntryParser.formatWeight(1000.0, CROATIAN))
    }

    @Test
    fun `reads back what it formats in either locale`() {
        listOf(Locale.ENGLISH, CROATIAN).forEach { locale ->
            assertEquals(82.5, SetEntryParser.parseWeight(SetEntryParser.formatWeight(82.5, locale)))
        }
    }

    private companion object {
        val CROATIAN: Locale = Locale.forLanguageTag("hr")
    }
}
