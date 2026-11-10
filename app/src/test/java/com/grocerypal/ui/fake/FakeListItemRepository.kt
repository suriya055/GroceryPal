package com.grocerypal.ui.fake

import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.Category
import com.grocerypal.domain.model.ListItem
import com.grocerypal.domain.repository.ListItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeListItemRepository : ListItemRepository {

    private val items = MutableStateFlow<Map<String, ListItem>>(emptyMap())
    private val categories = MutableStateFlow<List<Category>>(
        listOf(
            Category("cat_general", "General"),
            Category("cat_produce", "Produce")
        )
    )

    override fun getItemsForList(listId: String): Flow<List<ListItem>> {
        return items.map { map ->
            map.values.filter { it.listId == listId }
                .sortedWith(compareBy({ it.isChecked }, { it.sortOrder }, { -it.createdAt }))
        }
    }

    override fun getAutocompleteItemNames(): Flow<List<String>> {
        return items.map { map -> map.values.map { it.name }.distinct() }
    }

    override fun getCategories(): Flow<List<Category>> {
        return categories
    }

    override suspend fun getItemById(id: String): ListItem? {
        return items.value[id]
    }

    override suspend fun findItemNameByBarcode(code: String): String? {
        return items.value.values.find { it.notes.contains(code) }?.name
    }

    override suspend fun getLatestPriceForItemName(name: String, currencyCode: String): Money? {
        val match = items.value.values
            .filter { it.name.equals(name.trim(), ignoreCase = true) && it.pricePerUnit != null }
            .maxByOrNull { it.createdAt }
        return match?.pricePerUnit
    }

    override suspend fun getLatestPriceRecord(
        name: String,
        excludeItemId: String?,
        currencyCode: String
    ): Pair<Money, UnitOfMeasure>? {
        val match = items.value.values
            .filter {
                (excludeItemId == null || it.id != excludeItemId) &&
                it.name.trim().equals(name.trim(), ignoreCase = true) &&
                it.pricePerUnit != null
            }
            .maxByOrNull { it.createdAt } ?: return null
        val price = match.pricePerUnit ?: return null
        return Pair(price, match.pricingUnit)
    }

    override suspend fun saveItem(item: ListItem) {
        val current = items.value.toMutableMap()
        current[item.id] = item
        items.value = current
    }

    override suspend fun setItemChecked(id: String, isChecked: Boolean) {
        val current = items.value.toMutableMap()
        val existing = current[id] ?: return
        current[id] = existing.copy(isChecked = isChecked)
        items.value = current
    }

    override suspend fun deleteItem(id: String) {
        val current = items.value.toMutableMap()
        current.remove(id)
        items.value = current
    }

    override suspend fun updateItemSortOrder(id: String, sortOrder: Int) {
        val current = items.value.toMutableMap()
        val existing = current[id] ?: return
        current[id] = existing.copy(sortOrder = sortOrder)
        items.value = current
    }

    override suspend fun reorderItems(itemsInNewOrder: List<ListItem>) {
        val current = items.value.toMutableMap()
        itemsInNewOrder.forEachIndexed { index, item ->
            val existing = current[item.id]
            if (existing != null) {
                current[item.id] = existing.copy(sortOrder = index)
            }
        }
        items.value = current
    }
}
