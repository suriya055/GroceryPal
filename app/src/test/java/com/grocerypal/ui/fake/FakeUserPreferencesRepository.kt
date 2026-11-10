package com.grocerypal.ui.fake

import com.grocerypal.data.preferences.UserPreferences
import com.grocerypal.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeUserPreferencesRepository(
    initialPreferences: UserPreferences = UserPreferences()
) : UserPreferencesRepository {

    private val _prefs = MutableStateFlow(initialPreferences)
    override val userPreferencesFlow: Flow<UserPreferences> = _prefs.asStateFlow()

    override suspend fun updateDaysBeforeExpiry(days: Int) {
        require(days in 0..30) { "Days must be between 0 and 30" }
        _prefs.value = _prefs.value.copy(daysBeforeExpiryToNotify = days)
    }

    override suspend fun updateDefaultCurrency(currencyCode: String) {
        _prefs.value = _prefs.value.copy(defaultCurrencyCode = currencyCode.trim().uppercase())
    }

    override suspend fun updateRoundCashChangeInr(enabled: Boolean) {
        _prefs.value = _prefs.value.copy(roundCashChangeInr = enabled)
    }

    override suspend fun setFirstLaunchCompleted(completed: Boolean) {
        _prefs.value = _prefs.value.copy(firstLaunchCompleted = completed)
    }
}
