package com.grocerypal.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")

    data object ListDetail : Screen("list_detail/{listId}") {
        fun createRoute(listId: String) = "list_detail/$listId"
    }

    data object AddEditItem : Screen("add_edit_item/{listId}?itemId={itemId}") {
        fun createRoute(listId: String, itemId: String? = null) =
            if (itemId != null) "add_edit_item/$listId?itemId=$itemId"
            else "add_edit_item/$listId"
    }

    data object BillSplitter : Screen("bill_splitter/{listId}") {
        fun createRoute(listId: String) = "bill_splitter/$listId"
    }

    data object PriceComparison : Screen("price_comparison")

    data object ChangeCalculator : Screen("change_calculator?totalAmount={totalAmount}&currencyCode={currencyCode}") {
        fun createRoute(totalAmount: String? = null, currencyCode: String = "USD") =
            if (totalAmount != null) "change_calculator?totalAmount=$totalAmount&currencyCode=$currencyCode"
            else "change_calculator"
    }

    data object Pantry : Screen("pantry")
    data object Settings : Screen("settings")

    data object Recipes : Screen("recipes")
    data object AddEditRecipe : Screen("add_edit_recipe?recipeId={recipeId}") {
        fun createRoute(recipeId: String? = null) =
            if (recipeId != null) "add_edit_recipe?recipeId=$recipeId"
            else "add_edit_recipe"
    }
    data object RecipeDetail : Screen("recipe_detail/{recipeId}") {
        fun createRoute(recipeId: String) = "recipe_detail/$recipeId"
    }
    data object MealPlan : Screen("meal_plan")
    data object RecipesAndMeals : Screen("recipes_and_meals?tab={tab}") {
        fun createRoute(tab: Int = 0) = "recipes_and_meals?tab=$tab"
    }
    data object Insights : Screen("insights")
    data object Backup : Screen("backup")
    data object More : Screen("more")
    data object About : Screen("about")
    data object Privacy : Screen("privacy")
}
