package com.grocerypal.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grocerypal.data.preferences.UserPreferences
import com.grocerypal.data.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            UserPreferences()
        )

    fun updateDaysBeforeExpiry(days: Int) {
        viewModelScope.launch {
            preferencesRepository.updateDaysBeforeExpiry(days)
        }
    }

    fun updateDefaultCurrency(currency: String) {
        viewModelScope.launch {
            preferencesRepository.updateDefaultCurrency(currency)
        }
    }

    fun updateRoundCashChangeInr(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateRoundCashChangeInr(enabled)
        }
    }
}
