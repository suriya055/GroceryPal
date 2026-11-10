package com.grocerypal.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.TaxMode
import com.grocerypal.core.engine.model.TaxSetting
import com.grocerypal.domain.model.ShoppingList
import java.math.BigDecimal
import java.util.UUID

@Composable
fun CreateListDialog(
    defaultCurrencyCode: String = "USD",
    onDismiss: () -> Unit,
    onConfirm: (ShoppingList) -> Unit
) {
    var listName by remember { mutableStateOf("") }
    var budgetText by remember { mutableStateOf("") }
    var taxRateText by remember { mutableStateOf("") }
    var taxMode by remember { mutableStateOf(TaxMode.TAX_EXCLUSIVE) }
    var currencyCode by remember(defaultCurrencyCode) { mutableStateOf(defaultCurrencyCode) }
    var nameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "New Shopping List",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = listName,
                    onValueChange = {
                        listName = it
                        if (it.isNotBlank()) nameError = false
                    },
                    label = { Text("List Name (e.g. Weekly Groceries)") },
                    isError = nameError,
                    supportingText = {
                        if (nameError) Text("List name cannot be empty")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it },
                    label = { Text("Budget (optional)") },
                    placeholder = { Text("e.g. 150.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = taxRateText,
                    onValueChange = { taxRateText = it },
                    label = { Text("Tax Rate % (optional)") },
                    placeholder = { Text("e.g. 8.25") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Tax Calculation Mode:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(modifier = Modifier.selectableGroup()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = (taxMode == TaxMode.TAX_EXCLUSIVE),
                                onClick = { taxMode = TaxMode.TAX_EXCLUSIVE },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (taxMode == TaxMode.TAX_EXCLUSIVE),
                            onClick = null
                        )
                        Spacer(modifier = Modifier.padding(start = 8.dp))
                        Text("Tax Exclusive (Added at checkout)")
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = (taxMode == TaxMode.TAX_INCLUSIVE),
                                onClick = { taxMode = TaxMode.TAX_INCLUSIVE },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (taxMode == TaxMode.TAX_INCLUSIVE),
                            onClick = null
                        )
                        Spacer(modifier = Modifier.padding(start = 8.dp))
                        Text("Tax Inclusive (VAT / GST embedded in price)")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (listName.isBlank()) {
                        nameError = true
                        return@TextButton
                    }

                    val budget = budgetText.trim().let {
                        if (it.isNotBlank()) {
                            try {
                                Money.of(it, currencyCode)
                            } catch (_: Exception) {
                                null
                            }
                        } else null
                    }

                    val taxRate = taxRateText.trim().let {
                        if (it.isNotBlank()) {
                            try {
                                BigDecimal(it)
                            } catch (_: Exception) {
                                BigDecimal.ZERO
                            }
                        } else BigDecimal.ZERO
                    }

                    val newList = ShoppingList(
                        id = UUID.randomUUID().toString(),
                        name = listName.trim(),
                        colorHex = "#2E7D32",
                        isArchived = false,
                        taxSetting = TaxSetting(mode = taxMode, defaultRatePercent = taxRate),
                        budget = budget,
                        currencyCode = currencyCode
                    )
                    onConfirm(newList)
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
