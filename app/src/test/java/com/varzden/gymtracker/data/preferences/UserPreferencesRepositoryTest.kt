package com.varzden.gymtracker.data.preferences

import com.varzden.gymtracker.domain.model.WeightUnit
import com.varzden.gymtracker.testing.InMemoryDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UserPreferencesRepositoryTest {

    @Test
    fun `the weight unit follows the region until one is chosen, then the choice wins`() = runTest {
        var regional = WeightUnit.LB
        val preferences = UserPreferencesRepository(InMemoryDataStore(), defaultWeightUnit = { regional })

        assertEquals(WeightUnit.LB, preferences.weightUnit.first())

        regional = WeightUnit.KG
        assertEquals(WeightUnit.KG, preferences.weightUnit.first())

        preferences.setWeightUnit(WeightUnit.LB)
        assertEquals(WeightUnit.LB, preferences.weightUnit.first())
    }

    @Test
    fun `kilograms unless told otherwise`() = runTest {
        assertEquals(WeightUnit.KG, UserPreferencesRepository(InMemoryDataStore()).weightUnit.first())
    }
}
