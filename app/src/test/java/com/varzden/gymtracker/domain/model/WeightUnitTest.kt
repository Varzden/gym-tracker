package com.varzden.gymtracker.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightUnitTest {

    @Test
    fun `pounds are the default only where they are the everyday unit`() {
        assertEquals(WeightUnit.LB, WeightUnit.defaultFor("US"))
        assertEquals(WeightUnit.LB, WeightUnit.defaultFor("us"))
        assertEquals(WeightUnit.KG, WeightUnit.defaultFor("HR"))
        assertEquals(WeightUnit.KG, WeightUnit.defaultFor("GB"))
        assertEquals(WeightUnit.KG, WeightUnit.defaultFor(""))
    }

    @Test
    fun `converts both ways`() {
        assertEquals(45.359237, WeightUnit.LB.toKg(100.0), 1e-9)
        assertEquals(100.0, WeightUnit.LB.fromKg(45.359237), 1e-9)
        assertEquals(82.5, WeightUnit.KG.toKg(82.5), 0.0)
        assertEquals(82.5, WeightUnit.KG.fromKg(82.5), 0.0)
    }

    @Test
    fun `an unknown or missing stored value means nothing was chosen`() {
        assertEquals(WeightUnit.LB, WeightUnit.fromStorage("LB"))
        assertNull(WeightUnit.fromStorage(null))
        assertNull(WeightUnit.fromStorage("stone"))
    }
}
