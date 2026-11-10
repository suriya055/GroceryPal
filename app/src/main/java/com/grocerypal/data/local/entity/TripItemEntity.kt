package com.grocerypal.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "trip_items",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingTripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tripId"]),
        Index(value = ["categoryId"]),
        Index(value = ["name"])
    ]
)
data class TripItemEntity(
    @PrimaryKey
    val id: String,
    val tripId: String,
    val itemId: String,
    val name: String,
    val quantity: String,
    val quantityUnit: String,
    val pricePerUnitMinorUnits: Long?,
    val pricingUnit: String,
    val lineTotalMinorUnits: Long?,
    val categoryId: String,
    val categoryName: String
)
