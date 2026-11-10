package com.grocerypal.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "shopping_trips",
    indices = [
        Index(value = ["tripDateEpochMs"]),
        Index(value = ["originalListId"])
    ]
)
data class ShoppingTripEntity(
    @PrimaryKey
    val id: String,
    val originalListId: String?,
    val listName: String,
    val storeName: String?,
    val tripDateEpochMs: Long,
    val subtotalMinorUnits: Long,
    val discountMinorUnits: Long,
    val taxMinorUnits: Long,
    val grandTotalMinorUnits: Long,
    val currencyCode: String,
    val itemCount: Int,
    val priceMissingCount: Int,
    val createdAt: Long = System.currentTimeMillis()
)
