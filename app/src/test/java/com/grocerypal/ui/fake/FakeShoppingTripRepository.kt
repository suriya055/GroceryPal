package com.grocerypal.ui.fake

import com.grocerypal.domain.model.CategorySpend
import com.grocerypal.domain.model.ItemPriceHistoryPoint
import com.grocerypal.domain.model.MonthlySpend
import com.grocerypal.domain.model.ShoppingTrip
import com.grocerypal.domain.repository.ShoppingTripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class FakeShoppingTripRepository : ShoppingTripRepository {

    private val tripsFlow = MutableStateFlow<List<ShoppingTrip>>(emptyList())
    var lastFinishedTripId: String? = null
    var lastFinishedStoreName: String? = null
    var lastCarryOverUnchecked: Boolean? = null

    override suspend fun finishTrip(
        listId: String,
        storeName: String?,
        carryOverUnchecked: Boolean,
        newListName: String?
    ): String {
        val tripId = "trip-${UUID.randomUUID()}"
        lastFinishedTripId = tripId
        lastFinishedStoreName = storeName
        lastCarryOverUnchecked = carryOverUnchecked
        return tripId
    }

    override fun getAllTrips(): Flow<List<ShoppingTrip>> = tripsFlow.asStateFlow()

    override suspend fun getTripById(tripId: String): ShoppingTrip? =
        tripsFlow.value.firstOrNull { it.id == tripId }

    override fun getMonthlySpending(): Flow<List<MonthlySpend>> =
        MutableStateFlow(emptyList())

    override fun getCategorySpending(): Flow<List<CategorySpend>> =
        MutableStateFlow(emptyList())

    override fun getPriceHistoryForItem(itemName: String): Flow<List<ItemPriceHistoryPoint>> =
        MutableStateFlow(emptyList())

    override fun getTotalUnpricedItemsCount(): Flow<Int> =
        MutableStateFlow(0)
}
