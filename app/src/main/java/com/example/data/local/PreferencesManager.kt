package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tradePrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "tradesutra_prefs")

data class UserPreferences(
    val hasSeenOnboarding: Boolean = false,
    val startingCapitalInr: Double = 0.0,
    val dailyLossLimitInr: Double = 0.0,
    val maxTradesPerDay: Int = 0,
    val defaultBrokeragePerOrder: Double = 20.0
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")
        val STARTING_CAPITAL = doublePreferencesKey("starting_capital_inr")
        val DAILY_LOSS_LIMIT = doublePreferencesKey("daily_loss_limit_inr")
        val MAX_TRADES_PER_DAY = intPreferencesKey("max_trades_per_day")
        val DEFAULT_BROKERAGE = doublePreferencesKey("default_brokerage_per_order")
    }

    val preferencesFlow: Flow<UserPreferences> = context.tradePrefsDataStore.data.map { prefs ->
        UserPreferences(
            hasSeenOnboarding = prefs[Keys.HAS_SEEN_ONBOARDING] ?: false,
            startingCapitalInr = prefs[Keys.STARTING_CAPITAL] ?: 0.0,
            dailyLossLimitInr = prefs[Keys.DAILY_LOSS_LIMIT] ?: 0.0,
            maxTradesPerDay = prefs[Keys.MAX_TRADES_PER_DAY] ?: 0,
            defaultBrokeragePerOrder = prefs[Keys.DEFAULT_BROKERAGE] ?: 20.0
        )
    }

    suspend fun completeOnboarding(startingCapital: Double) {
        context.tradePrefsDataStore.edit {
            it[Keys.HAS_SEEN_ONBOARDING] = true
            it[Keys.STARTING_CAPITAL] = startingCapital.coerceAtLeast(0.0)
        }
    }

    suspend fun resetOnboarding() {
        context.tradePrefsDataStore.edit {
            it[Keys.HAS_SEEN_ONBOARDING] = false
        }
    }

    suspend fun updateAccountSettings(
        startingCapital: Double,
        dailyLossLimit: Double,
        maxTradesPerDay: Int,
        defaultBrokerage: Double
    ) {
        context.tradePrefsDataStore.edit {
            it[Keys.STARTING_CAPITAL] = startingCapital.coerceAtLeast(0.0)
            it[Keys.DAILY_LOSS_LIMIT] = dailyLossLimit.coerceAtLeast(0.0)
            it[Keys.MAX_TRADES_PER_DAY] = maxTradesPerDay.coerceAtLeast(0)
            it[Keys.DEFAULT_BROKERAGE] = defaultBrokerage.coerceAtLeast(0.0)
        }
    }

    suspend fun resetFinancials() {
        context.tradePrefsDataStore.edit {
            it[Keys.STARTING_CAPITAL] = 0.0
            it[Keys.DAILY_LOSS_LIMIT] = 0.0
            it[Keys.MAX_TRADES_PER_DAY] = 0
        }
    }
}
