package com.grocerypal.ui.recipe

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.grocerypal.ui.mealplan.MealPlanScreen

/**
 * Unified Culinary Planning screen that hosts both Recipes and the Weekly Meal Planner
 * under a single top-level destination, satisfying the 5-tab Material 3 navigation constraint.
 */
@Composable
fun RecipesAndMealsScreen(
    onNavigateToAddRecipe: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(initialTab) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                text = { Text("Recipes") },
                icon = { Icon(Icons.Outlined.RestaurantMenu, contentDescription = "Recipes") }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = { Text("Weekly Meal Plan") },
                icon = { Icon(Icons.Outlined.DateRange, contentDescription = "Meal Plan") }
            )
        }

        when (selectedTabIndex) {
            0 -> {
                RecipeListScreen(
                    onNavigateBack = null,
                    onNavigateToAddRecipe = onNavigateToAddRecipe,
                    onNavigateToRecipeDetail = onNavigateToRecipeDetail
                )
            }
            1 -> {
                MealPlanScreen(
                    onNavigateBack = null
                )
            }
        }
    }
}
