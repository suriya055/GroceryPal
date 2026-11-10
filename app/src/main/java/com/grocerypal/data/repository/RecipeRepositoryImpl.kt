package com.grocerypal.data.repository

import com.grocerypal.core.engine.calculator.ExistingItemSnapshot
import com.grocerypal.core.engine.calculator.IngredientRequirement
import com.grocerypal.core.engine.calculator.PantryItemSnapshot
import com.grocerypal.core.engine.calculator.RecipeIngredientMerger
import com.grocerypal.core.engine.calculator.RecipeScaler
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.PantryItemDao
import com.grocerypal.data.local.dao.RecipeDao
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.RecipeEntity
import com.grocerypal.data.local.entity.RecipeIngredientEntity
import com.grocerypal.domain.model.Recipe
import com.grocerypal.domain.model.RecipeIngredient
import com.grocerypal.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecipeRepositoryImpl @Inject constructor(
    private val recipeDao: RecipeDao,
    private val listItemDao: ListItemDao,
    private val pantryItemDao: PantryItemDao
) : RecipeRepository {

    override fun getAllRecipes(): Flow<List<Recipe>> {
        return recipeDao.getAllRecipes().map { entities ->
            entities.map { entity ->
                val ingredients = recipeDao.getIngredientsForRecipeSync(entity.id).map { ingEntity ->
                    RecipeIngredient(
                        id = ingEntity.id,
                        recipeId = ingEntity.recipeId,
                        name = ingEntity.name,
                        quantity = try { BigDecimal(ingEntity.quantity) } catch (_: Exception) { BigDecimal.ONE },
                        quantityUnit = try { UnitOfMeasure.valueOf(ingEntity.quantityUnit) } catch (_: Exception) { UnitOfMeasure.PIECE },
                        categoryId = ingEntity.categoryId,
                        categoryName = ingEntity.categoryName
                    )
                }
                Recipe(
                    id = entity.id,
                    name = entity.name,
                    servings = entity.servings,
                    instructions = entity.instructions,
                    prepTimeMinutes = entity.prepTimeMinutes,
                    ingredients = ingredients,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt
                )
            }
        }
    }

    override suspend fun getRecipeById(id: String): Recipe? {
        val entity = recipeDao.getRecipeById(id) ?: return null
        val ingredients = recipeDao.getIngredientsForRecipeSync(id).map { ingEntity ->
            RecipeIngredient(
                id = ingEntity.id,
                recipeId = ingEntity.recipeId,
                name = ingEntity.name,
                quantity = try { BigDecimal(ingEntity.quantity) } catch (_: Exception) { BigDecimal.ONE },
                quantityUnit = try { UnitOfMeasure.valueOf(ingEntity.quantityUnit) } catch (_: Exception) { UnitOfMeasure.PIECE },
                categoryId = ingEntity.categoryId,
                categoryName = ingEntity.categoryName
            )
        }
        return Recipe(
            id = entity.id,
            name = entity.name,
            servings = entity.servings,
            instructions = entity.instructions,
            prepTimeMinutes = entity.prepTimeMinutes,
            ingredients = ingredients,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }

    override suspend fun saveRecipe(recipe: Recipe) {
        val recipeEntity = RecipeEntity(
            id = recipe.id,
            name = recipe.name.trim(),
            servings = recipe.servings,
            instructions = recipe.instructions.trim(),
            prepTimeMinutes = recipe.prepTimeMinutes,
            createdAt = recipe.createdAt,
            updatedAt = System.currentTimeMillis()
        )
        val ingredientEntities = recipe.ingredients.map { ing ->
            RecipeIngredientEntity(
                id = ing.id,
                recipeId = recipe.id,
                name = ing.name.trim(),
                quantity = ing.quantity.toPlainString(),
                quantityUnit = ing.quantityUnit.name,
                categoryId = ing.categoryId,
                categoryName = ing.categoryName
            )
        }
        recipeDao.saveRecipeWithIngredients(recipeEntity, ingredientEntities)
    }

    override suspend fun deleteRecipe(id: String) {
        recipeDao.deleteRecipeById(id)
        recipeDao.deleteIngredientsForRecipe(id)
    }

    override suspend fun addRecipeIngredientsToShoppingList(
        recipeId: String,
        targetServings: Int,
        targetListId: String,
        skipPantryItems: Boolean
    ): Int {
        val recipe = getRecipeById(recipeId) ?: return 0
        if (recipe.ingredients.isEmpty()) return 0

        val scaledRequirements = recipe.ingredients.map { ing ->
            val scaled = RecipeScaler.scaleIngredient(
                quantity = ing.quantity,
                unit = ing.quantityUnit,
                baseServings = recipe.servings,
                targetServings = targetServings
            )
            IngredientRequirement(
                name = ing.name,
                quantity = scaled.purchasableQuantity,
                unit = ing.quantityUnit,
                categoryId = ing.categoryId,
                categoryName = ing.categoryName
            )
        }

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
            ingredients = scaledRequirements,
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
                        notes = if (existing.notes.isNotBlank()) existing.notes else "Scaled from recipe: ${recipe.name}"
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
                        notes = "Added from recipe: ${recipe.name}",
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
