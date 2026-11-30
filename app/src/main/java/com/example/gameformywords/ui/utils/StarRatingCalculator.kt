package com.example.gameformywords.ui.utils

object StarRatingCalculator {

    enum class GameType {
        WORD_SEARCH,
        DEFINITION,
        MATCHING,
        CHOICE
    }

    fun calculateIdealTime(gameType: GameType, numberOfWords: Int, difficulty: String = "BEGINNER"): Int {
        val baseTime = when (gameType) {
            GameType.WORD_SEARCH -> numberOfWords * 20
            GameType.DEFINITION -> numberOfWords * 30
            GameType.MATCHING -> numberOfWords * 15
            GameType.CHOICE -> numberOfWords * 10
        }
        
        return when (difficulty) {
            "BEGINNER" -> (baseTime * 1.15).toInt()
            "INTERMEDIATE" -> baseTime
            "ADVANCED" -> (baseTime * 0.90).toInt()
            else -> baseTime
        }
    }

    fun calculateStars(gameType: GameType, numberOfWords: Int, errors: Int, timeTakenSeconds: Int, difficulty: String = "BEGINNER"): Int {
        val idealTime = calculateIdealTime(gameType, numberOfWords, difficulty)
        
        // 3 Stars: 0 errors AND time <= idealTime
        if (errors == 0 && timeTakenSeconds <= idealTime) {
            return 3
        }
        
        // 2 Stars: up to 3 errors AND time within 50% over ideal time
        val slightlyOverTime = idealTime * 1.5
        if (errors <= 3 && timeTakenSeconds <= slightlyOverTime) {
            return 2
        }
        
        // 1 Star: otherwise
        return 1
    }
}
