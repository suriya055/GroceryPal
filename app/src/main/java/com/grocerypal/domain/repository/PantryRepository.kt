package com.grocerypal.domain.repository

import com.grocerypal.domain.model.PantryItem
import kotlinx.coroutines.flow.Flow

interface PantryRepository {
    fun getAllPantryItems(): Flow<List<PantryItem>>
    fun getLowStockPantryItems(): Flow<List<PantryItem>>
    fun getExpiringPantryItems(warningDays: Int): Flow<List<PantryItem>>
    suspend fun getPantryItemById(id: String): PantryItem?
    suspend fun savePantryItem(item: PantryItem)
    suspend fun deletePantryItem(id: String)
    suspend fun addLowStockItemsToShoppingList(shoppingListId: String): Int
}
