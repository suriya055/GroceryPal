package com.grocerypal.core.engine

import com.grocerypal.core.engine.calculator.ChangeCalculator
import com.grocerypal.core.engine.calculator.ExpressionEvaluator
import com.grocerypal.core.engine.calculator.GroceryCalculationEngine
import com.grocerypal.core.engine.calculator.IncompatibleUnitDimensionException
import com.grocerypal.core.engine.calculator.ItemizedBillItem
import com.grocerypal.core.engine.calculator.PriceTrendCalculator
import com.grocerypal.core.engine.calculator.PriceTrendDirection
import com.grocerypal.core.engine.calculator.ProductCandidate
import com.grocerypal.core.engine.calculator.ProductComparisonEngine
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalculationEngineV11Test {

    // 1. Expression Evaluator Tests
    @Test
    fun testExpressionEvaluatorBasicMath() {
        // 2.50 + 3.75 - 1.20 = 5.05
        val res = ExpressionEvaluator.evaluate("2.50 + 3.75 - 1.20")
        assertTrue(res.isSuccess)
        assertEquals(BigDecimal("5.05"), res.getOrThrow())
    }

    @Test
    fun testExpressionEvaluatorPrecedenceAndParens() {
        // 2 + 3 * 4 = 14.00
        val res1 = ExpressionEvaluator.evaluate("2 + 3 * 4")
        assertTrue(res1.isSuccess)
        assertEquals(BigDecimal("14.00"), res1.getOrThrow())

        // (2 + 3) * 4 = 20.00
        val res2 = ExpressionEvaluator.evaluate("(2 + 3) * 4")
        assertTrue(res2.isSuccess)
        assertEquals(BigDecimal("20.00"), res2.getOrThrow())

        // Using unicode multiplication/division symbols: 3 × 1.99 + 2.50 ÷ 2
        // 3 * 1.99 = 5.97, 2.50 / 2 = 1.25 -> 5.97 + 1.25 = 7.22
        val res3 = ExpressionEvaluator.evaluate("3 × 1.99 + 2.50 ÷ 2")
        assertTrue(res3.isSuccess)
        assertEquals(BigDecimal("7.22"), res3.getOrThrow())
    }

    @Test
    fun testExpressionEvaluatorDivisionByZero() {
        val res = ExpressionEvaluator.evaluate("10 / 0")
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is ArithmeticException)
        assertEquals("Division by zero", res.exceptionOrNull()?.message)
    }

    // 2. Product Price Comparison Tests
    @Test
    fun testProductComparisonHighlightsCheapest() {
        // Brand A: 500 g for $4.00 -> $0.80 per 100g
        // Brand B: 1 kg (1000g) for $7.50 -> $0.75 per 100g (Cheapest!)
        // Brand C: 250 g for $2.20 -> $0.88 per 100g
        val candidates = listOf(
            ProductCandidate("p1", "Brand A", BigDecimal("500"), UnitOfMeasure.GRAM, Money.of("4.00")),
            ProductCandidate("p2", "Brand B", BigDecimal("1"), UnitOfMeasure.KILOGRAM, Money.of("7.50")),
            ProductCandidate("p3", "Brand C", BigDecimal("250"), UnitOfMeasure.GRAM, Money.of("2.20"))
        )

        val result = ProductComparisonEngine.compare(candidates, isMetric = true)
        assertEquals("p2", result.cheapestProductId)

        val brandA = result.products.first { it.candidate.id == "p1" }
        assertEquals(Money.of("0.80"), brandA.normalizedUnitPrice)
        assertFalse(brandA.isCheapest)
        assertEquals(Money.of("0.05"), brandA.differenceVsCheapest)
        assertEquals(BigDecimal("6.67"), brandA.percentageMoreExpensive)

        val brandB = result.products.first { it.candidate.id == "p2" }
        assertEquals(Money.of("0.75"), brandB.normalizedUnitPrice)
        assertTrue(brandB.isCheapest)
        assertEquals(Money.of("0.00"), brandB.differenceVsCheapest)
        assertEquals(BigDecimal("0.00"), brandB.percentageMoreExpensive)

        val brandC = result.products.first { it.candidate.id == "p3" }
        assertEquals(Money.of("0.88"), brandC.normalizedUnitPrice)
        assertFalse(brandC.isCheapest)
        assertEquals(Money.of("0.13"), brandC.differenceVsCheapest)
        assertEquals(BigDecimal("17.33"), brandC.percentageMoreExpensive)
    }

    @Test
    fun testProductComparisonRejectsIncompatibleDimensions() {
        val candidates = listOf(
            ProductCandidate("p1", "Sugar", BigDecimal("1"), UnitOfMeasure.KILOGRAM, Money.of("2.50")),
            ProductCandidate("p2", "Milk", BigDecimal("1"), UnitOfMeasure.LITER, Money.of("3.00"))
        )

        val ex = assertThrows(IncompatibleUnitDimensionException::class.java) {
            ProductComparisonEngine.compare(candidates)
        }
        assertTrue(ex.message!!.contains("incompatible unit dimensions: 'Sugar' is WEIGHT (kg) while 'Milk' is VOLUME (L)"))
    }

    // 3. Change Calculator Tests
    @Test
    fun testChangeCalculatorSufficientPayment() {
        val due = Money.of("37.85")
        val paid = Money.of("50.00")
        val result = ChangeCalculator.calculate(paid, due)

        assertFalse(result.isUnderpaid)
        assertEquals(Money.of("12.15"), result.changeDue)

        // Denominations for $12.15:
        // $10 Bill x 1 ($10.00)
        // $1 Bill x 2 ($2.00)
        // 10¢ Dime x 1 ($0.10)
        // 5¢ Nickel x 1 ($0.05)
        val breakdown = result.denominationBreakdown
        assertEquals(4, breakdown.size)
        assertEquals(1, breakdown.first { it.label.contains("10 Bill") }.count)
        assertEquals(2, breakdown.first { it.label.contains("1 Bill") }.count)
        assertEquals(1, breakdown.first { it.label.contains("Dime") }.count)
        assertEquals(1, breakdown.first { it.label.contains("Nickel") }.count)
    }

    @Test
    fun testChangeCalculatorUnderpaid() {
        val due = Money.of("20.00")
        val paid = Money.of("15.00")
        val result = ChangeCalculator.calculate(paid, due)

        assertTrue(result.isUnderpaid)
        assertEquals(Money.of("5.00"), result.shortfall)
        assertEquals(Money.of("0.00"), result.changeDue)
    }

    @Test
    fun testChangeCalculatorSuggestions() {
        val due = Money.of("14.25")
        val suggestions = ChangeCalculator.getSuggestedAmounts(due)

        assertTrue(suggestions.contains(Money.of("14.25"))) // Exact
        assertTrue(suggestions.contains(Money.of("15.00"))) // Next $1
        assertTrue(suggestions.contains(Money.of("20.00"))) // Next $5 / $10
        assertTrue(suggestions.contains(Money.of("50.00"))) // Next $50
        assertTrue(suggestions.contains(Money.of("100.00"))) // Next $100
    }

    // 4. Price Trend Calculator Tests
    @Test
    fun testPriceTrendIncrease() {
        val current = Money.of("3.85")
        val previous = Money.of("3.50")
        val result = PriceTrendCalculator.compute(current, previous)

        assertEquals(Money.of("0.35"), result.difference)
        assertEquals(BigDecimal("10.00"), result.percentageChange)
        assertEquals(PriceTrendDirection.INCREASE, result.direction)
        assertEquals("+$0.35 (+10.00%) vs last purchase", result.formattedSummary)
    }

    @Test
    fun testPriceTrendDecrease() {
        val current = Money.of("4.50")
        val previous = Money.of("5.00")
        val result = PriceTrendCalculator.compute(current, previous)

        assertEquals(Money.of("-0.50"), result.difference)
        assertEquals(BigDecimal("-10.00"), result.percentageChange)
        assertEquals(PriceTrendDirection.DECREASE, result.direction)
        assertEquals("-$0.50 (-10.00%) vs last purchase", result.formattedSummary)
    }

    // 5. Itemized Bill Splitter Tests
    @Test
    fun testItemizedBillSplitterStrictPennyConservation() {
        val participants = listOf(
            Pair("p1", "Alice"),
            Pair("p2", "Bob")
        )

        val items = listOf(
            ItemizedBillItem("1", "Pizza", Money.of("15.00"), listOf("p1", "p2")), // $7.50 each
            ItemizedBillItem("2", "Salad", Money.of("6.00"), listOf("p1")),         // $6.00 to Alice
            ItemizedBillItem("3", "Drink", Money.of("3.01"), listOf("p2")),         // $3.01 to Bob
            ItemizedBillItem("4", "Dessert", Money.of("5.00"), emptyList())          // Shared -> $2.50 each
        )

        val result = GroceryCalculationEngine.splitItemizedBill(items, participants)
        assertEquals(Money.of("29.01"), result.grandTotal)

        val alice = result.participantShares.first { it.participantId == "p1" }
        assertEquals(Money.of("16.00"), alice.totalShare) // 7.50 + 6.00 + 2.50 = 16.00

        val bob = result.participantShares.first { it.participantId == "p2" }
        assertEquals(Money.of("13.01"), bob.totalShare)   // 7.50 + 3.01 + 2.50 = 13.01

        val sumOfShares = result.participantShares.fold(Money.zero()) { acc, p -> acc + p.totalShare }
        assertEquals(result.grandTotal, sumOfShares) // $16.00 + $13.01 = $29.01 exactly
    }
}
