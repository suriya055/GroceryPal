package com.grocerypal.domain.model

import com.grocerypal.core.engine.model.DiscountRule
import com.grocerypal.core.engine.model.EngineItem
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal

data class ListItem(
    val id: String,
    val listId: String,
    val name: String,
    val quantity: BigDecimal,
    val quantityUnit: UnitOfMeasure,
    val pricePerUnit: Money? = null,
    val pricingUnit: UnitOfMeasure = quantityUnit,
    val categoryId: String = "general",
    val categoryName: String = "General",
    val notes: String = "",
    val isChecked: Boolean = false,
    val discount: DiscountRule = DiscountRule.None,
    val taxRateOverride: BigDecimal? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toEngineItem(): EngineItem = EngineItem(
        id = id,
        name = name,
        quantity = quantity,
        quantityUnit = quantityUnit,
        pricePerUnit = pricePerUnit,
        pricingUnit = pricingUnit,
        discount = discount,
        taxRateOverride = taxRateOverride,
        isChecked = isChecked,
        category = categoryName
    )
}
