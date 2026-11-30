package com.example.gameformywords.ui.screens

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gameformywords.data.repository.GameSettingsRepository
import com.example.gameformywords.ui.utils.LearningTimeManager
import com.example.gameformywords.ui.utils.LevelStorageHelper
import com.example.gameformywords.ui.utils.StreakManager
import com.example.gameformywords.ui.utils.WeeklyActivityManager
import com.example.gameformywords.ui.utils.DayActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File

data class StatsState(
    val totalWordsLearned: Int = 0,
    val totalStarsEarned: Int = 0,
    val currentStreak: Int = 0,
    val totalTimeSeconds: Int = 7680,
    val weeklyActivity: List<Float> = listOf(0.4f, 0.7f, 0.9f, 0.6f, 0.8f, 0.4f, 0.5f),
    val weeklyActivityDetails: List<DayActivity> = emptyList(),
    val isLoading: Boolean = true,
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    
    private val _state = MutableStateFlow(StatsState())
    val state: StateFlow<StatsState> = _state.asStateFlow()

    init {
        loadStatsMonitor()
    }

    private fun loadStatsMonitor() {
        viewModelScope.launch {
            combine(
                flow {
                    while (true) {
                        emit(readActualData())
                        delay(2000)
                    }
                },
                LearningTimeManager.totalTime,
                StreakManager.streakFlow,
                WeeklyActivityManager.activityFlow
            ) { actualData, totalTimeSeconds, currentStreak, weeklyDetails ->
                Log.d("STATS_VM", "Updating stats: streak=$currentStreak, time=${totalTimeSeconds.toInt()}")
                
                val maxSeconds = weeklyDetails.maxOfOrNull { it.seconds } ?: 1L
                val normalizedActivity = weeklyDetails.map { 
                    if (maxSeconds == 0L) 0.1f else (it.seconds.toFloat() / maxSeconds.toFloat()).coerceAtLeast(0.1f)
                }

                _state.update { current ->
                    current.copy(
                        totalWordsLearned = actualData.words,
                        totalStarsEarned = actualData.stars,
                        currentStreak = currentStreak,
                        totalTimeSeconds = totalTimeSeconds.toInt(),
                        weeklyActivity = normalizedActivity,
                        weeklyActivityDetails = weeklyDetails,
                        isLoading = false,
                    )
                }
            }.collect()
        }
    }

    private suspend fun readActualData(): ActualData {
        val context = getApplication<Application>()
        val listsFile = File(context.filesDir, "user_lists.json")
        var learnedWords = 0
        var stars = 0

        if (listsFile.exists()) {
            try {
                val difficulty = GameSettingsRepository(context).difficultyLevelFlow.first()
                val jsonArray = JSONArray(listsFile.readText())
                for (i in 0 until jsonArray.length()) {
                    val listObj = jsonArray.getJSONObject(i)
                    val listName = listObj.getString("name")
                    val wordsCount = listObj.getJSONArray("words").length()

                    LevelStorageHelper.ALL_GAME_TYPES.forEach { gameType ->
                        val progressMap = LevelStorageHelper.loadProgressMap(context, listName, gameType)
                        if (progressMap.isNotEmpty()) {
                            stars += progressMap.values.sum()
                            val planFile = LevelStorageHelper.getPlanFile(context, listName, gameType, difficulty)
                            val wordsInCompletedLevels = if (planFile.exists()) {
                                try {
                                    val planArray = JSONArray(planFile.readText())
                                    progressMap.keys.sumOf { lvl ->
                                        if (lvl in 1..planArray.length()) {
                                            planArray.getJSONArray(lvl - 1).length()
                                        } else 0
                                    }
                                } catch (_: Exception) {
                                    progressMap.size * 8
                                }
                            } else {
                                progressMap.size * 8
                            }
                            learnedWords += wordsInCompletedLevels.coerceAtMost(wordsCount)
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        return ActualData(learnedWords, stars)
    }

    private data class ActualData(val words: Int, val stars: Int)
}
