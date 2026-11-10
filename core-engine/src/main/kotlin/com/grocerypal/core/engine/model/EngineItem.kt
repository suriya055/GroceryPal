package com.grocerypal.core.engine.model

import java.math.BigDecimal

/**
 * Pure domain input representation of a grocery item for the calculation engine.
 */
data class EngineItem(
    val id: String,
    val name: String,
    val quantity: BigDecimal,
    val quantityUnit: UnitOfMeasure = UnitOfMeasure.PIECE,
    val pricePerUnit: Money? = null,
    val pricingUnit: UnitOfMeasure = quantityUnit,
    val discount: DiscountRule = DiscountRule.None,
    val taxRateOverride: BigDecimal? = null,
    val isChecked: Boolean = false,
    val category: String = "General"
) {
    init {
        require(quantity > BigDecimal.ZERO) {
            "Item quantity must be strictly greater than 0, got: $quantity"
        }
        taxRateOverride?.let {
            require(it >= BigDecimal.ZERO) {
                "Tax rate override cannot be negative, got: $it"
            }
        }
    }
}
