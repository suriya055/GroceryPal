package com.grocerypal.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.data.local.entity.CategoryEntity
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.PantryItemEntity
import com.grocerypal.data.local.entity.ShoppingListEntity
import com.grocerypal.data.repository.MealPlanRepositoryImpl
import com.grocerypal.data.repository.RecipeRepositoryImpl
import com.grocerypal.domain.model.MealPlanEntry
import com.grocerypal.domain.model.Recipe
import com.grocerypal.domain.model.RecipeIngredient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RecipeAndMealPlanRepositoryTest {

    private lateinit var db: GroceryPalDatabase
    private lateinit var recipeRepo: RecipeRepositoryImpl
    private lateinit var mealPlanRepo: MealPlanRepositoryImpl

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, GroceryPalDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        recipeRepo = RecipeRepositoryImpl(
            recipeDao = db.recipeDao(),
            listItemDao = db.listItemDao(),
            pantryItemDao = db.pantryItemDao()
        )

        mealPlanRepo = MealPlanRepositoryImpl(
            mealPlanDao = db.mealPlanDao(),
            recipeDao = db.recipeDao(),
            listItemDao = db.listItemDao(),
            pantryItemDao = db.pantryItemDao()
        )

        db.categoryDao().insertCategories(
            listOf(
                CategoryEntity("cat_pantry", "Pantry", "kitchen", isSystemDefault = true),
                CategoryEntity("cat_dairy", "Dairy", "egg", isSystemDefault = true),
                CategoryEntity("cat_meat", "Meat", "set_meal", isSystemDefault = true)
            )
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testRecipeAddToListMerging_ExactQuantities_NoDuplicates_PantryToggle() = runTest {
        // 1. Create target shopping list
        val listId = "test-list-recipe"
        db.shoppingListDao().insertList(
            ShoppingListEntity(
                id = listId,
                name = "Weekend Cooking",
                colorHex = "#2E7D32",
                isArchived = false,
                taxMode = "TAX_EXCLUSIVE",
                taxRatePercent = "0.00",
                budgetMinorUnits = null,
                currencyCode = "USD"
            )
        )

        // Seed an existing list item: 500 g Wheat Flour
        db.listItemDao().insertItem(
            ListItemEntity(
                id = "item-existing-flour",
                listId = listId,
                name = "Wheat Flour",
                quantity = "500",
                quantityUnit = "GRAM",
                pricePerUnitMinorUnits = 300L,
                pricingUnit = "GRAM",
                categoryId = "cat_pantry",
                categoryName = "Pantry",
                isChecked = false
            )
        )

        // 2. Create recipe: "Pancakes", 4 base servings
        // 500 g Wheat Flour, 2 Large Eggs (countable)
        val recipe = Recipe(
            id = "recipe-pancakes",
            name = "Pancakes",
            servings = 4,
            instructions = "Mix and cook on griddle",
            prepTimeMinutes = 15,
            ingredients = listOf(
                RecipeIngredient(
                    id = "ing-1",
                    recipeId = "recipe-pancakes",
                    name = "Wheat Flour",
                    quantity = BigDecimal("500"),
                    quantityUnit = UnitOfMeasure.GRAM,
                    categoryId = "cat_pantry",
                    categoryName = "Pantry"
                ),
                RecipeIngredient(
                    id = "ing-2",
                    recipeId = "recipe-pancakes",
                    name = "Large Eggs",
                    quantity = BigDecimal("2"),
                    quantityUnit = UnitOfMeasure.PIECE,
                    categoryId = "cat_dairy",
                    categoryName = "Dairy"
                )
            )
        )
        recipeRepo.saveRecipe(recipe)

        // CASE A: Add to list with target servings = 6, pantry deduction OFF
        // Scale 4 -> 6 (1.5x):
        // Flour: 500 * 1.5 = 750 g. Merged with existing 500 g -> exactly 1250 g.
        // Eggs: 2 * 1.5 = 3 pc. New line item -> 3 pc.
        val addedCount = recipeRepo.addRecipeIngredientsToShoppingList(
            recipeId = recipe.id,
            targetListId = listId,
            targetServings = 6,
            skipPantryItems = false
        )
        assertEquals(2, addedCount)

        val itemsAfterAdd = db.listItemDao().getItemsForListSync(listId)
        assertEquals(2, itemsAfterAdd.size) // No duplicate rows created!

        val flourItem = itemsAfterAdd.first { it.name == "Wheat Flour" }
        assertEquals("1250", flourItem.quantity)
        assertEquals("GRAM", flourItem.quantityUnit)

        val eggsItem = itemsAfterAdd.first { it.name == "Large Eggs" }
        assertEquals("3", eggsItem.quantity)
        assertEquals("PIECE", eggsItem.quantityUnit)

        // CASE B: Add with pantry deduction ON
        // Seed pantry: 1000 g Flour, 1 Egg
        db.pantryItemDao().insertPantryItem(
            PantryItemEntity(
                id = "pantry-flour",
                name = "Wheat Flour",
                quantity = "1000",
                quantityUnit = "GRAM",
                categoryId = "cat_pantry",
                categoryName = "Pantry",
                expiryDateEpochMs = null
            )
        )
        db.pantryItemDao().insertPantryItem(
            PantryItemEntity(
                id = "pantry-eggs",
                name = "Large Eggs",
                quantity = "1",
                quantityUnit = "PIECE",
                categoryId = "cat_dairy",
                categoryName = "Dairy",
                expiryDateEpochMs = null
            )
        )

        // Create fresh list for pantry test
        val listIdPantryTest = "list-pantry-deduct"
        db.shoppingListDao().insertList(
            ShoppingListEntity(
                id = listIdPantryTest,
                name = "Pantry Deduct Run",
                colorHex = "#2E7D32",
                isArchived = false,
                taxMode = "TAX_EXCLUSIVE",
                taxRatePercent = "0.00",
                budgetMinorUnits = null,
                currencyCode = "USD"
            )
        )

        // Adding 6 servings with pantry deduction ON:
        // Needed: Flour 750 g (pantry has 1000 g >= 750 g -> 0 g needed, skipped)
        // Needed: Eggs 3 pc (pantry has 1 pc -> 3 - 1 = 2 pc needed)
        val addedWithPantry = recipeRepo.addRecipeIngredientsToShoppingList(
            recipeId = recipe.id,
            targetListId = listIdPantryTest,
            targetServings = 6,
            skipPantryItems = true
        )
        assertEquals(1, addedWithPantry)

        val itemsPantryList = db.listItemDao().getItemsForListSync(listIdPantryTest)
        assertEquals(1, itemsPantryList.size)
        assertEquals("Large Eggs", itemsPantryList[0].name)
        assertEquals("2", itemsPantryList[0].quantity)
        assertEquals("PIECE", itemsPantryList[0].quantityUnit)
    }

    @Test
    fun testMealPlanGenerateShoppingList_ExactQuantities_NoDuplicates_PantryToggle() = runTest {
        // Recipe 1: 2 servings base: 300 g Chicken Breast, 150 g Basmati Rice
        val recipeA = Recipe(
            id = "recipe-a",
            name = "Chicken Rice Lunch",
            servings = 2,
            instructions = "Cook chicken and rice",
            prepTimeMinutes = 20,
            ingredients = listOf(
                RecipeIngredient("r1-ing1", "recipe-a", "Chicken Breast", BigDecimal("300"), UnitOfMeasure.GRAM, "cat_meat", "Meat"),
                RecipeIngredient("r1-ing2", "recipe-a", "Basmati Rice", BigDecimal("150"), UnitOfMeasure.GRAM, "cat_pantry", "Pantry")
            )
        )
        recipeRepo.saveRecipe(recipeA)

        // Recipe 2: 4 servings base: 500 g Chicken Breast, 250 g Basmati Rice
        val recipeB = Recipe(
            id = "recipe-b",
            name = "Chicken Rice Dinner",
            servings = 4,
            instructions = "Roast chicken and steam rice",
            prepTimeMinutes = 35,
            ingredients = listOf(
                RecipeIngredient("r2-ing1", "recipe-b", "Chicken Breast", BigDecimal("500"), UnitOfMeasure.GRAM, "cat_meat", "Meat"),
                RecipeIngredient("r2-ing2", "recipe-b", "Basmati Rice", BigDecimal("250"), UnitOfMeasure.GRAM, "cat_pantry", "Pantry")
            )
        )
        recipeRepo.saveRecipe(recipeB)

        // Assign to Meal Plan: Monday lunch (2 servings), Tuesday dinner (4 servings)
        mealPlanRepo.saveEntry(
            MealPlanEntry(
                id = "mp-entry-1",
                dayOfWeek = 1, // Monday
                mealType = "Lunch",
                recipeId = "recipe-a",
                recipeName = "Chicken Rice Lunch",
                servings = 2
            )
        )
        mealPlanRepo.saveEntry(
            MealPlanEntry(
                id = "mp-entry-2",
                dayOfWeek = 2, // Tuesday
                mealType = "Dinner",
                recipeId = "recipe-b",
                recipeName = "Chicken Rice Dinner",
                servings = 4
            )
        )

        // CASE A: Generate list without pantry deduction
        // Total Chicken = 300 + 500 = 800 g
        // Total Rice = 150 + 250 = 400 g
        val generatedListIdA = "list-mealplan-a"
        db.shoppingListDao().insertList(
            ShoppingListEntity(
                id = generatedListIdA,
                name = "Meal Plan Shopping A",
                colorHex = "#2196F3"
            )
        )
        mealPlanRepo.generateCombinedShoppingList(
            targetListId = generatedListIdA,
            skipPantryItems = false
        )

        val itemsA = db.listItemDao().getItemsForListSync(generatedListIdA)
        assertEquals(2, itemsA.size) // No duplicates!

        val chickenItemA = itemsA.first { it.name == "Chicken Breast" }
        assertEquals("800", chickenItemA.quantity)
        assertEquals("GRAM", chickenItemA.quantityUnit)

        val riceItemA = itemsA.first { it.name == "Basmati Rice" }
        assertEquals("400", riceItemA.quantity)
        assertEquals("GRAM", riceItemA.quantityUnit)

        // CASE B: Generate list with pantry deduction
        // Add 500 g Chicken Breast to pantry
        db.pantryItemDao().insertPantryItem(
            PantryItemEntity(
                id = "pantry-chicken",
                name = "Chicken Breast",
                quantity = "500",
                quantityUnit = "GRAM",
                categoryId = "cat_meat",
                categoryName = "Meat",
                expiryDateEpochMs = null
            )
        )

        // Required Chicken = 800 - 500 = 300 g
        // Required Rice = 400 g (none in pantry)
        val generatedListIdB = "list-mealplan-b"
        db.shoppingListDao().insertList(
            ShoppingListEntity(
                id = generatedListIdB,
                name = "Meal Plan Shopping B",
                colorHex = "#4CAF50"
            )
        )
        mealPlanRepo.generateCombinedShoppingList(
            targetListId = generatedListIdB,
            skipPantryItems = true
        )

        val itemsB = db.listItemDao().getItemsForListSync(generatedListIdB)
        assertEquals(2, itemsB.size)

        val chickenItemB = itemsB.first { it.name == "Chicken Breast" }
        assertEquals("300", chickenItemB.quantity)
        assertEquals("GRAM", chickenItemB.quantityUnit)

        val riceItemB = itemsB.first { it.name == "Basmati Rice" }
        assertEquals("400", riceItemB.quantity)
        assertEquals("GRAM", riceItemB.quantityUnit)
    }
}
