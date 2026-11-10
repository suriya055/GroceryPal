package com.grocerypal.ui.addedititem

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.core.engine.calculator.GroceryCalculationEngine
import com.grocerypal.core.engine.model.DiscountRule
import com.grocerypal.core.engine.model.EngineItem
import com.grocerypal.core.engine.model.LineItemCalculation
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.Category
import com.grocerypal.domain.model.ListItem
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.domain.repository.ListItemRepository
import com.grocerypal.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

enum class DiscountTypeOption {
    NONE,
    PERCENTAGE,
    FIXED_AMOUNT,
    BUY_X_GET_Y,
    X_FOR_FIXED_PRICE
}

@HiltViewModel
class AddEditItemViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val listItemRepository: ListItemRepository,
    private val shoppingListRepository: ShoppingListRepository
) : ViewModel() {

    val listId: String = checkNotNull(savedStateHandle["listId"])
    val itemId: String? = savedStateHandle["itemId"]

    var name = MutableStateFlow("")
    var quantity = MutableStateFlow("1")
    var quantityUnit = MutableStateFlow(UnitOfMeasure.PIECE)
    var pricePerUnit = MutableStateFlow("")
    var pricingUnit = MutableStateFlow(UnitOfMeasure.PIECE)
    var selectedCategoryId = MutableStateFlow("cat_general")
    var selectedCategoryName = MutableStateFlow("General")
    var notes = MutableStateFlow("")

    // Discount options
    var discountType = MutableStateFlow(DiscountTypeOption.NONE)
    var discountPercent = MutableStateFlow("")
    var discountFixedAmount = MutableStateFlow("")
    var buyXQuantity = MutableStateFlow("2")
    var getYFreeQuantity = MutableStateFlow("1")
    var xCount = MutableStateFlow("3")
    var bundlePrice = MutableStateFlow("")

    private val _lastPurchasePrice = MutableStateFlow<Money?>(null)
    val lastPurchasePrice: StateFlow<Money?> = _lastPurchasePrice.asStateFlow()

    private val _lastPurchaseUnit = MutableStateFlow<UnitOfMeasure?>(null)
    val lastPurchaseUnit: StateFlow<UnitOfMeasure?> = _lastPurchaseUnit.asStateFlow()

    private val _priceTrend = MutableStateFlow<com.grocerypal.core.engine.calculator.PriceTrendResult?>(null)
    val priceTrend: StateFlow<com.grocerypal.core.engine.calculator.PriceTrendResult?> = _priceTrend.asStateFlow()

    private val _isSaved = MutableStateFlow(false)
    val isSaved: StateFlow<Boolean> = _isSaved.asStateFlow()

    private val _currentList = MutableStateFlow<ShoppingList?>(null)
    private var existingItem: ListItem? = null

    val autocompleteNames: StateFlow<List<String>> = listItemRepository.getAutocompleteItemNames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = listItemRepository.getCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            _currentList.value = shoppingListRepository.getListByIdSync(listId)

            if (itemId != null) {
                val existing = listItemRepository.getItemById(itemId)
                if (existing != null) {
                    existingItem = existing
                    name.value = existing.name
                    quantity.value = existing.quantity.stripTrailingZeros().toPlainString()
                    quantityUnit.value = existing.quantityUnit
                    pricePerUnit.value = existing.pricePerUnit?.amount?.stripTrailingZeros()?.toPlainString() ?: ""
                    pricingUnit.value = existing.pricingUnit
                    selectedCategoryId.value = existing.categoryId
                    selectedCategoryName.value = existing.categoryName
                    notes.value = existing.notes

                    when (val d = existing.discount) {
                        is DiscountRule.None -> discountType.value = DiscountTypeOption.NONE
                        is DiscountRule.Percentage -> {
                            discountType.value = DiscountTypeOption.PERCENTAGE
                            discountPercent.value = d.percentage.toPlainString()
                        }
                        is DiscountRule.FixedAmount -> {
                            discountType.value = DiscountTypeOption.FIXED_AMOUNT
                            discountFixedAmount.value = d.amount.amount.toPlainString()
                        }
                        is DiscountRule.BuyXGetYFree -> {
                            discountType.value = DiscountTypeOption.BUY_X_GET_Y
                            buyXQuantity.value = d.buyQuantity.toString()
                            getYFreeQuantity.value = d.freeQuantity.toString()
                        }
                        is DiscountRule.XForFixedPrice -> {
                            discountType.value = DiscountTypeOption.X_FOR_FIXED_PRICE
                            xCount.value = d.quantity.toString()
                            bundlePrice.value = d.bundlePrice.amount.toPlainString()
                        }
                    }
                }
            }

            checkPriceTrend()
        }
    }

    fun onNameChanged(newName: String) {
        name.value = newName
        viewModelScope.launch {
            checkPriceTrend()
        }
    }

    fun onBarcodeScanned(code: String) {
        viewModelScope.launch {
            val matchingName = listItemRepository.findItemNameByBarcode(code)
            if (matchingName != null && name.value.isBlank()) {
                name.value = matchingName
                checkPriceTrend()
            }
            if (notes.value.isBlank()) {
                notes.value = "Barcode: $code"
            } else if (!notes.value.contains(code)) {
                notes.value = "${notes.value}\nBarcode: $code".trim()
            }
        }
    }

    fun onPriceChanged(newPrice: String) {
        pricePerUnit.value = newPrice
        viewModelScope.launch {
            updatePriceTrend()
        }
    }

    fun onPricingUnitChanged(newUnit: UnitOfMeasure) {
        pricingUnit.value = newUnit
        viewModelScope.launch {
            updatePriceTrend()
        }
    }

    private suspend fun checkPriceTrend() {
        val currentName = name.value.trim()
        if (currentName.isBlank()) {
            _lastPurchasePrice.value = null
            _lastPurchaseUnit.value = null
            _priceTrend.value = null
            return
        }

        val currency = _currentList.value?.currencyCode ?: Money.DEFAULT_CURRENCY_CODE
        val previousRecord = listItemRepository.getLatestPriceRecord(currentName, itemId, currency)
        _lastPurchasePrice.value = previousRecord?.first
        _lastPurchaseUnit.value = previousRecord?.second
        updatePriceTrend()
    }

    private fun updatePriceTrend() {
        val previousPrice = _lastPurchasePrice.value ?: run {
            _priceTrend.value = null
            return
        }
        val previousUnit = _lastPurchaseUnit.value ?: run {
            _priceTrend.value = null
            return
        }
        val currency = previousPrice.currencyCode
        val current = pricePerUnit.value.trim().let {
            try {
                if (it.isNotBlank()) Money.of(it, currency) else null
            } catch (_: Exception) {
                null
            }
        } ?: run {
            _priceTrend.value = null
            return
        }

        _priceTrend.value = com.grocerypal.core.engine.calculator.PriceTrendCalculator.computeWithUnits(
            currentPrice = current,
            currentUnit = pricingUnit.value,
            previousPrice = previousPrice,
            previousUnit = previousUnit
        )
    }

    fun calculateLivePreview(): LineItemCalculation? {
        val qty = try {
            val parsed = BigDecimal(quantity.value.trim())
            if (parsed > BigDecimal.ZERO) parsed else return null
        } catch (_: Exception) {
            return null
        }

        val currency = _currentList.value?.currencyCode ?: Money.DEFAULT_CURRENCY_CODE
        val price = pricePerUnit.value.trim().let {
            if (it.isNotBlank()) {
                try {
                    Money.of(it, currency)
                } catch (_: Exception) {
                    null
                }
            } else null
        }

        val discountRule = buildDiscountRule(currency)

        val engineItem = EngineItem(
            id = itemId ?: "preview",
            name = name.value.ifBlank { "Item" },
            quantity = qty,
            quantityUnit = quantityUnit.value,
            pricePerUnit = price,
            pricingUnit = pricingUnit.value,
            discount = discountRule,
            category = selectedCategoryName.value
        )

        return GroceryCalculationEngine.calculateLineItem(
            item = engineItem,
            taxSetting = _currentList.value?.taxSetting ?: com.grocerypal.core.engine.model.TaxSetting()
        )
    }

    private fun buildDiscountRule(currency: String): DiscountRule {
        return when (discountType.value) {
            DiscountTypeOption.NONE -> DiscountRule.None
            DiscountTypeOption.PERCENTAGE -> {
                try {
                    val p = BigDecimal(discountPercent.value.trim())
                    DiscountRule.Percentage(p)
                } catch (_: Exception) {
                    DiscountRule.None
                }
            }
            DiscountTypeOption.FIXED_AMOUNT -> {
                try {
                    val m = Money.of(discountFixedAmount.value.trim(), currency)
                    DiscountRule.FixedAmount(m)
                } catch (_: Exception) {
                    DiscountRule.None
                }
            }
            DiscountTypeOption.BUY_X_GET_Y -> {
                try {
                    val buy = buyXQuantity.value.trim().toInt()
                    val free = getYFreeQuantity.value.trim().toInt()
                    DiscountRule.BuyXGetYFree(buy, free)
                } catch (_: Exception) {
                    DiscountRule.None
                }
            }
            DiscountTypeOption.X_FOR_FIXED_PRICE -> {
                try {
                    val count = xCount.value.trim().toInt()
                    val bundle = Money.of(bundlePrice.value.trim(), currency)
                    DiscountRule.XForFixedPrice(count, bundle)
                } catch (_: Exception) {
                    DiscountRule.None
                }
            }
        }
    }

    fun saveItem(onComplete: () -> Unit) {
        if (name.value.isBlank()) return

        val qty = try {
            val p = BigDecimal(quantity.value.trim())
            if (p > BigDecimal.ZERO) p else BigDecimal.ONE
        } catch (_: Exception) {
            BigDecimal.ONE
        }

        val currency = _currentList.value?.currencyCode ?: Money.DEFAULT_CURRENCY_CODE
        val price = pricePerUnit.value.trim().let {
            if (it.isNotBlank()) {
                try {
                    Money.of(it, currency)
                } catch (_: Exception) {
                    null
                }
            } else null
        }

        val discount = buildDiscountRule(currency)

        val itemToSave = ListItem(
            id = itemId ?: UUID.randomUUID().toString(),
            listId = listId,
            name = name.value.trim(),
            quantity = qty,
            quantityUnit = quantityUnit.value,
            pricePerUnit = price,
            pricingUnit = pricingUnit.value,
            categoryId = selectedCategoryId.value,
            categoryName = selectedCategoryName.value,
            notes = notes.value.trim(),
            isChecked = existingItem?.isChecked ?: false,
            discount = discount,
            taxRateOverride = existingItem?.taxRateOverride,
            sortOrder = existingItem?.sortOrder ?: 0,
            createdAt = existingItem?.createdAt ?: System.currentTimeMillis()
        )

        viewModelScope.launch {
            listItemRepository.saveItem(itemToSave)
            _isSaved.value = true
            onComplete()
        }
    }
}
