package com.grocerypal.ui.recipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.core.engine.calculator.RecipeScaler
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.Category
import com.grocerypal.domain.model.Recipe
import com.grocerypal.domain.model.RecipeIngredient
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.domain.repository.ListItemRepository
import com.grocerypal.domain.repository.RecipeRepository
import com.grocerypal.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class RecipeViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val listItemRepository: ListItemRepository
) : ViewModel() {

    val recipes: StateFlow<List<Recipe>> = recipeRepository.getAllRecipes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shoppingLists: StateFlow<List<ShoppingList>> = shoppingListRepository.getActiveLists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = listItemRepository.getCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedRecipe = MutableStateFlow<Recipe?>(null)
    val selectedRecipe: StateFlow<Recipe?> = _selectedRecipe.asStateFlow()

    private val _targetServings = MutableStateFlow(4)
    val targetServings: StateFlow<Int> = _targetServings.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    fun loadRecipe(recipeId: String) {
        viewModelScope.launch {
            val r = recipeRepository.getRecipeById(recipeId)
            _selectedRecipe.value = r
            if (r != null) {
                _targetServings.value = r.servings
            }
        }
    }

    fun setTargetServings(servings: Int) {
        if (servings > 0) {
            _targetServings.value = servings
        }
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }

    fun saveRecipe(
        id: String?,
        name: String,
        servings: Int,
        instructions: String,
        prepTimeMinutes: Int?,
        ingredients: List<RecipeIngredient>
    ) {
        val recipeId = id ?: UUID.randomUUID().toString()
        val formattedIngredients = ingredients.map { ing ->
            ing.copy(
                id = if (ing.id.isBlank()) UUID.randomUUID().toString() else ing.id,
                recipeId = recipeId
            )
        }
        val recipe = Recipe(
            id = recipeId,
            name = name.trim(),
            servings = servings.coerceAtLeast(1),
            instructions = instructions.trim(),
            prepTimeMinutes = prepTimeMinutes,
            ingredients = formattedIngredients
        )
        viewModelScope.launch {
            recipeRepository.saveRecipe(recipe)
            _userMessage.value = "Saved recipe: ${recipe.name}"
            loadRecipe(recipeId)
        }
    }

    fun deleteRecipe(id: String) {
        viewModelScope.launch {
            recipeRepository.deleteRecipe(id)
            _userMessage.value = "Recipe deleted"
        }
    }

    fun addIngredientsToList(
        targetListId: String,
        skipPantryItems: Boolean
    ) {
        val recipe = _selectedRecipe.value ?: return
        viewModelScope.launch {
            val count = recipeRepository.addRecipeIngredientsToShoppingList(
                recipeId = recipe.id,
                targetServings = _targetServings.value,
                targetListId = targetListId,
                skipPantryItems = skipPantryItems
            )
            _userMessage.value = if (count > 0) {
                "Added $count ingredient(s) to shopping list"
            } else {
                "All ingredients are already in your pantry!"
            }
        }
    }
}
