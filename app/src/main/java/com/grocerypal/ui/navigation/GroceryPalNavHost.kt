package com.grocerypal.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.grocerypal.ui.about.AboutScreen
import com.grocerypal.ui.about.PrivacyScreen
import com.grocerypal.ui.addedititem.AddEditItemScreen
import com.grocerypal.ui.addedititem.AddEditItemViewModel
import com.grocerypal.ui.backup.BackupScreen
import com.grocerypal.ui.backup.BackupViewModel
import com.grocerypal.ui.billsplitter.BillSplitterScreen
import com.grocerypal.ui.billsplitter.BillSplitterViewModel
import com.grocerypal.ui.change.ChangeCalculatorScreen
import com.grocerypal.ui.change.ChangeCalculatorViewModel
import com.grocerypal.ui.comparison.PriceComparisonScreen
import com.grocerypal.ui.comparison.PriceComparisonViewModel
import com.grocerypal.ui.home.HomeScreen
import com.grocerypal.ui.home.HomeViewModel
import com.grocerypal.ui.insights.InsightsScreen
import com.grocerypal.ui.insights.InsightsViewModel
import com.grocerypal.ui.listdetail.ListDetailScreen
import com.grocerypal.ui.listdetail.ListDetailViewModel
import com.grocerypal.ui.mealplan.MealPlanScreen
import com.grocerypal.ui.mealplan.MealPlanViewModel
import com.grocerypal.ui.more.MoreScreen
import com.grocerypal.ui.pantry.PantryScreen
import com.grocerypal.ui.pantry.PantryViewModel
import com.grocerypal.ui.recipe.AddEditRecipeScreen
import com.grocerypal.ui.recipe.RecipeDetailScreen
import com.grocerypal.ui.recipe.RecipeListScreen
import com.grocerypal.ui.recipe.RecipeViewModel
import com.grocerypal.ui.recipe.RecipesAndMealsScreen
import com.grocerypal.ui.settings.SettingsScreen

/**
 * Top-level destination descriptor for Material 3 NavigationBar and NavigationRail.
 */
data class TopLevelDestination(
    val route: String,
    val baseRoute: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val contentDescription: String
)

val topLevelDestinations = listOf(
    TopLevelDestination(
        route = Screen.Home.route,
        baseRoute = "home",
        label = "Lists",
        selectedIcon = Icons.Filled.ShoppingBag,
        unselectedIcon = Icons.Outlined.ShoppingBag,
        contentDescription = "Lists"
    ),
    TopLevelDestination(
        route = Screen.Pantry.route,
        baseRoute = "pantry",
        label = "Pantry",
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        contentDescription = "Pantry"
    ),
    TopLevelDestination(
        route = Screen.RecipesAndMeals.createRoute(0),
        baseRoute = "recipes_and_meals",
        label = "Meals",
        selectedIcon = Icons.Filled.RestaurantMenu,
        unselectedIcon = Icons.Outlined.RestaurantMenu,
        contentDescription = "Meals"
    ),
    TopLevelDestination(
        route = Screen.Insights.route,
        baseRoute = "insights",
        label = "Insights",
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        contentDescription = "Insights"
    ),
    TopLevelDestination(
        route = Screen.More.route,
        baseRoute = "more",
        label = "More",
        selectedIcon = Icons.Filled.MoreHoriz,
        unselectedIcon = Icons.Outlined.MoreHoriz,
        contentDescription = "More"
    )
)

@Composable
fun GroceryPalNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isTopLevelDestination = topLevelDestinations.any { destination ->
        currentDestination?.hierarchy?.any { it.route?.startsWith(destination.baseRoute) == true } == true
    }

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600

    fun navigateToTopLevel(targetRoute: String) {
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (isWideScreen) {
        Row(modifier = modifier.fillMaxSize()) {
            if (isTopLevelDestination) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    header = null
                ) {
                    topLevelDestinations.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route?.startsWith(item.baseRoute) == true
                        } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.contentDescription
                                )
                            },
                            label = { Text(item.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                NavHostContent(navController = navController)
            }
        }
    } else {
        Scaffold(
            bottomBar = {
                if (isTopLevelDestination) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        topLevelDestinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route?.startsWith(item.baseRoute) == true
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.contentDescription
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets(0.dp),
            modifier = modifier
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                NavHostContent(navController = navController)
            }
        }
    }
}

@Composable
private fun NavHostContent(
    navController: NavHostController,
    modifier: Modifier = Modifier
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
                    navController.navigate(Screen.Pantry.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateToRecipes = {
                    navController.navigate(Screen.RecipesAndMeals.createRoute(0)) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateToMealPlan = {
                    navController.navigate(Screen.RecipesAndMeals.createRoute(1)) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateToInsights = {
                    navController.navigate(Screen.Insights.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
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
                onNavigateBack = null
            )
        }

        composable(route = Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.RecipesAndMeals.route,
            arguments = listOf(
                navArgument("tab") {
                    type = NavType.IntType
                    defaultValue = 0
                }
            )
        ) { backStackEntry ->
            val tab = backStackEntry.arguments?.getInt("tab") ?: 0
            RecipesAndMealsScreen(
                initialTab = tab,
                onNavigateToAddRecipe = { navController.navigate(Screen.AddEditRecipe.createRoute()) },
                onNavigateToRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                }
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
            val viewModel: InsightsViewModel = hiltViewModel()
            InsightsScreen(
                viewModel = viewModel,
                onNavigateBack = null
            )
        }

        composable(route = Screen.Backup.route) {
            val viewModel: BackupViewModel = hiltViewModel()
            BackupScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(route = Screen.More.route) {
            MoreScreen(
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToBackup = { navController.navigate(Screen.Backup.route) },
                onNavigateToPriceComparison = { navController.navigate(Screen.PriceComparison.route) },
                onNavigateToChangeCalculator = { navController.navigate(Screen.ChangeCalculator.createRoute()) },
                onNavigateToAbout = { navController.navigate(Screen.About.route) },
                onNavigateToPrivacy = { navController.navigate(Screen.Privacy.route) }
            )
        }

        composable(route = Screen.About.route) {
            AboutScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToPrivacy = { navController.navigate(Screen.Privacy.route) }
            )
        }

        composable(route = Screen.Privacy.route) {
            PrivacyScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
