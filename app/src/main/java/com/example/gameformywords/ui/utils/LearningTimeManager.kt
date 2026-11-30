package com.example.gameformywords.ui.utils

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.example.gameformywords.ui.utils.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

object LearningTimeManager {
    private val TOTAL_TIME_KEY = longPreferencesKey("total_learning_time_seconds")
    private val LAST_STUDY_DATE_KEY = longPreferencesKey("last_study_date_millis")
    
    private val _totalTime = MutableStateFlow(0L)
    val totalTime: StateFlow<Long> = _totalTime.asStateFlow()

    private var sessionStartTime: Long = 0
    private var isSessionActive = false
    private val scope = CoroutineScope(Dispatchers.IO)

    /**
     * Initializes the manager and starts collecting the total time from DataStore.
     */
    fun initialize(context: Context) {
        scope.launch {
            context.dataStore.data.map { it[TOTAL_TIME_KEY] ?: 0L }.collect {
                Log.d("LearningTimeManager", "StateFlow updated with new total: $it seconds")
                _totalTime.value = it
            }
        }
    }

    /**
     * Starts a new learning session.
     */
    fun startSession() {
        if (!isSessionActive) {
            sessionStartTime = System.currentTimeMillis()
            isSessionActive = true
            Log.d("LearningTimeManager", "startSession() called. sessionStartTime: $sessionStartTime")
        }
    }

    /**
     * Stops the current learning session and adds the duration to the total time.
     */
    fun stopSession(context: Context) {
        if (isSessionActive) {
            val endTime = System.currentTimeMillis()
            val durationSeconds = (endTime - sessionStartTime) / 1000
            Log.d("LearningTimeManager", "stopSession() called. endTime: $endTime, durationSeconds: $durationSeconds")
            if (durationSeconds > 0) {
                updateTotalTime(context, durationSeconds)
            }
            isSessionActive = false
        }
    }

    private fun updateTotalTime(context: Context, additionalSeconds: Long) {
        scope.launch {
            context.dataStore.edit { preferences ->
                val current = preferences[TOTAL_TIME_KEY] ?: 0L
                val newValue = current + additionalSeconds
                Log.d("LearningTimeManager", "DataStore update: oldVal=$current, added=$additionalSeconds, newVal=$newValue")
                preferences[TOTAL_TIME_KEY] = newValue
                preferences[LAST_STUDY_DATE_KEY] = System.currentTimeMillis()
            }
            WeeklyActivityManager.recordActivity(context, additionalSeconds)
        }
    }

    fun getLastStudyDate(context: Context): kotlinx.coroutines.flow.Flow<Long> {
        return context.dataStore.data.map { it[LAST_STUDY_DATE_KEY] ?: 0L }
    }
}
