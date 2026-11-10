package com.grocerypal.domain.repository

import com.grocerypal.domain.model.Recipe
import kotlinx.coroutines.flow.Flow

interface RecipeRepository {
    fun getAllRecipes(): Flow<List<Recipe>>
    suspend fun getRecipeById(id: String): Recipe?
    suspend fun saveRecipe(recipe: Recipe)
    suspend fun deleteRecipe(id: String)
    suspend fun addRecipeIngredientsToShoppingList(
        recipeId: String,
        targetServings: Int,
        targetListId: String,
        skipPantryItems: Boolean
    ): Int
}
