package com.grocerypal.core.engine.model

import java.math.BigDecimal

/**
 * Supported discount and promotional offer rules.
 */
sealed class DiscountRule {
    /**
     * No discount applied.
     */
    data object None : DiscountRule()

    /**
     * Percentage off the line total (e.g., 10% off -> percentage = 10.00).
     */
    data class Percentage(val percentage: BigDecimal) : DiscountRule() {
        init {
            require(percentage >= BigDecimal.ZERO && percentage <= BigDecimal("100")) {
                "Percentage discount must be between 0 and 100, got: $percentage"
            }
        }
    }

    /**
     * Fixed monetary amount off the line total (e.g., $1.50 off).
     */
    data class FixedAmount(val amount: Money) : DiscountRule() {
        init {
            require(amount.amount >= BigDecimal.ZERO) {
                "Fixed discount amount cannot be negative, got: ${amount.amount}"
            }
        }
    }

    /**
     * "Buy X Get Y Free" promotional offer.
     * For example, "Buy 2 Get 1 Free":
     * For every group of (buyQuantity + freeQuantity), freeQuantity items are free.
     */
    data class BuyXGetYFree(val buyQuantity: Int, val freeQuantity: Int) : DiscountRule() {
        init {
            require(buyQuantity > 0) { "Buy quantity must be > 0" }
            require(freeQuantity > 0) { "Free quantity must be > 0" }
        }
    }

    /**
     * Multi-buy bundle: "X for a fixed bundle price".
     * E.g., "3 for $5.00" when the normal unit price is $2.00 each.
     */
    data class XForFixedPrice(val quantity: Int, val bundlePrice: Money) : DiscountRule() {
        init {
            require(quantity > 1) { "Multi-buy bundle quantity must be > 1" }
            require(bundlePrice.amount >= BigDecimal.ZERO) { "Bundle price cannot be negative" }
        }
    }
}
