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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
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
    onNavigateToChangeCalculator: (String, String) -> Unit = { _, _ -> }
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

    val uncheckedItems = remember(items) { items.filter { !it.isChecked } }
    val checkedItems = remember(items) { items.filter { it.isChecked } }

    val calcMap = remember(calculationSummary) {
        calculationSummary?.lineCalculations?.associateBy { it.itemId } ?: emptyMap()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = shoppingList?.name ?: "Shopping List",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        shoppingList?.taxSetting?.let { tax ->
                            Text(
                                text = "Mode: ${tax.mode.name.replace('_', ' ')} (${tax.defaultRatePercent}% tax)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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

                    IconButton(onClick = { onNavigateToBillSplitter(viewModel.listId) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.CallSplit,
                            contentDescription = "Split Bill",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            val grandTotal = calculationSummary?.grandTotal?.amount?.stripTrailingZeros()?.toPlainString() ?: "0.00"
                            val currency = shoppingList?.currencyCode ?: "USD"
                            onNavigateToChangeCalculator(grandTotal, currency)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payments,
                            contentDescription = "Change Calculator",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = { viewModel.toggleStoreMode() }) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = if (isStoreMode) "Exit store mode" else "Enter store mode",
                            tint = if (isStoreMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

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
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share list",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (checkedItems.isNotEmpty()) {
                        IconButton(onClick = { showFinishTripDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Finish Trip",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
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
                        ) {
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
