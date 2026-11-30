package com.example.gameformywords.ui.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

object StreakManager {
    private val CURRENT_STREAK_KEY = intPreferencesKey("current_streak")
    private val LONGEST_STREAK_KEY = intPreferencesKey("longest_streak")
    private val LAST_LEARNING_DATE_KEY = stringPreferencesKey("last_learning_date")

    private val _streak = MutableStateFlow(0)
    val streakFlow: StateFlow<Int> = _streak.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.IO)
    private var isInitialized = false

    fun initialize(context: Context) {
        if (isInitialized) return
        isInitialized = true
        scope.launch {
            context.dataStore.data.map { prefs ->
                val current = prefs[CURRENT_STREAK_KEY] ?: 0
                val lastDate = prefs[LAST_LEARNING_DATE_KEY] ?: ""
                
                if (lastDate.isNotEmpty() && isStreakBroken(lastDate)) {
                    // Reset current streak in DataStore if it's broken
                    resetStreak(context)
                    0
                } else {
                    current
                }
            }.collect {
                _streak.value = it
            }
        }
    }

    private fun isStreakBroken(lastDate: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val last = sdf.parse(lastDate) ?: return true
            val today = Calendar.getInstance()
            
            val lastCal = Calendar.getInstance().apply { time = last }
            val yesterday = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            
            // Streak is NOT broken if last learning was today or yesterday
            !isSameDay(lastCal, today) && !isSameDay(lastCal, yesterday)
        } catch (e: Exception) {
            true
        }
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    private suspend fun resetStreak(context: Context) {
        context.dataStore.edit { it[CURRENT_STREAK_KEY] = 0 }
    }

    fun recordLearningActivity(context: Context) {
        scope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val todayStr = sdf.format(Date())
            
            context.dataStore.edit { prefs ->
                val lastDate = prefs[LAST_LEARNING_DATE_KEY] ?: ""
                val currentStreak = prefs[CURRENT_STREAK_KEY] ?: 0
                val longestStreak = prefs[LONGEST_STREAK_KEY] ?: 0
                
                if (lastDate == todayStr) {
                    // Already learned today, do nothing
                    return@edit
                }
                
                val newStreak = if (isYesterday(lastDate)) {
                    currentStreak + 1
                } else {
                    // If it's not yesterday, and it's not today (checked above),
                    // it means the streak was broken or it's the very first time.
                    1
                }
                
                prefs[CURRENT_STREAK_KEY] = newStreak
                prefs[LAST_LEARNING_DATE_KEY] = todayStr
                if (newStreak > longestStreak) {
                    prefs[LONGEST_STREAK_KEY] = newStreak
                }
            }
        }
    }

    private fun isYesterday(dateStr: String): Boolean {
        if (dateStr.isEmpty()) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = sdf.parse(dateStr) ?: return false
            
            val lastCal = Calendar.getInstance().apply { time = date }
            val yesterday = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            isSameDay(lastCal, yesterday)
        } catch (e: Exception) {
            false
        }
    }
}
