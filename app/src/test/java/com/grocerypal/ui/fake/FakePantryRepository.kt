package com.grocerypal.ui.fake

import com.grocerypal.domain.model.PantryItem
import com.grocerypal.domain.repository.PantryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class FakePantryRepository : PantryRepository {

    private val pantryItems = MutableStateFlow<List<PantryItem>>(emptyList())
    var addedToShoppingListCount = 0

    override fun getAllPantryItems(): Flow<List<PantryItem>> = pantryItems.asStateFlow()

    override fun getExpiringPantryItems(warningDays: Int): Flow<List<PantryItem>> {
        val thresholdEpochMs = System.currentTimeMillis() + (warningDays.toLong() * 86_400_000L)
        return pantryItems.map { list ->
            list.filter { it.expiryDateEpochMs != null && it.expiryDateEpochMs <= thresholdEpochMs }
        }
    }

    override fun getLowStockPantryItems(): Flow<List<PantryItem>> {
        return pantryItems.map { list -> list.filter { it.isLowStock } }
    }

    override suspend fun getPantryItemById(id: String): PantryItem? {
        return pantryItems.value.firstOrNull { it.id == id }
    }

    override suspend fun savePantryItem(item: PantryItem) {
        val current = pantryItems.value.toMutableList()
        val index = current.indexOfFirst { it.id == item.id }
        if (index >= 0) {
            current[index] = item
        } else {
            current.add(item)
        }
        pantryItems.value = current
    }

    override suspend fun deletePantryItem(id: String) {
        pantryItems.value = pantryItems.value.filter { it.id != id }
    }

    override suspend fun addLowStockItemsToShoppingList(shoppingListId: String): Int {
        val lowStock = pantryItems.value.filter { it.isLowStock }
        addedToShoppingListCount = lowStock.size
        return lowStock.size
    }
}
