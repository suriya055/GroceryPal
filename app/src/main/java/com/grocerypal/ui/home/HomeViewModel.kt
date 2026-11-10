package com.grocerypal.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.data.preferences.UserPreferencesRepository
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: ShoppingListRepository,
    private val preferencesRepository: UserPreferencesRepository? = null
) : ViewModel() {

    val defaultCurrencyCode: StateFlow<String> = preferencesRepository?.userPreferencesFlow
        ?.map { it.defaultCurrencyCode }
        ?.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "USD"
        ) ?: MutableStateFlow("USD")

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    val activeLists: StateFlow<List<ShoppingList>> = repository.getActiveLists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val archivedLists: StateFlow<List<ShoppingList>> = repository.getArchivedLists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun selectTab(tabIndex: Int) {
        _selectedTab.value = tabIndex
    }

    fun createList(list: ShoppingList) {
        viewModelScope.launch {
            repository.createList(list)
        }
    }

    fun renameList(listId: String, newName: String) {
        viewModelScope.launch {
            val list = repository.getListByIdSync(listId) ?: return@launch
            repository.updateList(list.copy(name = newName.trim()))
        }
    }

    fun duplicateList(listId: String, newName: String) {
        viewModelScope.launch {
            repository.duplicateList(listId, newName.trim())
        }
    }

    fun toggleArchive(listId: String, isCurrentlyArchived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(listId, !isCurrentlyArchived)
        }
    }

    fun deleteList(listId: String) {
        viewModelScope.launch {
            repository.deleteList(listId)
        }
    }
}
