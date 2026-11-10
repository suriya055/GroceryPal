package com.grocerypal.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "grocerypal_user_preferences")

data class UserPreferences(
    val daysBeforeExpiryToNotify: Int = 3,
    val defaultCurrencyCode: String = "USD",
    val roundCashChangeInr: Boolean = false,
    val firstLaunchCompleted: Boolean = false
)

interface UserPreferencesRepository {
    object PreferencesKeys {
        val DAYS_BEFORE_EXPIRY = intPreferencesKey("days_before_expiry")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val ROUND_CASH_CHANGE_INR = booleanPreferencesKey("round_cash_change_inr")
        val FIRST_LAUNCH_COMPLETED = booleanPreferencesKey("first_launch_completed")
    }

    val userPreferencesFlow: Flow<UserPreferences>
    suspend fun updateDaysBeforeExpiry(days: Int)
    suspend fun updateDefaultCurrency(currencyCode: String)
    suspend fun updateRoundCashChangeInr(enabled: Boolean)
    suspend fun setFirstLaunchCompleted(completed: Boolean)
}

@Singleton
class UserPreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : UserPreferencesRepository {

    override val userPreferencesFlow: Flow<UserPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserPreferences(
                daysBeforeExpiryToNotify = preferences[UserPreferencesRepository.PreferencesKeys.DAYS_BEFORE_EXPIRY] ?: 3,
                defaultCurrencyCode = preferences[UserPreferencesRepository.PreferencesKeys.DEFAULT_CURRENCY] ?: "USD",
                roundCashChangeInr = preferences[UserPreferencesRepository.PreferencesKeys.ROUND_CASH_CHANGE_INR] ?: false,
                firstLaunchCompleted = preferences[UserPreferencesRepository.PreferencesKeys.FIRST_LAUNCH_COMPLETED] ?: false
            )
        }

    override suspend fun updateDaysBeforeExpiry(days: Int) {
        require(days in 0..30) { "Days must be between 0 and 30" }
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesRepository.PreferencesKeys.DAYS_BEFORE_EXPIRY] = days
        }
    }

    override suspend fun updateDefaultCurrency(currencyCode: String) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesRepository.PreferencesKeys.DEFAULT_CURRENCY] = currencyCode.trim().uppercase()
        }
    }

    override suspend fun updateRoundCashChangeInr(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesRepository.PreferencesKeys.ROUND_CASH_CHANGE_INR] = enabled
        }
    }

    override suspend fun setFirstLaunchCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[UserPreferencesRepository.PreferencesKeys.FIRST_LAUNCH_COMPLETED] = completed
        }
    }
}
