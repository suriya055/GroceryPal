package com.grocerypal.util

import com.grocerypal.core.engine.model.ListCalculationSummary
import com.grocerypal.domain.model.ListItem

object ShareTextFormatter {

    fun formatListShareText(
        listName: String,
        currencyCode: String,
        items: List<ListItem>,
        summary: ListCalculationSummary?
    ): String {
        val sb = StringBuilder()
        sb.append("🛒 $listName\n")
        sb.append("-------------------------------------\n")
        val grouped = items.groupBy { it.categoryName.ifBlank { "General" } }
        grouped.forEach { (category, categoryItems) ->
            sb.append("\n[$category]\n")
            categoryItems.forEach { item ->
                val mark = if (item.isChecked) "☑" else "☐"
                val price = item.pricePerUnit?.let { " @ ${it.format()}/${item.pricingUnit.symbol}" } ?: ""
                sb.append("$mark ${item.name}: ${item.quantity.stripTrailingZeros().toPlainString()} ${item.quantityUnit.symbol}$price\n")
            }
        }
        if (summary != null) {
            sb.append("\n-------------------------------------\n")
            sb.append("Subtotal: ${summary.subtotal.format()}\n")
            if (summary.totalDiscounts.toMinorUnits() > 0) {
                sb.append("Discounts: -${summary.totalDiscounts.format()}\n")
            }
            sb.append("Tax: ${summary.taxTotal.format()}\n")
            sb.append("Grand Total: ${summary.grandTotal.format()}\n")
            if (summary.priceMissingCount > 0) {
                sb.append("(${summary.priceMissingCount} item(s) unpriced)\n")
            }
        }
        return sb.toString()
    }
}
