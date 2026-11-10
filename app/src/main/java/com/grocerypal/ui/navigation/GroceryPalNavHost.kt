package com.grocerypal.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.grocerypal.ui.addedititem.AddEditItemScreen
import com.grocerypal.ui.addedititem.AddEditItemViewModel
import com.grocerypal.ui.billsplitter.BillSplitterScreen
import com.grocerypal.ui.billsplitter.BillSplitterViewModel
import com.grocerypal.ui.change.ChangeCalculatorScreen
import com.grocerypal.ui.change.ChangeCalculatorViewModel
import com.grocerypal.ui.comparison.PriceComparisonScreen
import com.grocerypal.ui.comparison.PriceComparisonViewModel
import com.grocerypal.ui.home.HomeScreen
import com.grocerypal.ui.home.HomeViewModel
import com.grocerypal.ui.listdetail.ListDetailScreen
import com.grocerypal.ui.listdetail.ListDetailViewModel
import com.grocerypal.ui.mealplan.MealPlanScreen
import com.grocerypal.ui.mealplan.MealPlanViewModel
import com.grocerypal.ui.pantry.PantryScreen
import com.grocerypal.ui.pantry.PantryViewModel
import com.grocerypal.ui.recipe.AddEditRecipeScreen
import com.grocerypal.ui.recipe.RecipeDetailScreen
import com.grocerypal.ui.recipe.RecipeListScreen
import com.grocerypal.ui.recipe.RecipeViewModel
import com.grocerypal.ui.settings.SettingsScreen

@Composable
fun GroceryPalNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(route = Screen.Home.route) {
            val viewModel: HomeViewModel = hiltViewModel()
            HomeScreen(
                viewModel = viewModel,
                onNavigateToListDetail = { listId ->
                    navController.navigate(Screen.ListDetail.createRoute(listId))
                },
                onNavigateToPriceComparison = {
                    navController.navigate(Screen.PriceComparison.route)
                },
                onNavigateToPantry = {
                    navController.navigate(Screen.Pantry.route)
                },
                onNavigateToRecipes = {
                    navController.navigate(Screen.Recipes.route)
                },
                onNavigateToMealPlan = {
                    navController.navigate(Screen.MealPlan.route)
                },
                onNavigateToInsights = {
                    navController.navigate(Screen.Insights.route)
                },
                onNavigateToBackup = {
                    navController.navigate(Screen.Backup.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(
            route = Screen.ListDetail.route,
            arguments = listOf(
                navArgument("listId") { type = NavType.StringType }
            )
        ) {
            val viewModel: ListDetailViewModel = hiltViewModel()
            ListDetailScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToAddItem = { listId ->
                    navController.navigate(Screen.AddEditItem.createRoute(listId))
                },
                onNavigateToEditItem = { listId, itemId ->
                    navController.navigate(Screen.AddEditItem.createRoute(listId, itemId))
                },
                onNavigateToBillSplitter = { listId ->
                    navController.navigate(Screen.BillSplitter.createRoute(listId))
                },
                onNavigateToChangeCalculator = { totalAmount, currencyCode ->
                    navController.navigate(Screen.ChangeCalculator.createRoute(totalAmount, currencyCode))
                },
                onNavigateToPriceComparison = {
                    navController.navigate(Screen.PriceComparison.route)
                }
            )
        }

        composable(
            route = Screen.AddEditItem.route,
            arguments = listOf(
                navArgument("listId") { type = NavType.StringType },
                navArgument("itemId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) {
            val viewModel: AddEditItemViewModel = hiltViewModel()
            AddEditItemScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.BillSplitter.route,
            arguments = listOf(
                navArgument("listId") { type = NavType.StringType }
            )
        ) {
            val viewModel: BillSplitterViewModel = hiltViewModel()
            BillSplitterScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(route = Screen.PriceComparison.route) {
            val viewModel: PriceComparisonViewModel = hiltViewModel()
            PriceComparisonScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.ChangeCalculator.route,
            arguments = listOf(
                navArgument("totalAmount") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("currencyCode") {
                    type = NavType.StringType
                    defaultValue = "USD"
                }
            )
        ) {
            val viewModel: ChangeCalculatorViewModel = hiltViewModel()
            ChangeCalculatorScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(route = Screen.Pantry.route) {
            val viewModel: PantryViewModel = hiltViewModel()
            PantryScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(route = Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(route = Screen.Recipes.route) {
            val viewModel: RecipeViewModel = hiltViewModel()
            RecipeListScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToAddRecipe = { navController.navigate(Screen.AddEditRecipe.createRoute()) },
                onNavigateToRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                viewModel = viewModel
            )
        }

        composable(
            route = Screen.AddEditRecipe.route,
            arguments = listOf(
                navArgument("recipeId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getString("recipeId")
            AddEditRecipeScreen(
                recipeId = recipeId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.RecipeDetail.route,
            arguments = listOf(
                navArgument("recipeId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val recipeId = checkNotNull(backStackEntry.arguments?.getString("recipeId"))
            RecipeDetailScreen(
                recipeId = recipeId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEdit = { rId ->
                    navController.navigate(Screen.AddEditRecipe.createRoute(rId))
                }
            )
        }

        composable(route = Screen.MealPlan.route) {
            val viewModel: MealPlanViewModel = hiltViewModel()
            MealPlanScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = viewModel
            )
        }

        composable(route = Screen.Insights.route) {
            val viewModel: com.grocerypal.ui.insights.InsightsViewModel = hiltViewModel()
            com.grocerypal.ui.insights.InsightsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(route = Screen.Backup.route) {
            val viewModel: com.grocerypal.ui.backup.BackupViewModel = hiltViewModel()
            com.grocerypal.ui.backup.BackupScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
