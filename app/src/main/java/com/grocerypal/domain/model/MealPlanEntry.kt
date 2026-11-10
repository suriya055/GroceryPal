package com.grocerypal.domain.model

data class MealPlanEntry(
    val id: String,
    val dayOfWeek: Int, // 1 = Mon .. 7 = Sun
    val mealType: String, // BREAKFAST, LUNCH, DINNER, SNACK
    val recipeId: String,
    val recipeName: String,
    val servings: Int
)
