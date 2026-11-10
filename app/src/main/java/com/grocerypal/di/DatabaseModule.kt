package com.grocerypal.di

import android.content.Context
import com.grocerypal.data.local.GroceryPalDatabase
import com.grocerypal.data.local.dao.CategoryDao
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.MealPlanDao
import com.grocerypal.data.local.dao.PantryItemDao
import com.grocerypal.data.local.dao.RecipeDao
import com.grocerypal.data.local.dao.ShoppingListDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideApplicationScope(): CoroutineScope {
        return CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): GroceryPalDatabase {
        return GroceryPalDatabase.getInstance(context)
    }

    @Provides
    fun provideShoppingListDao(database: GroceryPalDatabase): ShoppingListDao {
        return database.shoppingListDao()
    }

    @Provides
    fun provideListItemDao(database: GroceryPalDatabase): ListItemDao {
        return database.listItemDao()
    }

    @Provides
    fun provideCategoryDao(database: GroceryPalDatabase): CategoryDao {
        return database.categoryDao()
    }

    @Provides
    fun providePantryItemDao(database: GroceryPalDatabase): PantryItemDao {
        return database.pantryItemDao()
    }

    @Provides
    fun provideRecipeDao(database: GroceryPalDatabase): RecipeDao {
        return database.recipeDao()
    }

    @Provides
    fun provideMealPlanDao(database: GroceryPalDatabase): MealPlanDao {
        return database.mealPlanDao()
    }

    @Provides
    fun provideShoppingTripDao(database: GroceryPalDatabase): com.grocerypal.data.local.dao.ShoppingTripDao {
        return database.shoppingTripDao()
    }
}
