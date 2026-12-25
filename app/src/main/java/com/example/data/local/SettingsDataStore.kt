package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.MonthlyDaysBasis
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "register_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val WEEKLY_DAYS_BASIS = intPreferencesKey("weekly_days_basis")
        val MONTHLY_DAYS_BASIS = stringPreferencesKey("monthly_days_basis")
        val WEEKLY_OFF_PAID = booleanPreferencesKey("weekly_off_paid")
        val HOLIDAY_PAID = booleanPreferencesKey("holiday_paid")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "₹",
            weeklyDaysBasis = prefs[Keys.WEEKLY_DAYS_BASIS]?.takeIf { it == 6 || it == 7 } ?: 6,
            monthlyDaysBasis = prefs[Keys.MONTHLY_DAYS_BASIS]?.let {
                runCatching { MonthlyDaysBasis.valueOf(it) }.getOrNull()
            } ?: MonthlyDaysBasis.MONTH_DAYS,
            weeklyOffPaid = prefs[Keys.WEEKLY_OFF_PAID] ?: true,
            holidayPaid = prefs[Keys.HOLIDAY_PAID] ?: true
        )
    }

    suspend fun getCurrent(): AppSettings = settingsFlow.first()

    suspend fun update(settings: AppSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.CURRENCY_SYMBOL] = settings.currencySymbol
            prefs[Keys.WEEKLY_DAYS_BASIS] = settings.weeklyDaysBasis
            prefs[Keys.MONTHLY_DAYS_BASIS] = settings.monthlyDaysBasis.name
            prefs[Keys.WEEKLY_OFF_PAID] = settings.weeklyOffPaid
            prefs[Keys.HOLIDAY_PAID] = settings.holidayPaid
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.settingsDataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setWeeklyDaysBasis(days: Int) {
        context.settingsDataStore.edit { it[Keys.WEEKLY_DAYS_BASIS] = if (days == 7) 7 else 6 }
    }

    suspend fun setMonthlyDaysBasis(basis: MonthlyDaysBasis) {
        context.settingsDataStore.edit { it[Keys.MONTHLY_DAYS_BASIS] = basis.name }
    }

    suspend fun setWeeklyOffPaid(paid: Boolean) {
        context.settingsDataStore.edit { it[Keys.WEEKLY_OFF_PAID] = paid }
    }

    suspend fun setHolidayPaid(paid: Boolean) {
        context.settingsDataStore.edit { it[Keys.HOLIDAY_PAID] = paid }
    }
}
