package com.grocerypal.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.grocerypal.R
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
    var showOverflowMenu by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchActive) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search lists...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(id = R.mipmap.ic_launcher_foreground),
                                contentDescription = "GroceryPal Logo",
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "GroceryPal",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    // Visible Action 1: Search toggle
                    IconButton(onClick = {
                        isSearchActive = !isSearchActive
                        if (!isSearchActive) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (isSearchActive) "Close search" else "Search lists",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Visible Action 2: Settings
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Overflow Menu: Remaining Actions
                    IconButton(onClick = { showOverflowMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Recipes") },
                            onClick = {
                                showOverflowMenu = false
                                onNavigateToRecipes()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.RestaurantMenu, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Weekly Meal Plan") },
                            onClick = {
                                showOverflowMenu = false
                                onNavigateToMealPlan()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.DateRange, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Pantry & Inventory") },
                            onClick = {
                                showOverflowMenu = false
                                onNavigateToPantry()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Inventory2, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Compare Product Prices") },
                            onClick = {
                                showOverflowMenu = false
                                onNavigateToPriceComparison()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Insights") },
                            onClick = {
                                showOverflowMenu = false
                                onNavigateToInsights()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Analytics, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Backup and Export") },
                            onClick = {
                                showOverflowMenu = false
                                onNavigateToBackup()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Backup, contentDescription = null)
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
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
            val displayedLists = remember(currentLists, searchQuery) {
                if (searchQuery.isBlank()) currentLists
                else currentLists.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
            }

            if (displayedLists.isEmpty()) {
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
                        items = displayedLists,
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
