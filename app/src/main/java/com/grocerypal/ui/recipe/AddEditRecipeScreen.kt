package com.grocerypal.ui.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.RecipeIngredient
import java.math.BigDecimal
import java.util.UUID

data class IngredientDraft(
    val id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var quantity: String = "1",
    var unit: UnitOfMeasure = UnitOfMeasure.PIECE,
    var categoryId: String = "cat_pantry",
    var categoryName: String = "Pantry"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditRecipeScreen(
    recipeId: String?,
    onNavigateBack: () -> Unit,
    viewModel: RecipeViewModel = hiltViewModel()
) {
    val selectedRecipe by viewModel.selectedRecipe.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var servingsText by remember { mutableStateOf("4") }
    var prepTimeText by remember { mutableStateOf("20") }
    var instructions by remember { mutableStateOf("") }
    val ingredientsDraft = remember { mutableStateListOf<IngredientDraft>() }

    LaunchedEffect(recipeId) {
        if (!recipeId.isNullOrBlank()) {
            viewModel.loadRecipe(recipeId)
        }
    }

    LaunchedEffect(selectedRecipe) {
        selectedRecipe?.let { r ->
            if (recipeId == r.id) {
                name = r.name
                servingsText = r.servings.toString()
                prepTimeText = r.prepTimeMinutes?.toString() ?: ""
                instructions = r.instructions
                ingredientsDraft.clear()
                r.ingredients.forEach { ing ->
                    ingredientsDraft.add(
                        IngredientDraft(
                            id = ing.id,
                            name = ing.name,
                            quantity = ing.quantity.toPlainString(),
                            unit = ing.quantityUnit,
                            categoryId = ing.categoryId,
                            categoryName = ing.categoryName
                        )
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (recipeId == null) "Create Recipe" else "Edit Recipe",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (name.isNotBlank()) {
                                val s = servingsText.toIntOrNull() ?: 4
                                val p = prepTimeText.toIntOrNull()
                                val ingredientsList = ingredientsDraft.filter { it.name.isNotBlank() }.map { d ->
                                    val q = try { BigDecimal(d.quantity.trim()) } catch (_: Exception) { BigDecimal.ONE }
                                    RecipeIngredient(
                                        id = d.id,
                                        recipeId = recipeId ?: "",
                                        name = d.name.trim(),
                                        quantity = if (q > BigDecimal.ZERO) q else BigDecimal.ONE,
                                        quantityUnit = d.unit,
                                        categoryId = d.categoryId,
                                        categoryName = d.categoryName
                                    )
                                }
                                viewModel.saveRecipe(
                                    id = recipeId,
                                    name = name,
                                    servings = s,
                                    instructions = instructions,
                                    prepTimeMinutes = p,
                                    ingredients = ingredientsList
                                )
                                onNavigateBack()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Save Recipe")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Recipe Name *") },
                placeholder = { Text("e.g. Creamy Tuscan Pasta") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = servingsText,
                    onValueChange = { servingsText = it },
                    label = { Text("Base Servings") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = prepTimeText,
                    onValueChange = { prepTimeText = it },
                    label = { Text("Prep Time (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Instructions / Steps") },
                placeholder = { Text("Step 1: Boil water...\nStep 2: Sauté garlic...") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            // Ingredients Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ingredients (${ingredientsDraft.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = {
                        ingredientsDraft.add(IngredientDraft())
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Ingredient")
                }
            }

            ingredientsDraft.forEachIndexed { index, draft ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = draft.name,
                                onValueChange = { draft.name = it },
                                label = { Text("Ingredient") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { ingredientsDraft.removeAt(index) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.quantity,
                                onValueChange = { draft.quantity = it },
                                label = { Text("Qty") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )

                            // Unit Selector
                            var unitMenuExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = unitMenuExpanded,
                                onExpandedChange = { unitMenuExpanded = !unitMenuExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = draft.unit.symbol,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Unit") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenuExpanded) },
                                    modifier = Modifier.menuAnchor()
                                )
                                ExposedDropdownMenu(
                                    expanded = unitMenuExpanded,
                                    onDismissRequest = { unitMenuExpanded = false }
                                ) {
                                    UnitOfMeasure.entries.forEach { u ->
                                        DropdownMenuItem(
                                            text = { Text("${u.displayName} (${u.symbol})") },
                                            onClick = {
                                                draft.unit = u
                                                unitMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
