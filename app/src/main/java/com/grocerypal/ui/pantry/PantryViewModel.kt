package com.grocerypal.ui.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.Category
import com.grocerypal.domain.model.PantryItem
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.domain.repository.ListItemRepository
import com.grocerypal.domain.repository.PantryRepository
import com.grocerypal.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

enum class PantryFilter {
    ALL,
    EXPIRING_SOON,
    LOW_STOCK
}

@HiltViewModel
class PantryViewModel @Inject constructor(
    private val pantryRepository: PantryRepository,
    private val listItemRepository: ListItemRepository,
    private val shoppingListRepository: ShoppingListRepository
) : ViewModel() {

    val categories: StateFlow<List<Category>> = listItemRepository.getCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shoppingLists: StateFlow<List<ShoppingList>> = shoppingListRepository.getActiveLists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filter = MutableStateFlow(PantryFilter.ALL)

    private val allPantryItems: StateFlow<List<PantryItem>> = pantryRepository.getAllPantryItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredItems: StateFlow<List<PantryItem>> = combine(allPantryItems, filter) { items, currentFilter ->
        val now = System.currentTimeMillis()
        when (currentFilter) {
            PantryFilter.ALL -> items
            PantryFilter.LOW_STOCK -> items.filter { it.isLowStock }
            PantryFilter.EXPIRING_SOON -> items.filter { item ->
                item.expiryDateEpochMs != null && item.expiryDateEpochMs <= now + (3L * 86_400_000L)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockCount: StateFlow<Int> = allPantryItems.combine(filter) { items, _ ->
        items.count { it.isLowStock }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    fun setFilter(newFilter: PantryFilter) {
        filter.value = newFilter
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }

    fun savePantryItem(
        id: String?,
        name: String,
        quantity: String,
        unit: UnitOfMeasure,
        categoryId: String,
        categoryName: String,
        expiryEpochMs: Long?,
        lowStockThreshold: String?,
        notes: String
    ) {
        val parsedQty = try {
            val q = BigDecimal(quantity.trim())
            if (q > BigDecimal.ZERO) q else BigDecimal.ONE
        } catch (_: Exception) {
            BigDecimal.ONE
        }

        val parsedThreshold = try {
            if (!lowStockThreshold.isNullOrBlank()) BigDecimal(lowStockThreshold.trim()) else null
        } catch (_: Exception) {
            null
        }

        val item = PantryItem(
            id = id ?: UUID.randomUUID().toString(),
            name = name.trim(),
            quantity = parsedQty,
            quantityUnit = unit,
            categoryId = categoryId,
            categoryName = categoryName,
            expiryDateEpochMs = expiryEpochMs,
            lowStockThreshold = parsedThreshold,
            notes = notes.trim(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            pantryRepository.savePantryItem(item)
            _userMessage.value = "Saved ${item.name}"
        }
    }

    fun deleteItem(id: String) {
        viewModelScope.launch {
            pantryRepository.deletePantryItem(id)
            _userMessage.value = "Item removed from pantry"
        }
    }

    fun addLowStockItemsToShoppingList(listId: String) {
        viewModelScope.launch {
            val count = pantryRepository.addLowStockItemsToShoppingList(listId)
            _userMessage.value = if (count > 0) {
                "Added $count low-stock item(s) to shopping list"
            } else {
                "No low-stock items to add"
            }
        }
    }
}
