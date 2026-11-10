package com.grocerypal.ui.mealplan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.domain.model.MealPlanEntry
import com.grocerypal.domain.model.Recipe
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.domain.repository.MealPlanRepository
import com.grocerypal.domain.repository.RecipeRepository
import com.grocerypal.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class MealPlanViewModel @Inject constructor(
    private val mealPlanRepository: MealPlanRepository,
    private val recipeRepository: RecipeRepository,
    private val shoppingListRepository: ShoppingListRepository
) : ViewModel() {

    val mealPlanEntries: StateFlow<List<MealPlanEntry>> = mealPlanRepository.getAllEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recipes: StateFlow<List<Recipe>> = recipeRepository.getAllRecipes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shoppingLists: StateFlow<List<ShoppingList>> = shoppingListRepository.getActiveLists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    fun clearUserMessage() {
        _userMessage.value = null
    }

    fun addMealPlanEntry(dayOfWeek: Int, mealType: String, recipeId: String, servings: Int) {
        viewModelScope.launch {
            val entry = MealPlanEntry(
                id = UUID.randomUUID().toString(),
                dayOfWeek = dayOfWeek,
                mealType = mealType,
                recipeId = recipeId,
                recipeName = "", // Resolved in repo
                servings = servings.coerceAtLeast(1)
            )
            mealPlanRepository.saveEntry(entry)
            _userMessage.value = "Added recipe to meal plan"
        }
    }

    fun deleteMealPlanEntry(id: String) {
        viewModelScope.launch {
            mealPlanRepository.deleteEntry(id)
            _userMessage.value = "Meal removed from plan"
        }
    }

    fun clearPlan() {
        viewModelScope.launch {
            mealPlanRepository.clearPlan()
            _userMessage.value = "Meal plan cleared"
        }
    }

    fun generateCombinedShoppingList(targetListId: String, skipPantry: Boolean) {
        viewModelScope.launch {
            val count = mealPlanRepository.generateCombinedShoppingList(targetListId, skipPantry)
            _userMessage.value = if (count > 0) {
                "Added $count item(s) from weekly meal plan to shopping list"
            } else {
                "No new ingredients needed (already available in pantry or list)!"
            }
        }
    }
}
