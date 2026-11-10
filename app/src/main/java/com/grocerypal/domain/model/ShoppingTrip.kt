package com.grocerypal.domain.model

import com.grocerypal.core.engine.model.Money

data class ShoppingTrip(
    val id: String,
    val originalListId: String?,
    val listName: String,
    val storeName: String?,
    val tripDateEpochMs: Long,
    val subtotal: Money,
    val discount: Money,
    val tax: Money,
    val grandTotal: Money,
    val itemCount: Int,
    val priceMissingCount: Int,
    val items: List<TripItem> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class TripItem(
    val id: String,
    val tripId: String,
    val itemId: String,
    val name: String,
    val quantity: String,
    val quantityUnit: String,
    val pricePerUnit: Money?,
    val pricingUnit: String,
    val lineTotal: Money?,
    val categoryId: String,
    val categoryName: String
)

data class MonthlySpend(
    val month: String, // e.g. "2026-11"
    val total: Money
)

data class CategorySpend(
    val categoryId: String,
    val categoryName: String,
    val total: Money,
    val unpricedItemCount: Int
)

data class ItemPriceHistoryPoint(
    val tripDateEpochMs: Long,
    val storeName: String?,
    val pricePerUnit: Money,
    val pricingUnit: String
)
