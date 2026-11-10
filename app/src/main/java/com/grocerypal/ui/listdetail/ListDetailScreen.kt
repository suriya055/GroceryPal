package com.grocerypal.ui.listdetail

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.math.RoundingMode
import com.grocerypal.core.engine.model.ListCalculationSummary
import com.grocerypal.domain.model.ListItem
import com.grocerypal.ui.common.EmptyStateView
import com.grocerypal.ui.listdetail.components.ItemRow
import com.grocerypal.ui.listdetail.components.StickyTotalsBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ListDetailScreen(
    viewModel: ListDetailViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddItem: (String) -> Unit,
    onNavigateToEditItem: (String, String) -> Unit,
    onNavigateToBillSplitter: (String) -> Unit = {},
    onNavigateToChangeCalculator: (String, String) -> Unit = { _, _ -> },
    onNavigateToPriceComparison: () -> Unit = {}
) {
    val shoppingList by viewModel.shoppingList.collectAsState()
    val items by viewModel.items.collectAsState()
    val calculationSummary by viewModel.calculationSummary.collectAsState()
    val isStoreMode by viewModel.isStoreMode.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showFinishTripDialog by remember { mutableStateOf(false) }
    var showVoiceQuickAdd by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var tripStoreName by remember { mutableStateOf("") }
    var carryOverUnchecked by remember { mutableStateOf(true) }

    if (showVoiceQuickAdd) {
        com.grocerypal.ui.voice.VoiceQuickAddDialog(
            onDismissRequest = { showVoiceQuickAdd = false },
            onAddItems = { parsedItems ->
                viewModel.addVoiceItems(parsedItems)
                showVoiceQuickAdd = false
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename List") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("List Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameInput.isNotBlank()) {
                            viewModel.renameList(renameInput)
                        }
                        showRenameDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete List?") },
            text = { Text("Are you sure you want to delete '${shoppingList?.name}' and all its items? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteList(onDeleted = onNavigateBack)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val uncheckedItems = remember(items) { items.filter { !it.isChecked } }
    val checkedItems = remember(items) { items.filter { it.isChecked } }

    val calcMap = remember(calculationSummary) {
        calculationSummary?.lineCalculations?.associateBy { it.itemId } ?: emptyMap()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = shoppingList?.name ?: "Shopping List",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val budget = shoppingList?.budget
                        val grandTotal = calculationSummary?.grandTotal
                        if (budget != null && budget.amount > BigDecimal.ZERO) {
                            val totalAmount = grandTotal?.amount ?: BigDecimal.ZERO
                            val progress = (totalAmount.divide(budget.amount, 4, RoundingMode.HALF_UP).toFloat()).coerceIn(0f, 1f)
                            val isOverBudget = totalAmount > budget.amount

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = "${budget.format()} budget • ${grandTotal?.format() ?: "0.00"} spent",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp, end = 8.dp)
                                    .height(4.dp),
                                color = if (isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        } else {
                            shoppingList?.taxSetting?.let { tax ->
                                Text(
                                    text = "Mode: ${tax.mode.name.replace('_', ' ')} (${tax.defaultRatePercent}% tax)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showVoiceQuickAdd = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice quick-add items",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }



                    // Visible Action 2: Share
                    IconButton(
                        onClick = {
                            val shareText = formatListShareText(
                                listName = shoppingList?.name ?: "Grocery List",
                                currencyCode = shoppingList?.currencyCode ?: "USD",
                                items = items,
                                summary = calculationSummary
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share List"))
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share list",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Overflow Menu: Store mode, Finish trip, Bill splitter, Change calculator, Compare prices, Rename, Archive, Delete
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        modifier = Modifier.widthIn(min = 220.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isStoreMode) "Exit Store Mode" else "Store Mode", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                showOverflowMenu = false
                                viewModel.toggleStoreMode()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Storefront,
                                    contentDescription = null,
                                    tint = if (isStoreMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        )
                        if (checkedItems.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Finish Trip", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = {
                                    showOverflowMenu = false
                                    showFinishTripDialog = true
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Split Bill", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                showOverflowMenu = false
                                onNavigateToBillSplitter(viewModel.listId)
                            },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Outlined.CallSplit, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Change Calculator", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                showOverflowMenu = false
                                val grandTotal = calculationSummary?.grandTotal?.amount?.stripTrailingZeros()?.toPlainString() ?: "0.00"
                                val currency = shoppingList?.currencyCode ?: "USD"
                                onNavigateToChangeCalculator(grandTotal, currency)
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Payments, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Compare Prices", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                showOverflowMenu = false
                                onNavigateToPriceComparison()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Rename List", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                showOverflowMenu = false
                                renameInput = shoppingList?.name ?: ""
                                showRenameDialog = true
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (shoppingList?.isArchived == true) "Unarchive List" else "Archive List", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                showOverflowMenu = false
                                viewModel.toggleArchiveList()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Archive, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete List", color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                showOverflowMenu = false
                                showDeleteDialog = true
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            StickyTotalsBar(summary = calculationSummary)
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                androidx.compose.material3.SmallFloatingActionButton(
                    onClick = { showVoiceQuickAdd = true },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice quick-add items"
                    )
                }
                FloatingActionButton(
                    onClick = { onNavigateToAddItem(viewModel.listId) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add new grocery item")
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (items.isEmpty()) {
                EmptyStateView(
                    title = "Your list is empty",
                    message = "Tap the '+' button below to add items with exact quantities, units, and prices.",
                    icon = Icons.Outlined.CheckCircleOutline,
                    actionLabel = "Add Item",
                    onActionClick = { onNavigateToAddItem(viewModel.listId) }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Unchecked Items Section
                    if (uncheckedItems.isNotEmpty()) {
                        item(key = "header_to_buy") {
                            Text(
                                text = "To Buy (${uncheckedItems.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        items(
                            items = uncheckedItems,
                            key = { it.id }
                        ) { item ->
                            ItemRow(
                                item = item,
                                calculation = calcMap[item.id],
                                isStoreMode = isStoreMode,
                                onCheckedChange = { checked ->
                                    viewModel.toggleItemChecked(item.id, checked)
                                },
                                onClick = { onNavigateToEditItem(viewModel.listId, item.id) },
                                onDelete = {
                                    viewModel.deleteItem(item)
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Deleted ${item.name}",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.undoDelete()
                                        }
                                    }
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    // Checked Items Section (Moved to bottom)
                    if (checkedItems.isNotEmpty()) {
                        item(key = "header_in_cart") {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "In Cart (${checkedItems.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        items(
                            items = checkedItems,
                            key = { it.id }
                        ) { item ->
                            ItemRow(
                                item = item,
                                calculation = calcMap[item.id],
                                isStoreMode = isStoreMode,
                                onCheckedChange = { checked ->
                                    viewModel.toggleItemChecked(item.id, checked)
                                },
                                onClick = { onNavigateToEditItem(viewModel.listId, item.id) },
                                onDelete = {
                                    viewModel.deleteItem(item)
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Deleted ${item.name}",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.undoDelete()
                                        }
                                    }
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFinishTripDialog) {
        AlertDialog(
            onDismissRequest = { showFinishTripDialog = false },
            title = {
                Text(
                    text = "Finish Shopping Trip",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Recording ${checkedItems.size} purchased item(s) to Insights.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    OutlinedTextField(
                        value = tripStoreName,
                        onValueChange = { tripStoreName = it },
                        label = { Text("Store Name (optional)") },
                        placeholder = { Text("e.g. Trader Joe's, Costco") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (uncheckedItems.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = carryOverUnchecked,
                                onCheckedChange = { carryOverUnchecked = it }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Carry over ${uncheckedItems.size} unchecked item(s) to a new list",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.finishTrip(
                            storeName = tripStoreName,
                            carryOverUnchecked = carryOverUnchecked
                        ) { tripId ->
                            showFinishTripDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Trip completed and saved to Insights!")
                            }
                            if (carryOverUnchecked) {
                                onNavigateBack()
                            }
                        }
                    }
                ) {
                    Text("Finish Trip", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishTripDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

fun formatListShareText(
    listName: String,
    currencyCode: String,
    items: List<ListItem>,
    summary: ListCalculationSummary?
): String = com.grocerypal.util.ShareTextFormatter.formatListShareText(listName, currencyCode, items, summary)
