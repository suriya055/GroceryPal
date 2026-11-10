package com.grocerypal.ui.listdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.core.engine.calculator.GroceryCalculationEngine
import com.grocerypal.core.engine.model.ListCalculationSummary
import com.grocerypal.domain.model.ListItem
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.domain.repository.ListItemRepository
import com.grocerypal.domain.repository.ShoppingListRepository
import com.grocerypal.domain.repository.ShoppingTripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ListDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val shoppingListRepository: ShoppingListRepository,
    private val listItemRepository: ListItemRepository,
    private val shoppingTripRepository: ShoppingTripRepository? = null
) : ViewModel() {

    val listId: String = checkNotNull(savedStateHandle["listId"])

    private val _isStoreMode = MutableStateFlow(false)
    val isStoreMode: StateFlow<Boolean> = _isStoreMode.asStateFlow()

    private var recentlyDeletedItem: ListItem? = null

    val shoppingList: StateFlow<ShoppingList?> = shoppingListRepository.getListById(listId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val items: StateFlow<List<ListItem>> = listItemRepository.getItemsForList(listId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val calculationSummary: StateFlow<ListCalculationSummary?> = combine(shoppingList, items) { list, itemList ->
        if (list == null) return@combine null

        val engineItems = itemList.map { it.toEngineItem() }
        GroceryCalculationEngine.calculateList(
            items = engineItems,
            taxSetting = list.taxSetting,
            budget = list.budget
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun toggleStoreMode() {
        _isStoreMode.value = !_isStoreMode.value
    }

    fun toggleItemChecked(itemId: String, isChecked: Boolean) {
        viewModelScope.launch {
            listItemRepository.setItemChecked(itemId, isChecked)
        }
    }

    fun deleteItem(item: ListItem) {
        recentlyDeletedItem = item
        viewModelScope.launch {
            listItemRepository.deleteItem(item.id)
        }
    }

    fun undoDelete() {
        val itemToRestore = recentlyDeletedItem ?: return
        viewModelScope.launch {
            listItemRepository.saveItem(itemToRestore)
            recentlyDeletedItem = null
        }
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        val current = items.value.toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val moved = current.removeAt(fromIndex)
            current.add(toIndex, moved)
            viewModelScope.launch {
                listItemRepository.reorderItems(current)
            }
        }
    }

    fun addVoiceItems(parsedItems: List<com.grocerypal.core.engine.calculator.ParsedVoiceItem>) {
        viewModelScope.launch {
            val currentItems = items.value
            val maxSort = currentItems.maxOfOrNull { it.sortOrder } ?: 0
            var sort = maxSort + 1
            for (parsed in parsedItems) {
                val newItem = com.grocerypal.domain.model.ListItem(
                    id = java.util.UUID.randomUUID().toString(),
                    listId = listId,
                    name = parsed.name,
                    quantity = parsed.quantity,
                    quantityUnit = parsed.unit,
                    pricePerUnit = null, // No invented price! User input only
                    pricingUnit = parsed.unit,
                    categoryId = "cat_general",
                    categoryName = "General",
                    notes = "",
                    isChecked = false,
                    sortOrder = sort++
                )
                listItemRepository.saveItem(newItem)
            }
        }
    }

    fun finishTrip(
        storeName: String?,
        carryOverUnchecked: Boolean,
        onFinished: (tripId: String) -> Unit
    ) {
        viewModelScope.launch {
            val tripId = shoppingTripRepository?.finishTrip(
                listId = listId,
                storeName = storeName,
                carryOverUnchecked = carryOverUnchecked
            ) ?: ""
            onFinished(tripId)
        }
    }

    fun renameList(newName: String) {
        val current = shoppingList.value ?: return
        viewModelScope.launch {
            shoppingListRepository.updateList(
                current.copy(
                    name = newName.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleArchiveList() {
        val current = shoppingList.value ?: return
        viewModelScope.launch {
            shoppingListRepository.setArchived(current.id, !current.isArchived)
        }
    }

    fun deleteList(onDeleted: () -> Unit) {
        viewModelScope.launch {
            shoppingListRepository.deleteList(listId)
            onDeleted()
        }
    }
}
