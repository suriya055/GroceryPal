package com.grocerypal.domain.repository

import com.grocerypal.domain.model.Category
import com.grocerypal.domain.model.ListItem
import kotlinx.coroutines.flow.Flow

interface ListItemRepository {
    fun getItemsForList(listId: String): Flow<List<ListItem>>
    fun getAutocompleteItemNames(): Flow<List<String>>
    fun getCategories(): Flow<List<Category>>
    suspend fun getItemById(id: String): ListItem?
    suspend fun findItemNameByBarcode(code: String): String?
    suspend fun getLatestPriceForItemName(name: String, currencyCode: String): com.grocerypal.core.engine.model.Money?
    suspend fun getLatestPriceRecord(name: String, excludeItemId: String?, currencyCode: String): Pair<com.grocerypal.core.engine.model.Money, com.grocerypal.core.engine.model.UnitOfMeasure>?
    suspend fun saveItem(item: ListItem)
    suspend fun setItemChecked(id: String, isChecked: Boolean)
    suspend fun deleteItem(id: String)
    suspend fun updateItemSortOrder(id: String, sortOrder: Int)
    suspend fun reorderItems(itemsInNewOrder: List<ListItem>)
}
