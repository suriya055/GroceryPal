package com.grocerypal.domain.model

import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.TaxMode
import com.grocerypal.core.engine.model.TaxSetting
import java.math.BigDecimal

data class ShoppingList(
    val id: String,
    val name: String,
    val colorHex: String = "#2E7D32",
    val isArchived: Boolean = false,
    val taxSetting: TaxSetting = TaxSetting(TaxMode.TAX_EXCLUSIVE, BigDecimal.ZERO),
    val budget: Money? = null,
    val currencyCode: String = Money.DEFAULT_CURRENCY_CODE,
    val itemCount: Int = 0,
    val checkedItemCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
