package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ChangeCalculatorTest {

    @Test
    fun testUSDChangeCalculationWithDenominations() {
        val totalDue = Money(BigDecimal("34.67"), "USD")
        val amountPaid = Money(BigDecimal("50.00"), "USD")

        val result = ChangeCalculator.calculate(amountPaid, totalDue)

        assertFalse(result.isUnderpaid)
        assertEquals(Money(BigDecimal("15.33"), "USD"), result.changeDue)

        // Expected breakdown for $15.33:
        // $10 Bill: 1 ($10.00) -> remaining $5.33
        // $5 Bill: 1 ($5.00) -> remaining $0.33
        // 25¢ Quarter: 1 ($0.25) -> remaining $0.08
        // 5¢ Nickel: 1 ($0.05) -> remaining $0.03
        // 1¢ Penny: 3 ($0.03) -> remaining $0.00
        val counts = result.denominationBreakdown.associate { it.label to it.count }
        assertEquals(1, counts["$10 Bill"])
        assertEquals(1, counts["$5 Bill"])
        assertEquals(1, counts["25¢ Quarter"])
        assertEquals(1, counts["5¢ Nickel"])
        assertEquals(3, counts["1¢ Penny"])

        val sumBreakdown = result.denominationBreakdown.fold(Money.zero("USD")) { acc, item ->
            acc + (item.denomination * BigDecimal.valueOf(item.count.toLong()))
        }.roundToDisplay()
        assertEquals(result.changeDue, sumBreakdown)
    }

    @Test
    fun testINRChangeCalculationWithRBIDenominations() {
        val totalDue = Money(BigDecimal("685.50"), "INR")
        val amountPaid = Money(BigDecimal("1000.00"), "INR")

        val result = ChangeCalculator.calculate(amountPaid, totalDue)

        assertFalse(result.isUnderpaid)
        // 1000.00 - 685.50 = 314.50
        assertEquals(Money(BigDecimal("314.50"), "INR"), result.changeDue)

        // Expected RBI denominations for ₹314.50:
        // ₹200 Note: 1 (₹200.00) -> remaining ₹114.50
        // ₹100 Note: 1 (₹100.00) -> remaining ₹14.50
        // ₹10 Note / Coin: 1 (₹10.00) -> remaining ₹4.50
        // ₹2 Coin: 2 (₹4.00) -> remaining ₹0.50
        // 50p Coin: 1 (₹0.50) -> remaining ₹0.00
        val counts = result.denominationBreakdown.associate { it.label to it.count }
        assertEquals(1, counts["₹200 Note"])
        assertEquals(1, counts["₹100 Note"])
        assertEquals(1, counts["₹10 Note / Coin"])
        assertEquals(2, counts["₹2 Coin"])
        assertEquals(1, counts["50p Coin"])

        val sumBreakdown = result.denominationBreakdown.fold(Money.zero("INR")) { acc, item ->
            acc + (item.denomination * BigDecimal.valueOf(item.count.toLong()))
        }.roundToDisplay()
        assertEquals(result.changeDue, sumBreakdown)
    }

    @Test
    fun testINRUnderpaidShortfall() {
        val totalDue = Money(BigDecimal("600.00"), "INR")
        val amountPaid = Money(BigDecimal("500.00"), "INR")

        val result = ChangeCalculator.calculate(amountPaid, totalDue)

        assertTrue(result.isUnderpaid)
        assertEquals(Money(BigDecimal("100.00"), "INR"), result.shortfall)
        assertEquals(Money.zero("INR"), result.changeDue)
        assertTrue(result.denominationBreakdown.isEmpty())
    }

    @Test
    fun testINRCashRoundingToNearestWholeRupeeOption() {
        // Hand-calculated Test Case 1 (rounds up to ₹7.00):
        // Total: ₹43.40, Paid: ₹50.00
        // Raw Difference: 50.00 - 43.40 = 6.60
        // With roundToNearestWhole = true: 6.60 -> round HALF_UP to 0 decimals = 7.00
        // Expected Breakdown:
        // - ₹5 Coin / Note: 1 (remaining ₹2.00)
        // - ₹2 Coin: 1 (remaining ₹0.00)
        // (50p Coin is excluded from whole-rupee cash change)
        val totalDue1 = Money(BigDecimal("43.40"), "INR")
        val amountPaid1 = Money(BigDecimal("50.00"), "INR")

        val roundedResult1 = ChangeCalculator.calculate(
            amountPaid = amountPaid1,
            totalDue = totalDue1,
            roundToNearestWhole = true
        )
        assertFalse(roundedResult1.isUnderpaid)
        assertEquals(Money(BigDecimal("7.00"), "INR"), roundedResult1.changeDue)
        val counts1 = roundedResult1.denominationBreakdown.associate { it.label to it.count }
        assertEquals(1, counts1["₹5 Coin / Note"])
        assertEquals(1, counts1["₹2 Coin"])
        assertEquals(null, counts1["50p Coin"])

        // Without rounding (standard display):
        val unroundedResult1 = ChangeCalculator.calculate(
            amountPaid = amountPaid1,
            totalDue = totalDue1,
            roundToNearestWhole = false
        )
        assertEquals(Money(BigDecimal("6.60"), "INR"), unroundedResult1.changeDue)
        val countsUnrounded = unroundedResult1.denominationBreakdown.associate { it.label to it.count }
        assertEquals(1, countsUnrounded["₹5 Coin / Note"])
        assertEquals(1, countsUnrounded["₹1 Coin"])
        assertEquals(1, countsUnrounded["50p Coin"])

        // Hand-calculated Test Case 2 (rounds down to ₹6.00):
        // Total: ₹43.60, Paid: ₹50.00
        // Raw Difference: 50.00 - 43.60 = 6.40
        // With roundToNearestWhole = true: 6.40 -> round HALF_UP to 0 decimals = 6.00
        // Expected Breakdown:
        // - ₹5 Coin / Note: 1 (remaining ₹1.00)
        // - ₹1 Coin: 1 (remaining ₹0.00)
        val totalDue2 = Money(BigDecimal("43.60"), "INR")
        val amountPaid2 = Money(BigDecimal("50.00"), "INR")

        val roundedResult2 = ChangeCalculator.calculate(
            amountPaid = amountPaid2,
            totalDue = totalDue2,
            roundToNearestWhole = true
        )
        assertFalse(roundedResult2.isUnderpaid)
        assertEquals(Money(BigDecimal("6.00"), "INR"), roundedResult2.changeDue)
        val counts2 = roundedResult2.denominationBreakdown.associate { it.label to it.count }
        assertEquals(1, counts2["₹5 Coin / Note"])
        assertEquals(1, counts2["₹1 Coin"])
        assertEquals(null, counts2["50p Coin"])
    }

    @Test
    fun testUSDChangeBreakdownForTwoSixtyFive() {
        // QA Step 16: Verification of exact engine denomination breakdown for $2.65 change.
        // Hand calculation for $2.65 (265 minor units) using USD currency configuration:
        // - $1 Bill / Coin (100¢): 265 / 100 = 2 -> 200¢, remainder 65¢
        // - 25¢ Quarter     (25¢):  65 / 25  = 2 ->  50¢, remainder 15¢
        // - 10¢ Dime        (10¢):  15 / 10  = 1 ->  10¢, remainder  5¢
        // - 5¢ Nickel        (5¢):   5 / 5   = 1 ->   5¢, remainder  0¢
        // - 1¢ Penny         (1¢):   0 / 1   = 0 -> omitted
        // Total verified sum: 2x$1.00 + 2x$0.25 + 1x$0.10 + 1x$0.05 = $2.00 + $0.50 + $0.10 + $0.05 = $2.65
        val totalDue = Money(BigDecimal("17.35"), "USD")
        val amountPaid = Money(BigDecimal("20.00"), "USD")

        val result = ChangeCalculator.calculate(amountPaid, totalDue)

        assertFalse(result.isUnderpaid)
        assertEquals(Money(BigDecimal("2.65"), "USD"), result.changeDue)

        val counts = result.denominationBreakdown.associate { it.label to it.count }
        assertEquals(2, counts["$1 Bill / Coin"])
        assertEquals(2, counts["25¢ Quarter"])
        assertEquals(1, counts["10¢ Dime"])
        assertEquals(1, counts["5¢ Nickel"])
        assertEquals(null, counts["1¢ Penny"])

        val sumBreakdown = result.denominationBreakdown.fold(Money.zero("USD")) { acc, item ->
            acc + (item.denomination * BigDecimal.valueOf(item.count.toLong()))
        }.roundToDisplay()
        assertEquals(Money(BigDecimal("2.65"), "USD"), sumBreakdown)
    }
}
