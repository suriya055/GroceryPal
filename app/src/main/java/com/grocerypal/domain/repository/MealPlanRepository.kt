package com.grocerypal.domain.repository

import com.grocerypal.domain.model.MealPlanEntry
import kotlinx.coroutines.flow.Flow

interface MealPlanRepository {
    fun getAllEntries(): Flow<List<MealPlanEntry>>
    suspend fun saveEntry(entry: MealPlanEntry)
    suspend fun deleteEntry(id: String)
    suspend fun clearPlan()
    suspend fun generateCombinedShoppingList(
        targetListId: String,
        skipPantryItems: Boolean
    ): Int
}
