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
    /**
     * Optional user notes for this item.
     * Note on Barcode Storage: Scanned product barcodes are stored here as "Barcode: <code>".
     * Storing in notes avoids schema mutation, but has known limits:
     * 1. Substring collision risk with short note text in LIKE queries.
     * 2. Full table scan (unindexed column).
     * 3. Fragile if user manually clears the notes field.
     */
    val notes: String = "",
    val isChecked: Boolean = false,
    val discountType: String = "NONE",
    val discountValue: String = "",
    val taxRateOverride: String? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
