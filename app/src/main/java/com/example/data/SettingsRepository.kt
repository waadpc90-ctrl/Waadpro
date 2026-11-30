package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.wadeSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "wade_pro_settings")

class SettingsRepository(private val context: Context) {
    private val keyCurrency = stringPreferencesKey("currency")
    private val keyWaste = intPreferencesKey("waste_percent")
    private val keySunMode = booleanPreferencesKey("sun_mode")
    private val keyAudio = booleanPreferencesKey("audio_enabled")

    val settingsFlow: Flow<AppSettings> = context.applicationContext.wadeSettingsDataStore.data.map { prefs ->
        AppSettings(
            currency = prefs[keyCurrency] ?: "IQD",
            wastePercent = (prefs[keyWaste] ?: 5).coerceIn(0, 20),
            sunMode = prefs[keySunMode] ?: false,
            audioEnabled = prefs[keyAudio] ?: true
        )
    }

    suspend fun setCurrency(currency: String) {
        val safeCurrency = if (currency == "USD") "USD" else "IQD"
        context.applicationContext.wadeSettingsDataStore.edit { it[keyCurrency] = safeCurrency }
    }

    suspend fun setWastePercent(percent: Int) {
        context.applicationContext.wadeSettingsDataStore.edit { it[keyWaste] = percent.coerceIn(0, 20) }
    }

    suspend fun toggleSunMode(enabled: Boolean) {
        context.applicationContext.wadeSettingsDataStore.edit { it[keySunMode] = enabled }
    }

    suspend fun toggleAudio(enabled: Boolean) {
        context.applicationContext.wadeSettingsDataStore.edit { it[keyAudio] = enabled }
    }
}
