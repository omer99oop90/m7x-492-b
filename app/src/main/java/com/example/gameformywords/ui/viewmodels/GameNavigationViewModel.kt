package com.example.gameformywords.ui.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gameformywords.data.models.GameNavigationSettings
import com.example.gameformywords.data.models.GameOrderItem
import com.example.gameformywords.data.repository.GameSettingsRepository
import com.example.gameformywords.ui.utils.LevelStorageHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameNavigationViewModel(private val repository: GameSettingsRepository) : ViewModel() {

    private var currentDifficulty: String = "BEGINNER"

    init {
        viewModelScope.launch {
            repository.difficultyLevelFlow.collect { diff ->
                currentDifficulty = diff
            }
        }
    }

    val settings: StateFlow<GameNavigationSettings> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GameNavigationSettings(gameOrder = repository.getDefaultGameOrder())
        )

    fun toggleAutoCycle(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(autoCycleEnabled = enabled))
        }
    }

    fun toggleCustomOrder(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(customOrderEnabled = enabled))
        }
    }

    fun toggleGameEnabled(gameId: String, enabled: Boolean) {
        viewModelScope.launch {
            val newOrder = settings.value.gameOrder.map {
                if (it.gameId == gameId) it.copy(enabled = enabled) else it
            }
            repository.updateSettings(settings.value.copy(gameOrder = newOrder))
        }
    }

    fun updateGameOrder(newOrder: List<GameOrderItem>) {
        viewModelScope.launch {
            val reorderedList = newOrder.mapIndexed { index, item ->
                item.copy(order = index + 1)
            }
            repository.updateSettings(settings.value.copy(gameOrder = reorderedList))
        }
    }

    fun getNextGame(currentGameId: String): String {
        val currentSettings = settings.value
        val orderList = if (currentSettings.customOrderEnabled) {
            currentSettings.gameOrder.filter { it.enabled }
        } else {
            repository.getDefaultGameOrder().filter { it.enabled }
        }

        if (orderList.isEmpty()) return currentGameId

        val currentIndex = orderList.indexOfFirst { it.gameId == currentGameId }
        val nextIndex = if (currentIndex == -1 || currentIndex == orderList.size - 1) {
            0
        } else {
            currentIndex + 1
        }
        
        return orderList[nextIndex].gameId
    }

    /**
     * Returns the first enabled game in the current navigation sequence.
     */
    fun getFirstGame(): String? {
        val currentSettings = settings.value
        val orderList = if (currentSettings.customOrderEnabled) {
            currentSettings.gameOrder.filter { it.enabled }
        } else {
            repository.getDefaultGameOrder().filter { it.enabled }
        }
        return orderList.firstOrNull()?.gameId
    }

    /**
     * Ensures the level plan exists for the game and returns total number of levels.
     */
    fun getTotalLevelsForGame(context: Context, listName: String, gameType: String): Int {
        return LevelStorageHelper.getTotalLevels(context, listName, gameType, currentDifficulty)
    }

    /**
     * Finds the next available (unlocked) level for a specific game and list,
     * ensuring the level plan exists and the returned level is within bounds.
     */
    fun getNextLevelForGame(context: Context, listName: String, gameType: String): Int {
        val totalLevels = LevelStorageHelper.getTotalLevels(context, listName, gameType, currentDifficulty)
        if (totalLevels <= 0) return 1

        val progressMap = LevelStorageHelper.loadProgressMap(context, listName, gameType)
        for (level in 1..totalLevels) {
            if (!progressMap.containsKey(level)) {
                return level
            }
        }
        return 1
    }
    
    // Static factory for simplicity in this prototype context
    companion object {
        fun create(context: Context): GameNavigationViewModel {
            return GameNavigationViewModel(GameSettingsRepository(context))
        }
    }
}
