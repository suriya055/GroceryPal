package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class PriceTrendCalculatorTest {

    @Test
    fun testSameNameItemIdenticalUnits() {
        // Last purchase: $4.00, Current: $3.50
        val currentPrice = Money(BigDecimal("3.50"), "USD")
        val previousPrice = Money(BigDecimal("4.00"), "USD")

        val result = PriceTrendCalculator.computeWithUnits(
            currentPrice = currentPrice,
            currentUnit = UnitOfMeasure.KILOGRAM,
            previousPrice = previousPrice,
            previousUnit = UnitOfMeasure.KILOGRAM
        )

        assertNotNull(result)
        assertEquals(PriceTrendDirection.DECREASE, result!!.direction)
        assertEquals(Money(BigDecimal("-0.50"), "USD"), result.difference)
        assertEquals(BigDecimal("-12.50"), result.percentageChange)
        assertEquals("-$0.50/kg (-12.50%) vs last purchase", result.formattedSummary)
    }

    @Test
    fun testSameDimensionDifferentUnitsConversion() {
        // Previous purchase: $10.00 per 1 Kilogram
        // Current purchase: $0.012 per 1 Gram (which is $12.00 per kg)
        // Normalized comparison unit: KILOGRAM
        // Both prices normalized to kg: $12.00/kg vs $10.00/kg
        // Difference: +$2.00/kg (+20.00%) vs last purchase (never +$0.00/g)
        val currentPrice = Money(BigDecimal("0.012"), "USD")
        val previousPrice = Money(BigDecimal("10.00"), "USD")

        val result = PriceTrendCalculator.computeWithUnits(
            currentPrice = currentPrice,
            currentUnit = UnitOfMeasure.GRAM,
            previousPrice = previousPrice,
            previousUnit = UnitOfMeasure.KILOGRAM
        )

        assertNotNull(result)
        assertEquals(PriceTrendDirection.INCREASE, result!!.direction)
        assertEquals(Money(BigDecimal("2.00"), "USD"), result.difference)
        assertEquals(BigDecimal("20.00"), result.percentageChange)
        assertEquals("+$2.00/kg (+20.00%) vs last purchase", result.formattedSummary)
        assertEquals(UnitOfMeasure.KILOGRAM, result.comparisonUnit)
    }

    @Test
    fun testIncompatibleUnitDimensionsReturnsNull() {
        // Previous purchase: $5.00 per 1 Kilogram
        // Current purchase: $2.00 per 1 Piece
        // Weight vs Count dimensions cannot be directly converted
        val currentPrice = Money(BigDecimal("2.00"), "USD")
        val previousPrice = Money(BigDecimal("5.00"), "USD")

        val result = PriceTrendCalculator.computeWithUnits(
            currentPrice = currentPrice,
            currentUnit = UnitOfMeasure.PIECE,
            previousPrice = previousPrice,
            previousUnit = UnitOfMeasure.KILOGRAM
        )

        assertNull("Cross-dimension comparison should safely return null", result)
    }

    @Test
    fun testNoPriceChange() {
        val currentPrice = Money(BigDecimal("5.00"), "USD")
        val previousPrice = Money(BigDecimal("5.00"), "USD")

        val result = PriceTrendCalculator.compute(currentPrice, previousPrice)

        assertEquals(PriceTrendDirection.UNCHANGED, result.direction)
        assertEquals(Money.zero("USD"), result.difference)
        assertEquals(BigDecimal("0.00"), result.percentageChange)
        assertEquals("No price change vs last purchase", result.formattedSummary)
    }
}
