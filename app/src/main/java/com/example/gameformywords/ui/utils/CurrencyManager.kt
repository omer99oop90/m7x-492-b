package com.example.gameformywords.ui.utils

import android.content.Context
import android.content.SharedPreferences

class CurrencyManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("game_currency_prefs", Context.MODE_PRIVATE)

    fun getCoins(): Int = prefs.getInt("coins_balance", 0)

    fun addCoins(amount: Int) {
        val current = getCoins()
        prefs.edit().putInt("coins_balance", current + amount).apply()
    }

    fun spendCoins(amount: Int): Boolean {
        val current = getCoins()
        if (current >= amount) {
            prefs.edit().putInt("coins_balance", current - amount).apply()
            return true
        }
        return false
    }

    fun rewardLevelCompletion(
        listName: String,
        levelIndex: Int,
        newStars: Int,
        difficulty: String = "BEGINNER",
        gameType: String = "default"
    ): Int {
        val key = "stars_${gameType}_${listName.hashCode()}_$levelIndex"
        val previousStars = prefs.getInt(key, 0)
        
        if (newStars <= previousStars) return 0
        
        val previousReward = getRewardForStars(previousStars)
        val newReward = getRewardForStars(newStars)
        
        val multiplier = when (difficulty) {
            "BEGINNER" -> 1.00
            "INTERMEDIATE" -> 1.25
            "ADVANCED" -> 1.50
            else -> 1.00
        }
        
        val diff = (newReward * multiplier).toInt() - (previousReward * multiplier).toInt()
        
        if (diff > 0) {
            addCoins(diff)
            prefs.edit().putInt(key, newStars).apply()
        }
        
        return diff
    }

    private fun getRewardForStars(stars: Int): Int {
        return when (stars) {
            1 -> 10
            2 -> 15
            3 -> 20
            else -> 0
        }
    }
}
