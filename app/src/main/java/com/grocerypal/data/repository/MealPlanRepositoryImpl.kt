package com.grocerypal.data.repository

import com.grocerypal.core.engine.calculator.ExistingItemSnapshot
import com.grocerypal.core.engine.calculator.IngredientRequirement
import com.grocerypal.core.engine.calculator.PantryItemSnapshot
import com.grocerypal.core.engine.calculator.RecipeIngredientMerger
import com.grocerypal.core.engine.calculator.RecipeScaler
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.MealPlanDao
import com.grocerypal.data.local.dao.PantryItemDao
import com.grocerypal.data.local.dao.RecipeDao
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.MealPlanEntryEntity
import com.grocerypal.domain.model.MealPlanEntry
import com.grocerypal.domain.repository.MealPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MealPlanRepositoryImpl @Inject constructor(
    private val mealPlanDao: MealPlanDao,
    private val recipeDao: RecipeDao,
    private val listItemDao: ListItemDao,
    private val pantryItemDao: PantryItemDao
) : MealPlanRepository {

    override fun getAllEntries(): Flow<List<MealPlanEntry>> {
        return mealPlanDao.getAllEntries().map { entities ->
            entities.map { entity ->
                val recipe = recipeDao.getRecipeById(entity.recipeId)
                MealPlanEntry(
                    id = entity.id,
                    dayOfWeek = entity.dayOfWeek,
                    mealType = entity.mealType,
                    recipeId = entity.recipeId,
                    recipeName = recipe?.name ?: "Unknown Recipe",
                    servings = entity.servings
                )
            }
        }
    }

    override suspend fun saveEntry(entry: MealPlanEntry) {
        val entity = MealPlanEntryEntity(
            id = entry.id,
            dayOfWeek = entry.dayOfWeek,
            mealType = entry.mealType,
            recipeId = entry.recipeId,
            servings = entry.servings
        )
        mealPlanDao.insertEntry(entity)
    }

    override suspend fun deleteEntry(id: String) {
        mealPlanDao.deleteEntryById(id)
    }

    override suspend fun clearPlan() {
        mealPlanDao.clearAll()
    }

    override suspend fun generateCombinedShoppingList(
        targetListId: String,
        skipPantryItems: Boolean
    ): Int {
        val entries = mealPlanDao.getAllEntriesSync()
        if (entries.isEmpty()) return 0

        val allRequirements = mutableListOf<IngredientRequirement>()

        for (entry in entries) {
            val recipe = recipeDao.getRecipeById(entry.recipeId) ?: continue
            val ingredients = recipeDao.getIngredientsForRecipeSync(entry.recipeId)
            for (ing in ingredients) {
                val qty = try { BigDecimal(ing.quantity) } catch (_: Exception) { BigDecimal.ONE }
                val unit = try { UnitOfMeasure.valueOf(ing.quantityUnit) } catch (_: Exception) { UnitOfMeasure.PIECE }
                val scaled = RecipeScaler.scaleIngredient(
                    quantity = qty,
                    unit = unit,
                    baseServings = recipe.servings,
                    targetServings = entry.servings
                )
                allRequirements.add(
                    IngredientRequirement(
                        name = ing.name,
                        quantity = scaled.purchasableQuantity,
                        unit = unit,
                        categoryId = ing.categoryId,
                        categoryName = ing.categoryName
                    )
                )
            }
        }

        if (allRequirements.isEmpty()) return 0

        val existingItems = listItemDao.getItemsForListSync(targetListId).map {
            ExistingItemSnapshot(
                id = it.id,
                name = it.name,
                quantity = try { BigDecimal(it.quantity) } catch (_: Exception) { BigDecimal.ZERO },
                unit = try { UnitOfMeasure.valueOf(it.quantityUnit) } catch (_: Exception) { UnitOfMeasure.PIECE }
            )
        }

        val pantrySnapshots = if (skipPantryItems) {
            pantryItemDao.getAllPantryItemsSync().map {
                PantryItemSnapshot(
                    id = it.id,
                    name = it.name,
                    quantity = try { BigDecimal(it.quantity) } catch (_: Exception) { BigDecimal.ZERO },
                    unit = try { UnitOfMeasure.valueOf(it.quantityUnit) } catch (_: Exception) { UnitOfMeasure.PIECE }
                )
            }
        } else emptyList()

        val mergedResults = RecipeIngredientMerger.mergeIngredients(
            ingredients = allRequirements,
            existingListItems = existingItems,
            pantryItems = pantrySnapshots,
            skipPantryItems = skipPantryItems
        )

        val itemsToInsert = mutableListOf<ListItemEntity>()
        for (merged in mergedResults) {
            val existingId = merged.existingItemId
            if (existingId != null) {
                val existing = listItemDao.getItemById(existingId)
                if (existing != null) {
                    val updated = existing.copy(
                        quantity = merged.finalQuantity.toPlainString(),
                        notes = if (existing.notes.isNotBlank()) existing.notes else "Generated from Weekly Meal Plan"
                    )
                    listItemDao.updateItem(updated)
                }
            } else {
                itemsToInsert.add(
                    ListItemEntity(
                        id = UUID.randomUUID().toString(),
                        listId = targetListId,
                        name = merged.name,
                        quantity = merged.finalQuantity.toPlainString(),
                        quantityUnit = merged.unit.name,
                        pricePerUnitMinorUnits = null,
                        pricingUnit = merged.unit.name,
                        categoryId = merged.categoryId,
                        categoryName = merged.categoryName,
                        notes = "Generated from Weekly Meal Plan",
                        isChecked = false,
                        sortOrder = 0
                    )
                )
            }
        }

        if (itemsToInsert.isNotEmpty()) {
            listItemDao.insertItems(itemsToInsert)
        }

        return mergedResults.size
    }
}
