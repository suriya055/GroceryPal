package com.grocerypal.di

import com.grocerypal.data.repository.ListItemRepositoryImpl
import com.grocerypal.data.repository.MealPlanRepositoryImpl
import com.grocerypal.data.repository.PantryRepositoryImpl
import com.grocerypal.data.repository.RecipeRepositoryImpl
import com.grocerypal.data.repository.ShoppingListRepositoryImpl
import com.grocerypal.domain.repository.ListItemRepository
import com.grocerypal.domain.repository.MealPlanRepository
import com.grocerypal.domain.repository.PantryRepository
import com.grocerypal.domain.repository.RecipeRepository
import com.grocerypal.domain.repository.ShoppingListRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindShoppingListRepository(
        impl: ShoppingListRepositoryImpl
    ): ShoppingListRepository

    @Binds
    @Singleton
    abstract fun bindListItemRepository(
        impl: ListItemRepositoryImpl
    ): ListItemRepository

    @Binds
    @Singleton
    abstract fun bindPantryRepository(
        impl: PantryRepositoryImpl
    ): PantryRepository

    @Binds
    @Singleton
    abstract fun bindRecipeRepository(
        impl: RecipeRepositoryImpl
    ): RecipeRepository

    @Binds
    @Singleton
    abstract fun bindMealPlanRepository(
        impl: MealPlanRepositoryImpl
    ): MealPlanRepository

    @Binds
    @Singleton
    abstract fun bindShoppingTripRepository(
        impl: com.grocerypal.data.repository.ShoppingTripRepositoryImpl
    ): com.grocerypal.domain.repository.ShoppingTripRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        impl: com.grocerypal.data.preferences.UserPreferencesRepositoryImpl
    ): com.grocerypal.data.preferences.UserPreferencesRepository
}
