package com.grocerypal.core.engine

import com.grocerypal.core.engine.converter.UnitConverter
import com.grocerypal.core.engine.model.UnitOfMeasure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

class UnitConverterTest {

    @Test
    fun testKilogramsToGrams() {
        // 1.5 kg -> 1500 g
        val result = UnitConverter.convert(
            quantity = BigDecimal("1.5"),
            sourceUnit = UnitOfMeasure.KILOGRAM,
            targetUnit = UnitOfMeasure.GRAM,
            scale = 2
        )
        assertEquals(BigDecimal("1500.00"), result)
    }

    @Test
    fun testGramsToKilograms() {
        // 750 g -> 0.75 kg
        val result = UnitConverter.convert(
            quantity = BigDecimal("750"),
            sourceUnit = UnitOfMeasure.GRAM,
            targetUnit = UnitOfMeasure.KILOGRAM,
            scale = 2
        )
        assertEquals(BigDecimal("0.75"), result)
    }

    @Test
    fun testUnitConversionRoundTrip() {
        // Round trip: 2.5000 kg -> grams -> kg
        val originalKg = BigDecimal("2.5000")
        val inGrams = UnitConverter.convert(
            quantity = originalKg,
            sourceUnit = UnitOfMeasure.KILOGRAM,
            targetUnit = UnitOfMeasure.GRAM,
            scale = 4
        )
        assertEquals(BigDecimal("2500.0000"), inGrams)

        val backToKg = UnitConverter.convert(
            quantity = inGrams,
            sourceUnit = UnitOfMeasure.GRAM,
            targetUnit = UnitOfMeasure.KILOGRAM,
            scale = 4
        )
        assertEquals(originalKg, backToKg)
    }

    @Test
    fun testPoundToGramsAndBack() {
        // 1 lb = 453.5924 g (rounded to 4 decimal places)
        val oneLb = BigDecimal("1.0000")
        val grams = UnitConverter.convert(
            quantity = oneLb,
            sourceUnit = UnitOfMeasure.POUND,
            targetUnit = UnitOfMeasure.GRAM,
            scale = 4
        )
        assertEquals(BigDecimal("453.5924"), grams)

        val backToLb = UnitConverter.convert(
            quantity = grams,
            sourceUnit = UnitOfMeasure.GRAM,
            targetUnit = UnitOfMeasure.POUND,
            scale = 4
        )
        assertEquals(BigDecimal("1.0000"), backToLb)
    }

    @Test
    fun testIncompatibleDimensionThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            UnitConverter.convert(
                quantity = BigDecimal("1.0"),
                sourceUnit = UnitOfMeasure.KILOGRAM,
                targetUnit = UnitOfMeasure.LITER
            )
        }
    }
}
