package com.grocerypal.ui.fake

import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.domain.repository.ShoppingListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FakeShoppingListRepository : ShoppingListRepository {

    private val lists = MutableStateFlow<Map<String, ShoppingList>>(emptyMap())

    override fun getActiveLists(): Flow<List<ShoppingList>> {
        return lists.map { map -> map.values.filter { !it.isArchived } }
    }

    override fun getArchivedLists(): Flow<List<ShoppingList>> {
        return lists.map { map -> map.values.filter { it.isArchived } }
    }

    override fun getListById(id: String): Flow<ShoppingList?> {
        return lists.map { map -> map[id] }
    }

    override suspend fun getListByIdSync(id: String): ShoppingList? {
        return lists.value[id]
    }

    override suspend fun createList(list: ShoppingList) {
        val current = lists.value.toMutableMap()
        current[list.id] = list
        lists.value = current
    }

    override suspend fun updateList(list: ShoppingList) {
        val current = lists.value.toMutableMap()
        current[list.id] = list
        lists.value = current
    }

    override suspend fun deleteList(id: String) {
        val current = lists.value.toMutableMap()
        current.remove(id)
        lists.value = current
    }

    override suspend fun duplicateList(id: String, newName: String) {
        val original = lists.value[id] ?: return
        val newId = UUID.randomUUID().toString()
        val duplicated = original.copy(
            id = newId,
            name = newName,
            isArchived = false
        )
        createList(duplicated)
    }

    override suspend fun setArchived(id: String, isArchived: Boolean) {
        val original = lists.value[id] ?: return
        updateList(original.copy(isArchived = isArchived))
    }
}
