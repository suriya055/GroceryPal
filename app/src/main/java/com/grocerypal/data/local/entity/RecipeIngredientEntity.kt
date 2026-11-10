package com.grocerypal.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recipe_ingredients",
    indices = [Index(value = ["recipe_id"])]
)
data class RecipeIngredientEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "recipe_id")
    val recipeId: String,
    val name: String,
    val quantity: String,
    @ColumnInfo(name = "quantity_unit")
    val quantityUnit: String,
    @ColumnInfo(name = "category_id")
    val categoryId: String,
    @ColumnInfo(name = "category_name")
    val categoryName: String
)
