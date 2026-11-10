package com.grocerypal.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "list_items",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["listId"]),
        Index(value = ["categoryId"])
    ]
)
data class ListItemEntity(
    @PrimaryKey
    val id: String,
    val listId: String,
    val name: String,
    val quantity: String,
    val quantityUnit: String,
    val pricePerUnitMinorUnits: Long?, // Nullable for missing price
    val pricingUnit: String,
    val categoryId: String,
    val categoryName: String,
    val notes: String = "",
    val isChecked: Boolean = false,
    val discountType: String = "NONE",
    val discountValue: String = "",
    val taxRateOverride: String? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
