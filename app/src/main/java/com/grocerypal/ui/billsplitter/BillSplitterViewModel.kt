package com.grocerypal.ui.billsplitter

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.core.engine.calculator.GroceryCalculationEngine
import com.grocerypal.core.engine.calculator.ItemizedBillItem
import com.grocerypal.core.engine.calculator.ItemizedBillResult
import com.grocerypal.core.engine.model.BillSplitResult
import com.grocerypal.core.engine.model.Money
import com.grocerypal.domain.model.ListItem
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.domain.repository.ListItemRepository
import com.grocerypal.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

enum class BillSplitMode {
    EQUAL_SPLIT,
    SPLIT_BY_ITEMS
}

data class ParticipantInput(
    val id: String,
    val name: String
)

@HiltViewModel
class BillSplitterViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val shoppingListRepository: ShoppingListRepository,
    private val listItemRepository: ListItemRepository
) : ViewModel() {

    val listId: String = checkNotNull(savedStateHandle["listId"])

    var splitMode = MutableStateFlow(BillSplitMode.EQUAL_SPLIT)
    var equalPeopleCount = MutableStateFlow(2)
    var listDiscountInput = MutableStateFlow("")

    private val _shoppingList = MutableStateFlow<ShoppingList?>(null)
    val shoppingList: StateFlow<ShoppingList?> = _shoppingList.asStateFlow()

    private val _items = MutableStateFlow<List<ListItem>>(emptyList())
    val items: StateFlow<List<ListItem>> = _items.asStateFlow()

    private val _participants = MutableStateFlow<List<ParticipantInput>>(
        listOf(
            ParticipantInput(UUID.randomUUID().toString(), "Person 1"),
            ParticipantInput(UUID.randomUUID().toString(), "Person 2")
        )
    )
    val participants: StateFlow<List<ParticipantInput>> = _participants.asStateFlow()

    private val _itemAssignments = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val itemAssignments: StateFlow<Map<String, Set<String>>> = _itemAssignments.asStateFlow()

    private val _equalSplitResult = MutableStateFlow<BillSplitResult?>(null)
    val equalSplitResult: StateFlow<BillSplitResult?> = _equalSplitResult.asStateFlow()

    private val _itemizedSplitResult = MutableStateFlow<ItemizedBillResult?>(null)
    val itemizedSplitResult: StateFlow<ItemizedBillResult?> = _itemizedSplitResult.asStateFlow()

    init {
        viewModelScope.launch {
            _shoppingList.value = shoppingListRepository.getListByIdSync(listId)
            listItemRepository.getItemsForList(listId).collect { listItems ->
                _items.value = listItems
                recalculate()
            }
        }
    }

    fun setPeopleCount(count: Int) {
        if (count >= 1) {
            equalPeopleCount.value = count
            recalculate()
        }
    }

    fun addParticipant(name: String) {
        if (name.isNotBlank()) {
            val newList = _participants.value + ParticipantInput(UUID.randomUUID().toString(), name.trim())
            _participants.value = newList
            recalculate()
        }
    }

    fun removeParticipant(participantId: String) {
        if (_participants.value.size > 1) {
            _participants.value = _participants.value.filter { it.id != participantId }
            val updatedMap = _itemAssignments.value.mapValues { (_, assignedSet) ->
                assignedSet - participantId
            }
            _itemAssignments.value = updatedMap
            recalculate()
        }
    }

    fun toggleItemAssignment(itemId: String, participantId: String) {
        val currentMap = _itemAssignments.value.toMutableMap()
        val currentSet = currentMap.getOrDefault(itemId, emptySet()).toMutableSet()
        if (currentSet.contains(participantId)) {
            currentSet.remove(participantId)
        } else {
            currentSet.add(participantId)
        }
        currentMap[itemId] = currentSet
        _itemAssignments.value = currentMap
        recalculate()
    }

    fun setListDiscount(discount: String) {
        listDiscountInput.value = discount
        recalculate()
    }

    fun recalculate() {
        val list = _shoppingList.value ?: return
        val currentItems = _items.value
        val summary = GroceryCalculationEngine.calculateList(
            items = currentItems.map { it.toEngineItem() },
            taxSetting = list.taxSetting,
            budget = list.budget
        )

        val discountMoney = try {
            val d = BigDecimal(listDiscountInput.value.trim())
            if (d > BigDecimal.ZERO) Money.of(d, list.currencyCode) else null
        } catch (_: Exception) {
            null
        }

        // 1. Equal Split
        val totalToSplit = if (discountMoney != null) {
            val discountedSubtotal = (summary.subtotal - discountMoney).let {
                if (it.amount < BigDecimal.ZERO) Money.zero(list.currencyCode) else it
            }
            val taxRate = list.taxSetting.defaultRatePercent.divide(BigDecimal("100"), 4, java.math.RoundingMode.HALF_UP)
            val tax = (discountedSubtotal * taxRate).roundToDisplay()
            discountedSubtotal + tax
        } else {
            summary.grandTotal
        }

        _equalSplitResult.value = GroceryCalculationEngine.splitBill(
            total = totalToSplit,
            participantCount = equalPeopleCount.value
        )

        // 2. Itemized Split
        val billItems = summary.lineCalculations.mapNotNull { lineCalc ->
            val baseAmount = lineCalc.netBeforeTax ?: lineCalc.lineTotal
            if (lineCalc.isPriceMissing || baseAmount == null) return@mapNotNull null
            val item = currentItems.firstOrNull { it.id == lineCalc.itemId } ?: return@mapNotNull null
            val assigned = _itemAssignments.value.getOrDefault(item.id, emptySet()).toList()
            ItemizedBillItem(
                id = item.id,
                name = item.name,
                amount = baseAmount,
                assignedParticipantIds = assigned
            )
        }

        val participantsList = _participants.value.map { Pair(it.id, it.name) }
        _itemizedSplitResult.value = GroceryCalculationEngine.splitItemizedBill(
            items = billItems,
            participants = participantsList,
            listDiscount = discountMoney,
            taxRatePercent = list.taxSetting.defaultRatePercent
        )
    }
}
