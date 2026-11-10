package com.grocerypal.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.data.local.dao.ShoppingTripDao
import com.grocerypal.domain.model.CategorySpend
import com.grocerypal.domain.model.ItemPriceHistoryPoint
import com.grocerypal.domain.model.MonthlySpend
import com.grocerypal.domain.repository.ShoppingTripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val repository: ShoppingTripRepository,
    private val shoppingTripDao: ShoppingTripDao
) : ViewModel() {

    val monthlySpending: StateFlow<List<MonthlySpend>> = repository.getMonthlySpending()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categorySpending: StateFlow<List<CategorySpend>> = repository.getCategorySpending()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalUnpricedCount: StateFlow<Int> = repository.getTotalUnpricedItemsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allPurchasedItemNames: StateFlow<List<String>> = repository.getAllTrips()
        .map { trips ->
            trips.flatMap { it.items }.map { it.name.trim() }.distinct().sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedItemName = MutableStateFlow("")
    val selectedItemName: StateFlow<String> = _selectedItemName.asStateFlow()

    val priceHistory: StateFlow<List<ItemPriceHistoryPoint>> = _selectedItemName
        .flatMapLatest { name ->
            if (name.isBlank()) flowOf(emptyList())
            else repository.getPriceHistoryForItem(name)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectItemForHistory(name: String) {
        _selectedItemName.value = name
    }
}
