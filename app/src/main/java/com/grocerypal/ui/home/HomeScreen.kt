package com.grocerypal.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.ui.common.EmptyStateView
import com.grocerypal.ui.home.components.CreateListDialog
import com.grocerypal.ui.home.components.ListCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToListDetail: (String) -> Unit,
    onNavigateToPriceComparison: () -> Unit = {},
    onNavigateToPantry: () -> Unit = {},
    onNavigateToRecipes: () -> Unit = {},
    onNavigateToMealPlan: () -> Unit = {},
    onNavigateToInsights: () -> Unit = {},
    onNavigateToBackup: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val activeLists by viewModel.activeLists.collectAsState()
    val archivedLists by viewModel.archivedLists.collectAsState()
    val defaultCurrencyCode by viewModel.defaultCurrencyCode.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var listToRename by remember { mutableStateOf<ShoppingList?>(null) }
    var listToDelete by remember { mutableStateOf<ShoppingList?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "GroceryPal",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToRecipes) {
                        Icon(
                            imageVector = Icons.Outlined.RestaurantMenu,
                            contentDescription = "Recipes",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onNavigateToMealPlan) {
                        Icon(
                            imageVector = Icons.Outlined.DateRange,
                            contentDescription = "Weekly Meal Plan",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onNavigateToPantry) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = "Pantry and Inventory",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onNavigateToPriceComparison) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Compare Product Prices",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onNavigateToInsights) {
                        Icon(
                            imageVector = Icons.Outlined.Analytics,
                            contentDescription = "Insights",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onNavigateToBackup) {
                        Icon(
                            imageVector = Icons.Outlined.Backup,
                            contentDescription = "Backup and Export",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = "New List") },
                text = { Text("New List") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    text = { Text("Active Lists (${activeLists.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    text = { Text("Archived (${archivedLists.size})") }
                )
            }

            val currentLists = if (selectedTab == 0) activeLists else archivedLists

            if (currentLists.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    if (selectedTab == 0) {
                        EmptyStateView(
                            title = "No active lists",
                            message = "Plan your shopping by creating your first list with precise calculations.",
                            icon = Icons.Outlined.ShoppingBag,
                            actionLabel = "Create Shopping List",
                            onActionClick = { showCreateDialog = true }
                        )
                    } else {
                        EmptyStateView(
                            title = "No archived lists",
                            message = "Lists you archive after shopping will appear here for reference.",
                            icon = Icons.Outlined.Inventory2
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = currentLists,
                        key = { it.id }
                    ) { list ->
                        ListCard(
                            shoppingList = list,
                            onClick = { onNavigateToListDetail(list.id) },
                            onRename = { listToRename = list },
                            onDuplicate = { viewModel.duplicateList(list.id, "${list.name} (Copy)") },
                            onToggleArchive = { viewModel.toggleArchive(list.id, list.isArchived) },
                            onDelete = { listToDelete = list }
                        )
                    }
                }
            }
        }
    }

    // Create List Dialog
    if (showCreateDialog) {
        CreateListDialog(
            defaultCurrencyCode = defaultCurrencyCode,
            onDismiss = { showCreateDialog = false },
            onConfirm = { newList ->
                viewModel.createList(newList)
                showCreateDialog = false
            }
        )
    }

    // Rename List Dialog
    listToRename?.let { list ->
        var newName by remember { mutableStateOf(list.name) }
        AlertDialog(
            onDismissRequest = { listToRename = null },
            title = { Text("Rename List") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("List Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            viewModel.renameList(list.id, newName)
                            listToRename = null
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { listToRename = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete List Confirmation Dialog
    listToDelete?.let { list ->
        AlertDialog(
            onDismissRequest = { listToDelete = null },
            title = { Text("Delete List?") },
            text = { Text("Are you sure you want to delete '${list.name}' and all its items? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteList(list.id)
                        listToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { listToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
