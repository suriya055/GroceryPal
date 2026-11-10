package com.grocerypal.ui.change

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.core.engine.calculator.ChangeCalculator
import com.grocerypal.core.engine.calculator.ChangeResult
import com.grocerypal.core.engine.model.Money
import com.grocerypal.data.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

@HiltViewModel
class ChangeCalculatorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val preferencesRepository: UserPreferencesRepository? = null
) : ViewModel() {

    private val initialTotal: String? = savedStateHandle["totalAmount"]
    private val currencyCode: String = savedStateHandle["currencyCode"] ?: Money.DEFAULT_CURRENCY_CODE

    var totalDueInput = MutableStateFlow(initialTotal ?: "25.00")
    var amountPaidInput = MutableStateFlow("30.00")

    private val _changeResult = MutableStateFlow<ChangeResult?>(null)
    val changeResult: StateFlow<ChangeResult?> = _changeResult.asStateFlow()

    private val _suggestedAmounts = MutableStateFlow<List<Money>>(emptyList())
    val suggestedAmounts: StateFlow<List<Money>> = _suggestedAmounts.asStateFlow()

    private var roundCashChangeInr: Boolean = false

    init {
        recalculate()
        preferencesRepository?.let { repo ->
            viewModelScope.launch {
                repo.userPreferencesFlow.collect { prefs ->
                    roundCashChangeInr = prefs.roundCashChangeInr
                    recalculate()
                }
            }
        }
    }

    fun onTotalChanged(newTotal: String) {
        totalDueInput.value = newTotal
        recalculate()
    }

    fun onPaidChanged(newPaid: String) {
        amountPaidInput.value = newPaid
        recalculate()
    }

    fun selectSuggestedAmount(suggested: Money) {
        amountPaidInput.value = suggested.amount.stripTrailingZeros().toPlainString()
        recalculate()
    }

    private fun recalculate() {
        val total = try {
            val t = BigDecimal(totalDueInput.value.trim())
            if (t >= BigDecimal.ZERO) Money.of(t, currencyCode) else null
        } catch (_: Exception) {
            null
        }

        val paid = try {
            val p = BigDecimal(amountPaidInput.value.trim())
            if (p >= BigDecimal.ZERO) Money.of(p, currencyCode) else null
        } catch (_: Exception) {
            null
        }

        if (total != null) {
            _suggestedAmounts.value = ChangeCalculator.getSuggestedAmounts(total)
        } else {
            _suggestedAmounts.value = emptyList()
        }

        if (total != null && paid != null) {
            val shouldRound = currencyCode.uppercase() == "INR" && roundCashChangeInr
            _changeResult.value = ChangeCalculator.calculate(
                amountPaid = paid,
                totalDue = total,
                roundToNearestWhole = shouldRound
            )
        } else {
            _changeResult.value = null
        }
    }
}
