package com.varzden.gymtracker.util

import com.varzden.gymtracker.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `an entry with at least one usable value and nothing unusable is valid`() {
        assertTrue(SetEntryParser.validate("80", "4", "8").isValid)
        assertTrue(SetEntryParser.validate("", "", "12").isValid)
        assertTrue(SetEntryParser.validate("82,5", "", "").isValid)
    }

    @Test
    fun `three blank fields are reported as nothing entered`() {
        val validation = SetEntryParser.validate("", " ", "")

        assertFalse(validation.isValid)
        assertTrue(validation.nothingEntered)
        assertFalse(validation.weightInvalid)
        assertFalse(validation.setsInvalid)
    }

    @Test
    fun `a weight or set count that cannot be saved is flagged even when the rest is fine`() {
        val weight = SetEntryParser.validate(",", "4", "8")
        assertFalse(weight.isValid)
        assertTrue(weight.weightInvalid)
        assertFalse(weight.setsInvalid)
        assertFalse(weight.nothingEntered)

        val sets = SetEntryParser.validate("80", "0", "8")
        assertFalse(sets.isValid)
        assertTrue(sets.setsInvalid)
        assertFalse(sets.weightInvalid)
    }

    @Test
    fun `weight input keeps digits and one decimal separator`() {
        assertEquals("82.5", SetEntryParser.filterWeightInput("82.5"))
        assertEquals("82,5", SetEntryParser.filterWeightInput("82,5"))
        assertEquals("1.5", SetEntryParser.filterWeightInput("1..5"))
        assertEquals("1.25", SetEntryParser.filterWeightInput("1.2,5"))
        assertEquals("80", SetEntryParser.filterWeightInput("8a0 kg"))
        assertEquals("5", SetEntryParser.filterWeightInput("-5"))
        assertEquals("1000.25", SetEntryParser.filterWeightInput("1000.2567"))
    }

    @Test
    fun `sets input keeps digits only`() {
        assertEquals("4", SetEntryParser.filterSetsInput("4"))
        assertEquals("45", SetEntryParser.filterSetsInput("4.5"))
        assertEquals("3", SetEntryParser.filterSetsInput("3x"))
        assertEquals("123", SetEntryParser.filterSetsInput("12345"))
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

    @Test
    fun `a weight typed in pounds is stored in kilograms`() {
        val entry = SetEntryParser.parse("135", "3", "5", WeightUnit.LB)

        assertEquals(61.2349, entry.weightKg!!, 0.0001)
        assertEquals(3, entry.sets)
        assertEquals("5", entry.reps)
    }

    @Test
    fun `a weight typed in pounds comes back exactly as typed`() {
        listOf("135", "45", "2.5", "225", "132.5", "315", "1000").forEach { typed ->
            val storedKg = SetEntryParser.parse(typed, "", "", WeightUnit.LB).weightKg!!
            assertEquals(typed, SetEntryParser.formatWeight(storedKg, Locale.ENGLISH, WeightUnit.LB))
        }
    }

    @Test
    fun `kilograms are shown in pounds with at most two decimals`() {
        assertEquals("132.28", SetEntryParser.formatWeight(60.0, Locale.ENGLISH, WeightUnit.LB))
        assertEquals("220.46", SetEntryParser.formatWeight(100.0, Locale.ENGLISH, WeightUnit.LB))
        assertEquals("132,28", SetEntryParser.formatWeight(60.0, CROATIAN, WeightUnit.LB))
    }

    @Test
    fun `whether a weight can be saved does not depend on the unit`() {
        assertTrue(SetEntryParser.validate("135", "", "", WeightUnit.LB).isValid)
        assertTrue(SetEntryParser.validate("0", "3", "5", WeightUnit.LB).weightInvalid)
    }

    @Test
    fun `a change in weight carries its sign, and none when it rounds to nothing`() {
        assertEquals("+1.5", SetEntryParser.formatWeightChange(1.5, Locale.ENGLISH))
        assertEquals("−0.8", SetEntryParser.formatWeightChange(-0.8, Locale.ENGLISH))
        assertEquals("−0,8", SetEntryParser.formatWeightChange(-0.8, CROATIAN))
        assertEquals("0", SetEntryParser.formatWeightChange(0.0, Locale.ENGLISH))
        assertEquals("0", SetEntryParser.formatWeightChange(-0.001, Locale.ENGLISH))
        assertEquals("+2.2", SetEntryParser.formatWeightChange(1.0, Locale.ENGLISH, WeightUnit.LB))
    }

    private companion object {
        val CROATIAN: Locale = Locale.forLanguageTag("hr")
    }
}
