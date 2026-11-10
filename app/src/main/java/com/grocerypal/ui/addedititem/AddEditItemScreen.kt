package com.grocerypal.ui.addedititem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.grocerypal.core.engine.model.UnitOfMeasure

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditItemScreen(
    viewModel: AddEditItemViewModel,
    onNavigateBack: () -> Unit
) {
    val itemName by viewModel.name.collectAsState()
    val itemQty by viewModel.quantity.collectAsState()
    val itemUnit by viewModel.quantityUnit.collectAsState()
    val itemPrice by viewModel.pricePerUnit.collectAsState()
    val pricingUnit by viewModel.pricingUnit.collectAsState()
    val selectedCatId by viewModel.selectedCategoryId.collectAsState()
    val itemNotes by viewModel.notes.collectAsState()

    val discountType by viewModel.discountType.collectAsState()
    val discountPercent by viewModel.discountPercent.collectAsState()
    val discountFixed by viewModel.discountFixedAmount.collectAsState()
    val buyX by viewModel.buyXQuantity.collectAsState()
    val getY by viewModel.getYFreeQuantity.collectAsState()
    val xCount by viewModel.xCount.collectAsState()
    val bundlePrice by viewModel.bundlePrice.collectAsState()

    val autocompleteNames by viewModel.autocompleteNames.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val priceTrend by viewModel.priceTrend.collectAsState()

    var nameError by remember { mutableStateOf(false) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }
    var pricingUnitDropdownExpanded by remember { mutableStateOf(false) }
    var autocompleteExpanded by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    if (showBarcodeScanner) {
        com.grocerypal.ui.barcode.BarcodeScannerDialog(
            onDismissRequest = { showBarcodeScanner = false },
            onBarcodeScanned = { barcode ->
                viewModel.onBarcodeScanned(barcode)
                showBarcodeScanner = false
            }
        )
    }

    val liveCalculation = viewModel.calculateLivePreview()

    val filteredSuggestions = remember(itemName, autocompleteNames) {
        if (itemName.isNotBlank() && autocompleteNames.isNotEmpty()) {
            autocompleteNames.filter {
                it.contains(itemName, ignoreCase = true) && !it.equals(itemName, ignoreCase = true)
            }.take(4)
        } else {
            emptyList()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (viewModel.itemId == null) "Add Item" else "Edit Item",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showBarcodeScanner = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan product barcode"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Item Name with autocomplete suggestions
            Column {
                OutlinedTextField(
                    value = itemName,
                    onValueChange = {
                        viewModel.onNameChanged(it)
                        if (it.isNotBlank()) nameError = false
                        autocompleteExpanded = true
                    },
                    label = { Text("Item Name *") },
                    placeholder = { Text("e.g. Organic Bananas") },
                    isError = nameError,
                    supportingText = {
                        if (nameError) Text("Item name is required")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Autocomplete Suggestions Chips
                if (filteredSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredSuggestions.forEach { suggestion ->
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        viewModel.name.value = suggestion
                                        autocompleteExpanded = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Quantity and Unit Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = itemQty,
                    onValueChange = { viewModel.quantity.value = it },
                    label = { Text("Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                // Unit Selector Dropdown
                ExposedDropdownMenuBox(
                    expanded = unitDropdownExpanded,
                    onExpandedChange = { unitDropdownExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = itemUnit.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Unit") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = unitDropdownExpanded,
                        onDismissRequest = { unitDropdownExpanded = false }
                    ) {
                        UnitOfMeasure.entries.forEach { u ->
                            DropdownMenuItem(
                                text = { Text("${u.displayName} (${u.symbol})") },
                                onClick = {
                                    viewModel.quantityUnit.value = u
                                    // Default pricing unit to match if same dimension
                                    viewModel.onPricingUnitChanged(u)
                                    unitDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Unit Price and Pricing Unit Row
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = itemPrice,
                        onValueChange = { viewModel.onPriceChanged(it) },
                        label = { Text("Price per unit") },
                        placeholder = { Text("e.g. 4.99") },
                        trailingIcon = {
                            IconButton(onClick = { showCalculator = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Calculate,
                                    contentDescription = "Open Calculator Keypad",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    // Pricing Unit Selector (e.g. Price per kg while buying in grams)
                    ExposedDropdownMenuBox(
                        expanded = pricingUnitDropdownExpanded,
                        onExpandedChange = { pricingUnitDropdownExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = "per ${pricingUnit.symbol}",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Priced Per") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pricingUnitDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = pricingUnitDropdownExpanded,
                            onDismissRequest = { pricingUnitDropdownExpanded = false }
                        ) {
                            UnitOfMeasure.entries.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text("per ${u.displayName} (${u.symbol})") },
                                    onClick = {
                                        viewModel.onPricingUnitChanged(u)
                                        pricingUnitDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Price Trend Badge vs Last Purchase
                priceTrend?.let { trend ->
                    val isHike = trend.direction == com.grocerypal.core.engine.calculator.PriceTrendDirection.INCREASE
                    val isDrop = trend.direction == com.grocerypal.core.engine.calculator.PriceTrendDirection.DECREASE
                    val badgeColor = when {
                        isHike -> MaterialTheme.colorScheme.error
                        isDrop -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = trend.formattedSummary,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = badgeColor
                        )
                    }
                }
            }

            // Category Picker
            Column {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val defaultCats = categories.ifEmpty {
                        listOf(
                            com.grocerypal.domain.model.Category("cat_general", "General"),
                            com.grocerypal.domain.model.Category("cat_produce", "Produce"),
                            com.grocerypal.domain.model.Category("cat_dairy", "Dairy & Eggs"),
                            com.grocerypal.domain.model.Category("cat_bakery", "Bakery"),
                            com.grocerypal.domain.model.Category("cat_meat", "Meat & Seafood"),
                            com.grocerypal.domain.model.Category("cat_pantry", "Pantry")
                        )
                    }

                    // Display category selector with first 4-5 chips or standard selection
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        defaultCats.chunked(3).forEach { rowCats ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowCats.forEach { cat ->
                                    FilterChip(
                                        selected = (selectedCatId == cat.id),
                                        onClick = {
                                            viewModel.selectedCategoryId.value = cat.id
                                            viewModel.selectedCategoryName.value = cat.name
                                        },
                                        label = { Text(cat.name) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Discount / Promotional Offer Section
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Discount / Deal",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = discountType == DiscountTypeOption.NONE,
                            onClick = { viewModel.discountType.value = DiscountTypeOption.NONE },
                            label = { Text("None") }
                        )
                        FilterChip(
                            selected = discountType == DiscountTypeOption.PERCENTAGE,
                            onClick = { viewModel.discountType.value = DiscountTypeOption.PERCENTAGE },
                            label = { Text("% Off") }
                        )
                        FilterChip(
                            selected = discountType == DiscountTypeOption.FIXED_AMOUNT,
                            onClick = { viewModel.discountType.value = DiscountTypeOption.FIXED_AMOUNT },
                            label = { Text("$ Off") }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = discountType == DiscountTypeOption.BUY_X_GET_Y,
                            onClick = { viewModel.discountType.value = DiscountTypeOption.BUY_X_GET_Y },
                            label = { Text("Buy X Get Y Free") }
                        )
                        FilterChip(
                            selected = discountType == DiscountTypeOption.X_FOR_FIXED_PRICE,
                            onClick = { viewModel.discountType.value = DiscountTypeOption.X_FOR_FIXED_PRICE },
                            label = { Text("X for $") }
                        )
                    }

                    // Dynamic discount input fields
                    AnimatedVisibility(visible = discountType == DiscountTypeOption.PERCENTAGE) {
                        OutlinedTextField(
                            value = discountPercent,
                            onValueChange = { viewModel.discountPercent.value = it },
                            label = { Text("Discount Percentage (%)") },
                            placeholder = { Text("e.g. 15 for 15% off") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    AnimatedVisibility(visible = discountType == DiscountTypeOption.FIXED_AMOUNT) {
                        OutlinedTextField(
                            value = discountFixed,
                            onValueChange = { viewModel.discountFixedAmount.value = it },
                            label = { Text("Discount Amount ($)") },
                            placeholder = { Text("e.g. 2.00 off") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    AnimatedVisibility(visible = discountType == DiscountTypeOption.BUY_X_GET_Y) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = buyX,
                                onValueChange = { viewModel.buyXQuantity.value = it },
                                label = { Text("Buy Qty") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = getY,
                                onValueChange = { viewModel.getYFreeQuantity.value = it },
                                label = { Text("Get Free Qty") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    AnimatedVisibility(visible = discountType == DiscountTypeOption.X_FOR_FIXED_PRICE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = xCount,
                                onValueChange = { viewModel.xCount.value = it },
                                label = { Text("Items Qty (X)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = bundlePrice,
                                onValueChange = { viewModel.bundlePrice.value = it },
                                label = { Text("Bundle Price ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Notes field
            OutlinedTextField(
                value = itemNotes,
                onValueChange = { viewModel.notes.value = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("e.g. Look for organic green bunch") },
                modifier = Modifier.fillMaxWidth()
            )

            // Live Calculation Preview Card
            val previewTotal = liveCalculation?.lineTotal
            if (liveCalculation != null && previewTotal != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Live Line Total:",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = previewTotal.format(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        if (liveCalculation.discountAmount.toMinorUnits() > 0) {
                            Text(
                                text = "Savings: -${liveCalculation.discountAmount.format()}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        liveCalculation.effectivePricePerStandardUnit?.let { stdPrice ->
                            Text(
                                text = "Standard unit comparison: ${stdPrice.format()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Save Button
            Button(
                onClick = {
                    if (itemName.isBlank()) {
                        nameError = true
                        return@Button
                    }
                    viewModel.saveItem(onComplete = onNavigateBack)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (viewModel.itemId == null) "Add to List" else "Save Changes",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showCalculator) {
        com.grocerypal.ui.common.PriceKeypadDialog(
            initialValue = itemPrice,
            onDismiss = { showCalculator = false },
            onApply = { evaluatedPrice ->
                viewModel.onPriceChanged(evaluatedPrice.stripTrailingZeros().toPlainString())
                showCalculator = false
            }
        )
    }
}
