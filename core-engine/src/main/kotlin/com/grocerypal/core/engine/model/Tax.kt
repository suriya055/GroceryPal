package com.grocerypal.core.engine.model

import java.math.BigDecimal

/**
 * Strategy for rounding sales tax across an order or shopping list:
 *
 * 1. [PER_LINE]:
 *    Tax is computed and rounded for each individual line item using [RoundingMode.HALF_UP] to 2 decimal places.
 *    The list tax total is the sum of these rounded line tax amounts.
 *    Standard in itemized grocery supermarket cash registers where each printed receipt line shows a discrete cent amount.
 *
 * 2. [ON_TOTAL]:
 *    Tax for each line item is calculated at full intermediate precision without premature rounding,
 *    accumulated, and rounded once at the list level using [RoundingMode.HALF_UP].
 *    Standard in commercial wholesale invoices and ecommerce carts.
 *
 * Mathematical Variance Demonstration:
 * Consider 3 items, each priced at $1.05, with an 8% sales tax rate:
 * - Each item's exact unrounded tax = $1.05 * 0.08 = $0.084.
 * - Under [PER_LINE]: Each line tax rounds to $0.08. List tax total = 3 * $0.08 = $0.24.
 * - Under [ON_TOTAL]: Unrounded sum = 3 * $0.084 = $0.252. List tax total rounds to $0.25.
 * A documented 1-cent variance arises deterministically from the timing of rounding.
 */
enum class TaxRoundingStrategy {
    PER_LINE,
    ON_TOTAL
}

/**
 * Tax calculation mode configured at list or store level.
 */
enum class TaxMode {
    /**
     * Prices entered by the user do not include sales tax.
     * Tax is calculated on the net amount and added to the grand total.
     */
    TAX_EXCLUSIVE,

    /**
     * Prices entered by the user already include tax (e.g., VAT / GST).
     * Tax is backed out from the price for reporting, but not added again to the grand total.
     */
    TAX_INCLUSIVE
}

/**
 * Tax configuration for a shopping list or store.
 */
data class TaxSetting(
    val mode: TaxMode = TaxMode.TAX_EXCLUSIVE,
    val defaultRatePercent: BigDecimal = BigDecimal.ZERO,
    val roundingStrategy: TaxRoundingStrategy = TaxRoundingStrategy.PER_LINE
) {
    init {
        require(defaultRatePercent >= BigDecimal.ZERO) {
            "Tax rate cannot be negative, got: $defaultRatePercent"
        }
    }
}
