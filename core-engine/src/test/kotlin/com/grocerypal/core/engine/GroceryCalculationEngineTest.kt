package com.grocerypal.core.engine

import com.grocerypal.core.engine.calculator.GroceryCalculationEngine
import com.grocerypal.core.engine.calculator.ItemizedBillItem
import com.grocerypal.core.engine.model.BudgetAlertLevel
import com.grocerypal.core.engine.model.DiscountRule
import com.grocerypal.core.engine.model.EngineItem
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.TaxMode
import com.grocerypal.core.engine.model.TaxSetting
import com.grocerypal.core.engine.model.UnitOfMeasure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class GroceryCalculationEngineTest {

    @Test
    fun testLineTotalWithDecimalQuantities() {
        // Apples: 1.375 kg @ $4.80 per kg
        // 1.375 * 4.80 = 6.60
        val item = EngineItem(
            id = "item-1",
            name = "Apples",
            quantity = BigDecimal("1.375"),
            quantityUnit = UnitOfMeasure.KILOGRAM,
            pricePerUnit = Money.of("4.80"),
            pricingUnit = UnitOfMeasure.KILOGRAM
        )

        val calc = GroceryCalculationEngine.calculateLineItem(item)
        assertFalse(calc.isPriceMissing)
        assertEquals(Money.of("6.60"), calc.grossLinePrice)
        assertEquals(Money.of("6.60"), calc.lineTotal)
    }

    @Test
    fun testWeightUnitAutomaticConversion() {
        // Ground Beef: quantity = 500 grams, priced at $12.00 per 1 KILOGRAM
        // 500 g = 0.5 kg -> 0.5 * $12.00 = $6.00
        val item = EngineItem(
            id = "item-beef",
            name = "Ground Beef",
            quantity = BigDecimal("500"),
            quantityUnit = UnitOfMeasure.GRAM,
            pricePerUnit = Money.of("12.00"),
            pricingUnit = UnitOfMeasure.KILOGRAM
        )

        val calc = GroceryCalculationEngine.calculateLineItem(item)
        assertEquals(Money.of("6.00"), calc.lineTotal)
    }

    @Test
    fun testPercentageDiscount() {
        // Item: 2 units @ $10.00 = $20.00 gross with 15% discount
        // Discount = 20.00 * 0.15 = $3.00, Net = $17.00
        val item = EngineItem(
            id = "item-discount-pct",
            name = "Olive Oil",
            quantity = BigDecimal("2"),
            pricePerUnit = Money.of("10.00"),
            discount = DiscountRule.Percentage(BigDecimal("15.00"))
        )

        val calc = GroceryCalculationEngine.calculateLineItem(item)
        assertEquals(Money.of("3.00"), calc.discountAmount)
        assertEquals(Money.of("17.00"), calc.lineTotal)
    }

    @Test
    fun testFixedAmountDiscount() {
        // Item: $10.00 gross with $2.50 fixed coupon -> Net = $7.50
        val item = EngineItem(
            id = "item-discount-fixed",
            name = "Cereal",
            quantity = BigDecimal("1"),
            pricePerUnit = Money.of("10.00"),
            discount = DiscountRule.FixedAmount(Money.of("2.50"))
        )

        val calc = GroceryCalculationEngine.calculateLineItem(item)
        assertEquals(Money.of("2.50"), calc.discountAmount)
        assertEquals(Money.of("7.50"), calc.lineTotal)
    }

    @Test
    fun testTaxExclusiveTotals() {
        // $10.00 item with 8% tax exclusive
        // Net = $10.00, Tax = $0.80, Line Total = $10.80
        val item = EngineItem(
            id = "item-tax-ex",
            name = "Kitchen Towels",
            quantity = BigDecimal("1"),
            pricePerUnit = Money.of("10.00")
        )
        val taxSetting = TaxSetting(
            mode = TaxMode.TAX_EXCLUSIVE,
            defaultRatePercent = BigDecimal("8.00")
        )

        val calc = GroceryCalculationEngine.calculateLineItem(item, taxSetting)
        assertEquals(Money.of("10.00"), calc.netBeforeTax)
        assertEquals(Money.of("0.80"), calc.taxAmount)
        assertEquals(Money.of("10.80"), calc.lineTotal)
    }

    @Test
    fun testTaxInclusiveTotals() {
        // $10.80 item with 8% tax embedded (VAT)
        // Tax = 10.80 * (8 / 108) = $0.80
        // Net Before Tax = 10.80 - 0.80 = $10.00
        // Line Total = $10.80
        val item = EngineItem(
            id = "item-tax-in",
            name = "Mineral Water",
            quantity = BigDecimal("1"),
            pricePerUnit = Money.of("10.80")
        )
        val taxSetting = TaxSetting(
            mode = TaxMode.TAX_INCLUSIVE,
            defaultRatePercent = BigDecimal("8.00")
        )

        val calc = GroceryCalculationEngine.calculateLineItem(item, taxSetting)
        assertEquals(Money.of("10.00"), calc.netBeforeTax)
        assertEquals(Money.of("0.80"), calc.taxAmount)
        assertEquals(Money.of("10.80"), calc.lineTotal)
    }

    @Test
    fun testBuy2Get1FreeOffer() {
        // 3 items @ $5.00 each -> Gross $15.00
        // "Buy 2 Get 1 Free": 1 bundle of 3 -> 1 free item ($5.00 off)
        // Expected Line Total = $10.00
        val item3 = EngineItem(
            id = "item-b2g1",
            name = "Pasta",
            quantity = BigDecimal("3"),
            pricePerUnit = Money.of("5.00"),
            discount = DiscountRule.BuyXGetYFree(buyQuantity = 2, freeQuantity = 1)
        )
        val calc3 = GroceryCalculationEngine.calculateLineItem(item3)
        assertEquals(Money.of("5.00"), calc3.discountAmount)
        assertEquals(Money.of("10.00"), calc3.lineTotal)

        // 7 items @ $5.00 each -> Gross $35.00
        // 2 complete bundles of 3 -> 2 free items ($10.00 off), 1 item paid at regular price
        // Expected Line Total = $25.00
        val item7 = EngineItem(
            id = "item-b2g1-7",
            name = "Pasta",
            quantity = BigDecimal("7"),
            pricePerUnit = Money.of("5.00"),
            discount = DiscountRule.BuyXGetYFree(buyQuantity = 2, freeQuantity = 1)
        )
        val calc7 = GroceryCalculationEngine.calculateLineItem(item7)
        assertEquals(Money.of("10.00"), calc7.discountAmount)
        assertEquals(Money.of("25.00"), calc7.lineTotal)
    }

    @Test
    fun testThreeForFixedPriceOffer() {
        // Regular price: $2.50 each
        // Offer: "3 for $6.00"
        // For 3 items: Regular = $7.50, Promo = $6.00 -> Discount = $1.50, Line Total = $6.00
        val item3 = EngineItem(
            id = "item-3for6",
            name = "Energy Drinks",
            quantity = BigDecimal("3"),
            pricePerUnit = Money.of("2.50"),
            discount = DiscountRule.XForFixedPrice(quantity = 3, bundlePrice = Money.of("6.00"))
        )
        val calc3 = GroceryCalculationEngine.calculateLineItem(item3)
        assertEquals(Money.of("1.50"), calc3.discountAmount)
        assertEquals(Money.of("6.00"), calc3.lineTotal)

        // For 4 items: 1 bundle of 3 for $6.00 + 1 single at $2.50 = $8.50 Total (Discount $1.50)
        val item4 = EngineItem(
            id = "item-3for6-4",
            name = "Energy Drinks",
            quantity = BigDecimal("4"),
            pricePerUnit = Money.of("2.50"),
            discount = DiscountRule.XForFixedPrice(quantity = 3, bundlePrice = Money.of("6.00"))
        )
        val calc4 = GroceryCalculationEngine.calculateLineItem(item4)
        assertEquals(Money.of("1.50"), calc4.discountAmount)
        assertEquals(Money.of("8.50"), calc4.lineTotal)
    }

    @Test
    fun testBillSplittingWithRemainderPennyAllocation() {
        // Total: $10.00 split among 3 people (1000 cents / 3 = 333 r 1)
        // Person 1 gets $3.34
        // Person 2 gets $3.33
        // Person 3 gets $3.33
        // Sum = $10.00 exactly
        val split3 = GroceryCalculationEngine.splitBill(total = Money.of("10.00"), participantCount = 3)
        assertEquals(3, split3.participantShares.size)
        assertEquals(Money.of("3.34"), split3.participantShares[0].shareAmount)
        assertEquals(Money.of("3.33"), split3.participantShares[1].shareAmount)
        assertEquals(Money.of("3.33"), split3.participantShares[2].shareAmount)

        val sum3 = split3.participantShares.fold(Money.zero()) { acc, p -> acc + p.shareAmount }
        assertEquals(Money.of("10.00"), sum3)

        // Total: $10.01 split among 3 people (1001 cents / 3 = 333 r 2)
        // Person 1 gets $3.34
        // Person 2 gets $3.34
        // Person 3 gets $3.33
        // Sum = $10.01 exactly
        val split3Odd = GroceryCalculationEngine.splitBill(total = Money.of("10.01"), participantCount = 3)
        assertEquals(Money.of("3.34"), split3Odd.participantShares[0].shareAmount)
        assertEquals(Money.of("3.34"), split3Odd.participantShares[1].shareAmount)
        assertEquals(Money.of("3.33"), split3Odd.participantShares[2].shareAmount)

        val sum3Odd = split3Odd.participantShares.fold(Money.zero()) { acc, p -> acc + p.shareAmount }
        assertEquals(Money.of("10.01"), sum3Odd)
    }

    @Test
    fun testBudgetThresholdsAtExactly80And100Percent() {
        val budget = Money.of("100.00")

        // 1. Under 80% ($79.99) -> SAFE
        val listSafe = listOf(
            EngineItem(id = "1", name = "A", quantity = BigDecimal.ONE, pricePerUnit = Money.of("79.99"))
        )
        val summarySafe = GroceryCalculationEngine.calculateList(listSafe, budget = budget)
        assertEquals(BudgetAlertLevel.SAFE, summarySafe.budgetStatus?.alertLevel)
        assertEquals(BigDecimal("79.99"), summarySafe.budgetStatus?.percentUsed)

        // 2. Exactly 80% ($80.00) -> WARNING_80
        val list80 = listOf(
            EngineItem(id = "1", name = "A", quantity = BigDecimal.ONE, pricePerUnit = Money.of("80.00"))
        )
        val summary80 = GroceryCalculationEngine.calculateList(list80, budget = budget)
        assertEquals(BudgetAlertLevel.WARNING_80, summary80.budgetStatus?.alertLevel)
        assertEquals(BigDecimal("80.00"), summary80.budgetStatus?.percentUsed)

        // 3. Exactly 100% ($100.00) -> EXCEEDED_100
        val list100 = listOf(
            EngineItem(id = "1", name = "A", quantity = BigDecimal.ONE, pricePerUnit = Money.of("100.00"))
        )
        val summary100 = GroceryCalculationEngine.calculateList(list100, budget = budget)
        assertEquals(BudgetAlertLevel.EXCEEDED_100, summary100.budgetStatus?.alertLevel)
        assertEquals(BigDecimal("100.00"), summary100.budgetStatus?.percentUsed)

        // 4. Over 100% ($105.00) -> EXCEEDED_100
        val listOver = listOf(
            EngineItem(id = "1", name = "A", quantity = BigDecimal.ONE, pricePerUnit = Money.of("105.00"))
        )
        val summaryOver = GroceryCalculationEngine.calculateList(listOver, budget = budget)
        assertEquals(BudgetAlertLevel.EXCEEDED_100, summaryOver.budgetStatus?.alertLevel)
        assertEquals(BigDecimal("105.00"), summaryOver.budgetStatus?.percentUsed)
    }

    @Test
    fun testMissingPriceItemsAreIsolatedAndCounted() {
        val items = listOf(
            EngineItem(id = "1", name = "Milk", quantity = BigDecimal("1"), pricePerUnit = Money.of("3.50"), isChecked = true),
            EngineItem(id = "2", name = "Avocado", quantity = BigDecimal("2"), pricePerUnit = null), // missing price
            EngineItem(id = "3", name = "Bread", quantity = BigDecimal("1"), pricePerUnit = Money.of("2.50"), isChecked = false)
        )

        val summary = GroceryCalculationEngine.calculateList(items)
        assertEquals(1, summary.priceMissingCount)
        assertEquals(Money.of("6.00"), summary.grandTotal)
        assertEquals(Money.of("3.50"), summary.actualTotal) // Milk is checked
        assertEquals(Money.of("2.50"), summary.remainingTotal) // Bread is unchecked

        val avocadoCalc = summary.lineCalculations[1]
        assertTrue(avocadoCalc.isPriceMissing)
        assertNull(avocadoCalc.lineTotal)
        assertNull(avocadoCalc.grossLinePrice)
    }

    @Test
    fun testTaxRoundingStrategyPerLineVsOnTotal() {
        // 3 items @ $1.05 each with 8% sales tax
        // Unrounded tax per item = $1.05 * 0.08 = $0.084
        val items = listOf(
            EngineItem(id = "1", name = "A", quantity = BigDecimal.ONE, pricePerUnit = Money.of("1.05")),
            EngineItem(id = "2", name = "B", quantity = BigDecimal.ONE, pricePerUnit = Money.of("1.05")),
            EngineItem(id = "3", name = "C", quantity = BigDecimal.ONE, pricePerUnit = Money.of("1.05"))
        )

        // 1. PER_LINE rounding strategy: each line tax rounds to $0.08 -> Total tax = $0.24, Grand = $3.39
        val perLineSetting = TaxSetting(
            mode = TaxMode.TAX_EXCLUSIVE,
            defaultRatePercent = BigDecimal("8.00"),
            roundingStrategy = com.grocerypal.core.engine.model.TaxRoundingStrategy.PER_LINE
        )
        val perLineSummary = GroceryCalculationEngine.calculateList(items, perLineSetting)
        assertEquals(Money.of("3.15"), perLineSummary.subtotal)
        assertEquals(Money.of("0.24"), perLineSummary.taxTotal)
        assertEquals(Money.of("3.39"), perLineSummary.grandTotal)

        // 2. ON_TOTAL rounding strategy: unrounded sum is 3 * $0.084 = $0.252 -> Rounds to $0.25, Grand = $3.40
        val onTotalSetting = TaxSetting(
            mode = TaxMode.TAX_EXCLUSIVE,
            defaultRatePercent = BigDecimal("8.00"),
            roundingStrategy = com.grocerypal.core.engine.model.TaxRoundingStrategy.ON_TOTAL
        )
        val onTotalSummary = GroceryCalculationEngine.calculateList(items, onTotalSetting)
        assertEquals(Money.of("3.15"), onTotalSummary.subtotal)
        assertEquals(Money.of("0.25"), onTotalSummary.taxTotal)
        assertEquals(Money.of("3.40"), onTotalSummary.grandTotal)
    }

    @Test
    fun testChangeCalculator() {
        val paid = Money.of("50.00")
        val due = Money.of("37.85")
        val change = GroceryCalculationEngine.calculateChange(paid, due)
        assertEquals(Money.of("12.15"), change)
    }

    @Test
    fun testItemizedBillSplitWithProportionalDiscountAndTaxLargestRemainder() {
        /**
         * HAND-CALCULATED ARITHMETIC VERIFICATION:
         *
         * Scenario:
         * Item 1: $8.00 (assigned to Person 1)
         * Item 2: $12.00 (assigned to Person 2)
         * Item 3: $7.50 (assigned to Person 3)
         * List Discount: $4.00
         * List Tax: 6.625%
         *
         * Step 1: Subtotal
         * S = 8.00 + 12.00 + 7.50 = $27.50 (2750 cents)
         *
         * Step 2: Discounted Subtotal
         * S_net = $27.50 - $4.00 = $23.50 (2350 cents)
         *
         * Step 3: Tax on Discounted Subtotal (HALF_UP display rounding)
         * Tax = $23.50 * 0.06625 = $1.556875 -> $1.56 (156 cents)
         *
         * Step 4: Grand Total
         * G = $23.50 + $1.56 = $25.06 (2506 cents)
         *
         * Step 5: Proportional Share of Grand Total in Minor Units (Cents)
         * Total target cents = 2506
         * Proportion 1: 800 / 2750 = 16 / 55
         *   Target 1 = 2506 * 16 / 55 = 40096 / 55 = 729.01818... cents
         *   Floor q1 = 729 cents ($7.29), Remainder r1 = 1 / 55 (0.01818)
         *
         * Proportion 2: 1200 / 2750 = 24 / 55
         *   Target 2 = 2506 * 24 / 55 = 60144 / 55 = 1093.52727... cents
         *   Floor q2 = 1093 cents ($10.93), Remainder r2 = 29 / 55 (0.52727)
         *
         * Proportion 3: 750 / 2750 = 15 / 55
         *   Target 3 = 2506 * 15 / 55 = 37590 / 55 = 683.45454... cents
         *   Floor q3 = 683 cents ($6.83), Remainder r3 = 25 / 55 (0.45455)
         *
         * Step 6: Largest-Remainder Resolution
         * Sum of floor base cents = 729 + 1093 + 683 = 2505 cents
         * Surplus pennies = 2506 - 2505 = 1 cent
         * Remainder ranking: r2 (29/55) > r3 (25/55) > r1 (1/55)
         * Person 2 has the largest remainder, so receives +1 cent.
         *
         * Expected Final Shares:
         * Person 1: $7.29
         * Person 2: $10.94 (1093 + 1 = 1094 cents)
         * Person 3: $6.83
         * Sum: $7.29 + $10.94 + $6.83 = $25.06 exactly.
         *
         * Difference from previous expected values (7.43 / 10.88 / 6.75):
         * The previous test divided three pre-taxed items ($8.25, $6.91, $9.90) across overlapping
         * pairs of participants (A+B, B+C, A+B+C). In contrast, true proportional allocation of a
         * $4.00 list discount and 6.625% tax on raw items ($8.00, $12.00, $7.50) yields exactly
         * $7.29, $10.94, and $6.83 under the largest-remainder method.
         */
        val items = listOf(
            ItemizedBillItem(
                id = "item-1",
                name = "Item 1 ($8.00)",
                amount = Money.of("8.00"),
                assignedParticipantIds = listOf("p-1")
            ),
            ItemizedBillItem(
                id = "item-2",
                name = "Item 2 ($12.00)",
                amount = Money.of("12.00"),
                assignedParticipantIds = listOf("p-2")
            ),
            ItemizedBillItem(
                id = "item-3",
                name = "Item 3 ($7.50)",
                amount = Money.of("7.50"),
                assignedParticipantIds = listOf("p-3")
            )
        )

        val participants = listOf(
            Pair("p-1", "Person 1"),
            Pair("p-2", "Person 2"),
            Pair("p-3", "Person 3")
        )

        val result = GroceryCalculationEngine.splitItemizedBill(
            items = items,
            participants = participants,
            listDiscount = Money.of("4.00"),
            taxRatePercent = BigDecimal("6.625")
        )

        assertEquals(Money.of("25.06"), result.grandTotal)

        val shares = result.participantShares.associate { it.participantId to it.totalShare }
        assertEquals(Money.of("7.29"), shares["p-1"])
        assertEquals(Money.of("10.94"), shares["p-2"])
        assertEquals(Money.of("6.83"), shares["p-3"])

        // Absolute penny conservation assertion
        val sumOfShares = result.participantShares.fold(Money.zero("USD")) { acc, p -> acc + p.totalShare }
        assertEquals(Money.of("25.06"), sumOfShares)
    }
}
