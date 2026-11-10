package com.grocerypal.domain.repository

import com.grocerypal.domain.model.ShoppingList
import kotlinx.coroutines.flow.Flow

interface ShoppingListRepository {
    fun getActiveLists(): Flow<List<ShoppingList>>
    fun getArchivedLists(): Flow<List<ShoppingList>>
    fun getListById(id: String): Flow<ShoppingList?>
    suspend fun getListByIdSync(id: String): ShoppingList?
    suspend fun createList(list: ShoppingList)
    suspend fun updateList(list: ShoppingList)
    suspend fun deleteList(id: String)
    suspend fun duplicateList(id: String, newName: String)
    suspend fun setArchived(id: String, isArchived: Boolean)
}
