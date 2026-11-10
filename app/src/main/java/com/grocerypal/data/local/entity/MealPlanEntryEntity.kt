package com.grocerypal.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "meal_plan_entries",
    indices = [Index(value = ["recipe_id"])]
)
data class MealPlanEntryEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "day_of_week")
    val dayOfWeek: Int, // 1 = Monday, 2 = Tuesday, ..., 7 = Sunday
    @ColumnInfo(name = "meal_type")
    val mealType: String, // BREAKFAST, LUNCH, DINNER, SNACK
    @ColumnInfo(name = "recipe_id")
    val recipeId: String,
    val servings: Int
)
