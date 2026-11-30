package com.example.gameformywords.ui.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "statistics_prefs")

class StatisticsAnimationManager(private val context: Context) {

    companion object {
        private val ANIMATION_TIMESTAMP_KEY = longPreferencesKey("animation_timestamp")
        private const val ANIMATION_COOLDOWN_MILLIS = 0 // تم التعطيل للتجربة
    }

    suspend fun shouldPlayAnimations(): Boolean {
        val lastTimestamp = context.dataStore.data.map { preferences ->
            preferences[ANIMATION_TIMESTAMP_KEY] ?: 0L
        }.first()
        
        val currentTime = System.currentTimeMillis()
        return (currentTime - lastTimestamp) > ANIMATION_COOLDOWN_MILLIS
    }

    suspend fun getLastDisplayedValue(key: String): Int {
        val prefKey = intPreferencesKey("display_value_$key")
        return context.dataStore.data.map { preferences ->
            preferences[prefKey] ?: 0
        }.first()
    }

    suspend fun saveDisplayedValue(key: String, value: Int) {
        val prefKey = intPreferencesKey("display_value_$key")
        context.dataStore.edit { preferences ->
            preferences[prefKey] = value
        }
    }

    suspend fun saveAnimationTimestamp() {
        context.dataStore.edit { preferences ->
            preferences[ANIMATION_TIMESTAMP_KEY] = System.currentTimeMillis()
        }
    }
}
