package com.example.gameformywords.ui.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class DayActivity(
    val dayName: String,
    val dateStr: String, // yyyy-MM-dd
    val seconds: Long,
    val isToday: Boolean
)

object WeeklyActivityManager {
    private val WEEKLY_DATA_KEY = stringPreferencesKey("weekly_learning_activity")
    
    private val _activityFlow = MutableStateFlow<List<DayActivity>>(emptyList())
    val activityFlow: StateFlow<List<DayActivity>> = _activityFlow.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.IO)
    private var isInitialized = false

    fun initialize(context: Context) {
        if (isInitialized) return
        isInitialized = true
        
        scope.launch {
            context.dataStore.data.map { prefs ->
                val jsonStr = prefs[WEEKLY_DATA_KEY] ?: "{}"
                parseWeeklyData(jsonStr)
            }.collect {
                _activityFlow.value = it
            }
        }
    }

    fun recordActivity(context: Context, additionalSeconds: Long) {
        scope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val todayStr = sdf.format(Date())
            
            context.dataStore.edit { prefs ->
                val jsonStr = prefs[WEEKLY_DATA_KEY] ?: "{}"
                val json = JSONObject(jsonStr)
                val currentSeconds = json.optLong(todayStr, 0L)
                json.put(todayStr, currentSeconds + additionalSeconds)
                
                // Cleanup old data (keep last 14 days to be safe, though we only show 7)
                val keys = json.keys()
                val keysList = mutableListOf<String>()
                while(keys.hasNext()) keysList.add(keys.next())
                
                if (keysList.size > 14) {
                    keysList.sorted().take(keysList.size - 14).forEach { json.remove(it) }
                }
                
                prefs[WEEKLY_DATA_KEY] = json.toString()
            }
        }
    }

    private fun parseWeeklyData(jsonStr: String): List<DayActivity> {
        val json = JSONObject(jsonStr)
        val result = mutableListOf<DayActivity>()
        val calendar = Calendar.getInstance()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        
        // Go back 6 days + today = 7 days
        for (i in 0 until 7) {
            val date = calendar.time
            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
            // Use Arabic locale for day names
            val dayName = SimpleDateFormat("E", Locale("ar")).format(date)
            
            val seconds = json.optLong(dateStr, 0L)
            result.add(0, DayActivity(
                dayName = dayName,
                dateStr = dateStr,
                seconds = seconds,
                isToday = dateStr == todayStr
            ))
            
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        
        return result
    }
}
