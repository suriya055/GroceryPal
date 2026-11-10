package com.grocerypal.ui.mealplan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.grocerypal.domain.model.MealPlanEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealPlanScreen(
    onNavigateBack: (() -> Unit)? = null,
    viewModel: MealPlanViewModel = hiltViewModel()
) {
    val mealPlanEntries by viewModel.mealPlanEntries.collectAsStateWithLifecycle()
    val recipes by viewModel.recipes.collectAsStateWithLifecycle()
    val shoppingLists by viewModel.shoppingLists.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedDayIndex by remember { mutableIntStateOf(0) } // 0 = Mon .. 6 = Sun
    val dayNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    var showAddMealDialog by remember { mutableStateOf(false) }
    var showGenerateListDialog by remember { mutableStateOf(false) }

    LaunchedEffect(userMessage) {
        userMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearUserMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Weekly Meal Planner",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (mealPlanEntries.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.clearPlan() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Clear Meal Plan")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (mealPlanEntries.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Button(
                            onClick = { showGenerateListDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Combined Shopping List", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (recipes.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAddMealDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Meal to Day")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedDayIndex,
                edgePadding = 16.dp
            ) {
                dayNames.forEachIndexed { index, name ->
                    val dayEntriesCount = mealPlanEntries.count { it.dayOfWeek == index + 1 }
                    Tab(
                        selected = selectedDayIndex == index,
                        onClick = { selectedDayIndex = index },
                        text = {
                            Text(
                                text = if (dayEntriesCount > 0) "$name ($dayEntriesCount)" else name,
                                fontWeight = if (selectedDayIndex == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            val currentDayEntries = mealPlanEntries.filter { it.dayOfWeek == selectedDayIndex + 1 }

            if (currentDayEntries.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restaurant,
                        contentDescription = null,
                        modifier = Modifier.padding(bottom = 16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "No Meals Planned for ${dayNames[selectedDayIndex]}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (recipes.isEmpty()) {
                            "Create recipes in the Recipes tab first, then assign them to days of the week."
                        } else {
                            "Tap the + button to assign a recipe to this day."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(currentDayEntries, key = { it.id }) { entry ->
                        MealPlanEntryCard(
                            entry = entry,
                            onDelete = { viewModel.deleteMealPlanEntry(entry.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddMealDialog) {
        var selectedRecipeId by remember { mutableStateOf(recipes.firstOrNull()?.id ?: "") }
        var selectedMealType by remember { mutableStateOf("DINNER") }
        var servingsText by remember { mutableStateOf("4") }
        val mealTypes = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK")
        var recipeMenuExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddMealDialog = false },
            title = { Text("Assign Recipe to ${dayNames[selectedDayIndex]}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Select recipe:")
                    ExposedDropdownMenuBox(
                        expanded = recipeMenuExpanded,
                        onExpandedChange = { recipeMenuExpanded = !recipeMenuExpanded }
                    ) {
                        val currentRecipeName = recipes.firstOrNull { it.id == selectedRecipeId }?.name ?: "Select Recipe"
                        OutlinedTextField(
                            value = currentRecipeName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Recipe") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = recipeMenuExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = recipeMenuExpanded,
                            onDismissRequest = { recipeMenuExpanded = false }
                        ) {
                            recipes.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(r.name) },
                                    onClick = {
                                        selectedRecipeId = r.id
                                        servingsText = r.servings.toString()
                                        recipeMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Meal Type selector
                    Text("Meal type:")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        mealTypes.forEach { type ->
                            TextButton(
                                onClick = { selectedMealType = type },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = type.take(4),
                                    fontWeight = if (selectedMealType == type) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedMealType == type) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = servingsText,
                        onValueChange = { servingsText = it },
                        label = { Text("Servings for this meal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedRecipeId.isNotBlank()) {
                            val servings = servingsText.toIntOrNull() ?: 4
                            viewModel.addMealPlanEntry(
                                dayOfWeek = selectedDayIndex + 1,
                                mealType = selectedMealType,
                                recipeId = selectedRecipeId,
                                servings = servings
                            )
                            showAddMealDialog = false
                        }
                    }
                ) {
                    Text("Add to Day")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMealDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showGenerateListDialog) {
        var selectedListId by remember { mutableStateOf(shoppingLists.firstOrNull()?.id ?: "") }
        var skipPantry by remember { mutableStateOf(true) }
        var listMenuExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showGenerateListDialog = false },
            title = { Text("Generate Combined Shopping List", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Aggregates all ingredients across the 7-day meal plan:")
                    ExposedDropdownMenuBox(
                        expanded = listMenuExpanded,
                        onExpandedChange = { listMenuExpanded = !listMenuExpanded }
                    ) {
                        val selectedListName = shoppingLists.firstOrNull { it.id == selectedListId }?.name ?: "Select List"
                        OutlinedTextField(
                            value = selectedListName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Shopping List") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = listMenuExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = listMenuExpanded,
                            onDismissRequest = { listMenuExpanded = false }
                        ) {
                            shoppingLists.forEach { sl ->
                                DropdownMenuItem(
                                    text = { Text(sl.name) },
                                    onClick = {
                                        selectedListId = sl.id
                                        listMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Deduct items already in Pantry", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Subtracts existing pantry stock so you only purchase what's missing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = skipPantry,
                            onCheckedChange = { skipPantry = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedListId.isNotBlank()) {
                            viewModel.generateCombinedShoppingList(selectedListId, skipPantry)
                            showGenerateListDialog = false
                        }
                    }
                ) {
                    Text("Generate List")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGenerateListDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MealPlanEntryCard(
    entry: MealPlanEntry,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.mealType,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = entry.recipeName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${entry.servings} serving(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Remove Meal",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
