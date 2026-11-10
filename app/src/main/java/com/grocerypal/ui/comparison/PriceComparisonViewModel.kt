package com.grocerypal.ui.comparison

import androidx.lifecycle.ViewModel
import com.grocerypal.core.engine.calculator.ComparisonResult
import com.grocerypal.core.engine.calculator.ProductCandidate
import com.grocerypal.core.engine.calculator.ProductComparisonEngine
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

data class ProductDraft(
    val id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var quantity: String = "1",
    var unit: UnitOfMeasure = UnitOfMeasure.KILOGRAM,
    var price: String = ""
)

@HiltViewModel
class PriceComparisonViewModel @Inject constructor() : ViewModel() {

    private val _products = MutableStateFlow(
        listOf(
            ProductDraft(name = "Product A", quantity = "500", unit = UnitOfMeasure.GRAM, price = "4.00"),
            ProductDraft(name = "Product B", quantity = "1", unit = UnitOfMeasure.KILOGRAM, price = "7.50")
        )
    )
    val products: StateFlow<List<ProductDraft>> = _products.asStateFlow()

    private val _comparisonResult = MutableStateFlow<ComparisonResult?>(null)
    val comparisonResult: StateFlow<ComparisonResult?> = _comparisonResult.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun addProduct() {
        if (_products.value.size < 5) {
            val nextLetter = ('A' + _products.value.size).toString()
            _products.value = _products.value + ProductDraft(name = "Product $nextLetter")
        }
    }

    fun removeProduct(id: String) {
        if (_products.value.size > 2) {
            _products.value = _products.value.filter { it.id != id }
            runComparison()
        }
    }

    fun updateProduct(id: String, transform: (ProductDraft) -> ProductDraft) {
        _products.value = _products.value.map {
            if (it.id == id) transform(it) else it
        }
    }

    fun runComparison(currencyCode: String = "USD") {
        _errorMessage.value = null
        val drafts = _products.value

        val candidates = mutableListOf<ProductCandidate>()
        for (draft in drafts) {
            if (draft.name.isBlank()) {
                _errorMessage.value = "All products must have a name."
                return
            }
            val qty = try {
                val q = BigDecimal(draft.quantity.trim())
                if (q <= BigDecimal.ZERO) {
                    _errorMessage.value = "Quantities must be strictly greater than 0."
                    return
                }
                q
            } catch (_: Exception) {
                _errorMessage.value = "Invalid quantity for '${draft.name}'."
                return
            }

            val price = try {
                if (draft.price.isBlank()) {
                    _errorMessage.value = "Enter a price for '${draft.name}'."
                    return
                }
                Money.of(draft.price.trim(), currencyCode)
            } catch (_: Exception) {
                _errorMessage.value = "Invalid price for '${draft.name}'."
                return
            }

            candidates.add(
                ProductCandidate(
                    id = draft.id,
                    name = draft.name.trim(),
                    quantity = qty,
                    unit = draft.unit,
                    price = price
                )
            )
        }

        try {
            _comparisonResult.value = ProductComparisonEngine.compare(candidates)
        } catch (e: Exception) {
            _comparisonResult.value = null
            _errorMessage.value = e.message ?: "Failed to compare products."
        }
    }
}
