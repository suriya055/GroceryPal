package com.grocerypal.util

import com.grocerypal.core.engine.model.BudgetAlertLevel
import com.grocerypal.core.engine.model.BudgetStatus
import com.grocerypal.core.engine.model.ListCalculationSummary
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.ListItem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ShareTextFormatterTest {

    @Test
    fun testExactTextOutputForSmallListWithPrices() {
        val item1 = ListItem(
            id = "item-1",
            listId = "list-1",
            name = "Apples",
            quantity = BigDecimal("2"),
            quantityUnit = UnitOfMeasure.KILOGRAM,
            pricePerUnit = Money.of("3.50", "USD"),
            pricingUnit = UnitOfMeasure.KILOGRAM,
            categoryId = "cat_produce",
            categoryName = "Produce",
            isChecked = true
        )
        val item2 = ListItem(
            id = "item-2",
            listId = "list-1",
            name = "Sourdough Bread",
            quantity = BigDecimal("1"),
            quantityUnit = UnitOfMeasure.PIECE,
            pricePerUnit = Money.of("4.00", "USD"),
            pricingUnit = UnitOfMeasure.PIECE,
            categoryId = "cat_bakery",
            categoryName = "Bakery",
            isChecked = false
        )

        val summary = ListCalculationSummary(
            subtotal = Money.of("11.00", "USD"),
            totalDiscounts = Money.zero("USD"),
            taxTotal = Money.of("0.55", "USD"),
            grandTotal = Money.of("11.55", "USD"),
            estimatedTotal = Money.of("11.55", "USD"),
            actualTotal = Money.of("7.35", "USD"),
            remainingTotal = Money.of("4.20", "USD"),
            priceMissingCount = 0,
            lineCalculations = emptyList(),
            categoryShares = emptyMap(),
            budgetStatus = null
        )

        val shareText = ShareTextFormatter.formatListShareText(
            listName = "Quick Market",
            currencyCode = "USD",
            items = listOf(item1, item2),
            summary = summary
        )

        val expected = """
            🛒 Quick Market
            -------------------------------------

            [Produce]
            ☑ Apples: 2 kg @ $3.50/kg

            [Bakery]
            ☐ Sourdough Bread: 1 pc @ $4.00/pc

            -------------------------------------
            Subtotal: $11.00
            Tax: $0.55
            Grand Total: $11.55

        """.trimIndent()

        assertEquals(expected, shareText)
    }
}
