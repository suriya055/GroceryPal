package com.grocerypal.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val colorHex: String,
    val isArchived: Boolean = false,
    val taxMode: String = "TAX_EXCLUSIVE",
    val taxRatePercent: String = "0.00",
    val budgetMinorUnits: Long? = null,
    val currencyCode: String = "USD",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
