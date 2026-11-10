package com.grocerypal.domain.model

data class Recipe(
    val id: String,
    val name: String,
    val servings: Int,
    val instructions: String,
    val prepTimeMinutes: Int?,
    val ingredients: List<RecipeIngredient> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
