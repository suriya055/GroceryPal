package com.grocerypal.domain.model

import com.grocerypal.core.engine.calculator.ExpiryCalculator
import com.grocerypal.core.engine.calculator.ExpiryStatus
import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal

data class PantryItem(
    val id: String,
    val name: String,
    val quantity: BigDecimal,
    val quantityUnit: UnitOfMeasure,
    val categoryId: String,
    val categoryName: String,
    val expiryDateEpochMs: Long?,
    val lowStockThreshold: BigDecimal?,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isLowStock: Boolean
        get() = lowStockThreshold != null && quantity <= lowStockThreshold

    fun calculateExpiryStatus(
        currentEpochMs: Long = System.currentTimeMillis(),
        warningDaysThreshold: Int = 3
    ): ExpiryStatus {
        return ExpiryCalculator.calculate(
            expiryEpochMs = expiryDateEpochMs,
            currentEpochMs = currentEpochMs,
            warningDaysThreshold = warningDaysThreshold
        )
    }
}
