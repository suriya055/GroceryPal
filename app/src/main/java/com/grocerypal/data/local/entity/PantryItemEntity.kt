package com.grocerypal.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pantry_items",
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["expiryDateEpochMs"])
    ]
)
data class PantryItemEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val quantity: String,
    val quantityUnit: String,
    val categoryId: String,
    val categoryName: String,
    val expiryDateEpochMs: Long? = null,
    val lowStockThreshold: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
