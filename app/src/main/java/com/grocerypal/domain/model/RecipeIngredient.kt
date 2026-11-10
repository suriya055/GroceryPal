package com.grocerypal.domain.model

import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal

data class RecipeIngredient(
    val id: String,
    val recipeId: String,
    val name: String,
    val quantity: BigDecimal,
    val quantityUnit: UnitOfMeasure,
    val categoryId: String = "cat_pantry",
    val categoryName: String = "Pantry"
)
